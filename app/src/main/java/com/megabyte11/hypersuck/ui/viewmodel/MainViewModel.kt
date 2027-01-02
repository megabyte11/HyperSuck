package com.megabyte11.hypersuck.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.megabyte11.hypersuck.HyperSuckApp
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuEngineMode
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.core.update.UpdateChecker
import com.megabyte11.hypersuck.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MainUiState(
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING,
    val shizukuEngineMode: ShizukuEngineMode = ShizukuEngineMode.NONE,
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val telemetryHistory: List<TelemetrySample> = emptyList(),
    val joyoseInfo: JoyoseLiveInfo = JoyoseLiveInfo(),
    val tweakStates: Map<String, Boolean> = emptyMap(),
    val debloatList: List<DebloatEntry> = emptyList(),
    val isDebloatSelectionMode: Boolean = false,
    val selectedDebloatPackages: Set<String> = emptySet(),
    val debloatImportPreview: DebloatImportPreview? = null,
    val containmentApps: List<AppContainmentItem> = emptyList(),
    val gamesList: List<GameEntry> = emptyList(),
    val compiledApps: List<CompiledAppInfo> = emptyList(),
    val hasBackup: Boolean = false,
    val backupDate: String? = null,
    val activeInfoSheet: InfoDialogContent? = null,
    val activeProfilePreview: QuickProfile? = null,
    val showDebugConsole: Boolean = false,
    val liveAutoAuditEnabled: Boolean = true,
    val isSilentAuditing: Boolean = false,
    val showCelebrationMascot: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val backgroundAudit: BackgroundAuditReport = BackgroundAuditReport(),
    val batteryTracker: BatteryTrackerUiState = BatteryTrackerUiState(),
    val fixedPerformanceMode: Boolean = false,
    val capabilities: DeviceCapabilities = DeviceCapabilities(),
    val oneTapGameMode: Boolean = false,
    val robloxExtras: RobloxExtrasState = RobloxExtrasState(),
    val showRobloxExtrasSheet: Boolean = false,
    val highSeverityIntruders: List<IntruderAlertItem> = emptyList(),
    val lastDashboardDelta: BeforeAfterReport? = null,
    val lastDiskDelta: BeforeAfterReport? = null,
    val resetVolatileTweakIds: List<String> = emptyList(),
    val didDetectReboot: Boolean = false,
    val showApkInstallerSheet: Boolean = false,
    val selectedApkInfo: ApkSelectionInfo? = null,
    val lastApkInstallResult: ApkInstallResult? = null,
    val apkUsbInstallEnabled: Boolean? = null,
    val isCheckingApkUsbInstall: Boolean = false,
    val showMaterialYouSheet: Boolean = false,
    val materialYouState: MaterialYouState = MaterialYouState()
)

class MainViewModel(private val app: HyperSuckApp) : ViewModel() {

    private val _state = MutableStateFlow(
        MainUiState(
            hasBackup = app.optimizationRepository.hasBackup(),
            backupDate = app.optimizationRepository.backupDate()
        )
    )
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private var celebrationJob: Job? = null

