package com.megabyte11.hypersuck.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.model.CompiledAppInfo
import com.megabyte11.hypersuck.domain.model.GameEntry

class GamingStorageRepository(
    private val context: Context,
    private val shell: ShizukuShellClient
) {
    companion object {
        private const val GAMING_PREFS = "hypersuck_gaming"
        private const val KEY_SSRU_VIP_PKGS = "ssru_vip_pkgs"
        private const val KEY_PK_ORIG_PRIV = "pk_orig_priv_games_csv"
        private const val KEY_PK_MANAGED_GAMES = "pk_managed_120hz_games"
        private const val FPS_PROP = "debug.graphics.game_default_frame_rate.disabled"
        private val TURBO_SCHED_BLOAT = setOf(
            "com.alibaba.aliexpresshd",
            "com.pinterest",
            "cn.wps.moffice_eng",
            "com.lazada.android",
            "com.zzkko",
            "com.truecaller",
            "in.mohalla.sharechat"
        )
    }

    suspend fun loadGames(): List<GameEntry> {
        val pm = context.packageManager
        val probeOut = shell.exec(
            """
            echo "OPT_IN=${'$'}(settings get global updatable_driver_production_opt_in_apps)"
            echo "PERF_PROC=${'$'}(settings get system perf_proc_game_List)"
            echo "TURBO=${'$'}(settings get system turbo_sched_core_app_list)"
            echo "ANGLE_PKGS=${'$'}(settings get global angle_gl_driver_selection_pkgs)"
            echo "ANGLE_VALS=${'$'}(settings get global angle_gl_driver_selection_values)"
            echo "GTB_LIST=${'$'}(dumpsys activity service com.miui.securitycenter/com.miui.gamebooster.service.GameBoosterService 2>/dev/null | grep -m1 'Gtb gamelist:')"
            echo "JOYOSE_REC=${'$'}(dumpsys activity service com.xiaomi.joyose 2>/dev/null | grep 'The GameBoosterRecord packageName is' | sed 's/.*packageName is //' | tr '\n' ',')"
            echo "PK_LINE=${'$'}(dumpsys activity service com.miui.powerkeeper/.statemachine.PowerStateMachineService 2>/dev/null | grep -m1 'fpsconfig mPrivGames=')"
            """.trimIndent()
        ).stdout
        val probeMap = probeOut.lines()
            .filter { it.contains("=") }
            .associate {
                val idx = it.indexOf('=')
                it.substring(0, idx).trim() to it.substring(idx + 1).trim()
            }

        val optInSet = probeMap["OPT_IN"].orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toSet()

        val perfProcSet = probeMap["PERF_PROC"].orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toSet()

        val turboSet = probeMap["TURBO"].orEmpty()
            .split(",", ":").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toSet()

        val anglePkgs = probeMap["ANGLE_PKGS"].orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }
        val angleVals = probeMap["ANGLE_VALS"].orEmpty()
            .split(",").map { it.trim() }
        val angleEnabledSet = anglePkgs.zip(angleVals).filter { it.second == "angle" }.map { it.first }.toSet()

        val gtbRaw = probeMap["GTB_LIST"].orEmpty()
        val gameTurboSet = if (gtbRaw.contains("[") && gtbRaw.contains("]")) {
            gtbRaw.substringAfter("[").substringBefore("]")
                .split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        } else emptySet()

        val joyoseRecSet = probeMap["JOYOSE_REC"].orEmpty()
            .split(",", " ", "\t").map { it.trim() }.filter { it.isNotBlank() }.toSet()

        val pkLine = probeMap["PK_LINE"].orEmpty()

        val candidateApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { app ->
                val isUser = (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && app.packageName != context.packageName
                val isGameCat = app.category == ApplicationInfo.CATEGORY_GAME
                val isKnown = app.packageName in AppContainmentRepository.KNOWN_GAME_PACKAGES || app.packageName in optInSet
                val inGameTurbo = app.packageName in gameTurboSet ||
                    app.packageName in joyoseRecSet ||
                    (gameTurboSet.isEmpty() && app.packageName in perfProcSet)
                isUser && (isGameCat || isKnown || inGameTurbo)
            }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }

        val sb = StringBuilder()
        candidateApps.forEach { app ->
            val p = app.packageName
            sb.appendLine("echo \"MODE|$p|\$(cmd game list-modes $p 2>/dev/null | grep -oE 'current mode: [a-z]+' | sed 's/current mode: //')\"")
            sb.appendLine("echo \"CFG|$p|\$(cmd game list-configs $p 2>/dev/null | grep -oE 'Scaling:[^,]+,.*Fps:[0-9]+' | head -n1)\"")
            sb.appendLine("echo \"AOT|$p|\$(dumpsys package $p 2>/dev/null | grep -m1 'arm64:' | sed 's/.*\\[status=//;s/\\].*//')\"")
        }
        val out = if (sb.isNotEmpty()) shell.exec(sb.toString()).stdout else ""
        val modeMap = mutableMapOf<String, String>()
        val cfgMap = mutableMapOf<String, String>()
        val aotMap = mutableMapOf<String, String>()
        out.lines().forEach { line ->
            val parts = line.split("|")
            if (parts.size >= 3) {
                when (parts[0]) {
                    "MODE" -> modeMap[parts[1]] = parts[2].ifBlank { "standard" }
                    "CFG" -> cfgMap[parts[1]] = parts[2]
                    "AOT" -> aotMap[parts[1]] = parts[2].trim().ifBlank { "verify" }
                }
            }
        }

        val vipSet = loadLocalVipSet()
        val privGames120Set = parsePrivGamesMap(pkLine)
            .filterValues { (it.toIntOrNull() ?: 0) >= 120 }
            .keys
        return candidateApps.map { app ->
            val p = app.packageName
            val rawCfg = cfgMap[p].orEmpty()
            val downscaleLabel = when {
                rawCfg.contains("Scaling:0.9") && rawCfg.contains("Fps:45") -> "1080p · 45"
                rawCfg.contains("Scaling:0.85") && rawCfg.contains("Fps:45") -> "HD+ · 45"
                rawCfg.contains("Scaling:0.85") && rawCfg.contains("Fps:60") -> "1080p · 60"
                rawCfg.contains("Scaling:0.80") || rawCfg.contains("Scaling:0.8") -> "720p HD"
                rawCfg.contains("Scaling:0.85") -> "HD+ (0.85)"
                rawCfg.contains("Scaling:0.9") -> "1080p FHD"
                rawCfg.contains("Fps:45") -> "Nativo · 45 FPS"
                rawCfg.contains("Fps:60") -> "Nativo · 60 FPS"
                rawCfg.contains("Fps:90") -> "Nativo · 90 FPS"
                else -> "Nativo (100 %)"
            }
            GameEntry(
                packageName = p,
                label = pm.getApplicationLabel(app).toString(),
                mtkDriverEnabled = p in perfProcSet,
                angleEnabled = p in angleEnabledSet,
                gameMode = modeMap[p] ?: "standard",
                downscaleInfo = downscaleLabel,
                aotStatus = aotMap[p] ?: "verify",
                inTurboSched = p in turboSet,
                isSsruVip = p in vipSet,
                isPowerKeeper120Hz = p in privGames120Set,
                isInGameTurbo = p in gameTurboSet
            )
        }
    }

    private fun parsePrivGamesMap(pkLine: String): LinkedHashMap<String, String> {
        val result = LinkedHashMap<String, String>()
        val openIdx = pkLine.indexOf('{')
        val closeIdx = pkLine.indexOf('}', startIndex = if (openIdx >= 0) openIdx else 0)
        if (openIdx < 0 || closeIdx <= openIdx) return result
        pkLine.substring(openIdx + 1, closeIdx)
            .split(",")
            .map { it.trim() }
            .filter { it.contains("=") || it.contains(":") }
            .forEach { tok ->
                val parts = if (tok.contains("=")) tok.split("=", limit = 2) else tok.split(":", limit = 2)
                if (parts.size == 2) {
                    val pkg = parts[0].trim()
                    val fps = parts[1].trim()
                    if (pkg.isNotBlank() && fps.isNotBlank()) result[pkg] = fps
                }
            }
        return result
    }

    suspend fun toggleGamePowerKeeper120Hz(packageName: String, enable: Boolean): Boolean {
        val pkLine = shell.exec(
            "dumpsys activity service com.miui.powerkeeper/.statemachine.PowerStateMachineService 2>/dev/null | grep -m1 'fpsconfig mPrivGames='"
        ).stdout.trim()
        if (!pkLine.contains("mPrivGames=")) return false

        val p = gamingPrefs()
        val liveMap = parsePrivGamesMap(pkLine)
        if (!p.contains(KEY_PK_ORIG_PRIV)) {
            val origCsv = liveMap.entries.joinToString(",") { "${it.key}:${it.value}" }
            p.edit().putString(KEY_PK_ORIG_PRIV, origCsv).apply()
        }

        if (enable) {
            liveMap[packageName] = "120"
        } else {
            liveMap.remove(packageName)
        }

        val csv = liveMap.entries.joinToString(",") { "${it.key}:${it.value}" }
        val managed = p.getStringSet(KEY_PK_MANAGED_GAMES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (enable) managed.add(packageName) else managed.remove(packageName)

        val sb = StringBuilder()
        sb.appendLine("am broadcast -a com.xiaomi.joyose.HIGH_FPS_LIST --esal high_fps_list \"$csv\" >/dev/null 2>&1")
        if (enable) {
            sb.appendLine("setprop $FPS_PROP true 2>/dev/null")
            sb.appendLine("if cmd game list-modes $packageName 2>/dev/null | grep -q 'current mode: battery'; then cmd game mode standard $packageName >/dev/null 2>&1; fi")
        } else if (managed.isEmpty()) {
            sb.appendLine("setprop $FPS_PROP false 2>/dev/null")
        }
        val res = shell.exec(sb.toString())
        p.edit().putStringSet(KEY_PK_MANAGED_GAMES, managed.toSet()).apply()

        val afterLine = shell.exec(
            "dumpsys activity service com.miui.powerkeeper/.statemachine.PowerStateMachineService 2>/dev/null | grep -m1 'fpsconfig mPrivGames='"
        ).stdout.trim()
        val activeNow = afterLine.contains("$packageName=120")
        val ok = if (enable) activeNow || res.isSuccess else !activeNow || res.isSuccess
        DebugLogger.ok("Gaming", "PowerKeeper 120Hz $packageName -> enable=$enable active=$activeNow")
        return ok
    }

    suspend fun restorePowerKeeper120HzIfManaged() {
        val p = gamingPrefs()
        val managed = p.getStringSet(KEY_PK_MANAGED_GAMES, emptySet()).orEmpty()
        if (managed.isEmpty()) return
        val origCsv = p.getString(KEY_PK_ORIG_PRIV, "").orEmpty()
        val sb = StringBuilder()
        sb.appendLine("am broadcast -a com.xiaomi.joyose.HIGH_FPS_LIST --esal high_fps_list \"$origCsv\" >/dev/null 2>&1")
        sb.appendLine("setprop $FPS_PROP false 2>/dev/null")
        shell.exec(sb.toString())
        p.edit().remove(KEY_PK_MANAGED_GAMES).apply()
        DebugLogger.ok("Gaming", "PowerKeeper 120Hz restored to original baseline")
    }

    suspend fun toggleMtkGameDriver(packageName: String, enable: Boolean): Boolean {
        val ugdSupported = shell.exec("settings get global SUPPORT_UGD").stdout.trim() == "true"
        val current = shell.exec("settings get global updatable_driver_production_opt_in_apps").stdout
            .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toMutableSet()
        if (enable) current.add(packageName) else current.remove(packageName)
        val joined = current.joinToString(",")
        val ok = if (ugdSupported || current.isNotEmpty() || !enable) {
            shell.exec("settings put global updatable_driver_production_opt_in_apps '$joined'").isSuccess
        } else true
        syncPerfProcGameList(listOf(packageName), remove = !enable)
        DebugLogger.ok("Gaming", "GameProtect $packageName -> enable=$enable ugd=$ugdSupported (ok=$ok)")
        return ok
    }

    suspend fun enableMtkGameDriverForAll(packages: List<String>): Boolean {
        val ugdSupported = shell.exec("settings get global SUPPORT_UGD").stdout.trim() == "true"
        val ok = if (ugdSupported) {
            val existing = shell.exec("settings get global updatable_driver_production_opt_in_apps").stdout
                .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toMutableSet()
            existing.addAll(packages)
            shell.exec("settings put global updatable_driver_production_opt_in_apps '${existing.joinToString(",")}'").isSuccess
        } else {
            true
        }
        syncPerfProcGameList(packages, remove = false)
        cleanTurboSchedBloatOnly()
        return ok
    }

    /**
     * Adds or removes installed games/emulators in HyperOS native perf_proc_game_List
     * (preserving existing stock entries) without colliding with fpsgo/magt v3.
     */
    private suspend fun syncPerfProcGameList(packages: List<String>, remove: Boolean = false) {
        if (packages.isEmpty()) return
        val existing = shell.exec("settings get system perf_proc_game_List").stdout
            .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toMutableList()
        if (remove) {
            existing.removeAll(packages.toSet())
        } else {
            packages.forEach { pkg ->
                if (pkg !in existing) existing.add(pkg)
            }
        }
        val joined = existing.joinToString(",")
        shell.exec("settings put system perf_proc_game_List '$joined'")
        DebugLogger.ok("Gaming", "perf_proc_game_List sincronizado (${existing.size} juegos, remove=$remove)")
    }

    /**
     * Cleans only commercial bloatware from system.turbo_sched_core_app_list while leaving
     * TurboSched v2 dedicated to Top-20 interactive UI apps (never injects heavy games).
     */
    private suspend fun cleanTurboSchedBloatOnly() {
        val raw = shell.exec("settings get system turbo_sched_core_app_list").stdout.trim()
        val sep = if (raw.contains(":")) ":" else ","
        val cleaned = raw.split(",", ":")
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "null" && it !in TURBO_SCHED_BLOAT }
        val joined = cleaned.joinToString(sep)
        shell.exec("settings put system turbo_sched_core_app_list '$joined'")
        DebugLogger.ok("Gaming", "turbo_sched_core_app_list purgado sin mezclar juegos (${cleaned.size} apps UI)")
    }

    suspend fun toggleFixedPerformanceMode(enable: Boolean): Boolean {
        val res = shell.exec("cmd power set-fixed-performance-mode-enabled $enable")
        DebugLogger.info("Gaming", "FixedPerformanceMode -> $enable (exit=${res.exitCode})")
        return res.isSuccess
    }

    private fun gamingPrefs() = context.getSharedPreferences(GAMING_PREFS, Context.MODE_PRIVATE)

    private fun loadLocalVipSet(): Set<String> =
        gamingPrefs().getStringSet(KEY_SSRU_VIP_PKGS, emptySet())?.toSet().orEmpty()

    private fun saveLocalVipSet(set: Set<String>) {
        gamingPrefs().edit().putStringSet(KEY_SSRU_VIP_PKGS, set.toSet()).apply()
    }

    fun clearLocalVipState() {
        saveLocalVipSet(emptySet())
    }

    suspend fun toggleSsruVip(packageName: String, enable: Boolean): Boolean {
        val state = if (enable) "true" else "default"
        val cmd = if (enable) {
            "cmd ssru set-vip 0 $packageName $state && cmd ssru recharge-wakelock 0 $packageName 300000 2>/dev/null || true"
        } else {
            "cmd ssru set-vip 0 $packageName $state"
        }
        val res = shell.exec(cmd)
        val ok = res.isSuccess && !res.combinedOutput.contains("Unknown command", ignoreCase = true)
        if (ok) {
            val cur = loadLocalVipSet().toMutableSet()
            if (enable) cur.add(packageName) else cur.remove(packageName)
            saveLocalVipSet(cur)
        }
        DebugLogger.ok("Gaming", "SSRU VIP $packageName -> $state (ok=$ok)")
        return ok
    }

    suspend fun toggleOneTapGameMode(
        enable: Boolean,
        gamePackages: List<String>,
        hasSsru: Boolean,
        hasDropCaches: Boolean
    ): Pair<Boolean, Int> {
        return if (enable) {
            val freedMb = if (hasDropCaches) purgeKernelPageCache().second else 0
            val perfOk = toggleFixedPerformanceMode(true)
            if (hasSsru && gamePackages.isNotEmpty()) {
                val sb = StringBuilder()
                gamePackages.forEach { pkg ->
                    sb.appendLine("cmd ssru set-vip 0 $pkg true 2>/dev/null")
                    sb.appendLine("cmd ssru recharge-wakelock 0 $pkg 300000 2>/dev/null")
                }
                shell.exec(sb.toString())
                saveLocalVipSet(loadLocalVipSet() + gamePackages)
            }
            perfOk to freedMb
        } else {
            val perfOk = toggleFixedPerformanceMode(false)
            if (hasSsru) {
                shell.exec("cmd ssru clear-vip 2>/dev/null")
                clearLocalVipState()
            }
            perfOk to 0
        }
    }

    suspend fun setExtraDim(enable: Boolean): Boolean {
        val v = if (enable) "1" else "0"
        val res = shell.exec("settings put secure reduce_bright_colors_activated $v")
        DebugLogger.ok("Display", "ExtraDim -> $v (exit=${res.exitCode})")
        return res.isSuccess
    }

    suspend fun purgeKernelPageCache(): Pair<Boolean, Int> {
        val script = """
            _b=${'$'}(grep -m1 '^MemFree:' /proc/meminfo | awk '{print ${'$'}2}')
            sync 2>/dev/null
            setprop perf.drop_caches 3
            _rc=${'$'}?
            sleep 1
            setprop perf.drop_caches 0 2>/dev/null
            _a=${'$'}(grep -m1 '^MemFree:' /proc/meminfo | awk '{print ${'$'}2}')
            echo "${'$'}_b|${'$'}_a|${'$'}_rc"
        """.trimIndent()
        val res = shell.exec(script)
        val parts = res.stdout.trim().lines().lastOrNull().orEmpty().split("|")
        val beforeKb = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val afterKb = parts.getOrNull(1)?.toLongOrNull() ?: 0L
        val rc = parts.getOrNull(2)?.toIntOrNull() ?: res.exitCode
        val freedMb = (((afterKb - beforeKb) / 1024L).toInt()).coerceAtLeast(0)
        DebugLogger.ok("Gaming", "perf.drop_caches=3 -> +${freedMb} MB MemFree (rc=$rc)")
        return (rc == 0) to freedMb
    }

    suspend fun toggleAngleForPackage(packageName: String, enable: Boolean): Boolean {
        val pkgs = shell.exec("settings get global angle_gl_driver_selection_pkgs").stdout
            .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toMutableList()
        val vals = shell.exec("settings get global angle_gl_driver_selection_values").stdout
            .split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }.toMutableList()

        val map = linkedMapOf<String, String>()
        pkgs.forEachIndexed { idx, pkg ->
            map[pkg] = vals.getOrElse(idx) { "default" }
        }
        if (enable) {
            map[packageName] = "angle"
        } else {
            map.remove(packageName)
        }
        val newPkgs = map.keys.joinToString(",")
        val newVals = map.values.joinToString(",")
        val res = shell.exec(
            """
            settings put global angle_gl_driver_selection_pkgs '$newPkgs'
            settings put global angle_gl_driver_selection_values '$newVals'
            """.trimIndent()
        )
        return res.isSuccess
    }

    suspend fun applyCmdGameProfile(packageName: String, downscale: String, fps: Int): Pair<Boolean, String> {
        if (downscale == "disable" && fps >= 120) {
            // Clear Mode 4 interventions completely so fpsgo / magt v3 / ADPF run 100% natively
            val res = shell.exec("cmd game reset $packageName && cmd game mode standard $packageName")
            if (!res.isSuccess && res.exitCode == 255) {
                return false to "Esta app no declara categoría de juego en Android; cmd game solo aplica a juegos oficiales."
            }
            return res.isSuccess to "Restaurado a Nativo 100 % (sin intervención cmd game)."
        }
        val normalizedDownscale = if (downscale == "0.90") "0.9" else downscale
        val dsArg = if (normalizedDownscale == "disable") "--downscale disable" else "--downscale $normalizedDownscale"
        val res = shell.exec("cmd game set --mode 4 $dsArg --fps $fps $packageName && cmd game mode custom $packageName")
        if (!res.isSuccess && res.exitCode == 255) {
            return false to "Esta app no declara categoría de juego en Android; cmd game solo aplica a juegos oficiales."
        }
        return res.isSuccess to res.combinedOutput.ifBlank {
            "Perfil aplicado ($downscale · $fps FPS)."
        }
    }

    suspend fun prepareGameSession(game: GameEntry): Pair<Boolean, Int> {
        val protectOk = toggleMtkGameDriver(game.packageName, true)
        val (purgeOk, freedMb) = purgeKernelPageCache()
        return (protectOk || purgeOk) to freedMb
    }

    suspend fun runFstrimAndArtCleanup(): String {
        val cleanup = shell.exec("pm art cleanup")
        val fstrim = shell.exec("sm fstrim")
        val idleMaint = shell.exec("sm idle-maint run")
        val freedLine = cleanup.combinedOutput.ifBlank { "ART OK" }
        val trimLine = if (fstrim.isSuccess) "sm fstrim OK" else "sm fstrim: ${fstrim.stderr.take(60)}"
        val maintLine = if (idleMaint.isSuccess) "idle-maint OK" else "idle-maint: ${idleMaint.stderr.take(60)}"
        DebugLogger.ok("Storage", "$freedLine | $trimLine | $maintLine")
        return "$freedLine · $trimLine · $maintLine"
    }

    suspend fun disableMemoryExtension(): Boolean {
        return shell.exec("settings put global isExternalRamOn 0").isSuccess
    }

    suspend fun removeGhostUser999(): Pair<Boolean, String> {
        val res = shell.exec("pm remove-user 999")
        return res.isSuccess to res.combinedOutput.ifBlank { "Usuario fantasma 999 eliminado." }
    }

    suspend fun loadCompiledAppsStatus(): List<CompiledAppInfo> {
        val pm = context.packageManager
        val userApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
            .take(40)

        val sb = StringBuilder()
        userApps.forEach { app ->
            val p = app.packageName
            sb.appendLine("echo \"$p|\$(dumpsys package $p | grep -m1 'arm64:' | sed 's/.*\\[status=//;s/\\].*//')\"")
        }
        val out = shell.exec(sb.toString()).stdout
        val map = out.lines().filter { it.contains("|") }.associate {
            it.substringBefore("|") to it.substringAfter("|").trim().ifBlank { "native" }
        }
        return userApps.map { app ->
            CompiledAppInfo(
                packageName = app.packageName,
                label = pm.getApplicationLabel(app).toString(),
                status = map[app.packageName] ?: "verify"
            )
        }
    }

    suspend fun compilePackage(packageName: String, mode: String): Pair<Boolean, String> {
        val res = shell.exec("cmd package compile -m $mode -f $packageName")
        return res.isSuccess to res.combinedOutput.ifBlank { "Compilado ($mode)." }
    }
}
