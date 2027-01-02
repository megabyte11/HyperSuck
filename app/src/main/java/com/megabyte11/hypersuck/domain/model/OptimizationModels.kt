package com.megabyte11.hypersuck.domain.model

enum class TweakCategory(val title: String, val subtitle: String) {
    BLE_ECOSYSTEM("BLE y Ecosistema Xiaomi", "Escaneos pasivos, Offline Find, XiaoAi y accesorios"),
    NETWORK_DNS("Red, Radio y DNS Privado", "Datos móviles, 5G dual, Wi-Fi wakeup y bloqueo AdGuard"),
    TELEMETRY_AI("Telemetría, Logs e IA Invasiva", "Reportes de error, raspado de pantalla y Perfetto"),
    DISPLAY_UX("Pantalla, Animaciones e Interfaz", "Tasa adaptativa 60–120 Hz, velocidad launcher y burbujas"),
    ANDROID_ENGINE("Motor Android 17 y Doze", "Auto-restricción abusiva, Phantom Processes y Doze")
}

enum class TweakBackend {
    SETTINGS_GLOBAL,
    SETTINGS_SECURE,
    SETTINGS_SYSTEM,
    DEVICE_CONFIG,
    DEVICE_CONFIG_OVERRIDE,
    SYSPROP,
    DOZE_REMOVE,
    APPOPS_CONTAIN,
    SHELL_ACTION
}

data class TweakItem(
    val id: String,
    val title: String,
    val shortDesc: String,
    val detailedInfo: String,
    val impactNote: String,
    val revertNote: String,
    val category: TweakCategory,
    val backend: TweakBackend,
    val namespace: String = "",
    val key: String,
    val optimizedValue: String,
    val defaultValue: String,
    val resetsOnReboot: Boolean = false,
    val warningNote: String = "",
    val includeInMasterProfile: Boolean = true,
    val requiresApfV6: Boolean = false,
    val requiresStepCounterService: Boolean = false
)

enum class DebloatTier(val label: String, val bannerNote: String) {
    SAFE(
        label = "Verde · Seguro",
        bannerNote = "Telemetría, publicidad y stubs preinstalados. 100 % seguro quitarlos: cero impacto en estabilidad o actualizaciones OTA."
    ),
    CAUTION_ECOSYSTEM(
        label = "Amarillo · Solo sin Ecosistema",
        bannerNote = "IMPORTANTE: Quítalos ÚNICAMENTE si NO usas otros dispositivos Xiaomi (tablet, PC, reloj, Mi Share, Cast) ni herramientas IA de Galería. Si usas ecosistema Xiaomi, déjalos activos."
    ),
    PROTECTED_LOCKED(
        label = "Rojo · Prohibido Tocar",
        bannerNote = "Protegidos con candado anti-bootloop. Controlan térmicas, carga rápida, 120 Hz, seguridad y arranque de HyperOS."
    )
}

data class DebloatEntry(
    val packageName: String,
    val name: String,
    val tier: DebloatTier,
    val whatItDoes: String,
    val ecosystemWarning: String,
    val isInstalled: Boolean = false,
    val isSuspended: Boolean = false,
    val isAppOpsNeutralized: Boolean = false,
    val isCustom: Boolean = false
)

enum class DebloatImportMode { REMOVE, RESTORE }

enum class DebloatInactiveStatus { ALREADY_UNINSTALLED, NOT_PRESENT }

data class DebloatInactiveCandidate(
    val packageName: String,
    val displayName: String,
    val status: DebloatInactiveStatus
)

data class DebloatImportCandidate(
    val packageName: String,
    val displayName: String,
    val isInstalled: Boolean,
    val isCustom: Boolean,
    val isDangerous: Boolean,
    val dangerReasonKey: String = "",
    val catalogWarning: String = "",
    val impactDetailKey: String = "",
    val selected: Boolean = true
)

data class DebloatImportPreview(
    val sourceLabel: String,
    val presetName: String = "",
    val presetDescription: String = "",
    val presetFormatLabel: String = "",
    val mode: DebloatImportMode = DebloatImportMode.REMOVE,
    val safeCandidates: List<DebloatImportCandidate> = emptyList(),
    val riskyCandidates: List<DebloatImportCandidate> = emptyList(),
    val inactiveCandidates: List<DebloatInactiveCandidate> = emptyList(),
    val restoreCandidates: List<DebloatImportCandidate> = emptyList(),
    val selfExcluded: Boolean = false,
    val invalidLineCount: Int = 0
) {
    val hasRisky: Boolean
        get() = mode == DebloatImportMode.REMOVE && riskyCandidates.any { it.isDangerous }
    val riskyCount: Int
        get() = if (mode == DebloatImportMode.REMOVE) riskyCandidates.size else 0
    val selectedSafe: List<DebloatImportCandidate>
        get() = safeCandidates.filter { it.selected }
    val selectedRisky: List<DebloatImportCandidate>
        get() = riskyCandidates.filter { it.selected }
    val selectedCount: Int
        get() = if (mode == DebloatImportMode.REMOVE) {
            selectedSafe.size + selectedRisky.size
        } else {
            restoreCandidates.count { it.selected }
        }
}