    init {
        viewModelScope.launch {
            app.shizukuClient.status.collect { status ->
                if (status != ShizukuStatus.CONNECTED) {
                    celebrationJob?.cancel()
                    _state.update { it.copy(shizukuStatus = status, showCelebrationMascot = false) }
                } else {
                    _state.update { it.copy(shizukuStatus = status) }
                    refreshDashboardAndTweaks()
                }
            }
        }
        viewModelScope.launch {
            app.shizukuClient.engineMode.collect { mode ->
                _state.update { it.copy(shizukuEngineMode = mode) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val saved = app.batteryTrackerRepository.loadSavedCycles()
            if (saved.isNotEmpty()) {
                _state.update { cur ->
                    cur.copy(
                        batteryTracker = cur.batteryTracker.copy(
                            cycles = saved,
                            selectedCycleId = cur.batteryTracker.selectedCycleId ?: saved.first().id
                        )
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val upd = UpdateChecker.checkLatestRelease()
            if (upd != null) {
                _state.update { it.copy(availableUpdate = upd) }
            }
        }
    }

    fun dismissUpdateBanner() = _state.update { it.copy(availableUpdate = null) }

    fun requestShizukuConnect() = app.shizukuClient.requestPermissionOrConnect()

    fun forceDirectEngineConnect() = app.shizukuClient.connectBestEngine(preferDirect = true)

    fun openDebugConsole() = _state.update { it.copy(showDebugConsole = true) }

    fun closeDebugConsole() = _state.update { it.copy(showDebugConsole = false) }

    fun toggleLiveAutoAudit() {
        _state.update { it.copy(liveAutoAuditEnabled = !it.liveAutoAuditEnabled) }
    }

    /**
     * Gentle silent background-of-foreground telemetry poll (every 8s) with ZERO modal spinner
     * and ZERO execution when app is minimized (driven by foreground LaunchedEffect).
     */
    suspend fun runForegroundLiveAuditLoop() {
        while (true) {
            delay(8_000L)
            val st = _state.value
            if (st.shizukuStatus == ShizukuStatus.CONNECTED && st.liveAutoAuditEnabled && !st.isBusy && !st.isSilentAuditing) {
                silentRefreshTelemetryOnly()
            }
        }
    }

    private suspend fun silentRefreshTelemetryOnly() {
        _state.update { it.copy(isSilentAuditing = true) }
        try {
            val prev = _state.value.telemetry
            val telemetry = if (prev.memTotalMb > 0) {
                app.telemetryRepository.readTelemetryLite(prev)
            } else {
                app.telemetryRepository.readTelemetry()
            }
            val sample = TelemetrySample(
                timestampMs = System.currentTimeMillis(),
                batteryTempC = telemetry.batteryTempC,
                ramAvailableMb = telemetry.memAvailableMb,
                runningServices = telemetry.runningServicesCount
            )
            _state.update { cur ->
                cur.copy(
                    telemetry = telemetry,
                    telemetryHistory = (cur.telemetryHistory + sample).takeLast(18)
                )
            }
        } catch (_: Throwable) {
            // Silent poll never interrupts UI
        } finally {
            _state.update { it.copy(isSilentAuditing = false) }
        }
    }

    fun getShizukuDiagnostics(): String = app.shizukuClient.diagnosticsSummary()

    fun runDebugSelfTest() {
        viewModelScope.launch {
            DebugLogger.info("SelfTest", app.shizukuClient.diagnosticsSummary())
            val res = app.shizukuClient.exec("id && getprop ro.product.model && getprop ro.mi.os.version.incremental")
            if (res.isSuccess) {
                DebugLogger.ok("SelfTest", res.stdout.replace("\n", " | "))
                _snackbar.tryEmit("Test OK: ${res.stdout.lines().firstOrNull().orEmpty()}")
            } else {
                DebugLogger.error("SelfTest", "exit=${res.exitCode} err=${res.stderr}")
                _snackbar.tryEmit("Test falló: ${res.stderr.take(80)}")
            }
        }
    }

    fun disconnectShizuku() {
        app.shizukuClient.unbindUserService()
        _snackbar.tryEmit(app.languageManager.currentStrings.value.str("vm_shizuku_off"))
    }

    fun showInfo(info: InfoDialogContent) {
        _state.update { it.copy(activeInfoSheet = info) }
    }

    fun dismissInfo() {
        _state.update { it.copy(activeInfoSheet = null) }
    }

    fun openProfilePreview(profile: QuickProfile) {
        _state.update { it.copy(activeProfilePreview = profile) }
    }

    fun closeProfilePreview() {
        _state.update { it.copy(activeProfilePreview = null) }
    }

    private fun s(key: String, vararg args: Any): String =
        app.languageManager.currentStrings.value.str(key, *args)

    fun dismissDashboardDelta() = _state.update { it.copy(lastDashboardDelta = null) }

    fun dismissDiskDelta() = _state.update { it.copy(lastDiskDelta = null) }

    private fun syncRebootAndVolatileState(
        telemetry: DeviceTelemetry,
        tweaks: Map<String, Boolean>,
        caps: DeviceCapabilities
    ): Pair<List<String>, Boolean> {
        val prevBootId = app.snapshotManager.getLastBootId()
        val curBootId = telemetry.bootId
        val rebooted = curBootId.isNotBlank() && !prevBootId.isNullOrBlank() && prevBootId != curBootId
        if (curBootId.isNotBlank()) {
            app.snapshotManager.saveLastBootId(curBootId)
        }
        val visibleVolatile = com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog
            .visibleTweaks(caps)
            .filter { it.resetsOnReboot }
        if (!app.snapshotManager.hasSeededVolatileTweaks()) {
            val activeVolatileIds = visibleVolatile.filter { tweaks[it.id] == true }.map { it.id }
            app.snapshotManager.markVolatileTweaksEnabled(activeVolatileIds)
            app.snapshotManager.markVolatileTweaksSeeded()
        }
        val tracked = app.snapshotManager.loadTrackedVolatileTweaks()
        val resetIds = visibleVolatile
            .map { it.id }
            .filter { id -> id in tracked && tweaks[id] == false }
        val showRebootFlag = (rebooted || _state.value.didDetectReboot) && resetIds.isNotEmpty()
        return resetIds to showRebootFlag
    }

    fun refreshDashboardAndTweaks() = runBusy(s("vm_auditing_device")) {
        val caps = if (!_state.value.capabilities.probed) {
            app.telemetryRepository.probeDeviceCapabilities()
        } else _state.value.capabilities
        val telemetry = app.telemetryRepository.readTelemetry()
        val tweaks = app.optimizationRepository.readAllTweakStates()
        val (resetIds, didReboot) = syncRebootAndVolatileState(telemetry, tweaks, caps)
        val intruders = runCatching { app.containmentRepository.scanHighSeverityIntruders() }.getOrDefault(emptyList())
        val sample = TelemetrySample(
            timestampMs = System.currentTimeMillis(),
            batteryTempC = telemetry.batteryTempC,
            ramAvailableMb = telemetry.memAvailableMb,
            runningServices = telemetry.runningServicesCount
        )
        _state.update { cur ->
            val updatedHist = (cur.telemetryHistory + sample).takeLast(14)
            cur.copy(
                telemetry = telemetry,
                telemetryHistory = updatedHist,
                tweakStates = tweaks,
                capabilities = caps,
                hasBackup = app.optimizationRepository.hasBackup(),
                backupDate = app.optimizationRepository.backupDate(),
                resetVolatileTweakIds = resetIds,
                didDetectReboot = didReboot,
                highSeverityIntruders = intruders
            )
        }
    }

    fun reapplyResetVolatileTweaks() {
        val ids = _state.value.resetVolatileTweakIds
        if (ids.isEmpty()) return
        runBusy(s("vm_reapply_reboot_busy", ids.size), celebrate = true) {
            val caps = _state.value.capabilities
            val visibleIds = com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog.visibleTweaks(caps).map { it.id }.toSet()
            val activeBefore = _state.value.tweakStates.count { (id, on) -> on && id in visibleIds }
            val beforeSnap = app.telemetryRepository.readQuickDiagnosticSnapshot(activeBefore, visibleIds.size, includeDisk = false)
            val (ok, total) = app.optimizationRepository.applyTweakBatch(ids, true)
            refreshDashboardInternal()
            val activeAfter = _state.value.tweakStates.count { (id, on) -> on && id in visibleIds }
            val afterSnap = app.telemetryRepository.readQuickDiagnosticSnapshot(activeAfter, visibleIds.size, includeDisk = false)
            _state.update {
                it.copy(
                    didDetectReboot = false,
                    lastDashboardDelta = BeforeAfterReport(
                        actionTitle = s("dash_reboot_chip_action"),
                        before = beforeSnap,
                        after = afterSnap
                    )
                )
            }
            _snackbar.tryEmit(s("vm_reapply_reboot_done", ok, total))
        }
    }

    fun loadDebloat() = runBusy(s("vm_loading_debloat")) {
        val list = app.debloatRepository.loadCatalogStatus()
        _state.update { it.copy(debloatList = list) }
    }

    fun loadContainmentApps() = runBusy(s("vm_loading_apps")) {
        val list = app.containmentRepository.loadUserAppsContainment()
        _state.update { it.copy(containmentApps = list) }
    }

    fun loadGamingLab() = runBusy(s("vm_loading_gaming")) {
        val caps = if (!_state.value.capabilities.probed) {
            app.telemetryRepository.probeDeviceCapabilities()
        } else _state.value.capabilities
        val games = app.gamingStorageRepository.loadGames()
        val joyose = app.telemetryRepository.readJoyoseLiveInfo()
        val telemetry = app.telemetryRepository.readTelemetry()
        val hasRoblox = games.any { it.packageName == com.megabyte11.hypersuck.data.repository.RobloxExtrasRepository.ROBLOX_PKG }
        val robloxExtras = if (hasRoblox) app.robloxExtrasRepository.loadState() else RobloxExtrasState()
        _state.update {
            it.copy(
                gamesList = games,
                joyoseInfo = joyose,
                telemetry = telemetry,
                capabilities = caps,
                robloxExtras = robloxExtras
            )
        }
    }

    fun refreshGamingGamesSilently() {
        val st = _state.value
        if (st.shizukuStatus != ShizukuStatus.CONNECTED || st.isBusy) return
        viewModelScope.launch {
            runCatching {
                val games = app.gamingStorageRepository.loadGames()
                _state.update { it.copy(gamesList = games) }
            }
        }
    }

    fun openRobloxExtrasSheet() {
        _state.update { it.copy(showRobloxExtrasSheet = true) }
        if (_state.value.shizukuStatus == ShizukuStatus.CONNECTED) {
            viewModelScope.launch {
                val loaded = app.robloxExtrasRepository.loadState()
                _state.update { it.copy(robloxExtras = loaded) }
            }
        }
    }

    fun closeRobloxExtrasSheet() = _state.update { it.copy(showRobloxExtrasSheet = false) }

    fun applyRobloxExtras(config: RobloxExtrasState) = runBusy(s("vm_roblox_apply_busy"), celebrate = true) {
        val res = app.robloxExtrasRepository.applyConfig(config)
        res.onSuccess { updated ->
            val updatedGames = app.gamingStorageRepository.loadGames()
            _state.update { it.copy(robloxExtras = updated, gamesList = updatedGames) }
            _snackbar.tryEmit(s("vm_roblox_apply_ok"))
        }.onFailure { err ->
            _snackbar.tryEmit(err.message ?: s("vm_roblox_apply_fail"))
        }
    }

    fun revertRobloxExtras() = runBusy(s("vm_roblox_revert_busy")) {
        val res = app.robloxExtrasRepository.revertAll()
        res.onSuccess { updated ->
            val updatedGames = app.gamingStorageRepository.loadGames()
            _state.update { it.copy(robloxExtras = updated, gamesList = updatedGames) }
            _snackbar.tryEmit(s("vm_roblox_revert_ok"))
        }.onFailure { err ->
            _snackbar.tryEmit(err.message ?: s("vm_roblox_apply_fail"))
        }
    }

    fun toggleGamePowerKeeper120Hz(game: GameEntry, enable: Boolean) = runBusy(
        s(if (enable) "vm_game_120_on_busy" else "vm_game_120_off_busy", game.label),
        celebrate = true
    ) {
        val ok = app.gamingStorageRepository.toggleGamePowerKeeper120Hz(game.packageName, enable)
        val updatedGames = app.gamingStorageRepository.loadGames()
        val updatedRoblox = if (game.packageName == com.megabyte11.hypersuck.data.repository.RobloxExtrasRepository.ROBLOX_PKG) {
            app.robloxExtrasRepository.loadState()
        } else _state.value.robloxExtras
        _state.update { it.copy(gamesList = updatedGames, robloxExtras = updatedRoblox) }
        _snackbar.tryEmit(
            if (ok) s(if (enable) "vm_game_120_on_ok" else "vm_game_120_off_ok", game.label)
            else s("vm_game_120_fail")
        )
    }

    fun runBackgroundAudit() = runBusy(s("vm_auditing_bg")) {
        val report = app.telemetryRepository.readBackgroundAuditReport()
        _state.update { it.copy(backgroundAudit = report) }
    }

    fun refreshBatteryTracker() {
        if (_state.value.shizukuStatus != ShizukuStatus.CONNECTED) {
            _snackbar.tryEmit(s("connect_shizuku_first"))
            return
        }
        if (_state.value.batteryTracker.isLoading) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(batteryTracker = it.batteryTracker.copy(isLoading = true, errorMessage = null)) }
            try {
                val res = app.batteryTrackerRepository.refreshCyclesFromSystem()
                _state.update { cur ->
                    val prevSel = cur.batteryTracker.selectedCycleId
                    val newSel = when {
                        prevSel != null && res.cycles.any { it.id == prevSel } -> prevSel
                        else -> res.cycles.firstOrNull { it.dropPct >= 10 }?.id ?: res.cycles.firstOrNull()?.id
                    }
                    cur.copy(
                        batteryTracker = BatteryTrackerUiState(
                            isLoading = false,
                            isCurrentlyPlugged = res.isCurrentlyPlugged,
                            currentBatteryPct = res.currentBatteryPct,
                            cycles = res.cycles,
                            selectedCycleId = newSel,
                            lastUpdatedMs = System.currentTimeMillis(),
                            errorMessage = res.errorMessage
                        )
                    )
                }
            } catch (t: Throwable) {
                _state.update {
                    it.copy(
                        batteryTracker = it.batteryTracker.copy(
                            isLoading = false,
                            errorMessage = t.message
                        )
                    )
                }
            }
        }
    }

    fun selectBatteryCycle(cycleId: String) {
        _state.update { cur ->
            cur.copy(batteryTracker = cur.batteryTracker.copy(selectedCycleId = cycleId))
        }
    }

    fun deleteBatteryCycle(cycleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = app.batteryTrackerRepository.deleteCycle(cycleId)
            _state.update { cur ->
                val sel = cur.batteryTracker.selectedCycleId?.takeIf { id -> updated.any { it.id == id } }
                    ?: updated.firstOrNull()?.id
                cur.copy(batteryTracker = cur.batteryTracker.copy(cycles = updated, selectedCycleId = sel))
            }
        }
    }

    fun clearBatteryCycles() {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = app.batteryTrackerRepository.clearAllCycles()
            _state.update { cur ->
                cur.copy(batteryTracker = cur.batteryTracker.copy(cycles = updated, selectedCycleId = null))
            }
        }
    }

    fun loadCompiledApps() = runBusy(s("vm_loading_art")) {
        val apps = app.gamingStorageRepository.loadCompiledAppsStatus()
        _state.update { it.copy(compiledApps = apps) }
    }

    fun toggleTweak(item: TweakItem, enableOptimized: Boolean) {
        val title = app.languageManager.currentStrings.value.tweak(item).title
        runBusy(if (enableOptimized) s("vm_applying", title) else s("vm_reverting", title), celebrate = true) {
            val tel = _state.value.telemetry
            app.optimizationRepository.ensureOriginalSnapshot(tel.deviceModel, tel.osVersion)
            app.optimizationRepository.applyTweak(item, enableOptimized)
            val states = app.optimizationRepository.readAllTweakStates()
            _state.update {
                it.copy(
                    tweakStates = states,
                    hasBackup = app.optimizationRepository.hasBackup(),
                    backupDate = app.optimizationRepository.backupDate()
                )
            }
            silentRefreshTelemetryOnly()
            val verified = states[item.id] == enableOptimized
            _snackbar.tryEmit(
                if (verified) s("vm_verified_tweak", title) else s("vm_applied_unverified")
            )
        }
    }

    fun applyQuickProfile(profile: QuickProfile) {
        val cap = _state.value.capabilities
        val visibleIds = com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog.visibleTweaks(cap).map { it.id }.toSet()
        val filteredIds = profile.tweakIds.filter { it in visibleIds }
        val pName = app.languageManager.currentStrings.value.profile(
            profile,
            com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog.visiblePostRebootIds(cap).size,
            com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog.visibleMasterIds(cap).size
        ).name
        runBusy(s("vm_exec_profile", pName), celebrate = true) {
            _state.update { it.copy(activeProfilePreview = null) }
            val tel = _state.value.telemetry
            app.optimizationRepository.ensureOriginalSnapshot(tel.deviceModel, tel.osVersion)

            val activeBefore = _state.value.tweakStates.count { (id, on) -> on && id in visibleIds }
            val beforeSnap = app.telemetryRepository.readQuickDiagnosticSnapshot(activeBefore, visibleIds.size, includeDisk = false)

            val (ok, total) = app.optimizationRepository.applyTweakBatch(filteredIds, true)
            var extraMsg = ""

            if (profile.runStrictContainment) {
                val apps = app.containmentRepository.loadUserAppsContainment()
                val count = app.containmentRepository.applyRecommendedBatch(apps)
                extraMsg += s("vm_profile_extra_apps", count)
            } else if (profile.runPostRebootCleanup) {
                val count = app.containmentRepository.coldStopSystemDaemonsOnly()
                extraMsg += s("vm_profile_extra_daemons", count)
            }

            if (profile.runStorageTrim) {
                app.gamingStorageRepository.runFstrimAndArtCleanup()
                extraMsg += s("vm_profile_extra_trim")
            }

            refreshDashboardInternal()
            val activeAfter = _state.value.tweakStates.count { (id, on) -> on && id in visibleIds }
            val afterSnap = app.telemetryRepository.readQuickDiagnosticSnapshot(activeAfter, visibleIds.size, includeDisk = false)
            val intruders = runCatching { app.containmentRepository.scanHighSeverityIntruders() }.getOrDefault(emptyList())
            _state.update {
                it.copy(
                    lastDashboardDelta = BeforeAfterReport(
                        actionTitle = pName,
                        before = beforeSnap,
                        after = afterSnap
                    ),
                    highSeverityIntruders = intruders
                )
            }
            _snackbar.tryEmit(s("vm_profile_done", pName, ok, total, extraMsg))
        }
    }

    fun setPrivateDns(mode: String, host: String) = runBusy(s("vm_dns_busy"), celebrate = true) {
        app.optimizationRepository.setPrivateDns(mode, host)
        refreshDashboardInternal()
        _snackbar.tryEmit(if (mode == "hostname") s("vm_dns_host", host) else s("vm_dns_mode", mode))
    }

    fun setScreenTimeout(timeoutMs: Int) = runBusy(s("vm_timeout_busy"), celebrate = true) {
        app.optimizationRepository.setScreenTimeout(timeoutMs)
        refreshDashboardInternal()
        _snackbar.tryEmit(s("vm_timeout_done", timeoutMs / 60000))
    }

    fun setRefreshRatePreset(preset: String) = runBusy(s("vm_hz_busy"), celebrate = true) {
        val tel = _state.value.telemetry
        app.optimizationRepository.ensureOriginalSnapshot(tel.deviceModel, tel.osVersion)
        app.optimizationRepository.setRefreshRatePreset(preset)
        refreshDashboardInternal()
        val label = when (preset) {
            "120hz" -> s("vm_hz_label_120")
            "90hz" -> s("vm_hz_label_90")
            "60hz" -> s("vm_hz_label_60")
            else -> s("vm_hz_label_adaptive")
        }
        _snackbar.tryEmit(s("vm_hz_done", label))
    }

    fun toggleGamingRestrictBackground(enable: Boolean) = runBusy(
        if (enable) s("vm_net_on_busy") else s("vm_net_off_busy"),
        celebrate = true
    ) {
        val tel = _state.value.telemetry
        app.optimizationRepository.ensureOriginalSnapshot(tel.deviceModel, tel.osVersion)
        val ok = app.optimizationRepository.setRestrictBackground(enable)
        refreshDashboardInternal()
        _snackbar.tryEmit(
            if (ok && enable) s("vm_net_on_ok")
            else if (ok) s("vm_net_off_ok")
            else s("vm_net_fail")
        )
    }

    fun restoreOriginalBackup() = runBusy(s("vm_restore_busy"), celebrate = true) {
        val result = app.optimizationRepository.restoreFromBackup()
        app.robloxExtrasRepository.revertIfManaged()
        app.gamingStorageRepository.restorePowerKeeper120HzIfManaged()
        app.gamingStorageRepository.clearLocalVipState()
        _state.update { it.copy(oneTapGameMode = false, fixedPerformanceMode = false) }
        refreshDashboardInternal()
        result.onSuccess { count ->
            _snackbar.tryEmit(s("vm_restore_ok", count))
        }.onFailure { err ->
            _snackbar.tryEmit(err.message ?: s("vm_restore_fail"))
        }
    }

    fun restoreFullSystemAndApps() = runBusy(s("vm_restore_full_busy"), celebrate = true) {
        val resSettings = app.optimizationRepository.restoreFromBackup()
        app.robloxExtrasRepository.revertIfManaged()
        app.gamingStorageRepository.restorePowerKeeper120HzIfManaged()
        app.gamingStorageRepository.clearLocalVipState()
        val currentApps = _state.value.containmentApps.ifEmpty {
            app.containmentRepository.loadUserAppsContainment()
        }
        val restoredAppsCount = app.containmentRepository.restoreAllUserApps(currentApps)
        val refreshedApps = app.containmentRepository.loadUserAppsContainment()
        _state.update { it.copy(containmentApps = refreshedApps, oneTapGameMode = false, fixedPerformanceMode = false) }
        refreshDashboardInternal()
        val settingsCount = resSettings.getOrDefault(0)
        _snackbar.tryEmit(s("vm_restore_full_ok", settingsCount, restoredAppsCount))
    }

    fun removeOrNeutralizeDebloat(entry: DebloatEntry, allowProtectedOverride: Boolean = false) =
        runBusy(s("vm_processing", entry.name), celebrate = true) {
            val res = app.debloatRepository.removeOrNeutralize(entry, allowProtectedOverride)
            val updated = app.debloatRepository.loadCatalogStatus()
            _state.update { it.copy(debloatList = updated) }
            silentRefreshTelemetryOnly()
            _snackbar.tryEmit(res.message)
        }

    fun restoreDebloat(entry: DebloatEntry) = runBusy(s("vm_restoring_pkg", entry.name), celebrate = true) {
        val (_, msg) = app.debloatRepository.restorePackage(entry.packageName)
        val updated = app.debloatRepository.loadCatalogStatus()
        _state.update { it.copy(debloatList = updated) }
        silentRefreshTelemetryOnly()
        _snackbar.tryEmit("${entry.name}: $msg")
    }

    fun startDebloatSelectionWith(packageName: String) {
        _state.update {
            it.copy(
                isDebloatSelectionMode = true,
                selectedDebloatPackages = setOf(packageName)
            )
        }
    }

    fun exitDebloatSelectionMode() {
        _state.update {
            it.copy(
                isDebloatSelectionMode = false,
                selectedDebloatPackages = emptySet()
            )
        }
    }

    fun toggleDebloatPackageSelected(packageName: String) {
        _state.update { cur ->
            val next = if (packageName in cur.selectedDebloatPackages) {
                cur.selectedDebloatPackages - packageName
            } else {
                cur.selectedDebloatPackages + packageName
            }
            cur.copy(
                selectedDebloatPackages = next,
                isDebloatSelectionMode = next.isNotEmpty()
            )
        }
    }

    fun selectAllDebloatPackages(packages: List<String>) {
        _state.update {
            it.copy(
                selectedDebloatPackages = packages.toSet(),
                isDebloatSelectionMode = packages.isNotEmpty()
            )
        }
    }

    fun clearDebloatSelection() {
        _state.update {
            it.copy(
                selectedDebloatPackages = emptySet(),
                isDebloatSelectionMode = false
            )
        }
    }

    fun removeSelectedDebloatBatch(entries: List<DebloatEntry>, allowProtectedOverride: Boolean) {
        if (entries.isEmpty()) return
        runBusy(s("vm_debloat_batch_progress", 1, entries.size, entries.first().name), celebrate = true) {
            val (ok, total) = app.debloatRepository.removePackagesBatch(entries, allowProtectedOverride) { cur, tot, name ->
                _state.update { it.copy(busyMessage = s("vm_debloat_batch_progress", cur, tot, name)) }
            }
            val updated = app.debloatRepository.loadCatalogStatus()
            _state.update {
                it.copy(
                    debloatList = updated,
                    isDebloatSelectionMode = false,
                    selectedDebloatPackages = emptySet()
                )
            }
            silentRefreshTelemetryOnly()
            _snackbar.tryEmit(s("vm_debloat_batch_remove_done", ok, total))
        }
    }

    fun restoreSelectedDebloatBatch(packages: List<String>) {
        if (packages.isEmpty()) return
        runBusy(s("vm_debloat_batch_progress", 1, packages.size, packages.first()), celebrate = true) {
            val (ok, total) = app.debloatRepository.restorePackagesBatch(packages) { cur, tot, name ->
                _state.update { it.copy(busyMessage = s("vm_debloat_batch_progress", cur, tot, name)) }
            }
            val updated = app.debloatRepository.loadCatalogStatus()
            _state.update {
                it.copy(
                    debloatList = updated,
                    isDebloatSelectionMode = false,
                    selectedDebloatPackages = emptySet()
                )
            }
            silentRefreshTelemetryOnly()
            _snackbar.tryEmit(s("vm_debloat_batch_restore_done", ok, total))
        }
    }

    fun previewImportDebloatFile(sourceLabel: String, rawText: String) {
        if (rawText.isBlank()) {
            _snackbar.tryEmit(s("debloat_parse_err_empty"))
            return
        }
        runBusy(s("vm_debloat_import_scan")) {
            val (preview, error) = app.debloatRepository.previewImport(sourceLabel, rawText)
            if (error != null) {
                val msg = if (error.detail.isNotBlank()) "${s(error.errorKey)}: ${error.detail}" else s(error.errorKey)
                _snackbar.tryEmit(msg)
                return@runBusy
            }
            if (preview == null || (preview.safeCandidates.isEmpty() && preview.riskyCandidates.isEmpty() && preview.inactiveCandidates.isEmpty())) {
                _snackbar.tryEmit(s("vm_debloat_import_empty"))
            } else {
                _state.update { it.copy(debloatImportPreview = preview) }
            }
        }
    }

    fun setImportDebloatMode(mode: DebloatImportMode) {
        _state.update { cur ->
            val p = cur.debloatImportPreview ?: return@update cur
            cur.copy(debloatImportPreview = p.copy(mode = mode))
        }
    }

    fun toggleImportDebloatCandidate(packageName: String) {
        _state.update { cur ->
            val p = cur.debloatImportPreview ?: return@update cur
            val updatedPreview = if (p.mode == DebloatImportMode.REMOVE) {
                p.copy(
                    safeCandidates = p.safeCandidates.map {
                        if (it.packageName == packageName) it.copy(selected = !it.selected) else it
                    },
                    riskyCandidates = p.riskyCandidates.map {
                        if (it.packageName == packageName) it.copy(selected = !it.selected) else it
                    }
                )
            } else {
                p.copy(
                    restoreCandidates = p.restoreCandidates.map {
                        if (it.packageName == packageName) it.copy(selected = !it.selected) else it
                    }
                )
            }
            cur.copy(debloatImportPreview = updatedPreview)
        }
    }

    fun deselectDangerousImportCandidates() {
        _state.update { cur ->
            val p = cur.debloatImportPreview ?: return@update cur
            cur.copy(
                debloatImportPreview = p.copy(
                    riskyCandidates = p.riskyCandidates.map { it.copy(selected = false) }
                )
            )
        }
    }

    fun dismissImportDebloatPreview() {
        _state.update { it.copy(debloatImportPreview = null) }
    }

    fun confirmImportDebloatPreview() {
        val preview = _state.value.debloatImportPreview ?: return
        _state.update { it.copy(debloatImportPreview = null) }
        if (preview.mode == DebloatImportMode.REMOVE) {
            // Strictly omit inactiveCandidates — only run on selected installed packages
            val selected = preview.selectedSafe + preview.selectedRisky
            if (selected.isEmpty()) return
            val entries = selected.map { cand ->
                com.megabyte11.hypersuck.domain.catalog.DebloatCatalog.findEntry(cand.packageName)
                    ?: DebloatEntry(
                        packageName = cand.packageName,
                        name = cand.displayName,
                        tier = if (cand.isDangerous) DebloatTier.PROTECTED_LOCKED else DebloatTier.CAUTION_ECOSYSTEM,
                        whatItDoes = cand.packageName,
                        ecosystemWarning = cand.catalogWarning,
                        isInstalled = true,
                        isCustom = true
                    )
            }
            removeSelectedDebloatBatch(entries, allowProtectedOverride = true)
        } else {
            val selected = preview.restoreCandidates.filter { it.selected }
            if (selected.isEmpty()) return
            restoreSelectedDebloatBatch(selected.map { it.packageName })
        }
    }

    fun buildDebloatExportPayload(packages: List<String>, asJson: Boolean): String {
        val tel = _state.value.telemetry
        return app.debloatRepository.buildExportText(
            packages = packages,
            asJson = asJson,
            deviceModel = tel.deviceModel,
            osVersion = tel.osVersion
        )
    }

    fun notifyDebloatExportResult(success: Boolean, count: Int, fileName: String) {
        _snackbar.tryEmit(
            if (success) s("vm_debloat_export_ok", count, fileName)
            else s("vm_debloat_export_fail")
        )
    }

    fun toggleAppProtection(item: AppContainmentItem) {
        val nowProtected = app.containmentRepository.toggleUserProtection(item.packageName)
        val newRecommended = when {
            nowProtected -> ContainmentLevel.FREE
            item.packageName in com.megabyte11.hypersuck.data.repository.AppContainmentRepository.HIGH_DRAIN_STRICT_PACKAGES -> ContainmentLevel.STRICT_RESTRICTED
            else -> ContainmentLevel.ON_DEMAND_RARE
        }
        _state.update { current ->
            current.copy(
                containmentApps = current.containmentApps.map {
                    if (it.packageName == item.packageName) {
                        it.copy(isProtectedCritical = nowProtected, recommendedLevel = newRecommended)
                    } else it
                }
            )
        }
        _snackbar.tryEmit(
            if (nowProtected) s("vm_protected_added", item.label)
            else s("vm_protected_removed", item.label)
        )
    }

    fun toggleIgnoreDrainer(item: AppContainmentItem) {
        val nowIgnored = app.containmentRepository.toggleIgnoreDrainer(item.packageName)
        _state.update { cur ->
            cur.copy(
                containmentApps = cur.containmentApps.map {
                    if (it.packageName == item.packageName) {
                        if (nowIgnored) {
                            it.copy(
                                isIgnoredDrainer = true,
                                drainScore = 0,
                                drainSeverity = DrainSeverity.NONE,
                                drainCause = DrainCause.NONE
                            )
                        } else {
                            it.copy(isIgnoredDrainer = false)
                        }
                    } else it
                },
                highSeverityIntruders = if (nowIgnored) {
                    cur.highSeverityIntruders.filterNot { it.packageName == item.packageName }
                } else cur.highSeverityIntruders
            )
        }
        if (!nowIgnored && _state.value.shizukuStatus == ShizukuStatus.CONNECTED) {
            viewModelScope.launch {
                runCatching {
                    val refreshed = app.containmentRepository.loadUserAppsContainment()
                    val intruders = app.containmentRepository.scanHighSeverityIntruders()
                    _state.update { it.copy(containmentApps = refreshed, highSeverityIntruders = intruders) }
                }
            }
        }
        _snackbar.tryEmit(
            if (nowIgnored) s("vm_ignore_drainer_on", item.label)
            else s("vm_ignore_drainer_off", item.label)
        )
    }

    fun setAppContainment(item: AppContainmentItem, level: ContainmentLevel) =
        runBusy(s("vm_setting_level", level.label, item.label), celebrate = true) {
            if (item.isGame && level == ContainmentLevel.HIBERNATED) {
                _snackbar.tryEmit(s("vm_hib_game_block", item.label))
                return@runBusy
            }
            val updatedItem = app.containmentRepository.applyContainment(item, level)
            val nowContained = updatedItem.currentBgMode == "ignore" || updatedItem.currentBgMode == "deny"
            val demotedItem = if (nowContained && updatedItem.drainSeverity == DrainSeverity.HIGH) {
                updatedItem.copy(drainSeverity = if (updatedItem.drainScore >= 10) DrainSeverity.MODERATE else DrainSeverity.NONE)
            } else updatedItem
            _state.update { cur ->
                cur.copy(
                    containmentApps = cur.containmentApps.map {
                        if (it.packageName == demotedItem.packageName) demotedItem else it
                    },
                    highSeverityIntruders = if (nowContained) {
                        cur.highSeverityIntruders.filterNot { it.packageName == demotedItem.packageName }
                    } else cur.highSeverityIntruders
                )
            }
            silentRefreshTelemetryOnly()
            _snackbar.tryEmit(s("vm_level_done", item.label, level.label))
        }

    fun applyAllRecommendedContainment() = runBusy(s("vm_opt_apps_busy"), celebrate = true) {
        val current = _state.value.containmentApps.ifEmpty {
            app.containmentRepository.loadUserAppsContainment()
        }
        val count = app.containmentRepository.applyRecommendedBatch(current)
        val updated = app.containmentRepository.loadUserAppsContainment()
        _state.update { it.copy(containmentApps = updated) }
        refreshDashboardInternal()
        _snackbar.tryEmit(s("vm_opt_apps_done", count))
    }

    fun toggleAppTotalFirewall(item: AppContainmentItem) {
        if (item.isProtectedCritical) return
        val block = !item.isTotalNetBlocked
        runBusy(s(if (block) "vm_fw_on_busy" else "vm_fw_off_busy", item.label), celebrate = true) {
            val updated = app.containmentRepository.toggleTotalFirewall(item, block)
            _state.update { cur ->
                cur.copy(containmentApps = cur.containmentApps.map { if (it.packageName == updated.packageName) updated else it })
            }
            _snackbar.tryEmit(s(if (updated.isTotalNetBlocked) "vm_fw_on_done" else "vm_fw_off_done", item.label))
        }
    }

    fun toggleAppSensorsIdle(item: AppContainmentItem) {
        if (item.isProtectedCritical) return
        val idle = !item.isSensorsIdle
        runBusy(s(if (idle) "vm_sens_on_busy" else "vm_sens_off_busy", item.label), celebrate = true) {
            val updated = app.containmentRepository.toggleSensorsIdle(item, idle)
            _state.update { cur ->
                cur.copy(containmentApps = cur.containmentApps.map { if (it.packageName == updated.packageName) updated else it })
            }
            _snackbar.tryEmit(s(if (updated.isSensorsIdle) "vm_sens_on_done" else "vm_sens_off_done", item.label))
        }
    }

    fun toggleAppPrivacyHardening(item: AppContainmentItem) {
        if (item.isProtectedCritical) return
        val harden = !item.isPrivacyHardened
        runBusy(s(if (harden) "vm_priv_on_busy" else "vm_priv_off_busy", item.label), celebrate = true) {
            val updated = app.containmentRepository.togglePrivacyHardening(item, harden)
            _state.update { cur ->
                cur.copy(containmentApps = cur.containmentApps.map { if (it.packageName == updated.packageName) updated else it })
            }
            _snackbar.tryEmit(s(if (updated.isPrivacyHardened) "vm_priv_on_done" else "vm_priv_off_done", item.label))
        }
    }

    fun toggleAppForegroundServiceBlock(item: AppContainmentItem) {
        val block = !item.isForegroundServiceBlocked
        runBusy(s(if (block) "vm_fg_on_busy" else "vm_fg_off_busy", item.label), celebrate = true) {
            val updated = app.containmentRepository.toggleForegroundServiceBlock(item, block)
            _state.update { cur ->
                cur.copy(containmentApps = cur.containmentApps.map { if (it.packageName == updated.packageName) updated else it })
            }
            _snackbar.tryEmit(s(if (updated.isForegroundServiceBlocked) "vm_fg_on_done" else "vm_fg_off_done", item.label))
        }
    }

    fun cancelAppJobs(item: AppContainmentItem) {
        runBusy(s("vm_jobs_cancel_busy", item.label), celebrate = true) {
            val updated = app.containmentRepository.cancelPackageJobs(item)
            _state.update { cur ->
                cur.copy(containmentApps = cur.containmentApps.map { if (it.packageName == updated.packageName) updated else it })
            }
            _snackbar.tryEmit(s("vm_jobs_cancel_done", item.label))
        }
    }

    fun applyAppPreset(item: AppContainmentItem, preset: String) =
        runBusy(s("vm_preset_busy", item.label), celebrate = true) {
            val updated = app.containmentRepository.applyPreset(item, preset)
            val nowContained = updated.currentBgMode == "ignore" || updated.currentBgMode == "deny"
            val demotedItem = if (nowContained && updated.drainSeverity == DrainSeverity.HIGH) {
                updated.copy(drainSeverity = if (updated.drainScore >= 10) DrainSeverity.MODERATE else DrainSeverity.NONE)
            } else updated
            _state.update { cur ->
                cur.copy(
                    containmentApps = cur.containmentApps.map { if (it.packageName == demotedItem.packageName) demotedItem else it },
                    highSeverityIntruders = if (nowContained) {
                        cur.highSeverityIntruders.filterNot { it.packageName == demotedItem.packageName }
                    } else cur.highSeverityIntruders
                )
            }
            silentRefreshTelemetryOnly()
            _snackbar.tryEmit(s("vm_preset_done", item.label))
        }

    fun uninstallUserAppFromContainment(item: AppContainmentItem) =
        runBusy(s("vm_processing", item.label), celebrate = true) {
            val catalogEntry = com.megabyte11.hypersuck.domain.catalog.DebloatCatalog.findEntry(item.packageName)
            val entry = catalogEntry ?: DebloatEntry(
                packageName = item.packageName,
                name = item.label,
                tier = if (item.packageName in com.megabyte11.hypersuck.domain.catalog.DebloatCatalog.CRITICAL_BOOTLOOP_PACKAGES) {
                    DebloatTier.PROTECTED_LOCKED
                } else {
                    DebloatTier.CAUTION_ECOSYSTEM
                },
                whatItDoes = item.packageName,
                ecosystemWarning = "",
                isInstalled = true,
                isCustom = true
            )
            val res = app.debloatRepository.removeOrNeutralize(entry, allowProtectedOverride = false)
            val updatedApps = app.containmentRepository.loadUserAppsContainment()
            val updatedDebloat = app.debloatRepository.loadCatalogStatus()
            _state.update { it.copy(containmentApps = updatedApps, debloatList = updatedDebloat) }
            silentRefreshTelemetryOnly()
            _snackbar.tryEmit(res.message)
        }

    fun cancelPendingJob(pkg: String, label: String) =
        runBusy(s("vm_jobs_cancel_busy", label), celebrate = true) {
            app.telemetryRepository.cancelPackageJobs(pkg)
            val report = app.telemetryRepository.readBackgroundAuditReport()
            _state.update { it.copy(backgroundAudit = report) }
            _snackbar.tryEmit(s("vm_jobs_cancel_done", label))
        }

    fun containPendingJobApp(pkg: String, label: String) =
        runBusy(s("vm_jobs_contain_busy", label), celebrate = true) {
            app.telemetryRepository.containAndClearJobs(pkg)
            val report = app.telemetryRepository.readBackgroundAuditReport()
            _state.update { it.copy(backgroundAudit = report) }
            _snackbar.tryEmit(s("vm_jobs_contain_done", label))
        }

    fun cleanSafePendingJobs() =
        runBusy(s("vm_jobs_clean_all_busy"), celebrate = true) {
            val count = app.telemetryRepository.cleanSafePendingJobs(_state.value.backgroundAudit.pendingJobs)
            val report = app.telemetryRepository.readBackgroundAuditReport()
            _state.update { it.copy(backgroundAudit = report) }
            _snackbar.tryEmit(s("vm_jobs_clean_all_done", count))
        }

    fun prepareGameSession(game: GameEntry) =
        runBusy(s("vm_game_prep_busy", game.label), celebrate = true) {
            val (_, freedMb) = app.gamingStorageRepository.prepareGameSession(game)
            val updated = app.gamingStorageRepository.loadGames()
            _state.update { it.copy(gamesList = updated) }
            silentRefreshTelemetryOnly()
            _snackbar.tryEmit(s("vm_game_prep_done", game.label, freedMb))
        }

    fun openRunningServicesRam() = runBusy(s("vm_ram_apps_busy")) {
        val res = app.shizukuClient.exec("am start -f 0x10008000 -n com.android.settings/.SubSettings --es :settings:show_fragment com.android.settings.applications.RunningServices")
        if (!res.isSuccess || res.stdout.contains("Error", ignoreCase = true) || res.stderr.contains("Exception", ignoreCase = true)) {
            _snackbar.tryEmit(s("vm_ram_apps_fail"))
        }
    }

    fun cleanLockedAppsKeepBatteryGuru() = runBusy(s("vm_clean_locks_busy"), celebrate = true) {
        app.containmentRepository.cleanLockedAppsKeepingOnly(listOf("com.paget96.batteryguru"))
        refreshDashboardInternal()
        _snackbar.tryEmit(s("vm_clean_locks_done"))
    }

    fun toggleMtkDriver(game: GameEntry, enable: Boolean) = runBusy(s("vm_gaming_toggle_busy"), celebrate = true) {
        app.gamingStorageRepository.toggleMtkGameDriver(game.packageName, enable)
        val updated = app.gamingStorageRepository.loadGames()
        _state.update { it.copy(gamesList = updated) }
        _snackbar.tryEmit(s("vm_gaming_toggle_done", game.label, if (enable) s("active") else s("inactive")))
    }

    fun enableMtkDriverAllGames() = runBusy(s("vm_gaming_all_busy"), celebrate = true) {
        val games = _state.value.gamesList.ifEmpty { app.gamingStorageRepository.loadGames() }
        app.gamingStorageRepository.enableMtkGameDriverForAll(games.map { it.packageName })
        val updated = app.gamingStorageRepository.loadGames()
        _state.update { it.copy(gamesList = updated) }
        _snackbar.tryEmit(s("vm_gaming_all_done", updated.size))
    }

    fun toggleFixedPerformanceMode(enable: Boolean) = runBusy(
        if (enable) s("vm_fixed_on_busy") else s("vm_fixed_off_busy"),
        celebrate = true
    ) {
        val ok = app.gamingStorageRepository.toggleFixedPerformanceMode(enable)
        if (ok) {
            _state.update { it.copy(fixedPerformanceMode = enable) }
        }
        _snackbar.tryEmit(
            if (ok && enable) s("vm_fixed_on_ok")
            else if (ok) s("vm_fixed_off_ok")
            else s("vm_fixed_fail")
        )
    }

    fun compileGameSpeed(game: GameEntry) = runBusy(s("vm_game_aot_busy", game.label), celebrate = true) {
        val (ok, msg) = app.gamingStorageRepository.compilePackage(game.packageName, "speed")
        val updated = app.gamingStorageRepository.loadGames()
        _state.update { it.copy(gamesList = updated) }
        _snackbar.tryEmit(if (ok) s("vm_game_aot_ok", game.label) else "${game.label}: $msg")
    }

    fun toggleOneTapGameMode(enable: Boolean) = runBusy(
        if (enable) s("vm_onetap_on_busy") else s("vm_onetap_off_busy"),
        celebrate = true
    ) {
        val caps = if (!_state.value.capabilities.probed) {
            app.telemetryRepository.probeDeviceCapabilities()
        } else _state.value.capabilities
        val games = _state.value.gamesList.ifEmpty { app.gamingStorageRepository.loadGames() }
        val (ok, freedMb) = app.gamingStorageRepository.toggleOneTapGameMode(
            enable = enable,
            gamePackages = games.map { it.packageName },
            hasSsru = caps.hasSsruService,
            hasDropCaches = caps.hasPerfDropCaches
        )
        val updatedGames = app.gamingStorageRepository.loadGames()
        _state.update {
            it.copy(
                capabilities = caps,
                gamesList = updatedGames,
                oneTapGameMode = if (ok) enable else it.oneTapGameMode,
                fixedPerformanceMode = if (ok) enable else it.fixedPerformanceMode
            )
        }
        silentRefreshTelemetryOnly()
        _snackbar.tryEmit(
            when {
                !ok -> s("vm_fixed_fail")
                enable -> s("vm_onetap_on_ok", freedMb)
                else -> s("vm_onetap_off_ok")
            }
        )
    }

    fun toggleGameSsruVip(game: GameEntry, enable: Boolean) = runBusy(
        s(if (enable) "vm_ssru_on_busy" else "vm_ssru_off_busy", game.label),
        celebrate = true
    ) {
        val ok = app.gamingStorageRepository.toggleSsruVip(game.packageName, enable)
        val updated = app.gamingStorageRepository.loadGames()
        _state.update { it.copy(gamesList = updated) }
        _snackbar.tryEmit(
            if (ok) s(if (enable) "vm_ssru_on_ok" else "vm_ssru_off_ok", game.label)
            else s("vm_ssru_fail")
        )
    }

    fun toggleExtraDim(enable: Boolean) = runBusy(s("vm_oled_busy"), celebrate = true) {
        val tel = _state.value.telemetry
        app.optimizationRepository.ensureOriginalSnapshot(tel.deviceModel, tel.osVersion)
        val ok = app.gamingStorageRepository.setExtraDim(enable)
        refreshDashboardInternal()
        _snackbar.tryEmit(
            if (ok) s(if (enable) "vm_extradim_on" else "vm_extradim_off")
            else s("vm_oled_fail")
        )
    }

    fun openApkInstallerSheet() {
        _state.update { it.copy(showApkInstallerSheet = true) }
        recheckApkUsbInstall()
    }

    fun closeApkInstallerSheet() {
        _state.update { it.copy(showApkInstallerSheet = false) }
    }

    fun recheckApkUsbInstall() {
        if (_state.value.shizukuStatus != ShizukuStatus.CONNECTED) {
            _state.update { it.copy(apkUsbInstallEnabled = null, isCheckingApkUsbInstall = false) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isCheckingApkUsbInstall = true) }
            val enabled = app.apkInstallerRepository.isUsbInstallEnabled()
            _state.update { it.copy(apkUsbInstallEnabled = enabled, isCheckingApkUsbInstall = false) }
        }
    }

