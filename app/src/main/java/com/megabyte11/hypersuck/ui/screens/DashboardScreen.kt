package com.megabyte11.hypersuck.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.R
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.catalog.QuickProfilesCatalog
import com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.domain.model.QuickProfile
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: MainUiState,
    onConnectShizuku: () -> Unit,
    onDisconnectShizuku: () -> Unit,
    onRefresh: () -> Unit,
    onPreviewProfile: (QuickProfile) -> Unit,
    onApplyProfile: (QuickProfile) -> Unit,
    onDismissProfilePreview: () -> Unit,
    onRestoreBackup: () -> Unit,
    onRestoreFullSystemAndApps: () -> Unit,
    onRunBackgroundAudit: () -> Unit,
    onOpenBatteryTracker: () -> Unit,
    onOpenRunningServicesRam: () -> Unit,
    onDismissUpdate: () -> Unit,
    onToggleLiveAudit: () -> Unit,
    onOpenDebugConsole: () -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val tel = state.telemetry
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    val visibleTweaksList = remember(state.capabilities) {
        VerifiedTweaksCatalog.visibleTweaks(state.capabilities)
    }
    val visibleIdSet = remember(visibleTweaksList) { visibleTweaksList.map { it.id }.toSet() }
    val activeTweaksCount = state.tweakStates.count { (id, on) -> on && id in visibleIdSet }
    val totalTweaks = visibleTweaksList.size
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var selectedChartMetric by remember { mutableStateOf(ChartMetric.RAM) }
    var showFullRestoreConfirm by remember { mutableStateOf(false) }
    var showUpdateNotesSheet by remember { mutableStateOf(false) }
    var showHwStrip by remember { mutableStateOf(false) }

    val tempColor = when {
        tel.batteryTempC <= 0f -> ObsidianColors.TextMuted
        tel.batteryTempC < 38f -> ObsidianColors.EmeraldCool
        tel.batteryTempC < 42f -> ObsidianColors.AmberWarn
        else -> ObsidianColors.CoralDanger
    }

    val mascotRes = when {
        !connected -> R.drawable.mascot_shizuku_idle
        state.showCelebrationMascot -> R.drawable.mascot_chill
        else -> R.drawable.mascot_optimizing
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ==================== NEW GITHUB RELEASE BANNER ====================
        state.availableUpdate?.let { upd ->
            item {
                ObsidianGlassCard(accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.7f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MascotSlot(
                            drawableRes = R.drawable.mascot_update,
                            slotLabel = tr("upd_mascot_label"),
                            size = 82.dp,
                            accent = ObsidianColors.EmeraldCool
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(tr("upd_new_release", upd.latestTag), ObsidianColors.EmeraldCool, Icons.Rounded.NewReleases)
                                IconButton(
                                    onClick = onDismissUpdate,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = tr("upd_hide"), tint = ObsidianColors.TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(tr("upd_available", upd.latestTag), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                            Text(
                                text = upd.releaseNotes.ifBlank { tr("upd_default_teaser") },
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showUpdateNotesSheet = true },
                                    modifier = Modifier.tactilePressScale().weight(1f),
                                    border = BorderStroke(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.EmeraldCool),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("upd_whats_new"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(upd.releaseUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                    modifier = Modifier.tactilePressScale().weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.EmeraldCool),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp), tint = ObsidianColors.BgDeep)
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("upd_download"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.BgDeep, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== HERO HUD CARD (NO CIRCULAR DIAL) ====================
        item {
            ObsidianGlassCard(
                accentBorder = if (connected) ObsidianColors.CyanNeon else ObsidianColors.VioletCyber,
                cornerRadius = 20.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val now = System.currentTimeMillis()
                            secretTapCount = if (now - lastTapMs <= 1200L) secretTapCount + 1 else 1
                            lastTapMs = now
                            if (secretTapCount >= 3) {
                                secretTapCount = 0
                                onOpenDebugConsole()
                            }
                        }
                    ) {
                        MascotSlot(
                            drawableRes = mascotRes,
                            slotLabel = tr("dash_mascot"),
                            size = 94.dp,
                            accent = when {
                                !connected -> ObsidianColors.VioletCyber
                                state.showCelebrationMascot -> ObsidianColors.EmeraldCool
                                else -> ObsidianColors.CyanNeon
                            }
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (connected) tel.deviceModel else "HyperSuck",
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Row(
                                modifier = Modifier
                                    .tactilePressScale()
                                    .clip(CircleShape)
                                    .background(ObsidianColors.EmeraldCool.copy(alpha = 0.14f))
                                    .border(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.5f), CircleShape)
                                    .clickable(onClick = onOpenBatteryTracker)
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Battery5Bar,
                                    contentDescription = tr("bat_open_btn"),
                                    tint = ObsidianColors.EmeraldCool,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = if (tel.batteryLevel > 0) "${tel.batteryLevel}% · ${tr("bat_short_label")}" else tr("bat_short_label"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ObsidianColors.EmeraldCool,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = if (connected) {
                                buildString {
                                    append("${tel.osVersion} · Android ${tel.androidVersion}")
                                    if (tel.socName.isNotBlank()) append(" · ${tel.socName}")
                                }
                            } else {
                                tr("dash_tagline")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.CyanNeon
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val (statusText, statusColor) = when (state.shizukuStatus) {
                                ShizukuStatus.CONNECTED -> tr("dash_shizuku_connected", state.shizukuEngineMode.label) to ObsidianColors.EmeraldCool
                                ShizukuStatus.CONNECTING -> tr("dash_shizuku_connecting") to ObsidianColors.AmberWarn
                                ShizukuStatus.PERMISSION_REQUIRED -> tr("dash_shizuku_perm") to ObsidianColors.AmberWarn
                                ShizukuStatus.NOT_RUNNING -> tr("dash_shizuku_stopped") to ObsidianColors.CoralDanger
                                ShizukuStatus.NOT_INSTALLED -> tr("dash_shizuku_missing") to ObsidianColors.CoralDanger
                            }
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(statusColor.copy(alpha = 0.15f))
                                    .border(1.dp, statusColor.copy(alpha = 0.5f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PulseDot(color = statusColor, active = connected, size = 7.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = statusText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!connected) {
                        Button(
                            onClick = onConnectShizuku,
                            modifier = Modifier.tactilePressScale().weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianColors.CobaltElectric,
                                contentColor = ObsidianColors.TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("dash_connect_btn"), fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = onRefresh,
                            modifier = Modifier.tactilePressScale().weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianColors.CobaltElectric,
                                contentColor = ObsidianColors.TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("dash_audit_btn"), fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onDisconnectShizuku,
                            modifier = Modifier.tactilePressScale(),
                            border = BorderStroke(1.dp, ObsidianColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.TextSecondary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("dash_disconnect_btn"), fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }

                if (connected) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("dash_verified_line", activeTweaksCount, totalTweaks, if (tel.privateDnsMode == "hostname") tel.privateDnsHost else tel.privateDnsMode),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary
                    )
                }
            }
        }

        // ==================== 2x2 SMART HOME METRIC TILES ====================
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = tr("tile_temp_title"),
                    value = if (tel.batteryTempC > 0f) "${"%.1f".format(tel.batteryTempC)} °C" else "-- °C",
                    subValue = buildString {
                        if (tel.cpuTempC > 0f) append(s.str("tile_temp_cpu", "%.0f".format(tel.cpuTempC)))
                        else append(s.str("tile_temp_bat", tel.batteryLevel))
                        if (tel.thermalMarginPercent >= 0) append(" · " + s.str("tile_temp_margin", tel.thermalMarginPercent))
                        else if (tel.cpuTempC > 0f) append(" · ${tel.batteryLevel}%")
                    },
                    icon = Icons.Rounded.DeviceThermostat,
                    accent = tempColor,
                    modifier = Modifier.weight(1f),
                    onInfoClick = {
                        val headroomNote = if (tel.thermalMarginPercent >= 0) {
                            s.str("tile_temp_headroom", tel.thermalMarginPercent)
                        } else ""
                        val zonesNote = if (tel.cpuTempC > 0f || tel.skinTempC > 0f || tel.paTempC > 0f) {
                            "\n\n" + s.str(
                                "tile_temp_zones",
                                if (tel.cpuTempC > 0f) "%.1f".format(tel.cpuTempC) else "--",
                                if (tel.skinTempC > 0f) "%.1f".format(tel.skinTempC) else "--",
                                if (tel.paTempC > 0f) "%.1f".format(tel.paTempC) else "--"
                            )
                        } else ""
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("tile_temp_info_title"),
                                whatItDoes = s.str("tile_temp_info_body") + zonesNote + headroomNote,
                                whatItAffects = s.str("tile_temp_info_affects"),
                                howToRevert = s.str("tile_temp_info_revert")
                            )
                        )
                    }
                )
                MetricTile(
                    title = tr("tile_ram_title"),
                    value = if (tel.memAvailableMb > 0) "${"%.1f".format(tel.memAvailableMb / 1024f)} GB" else "-- GB",
                    subValue = tr("tile_ram_sub", "%.1f".format(tel.swapFreeMb / 1024f)),
                    icon = Icons.Rounded.Memory,
                    accent = ObsidianColors.CyanNeon,
                    modifier = Modifier.weight(1f),
                    actionHint = if (connected) tr("tile_ram_apps_hint") else null,
                    onClick = if (connected) onOpenRunningServicesRam else null,
                    onInfoClick = {
                        val tot = if (tel.memTotalMb > 0) s.str("tile_ram_total_detected", (tel.memTotalMb + 512) / 1024) else s.str("tile_ram_total_fallback")
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("tile_ram_info_title"),
                                whatItDoes = s.str("tile_ram_info_body", tot),
                                whatItAffects = s.str("tile_ram_info_affects"),
                                howToRevert = s.str("tile_ram_info_revert")
                            )
                        )
                    }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = tr("tile_services_title"),
                    value = if (tel.runningServicesCount > 0) "${tel.runningServicesCount}" else "--",
                    subValue = tr("tile_services_sub"),
                    icon = Icons.Rounded.Layers,
                    accent = ObsidianColors.CobaltElectric,
                    modifier = Modifier.weight(1f),
                    onInfoClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("tile_services_info_title"),
                                whatItDoes = s.str("tile_services_info_body"),
                                whatItAffects = s.str("tile_services_info_affects"),
                                howToRevert = s.str("tile_services_info_revert")
                            )
                        )
                    }
                )
                MetricTile(
                    title = tr("tile_latency_title", tel.storageType),
                    value = if (tel.ufsLatencyMs >= 0) "${tel.ufsLatencyMs} ms" else "-- ms",
                    subValue = if (tel.dataFreePercent >= 0) tr("tile_latency_free", tel.dataFreePercent) else tr("tile_latency_fallback"),
                    icon = Icons.Rounded.Storage,
                    accent = ObsidianColors.EmeraldCool,
                    modifier = Modifier.weight(1f),
                    onInfoClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("tile_latency_info_title", tel.storageType),
                                whatItDoes = s.str("tile_latency_info_body", tel.storageType),
                                whatItAffects = s.str("tile_latency_info_affects"),
                                howToRevert = s.str("tile_latency_info_revert")
                            )
                        )
                    }
                )
            }
        }

        // ==================== COLLAPSIBLE HARDWARE & HYPEROS ENGINE STRIP ====================
        if (connected) {
            item {
                val maxGhz = tel.cpuFreqsMhz.maxOrNull()?.let { "%.2f".format(it / 1000f) } ?: "--"
                val psiText = if (tel.psiIoAvg10 >= 0f) "${"%.1f".format(tel.psiIoAvg10)}%" else "--"
                ObsidianGlassCard(
                    modifier = Modifier.animateContentSize(),
                    accentBorder = ObsidianColors.BorderSubtle.copy(alpha = 0.65f),
                    cornerRadius = 14.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showHwStrip = !showHwStrip },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = ObsidianColors.CyanNeon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("hw_strip_summary", maxGhz, psiText),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        PulseDot(
                            color = if (tel.turboSchedActive) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted,
                            active = tel.turboSchedActive,
                            size = 6.dp
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("hw_strip_turbo"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tel.turboSchedActive) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted
                        )
                        Spacer(Modifier.width(8.dp))
                        PulseDot(
                            color = if (tel.greezerActive) ObsidianColors.CyanNeon else ObsidianColors.TextMuted,
                            active = tel.greezerActive,
                            size = 6.dp
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("hw_strip_greezer"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tel.greezerActive) ObsidianColors.CyanNeon else ObsidianColors.TextMuted
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = if (showHwStrip) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = ObsidianColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AnimatedVisibility(
                        visible = showHwStrip,
                        enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                            if (tel.cpuFreqsMhz.isNotEmpty()) {
                                Text(
                                    tr("hw_strip_cores"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ObsidianColors.CyanNeon
                                )
                                val rows = tel.cpuFreqsMhz.chunked(4)
                                rows.forEachIndexed { rowIdx, chunk ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        chunk.forEachIndexed { colIdx, mhz ->
                                            val coreIdx = rowIdx * 4 + colIdx
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(ObsidianColors.BgDeep.copy(alpha = 0.72f))
                                                    .border(0.75.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                    .padding(vertical = 5.dp, horizontal = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("C$coreIdx", fontSize = 9.sp, color = ObsidianColors.TextMuted)
                                                Text(
                                                    text = "${"%.2f".format(mhz / 1000f)}G",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ObsidianColors.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    label = tr("hw_strip_zone_cpu", if (tel.cpuTempC > 0f) "%.1f".format(tel.cpuTempC) else "--"),
                                    accent = ObsidianColors.AmberWarn
                                )
                                StatusPill(
                                    label = tr("hw_strip_zone_skin", if (tel.skinTempC > 0f) "%.1f".format(tel.skinTempC) else "--"),
                                    accent = ObsidianColors.EmeraldCool
                                )
                                StatusPill(
                                    label = tr("hw_strip_zone_pa", if (tel.paTempC > 0f) "%.1f".format(tel.paTempC) else "--"),
                                    accent = ObsidianColors.VioletCyber
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    label = tr("hw_strip_engine_state", "TurboSched v2", if (tel.turboSchedActive) tr("active") else tr("inactive")),
                                    accent = if (tel.turboSchedActive) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted
                                )
                                StatusPill(
                                    label = tr("hw_strip_engine_state", "SmartPower", if (tel.smartPowerActive) tr("active") else tr("inactive")),
                                    accent = if (tel.smartPowerActive) ObsidianColors.CyanNeon else ObsidianColors.TextMuted
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    label = "APF v${state.capabilities.apfVersion}",
                                    accent = if (state.capabilities.supportsApfV6Offloads) ObsidianColors.EmeraldCool else ObsidianColors.TextSecondary
                                )
                                if (state.capabilities.hasSsruService) {
                                    StatusPill(
                                        label = "SSRU",
                                        accent = ObsidianColors.AmberWarn
                                    )
                                }
                                if (state.capabilities.hasStepCounterService) {
                                    StatusPill(
                                        label = "StepCounter",
                                        accent = ObsidianColors.CobaltElectric
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== SMART HOME GLOWING TELEMETRY CHART ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.BorderGlowCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val metricLabel = when (selectedChartMetric) {
                            ChartMetric.RAM -> tr("chart_metric_ram")
                            ChartMetric.TEMP -> tr("chart_metric_temp")
                            ChartMetric.SERVICES -> tr("chart_metric_services")
                        }
                        Text(tr("chart_title"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (state.liveAutoAuditEnabled)
                                tr("chart_sub_on", metricLabel)
                            else
                                tr("chart_sub_off"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    FilterChip(
                        selected = state.liveAutoAuditEnabled,
                        onClick = onToggleLiveAudit,
                        leadingIcon = {
                            PulseDot(
                                color = if (state.liveAutoAuditEnabled) ObsidianColors.EmeraldCool else ObsidianColors.TextMuted,
                                active = state.liveAutoAuditEnabled,
                                size = 6.dp
                            )
                        },
                        label = {
                            Text(
                                text = if (state.liveAutoAuditEnabled) tr("chart_chip_on") else tr("chart_chip_off"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("chart_info_title"),
                                whatItDoes = s.str("chart_info_body"),
                                whatItAffects = s.str("chart_info_affects"),
                                howToRevert = s.str("chart_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(10.dp))
                ObsidianSegmentedBar(
                    options = listOf(
                        SegmentOption(ChartMetric.RAM, tr("chart_metric_ram"), Icons.Rounded.Memory, ObsidianColors.CyanNeon),
                        SegmentOption(ChartMetric.TEMP, tr("chart_metric_temp"), Icons.Rounded.Thermostat, ObsidianColors.AmberWarn),
                        SegmentOption(ChartMetric.SERVICES, tr("chart_metric_services"), Icons.Rounded.Layers, ObsidianColors.VioletCyber)
                    ),
                    selected = selectedChartMetric,
                    onSelect = { selectedChartMetric = it },
                    compact = true
                )
                Spacer(Modifier.height(8.dp))
                TelemetryAreaChart(
                    samples = state.telemetryHistory,
                    metric = selectedChartMetric
                )
            }
        }

        // ==================== UNIFIED QUICK PROFILES CARD ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.CyanNeon.copy(alpha = 0.42f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianColors.CyanNeon, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("profiles_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                        Text(tr("profiles_sub"), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(10.dp))
                QuickProfilesCatalog.profiles.forEachIndexed { idx, profile ->
                    val pText = s.profile(
                        profile,
                        VerifiedTweaksCatalog.visiblePostRebootIds(state.capabilities).size,
                        VerifiedTweaksCatalog.visibleMasterIds(state.capabilities).size
                    )
                    val (profIcon, profAccent) = when {
                        profile.runPostRebootCleanup && !profile.runStrictContainment -> Icons.Rounded.RestartAlt to ObsidianColors.CyanNeon
                        profile.runStrictContainment -> Icons.Rounded.Bolt to ObsidianColors.CobaltElectric
                        else -> Icons.Rounded.PrivacyTip to ObsidianColors.EmeraldCool
                    }
                    if (idx > 0) {
                        HorizontalDivider(
                            color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPreviewProfile(profile) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeadingIconBadge(icon = profIcon, accent = profAccent, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pText.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pText.badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = profAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pText.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(profAccent.copy(alpha = 0.16f))
                                .border(1.dp, profAccent.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (connected) Icons.Rounded.PlayArrow else Icons.Rounded.Visibility,
                                contentDescription = tr("profiles_preview_btn"),
                                tint = profAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==================== LIVE WAKEUPS, SYNCS & JOBS AUDITOR ====================
        item {
            val audit = state.backgroundAudit
            var auditFilter by remember { mutableStateOf("USER") }
            var expandWakeups by remember { mutableStateOf(false) }
            var expandJobs by remember { mutableStateOf(false) }

            val filteredWakeups = remember(audit.wakeups, auditFilter) {
                if (auditFilter == "USER") audit.wakeups.filter { !it.isSystemApp } else audit.wakeups
            }
            val filteredJobs = remember(audit.pendingJobs, auditFilter) {
                if (auditFilter == "USER") audit.pendingJobs.filter { !it.isSystemApp } else audit.pendingJobs
            }
            val shownWakeups = if (expandWakeups) filteredWakeups else filteredWakeups.take(15)
            val shownJobs = if (expandJobs) filteredJobs else filteredJobs.take(15)

            ObsidianGlassCard(
                modifier = Modifier.animateContentSize(),
                accentBorder = ObsidianColors.VioletCyber.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        LeadingIconBadge(icon = Icons.Rounded.NotificationsPaused, accent = ObsidianColors.VioletCyber, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(tr("audit_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                            Text(
                                text = if (audit.auditedAtMs > 0L)
                                    tr("audit_sub_done", audit.totalPeriodicSyncs)
                                else
                                    tr("audit_sub_idle"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextSecondary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onRunBackgroundAudit,
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy),
                        border = BorderStroke(1.dp, ObsidianColors.VioletCyber.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.VioletCyber),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.QueryStats, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("audit_btn"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                AnimatedVisibility(
                    visible = audit.auditedAtMs > 0L,
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        ObsidianSegmentedBar(
                            options = listOf(
                                SegmentOption("USER", tr("audit_filter_user"), Icons.Rounded.Person, ObsidianColors.EmeraldCool),
                                SegmentOption("ALL", tr("audit_filter_all"), Icons.Rounded.Layers, ObsidianColors.VioletCyber)
                            ),
                            selected = auditFilter,
                            compact = true,
                            onSelect = {
                                auditFilter = it
                                expandWakeups = false
                                expandJobs = false
                            }
                        )

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${tr("audit_top_wakeups")} (${filteredWakeups.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianColors.AmberWarn
                        )
                        Spacer(Modifier.height(5.dp))
                        if (shownWakeups.isEmpty()) {
                            Text(
                                text = if (auditFilter == "USER") tr("audit_no_user_wakeups") else tr("audit_no_wakeups"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextMuted
                            )
                        } else {
                            shownWakeups.forEach { w ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RealAppIcon(
                                        packageName = w.packageName,
                                        fallbackIcon = if (w.isSystemApp) Icons.Rounded.Memory else Icons.Rounded.Apps,
                                        accent = ObsidianColors.AmberWarn,
                                        size = 34.dp
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = w.appLabel.ifBlank { w.packageName },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ObsidianColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = w.packageName,
                                            fontSize = 10.sp,
                                            color = ObsidianColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = tr("audit_wakes_fmt", w.wakeups, w.runningTime),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ObsidianColors.AmberWarn,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (filteredWakeups.size > 15) {
                                TextButton(
                                    onClick = { expandWakeups = !expandWakeups },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = if (expandWakeups) tr("audit_show_less") else tr("audit_show_all", filteredWakeups.size),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ObsidianColors.AmberWarn
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${tr("audit_top_jobs")} (${filteredJobs.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianColors.CyanNeon
                        )
                        Spacer(Modifier.height(5.dp))
                        if (shownJobs.isEmpty()) {
                            Text(
                                text = tr("audit_no_jobs"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextMuted
                            )
                        } else {
                            shownJobs.forEach { j ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RealAppIcon(
                                        packageName = j.packageName,
                                        fallbackIcon = if (j.isSystemApp) Icons.Rounded.Memory else Icons.Rounded.WorkHistory,
                                        accent = ObsidianColors.CyanNeon,
                                        size = 34.dp
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = j.appLabel.ifBlank { j.packageName },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ObsidianColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = j.packageName,
                                            fontSize = 10.sp,
                                            color = ObsidianColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = tr("audit_jobs_fmt", j.jobCount),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ObsidianColors.CyanNeon,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (filteredJobs.size > 15) {
                                TextButton(
                                    onClick = { expandJobs = !expandJobs },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = if (expandJobs) tr("audit_show_less") else tr("audit_show_all", filteredJobs.size),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ObsidianColors.CyanNeon
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== COMPACT BACKUP & RESTORE CARD ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.45f)) {
                Text(tr("backup_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                Text(
                    text = if (state.hasBackup)
                        tr("backup_sub_exists", state.backupDate?.take(10) ?: "OK")
                    else
                        tr("backup_sub_empty"),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestoreBackup,
                        enabled = connected && state.hasBackup && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && state.hasBackup && !state.isBusy).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.EmeraldCool),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("backup_revert_btn"), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showFullRestoreConfirm = true },
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.CoralDanger),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.SettingsBackupRestore, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("backup_full_short"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showUpdateNotesSheet) {
        state.availableUpdate?.let { upd ->
            ModalBottomSheet(
                onDismissRequest = { showUpdateNotesSheet = false },
                containerColor = ObsidianColors.BgElevated,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .navigationBarsPadding()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MascotSlot(
                            drawableRes = R.drawable.mascot_update,
                            slotLabel = tr("upd_sheet_mascot", upd.latestTag),
                            size = 64.dp,
                            accent = ObsidianColors.EmeraldCool
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            StatusPill(tr("upd_release_badge", upd.latestTag), ObsidianColors.EmeraldCool, Icons.Rounded.NewReleases)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tr("upd_sheet_title", upd.latestTag),
                                style = MaterialTheme.typography.titleLarge,
                                color = ObsidianColors.TextPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianColors.BgDeep.copy(alpha = 0.75f))
                            .border(1.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = upd.releaseNotes.ifBlank { tr("upd_default_notes") },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ObsidianColors.TextPrimary,
                            lineHeight = 20.sp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showUpdateNotesSheet = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(tr("close")) }
                        Button(
                            onClick = {
                                showUpdateNotesSheet = false
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(upd.releaseUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1.4f),
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.EmeraldCool),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = ObsidianColors.BgDeep)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("upd_download"), fontWeight = FontWeight.Bold, color = ObsidianColors.BgDeep)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (showFullRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showFullRestoreConfirm = false },
            containerColor = ObsidianColors.BgElevated,
            title = { Text(tr("backup_confirm_title"), color = ObsidianColors.TextPrimary) },
            text = {
                Text(
                    "${tr("backup_confirm_body")}\n\n${tr("backup_confirm_note")}",
                    color = ObsidianColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFullRestoreConfirm = false
                        onRestoreFullSystemAndApps()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.CoralDanger)
                ) { Text(tr("backup_confirm_btn")) }
            },
            dismissButton = {
                TextButton(onClick = { showFullRestoreConfirm = false }) {
                    Text(tr("cancel"), color = ObsidianColors.TextSecondary)
                }
            }
        )
    }

    // Profile Transparency Preview BottomSheet (always explains EVERY single step before applying!)
    state.activeProfilePreview?.let { profile ->
        val pText = s.profile(
            profile,
            VerifiedTweaksCatalog.visiblePostRebootIds(state.capabilities).size,
            VerifiedTweaksCatalog.visibleMasterIds(state.capabilities).size
        )
        ModalBottomSheet(
            onDismissRequest = onDismissProfilePreview,
            containerColor = ObsidianColors.BgElevated,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(pText.name, style = MaterialTheme.typography.titleLarge, color = ObsidianColors.CyanNeon)
                Spacer(Modifier.height(4.dp))
                Text(pText.tagline, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                Text(
                    tr("profile_modal_will_do").uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = ObsidianColors.CyanNeon
                )
                Spacer(Modifier.height(6.dp))
                pText.whatItDoesList.forEach { line ->
                    Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text("• ", color = ObsidianColors.CyanNeon, fontWeight = FontWeight.Bold)
                        Text(line, style = MaterialTheme.typography.bodyMedium, color = ObsidianColors.TextPrimary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianColors.EmeraldCool.copy(alpha = 0.1f))
                        .border(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(tr("profile_modal_not_touch").uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.EmeraldCool)
                    Spacer(Modifier.height(2.dp))
                    Text(pText.whatItDoesNotTouch, style = MaterialTheme.typography.bodySmall, color = ObsidianColors.TextPrimary)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismissProfilePreview,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(tr("cancel")) }
                    Button(
                        onClick = { onApplyProfile(profile) },
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.weight(1.4f),
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.CobaltElectric),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(tr("profile_modal_confirm"), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
