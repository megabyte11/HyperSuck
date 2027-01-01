package com.megabyte11.hypersuck.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.model.GameEntry
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamingLabScreen(
    state: MainUiState,
    onLoad: () -> Unit,
    onEnableMtkAll: () -> Unit,
    onToggleMtk: (GameEntry, Boolean) -> Unit,
    onToggleAngle: (GameEntry, Boolean) -> Unit,
    onToggleSsruVip: (GameEntry, Boolean) -> Unit,
    onTogglePowerKeeper120Hz: (GameEntry, Boolean) -> Unit,
    onSetCmdGame: (GameEntry, String, Int) -> Unit,
    onCompileGameSpeed: (GameEntry) -> Unit,
    onOpenRobloxExtras: () -> Unit,
    onToggleOneTapGameMode: (Boolean) -> Unit,
    onSetRefreshRate: (String) -> Unit,
    onToggleRestrictBackground: (Boolean) -> Unit,
    onPurgePageCache: () -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    val s = LocalStrings.current
    val joy = state.joyoseInfo
    val gpuLabel = state.telemetry.gpuName.ifBlank { "GPU del sistema" }
    val socLabel = state.telemetry.socName.ifBlank { "SoC" }

    LaunchedEffect(connected) {
        if (connected && state.gamesList.isEmpty()) onLoad()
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
                icon = Icons.Rounded.SportsEsports,
                title = tr("gaming_title"),
                subtitle = tr("gaming_sub", gpuLabel, socLabel),
                accent = ObsidianColors.VioletCyber,
                trailing = {
                    IconButton(onClick = onLoad, enabled = connected && !state.isBusy) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr("reload"), tint = ObsidianColors.VioletCyber)
                    }
                }
            )
        }

        // ==================== VISUAL 2x2 HARDWARE STACK GRID ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.VioletCyber.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.Memory, accent = ObsidianColors.VioletCyber, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("gaming_stack_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("gaming_stack_info_title"),
                                whatItDoes = s.str(
                                    "gaming_stack_info_body",
                                    joy.installedVersion.ifBlank { s.str("gaming_stack_installed") },
                                    joy.thermalThresholdRaw.ifBlank { "44 °C" },
                                    if (joy.fpsgoRunning) s.str("gaming_stack_active") else s.str("gaming_stack_inactive"),
                                    joy.magtVersion.ifBlank { "v3" },
                                    if (joy.turboSchedV2) s.str("gaming_stack_active") else s.str("gaming_stack_inactive"),
                                    joy.gfxDriverPackage.ifBlank { "ro.gfx.driver.0" },
                                    if (joy.mtkGameDriverInstalled) s.str("gaming_stack_driver_pkg") else s.str("gaming_stack_driver_vendor")
                                ),
                                whatItAffects = s.str("gaming_stack_info_affects"),
                                howToRevert = s.str("gaming_stack_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStackTile(
                        label = "FPSGO",
                        value = if (joy.fpsgoRunning) tr("gaming_stack_active") else tr("gaming_stack_inactive"),
                        icon = Icons.Rounded.Speed,
                        accent = if (joy.fpsgoRunning) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStackTile(
                        label = "TurboSched v2",
                        value = if (joy.turboSchedV2) tr("gaming_stack_active") else tr("gaming_stack_inactive"),
                        icon = Icons.Rounded.DeveloperBoard,
                        accent = if (joy.turboSchedV2) ObsidianColors.CyanNeon else ObsidianColors.TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStackTile(
                        label = tr("gaming_driver_label"),
                        value = if (joy.mtkGameDriverInstalled) tr("gaming_stack_driver_pkg") else tr("gaming_stack_driver_vendor"),
                        icon = Icons.Rounded.GraphicEq,
                        accent = if (joy.mtkGameDriverInstalled) ObsidianColors.VioletCyber else ObsidianColors.EmeraldCool,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStackTile(
                        label = tr("gaming_margin_label"),
                        value = if (state.telemetry.thermalMarginPercent >= 0) {
                            tr("gaming_margin_val", state.telemetry.thermalMarginPercent)
                        } else joy.thermalThresholdRaw.ifBlank { "44 °C" },
                        icon = Icons.Rounded.Thermostat,
                        accent = if (state.telemetry.thermalMarginPercent in 0..35) ObsidianColors.CoralDanger else ObsidianColors.AmberWarn,
                        modifier = Modifier.weight(1f)
                    )
                }
                val batTemp = state.telemetry.batteryTempC
                val marginPct = state.telemetry.thermalMarginPercent
                if (batTemp > 0f) {
                    val tempText = String.format(java.util.Locale.US, "%.1f", batTemp)
                    val (alertAccent, alertIcon, alertLabel) = when {
                        batTemp >= 42.0f || marginPct in 0..19 -> Triple(
                            ObsidianColors.CoralDanger,
                            Icons.Rounded.WarningAmber,
                            tr("gaming_thermal_hot")
                        )
                        batTemp >= 39.0f || marginPct in 20..35 -> Triple(
                            ObsidianColors.AmberWarn,
                            Icons.Rounded.Thermostat,
                            tr("gaming_thermal_warm")
                        )
                        else -> Triple(
                            ObsidianColors.EmeraldCool,
                            Icons.Rounded.VerifiedUser,
                            tr("gaming_thermal_cool")
                        )
                    }
                    val alertMsg = tr("gaming_thermal_line", tempText, if (marginPct >= 0) marginPct else "--", alertLabel)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(alertAccent.copy(alpha = 0.12f))
                            .border(1.dp, alertAccent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(alertIcon, contentDescription = null, tint = alertAccent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = alertMsg,
                            fontSize = 11.sp,
                            color = alertAccent,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }

        // ==================== EFICIENCIA EN GAMING (< 44 °C · 0% FONDO) ====================
        item {
            val refreshCurrent = when {
                state.telemetry.refreshRateMode == 1 && state.telemetry.userRefreshRate in 85..95 -> "90hz"
                state.telemetry.refreshRateMode == 1 && state.telemetry.userRefreshRate in 55..65 -> "60hz"
                else -> "adaptive"
            }
            ObsidianGlassCard(accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.Eco, accent = ObsidianColors.EmeraldCool, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("gaming_eff_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                        Text(
                            tr("gaming_eff_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("gaming_eff_info_title"),
                                whatItDoes = s.str("gaming_eff_info_body"),
                                whatItAffects = s.str("gaming_eff_info_affects"),
                                howToRevert = s.str("gaming_eff_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr("tweaks_hz_title"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ObsidianColors.TextSecondary
                )
                Spacer(Modifier.height(5.dp))
                ObsidianSegmentedBar(
                    options = buildList {
                        if (state.capabilities.supports90Hz) {
                            add(SegmentOption("90hz", "90 Hz · 45", Icons.Rounded.Speed, ObsidianColors.CyanNeon))
                        }
                        add(SegmentOption("60hz", "60 Hz · 60", Icons.Rounded.BatterySaver, ObsidianColors.EmeraldCool))
                        add(SegmentOption("adaptive", tr("gaming_hz_adaptive"), Icons.Rounded.AutoAwesome, ObsidianColors.VioletCyber))
                    },
                    selected = refreshCurrent,
                    enabled = connected && !state.isBusy,
                    compact = true,
                    onSelect = onSetRefreshRate
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = if (state.telemetry.restrictBackgroundEnabled) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("gaming_net_silence"), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            tr("gaming_net_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ObsidianGlowSwitch(
                        checked = state.telemetry.restrictBackgroundEnabled,
                        enabled = connected && !state.isBusy,
                        activeColor = ObsidianColors.EmeraldCool,
                        onCheckedChange = onToggleRestrictBackground
                    )
                }
            }
        }

        // ==================== MASTER ACTION: MEDIATEK GAME DRIVER ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.CyanNeon.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.RocketLaunch, accent = ObsidianColors.VioletCyber, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("gaming_ram_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                        Text(
                            tr("gaming_ram_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InfoIconButton(onClick = {
                        val driverNote = if (joy.mtkGameDriverInstalled) s.str("gaming_ram_info_body_ugd") else s.str("gaming_ram_info_body_vendor")
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("gaming_ram_info_title"),
                                whatItDoes = s.str("gaming_ram_info_body", driverNote),
                                whatItAffects = s.str("gaming_ram_info_affects"),
                                howToRevert = s.str("gaming_ram_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onEnableMtkAll,
                    enabled = connected && state.gamesList.isNotEmpty() && !state.isBusy,
                    modifier = Modifier.tactilePressScale(enabled = connected && state.gamesList.isNotEmpty() && !state.isBusy).fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.VioletCyber),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("gaming_enable_all", state.gamesList.size), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPurgePageCache,
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.EmeraldCool),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("gaming_purge_cache_btn"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(4.dp))
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("gaming_purge_info_title"),
                                whatItDoes = s.str("gaming_purge_info_body"),
                                whatItAffects = s.str("gaming_purge_info_affects"),
                                howToRevert = s.str("gaming_purge_info_revert")
                            )
                        )
                    })
                }
            }
        }

        // ==================== ONE-TAP GAME SESSION (ON DEMAND) ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.CoralDanger.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(
                        icon = Icons.Rounded.Whatshot,
                        accent = ObsidianColors.CoralDanger,
                        size = 38.dp,
                        active = state.oneTapGameMode || state.fixedPerformanceMode
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("gaming_onetap_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(6.dp))
                            StatusPill(tr("optional"), ObsidianColors.CoralDanger, Icons.Rounded.WarningAmber)
                        }
                        Text(
                            tr("gaming_onetap_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("gaming_onetap_info_title"),
                                whatItDoes = s.str("gaming_onetap_info_body"),
                                whatItAffects = s.str("gaming_onetap_info_affects"),
                                howToRevert = s.str("gaming_onetap_info_revert")
                            )
                        )
                    })
                    ObsidianGlowSwitch(
                        checked = state.oneTapGameMode || state.fixedPerformanceMode,
                        enabled = connected && !state.isBusy,
                        activeColor = ObsidianColors.CoralDanger,
                        onCheckedChange = onToggleOneTapGameMode
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ObsidianColors.CoralDanger.copy(alpha = 0.12f))
                        .border(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ObsidianColors.CoralDanger, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("gaming_fixed_warn"),
                        fontSize = 11.sp,
                        color = ObsidianColors.CoralDanger,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        // ==================== PER-GAME CARDS WITH REAL ICONS ====================
        if (state.isBusy && state.gamesList.isEmpty()) {
            items(4) { ShimmerSkeletonCard(showBottomBar = true) }
        } else {
            items(state.gamesList, key = { it.packageName }) { game ->
                val currentProfileKey = when {
                    game.downscaleInfo.contains("Eco 45") -> "eco45"
                    game.downscaleInfo.contains("Frío 45") -> "cold45"
                    game.downscaleInfo.contains("Equil. 60") -> "bal60"
                    game.downscaleInfo.contains("60 FPS") -> "native60"
                    game.downscaleInfo.contains("90 FPS") -> "native90"
                    else -> "native"
                }

                ObsidianGlassCard(
                    modifier = Modifier.animateItem(),
                    accentBorder = if (game.mtkDriverEnabled) ObsidianColors.VioletCyber.copy(alpha = 0.45f)
                    else ObsidianColors.BorderSubtle.copy(alpha = 0.55f)
                ) {
                    // Header: Real Game Icon + Title + Resolution Status Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RealAppIcon(
                            packageName = game.packageName,
                            fallbackIcon = Icons.Rounded.SportsEsports,
                            accent = ObsidianColors.VioletCyber,
                            size = 46.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val aotLabel = when (game.aotStatus) {
                                "speed" -> "AOT: Speed"
                                "speed-profile" -> "AOT: Profile"
                                else -> "AOT: ${game.aotStatus}"
                            }
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusPill(
                                    label = game.downscaleInfo,
                                    accent = ObsidianColors.CyanNeon,
                                    icon = Icons.Rounded.HighQuality
                                )
                                StatusPill(
                                    label = aotLabel,
                                    accent = if (game.aotStatus == "speed") ObsidianColors.EmeraldCool else ObsidianColors.AmberWarn,
                                    icon = Icons.Rounded.Bolt
                                )
                                if (game.isPowerKeeper120Hz) {
                                    StatusPill(
                                        label = "120 Hz",
                                        accent = ObsidianColors.EmeraldCool,
                                        icon = Icons.Rounded.Speed
                                    )
                                }
                                if (game.inTurboSched) {
                                    MicroIconBadge(
                                        icon = Icons.Rounded.DeveloperBoard,
                                        accent = ObsidianColors.VioletCyber,
                                        contentDescription = "TurboSched"
                                    )
                                }
                                if (game.isSsruVip && state.capabilities.hasSsruService) {
                                    StatusPill(
                                        label = "VIP",
                                        accent = ObsidianColors.AmberWarn,
                                        icon = Icons.Rounded.Star
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Toggle 1: MediaTek Driver
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = if (game.mtkDriverEnabled) ObsidianColors.VioletCyber else ObsidianColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("gaming_ram_optin"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        ObsidianGlowSwitch(
                            checked = game.mtkDriverEnabled,
                            enabled = connected && !state.isBusy,
                            activeColor = ObsidianColors.VioletCyber,
                            onCheckedChange = { onToggleMtk(game, it) }
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Toggle 2: Google ANGLE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = if (game.angleEnabled) ObsidianColors.CyanNeon else ObsidianColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("gaming_angle_label"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        InfoIconButton(onClick = {
                            onShowInfo(
                                InfoDialogContent(
                                    title = s.str("gaming_angle_info_title"),
                                    whatItDoes = s.str("gaming_angle_info_body"),
                                    whatItAffects = s.str("gaming_angle_info_affects"),
                                    howToRevert = s.str("gaming_angle_info_revert")
                                )
                            )
                        })
                        ObsidianGlowSwitch(
                            checked = game.angleEnabled,
                            enabled = connected && !state.isBusy,
                            activeColor = ObsidianColors.CyanNeon,
                            onCheckedChange = { onToggleAngle(game, it) }
                        )
                    }

                    if (state.capabilities.hasSsruService) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (game.isSsruVip) ObsidianColors.AmberWarn else ObsidianColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(tr("gaming_ssru_label"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            InfoIconButton(onClick = {
                                onShowInfo(
                                    InfoDialogContent(
                                        title = s.str("gaming_ssru_info_title"),
                                        whatItDoes = s.str("gaming_ssru_info_body"),
                                        whatItAffects = s.str("gaming_ssru_info_affects"),
                                        howToRevert = s.str("gaming_ssru_info_revert")
                                    )
                                )
                            })
                            ObsidianGlowSwitch(
                                checked = game.isSsruVip,
                                enabled = connected && !state.isBusy,
                                activeColor = ObsidianColors.AmberWarn,
                                onCheckedChange = { onToggleSsruVip(game, it) }
                            )
                        }
                    }

                    if (state.capabilities.hasPowerKeeper || !state.capabilities.probed) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = if (game.isPowerKeeper120Hz) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(tr("gaming_120hz_label"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            InfoIconButton(onClick = {
                                onShowInfo(
                                    InfoDialogContent(
                                        title = s.str("gaming_120hz_info_title"),
                                        whatItDoes = s.str("gaming_120hz_info_body"),
                                        whatItAffects = s.str("gaming_120hz_info_affects"),
                                        howToRevert = s.str("gaming_120hz_info_revert")
                                    )
                                )
                            })
                            ObsidianGlowSwitch(
                                checked = game.isPowerKeeper120Hz,
                                enabled = connected && !state.isBusy,
                                activeColor = ObsidianColors.EmeraldCool,
                                onCheckedChange = { onTogglePowerKeeper120Hz(game, it) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Symmetrical 3-segment Resolution/FPS bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tr("gaming_res_fps"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianColors.TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        InfoIconButton(onClick = {
                            onShowInfo(
                                InfoDialogContent(
                                    title = s.str("gaming_res_info_title"),
                                    whatItDoes = s.str("gaming_res_info_body"),
                                    whatItAffects = s.str("gaming_res_info_affects"),
                                    howToRevert = s.str("gaming_res_info_revert")
                                )
                            )
                        })
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr("gaming_row_native"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ObsidianColors.TextMuted
                    )
                    Spacer(Modifier.height(3.dp))
                    ObsidianSegmentedBar(
                        options = listOf(
                            SegmentOption("native", tr("gaming_preset_native"), Icons.Rounded.Hd, ObsidianColors.EmeraldCool),
                            SegmentOption("native90", "90 FPS", Icons.Rounded.Speed, ObsidianColors.CyanNeon),
                            SegmentOption("native60", "60 FPS", Icons.Rounded.BatterySaver, ObsidianColors.AmberWarn)
                        ),
                        selected = currentProfileKey,
                        enabled = connected && !state.isBusy,
                        compact = true,
                        onSelect = { sel ->
                            when (sel) {
                                "native90" -> onSetCmdGame(game, "disable", 90)
                                "native60" -> onSetCmdGame(game, "disable", 60)
                                else -> onSetCmdGame(game, "disable", 120)
                            }
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("gaming_row_eff"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ObsidianColors.TextMuted
                    )
                    Spacer(Modifier.height(3.dp))
                    ObsidianSegmentedBar(
                        options = listOf(
                            SegmentOption("eco45", "Eco 45·0.90", Icons.Rounded.Eco, ObsidianColors.EmeraldCool),
                            SegmentOption("cold45", "45·0.85", Icons.Rounded.AcUnit, ObsidianColors.CobaltElectric),
                            SegmentOption("bal60", "60·0.85", Icons.Rounded.Bolt, ObsidianColors.VioletCyber)
                        ),
                        selected = currentProfileKey,
                        enabled = connected && !state.isBusy,
                        compact = true,
                        onSelect = { sel ->
                            when (sel) {
                                "eco45" -> onSetCmdGame(game, "0.9", 45)
                                "cold45" -> onSetCmdGame(game, "0.85", 45)
                                "bal60" -> onSetCmdGame(game, "0.85", 60)
                            }
                        }
                    )
                    Spacer(Modifier.height(5.dp))
                    val profileSummary = when (currentProfileKey) {
                        "eco45" -> tr("gaming_sum_eco45")
                        "cold45" -> tr("gaming_sum_cold45")
                        "bal60" -> tr("gaming_sum_bal60")
                        "native90" -> tr("gaming_sum_native90")
                        "native60" -> tr("gaming_sum_native60")
                        else -> tr("gaming_sum_native")
                    }
                    Text(
                        text = profileSummary,
                        fontSize = 11.sp,
                        color = ObsidianColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    if (game.aotStatus == "speed") {
                        val canCompile = connected && !state.isBusy
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactilePressScale(enabled = canCompile)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianColors.BgDeep.copy(alpha = 0.45f))
                                .border(0.8.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                                .clickable(enabled = canCompile) { onCompileGameSpeed(game) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ObsidianColors.EmeraldCool.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("gaming_aot_done"),
                                fontSize = 11.5.sp,
                                color = ObsidianColors.TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = tr("gaming_aot_recompile"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ObsidianColors.TextMuted
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onCompileGameSpeed(game) },
                            enabled = connected && !state.isBusy,
                            modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).fillMaxWidth(),
                            border = BorderStroke(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.EmeraldCool),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tr("gaming_aot_compile_btn"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (game.packageName == com.megabyte11.hypersuck.data.repository.RobloxExtrasRepository.ROBLOX_PKG) {
                        Spacer(Modifier.height(8.dp))
                        val rx = state.robloxExtras
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactilePressScale(enabled = connected && !state.isBusy)
                                .clip(RoundedCornerShape(11.dp))
                                .background(ObsidianColors.CyanNeon.copy(alpha = 0.12f))
                                .border(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                                .clickable(enabled = connected && !state.isBusy) { onOpenRobloxExtras() }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ObsidianColors.CyanNeon,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr("gaming_roblox_extras_btn"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.CyanNeon,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (rx.isPowerKeeper120HzActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ObsidianColors.EmeraldCool.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "120 Hz",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ObsidianColors.EmeraldCool
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            if (rx.activeFastFlagTogglesCount > 0) {
                                Text(
                                    text = "${rx.activeFastFlagTogglesCount}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ObsidianColors.TextSecondary
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = ObsidianColors.CyanNeon,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStackTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianColors.BgDeep.copy(alpha = 0.72f))
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, fontSize = 10.5.sp, color = ObsidianColors.TextMuted, maxLines = 1)
            Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
