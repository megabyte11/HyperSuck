package com.megabyte11.hypersuck.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.model.BatteryCycleRecord
import com.megabyte11.hypersuck.domain.model.BatteryStepRow
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BatteryTrackerScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectCycle: (String) -> Unit,
    onDeleteCycle: (String) -> Unit,
    onClearAll: () -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val s = LocalStrings.current
    val tracker = state.batteryTracker
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(connected) {
        val stale = System.currentTimeMillis() - tracker.lastUpdatedMs > 60_000L
        if (connected && (tracker.lastUpdatedMs == 0L || stale)) {
            onRefresh()
        }
    }

    val selectedCycle = remember(tracker.cycles, tracker.selectedCycleId) {
        tracker.cycles.firstOrNull { it.id == tracker.selectedCycleId }
            ?: tracker.cycles.firstOrNull { it.dropPct >= 10 }
            ?: tracker.cycles.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ==================== DEDICATED HEADER WITH BACK ====================
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .tactilePressScale()
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianColors.SurfaceGlass)
                        .border(1.dp, ObsidianColors.BorderSubtle, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        Icons.Rounded.ArrowBackIosNew,
                        contentDescription = tr("bat_back"),
                        tint = ObsidianColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                LeadingIconBadge(
                    icon = if (tracker.isCurrentlyPlugged) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Battery5Bar,
                    accent = ObsidianColors.EmeraldCool,
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("bat_tracker_title"),
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr("bat_tracker_sub"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                InfoIconButton(
                    onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("bat_info_title"),
                                whatItDoes = s.str("bat_info_body"),
                                whatItAffects = s.str("bat_info_affects"),
                                howToRevert = s.str("bat_info_revert")
                            )
                        )
                    }
                )
                IconButton(
                    onClick = onRefresh,
                    enabled = connected && !tracker.isLoading,
                    modifier = Modifier.tactilePressScale(enabled = connected && !tracker.isLoading)
                ) {
                    if (tracker.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianColors.EmeraldCool
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = tr("reload"),
                            tint = if (connected) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted
                        )
                    }
                }
            }
        }

        // ==================== LIVE STATUS + SAVED CYCLES STRIP ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val livePct = if (tracker.currentBatteryPct > 0) tracker.currentBatteryPct else state.telemetry.batteryLevel
                        StatusPill(
                            label = if (tracker.isCurrentlyPlugged) {
                                tr("bat_status_charging", livePct)
                            } else {
                                tr("bat_status_battery", livePct)
                            },
                            accent = if (tracker.isCurrentlyPlugged) ObsidianColors.AmberWarn else ObsidianColors.EmeraldCool,
                            icon = if (tracker.isCurrentlyPlugged) Icons.Rounded.Bolt else Icons.Rounded.BatteryStd
                        )
                        StatusPill(
                            label = tr("bat_zero_bg_badge"),
                            accent = ObsidianColors.CyanNeon,
                            icon = Icons.Rounded.VerifiedUser
                        )
                    }
                    if (tracker.cycles.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = tr("bat_clear_all"),
                                tint = ObsidianColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (tracker.cycles.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr("bat_saved_cycles", tracker.cycles.size),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ObsidianColors.TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tracker.cycles, key = { it.id }) { cyc ->
                            CycleChip(
                                cycle = cyc,
                                selected = cyc.id == selectedCycle?.id,
                                onClick = { onSelectCycle(cyc.id) }
                            )
                        }
                    }
                }
            }
        }

        // ==================== SELECTED CYCLE DETAILS ====================
        if (selectedCycle == null) {
            item {
                ObsidianGlassCard(accentBorder = ObsidianColors.BorderSubtle) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            if (connected) Icons.Rounded.BatteryUnknown else Icons.Rounded.UsbOff,
                            contentDescription = null,
                            tint = ObsidianColors.TextMuted,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (tracker.isLoading) {
                                tr("bat_loading")
                            } else if (!connected) {
                                tr("bat_empty_disconnected")
                            } else {
                                tr("bat_empty_no_cycles")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ObsidianColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (connected && !tracker.isLoading) {
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.EmeraldCool),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ObsidianColors.BgDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("bat_refresh_btn"), color = ObsidianColors.BgDeep, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Selected cycle header & delete single action
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("bat_cycle_range_title", selectedCycle.startPct, selectedCycle.endPct, selectedCycle.dropPct),
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 15.5.sp,
                            color = ObsidianColors.TextPrimary
                        )
                        Text(
                            text = formatCycleWindow(selectedCycle.startMs, selectedCycle.endMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextSecondary
                        )
                    }
                    TextButton(
                        onClick = { onDeleteCycle(selectedCycle.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = ObsidianColors.CoralDanger)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("bat_delete_cycle"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 2x2 KPI Summary Grid
            item {
                val idleColor = when (val r = selectedCycle.idleDrainPerHr) {
                    null -> ObsidianColors.TextMuted
                    in 0.0..1.5 -> ObsidianColors.EmeraldCool
                    in 1.5..3.5 -> ObsidianColors.AmberWarn
                    else -> ObsidianColors.CoralDanger
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BatteryKpiCard(
                            title = tr("bat_kpi_sot"),
                            value = formatDurationCompact(selectedCycle.totalScreenOnMs),
                            subValue = "${selectedCycle.startPct}% → ${selectedCycle.endPct}% (-${selectedCycle.dropPct}%)",
                            icon = Icons.Rounded.Smartphone,
                            accent = ObsidianColors.CyanNeon,
                            modifier = Modifier.weight(1f)
                        )
                        BatteryKpiCard(
                            title = tr("bat_kpi_avg10"),
                            value = if (selectedCycle.avgSotPer10PctMs > 0L) {
                                formatDurationCompact(selectedCycle.avgSotPer10PctMs)
                            } else "—",
                            subValue = selectedCycle.activeDrainPerHr?.let {
                                tr("bat_kpi_active_rate", String.format(Locale.US, "%.1f", it))
                            } ?: tr("bat_rate_na"),
                            icon = Icons.Rounded.Speed,
                            accent = ObsidianColors.VioletCyber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BatteryKpiCard(
                            title = tr("bat_kpi_off"),
                            value = formatDurationCompact(selectedCycle.totalScreenOffMs),
                            subValue = tr("bat_kpi_off_lost", String.format(Locale.US, "%.1f", selectedCycle.screenOffDropPct)),
                            icon = Icons.Rounded.Bedtime,
                            accent = ObsidianColors.CobaltElectric,
                            modifier = Modifier.weight(1f)
                        )
                        BatteryKpiCard(
                            title = tr("bat_kpi_idle"),
                            value = selectedCycle.idleDrainPerHr?.let {
                                String.format(Locale.US, "%.2f%%/h", it)
                            } ?: "—",
                            subValue = when (val r = selectedCycle.idleDrainPerHr) {
                                null -> tr("bat_rate_na")
                                in 0.0..1.5 -> tr("bat_idle_great")
                                in 1.5..3.5 -> tr("bat_idle_ok")
                                else -> tr("bat_idle_high")
                            },
                            icon = Icons.Rounded.NightsStay,
                            accent = idleColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 10% Drop Breakdown Table
            item {
                ObsidianGlassCard(
                    modifier = Modifier.animateContentSize(),
                    accentBorder = ObsidianColors.CyanNeon.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LeadingIconBadge(Icons.Rounded.TableChart, ObsidianColors.CyanNeon, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tr("bat_table_title"),
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 15.sp
                            )
                        }
                        if (tracker.lastUpdatedMs > 0L) {
                            Text(
                                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(tracker.lastUpdatedMs)),
                                fontSize = 11.sp,
                                color = ObsidianColors.TextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Column headers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianColors.BgElevated)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("bat_col_range"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.TextSecondary, modifier = Modifier.weight(1.15f))
                        Text(tr("bat_col_on"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.CyanNeon, textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
                        Text(tr("bat_col_off"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.CobaltElectric, textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
                        Text(tr("bat_col_idle"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.AmberWarn, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
                    }

                    Spacer(Modifier.height(6.dp))

                    if (selectedCycle.steps.isEmpty()) {
                        Text(
                            text = tr("bat_table_empty"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextMuted,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        selectedCycle.steps.forEachIndexed { idx, row ->
                            BatteryStepTableRow(row = row)
                            if (idx < selectedCycle.steps.lastIndex) {
                                HorizontalDivider(
                                    color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f),
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = ObsidianColors.SurfaceGlassStrong,
            title = { Text(tr("bat_clear_title"), color = ObsidianColors.TextPrimary) },
            text = { Text(tr("bat_clear_body"), color = ObsidianColors.TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    }
                ) {
                    Text(tr("bat_clear_confirm"), color = ObsidianColors.CoralDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(tr("cancel"), color = ObsidianColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun CycleChip(
    cycle: BatteryCycleRecord,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) ObsidianColors.EmeraldCool.copy(alpha = 0.18f) else ObsidianColors.BgElevated,
        label = "cycleBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) ObsidianColors.EmeraldCool else ObsidianColors.BorderSubtle,
        label = "cycleBorder"
    )
    val dateStr = remember(cycle.startMs) {
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(cycle.startMs))
    }

    Column(
        modifier = Modifier
            .tactilePressScale()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "${cycle.startPct}% → ${cycle.endPct}%",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) ObsidianColors.EmeraldCool else ObsidianColors.TextPrimary,
                fontFamily = FontFamily.Monospace
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianColors.CyanNeon.copy(alpha = if (selected) 0.25f else 0.12f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "-${cycle.dropPct}%",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ObsidianColors.CyanNeon
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "$dateStr · ${formatDurationCompact(cycle.totalScreenOnMs)}",
            fontSize = 10.sp,
            color = ObsidianColors.TextSecondary
        )
    }
}

@Composable
private fun BatteryKpiCard(
    title: String,
    value: String,
    subValue: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ObsidianGlassCard(
        modifier = modifier,
        accentBorder = accent.copy(alpha = 0.42f),
        cornerRadius = 16.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = ObsidianColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subValue,
            fontSize = 10.5.sp,
            color = ObsidianColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BatteryStepTableRow(row: BatteryStepRow) {
    val totalMs = (row.screenOnMs + row.screenOffMs).coerceAtLeast(1L)
    val onFraction = (row.screenOnMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val idleColor = when (val r = row.idleDrainPerHr) {
        null -> ObsidianColors.TextMuted
        in 0.0..1.5 -> ObsidianColors.EmeraldCool
        in 1.5..3.5 -> ObsidianColors.AmberWarn
        else -> ObsidianColors.CoralDanger
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${row.fromPct}% → ${row.toPct}%",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ObsidianColors.TextPrimary,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1.15f)
            )
            Text(
                text = formatDurationCompact(row.screenOnMs),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ObsidianColors.CyanNeon,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.95f)
            )
            Text(
                text = formatDurationCompact(row.screenOffMs),
                fontSize = 12.sp,
                color = ObsidianColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.95f)
            )
            Text(
                text = row.idleDrainPerHr?.let { String.format(Locale.US, "%.2f%%/h", it) } ?: "—",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = idleColor,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.0f)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(ObsidianColors.BgElevated)
        ) {
            if (onFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(onFraction.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .background(ObsidianColors.CyanNeon.copy(alpha = 0.85f))
                )
            }
            val offFraction = 1f - onFraction
            if (offFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(offFraction.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .background(ObsidianColors.CobaltElectric.copy(alpha = 0.55f))
                )
            }
        }
    }
}

private fun formatDurationCompact(ms: Long): String {
    val safeSec = (ms / 1000L).coerceAtLeast(0L)
    val h = safeSec / 3600L
    val m = (safeSec % 3600L) / 60L
    return if (h > 0L) "${h}h ${m.toString().padStart(2, '0')}m" else "${m}m"
}

private fun formatCycleWindow(startMs: Long, endMs: Long): String {
    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    return "${fmt.format(Date(startMs))}  →  ${fmt.format(Date(endMs))}"
}
