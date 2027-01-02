package com.megabyte11.hypersuck

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.screens.*
import com.megabyte11.hypersuck.ui.theme.HyperSuckTheme
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application as HyperSuckApp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRateWindow()
        (application as HyperSuckApp).shizukuClient.registerListeners()

        setContent {
            val langManager = (application as HyperSuckApp).languageManager
            val appStrings by langManager.currentStrings.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalStrings provides appStrings) {
                HyperSuckTheme {
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    val snackbarHostState = remember { SnackbarHostState() }
                    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
                    var showBatteryTracker by remember { mutableStateOf(false) }
                    var showLanguageSheet by remember { mutableStateOf(false) }
                    var pendingContainmentFilter by remember { mutableStateOf<String?>(null) }

                    BackHandler(enabled = showBatteryTracker) {
                        showBatteryTracker = false
                    }
                    val hazeState = remember { HazeState() }
                    val lifecycleOwner = LocalLifecycleOwner.current

                    LaunchedEffect(lifecycleOwner) {
                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            viewModel.runForegroundLiveAuditLoop()
                        }
                    }

                    LaunchedEffect(Unit) {
                        viewModel.snackbar.collect { msg ->
                            snackbarHostState.showSnackbar(msg)
                        }
                    }

                    ObsidianBackground(accentColor = currentTab.accent) {
                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState) { data ->
                                    Snackbar(
                                        snackbarData = data,
                                        containerColor = ObsidianColors.SurfaceGlassStrong,
                                        contentColor = ObsidianColors.TextPrimary,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                            },
                            bottomBar = {
                                ObsidianBottomNavBar(
                                    currentTab = currentTab,
                                    hazeState = hazeState,
                                    currentLanguage = appStrings.pack,
                                    onSelect = {
                                        showBatteryTracker = false
                                        currentTab = it
                                    },
                                    onOpenLanguagePicker = { showLanguageSheet = true }
                                )
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .hazeSource(state = hazeState)
                                    .padding(top = innerPadding.calculateTopPadding())
                            ) {
                            AnimatedContent(
                                targetState = if (showBatteryTracker) null else currentTab,
                                transitionSpec = {
                                    val target = targetState
                                    val initial = initialState
                                    if (target == null) {
                                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 8 } + fadeIn(tween(220))) togetherWith
                                            (slideOutHorizontally(tween(180)) { -it / 12 } + fadeOut(tween(150)))
                                    } else if (initial == null) {
                                        (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 12 } + fadeIn(tween(200))) togetherWith
                                            (slideOutHorizontally(tween(200)) { it / 8 } + fadeOut(tween(160)))
                                    } else {
                                        val forward = target.ordinal >= initial.ordinal
                                        if (forward) {
                                            (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 10 } + fadeIn(tween(240))) togetherWith
                                                (slideOutHorizontally(tween(190)) { -it / 12 } + fadeOut(tween(160)))
                                        } else {
                                            (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 10 } + fadeIn(tween(240))) togetherWith
                                                (slideOutHorizontally(tween(190)) { it / 12 } + fadeOut(tween(160)))
                                        }
                                    }
                                },
                                label = "tabTransition"
                            ) { activeTab ->
                                when (activeTab) {
                                    null -> BatteryTrackerScreen(
                                        state = state,
                                        onBack = { showBatteryTracker = false },
                                        onRefresh = viewModel::refreshBatteryTracker,
                                        onSelectCycle = viewModel::selectBatteryCycle,
                                        onDeleteCycle = viewModel::deleteBatteryCycle,
                                        onClearAll = viewModel::clearBatteryCycles,
                                        onShowInfo = viewModel::showInfo
                                    )

                                    AppTab.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        onConnectShizuku = viewModel::requestShizukuConnect,
                                        onDisconnectShizuku = viewModel::disconnectShizuku,
                                        onRefresh = viewModel::refreshDashboardAndTweaks,
                                        onPreviewProfile = viewModel::openProfilePreview,
                                        onApplyProfile = viewModel::applyQuickProfile,
                                        onDismissProfilePreview = viewModel::closeProfilePreview,
                                        onRestoreBackup = viewModel::restoreOriginalBackup,
                                        onRestoreFullSystemAndApps = viewModel::restoreFullSystemAndApps,
                                        onRunBackgroundAudit = viewModel::runBackgroundAudit,
                                        onCancelPendingJob = viewModel::cancelPendingJob,
                                        onContainPendingJobApp = viewModel::containPendingJobApp,
                                        onCleanSafePendingJobs = viewModel::cleanSafePendingJobs,
                                        onOpenBatteryTracker = { showBatteryTracker = true },
                                        onOpenRunningServicesRam = viewModel::openRunningServicesRam,
                                        onDismissUpdate = viewModel::dismissUpdateBanner,
                                        onToggleLiveAudit = viewModel::toggleLiveAutoAudit,
                                        onOpenDebugConsole = viewModel::openDebugConsole,
                                        onReapplyRebootTweaks = viewModel::reapplyResetVolatileTweaks,
                                        onDismissDashboardDelta = viewModel::dismissDashboardDelta,
                                        onOpenDrainersTab = {
                                            pendingContainmentFilter = "STRICT"
                                            currentTab = AppTab.CONTAINMENT
                                        },
                                        onOpenApkInstaller = viewModel::openApkInstallerSheet,
                                        onOpenMaterialYou = viewModel::openMaterialYouSheet,
                                        onShowInfo = viewModel::showInfo
                                    )

                                    AppTab.DEBLOAT -> DebloatScreen(
                                        state = state,
                                        onLoad = viewModel::loadDebloat,
                                        onRemove = { entry, allowProtected ->
                                            viewModel.removeOrNeutralizeDebloat(entry, allowProtected)
                                        },
                                        onRestore = viewModel::restoreDebloat,
                                        onStartSelectionWith = viewModel::startDebloatSelectionWith,
                                        onExitSelectionMode = viewModel::exitDebloatSelectionMode,
                                        onToggleSelectPackage = viewModel::toggleDebloatPackageSelected,
                                        onSelectAllPackages = viewModel::selectAllDebloatPackages,
                                        onClearSelection = viewModel::clearDebloatSelection,
                                        onBatchRemove = viewModel::removeSelectedDebloatBatch,
                                        onBatchRestore = viewModel::restoreSelectedDebloatBatch,
                                        onImportFileContent = viewModel::previewImportDebloatFile,
                                        onSetImportMode = viewModel::setImportDebloatMode,
                                        onToggleImportCandidate = viewModel::toggleImportDebloatCandidate,
                                        onDeselectDangerousImport = viewModel::deselectDangerousImportCandidates,
                                        onConfirmImport = viewModel::confirmImportDebloatPreview,
                                        onDismissImport = viewModel::dismissImportDebloatPreview,
                                        onBuildExportContent = viewModel::buildDebloatExportPayload,
                                        onExportResult = viewModel::notifyDebloatExportResult,
                                        onShowInfo = viewModel::showInfo
                                    )

                                    AppTab.TWEAKS -> TweaksScreen(
                                        state = state,
                                        onToggleTweak = viewModel::toggleTweak,
                                        onSetPrivateDns = viewModel::setPrivateDns,
                                        onSetScreenTimeout = viewModel::setScreenTimeout,
                                        onSetRefreshRate = viewModel::setRefreshRatePreset,
                                        onToggleExtraDim = viewModel::toggleExtraDim,
                                        onShowInfo = viewModel::showInfo
                                    )

                                    AppTab.CONTAINMENT -> ContainmentScreen(
                                        state = state,
                                        initialFilter = pendingContainmentFilter,
                                        onConsumeInitialFilter = { pendingContainmentFilter = null },
                                        onLoadApps = viewModel::loadContainmentApps,
                                        onSetLevel = viewModel::setAppContainment,
                                        onToggleProtection = viewModel::toggleAppProtection,
                                        onToggleIgnoreDrainer = viewModel::toggleIgnoreDrainer,
                                        onToggleTotalFirewall = viewModel::toggleAppTotalFirewall,
                                        onToggleSensorsIdle = viewModel::toggleAppSensorsIdle,
                                        onTogglePrivacyHardening = viewModel::toggleAppPrivacyHardening,
                                        onToggleForegroundServiceBlock = viewModel::toggleAppForegroundServiceBlock,
                                        onCancelAppJobs = viewModel::cancelAppJobs,
                                        onApplyPreset = viewModel::applyAppPreset,
                                        onUninstallApp = viewModel::uninstallUserAppFromContainment,
                                        onApplyAllRecommended = viewModel::applyAllRecommendedContainment,
                                        onCleanLockedApps = viewModel::cleanLockedAppsKeepBatteryGuru,
                                        onDisconnectShizuku = viewModel::disconnectShizuku,
                                        onShowInfo = viewModel::showInfo
                                    )

                                    AppTab.GAMING -> GamingLabScreen(
                                        state = state,
                                        onLoad = viewModel::loadGamingLab,
                                        onSilentRefresh = viewModel::refreshGamingGamesSilently,
                                        onEnableMtkAll = viewModel::enableMtkDriverAllGames,
                                        onToggleMtk = viewModel::toggleMtkDriver,
                                        onToggleAngle = viewModel::toggleAngle,
                                        onToggleSsruVip = viewModel::toggleGameSsruVip,
                                        onTogglePowerKeeper120Hz = viewModel::toggleGamePowerKeeper120Hz,
                                        onSetCmdGame = viewModel::setCmdGameProfile,
                                        onCompileGameSpeed = viewModel::compileGameSpeed,
                                        onPrepareGameSession = viewModel::prepareGameSession,
                                        onOpenRobloxExtras = viewModel::openRobloxExtrasSheet,
                                        onToggleOneTapGameMode = viewModel::toggleOneTapGameMode,
                                        onSetRefreshRate = viewModel::setRefreshRatePreset,
                                        onToggleRestrictBackground = viewModel::toggleGamingRestrictBackground,
                                        onPurgePageCache = viewModel::purgeGamingPageCache,
                                        onShowInfo = viewModel::showInfo
                                    )

                                    AppTab.MAINTENANCE -> MaintenanceScreen(
                                        state = state,
                                        onRunFstrimArt = viewModel::runFstrimAndArtCleanup,
                                        onDisableMemExt = viewModel::disableMemoryExtension,
                                        onRemoveGhost999 = viewModel::removeGhostUser999,
                                        onLoadCompiledApps = viewModel::loadCompiledApps,
                                        onCompileApp = viewModel::compileApp,
                                        onCompileAllApps = viewModel::compileAllApps,
                                        onOpenBatteryTracker = { showBatteryTracker = true },
                                        onDismissDiskDelta = viewModel::dismissDiskDelta,
                                        onShowInfo = viewModel::showInfo
                                    )
                                }
                            }

                            // Non-intrusive Obsidian Busy Overlay with Animated Mascot Entrance
                            AnimatedVisibility(
                                visible = state.isBusy,
                                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = HyperMotion.RevealSpring),
                                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(ObsidianColors.BgDeep.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(horizontal = 28.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(ObsidianColors.SurfaceGlassStrong)
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MascotSlot(
                                            drawableRes = R.drawable.mascot_working,
                                            slotLabel = tr("optimizing"),
                                            size = 72.dp,
                                            accent = ObsidianColors.CyanNeon
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column {
                                            LinearProgressIndicator(
                                                color = ObsidianColors.CyanNeon,
                                                trackColor = ObsidianColors.BorderSubtle,
                                                modifier = Modifier.width(170.dp)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = state.busyMessage.ifBlank { tr("processing") },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ObsidianColors.TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    state.activeInfoSheet?.let { info ->
                        ObsidianInfoSheet(info = info, onDismiss = viewModel::dismissInfo)
                    }

                    if (state.showDebugConsole) {
                        DebugConsoleSheet(
                            diagnosticsLine = viewModel.getShizukuDiagnostics(),
                            onRunSelfTest = viewModel::runDebugSelfTest,
                            onForceDirectEngine = viewModel::forceDirectEngineConnect,
                            onDismiss = viewModel::closeDebugConsole
                        )
                    }

                    if (showLanguageSheet) {
                        LanguagePickerSheet(
                            languages = langManager.availableLanguages,
                            activeCode = appStrings.code,
                            onSelect = langManager::selectLanguage,
                            onDismiss = { showLanguageSheet = false }
                        )
                    }

                    if (state.showRobloxExtrasSheet) {
                        RobloxExtrasSheet(
                            state = state.robloxExtras,
                            connected = state.shizukuStatus == com.megabyte11.hypersuck.core.shizuku.ShizukuStatus.CONNECTED,
                            isBusy = state.isBusy,
                            onApply = viewModel::applyRobloxExtras,
                            onRevert = viewModel::revertRobloxExtras,
                            onPurgePageCache = viewModel::purgeGamingPageCache,
                            onCompileRobloxSpeed = {
                                val robloxGame = state.gamesList.firstOrNull {
                                    it.packageName == com.megabyte11.hypersuck.data.repository.RobloxExtrasRepository.ROBLOX_PKG
                                }
                                if (robloxGame != null) viewModel.compileGameSpeed(robloxGame)
                            },
                            onShowInfo = viewModel::showInfo,
                            onDismiss = viewModel::closeRobloxExtrasSheet
                        )
                    }

                    if (state.showApkInstallerSheet) {
                        ApkInstallerSheet(
                            selection = state.selectedApkInfo,
                            lastResult = state.lastApkInstallResult,
                            usbInstallEnabled = state.apkUsbInstallEnabled,
                            isCheckingUsbInstall = state.isCheckingApkUsbInstall,
                            connected = state.shizukuStatus == com.megabyte11.hypersuck.core.shizuku.ShizukuStatus.CONNECTED,
                            isBusy = state.isBusy,
                            onRecheckUsbInstall = viewModel::recheckApkUsbInstall,
                            onPickUri = viewModel::onApkUriSelected,
                            onInstallConfirmed = viewModel::installSelectedApk,
                            onDismiss = viewModel::closeApkInstallerSheet
                        )
                    }

                    if (state.showMaterialYouSheet) {
                        MaterialYouSheet(
                            current = state.materialYouState,
                            connected = state.shizukuStatus == com.megabyte11.hypersuck.core.shizuku.ShizukuStatus.CONNECTED,
                            isBusy = state.isBusy,
                            onApply = viewModel::applyMaterialYouColor,
                            onRestoreSystem = viewModel::restoreMaterialYouSystemColor,
                            onDismiss = viewModel::closeMaterialYouSheet
                        )
                    }
                }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            // Guarantees ZERO background Shizuku UserService processes when HyperSuck exits
            (application as HyperSuckApp).shizukuClient.unregisterAndDisconnect()
        }
    }

    /**
     * Requests the highest native display refresh rate (120 Hz / 144 Hz) for HyperSuck's own UI
     * and Compose animations, with 0% background overhead.
     */
    private fun enableHighRefreshRateWindow() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val curMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter { it.physicalWidth == curMode.physicalWidth && it.physicalHeight == curMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: activeDisplay.supportedModes.maxByOrNull { it.refreshRate }
                ?: return
            if (bestMode.refreshRate >= 90f) {
                val lp = window.attributes
                lp.preferredDisplayModeId = bestMode.modeId
                lp.preferredRefreshRate = bestMode.refreshRate
                window.attributes = lp
            }
        }
    }
}
