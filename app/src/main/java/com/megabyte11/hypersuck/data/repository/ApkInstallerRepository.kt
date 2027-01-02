package com.megabyte11.hypersuck.data.repository

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.model.ApkInstallOptions
import com.megabyte11.hypersuck.domain.model.ApkInstallResult
import com.megabyte11.hypersuck.domain.model.ApkSelectionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Installs local `.apk` and split APK bundles (`.apks`, `.xapk`, `.apkm`, `.zip`) via
 * Shizuku (`UID 2000`) using `cmd package install-create` / `install-write` / `install-commit`,
 * emulating an ADB/USB installation with zero storage permissions or background services.
 */
class ApkInstallerRepository(
    private val context: Context,
    private val shell: ShizukuShellClient
) {
    companion object {
        private const val TAG = "ApkInstaller"
        private val SESSION_ID_REGEX = Regex("""\[(\d+)]""")
        private val SPLIT_EXTENSIONS = setOf("apks", "xapk", "apkm", "zip")
        private val ALLOWED_ABIS = setOf("arm64-v8a", "armeabi-v7a")
    }

    /**
     * Checks whether MIUI/HyperOS "Install via USB" (`persist.security.adbinstall`) is enabled.
     * On non-Xiaomi ROMs without MIUI/HyperOS version props, returns `true`.
     */
    suspend fun isUsbInstallEnabled(): Boolean = withContext(Dispatchers.IO) {
        val res = shell.exec(
            "echo \"ADB_INST=\$(getprop persist.security.adbinstall)\"; " +
                "echo \"MIUI=\$(getprop ro.mi.os.version.name)\$(getprop ro.miui.ui.version.name)\""
        )
        val map = res.stdout.lines()
            .filter { it.contains("=") }
            .associate {
                val i = it.indexOf('=')
                it.substring(0, i).trim() to it.substring(i + 1).trim()
            }
        val adbInst = map["ADB_INST"].orEmpty()
        val miui = map["MIUI"].orEmpty()
        val enabled = when {
            adbInst == "1" -> true
            adbInst == "0" -> false
            miui.isNotBlank() -> false
            else -> true
        }
        DebugLogger.info(TAG, "USB install check: persist.security.adbinstall='$adbInst' miui='$miui' -> enabled=$enabled")
        enabled
    }

    suspend fun inspectUri(uri: Uri): ApkSelectionInfo = withContext(Dispatchers.IO) {
        var displayName = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "app.apk" }
        var sizeBytes = -1L

        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx).ifBlank { displayName }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        if (sizeBytes <= 0L) {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) sizeBytes = afd.length
                }
            }
        }

        val ext = displayName.substringAfterLast('.', "").lowercase()
        val isSplit = ext in SPLIT_EXTENSIONS
        var splitCount = 1

        if (isSplit) {
            splitCount = runCatching {
                var count = 0
                context.contentResolver.openInputStream(uri)?.use { raw ->
                    ZipInputStream(raw.buffered()).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            val entryName = entry.name
                            if (!entry.isDirectory && isSafeApkZipEntry(entryName)) {
                                count++
                            }
                            zis.closeEntry()
                        }
                    }
                }
                count
            }.getOrDefault(0)
        }

        ApkSelectionInfo(
            uriString = uri.toString(),
            displayName = displayName,
            sizeBytes = sizeBytes.coerceAtLeast(0L),
            isSplitArchive = isSplit,
            splitApkCount = splitCount
        )
    }

    suspend fun installFromUri(
        uri: Uri,
        selection: ApkSelectionInfo,
        options: ApkInstallOptions,
        onStage: (String) -> Unit
    ): ApkInstallResult = withContext(Dispatchers.IO) {
        val flags = buildList {
            if (options.reinstall) add("-r")
            if (options.bypassLowTargetSdk && Build.VERSION.SDK_INT >= 34) {
                add("--bypass-low-target-sdk-block")
            }
            if (options.allowDowngrade) add("-d")
            if (options.grantAllPermissions) add("-g")
            if (options.abiOverride in ALLOWED_ABIS) {
                add("--abi ${options.abiOverride}")
            }
        }

        val createCmd = buildString {
            append("cmd package install-create")
            if (flags.isNotEmpty()) {
                append(' ')
                append(flags.joinToString(" "))
            }
        }

        onStage("install-create")
        DebugLogger.info(TAG, "Ejecutando: $createCmd (${selection.displayName})")
        val createRes = shell.exec(createCmd)
        val sessionId = SESSION_ID_REGEX.find(createRes.stdout)?.groupValues?.get(1)
        if (!createRes.isSuccess || sessionId.isNullOrBlank()) {
            val err = createRes.combinedOutput.ifBlank { "install-create failed (exit=${createRes.exitCode})" }
            DebugLogger.error(TAG, "install-create falló: $err")
            return@withContext ApkInstallResult(
                success = false,
                fileName = selection.displayName,
                rawOutput = err
            )
        }

        try {
            if (selection.isSplitArchive) {
                var writtenCount = 0
                val rawStream = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado.")
                rawStream.use { input ->
                    ZipInputStream(input.buffered()).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            val entryName = entry.name
                            if (!entry.isDirectory && isSafeApkZipEntry(entryName)) {
                                val splitLabel = entryName.substringAfterLast('/').ifBlank { "split_$writtenCount.apk" }
                                onStage("[$writtenCount] $splitLabel")
                                val tmp = File(context.cacheDir, "hs_split_stage.apk")
                                try {
                                    tmp.outputStream().use { out ->
                                        val buf = ByteArray(65536)
                                        while (true) {
                                            val n = zis.read(buf)
                                            if (n == -1) break
                                            out.write(buf, 0, n)
                                        }
                                        out.flush()
                                    }
                                    val len = tmp.length()
                                    if (len <= 0L) {
                                        throw IllegalStateException("Split vacío: $splitLabel")
                                    }
                                    val writeRes = tmp.inputStream().use { fis ->
                                        shell.execWithStdin(
                                            "cmd package install-write -S $len $sessionId split_$writtenCount.apk -",
                                            fis
                                        )
                                    }
                                    if (!writeRes.isSuccess || !writeRes.stdout.contains("Success", ignoreCase = true)) {
                                        val detail = writeRes.combinedOutput.ifBlank {
                                            "install-write failed on $splitLabel (exit=${writeRes.exitCode})"
                                        }
                                        abandonSafely(sessionId)
                                        return@withContext ApkInstallResult(
                                            success = false,
                                            fileName = selection.displayName,
                                            rawOutput = detail,
                                            sessionId = sessionId
                                        )
                                    }
                                    writtenCount++
                                } finally {
                                    runCatching { tmp.delete() }
                                }
                            }
                            zis.closeEntry()
                        }
                    }
                }
                if (writtenCount == 0) {
                    abandonSafely(sessionId)
                    return@withContext ApkInstallResult(
                        success = false,
                        fileName = selection.displayName,
                        rawOutput = "No valid .apk entries found inside archive.",
                        sessionId = sessionId
                    )
                }
            } else {
                onStage("base.apk")
                val writeRes = if (selection.sizeBytes > 0L) {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("No se pudo abrir el APK seleccionado.")
                    stream.use { s ->
                        shell.execWithStdin(
                            "cmd package install-write -S ${selection.sizeBytes} $sessionId base.apk -",
                            s
                        )
                    }
                } else {
                    val tmp = File(context.cacheDir, "hs_apk_stage.apk")
                    try {
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: throw IllegalStateException("No se pudo abrir el APK seleccionado.")
                        stream.use { input ->
                            tmp.outputStream().use { out -> input.copyTo(out, 65536) }
                        }
                        val len = tmp.length()
                        if (len <= 0L) {
                            throw IllegalStateException("El archivo APK está vacío.")
                        }
                        tmp.inputStream().use { fis ->
                            shell.execWithStdin(
                                "cmd package install-write -S $len $sessionId base.apk -",
                                fis
                            )
                        }
                    } finally {
                        runCatching { tmp.delete() }
                    }
                }

                if (!writeRes.isSuccess || !writeRes.stdout.contains("Success", ignoreCase = true)) {
                    val detail = writeRes.combinedOutput.ifBlank {
                        "install-write failed (exit=${writeRes.exitCode})"
                    }
                    abandonSafely(sessionId)
                    return@withContext ApkInstallResult(
                        success = false,
                        fileName = selection.displayName,
                        rawOutput = detail,
                        sessionId = sessionId
                    )
                }
            }

            onStage("install-commit")
            val commitRes = shell.exec("cmd package install-commit $sessionId")
            val ok = commitRes.isSuccess && commitRes.stdout.contains("Success", ignoreCase = true)
            val output = commitRes.combinedOutput.ifBlank {
                if (ok) "Success" else "install-commit failed (exit=${commitRes.exitCode})"
            }
            if (!ok) {
                abandonSafely(sessionId)
                DebugLogger.warn(TAG, "install-commit falló ($sessionId): $output")
            } else {
                DebugLogger.ok(TAG, "Instalado OK ($sessionId): ${selection.displayName}")
            }
            ApkInstallResult(
                success = ok,
                fileName = selection.displayName,
                rawOutput = output,
                sessionId = sessionId
            )
        } catch (t: Throwable) {
            abandonSafely(sessionId)
            val msg = "${t.javaClass.simpleName}: ${t.message.orEmpty()}"
            DebugLogger.error(TAG, "Excepción instalando ${selection.displayName}: $msg")
            ApkInstallResult(
                success = false,
                fileName = selection.displayName,
                rawOutput = msg,
                sessionId = sessionId
            )
        }
    }

    private suspend fun abandonSafely(sessionId: String) {
        runCatching { shell.exec("cmd package install-abandon $sessionId") }
    }

    private fun isSafeApkZipEntry(name: String): Boolean {
        val norm = name.replace('\\', '/')
        if (norm.contains("..") || norm.startsWith("__MACOSX/")) return false
        return norm.lowercase().endsWith(".apk")
    }
}