enum class ContainmentLevel(val label: String) {
    FREE("Libre"),
    ON_DEMAND_RARE("Bajo demanda (Rare)"),
    STRICT_RESTRICTED("Congelada (Strict)"),
    HIBERNATED("Hibernada")
}

enum class DrainSeverity { NONE, MODERATE, HIGH }

enum class DrainCause { NONE, BG_WAKER, HIDDEN_DRAIN, INSISTENT_PROCESS }

data class AppContainmentItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isProtectedCritical: Boolean,
    val isGame: Boolean,
    val recommendedLevel: ContainmentLevel,
    val currentBgMode: String = "allow",
    val currentWakeLockMode: String = "allow",
    val currentBucket: Int = 10,
    val isInLockedApps: Boolean = false,
    val isNetBlocked: Boolean = false,
    val isHibernated: Boolean = false,
    val isAutoStartBlocked: Boolean = false,
    val isTotalNetBlocked: Boolean = false,
    val isSensorsIdle: Boolean = false,
    val isPrivacyHardened: Boolean = false,
    val isForegroundServiceBlocked: Boolean = false,
    val pendingJobCount: Int = 0,
    val drainScore: Int = 0,
    val drainSeverity: DrainSeverity = DrainSeverity.NONE,
    val drainCause: DrainCause = DrainCause.NONE,
    val fgMinutes: Float = 0f,
    val bgMinutes: Float = 0f,
    val drainBgMah: Float = 0f,
    val drainWakeups: Int = 0,
    val drainActiveServices: Int = 0,
    val drainRamMb: Int = 0,
    val isIgnoredDrainer: Boolean = false
)

data class IntruderAlertItem(
    val packageName: String,
    val label: String,
    val drainScore: Int,
    val cause: DrainCause,
    val fgMinutes: Float,
    val bgMinutes: Float,
    val bgMah: Float,
    val wakeups: Int,
    val pendingJobs: Int,
    val activeServices: Int,
    val ramMb: Int
)

data class GameEntry(
    val packageName: String,
    val label: String,
    val mtkDriverEnabled: Boolean = false,
    val angleEnabled: Boolean = false,
    val gameMode: String = "standard",
    val downscaleInfo: String = "Nativo (100 %)",
    val aotStatus: String = "verify",
    val inTurboSched: Boolean = false,
    val isSsruVip: Boolean = false,
    val isPowerKeeper120Hz: Boolean = false,
    val isInGameTurbo: Boolean = false
)

data class QuickProfile(
    val id: String,
    val name: String,
    val tagline: String,
    val badge: String,
    val whatItDoesList: List<String>,
    val whatItDoesNotTouch: String,
    val tweakIds: List<String>,
    val runPostRebootCleanup: Boolean = false,
    val runStrictContainment: Boolean = false,
    val runStorageTrim: Boolean = false
)

data class MythEntry(
    val claim: String,
    val verdict: String,
    val explanation: String
)

data class InfoDialogContent(
    val title: String,
    val whatItDoes: String,
    val whatItAffects: String,
    val howToRevert: String
)

data class ApkInstallOptions(
    val bypassLowTargetSdk: Boolean = true,
    val reinstall: Boolean = true,
    val allowDowngrade: Boolean = false,
    val grantAllPermissions: Boolean = false,
    val abiOverride: String = ""
)

data class ApkSelectionInfo(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val isSplitArchive: Boolean = false,
    val splitApkCount: Int = 1
)

data class ApkInstallResult(
    val success: Boolean,
    val fileName: String,
    val rawOutput: String,
    val sessionId: String? = null
)

/**
 * The 7 empirically verified distinct Material You theme styles on HyperOS 4 / Android 17.
 */
enum class MaterialYouStyle(val key: String) {
    TONAL_SPOT("TONAL_SPOT"),
    VIBRANT("VIBRANT"),
    EXPRESSIVE("EXPRESSIVE"),
    SPRITZ("SPRITZ"),
    RAINBOW("RAINBOW"),
    FRUIT_SALAD("FRUIT_SALAD"),
    MONOCHROMATIC("MONOCHROMATIC");

    companion object {
        fun fromKey(key: String?): MaterialYouStyle =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: TONAL_SPOT
    }
}

data class MaterialYouState(
    val isCustomPreset: Boolean = false,
    val seedHex: String = "00E5FF",
    val style: MaterialYouStyle = MaterialYouStyle.TONAL_SPOT,
    val colorSource: String = "home_wallpaper",
    val rawJson: String = ""
)
