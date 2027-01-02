package com.megabyte11.hypersuck.core.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import com.megabyte11.hypersuck.BuildConfig
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.shizuku.IShellService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.lang.reflect.Method

enum class ShizukuEngineMode(val label: String) {
    NONE("Sin conexión"),
    USER_SERVICE("UserService AIDL"),
    DIRECT_PROCESS("DirectProcess (Android 17)")
}

/**
 * Dual-engine on-demand Shizuku client:
 * 1) Tries UserService (daemon=false) with a strict 2.5s timeout.
 * 2) On Android 16/17 / HyperOS 4 where UserService binding may hang,
 *    automatically falls back to Shizuku DirectProcess (newProcess) verified via `id`.
 * Keeps ZERO background services running once disconnected or closed.
 */
class ShizukuShellClient(private val context: Context) {

    companion object {
        const val SHIZUKU_PERMISSION_REQUEST_CODE = 4201
        private const val SERVICE_TAG = "hypersuck_shell_v1"
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val TAG = "Shizuku"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var connectTimeoutJob: Job? = null

    private val _status = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private val _engineMode = MutableStateFlow(ShizukuEngineMode.NONE)
    val engineMode: StateFlow<ShizukuEngineMode> = _engineMode.asStateFlow()

    @Volatile
    private var shellService: IShellService? = null
    private val execMutex = Mutex()

    private val newProcessMethod: Method? by lazy {
        runCatching {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
        }.onFailure {
            DebugLogger.warn(TAG, "Reflexión Shizuku.newProcess no disponible: ${it.message}")
        }.getOrNull()
    }

    private val userServiceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
            .tag(SERVICE_TAG)
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        DebugLogger.info(TAG, "Binder recibido (Shizuku v${safeShizukuVersion()}, uid=${safeShizukuUid()})")
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        DebugLogger.warn(TAG, "Binder muerto: Shizuku se detuvo")
        connectTimeoutJob?.cancel()
        shellService = null
        _engineMode.value = ShizukuEngineMode.NONE
        _status.value = ShizukuStatus.NOT_RUNNING
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    DebugLogger.ok(TAG, "Permiso de Shizuku concedido")
                    connectBestEngine()
                } else {
                    DebugLogger.warn(TAG, "Permiso de Shizuku denegado por el usuario")
                    _status.value = ShizukuStatus.PERMISSION_REQUIRED
                }
            }
        }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            connectTimeoutJob?.cancel()
            if (service != null && service.pingBinder()) {
                shellService = IShellService.Stub.asInterface(service)
                _engineMode.value = ShizukuEngineMode.USER_SERVICE
                _status.value = ShizukuStatus.CONNECTED
                DebugLogger.ok(TAG, "UserService conectado correctamente")
            } else {
                DebugLogger.warn(TAG, "onServiceConnected recibió binder nulo/muerto, probando DirectProcess")
                tryDirectProcessFallback()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            DebugLogger.warn(TAG, "UserService desconectado")
            shellService = null
            if (_engineMode.value == ShizukuEngineMode.USER_SERVICE) {
                _engineMode.value = ShizukuEngineMode.NONE
                _status.value = ShizukuStatus.NOT_RUNNING
            }
        }
    }

    fun registerListeners() {
        DebugLogger.info(TAG, "Registrando listeners de Shizuku")
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        refreshStatus()
    }

    fun unregisterAndDisconnect() {
        unbindUserService()
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
    }

    fun isShizukuInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun refreshStatus() {
        if (!isShizukuInstalled()) {
            DebugLogger.warn(TAG, "Shizuku no está instalado")
            _engineMode.value = ShizukuEngineMode.NONE
            _status.value = ShizukuStatus.NOT_INSTALLED
            return
        }
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) {
            DebugLogger.info(TAG, "pingBinder=false (Shizuku no está en ejecución)")
            shellService = null
            _engineMode.value = ShizukuEngineMode.NONE
            _status.value = ShizukuStatus.NOT_RUNNING
            return
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            DebugLogger.info(TAG, "Binder activo pero falta permiso de usuario")
            _engineMode.value = ShizukuEngineMode.NONE
            _status.value = ShizukuStatus.PERMISSION_REQUIRED
            return
        }
        if (_status.value == ShizukuStatus.CONNECTED &&
            (_engineMode.value == ShizukuEngineMode.DIRECT_PROCESS || shellService?.asBinder()?.pingBinder() == true)
        ) {
            return
        }
        connectBestEngine()
    }

    fun requestPermissionOrConnect() {
        DebugLogger.info(TAG, "Solicitud manual de conexión a Shizuku")
        if (!isShizukuInstalled()) {
            _status.value = ShizukuStatus.NOT_INSTALLED
            return
        }
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            DebugLogger.warn(TAG, "Shizuku no responde (abre la app Shizuku e inícialo)")
            _status.value = ShizukuStatus.NOT_RUNNING
            return
        }
        if (runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)) {
            connectBestEngine()
        } else {
            DebugLogger.info(TAG, "Pidiendo permiso al usuario (requestCode=$SHIZUKU_PERMISSION_REQUEST_CODE)")
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
        }
    }

    /**
     * On Android 15+ (SDK >= 35 / HyperOS 3-4), DirectProcess connects in ~18 ms with zero
     * UserService hang or secondary app_process overhead. Falls back cleanly to UserService if needed.
     */
    fun connectBestEngine(preferDirect: Boolean = false) {
        connectTimeoutJob?.cancel()
        _status.value = ShizukuStatus.CONNECTING

        if (preferDirect || Build.VERSION.SDK_INT >= 35) {
            DebugLogger.info(TAG, "Android ${Build.VERSION.RELEASE}: conectando directo vía DirectProcess (~20ms)...")
            tryDirectProcessFirst()
            return
        }

        tryBindUserServiceWithFallback()
    }

    private fun tryDirectProcessFirst() {
        scope.launch {
            val test = execViaDirectProcess("id")
            if (test.isSuccess && test.stdout.contains("uid=")) {
                _engineMode.value = ShizukuEngineMode.DIRECT_PROCESS
                _status.value = ShizukuStatus.CONNECTED
                DebugLogger.ok(TAG, "DirectProcess conectado al instante: ${test.stdout.substringBefore(" groups=")}")
            } else {
                DebugLogger.warn(TAG, "DirectProcess no respondió (${test.stderr.take(80)}), probando UserService...")
                tryBindUserServiceWithFallback()
            }
        }
    }

    private fun tryBindUserServiceWithFallback() {
        DebugLogger.info(TAG, "Intentando UserService (timeout 2.5s)...")
        val bindStarted = runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
            true
        }.onFailure {
            DebugLogger.warn(TAG, "bindUserService lanzó excepción: ${it.javaClass.simpleName}: ${it.message}")
        }.getOrDefault(false)

        if (!bindStarted) {
            tryDirectProcessFallback()
            return
        }

        connectTimeoutJob = scope.launch {
            delay(2_500L)
            if (_status.value == ShizukuStatus.CONNECTING) {
                DebugLogger.warn(TAG, "UserService no respondió en 2.5s. Activando fallback DirectProcess...")
                runCatching { Shizuku.unbindUserService(userServiceArgs, serviceConnection, true) }
                tryDirectProcessFallback()
            }
        }
    }

    private fun tryDirectProcessFallback() {
        scope.launch {
            val test = execViaDirectProcess("id")
            if (test.isSuccess && test.stdout.contains("uid=")) {
                _engineMode.value = ShizukuEngineMode.DIRECT_PROCESS
                _status.value = ShizukuStatus.CONNECTED
                DebugLogger.ok(TAG, "DirectProcess conectado y verificado: ${test.stdout}")
            } else {
                _engineMode.value = ShizukuEngineMode.NONE
                _status.value = ShizukuStatus.NOT_RUNNING
                DebugLogger.error(
                    TAG,
                    "Fallo en ambos motores (UserService y DirectProcess). exit=${test.exitCode} err=${test.stderr}"
                )
            }
        }
    }

    fun unbindUserService() {
        connectTimeoutJob?.cancel()
        runCatching {
            Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
        }
        shellService = null
        _engineMode.value = ShizukuEngineMode.NONE
        _status.value = ShizukuStatus.NOT_RUNNING
        DebugLogger.info(TAG, "Desconectado limpiamente de Shizuku (0 procesos en segundo plano)")
    }

    suspend fun exec(command: String): CommandResult = withContext(Dispatchers.IO) {
        execMutex.withLock {
            val startMs = System.currentTimeMillis()
            val preview = command.lines().firstOrNull()?.take(90).orEmpty()
            val result = when (_engineMode.value) {
                ShizukuEngineMode.USER_SERVICE -> {
                    val svc = shellService
                    if (svc != null && svc.asBinder().pingBinder()) {
                        runCatching { parseRaw(command, svc.runCommand(command)) }
                            .getOrElse {
                                DebugLogger.warn(TAG, "UserService falló en exec, usando DirectProcess: ${it.message}")
                                execViaDirectProcess(command)
                            }
                    } else {
                        execViaDirectProcess(command)
                    }
                }
                ShizukuEngineMode.DIRECT_PROCESS -> execViaDirectProcess(command)
                ShizukuEngineMode.NONE -> CommandResult(command, "", "Shizuku no está conectado.", -2)
            }
            val elapsed = System.currentTimeMillis() - startMs
            if (result.isSuccess) {
                DebugLogger.cmd(TAG, "OK (${elapsed}ms) -> $preview")
            } else {
                DebugLogger.error(TAG, "FAIL exit=${result.exitCode} (${elapsed}ms) -> $preview | ${result.stderr.take(140)}")
            }
            result
        }
    }

    /**
     * Streams binary input directly into a Shizuku shell process stdin (used for
     * `cmd package install-write -S <bytes> <sessionId> <splitName> -`).
     * Drains stdout and stderr concurrently to prevent pipe deadlocks.
     */
    suspend fun execWithStdin(command: String, inputStream: InputStream): CommandResult = withContext(Dispatchers.IO) {
        execMutex.withLock {
            val startMs = System.currentTimeMillis()
            val preview = command.lines().firstOrNull()?.take(90).orEmpty()
            if (_status.value != ShizukuStatus.CONNECTED) {
                return@withLock CommandResult(command, "", "Shizuku no está conectado.", -2)
            }
            val method = newProcessMethod
                ?: return@withLock CommandResult(command, "", "Shizuku.newProcess no disponible en esta versión.", -3)
            val result = try {
                val proc = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
                coroutineScope {
                    val stdoutDeferred = async(Dispatchers.IO) {
                        BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
                    }
                    val stderrDeferred = async(Dispatchers.IO) {
                        BufferedReader(InputStreamReader(proc.errorStream)).use { it.readText() }
                    }
                    try {
                        proc.outputStream.use { out ->
                            val buffer = ByteArray(65536)
                            while (true) {
                                val read = inputStream.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                            }
                            out.flush()
                        }
                    } catch (io: IOException) {
                        DebugLogger.warn(TAG, "execWithStdin pipe closed early: ${io.message}")
                    }
                    val stdout = stdoutDeferred.await()
                    val stderr = stderrDeferred.await()
                    val exitCode = proc.waitFor()
                    CommandResult(command, stdout.trim(), stderr.trim(), exitCode)
                }
            } catch (t: Throwable) {
                val cause = t.cause ?: t
                CommandResult(command, "", "${cause.javaClass.simpleName}: ${cause.message}", -1)
            }
            val elapsed = System.currentTimeMillis() - startMs
            if (result.isSuccess) {
                DebugLogger.cmd(TAG, "OK-STDIN (${elapsed}ms) -> $preview")
            } else {
                DebugLogger.error(TAG, "FAIL-STDIN exit=${result.exitCode} (${elapsed}ms) -> $preview | ${result.stderr.take(140)}")
            }
            result
        }
    }

    private fun execViaDirectProcess(command: String): CommandResult {
        val method = newProcessMethod
            ?: return CommandResult(command, "", "Shizuku.newProcess no disponible en esta versión.", -3)
        return try {
            val proc = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val stdout = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(proc.errorStream)).use { it.readText() }
            val exitCode = proc.waitFor()
            CommandResult(command, stdout.trim(), stderr.trim(), exitCode)
        } catch (t: Throwable) {
            val cause = t.cause ?: t
            CommandResult(command, "", "${cause.javaClass.simpleName}: ${cause.message}", -1)
        }
    }

    fun diagnosticsSummary(): String {
        val installed = isShizukuInstalled()
        val binder = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val perm = runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
        return "installed=$installed | binder=$binder | perm=$perm | ver=${safeShizukuVersion()} | uid=${safeShizukuUid()} | engine=${_engineMode.value.label}"
    }

    private fun safeShizukuVersion(): Int = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
    private fun safeShizukuUid(): Int = runCatching { Shizuku.getUid() }.getOrDefault(-1)

    private fun parseRaw(command: String, raw: String): CommandResult {
        val exitLine = raw.substringBefore("\n")
        val exitCode = exitLine.removePrefix("EXIT:").trim().toIntOrNull() ?: -1
        val outStart = raw.indexOf("<<<OUT>>>\n")
        val errStart = raw.indexOf("\n<<<ERR>>>\n")
        if (outStart == -1 || errStart == -1) {
            return CommandResult(command, raw, "", exitCode)
        }
        val stdout = raw.substring(outStart + "<<<OUT>>>\n".length, errStart)
        val stderr = raw.substring(errStart + "\n<<<ERR>>>\n".length)
        return CommandResult(command, stdout.trim(), stderr.trim(), exitCode)
    }
}
