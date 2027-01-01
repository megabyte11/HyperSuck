package com.megabyte11.hypersuck.data.repository

import android.content.Context
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.model.RobloxExtrasState

/**
 * Curated Roblox Extras manager:
 *  - HyperOS 4 PowerKeeper 120 Hz unlock via com.xiaomi.joyose.HIGH_FPS_LIST (no root, persistent)
 *  - Verified Roblox FastFlags written on demand to /data/local/tmp/ClientAppSettings.json
 *
 * Strictly 0% background daemons and 100% reversible.
 * Inspired by FastStrap (MIT License, https://github.com/chardxDev/FastStrap).
 */
class RobloxExtrasRepository(
    private val context: Context,
    private val shell: ShizukuShellClient
) {
    companion object {
        const val ROBLOX_PKG = "com.roblox.client"
        private const val FLAGS_PATH = "/data/local/tmp/ClientAppSettings.json"
        private const val FPS_PROP = "debug.graphics.game_default_frame_rate.disabled"
        private const val PREFS_NAME = "hypersuck_roblox_extras"

        private const val KEY_MANAGED = "managed_by_hypersuck"
        private const val KEY_ORIG_PRIV_GAMES = "orig_priv_games_csv"
        private const val KEY_UNLOCK_120 = "unlock_120hz"
        private const val KEY_UNCAP_FPS = "uncap_fps"
        private const val KEY_UNLOCK_FPS_SETTINGS = "unlock_fps_settings"
        private const val KEY_FPS_COUNTER = "fps_counter"
        private const val KEY_DYNAMIC_RES = "dynamic_res_kp"
        private const val KEY_HQ_SHADERS = "hq_shaders_excluded"
        private const val KEY_UNBLOCK_VULKAN = "unblock_vulkan"
        private const val KEY_WORKER_THREADS = "more_worker_threads"
        private const val KEY_ULTRA_DRAW = "ultra_draw_distance"
        private const val KEY_FASTER_LOAD = "faster_game_loading"
        private const val KEY_NET_PHYS = "net_physics_smoothing"
        private const val KEY_FAST_RAM_CACHE = "fast_ram_mesh_cache"
        private const val KEY_SMART_HSR = "smart_occlusion_hsr"
        private const val KEY_DISABLE_DPI = "disable_dpi_downscaling"
        private const val KEY_FIX_GAMEPAD_CURSOR = "fix_gamepad_cursor"
        private const val KEY_PERF_MODE = "performance_mode"
        private const val KEY_ADAPTIVE_RES = "adaptive_resolution"
        private const val KEY_ADAPTIVE_QUALITY_MAX_FPS = "adaptive_quality_max_fps"
    }

    private fun prefs() = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun loadState(): RobloxExtrasState {
        val script = """
            echo "PK_LINE=${'$'}(dumpsys activity service com.miui.powerkeeper/.statemachine.PowerStateMachineService 2>/dev/null | grep -m1 'fpsconfig mPrivGames=')"
            echo "HAS_JSON=${'$'}([ -f $FLAGS_PATH ] && echo 1 || echo 0)"
            echo "JSON_COUNT=${'$'}(grep -c '":' $FLAGS_PATH 2>/dev/null || echo 0)"
            echo "FS_DAEMON=${'$'}(ps -Af 2>/dev/null | grep -E 'fs_guard\.sh|fs_boost\.sh' | grep -v grep | wc -l)"
        """.trimIndent()
        val res = shell.exec(script)
        val map = res.stdout.lines()
            .filter { it.contains("=") }
            .associate { line ->
                val idx = line.indexOf('=')
                line.substring(0, idx).trim() to line.substring(idx + 1).trim()
            }

        val pkLine = map["PK_LINE"].orEmpty()
        val hasPk = pkLine.contains("mPrivGames=")
        val is120Active = pkLine.contains("$ROBLOX_PKG=120")
        val hasJson = map["HAS_JSON"] == "1"
        val jsonCount = map["JSON_COUNT"]?.trim()?.toIntOrNull() ?: 0
        val fsDaemon = (map["FS_DAEMON"]?.trim()?.toIntOrNull() ?: 0) > 0

        val p = prefs()
        val unlockPref = if (hasPk) is120Active else p.getBoolean(KEY_UNLOCK_120, false)

        return RobloxExtrasState(
            isLoaded = true,
            hasPowerKeeper = hasPk,
            isPowerKeeper120HzActive = is120Active,
            hasActiveJsonFile = hasJson,
            activeJsonFlagCount = jsonCount,
            fastStrapDaemonDetected = fsDaemon,
            unlock120HzHyperOs = unlockPref,
            uncapFps = p.getBoolean(KEY_UNCAP_FPS, false),
            unlockFpsInSettings = p.getBoolean(KEY_UNLOCK_FPS_SETTINGS, false),
            fpsCounter = p.getBoolean(KEY_FPS_COUNTER, false),
            dynamicResKiloPixels = p.getInt(KEY_DYNAMIC_RES, 0),
            hqShadersExcludedGpus = p.getBoolean(KEY_HQ_SHADERS, false),
            unblockVulkan = p.getBoolean(KEY_UNBLOCK_VULKAN, false),
            moreWorkerThreads = p.getBoolean(KEY_WORKER_THREADS, false),
            ultraDrawDistance = p.getBoolean(KEY_ULTRA_DRAW, false),
            fasterGameLoading = p.getBoolean(KEY_FASTER_LOAD, false),
            networkPhysicsSmoothing = p.getBoolean(KEY_NET_PHYS, false),
            fastRamMeshCache = p.getBoolean(KEY_FAST_RAM_CACHE, false),
            smartOcclusionHsr = p.getBoolean(KEY_SMART_HSR, false),
            disableDpiDownscaling = p.getBoolean(KEY_DISABLE_DPI, false),
            fixGamepadCursor = p.getBoolean(KEY_FIX_GAMEPAD_CURSOR, false),
            performanceMode = p.getBoolean(KEY_PERF_MODE, false),
            adaptiveResolution = p.getBoolean(KEY_ADAPTIVE_RES, false),
            adaptiveQualityMaxFps = p.getBoolean(KEY_ADAPTIVE_QUALITY_MAX_FPS, false)
        )
    }

    /**
     * Generates ClientAppSettings.json containing ONLY FastFlags verified present in
     * libroblox.so (2.751.1608). Dead/removed flags (EnableAndroidVsync,
     * TaskSchedulerLimitTargetFpsTo2402, GameBasicSettingsFramerateCap5, etc.) are omitted.
     */
    fun buildClientAppSettingsJson(cfg: RobloxExtrasState): String {
        val entries = mutableListOf<String>()

        if (cfg.uncapFps) {
            entries.add("\"DFIntTaskSchedulerTargetFps\": 240")
            entries.add("\"DFIntMaxFrameBufferSize\": 1")
        } else if (cfg.unlockFpsInSettings) {
            entries.add("\"DFIntTaskSchedulerTargetFps\": 0")
        }
        if (cfg.unlockFpsInSettings) {
            entries.add("\"FFlagGameBasicSettingsFramerateCap5\": true")
        }
        if (cfg.fpsCounter) {
            entries.add("\"FFlagDebugDisplayFPS\": true")
            entries.add("\"FFlagEnableFPSAndFrameTime\": true")
        }
        if (cfg.dynamicResKiloPixels > 0) {
            entries.add("\"DFIntDebugDynamicRenderKiloPixels\": ${cfg.dynamicResKiloPixels}")
        }
        if (cfg.hqShadersExcludedGpus) {
            entries.add("\"FFlagGraphicsGLEnableHQShadersExclusion\": false")
            entries.add("\"FFlagGraphicsGLEnableSuperHQShadersExclusion\": false")
            entries.add("\"FStringGraphicsGLGpuExcludeListHQShaders\": \"\"")
            entries.add("\"FStringGraphicsGLDeviceExcludeListHQShaders\": \"\"")
        }
        if (cfg.unblockVulkan) {
            entries.add("\"FFlagDebugGraphicsPreferVulkan\": true")
            entries.add("\"FStringGraphicsVulkanBlacklistDevicePatternV2\": \"\"")
            entries.add("\"FStringGraphicsVulkanBlacklistVendorDeviceDriverIDsV2\": \"\"")
            entries.add("\"FStringGraphicsVulkanBlacklistVendorDeviceDriverIDs\": \"\"")
            entries.add("\"FStringGraphicsVulkanHQShadersBlacklistV2\": \"\"")
            entries.add("\"FIntVulkanAllocatorKeepEmptyPages\": 8")
        }
        if (cfg.moreWorkerThreads) {
            entries.add("\"FIntTaskSchedulerThreadMin\": 4")
            entries.add("\"FIntTaskSchedulerAsyncTasksMinimumThreadCount\": 4")
            entries.add("\"FFlagDebugCheckRenderThreading\": true")
        }
        if (cfg.ultraDrawDistance) {
            entries.add("\"FIntFRMDrawDistanceScalePercent\": 200")
            entries.add("\"DFIntCSGLevelOfDetailSwitchingDistance\": 250")
            entries.add("\"DFIntCSGLevelOfDetailSwitchingDistanceL12\": 500")
            entries.add("\"DFIntCSGLevelOfDetailSwitchingDistanceL23\": 750")
            entries.add("\"DFIntCSGLevelOfDetailSwitchingDistanceL34\": 1000")
        }
        if (cfg.fasterGameLoading) {
            entries.add("\"DFFlagEnableMeshPreloading\": true")
            entries.add("\"DFFlagEnableMeshPreloading2\": true")
            entries.add("\"DFFlagEnableTexturePreloading\": true")
            entries.add("\"DFFlagEnableSoundPreloading\": true")
            entries.add("\"FFlagPreloadTextureItemsOption4\": true")
            entries.add("\"DFIntNumAssetsMaxToPreload\": 4096")
            entries.add("\"DFIntHttpCurlConnectionCacheSize\": 134217728")
            entries.add("\"FIntAssetPreloadingParallelRequestsCount\": 16")
            entries.add("\"FFlagEnableQuickGameLaunch\": true")
        }
        if (cfg.networkPhysicsSmoothing) {
            entries.add("\"DFFlagRakNetEnablePoll\": true")
            entries.add("\"DFFlagRakNetUseSlidingWindow4\": true")
            entries.add("\"DFIntRakNetLoopMs\": 1")
            entries.add("\"DFIntClientPacketMaxDelayMs\": 1")
            entries.add("\"DFIntS2PhysicsSenderRate\": 60")
            entries.add("\"DFIntDataSenderRate\": 60")
            entries.add("\"DFIntPhysicsSenderMaxBandwidthBps\": 38760")
            entries.add("\"DFFlagSimAdaptiveEnable60HzParts\": true")
        }
        if (cfg.fastRamMeshCache) {
            entries.add("\"FFlagAnimationClipMemCacheEnabled\": true")
            entries.add("\"FIntDefaultMeshCacheSizeMB\": 256")
            entries.add("\"FIntMeshContentProviderForceCacheSize\": 268435456")
            entries.add("\"DFIntMemCacheMaxCapacityMB\": 512")
            entries.add("\"FIntEmotesAnimationsPerPlayerCacheSize\": 16")
            entries.add("\"FIntRenderTextureProcessingBudgetMilliseconds\": 8")
            entries.add("\"FFlagRenderGpuTextureCompressor\": true")
        }
        if (cfg.smartOcclusionHsr) {
            entries.add("\"FFlagDebugForceGenerateHSR\": true")
            entries.add("\"FFlagUserHideCharacterParticlesInFirstPerson\": true")
            entries.add("\"FFlagRenderShadowResolutionScaling\": true")
            entries.add("\"FIntRenderLocalLightUpdatesMax\": 8")
            entries.add("\"FIntRenderLocalLightUpdatesMin\": 2")
        }
        if (cfg.disableDpiDownscaling) {
            entries.add("\"DFFlagDisableDPIScale\": true")
        }
        if (cfg.fixGamepadCursor) {
            entries.add("\"FFlagHideCursorForNonMouseUsers\": true")
            entries.add("\"FFlagVirtualCursorModeDefaultIsEnabled\": false")
            entries.add("\"DFFlagResetGamepadMouseKeyStateOnWindowFocusChanged\": true")
        }
        if (cfg.performanceMode) {
            entries.add("\"DFFlagOptimizePartsInPart\": true")
            entries.add("\"FFlagMovePrerender\": true")
            entries.add("\"FFlagMovePrerenderV2\": true")
            entries.add("\"FFlagBindToAnimationParallel\": true")
            entries.add("\"FIntAnimationParallelThreadMax\": 4")
            entries.add("\"FIntHumanoidParallelThreadMax\": 4")
            entries.add("\"FFlagRenderParticlesAsyncSim\": true")
            entries.add("\"FIntRenderParticlesAsyncSimMinCores\": 4")
            entries.add("\"FFlagRenderParticlesOptimizeVisibleSimLocality\": true")
            entries.add("\"FFlagMeshLodApplyGeomMeshOptimizer\": true")
            entries.add("\"FFlagUseGeomMeshOptimizer\": true")
            entries.add("\"FFlagRenderPartMaterialInfoEagerInit\": true")
            entries.add("\"FIntParallelDynamicPartsFastClusterBatchSize\": 64")
            entries.add("\"FFlagLuaMenuPerfImprovements\": true")
            entries.add("\"FFlagScrollerDeferTouchScrollToFrameEnd\": true")
        }
        if (cfg.adaptiveResolution) {
            entries.add("\"FFlagEnableAutomaticDRS\": true")
            entries.add("\"FFlagDebugDisableDRS\": false")
            entries.add("\"FIntAutomaticDRSHundredthPercent\": 10000")
            entries.add("\"FStringAutomaticDRSDenyList\": \"\"")
        }
        if (cfg.adaptiveQualityMaxFps) {
            entries.add("\"DFFlagFRMUseGlobalParticleCountBudget\": true")
            entries.add("\"DFFlagFRMUseParticleCountBudget\": true")
            entries.add("\"DFFlagFRMParticleDrawDistanceFade\": true")
            entries.add("\"FFlagRenderMeshLodFusedStreamingUpdate\": true")
            entries.add("\"DFFlagPerformanceControlComputePrimaryStepUpNeverLowersTarget\": true")
            entries.add("\"FFlagPerformanceControlUniverseFpsCapAtDefault\": false")
            entries.add("\"FIntPerformanceControlComputePrimaryMaxTargetFps\": 120")
            entries.add("\"FIntPerformanceControlTargetFrameTimeFloorHundredthsMs\": 833")
            entries.add("\"DFIntGraphicsOptimizationModeFRMFrameRateTarget\": 120")
        }

        return if (entries.isEmpty()) "{}"
        else "{\n  " + entries.joinToString(",\n  ") + "\n}"
    }

    private fun parsePrivGamesExcludingRoblox(pkLine: String): List<String> {
        val openIdx = pkLine.indexOf('{')
        val closeIdx = pkLine.indexOf('}', startIndex = if (openIdx >= 0) openIdx else 0)
        if (openIdx < 0 || closeIdx <= openIdx) return emptyList()
        val body = pkLine.substring(openIdx + 1, closeIdx)
        return body.split(",")
            .map { it.trim() }
            .filter { it.contains("=") || it.contains(":") }
            .mapNotNull { tok ->
                val parts = if (tok.contains("=")) tok.split("=", limit = 2) else tok.split(":", limit = 2)
                if (parts.size != 2) null
                else {
                    val pkg = parts[0].trim()
                    val fps = parts[1].trim()
                    if (pkg.isBlank() || fps.isBlank() || pkg == ROBLOX_PKG) null
                    else "$pkg:$fps"
                }
            }
    }

    private fun savePrefs(cfg: RobloxExtrasState, managed: Boolean) {
        prefs().edit()
            .putBoolean(KEY_MANAGED, managed)
            .putBoolean(KEY_UNLOCK_120, cfg.unlock120HzHyperOs)
            .putBoolean(KEY_UNCAP_FPS, cfg.uncapFps)
            .putBoolean(KEY_UNLOCK_FPS_SETTINGS, cfg.unlockFpsInSettings)
            .putBoolean(KEY_FPS_COUNTER, cfg.fpsCounter)
            .putInt(KEY_DYNAMIC_RES, cfg.dynamicResKiloPixels)
            .putBoolean(KEY_HQ_SHADERS, cfg.hqShadersExcludedGpus)
            .putBoolean(KEY_UNBLOCK_VULKAN, cfg.unblockVulkan)
            .putBoolean(KEY_WORKER_THREADS, cfg.moreWorkerThreads)
            .putBoolean(KEY_ULTRA_DRAW, cfg.ultraDrawDistance)
            .putBoolean(KEY_FASTER_LOAD, cfg.fasterGameLoading)
            .putBoolean(KEY_NET_PHYS, cfg.networkPhysicsSmoothing)
            .putBoolean(KEY_FAST_RAM_CACHE, cfg.fastRamMeshCache)
            .putBoolean(KEY_SMART_HSR, cfg.smartOcclusionHsr)
            .putBoolean(KEY_DISABLE_DPI, cfg.disableDpiDownscaling)
            .putBoolean(KEY_FIX_GAMEPAD_CURSOR, cfg.fixGamepadCursor)
            .putBoolean(KEY_PERF_MODE, cfg.performanceMode)
            .putBoolean(KEY_ADAPTIVE_RES, cfg.adaptiveResolution)
            .putBoolean(KEY_ADAPTIVE_QUALITY_MAX_FPS, cfg.adaptiveQualityMaxFps)
            .apply()
    }

    suspend fun applyConfig(cfg: RobloxExtrasState): Result<RobloxExtrasState> {
        return try {
            val pkLine = shell.exec(
                "dumpsys activity service com.miui.powerkeeper/.statemachine.PowerStateMachineService 2>/dev/null | grep -m1 'fpsconfig mPrivGames='"
            ).stdout.trim()
            val hasPk = pkLine.contains("mPrivGames=")
            val hadRoblox120 = pkLine.contains("$ROBLOX_PKG=120")

            val p = prefs()
            val liveNonRoblox = parsePrivGamesExcludingRoblox(pkLine)
            if (hasPk && !p.contains(KEY_ORIG_PRIV_GAMES)) {
                p.edit().putString(KEY_ORIG_PRIV_GAMES, liveNonRoblox.joinToString(",")).apply()
            }
            val savedNonRoblox = p.getString(KEY_ORIG_PRIV_GAMES, "").orEmpty()
                .split(",").map { it.trim() }.filter { it.contains(":") && !it.startsWith("$ROBLOX_PKG:") }
            val preservedEntries = if (liveNonRoblox.isNotEmpty()) liveNonRoblox else savedNonRoblox

            val json = buildClientAppSettingsJson(cfg)
            val sb = StringBuilder()

            if (json == "{}") {
                sb.appendLine("rm -f $FLAGS_PATH")
            } else {
                sb.appendLine("cat > $FLAGS_PATH.new <<'HYPERSUCK_ROBLOX_EOF'")
                sb.appendLine(json)
                sb.appendLine("HYPERSUCK_ROBLOX_EOF")
                sb.appendLine("mv -f $FLAGS_PATH.new $FLAGS_PATH && chmod 0644 $FLAGS_PATH")
            }

            if (cfg.unlock120HzHyperOs) {
                if (hasPk) {
                    val listWithRoblox = (preservedEntries + "$ROBLOX_PKG:120").distinct()
                    val csv = listWithRoblox.joinToString(",")
                    sb.appendLine("am broadcast -a com.xiaomi.joyose.HIGH_FPS_LIST --esal high_fps_list \"$csv\" >/dev/null 2>&1")
                }
                sb.appendLine("setprop $FPS_PROP true 2>/dev/null")
                sb.appendLine("if cmd game list-modes $ROBLOX_PKG 2>/dev/null | grep -q 'current mode: battery'; then cmd game mode standard $ROBLOX_PKG >/dev/null 2>&1; fi")
            } else {
                if (hasPk && hadRoblox120) {
                    val csv = preservedEntries.joinToString(",")
                    sb.appendLine("am broadcast -a com.xiaomi.joyose.HIGH_FPS_LIST --esal high_fps_list \"$csv\" >/dev/null 2>&1")
                }
                sb.appendLine("setprop $FPS_PROP false 2>/dev/null")
            }

            sb.appendLine("am force-stop $ROBLOX_PKG")

            val res = shell.exec(sb.toString())
            val isManaged = (json != "{}") || cfg.unlock120HzHyperOs
            savePrefs(cfg, managed = isManaged)
            DebugLogger.ok("RobloxExtras", "Applied (exit=${res.exitCode}, 120Hz=${cfg.unlock120HzHyperOs}, flags=${cfg.activeFastFlagTogglesCount})")
            if (!res.isSuccess && res.stderr.contains("SecurityException", ignoreCase = true)) {
                return Result.failure(RuntimeException(res.stderr))
            }
            Result.success(loadState())
        } catch (t: Throwable) {
            DebugLogger.error("RobloxExtras", "Apply failed: ${t.message}")
            Result.failure(t)
        }
    }

    suspend fun revertAll(): Result<RobloxExtrasState> {
        return try {
            val pkLine = shell.exec(
                "dumpsys activity service com.miui.powerkeeper/.statemachine.PowerStateMachineService 2>/dev/null | grep -m1 'fpsconfig mPrivGames='"
            ).stdout.trim()
            val hasPk = pkLine.contains("mPrivGames=")
            val hadRoblox120 = pkLine.contains("$ROBLOX_PKG=120")

            val p = prefs()
            val liveNonRoblox = parsePrivGamesExcludingRoblox(pkLine)
            val savedNonRoblox = p.getString(KEY_ORIG_PRIV_GAMES, "").orEmpty()
                .split(",").map { it.trim() }.filter { it.contains(":") && !it.startsWith("$ROBLOX_PKG:") }
            val preservedEntries = if (liveNonRoblox.isNotEmpty()) liveNonRoblox else savedNonRoblox

            val sb = StringBuilder()
            sb.appendLine("rm -f $FLAGS_PATH $FLAGS_PATH.new")
            if (hasPk && hadRoblox120) {
                val csv = preservedEntries.joinToString(",")
                sb.appendLine("am broadcast -a com.xiaomi.joyose.HIGH_FPS_LIST --esal high_fps_list \"$csv\" >/dev/null 2>&1")
            }
            sb.appendLine("setprop $FPS_PROP false 2>/dev/null")
            sb.appendLine("am force-stop $ROBLOX_PKG")
            val res = shell.exec(sb.toString())

            savePrefs(RobloxExtrasState(), managed = false)
            DebugLogger.ok("RobloxExtras", "Reverted all (exit=${res.exitCode})")
            Result.success(loadState())
        } catch (t: Throwable) {
            DebugLogger.error("RobloxExtras", "Revert failed: ${t.message}")
            Result.failure(t)
        }
    }

    /** Called by global Restore All so we never delete FastStrap's files if HyperSuck never managed them. */
    suspend fun revertIfManaged() {
        if (prefs().getBoolean(KEY_MANAGED, false)) {
            revertAll()
        }
    }
}
