package com.megabyte11.hypersuck.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.catalog.DebloatCatalog
import com.megabyte11.hypersuck.domain.model.AppContainmentItem
import com.megabyte11.hypersuck.domain.model.ContainmentLevel
import com.megabyte11.hypersuck.domain.model.DrainCause
import com.megabyte11.hypersuck.domain.model.DrainSeverity
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContainmentScreen(
    state: MainUiState,
    initialFilter: String? = null,
    onConsumeInitialFilter: () -> Unit = {},
    onLoadApps: () -> Unit,
    onSetLevel: (AppContainmentItem, ContainmentLevel) -> Unit,
    onToggleProtection: (AppContainmentItem) -> Unit,
    onToggleIgnoreDrainer: (AppContainmentItem) -> Unit,
    onToggleTotalFirewall: (AppContainmentItem) -> Unit,
    onToggleSensorsIdle: (AppContainmentItem) -> Unit,
    onTogglePrivacyHardening: (AppContainmentItem) -> Unit,
    onToggleForegroundServiceBlock: (AppContainmentItem) -> Unit,
    onCancelAppJobs: (AppContainmentItem) -> Unit,
    onApplyPreset: (AppContainmentItem, String) -> Unit,
    onUninstallApp: (AppContainmentItem) -> Unit,
    onApplyAllRecommended: () -> Unit,
    onCleanLockedApps: () -> Unit,
    onDisconnectShizuku: () -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    var filter by remember { mutableStateOf("TARGET") }
    var searchQuery by remember { mutableStateOf("") }
    var showGuide by remember { mutableStateOf(false) }
    var customizePkg by remember { mutableStateOf<String?>(null) }
    var pendingUninstallItem by remember { mutableStateOf<AppContainmentItem?>(null) }

    LaunchedEffect(connected) {
        if (connected && state.containmentApps.isEmpty()) onLoadApps()
    }

    LaunchedEffect(initialFilter) {
        if (!initialFilter.isNullOrBlank()) {
            filter = initialFilter
            if (connected && state.containmentApps.isEmpty()) onLoadApps()
            onConsumeInitialFilter()
        }
    }

    val activeSheetItem = customizePkg?.let { pkg ->
        state.containmentApps.firstOrNull { it.packageName == pkg }
    }

    val targetCount = remember(state.containmentApps) {
        state.containmentApps.count { !it.isProtectedCritical }
    }
    val strictApps = remember(state.containmentApps) {
        state.containmentApps
            .filter {
                !it.isProtectedCritical &&
                    !it.isIgnoredDrainer &&
                    (it.drainSeverity != DrainSeverity.NONE ||
                        (it.recommendedLevel == ContainmentLevel.STRICT_RESTRICTED && it.currentBgMode == "allow"))
            }
            .sortedWith(
                compareByDescending<AppContainmentItem> { it.drainSeverity == DrainSeverity.HIGH }
                    .thenByDescending { it.drainSeverity == DrainSeverity.MODERATE }
                    .thenByDescending { it.drainScore }
                    .thenBy { it.label.lowercase() }
            )
    }
    val strictCount = strictApps.size
    val protectedCount = remember(state.containmentApps) {
        state.containmentApps.count { it.isProtectedCritical }
    }

    val shown = remember(state.containmentApps, strictApps, filter, searchQuery) {
        val base = when (filter) {
            "TARGET" -> state.containmentApps.filter { !it.isProtectedCritical }
            "STRICT" -> strictApps
            "PROTECTED" -> state.containmentApps.filter { it.isProtectedCritical }
            else -> state.containmentApps
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    // Per-App Customize ModalBottomSheet (Diseño C)
    if (activeSheetItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val item = activeSheetItem
        val currentLevel = resolveContainmentLevel(item)
        val canAct = connected && !state.isBusy
        val canHibernate = !item.isProtectedCritical && !item.isGame && !item.isSystem

        ModalBottomSheet(
            onDismissRequest = { customizePkg = null },
            sheetState = sheetState,
            containerColor = ObsidianColors.BgElevated,
            dragHandle = { BottomSheetDefaults.DragHandle(color = ObsidianColors.BorderSubtle) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RealAppIcon(
                        packageName = item.packageName,
                        fallbackIcon = if (item.isGame) Icons.Rounded.SportsEsports else Icons.Rounded.Apps,
                        accent = if (item.isProtectedCritical) ObsidianColors.EmeraldCool else ObsidianColors.CyanNeon,
                        size = 48.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.packageName,
                            fontSize = 11.sp,
                            color = ObsidianColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            label = "Bucket ${item.currentBucket} · bg:${item.currentBgMode}",
                            accent = ObsidianColors.CyanNeon
                        )
                    }
                }

                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.4f))

                // Section 1: Persistent Containment
                Text(
                    text = tr("apps_sheet_sec_containment"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ObsidianColors.CyanNeon
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SheetLevelChip(
                        label = tr("apps_status_free"),
                        icon = Icons.Rounded.Bolt,
                        accent = ObsidianColors.AmberWarn,
                        selected = currentLevel == ContainmentLevel.FREE,
                        enabled = canAct,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetLevel(item, ContainmentLevel.FREE) }
                    )
                    SheetLevelChip(
                        label = tr("apps_status_sleeping"),
                        icon = Icons.Rounded.Bedtime,
                        accent = ObsidianColors.CobaltElectric,
                        selected = currentLevel == ContainmentLevel.ON_DEMAND_RARE,
                        enabled = canAct && !item.isProtectedCritical,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetLevel(item, ContainmentLevel.ON_DEMAND_RARE) }
                    )
                    SheetLevelChip(
                        label = tr("apps_status_frozen"),
                        icon = Icons.Rounded.AcUnit,
                        accent = ObsidianColors.CyanNeon,
                        selected = currentLevel == ContainmentLevel.STRICT_RESTRICTED,
                        enabled = canAct && !item.isProtectedCritical,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetLevel(item, ContainmentLevel.STRICT_RESTRICTED) }
                    )
                    SheetLevelChip(
                        label = tr("apps_status_hibernated"),
                        icon = Icons.Rounded.NightsStay,
                        accent = ObsidianColors.VioletCyber,
                        selected = currentLevel == ContainmentLevel.HIBERNATED,
                        enabled = canAct && canHibernate,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetLevel(item, ContainmentLevel.HIBERNATED) }
                    )
                }

                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.4f))

                // Section 2: Network & Sensors
                Text(
                    text = tr("apps_sheet_sec_net_sensors"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ObsidianColors.VioletCyber
                )
                SheetSwitchRow(
                    icon = Icons.Rounded.WifiOff,
                    title = tr("apps_fw_total_title"),
                    subtitle = tr("apps_fw_total_sub"),
                    checked = item.isTotalNetBlocked,
                    enabled = canAct && !item.isProtectedCritical,
                    accent = ObsidianColors.CoralDanger,
                    onCheckedChange = { onToggleTotalFirewall(item) }
                )
                SheetSwitchRow(
                    icon = Icons.Rounded.SensorsOff,
                    title = tr("apps_sensors_title"),
                    subtitle = tr("apps_sensors_sub"),
                    checked = item.isSensorsIdle,
                    enabled = canAct && !item.isProtectedCritical,
                    accent = ObsidianColors.AmberWarn,
                    onCheckedChange = { onToggleSensorsIdle(item) }
                )
                SheetSwitchRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = tr("apps_privacy_title"),
                    subtitle = tr("apps_privacy_sub"),
                    checked = item.isPrivacyHardened,
                    enabled = canAct && !item.isProtectedCritical,
                    accent = ObsidianColors.EmeraldCool,
                    onCheckedChange = { onTogglePrivacyHardening(item) }
                )

                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.4f))

                // Section 3: Advanced
                Text(
                    text = tr("apps_sheet_sec_advanced"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ObsidianColors.AmberWarn
                )
                SheetSwitchRow(
                    icon = Icons.Rounded.LayersClear,
                    title = tr("apps_fg_block_title"),
                    subtitle = tr("apps_fg_block_sub"),
                    checked = item.isForegroundServiceBlocked,
                    enabled = canAct,
                    accent = ObsidianColors.AmberWarn,
                    onCheckedChange = { onToggleForegroundServiceBlock(item) }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianColors.AmberWarn.copy(alpha = 0.12f))
                        .border(1.dp, ObsidianColors.AmberWarn.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ObsidianColors.AmberWarn, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("apps_fg_block_warn"),
                        fontSize = 11.sp,
                        color = ObsidianColors.AmberWarn,
                        lineHeight = 14.sp
                    )
                }

                if (item.pendingJobCount > 0) {
                    OutlinedButton(
                        onClick = { onCancelAppJobs(item) },
                        enabled = canAct,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.CyanNeon),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("apps_cancel_jobs_btn", item.pendingJobCount), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                SheetSwitchRow(
                    icon = if (item.isProtectedCritical) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                    title = tr("apps_protect_switch_title"),
                    subtitle = tr("apps_protect_switch_sub"),
                    checked = item.isProtectedCritical,
                    enabled = true,
                    accent = ObsidianColors.EmeraldCool,
                    onCheckedChange = { onToggleProtection(item) }
                )

                SheetSwitchRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = tr("apps_ignore_switch_title"),
                    subtitle = tr("apps_ignore_switch_sub"),
                    checked = item.isIgnoredDrainer,
                    enabled = true,
                    accent = ObsidianColors.CyanNeon,
                    onCheckedChange = { onToggleIgnoreDrainer(item) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${item.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.BorderSubtle),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("apps_xiaomi_battery_btn"), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    if (!item.isProtectedCritical) {
                        OutlinedButton(
                            onClick = { pendingUninstallItem = item },
                            enabled = canAct,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ObsidianColors.CoralDanger.copy(alpha = 0.12f),
                                contentColor = ObsidianColors.CoralDanger
                            ),
                            shape = RoundedCornerShape(11.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(tr("apps_uninstall_btn"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    // Uninstall confirmation modal with WARNING mascot slot
    pendingUninstallItem?.let { target ->
        val isCritical = target.packageName in DebloatCatalog.CRITICAL_BOOTLOOP_PACKAGES
        val accent = if (isCritical) ObsidianColors.CoralDanger else ObsidianColors.AmberWarn
        AlertDialog(
            onDismissRequest = { pendingUninstallItem = null },
            containerColor = ObsidianColors.BgElevated,
            icon = {
                OptionalMascotSlot(
                    variant = MascotVariant.WARNING,
                    slotLabel = target.label,
                    size = 76.dp,
                    accent = accent
                )
            },
            title = {
                Text(
                    text = if (isCritical) tr("debloat_warn_title") else tr("apps_uninstall_confirm_title"),
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            },
            text = {
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = target.label,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianColors.TextPrimary
                        )
                        Text(
                            text = target.packageName,
                            fontSize = 11.sp,
                            color = ObsidianColors.TextMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isCritical) tr("debloat_warn_risk") else tr("apps_uninstall_confirm_body"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingUninstallItem = null
                        customizePkg = null
                        onUninstallApp(target)
                    },
                    enabled = !isCritical,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (isCritical) Color.White else ObsidianColors.BgDeep
                    )
                ) {
                    Text(tr("apps_uninstall_btn"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUninstallItem = null }) {
                    Text(tr("cancel"), color = ObsidianColors.TextPrimary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                icon = Icons.Rounded.AcUnit,
                title = tr("apps_title"),
                subtitle = tr("apps_sub"),
                accent = ObsidianColors.CyanNeon,
                trailing = {
                    IconButton(onClick = onLoadApps, enabled = connected && !state.isBusy) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr("reload"), tint = ObsidianColors.CyanNeon)
                    }
                }
            )
        }

        // Quick master actions card
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.CyanNeon.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.Bolt, accent = ObsidianColors.CyanNeon, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("apps_master_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.5.sp)
                        Text(
                            tr("apps_master_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("apps_master_info_title"),
                                whatItDoes = s.str("apps_master_info_body"),
                                whatItAffects = s.str("apps_master_info_affects"),
                                howToRevert = s.str("apps_master_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApplyAllRecommended,
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.CobaltElectric),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("apps_btn_optimize_all"), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onDisconnectShizuku,
                        enabled = connected,
                        modifier = Modifier.tactilePressScale(enabled = connected).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.BorderSubtle),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("apps_btn_stop_shizuku"), fontSize = 12.sp, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCleanLockedApps,
                    enabled = connected && !state.isBusy,
                    modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).fillMaxWidth(),
                    border = BorderStroke(1.dp, ObsidianColors.AmberWarn.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.AmberWarn),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("apps_btn_clean_locks"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        // 3-segment filter bar
        item {
            ObsidianSegmentedBar(
                options = listOf(
                    SegmentOption("TARGET", tr("apps_filter_target"), Icons.Rounded.Tune, ObsidianColors.CyanNeon, targetCount),
                    SegmentOption("STRICT", tr("apps_filter_strict"), Icons.Rounded.LocalFireDepartment, ObsidianColors.AmberWarn, strictCount),
                    SegmentOption("PROTECTED", tr("apps_filter_protected"), Icons.Rounded.VerifiedUser, ObsidianColors.EmeraldCool, protectedCount)
                ),
                selected = filter,
                onSelect = { filter = it }
            )
        }

        item {
            ObsidianSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = tr("apps_search"),
                accent = ObsidianColors.CyanNeon
            )
        }

        // Collapsible guide
        item {
            val guideChevronRot by animateFloatAsState(
                targetValue = if (showGuide) 180f else 0f,
                animationSpec = HyperMotion.RevealSpring,
                label = "guideChevron"
            )
            ObsidianGlassCard(
                modifier = Modifier.animateContentSize(),
                accentBorder = ObsidianColors.BorderSubtle.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showGuide = !showGuide },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = ObsidianColors.CyanNeon, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("apps_guide_title"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ObsidianColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = ObsidianColors.CyanNeon,
                        modifier = Modifier.graphicsLayer { rotationZ = guideChevronRot }
                    )
                }
                AnimatedVisibility(
                    visible = showGuide,
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(tr("apps_guide_free"), fontSize = 11.5.sp, color = ObsidianColors.TextSecondary)
                        Text(tr("apps_guide_sleep"), fontSize = 11.5.sp, color = ObsidianColors.CobaltElectric)
                        Text(tr("apps_guide_freeze"), fontSize = 11.5.sp, color = ObsidianColors.CyanNeon)
                        Text(tr("apps_guide_hib"), fontSize = 11.5.sp, color = ObsidianColors.VioletCyber)
                        HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 3.dp))
                        Text(tr("apps_guide_10008"), fontSize = 11.sp, color = ObsidianColors.TextMuted)
                        Text(tr("apps_guide_net"), fontSize = 11.sp, color = ObsidianColors.CoralDanger)
                        Text(tr("apps_guide_chain3"), fontSize = 11.sp, color = ObsidianColors.CoralDanger)
                        Text(tr("apps_guide_sensors"), fontSize = 11.sp, color = ObsidianColors.AmberWarn)
                        Text(tr("apps_guide_privacy"), fontSize = 11.sp, color = ObsidianColors.EmeraldCool)
                        Text(tr("apps_guide_fg"), fontSize = 11.sp, color = ObsidianColors.AmberWarn)
                    }
                }
            }
        }

        // Diseño C App Rows
        if (state.isBusy && state.containmentApps.isEmpty()) {
            items(6) { ShimmerSkeletonCard(showBottomBar = true) }
        } else if (filter == "STRICT") {
            val highApps = shown.filter { it.drainSeverity == DrainSeverity.HIGH }
            val modApps = shown.filter { it.drainSeverity != DrainSeverity.HIGH }
            if (shown.isEmpty()) {
                item {
                    ObsidianGlassCard(accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LeadingIconBadge(Icons.Rounded.VerifiedUser, ObsidianColors.EmeraldCool, 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tr("apps_strict_empty"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                if (highApps.isNotEmpty()) {
                    item(key = "header_high_drainers") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Radar, contentDescription = null, tint = ObsidianColors.CoralDanger, modifier = Modifier.size(16.dp))
                            Text(
                                text = tr("apps_strict_section_high", highApps.size),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.CoralDanger
                            )
                        }
                    }
                    items(highApps, key = { it.packageName }) { item ->
                        ContainmentAppCard(
                            item = item,
                            isStrictTab = true,
                            connected = connected,
                            isBusy = state.isBusy,
                            modifier = Modifier.animateItem(),
                            onCustomize = { customizePkg = item.packageName },
                            onApplyPreset = { preset -> onApplyPreset(item, preset) },
                            onToggleIgnoreDrainer = { onToggleIgnoreDrainer(item) }
                        )
                    }
                }
                if (modApps.isNotEmpty()) {
                    item(key = "header_mod_drainers") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = ObsidianColors.AmberWarn, modifier = Modifier.size(16.dp))
                            Text(
                                text = tr("apps_strict_section_mod", modApps.size),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.AmberWarn
                            )
                        }
                    }
                    items(modApps, key = { it.packageName }) { item ->
                        ContainmentAppCard(
                            item = item,
                            isStrictTab = true,
                            connected = connected,
                            isBusy = state.isBusy,
                            modifier = Modifier.animateItem(),
                            onCustomize = { customizePkg = item.packageName },
                            onApplyPreset = { preset -> onApplyPreset(item, preset) },
                            onToggleIgnoreDrainer = { onToggleIgnoreDrainer(item) }
                        )
                    }
                }
            }
        } else {
            items(shown, key = { it.packageName }) { item ->
                ContainmentAppCard(
                    item = item,
                    isStrictTab = false,
                    connected = connected,
                    isBusy = state.isBusy,
                    modifier = Modifier.animateItem(),
                    onCustomize = { customizePkg = item.packageName },
                    onApplyPreset = { preset -> onApplyPreset(item, preset) },
                    onToggleIgnoreDrainer = { onToggleIgnoreDrainer(item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContainmentAppCard(
    item: AppContainmentItem,
    isStrictTab: Boolean,
    connected: Boolean,
    isBusy: Boolean,
    modifier: Modifier = Modifier,
    onCustomize: () -> Unit,
    onApplyPreset: (String) -> Unit,
    onToggleIgnoreDrainer: () -> Unit
) {
    val currentLevel = resolveContainmentLevel(item)
    val (statusLabel, statusIcon, statusColor) = when {
        item.isProtectedCritical -> Triple(tr("apps_status_protected"), Icons.Rounded.VerifiedUser, ObsidianColors.EmeraldCool)
        currentLevel == ContainmentLevel.HIBERNATED -> Triple(tr("apps_status_hibernated"), Icons.Rounded.NightsStay, ObsidianColors.VioletCyber)
        currentLevel == ContainmentLevel.STRICT_RESTRICTED -> Triple(tr("apps_status_frozen"), Icons.Rounded.AcUnit, ObsidianColors.CyanNeon)
        currentLevel == ContainmentLevel.ON_DEMAND_RARE -> Triple(tr("apps_status_sleeping"), Icons.Rounded.Bedtime, ObsidianColors.CobaltElectric)
        else -> Triple(tr("apps_status_free"), Icons.Rounded.Bolt, ObsidianColors.AmberWarn)
    }
    val selectedPreset = when (currentLevel) {
        ContainmentLevel.FREE -> "normal"
        ContainmentLevel.ON_DEMAND_RARE -> "strict"
        ContainmentLevel.STRICT_RESTRICTED, ContainmentLevel.HIBERNATED -> "max"
    }

    val borderColor = when {
        item.isProtectedCritical -> ObsidianColors.EmeraldCool.copy(alpha = 0.45f)
        isStrictTab && item.drainSeverity == DrainSeverity.HIGH -> ObsidianColors.CoralDanger.copy(alpha = 0.58f)
        isStrictTab && item.drainSeverity == DrainSeverity.MODERATE -> ObsidianColors.AmberWarn.copy(alpha = 0.45f)
        currentLevel != ContainmentLevel.FREE -> statusColor.copy(alpha = 0.42f)
        else -> ObsidianColors.BorderSubtle.copy(alpha = 0.55f)
    }

    ObsidianGlassCard(
        modifier = modifier,
        accentBorder = borderColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RealAppIcon(
                packageName = item.packageName,
                fallbackIcon = if (item.isGame) Icons.Rounded.SportsEsports else Icons.Rounded.Apps,
                accent = statusColor,
                size = 42.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(label = statusLabel, accent = statusColor, icon = statusIcon)
                    if (item.drainSeverity != DrainSeverity.NONE) {
                        val (causeLbl, causeClr) = when (item.drainCause) {
                            DrainCause.BG_WAKER -> tr("apps_cause_waker") to ObsidianColors.AmberWarn
                            DrainCause.INSISTENT_PROCESS -> tr("apps_cause_insistent") to ObsidianColors.VioletCyber
                            else -> tr("apps_cause_hidden") to ObsidianColors.CoralDanger
                        }
                        StatusPill(label = causeLbl, accent = causeClr)
                    }
                    if (item.isTotalNetBlocked) CompactCodeBadge("R", ObsidianColors.CoralDanger)
                    if (item.isSensorsIdle) CompactCodeBadge("S", ObsidianColors.AmberWarn)
                    if (item.isPrivacyHardened) CompactCodeBadge("P", ObsidianColors.EmeraldCool)
                    if (item.isForegroundServiceBlocked) CompactCodeBadge("1P", ObsidianColors.AmberWarn)
                    if (item.pendingJobCount > 0) {
                        StatusPill(
                            label = "${item.pendingJobCount} jobs",
                            accent = ObsidianColors.CyanNeon
                        )
                    }
                }
            }
            IconButton(
                onClick = onCustomize,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianColors.BgDeep.copy(alpha = 0.65f))
                    .border(1.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = tr("apps_customize_btn"),
                    tint = ObsidianColors.CyanNeon,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (item.drainSeverity != DrainSeverity.NONE) {
            val s = LocalStrings.current
            val metricBits = buildList {
                add(s.str("apps_drain_fg_bg_fmt", item.fgMinutes.toInt(), item.bgMinutes.toInt()))
                if (item.drainBgMah >= 0.5f) add("${"%.1f".format(item.drainBgMah)} mAh")
                if (item.drainWakeups > 0) add("${item.drainWakeups} wake")
                if (item.pendingJobCount > 0) add("${item.pendingJobCount} jobs")
                if (item.drainActiveServices > 0) add("${item.drainActiveServices} svc")
                if (item.drainRamMb > 0) add("${item.drainRamMb} MB")
            }
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ObsidianColors.BgDeep.copy(alpha = 0.5f))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metricBits.joinToString(" · "),
                    fontSize = 10.5.sp,
                    color = ObsidianColors.TextSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (isStrictTab) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("apps_ignore_drainer_btn"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianColors.CyanNeon,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(ObsidianColors.CyanNeon.copy(alpha = 0.14f))
                            .border(0.8.dp, ObsidianColors.CyanNeon.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .clickable(onClick = onToggleIgnoreDrainer)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(9.dp))

        if (item.isProtectedCritical) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianColors.EmeraldCool.copy(alpha = 0.1f))
                    .border(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onCustomize)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ObsidianColors.EmeraldCool, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("apps_protected_tap_gear"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ObsidianColors.EmeraldCool,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ObsidianColors.EmeraldCool, modifier = Modifier.size(16.dp))
            }
        } else {
            ObsidianSegmentedBar(
                options = listOf(
                    SegmentOption("normal", tr("apps_preset_normal"), Icons.Rounded.Bolt, ObsidianColors.AmberWarn),
                    SegmentOption("strict", tr("apps_preset_strict"), Icons.Rounded.Bedtime, ObsidianColors.CyanNeon),
                    SegmentOption("max", tr("apps_preset_max"), Icons.Rounded.NightsStay, ObsidianColors.VioletCyber)
                ),
                selected = selectedPreset,
                enabled = connected && !isBusy,
                compact = true,
                onSelect = { preset ->
                    if (preset != selectedPreset) {
                        onApplyPreset(preset)
                    }
                }
            )
        }
    }
}

private fun resolveContainmentLevel(item: AppContainmentItem): ContainmentLevel = when {
    item.isHibernated -> ContainmentLevel.HIBERNATED
    item.currentBgMode == "allow" -> ContainmentLevel.FREE
    item.currentBucket >= 45 -> ContainmentLevel.STRICT_RESTRICTED
    else -> ContainmentLevel.ON_DEMAND_RARE
}

@Composable
private fun CompactCodeBadge(code: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(0.8.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = code, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = accent)
    }
}

@Composable
private fun SheetLevelChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) accent.copy(alpha = 0.24f) else ObsidianColors.BgDeep.copy(alpha = 0.65f)
    val border = if (selected) accent else ObsidianColors.BorderSubtle.copy(alpha = 0.5f)
    val fg = when {
        !enabled -> ObsidianColors.TextMuted.copy(alpha = 0.45f)
        selected -> accent
        else -> ObsidianColors.TextSecondary
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(11.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SheetSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianColors.BgDeep.copy(alpha = 0.52f))
            .border(1.dp, if (checked) accent.copy(alpha = 0.45f) else ObsidianColors.BorderSubtle.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (checked) accent else ObsidianColors.TextMuted, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ObsidianColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 10.5.sp, color = ObsidianColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        ObsidianGlowSwitch(
            checked = checked,
            enabled = enabled,
            activeColor = accent,
            onCheckedChange = onCheckedChange
        )
    }
}
