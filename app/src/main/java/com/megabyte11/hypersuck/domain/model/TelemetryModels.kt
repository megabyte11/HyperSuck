package com.megabyte11.hypersuck.domain.model

data class TelemetrySample(
    val timestampMs: Long,
    val batteryTempC: Float,
    val ramAvailableMb: Int,
    val runningServices: Int
)

data class DeviceTelemetry(
    val deviceModel: String = "Desconocido",
    val osVersion: String = "HyperOS",
    val androidVersion: String = "",
    val kernelVersion: String = "",
    val batteryLevel: Int = 0,
    val batteryTempC: Float = 0f,
    val cpuTempC: Float = 0f,
    val memTotalMb: Int = 0,
    val memAvailableMb: Int = 0,
    val swapTotalMb: Int = 0,
    val swapFreeMb: Int = 0,
    val runningServicesCount: Int = 0,
    val ufsLatencyMs: Int = -1,
    val dataFreePercent: Int = -1,
    val batteryHealthPercent: Int = -1,
    val isMemoryExtensionOn: Boolean = false,
    val autoSyncEnabled: Boolean = false,
    val hasGhostUser999: Boolean = false,
    val privateDnsMode: String = "off",
    val privateDnsHost: String = "",
    val screenTimeoutMs: Int = 120000,
    val animationRate: Int = 1,
    val lockedAppsRaw: String = "",
    val thermalHeadroom30s: Float = -1f,
    val socName: String = "",
    val gpuName: String = "",
    val storageType: String = "UFS",
    val refreshRateMode: Int = 0,
    val userRefreshRate: Int = 120,
    val fixedPerformanceMode: Boolean = false,
    val restrictBackgroundEnabled: Boolean = false,
    val skinTempC: Float = 0f,
    val paTempC: Float = 0f,
    val cpuFreqsMhz: List<Int> = emptyList(),
    val psiIoAvg10: Float = -1f,
    val turboSchedActive: Boolean = false,
    val greezerActive: Boolean = false,
    val smartPowerActive: Boolean = false,
    val extraDimEnabled: Boolean = false,
    val dataTotalGb: Float = 0f,
    val dataFreeGb: Float = 0f,
    val storageAppsGb: Float = 0f,
    val storageMediaGb: Float = 0f,
    val storageOtherGb: Float = 0f,
    val bootId: String = "",
    val bootCount: Int = 0
) {
    val memUsedPercent: Int
        get() = if (memTotalMb > 0) (((memTotalMb - memAvailableMb) * 100f) / memTotalMb).toInt() else 0

    val isCoolAndHealthy: Boolean
        get() = batteryTempC in 1f..38.0f

    val thermalMarginPercent: Int
        get() = if (thermalHeadroom30s >= 0f) ((1f - thermalHeadroom30s).coerceIn(0f, 1f) * 100f).toInt() else -1
}

data class JoyoseLiveInfo(
    val installedVersion: String = "No detectado",
    val cloudVersion: String = "N/A",
    val thermalThresholdRaw: String = "44°C",
    val rtEnabled: Boolean = false,
    val gtrEnabled: Boolean = false,
    val fpsgoRunning: Boolean = false,
    val magtVersion: String = "N/A",
    val turboSchedV2: Boolean = false,
    val mtkGameDriverInstalled: Boolean = false,
    val angleInstalled: Boolean = false,
    val highFpsGamesCount: Int = 0,
    val gfxDriverPackage: String = ""
)

data class WakeupEntry(
    val packageName: String,
    val wakeups: Int,
    val runningTime: String,
    val appLabel: String = "",
    val isSystemApp: Boolean = false
)

data class PendingJobEntry(
    val packageName: String,
    val jobCount: Int,
    val appLabel: String = "",
    val isSystemApp: Boolean = false,
    val isBackgroundRestricted: Boolean = false
)

data class BackgroundAuditReport(
    val wakeups: List<WakeupEntry> = emptyList(),
    val totalPeriodicSyncs: Int = 0,
    val pendingJobs: List<PendingJobEntry> = emptyList(),
    val auditedAtMs: Long = 0L
)

data class AppUpdateInfo(
    val latestTag: String,
    val releaseUrl: String,
    val releaseNotes: String
)

data class CompiledAppInfo(
    val packageName: String,
    val label: String,
    val status: String
)

data class DeviceCapabilities(
    val apfVersion: Int = 4,
    val supportedRefreshRates: List<Int> = listOf(120, 90, 60),
    val hasSsruService: Boolean = false,
    val hasStepCounterService: Boolean = false,
    val hasPerfDropCaches: Boolean = true,
    val hasPowerKeeper: Boolean = false,
    val probed: Boolean = false
) {
    val supports90Hz: Boolean get() = supportedRefreshRates.any { it in 85..95 }
    val supports120Hz: Boolean get() = supportedRefreshRates.any { it >= 115 }
    val supportsApfV6Offloads: Boolean get() = apfVersion >= 6
}

data class DiagnosticSnapshot(
    val memAvailableMb: Int = 0,
    val pendingJobsCount: Int = 0,
    val runningServicesCount: Int = 0,
    val batteryTempC: Float = 0f,
    val cpuTempC: Float = 0f,
    val activeTweaksCount: Int = 0,
    val totalTweaksCount: Int = 0,
    val ufsLatencyMs: Int = -1,
    val dataFreeGb: Float = 0f
)

data class BeforeAfterReport(
    val actionTitle: String,
    val before: DiagnosticSnapshot,
    val after: DiagnosticSnapshot,
    val timestampMs: Long = System.currentTimeMillis()
)
