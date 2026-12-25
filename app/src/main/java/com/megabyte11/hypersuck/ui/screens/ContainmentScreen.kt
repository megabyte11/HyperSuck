package com.megabyte11.hypersuck.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.model.AppContainmentItem
import com.megabyte11.hypersuck.domain.model.ContainmentLevel
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@Composable
fun ContainmentScreen(
    state: MainUiState,
    onLoadApps: () -> Unit,
    onSetLevel: (AppContainmentItem, ContainmentLevel) -> Unit,
    onToggleProtection: (AppContainmentItem) -> Unit,
    onToggleTotalFirewall: (AppContainmentItem) -> Unit,
    onToggleSensorsIdle: (AppContainmentItem) -> Unit,
    onTogglePrivacyHardening: (AppContainmentItem) -> Unit,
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

    LaunchedEffect(connected) {
        if (connected && state.containmentApps.isEmpty()) onLoadApps()
    }

    val targetCount = remember(state.containmentApps) {
        state.containmentApps.count { !it.isProtectedCritical }
    }
    val strictCount = remember(state.containmentApps) {
        state.containmentApps.count { it.recommendedLevel == ContainmentLevel.STRICT_RESTRICTED }
    }
    val protectedCount = remember(state.containmentApps) {
        state.containmentApps.count { it.isProtectedCritical }
    }

    val shown = remember(state.containmentApps, filter, searchQuery) {
        val base = when (filter) {
            "TARGET" -> state.containmentApps.filter { !it.isProtectedCritical }
            "STRICT" -> state.containmentApps.filter { it.recommendedLevel == ContainmentLevel.STRICT_RESTRICTED }
            "PROTECTED" -> state.containmentApps.filter { it.isProtectedCritical }
            else -> state.containmentApps
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

        // Clean symmetrical quick-action card (details tucked inside (i))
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
                Spacer(Modifier.height(12.dp))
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

        // Symmetrical 3-segment filter bar with icons & counts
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

        // Collapsible plain-Spanish legend explaining all 4 modes + badges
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
                    }
                }
            }
        }

        // Shimmer Skeleton loading state
        if (state.isBusy && state.containmentApps.isEmpty()) {
            items(6) { ShimmerSkeletonCard(showBottomBar = true) }
        } else {
            items(shown, key = { it.packageName }) { item ->
                val currentLevel = when {
                    item.isHibernated -> ContainmentLevel.HIBERNATED
                    item.currentBgMode == "allow" -> ContainmentLevel.FREE
                    item.currentBucket >= 45 -> ContainmentLevel.STRICT_RESTRICTED
                    else -> ContainmentLevel.ON_DEMAND_RARE
                }

                // Human-readable semantic status
                val (statusLabel, statusIcon, statusColor) = when {
                    item.isProtectedCritical -> Triple(tr("apps_status_protected"), Icons.Rounded.VerifiedUser, ObsidianColors.EmeraldCool)
                    currentLevel == ContainmentLevel.HIBERNATED -> Triple(tr("apps_status_hibernated"), Icons.Rounded.NightsStay, ObsidianColors.VioletCyber)
                    currentLevel == ContainmentLevel.STRICT_RESTRICTED -> Triple(tr("apps_status_frozen"), Icons.Rounded.AcUnit, ObsidianColors.CyanNeon)
                    currentLevel == ContainmentLevel.ON_DEMAND_RARE -> Triple(tr("apps_status_sleeping"), Icons.Rounded.Bedtime, ObsidianColors.CobaltElectric)
                    else -> Triple(tr("apps_status_free"), Icons.Rounded.Bolt, ObsidianColors.AmberWarn)
                }

                ObsidianGlassCard(
                    modifier = Modifier.animateItem(),
                    accentBorder = when {
                        item.isProtectedCritical -> ObsidianColors.EmeraldCool.copy(alpha = 0.45f)
                        currentLevel != ContainmentLevel.FREE -> statusColor.copy(alpha = 0.42f)
                        else -> ObsidianColors.BorderSubtle.copy(alpha = 0.55f)
                    }
                ) {
                    val haptics = LocalHapticFeedback.current
                    val shieldTint by animateColorAsState(
                        targetValue = if (item.isProtectedCritical) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted.copy(alpha = 0.65f),
                        animationSpec = HyperMotion.ColorSpec,
                        label = "shieldTint"
                    )
                    val shieldScale by animateFloatAsState(
                        targetValue = if (item.isProtectedCritical) 1.14f else 1f,
                        animationSpec = HyperMotion.PressSpring,
                        label = "shieldScale"
                    )
                    val canAct = connected && !state.isBusy

                    // Top Row: Real App Icon + Title/Actions on Line 1 + Single-Row Status & Hibernar on Line 2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RealAppIcon(
                            packageName = item.packageName,
                            fallbackIcon = if (item.isGame) Icons.Rounded.SportsEsports else Icons.Rounded.Apps,
                            accent = statusColor,
                            size = 46.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                InfoIconButton(onClick = {
                                    onShowInfo(
                                        InfoDialogContent(
                                            title = item.label,
                                            whatItDoes = s.str(
                                                "apps_info_body",
                                                statusLabel,
                                                item.packageName,
                                                item.currentBgMode,
                                                if (item.isAutoStartBlocked) "ignore" else "allow",
                                                item.currentWakeLockMode,
                                                item.currentBucket,
                                                if (item.isNetBlocked) s.str("apps_info_blocked") else s.str("apps_info_free"),
                                                item.isHibernated,
                                                if (item.isTotalNetBlocked) s.str("apps_info_blocked") else s.str("apps_info_free"),
                                                if (item.isSensorsIdle) s.str("apps_info_blocked") else s.str("apps_info_free"),
                                                if (item.isPrivacyHardened) s.str("apps_info_blocked") else s.str("apps_info_free")
                                            ),
                                            whatItAffects = if (item.isGame) s.str("apps_info_game_affects") else s.str("apps_info_app_affects"),
                                            howToRevert = s.str("apps_info_revert")
                                        )
                                    )
                                })
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleProtection(item)
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .tactilePressScale(pressedScale = 0.85f)
                                ) {
                                    Icon(
                                        imageVector = if (item.isProtectedCritical) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                        contentDescription = if (item.isProtectedCritical) tr("apps_protect_remove") else tr("apps_protect_add"),
                                        tint = shieldTint,
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = shieldScale
                                                scaleY = shieldScale
                                            }
                                            .size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.parse("package:${item.packageName}")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.BatterySaver,
                                        contentDescription = tr("apps_xiaomi_battery"),
                                        tint = ObsidianColors.AmberWarn,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(label = statusLabel, accent = statusColor, icon = statusIcon)
                                    if (item.isSystem) {
                                        StatusPill(
                                            label = tr("apps_preinstalled_badge"),
                                            accent = ObsidianColors.TextMuted,
                                            icon = Icons.Rounded.Android
                                        )
                                    }
                                    if (item.isGame) {
                                        MicroIconBadge(
                                            icon = Icons.Rounded.SportsEsports,
                                            accent = ObsidianColors.VioletCyber,
                                            contentDescription = tr("apps_game_badge")
                                        )
                                    }
                                    if (item.isAutoStartBlocked) {
                                        MicroIconBadge(
                                            icon = Icons.Rounded.Block,
                                            accent = ObsidianColors.VioletCyber,
                                            contentDescription = tr("apps_autostart_badge")
                                        )
                                    }
                                    if (item.isNetBlocked) {
                                        MicroIconBadge(
                                            icon = Icons.Rounded.WifiOff,
                                            accent = ObsidianColors.CoralDanger,
                                            contentDescription = tr("apps_net_badge")
                                        )
                                    }
                                    if (item.isTotalNetBlocked) {
                                        MicroIconBadge(
                                            icon = Icons.Rounded.CloudOff,
                                            accent = ObsidianColors.CoralDanger,
                                            contentDescription = tr("apps_chain3_badge")
                                        )
                                    }
                                    if (item.isSensorsIdle) {
                                        MicroIconBadge(
                                            icon = Icons.Rounded.SensorsOff,
                                            accent = ObsidianColors.AmberWarn,
                                            contentDescription = tr("apps_sensors_badge")
                                        )
                                    }
                                    if (item.isPrivacyHardened) {
                                        MicroIconBadge(
                                            icon = Icons.Rounded.PrivacyTip,
                                            accent = ObsidianColors.EmeraldCool,
                                            contentDescription = tr("apps_privacy_badge")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Row: Symmetrical 3-segment control bar + single compact micro-chip tray
                    if (!item.isProtectedCritical) {
                        Spacer(Modifier.height(10.dp))
                        ObsidianSegmentedBar(
                            options = listOf(
                                SegmentOption(ContainmentLevel.FREE, tr("apps_seg_free"), Icons.Rounded.Bolt, ObsidianColors.AmberWarn),
                                SegmentOption(ContainmentLevel.ON_DEMAND_RARE, tr("apps_seg_sleep"), Icons.Rounded.Bedtime, ObsidianColors.CobaltElectric),
                                SegmentOption(ContainmentLevel.STRICT_RESTRICTED, tr("apps_seg_freeze"), Icons.Rounded.AcUnit, ObsidianColors.CyanNeon)
                            ),
                            selected = currentLevel,
                            enabled = canAct,
                            compact = true,
                            onSelect = { lvl -> onSetLevel(item, lvl) }
                        )
                        Spacer(Modifier.height(7.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (!item.isGame && !item.isSystem) {
                                val hibernated = currentLevel == ContainmentLevel.HIBERNATED
                                AppActionMicroChip(
                                    label = tr("apps_chip_hib_short"),
                                    icon = Icons.Rounded.NightsStay,
                                    accent = ObsidianColors.VioletCyber,
                                    active = hibernated,
                                    enabled = canAct,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetLevel(
                                            item,
                                            if (hibernated) ContainmentLevel.STRICT_RESTRICTED
                                            else ContainmentLevel.HIBERNATED
                                        )
                                    }
                                )
                            }
                            AppActionMicroChip(
                                label = tr("apps_chip_chain3"),
                                icon = Icons.Rounded.CloudOff,
                                accent = ObsidianColors.CoralDanger,
                                active = item.isTotalNetBlocked,
                                enabled = canAct,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTotalFirewall(item)
                                }
                            )
                            AppActionMicroChip(
                                label = tr("apps_chip_sensors"),
                                icon = Icons.Rounded.SensorsOff,
                                accent = ObsidianColors.AmberWarn,
                                active = item.isSensorsIdle,
                                enabled = canAct,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSensorsIdle(item)
                                }
                            )
                            AppActionMicroChip(
                                label = tr("apps_chip_privacy"),
                                icon = Icons.Rounded.PrivacyTip,
                                accent = ObsidianColors.EmeraldCool,
                                active = item.isPrivacyHardened,
                                enabled = canAct,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTogglePrivacyHardening(item)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppActionMicroChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    active: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .tactilePressScale(enabled = enabled)
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (active) accent.copy(alpha = 0.22f)
                else ObsidianColors.BgDeep.copy(alpha = 0.68f)
            )
            .border(
                width = if (active) 1.dp else 0.75.dp,
                color = if (active) accent.copy(alpha = 0.78f)
                else ObsidianColors.BorderSubtle.copy(alpha = 0.48f),
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) accent else ObsidianColors.TextSecondary,
            modifier = Modifier.size(11.5.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) accent else ObsidianColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