    fun onApkUriSelected(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val info = app.apkInstallerRepository.inspectUri(uri)
            _state.update { it.copy(selectedApkInfo = info, lastApkInstallResult = null) }
        }
    }

    fun installSelectedApk(options: ApkInstallOptions) = runBusy(s("apk_inst_busy"), celebrate = true) {
        val sel = _state.value.selectedApkInfo ?: return@runBusy
        val uri = android.net.Uri.parse(sel.uriString)
        val result = app.apkInstallerRepository.installFromUri(uri, sel, options) { stage ->
            _state.update { it.copy(busyMessage = s("apk_inst_stage", stage)) }
        }
        _state.update { it.copy(lastApkInstallResult = result) }
        if (!result.success && result.rawOutput.contains("INSTALL_FAILED_USER_RESTRICTED", ignoreCase = true)) {
            recheckApkUsbInstall()
        }
        _snackbar.tryEmit(
            if (result.success) s("apk_inst_res_ok", result.fileName)
            else s("apk_inst_res_fail", result.fileName)
        )
    }

    fun openMaterialYouSheet() {
        _state.update { it.copy(showMaterialYouSheet = true) }
        if (_state.value.shizukuStatus == ShizukuStatus.CONNECTED) {
            viewModelScope.launch(Dispatchers.IO) {
                val myou = app.materialYouRepository.readCurrentState()
                _state.update { it.copy(materialYouState = myou) }
            }
        }
    }

    fun closeMaterialYouSheet() {
        _state.update { it.copy(showMaterialYouSheet = false) }
    }

    fun applyMaterialYouColor(hex: String, style: MaterialYouStyle) = runBusy(s("myou_apply_busy"), celebrate = true) {
        val tel = _state.value.telemetry
        app.optimizationRepository.ensureOriginalSnapshot(tel.deviceModel, tel.osVersion)
        val (ok, msg) = app.materialYouRepository.applyCustomColor(hex, style)
        val updated = app.materialYouRepository.readCurrentState()
        _state.update { it.copy(materialYouState = updated) }
        _snackbar.tryEmit(if (ok) s("myou_apply_ok", hex.uppercase()) else s("myou_apply_fail", msg))
    }

    fun restoreMaterialYouSystemColor() = runBusy(s("myou_restore_busy"), celebrate = true) {
        val (ok, _) = app.materialYouRepository.restoreSystemColor()
        val updated = app.materialYouRepository.readCurrentState()
        _state.update { it.copy(materialYouState = updated) }
        _snackbar.tryEmit(s(if (ok) "myou_restore_ok" else "myou_restore_fail"))
    }

    fun toggleAngle(game: GameEntry, enable: Boolean) = runBusy(s("vm_angle_busy"), celebrate = true) {
        app.gamingStorageRepository.toggleAngleForPackage(game.packageName, enable)
        val updated = app.gamingStorageRepository.loadGames()
        _state.update { it.copy(gamesList = updated) }
        _snackbar.tryEmit(if (enable) s("vm_angle_on", game.label) else s("vm_angle_off", game.label))
    }

    fun purgeGamingPageCache() = runBusy(s("vm_purge_cache_busy"), celebrate = true) {
        val (ok, freedMb) = app.gamingStorageRepository.purgeKernelPageCache()
        silentRefreshTelemetryOnly()
        _snackbar.tryEmit(if (ok) s("vm_purge_cache_ok", freedMb) else s("vm_purge_cache_fail"))
    }

    fun setCmdGameProfile(game: GameEntry, downscale: String, fps: Int) =
        runBusy(s("vm_cmdgame_busy", game.label), celebrate = true) {
            val (_, msg) = app.gamingStorageRepository.applyCmdGameProfile(game.packageName, downscale, fps)
            val updated = app.gamingStorageRepository.loadGames()
            _state.update { it.copy(gamesList = updated) }
            _snackbar.tryEmit("${game.label}: $msg")
        }

    fun runFstrimAndArtCleanup() = runBusy(s("vm_trim_busy"), celebrate = true) {
        val visibleIds = com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog
            .visibleTweaks(_state.value.capabilities).map { it.id }.toSet()
        val activeBefore = _state.value.tweakStates.count { (id, on) -> on && id in visibleIds }
        val beforeSnap = app.telemetryRepository.readQuickDiagnosticSnapshot(activeBefore, visibleIds.size, includeDisk = true)
        val summary = app.gamingStorageRepository.runFstrimAndArtCleanup()
        refreshDashboardInternal()
        val activeAfter = _state.value.tweakStates.count { (id, on) -> on && id in visibleIds }
        val afterSnap = app.telemetryRepository.readQuickDiagnosticSnapshot(activeAfter, visibleIds.size, includeDisk = true)
        _state.update {
            it.copy(
                lastDiskDelta = BeforeAfterReport(
                    actionTitle = s("disk_trim_btn"),
                    before = beforeSnap,
                    after = afterSnap
                )
            )
        }
        _snackbar.tryEmit(summary)
    }

    fun disableMemoryExtension() = runBusy(s("vm_memext_busy"), celebrate = true) {
        app.gamingStorageRepository.disableMemoryExtension()
        refreshDashboardInternal()
        _snackbar.tryEmit(s("vm_memext_done"))
    }

    fun removeGhostUser999() = runBusy(s("vm_ghost_busy"), celebrate = true) {
        val (_, msg) = app.gamingStorageRepository.removeGhostUser999()
        refreshDashboardInternal()
        _snackbar.tryEmit(msg)
    }

    fun compileApp(pkg: String, label: String, mode: String) =
        runBusy(s("vm_compile_busy", label, mode), celebrate = true) {
            val (_, msg) = app.gamingStorageRepository.compilePackage(pkg, mode)
            val updated = app.gamingStorageRepository.loadCompiledAppsStatus()
            _state.update { it.copy(compiledApps = updated) }
            _snackbar.tryEmit("$label: $msg")
        }

    fun compileAllApps(mode: String) =
        runBusy(s("vm_bulk_prep", mode), celebrate = true) {
            val allApps = _state.value.compiledApps.ifEmpty {
                app.gamingStorageRepository.loadCompiledAppsStatus()
            }
            val targets = if (mode == "speed-profile") {
                allApps.filter { it.status != "speed-profile" && it.status != "speed" }
            } else {
                allApps.filter { it.status != "speed" }
            }
            if (targets.isEmpty()) {
                _state.update { it.copy(compiledApps = allApps) }
                _snackbar.tryEmit(s("vm_bulk_none", allApps.size, mode))
                return@runBusy
            }
            var okCount = 0
            targets.forEachIndexed { idx, appInfo ->
                _state.update {
                    it.copy(busyMessage = s("vm_bulk_progress", idx + 1, targets.size, appInfo.label, mode))
                }
                val (ok, _) = app.gamingStorageRepository.compilePackage(appInfo.packageName, mode)
                if (ok) okCount++
            }
            _state.update { it.copy(busyMessage = s("vm_bulk_refresh")) }
            val updated = app.gamingStorageRepository.loadCompiledAppsStatus()
            _state.update { it.copy(compiledApps = updated) }
            val skipped = allApps.size - targets.size
            _snackbar.tryEmit(s("vm_bulk_done", okCount, targets.size, mode, skipped))
        }

    private suspend fun refreshDashboardInternal() {
        val caps = if (!_state.value.capabilities.probed) {
            app.telemetryRepository.probeDeviceCapabilities()
        } else _state.value.capabilities
        val telemetry = app.telemetryRepository.readTelemetry()
        val tweaks = app.optimizationRepository.readAllTweakStates()
        val (resetIds, didReboot) = syncRebootAndVolatileState(telemetry, tweaks, caps)
        val sample = TelemetrySample(
            timestampMs = System.currentTimeMillis(),
            batteryTempC = telemetry.batteryTempC,
            ramAvailableMb = telemetry.memAvailableMb,
            runningServices = telemetry.runningServicesCount
        )
        _state.update { cur ->
            cur.copy(
                telemetry = telemetry,
                telemetryHistory = (cur.telemetryHistory + sample).takeLast(14),
                tweakStates = tweaks,
                capabilities = caps,
                hasBackup = app.optimizationRepository.hasBackup(),
                backupDate = app.optimizationRepository.backupDate(),
                resetVolatileTweakIds = resetIds,
                didDetectReboot = didReboot
            )
        }
    }

    private fun triggerMascotCelebration() {
        celebrationJob?.cancel()
        _state.update { it.copy(showCelebrationMascot = true) }
        celebrationJob = viewModelScope.launch {
            delay(13_000L)
            _state.update { it.copy(showCelebrationMascot = false) }
        }
    }

    private fun runBusy(message: String, celebrate: Boolean = false, block: suspend () -> Unit) {
        if (_state.value.shizukuStatus != ShizukuStatus.CONNECTED) {
            _snackbar.tryEmit(s("connect_shizuku_first"))
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, busyMessage = message) }
            var succeeded = false
            try {
                block()
                succeeded = true
            } catch (t: Throwable) {
                _snackbar.tryEmit(s("error_prefix", t.message.orEmpty()))
            } finally {
                _state.update { it.copy(isBusy = false, busyMessage = "") }
                if (succeeded && celebrate && _state.value.shizukuStatus == ShizukuStatus.CONNECTED) {
                    triggerMascotCelebration()
                }
            }
        }
    }

    class Factory(private val app: HyperSuckApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(app) as T
    }
}
