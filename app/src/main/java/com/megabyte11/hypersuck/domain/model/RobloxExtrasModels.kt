package com.megabyte11.hypersuck.domain.model

data class RobloxExtrasState(
    val isLoaded: Boolean = false,
    val hasPowerKeeper: Boolean = false,
    val isPowerKeeper120HzActive: Boolean = false,
    val hasActiveJsonFile: Boolean = false,
    val activeJsonFlagCount: Int = 0,
    val fastStrapDaemonDetected: Boolean = false,
    // User toggles (persisted in SharedPreferences)
    val unlock120HzHyperOs: Boolean = false,
    val uncapFps: Boolean = false,
    val unlockFpsInSettings: Boolean = false,
    val fpsCounter: Boolean = false,
    /** 0 = Native (off), 1440 = ~1080p (Recommended POCO X7 Pro), 921 = ~720p (Max FPS/Cool) */
    val dynamicResKiloPixels: Int = 0,
    val hqShadersExcludedGpus: Boolean = false,
    val unblockVulkan: Boolean = false,
    val moreWorkerThreads: Boolean = false,
    val ultraDrawDistance: Boolean = false,
    val fasterGameLoading: Boolean = false,
    val networkPhysicsSmoothing: Boolean = false,
    val fastRamMeshCache: Boolean = false,
    val smartOcclusionHsr: Boolean = false,
    val disableDpiDownscaling: Boolean = false,
    val fixGamepadCursor: Boolean = false,
    val performanceMode: Boolean = false,
    val adaptiveResolution: Boolean = false,
    val adaptiveQualityMaxFps: Boolean = false
) {
    val activeFastFlagTogglesCount: Int
        get() = listOf(
            uncapFps,
            unlockFpsInSettings,
            fpsCounter,
            dynamicResKiloPixels > 0,
            hqShadersExcludedGpus,
            unblockVulkan,
            moreWorkerThreads,
            ultraDrawDistance,
            fasterGameLoading,
            networkPhysicsSmoothing,
            fastRamMeshCache,
            smartOcclusionHsr,
            disableDpiDownscaling,
            fixGamepadCursor,
            performanceMode,
            adaptiveResolution,
            adaptiveQualityMaxFps
        ).count { it }

    fun withOptimalPreset(): RobloxExtrasState = copy(
        unlock120HzHyperOs = true,
        uncapFps = true,
        unlockFpsInSettings = true,
        performanceMode = true,
        adaptiveResolution = true,
        adaptiveQualityMaxFps = true,
        dynamicResKiloPixels = 1440,
        fastRamMeshCache = true,
        smartOcclusionHsr = true,
        moreWorkerThreads = true,
        fasterGameLoading = true,
        networkPhysicsSmoothing = true,
        hqShadersExcludedGpus = false,
        unblockVulkan = false,
        ultraDrawDistance = false,
        disableDpiDownscaling = false
    )
}
