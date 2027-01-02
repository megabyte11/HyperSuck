package com.megabyte11.hypersuck.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.model.BackgroundAuditReport
import com.megabyte11.hypersuck.domain.model.DeviceCapabilities
import com.megabyte11.hypersuck.domain.model.DeviceTelemetry
import com.megabyte11.hypersuck.domain.model.DiagnosticSnapshot
import com.megabyte11.hypersuck.domain.model.JoyoseLiveInfo
import com.megabyte11.hypersuck.domain.model.PendingJobEntry
import com.megabyte11.hypersuck.domain.model.WakeupEntry
import java.util.concurrent.ConcurrentHashMap

class SystemTelemetryRepository(
    private val context: Context,
    private val shell: ShizukuShellClient
) {
    private val appMetaCache = ConcurrentHashMap<String, Pair<String, Boolean>>()

    private fun resolveAppMeta(packageName: String): Pair<String, Boolean> {
        appMetaCache[packageName]?.let { return it }
        val resolved = runCatching {
            if (packageName == "android") {
                "Android System" to true
            } else {
                val pm = context.packageManager
                val info = pm.getApplicationInfo(packageName, 0)
                val label = pm.getApplicationLabel(info).toString().ifBlank { packageName }
                val isCore = packageName in CORE_SYSTEM_PACKAGES ||
                    CORE_SYSTEM_PREFIXES.any { packageName.startsWith(it) } ||
                    ((info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        pm.getLaunchIntentForPackage(packageName) == null)
                label to isCore
            }
        }.getOrElse {
            val isCore = packageName in CORE_SYSTEM_PACKAGES ||
                CORE_SYSTEM_PREFIXES.any { packageName.startsWith(it) }
            val fallbackLabel = if (packageName == "android") "Android System" else packageName
            fallbackLabel to isCore
        }
        appMetaCache[packageName] = resolved
        return resolved
    }

    suspend fun readTelemetry(): DeviceTelemetry {
        val script = """
            echo "MODEL=${'$'}(getprop ro.product.marketname)"
            echo "MODEL_FALLBACK=${'$'}(getprop ro.product.model)"
            echo "OS=${'$'}(getprop ro.mi.os.version.incremental)"
            echo "ANDROID=${'$'}(getprop ro.build.version.release)"
            echo "KERNEL=${'$'}(uname -r)"
            echo "BAT_LVL=${'$'}(dumpsys battery | grep -m1 'level:' | awk '{print ${'$'}2}')"
            echo "BAT_TEMP=${'$'}(dumpsys battery | grep -m1 'temperature:' | awk '{print ${'$'}2}')"
            echo "CPU_TEMP=${'$'}(dumpsys thermalservice | grep 'Temperature{.*mName=CPU,' | tail -n1 | sed 's/.*mValue=//;s/,.*//')"
            echo "SKIN_TEMP=${'$'}(dumpsys thermalservice | grep 'Temperature{.*mName=SKIN,' | tail -n1 | sed 's/.*mValue=//;s/,.*//')"
            echo "PA_TEMP=${'$'}(dumpsys thermalservice | grep 'Temperature{.*mName=POWER_AMPLIFIER,' | tail -n1 | sed 's/.*mValue=//;s/,.*//')"
            echo "CPU_FREQS=${'$'}(cat /sys/devices/system/cpu/cpu[0-7]/cpufreq/scaling_cur_freq 2>/dev/null | tr '\n' ' ')"
            echo "PSI_IO=${'$'}(grep -m1 '^some ' /proc/pressure/io 2>/dev/null | sed 's/.*avg10=//;s/ .*//')"
            echo "TURBO_ON=${'$'}(dumpsys turbosched 2>/dev/null | grep -qiE 'enable.*true|local\.enable_v2.*true' && echo 1 || getprop persist.sys.turbosched.enable_v2 | grep -q true && echo 1 || echo 0)"
            echo "GREEZER_ON=${'$'}(dumpsys greezer 2>/dev/null | grep -m1 'enable=' | grep -q 'true' && echo 1 || echo 0)"
            echo "SMARTPWR_ON=${'$'}(dumpsys smartpower 2>/dev/null | grep -qiE 'smart power|enable.*true' && echo 1 || echo 0)"
            echo "MEM_TOTAL=${'$'}(grep -m1 'MemTotal:' /proc/meminfo | awk '{print ${'$'}2}')"
            echo "MEM_AVAIL=${'$'}(grep -m1 'MemAvailable:' /proc/meminfo | awk '{print ${'$'}2}')"
            echo "SWAP_TOTAL=${'$'}(grep -m1 'SwapTotal:' /proc/meminfo | awk '{print ${'$'}2}')"
            echo "SWAP_FREE=${'$'}(grep -m1 'SwapFree:' /proc/meminfo | awk '{print ${'$'}2}')"
            echo "SERVICES=${'$'}(dumpsys activity services | grep -c 'ServiceRecord{')"
            _DS=${'$'}(dumpsys diskstats 2>/dev/null | head -n 18)
            echo "UFS_LAT=${'$'}(echo "${'$'}_DS" | grep -m1 'Latency:' | sed 's/.*Latency: //;s/ms.*//')"
            echo "DATA_FREE=${'$'}(echo "${'$'}_DS" | grep -m1 'Data-Free:' | sed 's/.*= //;s/%.*//')"
            echo "DATA_FREE_K=${'$'}(echo "${'$'}_DS" | grep -m1 'Data-Free:' | sed 's/.*: //;s/K .*//')"
            echo "DATA_TOTAL_K=${'$'}(echo "${'$'}_DS" | grep -m1 'Data-Free:' | sed 's/.* \/ //;s/K .*//')"
            echo "APP_B=${'$'}(echo "${'$'}_DS" | grep -m1 '^App Size:' | awk '{print ${'$'}3}')"
            echo "APPDATA_B=${'$'}(echo "${'$'}_DS" | grep -m1 '^App Data Size:' | awk '{print ${'$'}4}')"
            echo "APPCACHE_B=${'$'}(echo "${'$'}_DS" | grep -m1 '^App Cache Size:' | awk '{print ${'$'}4}')"
            echo "PHOTOS_B=${'$'}(echo "${'$'}_DS" | grep -m1 '^Photos Size:' | awk '{print ${'$'}3}')"
            echo "VIDEOS_B=${'$'}(echo "${'$'}_DS" | grep -m1 '^Videos Size:' | awk '{print ${'$'}3}')"
            echo "AUDIO_B=${'$'}(echo "${'$'}_DS" | grep -m1 '^Audio Size:' | awk '{print ${'$'}3}')"
            echo "DL_B=${'$'}(echo "${'$'}_DS" | grep -m1 '^Downloads Size:' | awk '{print ${'$'}3}')"
            echo "SOH=${'$'}(settings get secure pc_sec_user0_ui_soh)"
            echo "EXT_RAM=${'$'}(settings get global isExternalRamOn)"
            echo "AUTOSYNC=${'$'}(dumpsys content | grep -m1 'Auto sync:' | sed 's/.*u0=//;s/ .*//')"
            echo "USER999=${'$'}(pm list users | grep -c 'UserInfo{999:')"
            echo "DNS_MODE=${'$'}(settings get global private_dns_mode)"
            echo "DNS_HOST=${'$'}(settings get global private_dns_specifier)"
            echo "TIMEOUT=${'$'}(settings get system screen_off_timeout)"
            echo "ANIM=${'$'}(settings get system miui_home_animation_rate)"
            echo "LOCKED=${'$'}(settings get system locked_apps)"
            echo "HEADROOM=${'$'}(cmd thermalservice headroom 30 2>/dev/null | sed 's/.*: //')"
            echo "SOC=${'$'}(getprop ro.soc.model)"
            echo "SOC_FB=${'$'}(getprop ro.board.platform)"
            echo "GPU=${'$'}(dumpsys SurfaceFlinger 2>/dev/null | grep -m1 'GLES:' | sed 's/.*GLES: *[^,]*, *//;s/,.*//')"
            echo "UFS_SPEC=${'$'}(cat /sys/devices/platform/soc/*.ufshc/spec_version /sys/class/scsi_host/*/spec_version /sys/block/sda/device/spec_version 2>/dev/null | head -n1)"
            echo "UFS_PROP=${'$'}(getprop ro.boot.ufs)"
            echo "STORAGE=${'$'}(getprop ro.boot.boot_devices | grep -qiE 'ufs' && echo UFS || { getprop ro.boot.bootdevice | grep -qi emmc && echo eMMC || echo UFS; })"
            echo "REFRESH_MODE=${'$'}(_sf=${'$'}(settings get system is_smart_fps); if [ \"${'$'}_sf\" = \"0\" ]; then echo 1; else echo 0; fi)"
            echo "USER_REFRESH=${'$'}(_ur=${'$'}(settings get system user_refresh_rate); if [ -n \"${'$'}_ur\" ] && [ \"${'$'}_ur\" != \"null\" ]; then echo \"${'$'}_ur\"; else settings get secure miui_refresh_rate; fi)"
            echo "RESTRICT_BG=${'$'}(cmd netpolicy get restrict-background 2>/dev/null | grep -qi 'enabled' && echo 1 || echo 0)"
            echo "EXTRA_DIM=${'$'}(settings get secure reduce_bright_colors_activated)"
            echo "BOOT_ID=${'$'}(cat /proc/sys/kernel/random/boot_id 2>/dev/null)"
            echo "BOOT_CNT=${'$'}(settings get global boot_count 2>/dev/null)"
        """.trimIndent()

        val result = shell.exec(script)
        if (!result.isSuccess && result.stdout.isBlank()) return DeviceTelemetry()

        val map = result.stdout.lines()
            .filter { it.contains("=") }
            .associate {
                val idx = it.indexOf('=')
                it.substring(0, idx).trim() to it.substring(idx + 1).trim()
            }

        val marketName = map["MODEL"].orEmpty().ifBlank { map["MODEL_FALLBACK"].orEmpty().ifBlank { "Android" } }
        val rawBatTemp = map["BAT_TEMP"]?.toFloatOrNull() ?: 0f
        val batTempC = if (rawBatTemp > 100f) rawBatTemp / 10f else rawBatTemp
        val cpuTempC = map["CPU_TEMP"]?.toFloatOrNull() ?: 0f
        val skinTempC = map["SKIN_TEMP"]?.toFloatOrNull() ?: 0f
        val paTempC = map["PA_TEMP"]?.toFloatOrNull() ?: 0f
        val cpuFreqsMhz = map["CPU_FREQS"].orEmpty()
            .split(Regex("\\s+"))
            .mapNotNull { it.toIntOrNull()?.div(1000) }
            .filter { it > 0 }
        val psiIoAvg10 = map["PSI_IO"]?.trim()?.toFloatOrNull() ?: -1f
        val dataTotalGb = (map["DATA_TOTAL_K"]?.trim()?.toLongOrNull() ?: 0L) / 1048576f
        val dataFreeGb = (map["DATA_FREE_K"]?.trim()?.toLongOrNull() ?: 0L) / 1048576f
        val usedGb = (dataTotalGb - dataFreeGb).coerceAtLeast(0f)
        val rawAppsGb = ((map["APP_B"]?.trim()?.toLongOrNull() ?: 0L) +
            (map["APPDATA_B"]?.trim()?.toLongOrNull() ?: 0L) +
            (map["APPCACHE_B"]?.trim()?.toLongOrNull() ?: 0L)) / 1073741824f
        val rawMediaGb = ((map["PHOTOS_B"]?.trim()?.toLongOrNull() ?: 0L) +
            (map["VIDEOS_B"]?.trim()?.toLongOrNull() ?: 0L) +
            (map["AUDIO_B"]?.trim()?.toLongOrNull() ?: 0L) +
            (map["DL_B"]?.trim()?.toLongOrNull() ?: 0L)) / 1073741824f
        val storageAppsGb = rawAppsGb.coerceAtMost(usedGb)
        val storageMediaGb = rawMediaGb.coerceAtMost((usedGb - storageAppsGb).coerceAtLeast(0f))
        val storageOtherGb = (usedGb - storageAppsGb - storageMediaGb).coerceAtLeast(0f)

        val ufsSpec = map["UFS_SPEC"].orEmpty().ifBlank { map["UFS_PROP"].orEmpty() }.lowercase()
        val resolvedStorageType = when {
            ufsSpec.contains("0400") || ufsSpec.startsWith("4.0") || ufsSpec == "400" -> "UFS 4.0"
            ufsSpec.contains("0310") || ufsSpec.startsWith("3.1") || ufsSpec == "310" -> "UFS 3.1"
            ufsSpec.contains("0300") || ufsSpec.startsWith("3.0") || ufsSpec == "300" -> "UFS 3.0"
            ufsSpec.contains("0220") || ufsSpec.startsWith("2.2") || ufsSpec == "220" -> "UFS 2.2"
            ufsSpec.contains("0210") || ufsSpec.startsWith("2.1") || ufsSpec == "210" -> "UFS 2.1"
            else -> map["STORAGE"].orEmpty().ifBlank { "UFS" }
        }

        return DeviceTelemetry(
            deviceModel = marketName,
            osVersion = map["OS"].orEmpty().ifBlank { "HyperOS" },
            androidVersion = map["ANDROID"].orEmpty(),
            kernelVersion = map["KERNEL"].orEmpty().substringBefore("-android").ifBlank { map["KERNEL"].orEmpty() },
            batteryLevel = map["BAT_LVL"]?.toIntOrNull() ?: 0,
            batteryTempC = batTempC,
            cpuTempC = cpuTempC,
            memTotalMb = (map["MEM_TOTAL"]?.toLongOrNull() ?: 0L).div(1024).toInt(),
            memAvailableMb = (map["MEM_AVAIL"]?.toLongOrNull() ?: 0L).div(1024).toInt(),
            swapTotalMb = (map["SWAP_TOTAL"]?.toLongOrNull() ?: 0L).div(1024).toInt(),
            swapFreeMb = (map["SWAP_FREE"]?.toLongOrNull() ?: 0L).div(1024).toInt(),
            runningServicesCount = map["SERVICES"]?.toIntOrNull() ?: 0,
            ufsLatencyMs = map["UFS_LAT"]?.trim()?.toIntOrNull() ?: -1,
            dataFreePercent = map["DATA_FREE"]?.trim()?.toIntOrNull() ?: -1,
            batteryHealthPercent = map["SOH"]?.toIntOrNull() ?: -1,
            isMemoryExtensionOn = map["EXT_RAM"] == "1",
            autoSyncEnabled = map["AUTOSYNC"] == "true",
            hasGhostUser999 = (map["USER999"]?.toIntOrNull() ?: 0) > 0,
            privateDnsMode = map["DNS_MODE"].orEmpty().ifBlank { "off" },
            privateDnsHost = map["DNS_HOST"].orEmpty().let { if (it == "null") "" else it },
            screenTimeoutMs = map["TIMEOUT"]?.toIntOrNull() ?: 120000,
            animationRate = map["ANIM"]?.toIntOrNull() ?: 1,
            lockedAppsRaw = map["LOCKED"].orEmpty(),
            thermalHeadroom30s = map["HEADROOM"]?.trim()?.toFloatOrNull() ?: -1f,
            socName = map["SOC"].orEmpty().ifBlank { map["SOC_FB"].orEmpty() },
            gpuName = map["GPU"].orEmpty(),
            storageType = resolvedStorageType,
            refreshRateMode = map["REFRESH_MODE"]?.toIntOrNull() ?: 0,
            userRefreshRate = map["USER_REFRESH"]?.toIntOrNull() ?: 120,
            restrictBackgroundEnabled = map["RESTRICT_BG"] == "1",
            skinTempC = skinTempC,
            paTempC = paTempC,
            cpuFreqsMhz = cpuFreqsMhz,
            psiIoAvg10 = psiIoAvg10,
            turboSchedActive = map["TURBO_ON"] == "1",
            greezerActive = map["GREEZER_ON"] == "1",
            smartPowerActive = map["SMARTPWR_ON"] == "1",
            extraDimEnabled = map["EXTRA_DIM"] == "1",
            dataTotalGb = dataTotalGb,
            dataFreeGb = dataFreeGb,
            storageAppsGb = storageAppsGb,
            storageMediaGb = storageMediaGb,
            storageOtherGb = storageOtherGb,
            bootId = map["BOOT_ID"].orEmpty().trim(),
            bootCount = map["BOOT_CNT"]?.trim()?.toIntOrNull() ?: 0
        )
    }

    suspend fun readQuickDiagnosticSnapshot(
        activeTweaks: Int,
        totalTweaks: Int,
        includeDisk: Boolean = false
    ): DiagnosticSnapshot {
        val diskBlock = if (includeDisk) {
            """
            _DS=${'$'}(dumpsys diskstats 2>/dev/null | head -n 12)
            echo "UFS_LAT=${'$'}(echo "${'$'}_DS" | grep -m1 'Latency:' | sed 's/.*Latency: //;s/ms.*//')"
            echo "DATA_FREE_K=${'$'}(echo "${'$'}_DS" | grep -m1 'Data-Free:' | sed 's/.*: //;s/K .*//')"
            """.trimIndent()
        } else ""
        val script = """
            echo "MEM_AVAIL=${'$'}(grep -m1 'MemAvailable:' /proc/meminfo | awk '{print ${'$'}2}')"
            echo "JOBS=${'$'}(dumpsys jobscheduler 2>/dev/null | grep -c '^  JOB ')"
            echo "SERVICES=${'$'}(dumpsys activity services 2>/dev/null | grep -c 'ServiceRecord{')"
            echo "BAT_TEMP=${'$'}(dumpsys battery | grep -m1 'temperature:' | awk '{print ${'$'}2}')"
            echo "CPU_TEMP=${'$'}(dumpsys thermalservice | grep 'Temperature{.*mName=CPU,' | tail -n1 | sed 's/.*mValue=//;s/,.*//')"
            $diskBlock
        """.trimIndent()
        val result = shell.exec(script)
        val map = result.stdout.lines()
            .filter { it.contains("=") }
            .associate {
                val idx = it.indexOf('=')
                it.substring(0, idx).trim() to it.substring(idx + 1).trim()
            }
        val rawBatTemp = map["BAT_TEMP"]?.toFloatOrNull() ?: 0f
        val batTempC = if (rawBatTemp > 100f) rawBatTemp / 10f else rawBatTemp
        return DiagnosticSnapshot(
            memAvailableMb = (map["MEM_AVAIL"]?.toLongOrNull() ?: 0L).div(1024L).toInt(),
            pendingJobsCount = map["JOBS"]?.toIntOrNull() ?: 0,
            runningServicesCount = map["SERVICES"]?.toIntOrNull() ?: 0,
            batteryTempC = batTempC,
            cpuTempC = map["CPU_TEMP"]?.toFloatOrNull() ?: 0f,
            activeTweaksCount = activeTweaks,
            totalTweaksCount = totalTweaks,
            ufsLatencyMs = if (includeDisk) (map["UFS_LAT"]?.trim()?.toIntOrNull() ?: -1) else -1,
            dataFreeGb = if (includeDisk) ((map["DATA_FREE_K"]?.trim()?.toLongOrNull() ?: 0L) / 1048576f) else 0f
        )
    }

    suspend fun probeDeviceCapabilities(): DeviceCapabilities {
        val script = """
            echo "APF_VER=${'$'}(dumpsys network_stack 2>/dev/null | grep -m1 -oE 'apfVersionSupported:?[[:space:]]*[0-9]+' | grep -oE '[0-9]+')"
            echo "HZ_LIST=${'$'}(dumpsys display 2>/dev/null | grep -m1 'mSupportedRefreshRates=' | sed 's/.*\[//;s/\].*//')"
            echo "HAS_SSRU=${'$'}(dumpsys ssru 2>/dev/null | grep -m1 '^Switch:' | grep -q '1' && echo 1 || echo 0)"
            echo "HAS_STEP=${'$'}(service check miui_step_counter_service 2>/dev/null | grep -q 'not found' && echo 0 || echo 1)"
            echo "HAS_DROP=${'$'}(grep -q 'perf\.drop_caches' /system/etc/selinux/plat_property_contexts 2>/dev/null && echo 1 || echo 0)"
            echo "HAS_PK=${'$'}(dumpsys activity service com.miui.powerkeeper/.statemachine.PowerStateMachineService 2>/dev/null | grep -q 'fpsconfig mPrivGames=' && echo 1 || echo 0)"
        """.trimIndent()
        val result = shell.exec(script)
        if (!result.isSuccess && result.stdout.isBlank()) return DeviceCapabilities()
        val map = result.stdout.lines().filter { it.contains("=") }.associate {
            val idx = it.indexOf('=')
            it.substring(0, idx).trim() to it.substring(idx + 1).trim()
        }
        val apfVer = map["APF_VER"]?.toIntOrNull() ?: 4
        val rates = map["HZ_LIST"].orEmpty()
            .split(",")
            .mapNotNull { it.trim().toFloatOrNull()?.let { f -> kotlin.math.round(f).toInt() } }
            .distinct()
            .sortedDescending()
            .ifEmpty { listOf(120, 90, 60) }
        return DeviceCapabilities(
            apfVersion = apfVer,
            supportedRefreshRates = rates,
            hasSsruService = map["HAS_SSRU"] == "1",
            hasStepCounterService = map["HAS_STEP"] == "1",
            hasPerfDropCaches = map["HAS_DROP"] == "1",
            hasPowerKeeper = map["HAS_PK"] == "1",
            probed = true
        )
    }

    /**
     * Ultra-light ~90ms read for the 8s silent foreground poll (skips heavy diskstats/pm/content dumps).
     */
    suspend fun readTelemetryLite(previous: DeviceTelemetry): DeviceTelemetry {
        val script = """
            echo "BAT_LVL=${'$'}(dumpsys battery | grep -m1 'level:' | awk '{print ${'$'}2}')"
            echo "BAT_TEMP=${'$'}(dumpsys battery | grep -m1 'temperature:' | awk '{print ${'$'}2}')"
            echo "CPU_TEMP=${'$'}(dumpsys thermalservice | grep 'Temperature{.*mName=CPU,' | tail -n1 | sed 's/.*mValue=//;s/,.*//')"
            echo "CPU_FREQS=${'$'}(cat /sys/devices/system/cpu/cpu[0-7]/cpufreq/scaling_cur_freq 2>/dev/null | tr '\n' ' ')"
            echo "MEM_AVAIL=${'$'}(grep -m1 'MemAvailable:' /proc/meminfo | awk '{print ${'$'}2}')"
            echo "SWAP_FREE=${'$'}(grep -m1 'SwapFree:' /proc/meminfo | awk '{print ${'$'}2}')"
            echo "SERVICES=${'$'}(dumpsys activity services | grep -c 'ServiceRecord{')"
            echo "HEADROOM=${'$'}(cmd thermalservice headroom 30 2>/dev/null | sed 's/.*: //')"
        """.trimIndent()
        val result = shell.exec(script)
        if (!result.isSuccess && result.stdout.isBlank()) return previous
        val map = result.stdout.lines().filter { it.contains("=") }.associate {
            val idx = it.indexOf('=')
            it.substring(0, idx).trim() to it.substring(idx + 1).trim()
        }
        val rawBatTemp = map["BAT_TEMP"]?.toFloatOrNull() ?: (previous.batteryTempC * 10f)
        val batTempC = if (rawBatTemp > 100f) rawBatTemp / 10f else rawBatTemp
        val cpuFreqsMhz = map["CPU_FREQS"].orEmpty()
            .split(Regex("\\s+"))
            .mapNotNull { it.toIntOrNull()?.div(1000) }
            .filter { it > 0 }
        return previous.copy(
            batteryLevel = map["BAT_LVL"]?.toIntOrNull() ?: previous.batteryLevel,
            batteryTempC = batTempC,
            cpuTempC = map["CPU_TEMP"]?.toFloatOrNull() ?: previous.cpuTempC,
            memAvailableMb = (map["MEM_AVAIL"]?.toLongOrNull()?.div(1024)?.toInt()) ?: previous.memAvailableMb,
            swapFreeMb = (map["SWAP_FREE"]?.toLongOrNull()?.div(1024)?.toInt()) ?: previous.swapFreeMb,
            runningServicesCount = map["SERVICES"]?.toIntOrNull() ?: previous.runningServicesCount,
            thermalHeadroom30s = map["HEADROOM"]?.trim()?.toFloatOrNull() ?: previous.thermalHeadroom30s,
            cpuFreqsMhz = if (cpuFreqsMhz.isNotEmpty()) cpuFreqsMhz else previous.cpuFreqsMhz
        )
    }

    suspend fun readJoyoseLiveInfo(): JoyoseLiveInfo {
        val script = """
            echo "J_VER=${'$'}(dumpsys package com.xiaomi.joyose | grep -m1 'versionName=' | sed 's/.*versionName=//')"
            J_DUMP=${'$'}(dumpsys activity service com.xiaomi.joyose 2>/dev/null)
            echo "CLOUD=${'$'}(echo "${'$'}J_DUMP" | grep -m1 'the Cloud Version is' | sed 's/.*is //')"
            echo "THRESH=${'$'}(echo "${'$'}J_DUMP" | grep -m1 'mRecommendPerfThresh:' | sed 's/.*: //')"
            echo "RT=${'$'}(echo "${'$'}J_DUMP" | grep -m1 'rt enable:' | sed 's/.*: //')"
            echo "GTR=${'$'}(echo "${'$'}J_DUMP" | grep -m1 'gtr:' | sed 's/.*: //')"
            HFPS=${'$'}(echo "${'$'}J_DUMP" | grep -m1 'highFPSList:')
            echo "HFPS_CNT=${'$'}(echo "${'$'}HFPS" | tr ',' '\n' | grep -c ':')"
            echo "FPSGO=${'$'}(getprop init.svc.fpsgo)"
            echo "MAGT=${'$'}(getprop ro.vendor.magt.mtk_magt_version)"
            echo "TURBO=${'$'}(getprop persist.sys.turbosched.enable_v2)"
            UGD_SUP=${'$'}(settings get global SUPPORT_UGD)
            GFX_DRV=${'$'}(getprop ro.gfx.driver.0)
            INSTALLED_DRV=${'$'}(pm list packages -a 2>/dev/null | grep -m1 -i 'gamedriver' | sed 's/package://')
            DRV_APK=${'$'}(if [ -n "${'$'}INSTALLED_DRV" ]; then dumpsys package "${'$'}INSTALLED_DRV" 2>/dev/null | grep -m1 'codePath=' | sed 's/.*codePath=//'; fi)
            DRV_BYTES=0
            if [ -n "${'$'}DRV_APK" ]; then
              REAL_APK=${'$'}(find "${'$'}DRV_APK" -maxdepth 1 -name '*.apk' 2>/dev/null | head -n1)
              if [ -n "${'$'}REAL_APK" ]; then DRV_BYTES=${'$'}(wc -c < "${'$'}REAL_APK" 2>/dev/null || echo 0); fi
            fi
            if [ "${'$'}UGD_SUP" = "true" ] && [ "${'$'}DRV_BYTES" -gt 65536 ]; then
              echo "GFX_DRV=${'$'}{INSTALLED_DRV:-${'$'}GFX_DRV}"
              echo "MTK_DRV=1"
            else
              echo "GFX_DRV=Nativo (/vendor)"
              echo "MTK_DRV=0"
            fi
            echo "ANGLE=${'$'}(pm list packages com.android.angle | grep -c angle)"
        """.trimIndent()

        val result = shell.exec(script)
        if (!result.isSuccess && result.stdout.isBlank()) return JoyoseLiveInfo()

        val map = result.stdout.lines()
            .filter { it.contains("=") }
            .associate {
                val idx = it.indexOf('=')
                it.substring(0, idx).trim() to it.substring(idx + 1).trim()
            }

        val threshRaw = map["THRESH"].orEmpty().substringBefore("#").ifBlank { "44" }
        return JoyoseLiveInfo(
            installedVersion = map["J_VER"].orEmpty().ifBlank { "No detectado" },
            cloudVersion = map["CLOUD"].orEmpty().ifBlank { "Sin respuesta" },
            thermalThresholdRaw = "${threshRaw}°C",
            rtEnabled = map["RT"] == "true",
            gtrEnabled = map["GTR"] == "true",
            fpsgoRunning = map["FPSGO"] == "running",
            magtVersion = map["MAGT"].orEmpty().let { if (it.isBlank()) "N/A" else "v$it" },
            turboSchedV2 = map["TURBO"] == "true",
            mtkGameDriverInstalled = (map["MTK_DRV"]?.toIntOrNull() ?: 0) > 0,
            angleInstalled = (map["ANGLE"]?.toIntOrNull() ?: 0) > 0,
            highFpsGamesCount = map["HFPS_CNT"]?.toIntOrNull() ?: 0,
            gfxDriverPackage = map["GFX_DRV"].orEmpty()
        )
    }

    suspend fun readBackgroundAuditReport(): BackgroundAuditReport {
        val script = """
            echo "<<<WAKEUPS>>>"
            dumpsys alarm 2>/dev/null | awk '/Alarm Stats:/,0' | grep -E "^  (u0a[0-9]+|[0-9]+|system):" | sed 's/^  //;s/:${'$'}//'
            echo "<<<SYNCS>>>"
            dumpsys content 2>/dev/null | grep -c '] PERIODIC'
            echo "<<<JOBS>>>"
            dumpsys jobscheduler 2>/dev/null | grep -E "^  JOB "
        """.trimIndent()
        val res = shell.exec(script)
        if (!res.isSuccess && res.stdout.isBlank()) {
            return BackgroundAuditReport(auditedAtMs = System.currentTimeMillis())
        }

        val wakeupMap = mutableMapOf<String, WakeupEntry>()
        var totalSyncs = 0
        val jobCounts = mutableMapOf<String, Int>()
        var section = ""

        val wakeupRegex = Regex("^[^:]+:(\\S+)\\s+(\\S+)\\s+running,\\s+(\\d+)\\s+wakeups")

        res.stdout.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when (line) {
                "<<<WAKEUPS>>>" -> section = "W"
                "<<<SYNCS>>>" -> section = "S"
                "<<<JOBS>>>" -> section = "J"
                else -> when (section) {
                    "W" -> wakeupRegex.find(line)?.let { m ->
                        val pkg = m.groupValues[1]
                        val runTime = m.groupValues[2]
                        val count = m.groupValues[3].toIntOrNull() ?: 0
                        if (count > 0) {
                            val existing = wakeupMap[pkg]
                            if (existing != null) {
                                wakeupMap[pkg] = existing.copy(wakeups = existing.wakeups + count)
                            } else {
                                val (label, isSys) = resolveAppMeta(pkg)
                                wakeupMap[pkg] = WakeupEntry(
                                    packageName = pkg,
                                    wakeups = count,
                                    runningTime = runTime,
                                    appLabel = label,
                                    isSystemApp = isSys
                                )
                            }
                        }
                    }
                    "S" -> line.toIntOrNull()?.let { totalSyncs = it }
                    "J" -> if (line.startsWith("JOB ")) {
                        val pkg = extractJobPackageName(line)
                        if (pkg.isNotBlank()) {
                            jobCounts[pkg] = (jobCounts[pkg] ?: 0) + 1
                        }
                    }
                }
            }
        }

        val topJobPkgs = jobCounts.entries.sortedByDescending { it.value }.take(30).map { it.key }
        val restrictedJobPkgs = if (topJobPkgs.isNotEmpty()) {
            val probe = topJobPkgs.joinToString("\n") { p ->
                "echo \"$p|\$(cmd appops get $p RUN_ANY_IN_BACKGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)\""
            }
            shell.exec(probe).stdout.lineSequence()
                .filter { it.contains("|") }
                .mapNotNull { line ->
                    val pkg = line.substringBefore("|").trim()
                    val mode = line.substringAfter("|").trim()
                    if (mode == "ignore" || mode == "deny") pkg else null
                }
                .toSet()
        } else emptySet()

        val jobs = jobCounts.entries
            .map { (pkg, cnt) ->
                val (label, isSys) = resolveAppMeta(pkg)
                PendingJobEntry(
                    packageName = pkg,
                    jobCount = cnt,
                    appLabel = label,
                    isSystemApp = isSys,
                    isBackgroundRestricted = pkg in restrictedJobPkgs
                )
            }
            .sortedByDescending { it.jobCount }

        return BackgroundAuditReport(
            wakeups = wakeupMap.values.sortedByDescending { it.wakeups },
            totalPeriodicSyncs = totalSyncs,
            pendingJobs = jobs,
            auditedAtMs = System.currentTimeMillis()
        )
    }

    suspend fun cancelPackageJobs(packageName: String): Boolean {
        val res = shell.exec("cmd jobscheduler cancel -u 0 $packageName")
        return res.isSuccess
    }

    suspend fun containAndClearJobs(packageName: String): Boolean {
        val cmd = """
            cmd jobscheduler cancel -u 0 $packageName 2>/dev/null
            am set-standby-bucket $packageName restricted 2>/dev/null
            cmd appops set $packageName RUN_ANY_IN_BACKGROUND ignore 2>/dev/null
            cmd appops set $packageName RUN_IN_BACKGROUND ignore 2>/dev/null
            am force-stop $packageName 2>/dev/null
        """.trimIndent()
        return shell.exec(cmd).isSuccess
    }

    suspend fun cleanSafePendingJobs(jobs: List<PendingJobEntry>): Int {
        val targets = jobs.filter { job ->
            !job.isSystemApp &&
                !job.isBackgroundRestricted &&
                job.packageName !in com.megabyte11.hypersuck.domain.catalog.DebloatCatalog.CRITICAL_BOOTLOOP_PACKAGES &&
                job.packageName !in AppContainmentRepository.PROTECTED_CRITICAL_PACKAGES
        }
        if (targets.isEmpty()) return 0
        val cmd = targets.joinToString("\n") { "cmd jobscheduler cancel -u 0 ${it.packageName} 2>/dev/null" }
        shell.exec(cmd)
        return targets.size
    }

    private fun extractJobPackageName(jobLine: String): String {
        val tok = jobLine.substringAfterLast(' ').trim()
        if (tok.isBlank()) return ""
        val beforeSlash = tok.substringBefore('/').substringAfterLast('@').trim()
        if (beforeSlash.contains('.')) return beforeSlash
        val afterColon = tok.substringAfterLast(':').trim()
        if (afterColon == "android" || afterColon.contains('.')) return afterColon
        return "android"
    }

    companion object {
        private val CORE_SYSTEM_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.google.android.gms",
            "com.xiaomi.xmsf",
            "com.miui.securitycenter",
            "com.miui.powerkeeper",
            "com.android.settings",
            "com.android.phone",
            "com.android.bluetooth",
            "com.android.permissioncontroller",
            "com.android.verifier",
            "com.google.android.permissioncontroller",
            "com.google.android.verifier",
            "com.google.android.as",
            "com.google.android.aicore",
            "com.xiaomi.joyose",
            "com.miui.aod",
            "com.miui.daemon"
        )
        private val CORE_SYSTEM_PREFIXES = listOf(
            "com.android.providers.",
            "com.android.networkstack",
            "com.google.android.networkstack",
            "com.google.android.providers."
        )
    }
}
