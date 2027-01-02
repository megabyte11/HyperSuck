package com.megabyte11.hypersuck.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.catalog.MythsCatalog
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MaintenanceScreen(
    state: MainUiState,
    onRunFstrimArt: () -> Unit,
    onDisableMemExt: () -> Unit,
    onRemoveGhost999: () -> Unit,
    onLoadCompiledApps: () -> Unit,
    onCompileApp: (String, String, String) -> Unit,
    onCompileAllApps: (String) -> Unit,
    onOpenBatteryTracker: () -> Unit,
    onDismissDiskDelta: () -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    val s = LocalStrings.current
    val tel = state.telemetry
    var showMythsSheet by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }

    val pendingTasks = (if (tel.isMemoryExtensionOn) 1 else 0) +
        (if (tel.hasGhostUser999) 1 else 0) +
        (if (tel.ufsLatencyMs > 2) 1 else 0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with MAID mascot slot (shared with Debloat)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OptionalMascotSlot(
                    variant = MascotVariant.MAID,
                    slotLabel = tr("disk_title"),
                    size = 60.dp,
                    accent = ObsidianColors.AmberWarn
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = tr("disk_title"), style = MaterialTheme.typography.titleLarge)
                    Text(text = tr("disk_sub", tel.storageType), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    modifier = Modifier
                        .tactilePressScale()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianColors.EmeraldCool.copy(alpha = 0.14f))
                        .border(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenBatteryTracker)
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Battery5Bar, contentDescription = tr("bat_open_btn"), tint = ObsidianColors.EmeraldCool, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(text = tr("bat_short_label"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.EmeraldCool)
                }
            }
        }

        // ==================== SMART ASSISTANT HERO CARD (DISEÑO 5) ====================
        item {
            val heroAccent = if (pendingTasks > 0) ObsidianColors.AmberWarn else ObsidianColors.EmeraldCool
            ObsidianGlassCard(
                accentBorder = heroAccent.copy(alpha = 0.6f),
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(
                        icon = if (pendingTasks > 0) Icons.Rounded.AutoFixHigh else Icons.Rounded.Verified,
                        accent = heroAccent,
                        size = 42.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (pendingTasks > 0) tr("disk_asst_pending", pendingTasks) else tr("disk_asst_healthy"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        )
                        Text(
                            text = tr("disk_asst_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("disk_trim_info_title"),
                                whatItDoes = s.str("disk_trim_info_body"),
                                whatItAffects = s.str("disk_trim_info_affects"),
                                howToRevert = s.str("disk_trim_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill("pm art cleanup", ObsidianColors.CyanNeon, Icons.Rounded.CleaningServices)
                    StatusPill("sm fstrim", ObsidianColors.EmeraldCool, Icons.Rounded.Storage)
                    StatusPill("idle-maint", ObsidianColors.VioletCyber, Icons.Rounded.Schedule)
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRunFstrimArt,
                    enabled = connected && !state.isBusy,
                    modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.CobaltElectric),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("disk_trim_btn"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // ==================== DISMISSIBLE BEFORE VS AFTER DISK CARD ====================
        state.lastDiskDelta?.let { report ->
            item {
                BeforeAfterDeltaCard(
                    report = report,
                    includeDisk = true,
                    onDismiss = onDismissDiskDelta
                )
            }
        }

        // ==================== ALMACENAMIENTO (/data) WITH 2 SEPARATE PILLS ====================
        item {
            val latencyAccent = if (tel.ufsLatencyMs in 0..3) ObsidianColors.EmeraldCool else ObsidianColors.AmberWarn
            val totalGb = tel.dataTotalGb.coerceAtLeast(1f)
            val appsW = if (tel.dataTotalGb > 0f) (tel.storageAppsGb / totalGb).coerceIn(0f, 1f) else 0.18f
            val mediaW = if (tel.dataTotalGb > 0f) (tel.storageMediaGb / totalGb).coerceIn(0f, 1f) else 0.12f
            val otherW = if (tel.dataTotalGb > 0f) (tel.storageOtherGb / totalGb).coerceIn(0f, 1f) else 0.08f
            val freeW = (1f - appsW - mediaW - otherW).coerceAtLeast(0.02f)

            ObsidianGlassCard(
                accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.5f),
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr("disk_storage_card_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Pill 1: Storage type (e.g., UFS 4.0)
                        StatusPill(
                            label = tel.storageType,
                            accent = ObsidianColors.CyanNeon
                        )
                        // Pill 2: Latency label + value (separate pill!)
                        StatusPill(
                            label = if (tel.ufsLatencyMs >= 0) tr("disk_latency_pill", tel.ufsLatencyMs) else tr("disk_latency_pill_na"),
                            accent = latencyAccent
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Multicolor segmented storage bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(ObsidianColors.BgDeep)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (appsW > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(appsW)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(ObsidianColors.CobaltElectric)
                        )
                    }
                    if (mediaW > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(mediaW)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(ObsidianColors.EmeraldCool)
                        )
                    }
                    if (otherW > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(otherW)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(ObsidianColors.AmberWarn)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(freeW)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFF1F2B40))
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (tel.dataTotalGb > 0f && tel.dataFreePercent >= 0) {
                        tr("disk_free_real_line", "%.0f".format(tel.dataFreeGb), tel.dataFreePercent)
                    } else if (tel.dataFreePercent >= 0) {
                        tr("disk_free_pct_only", tel.dataFreePercent)
                    } else {
                        tr("disk_space_sub")
                    },
                    fontSize = 12.sp,
                    color = ObsidianColors.TextPrimary,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StorageLegendItem(tr("disk_leg_apps"), ObsidianColors.CobaltElectric, if (tel.dataTotalGb > 0f) "${"%.0f".format(tel.storageAppsGb)}G" else null)
                    StorageLegendItem(tr("disk_leg_media"), ObsidianColors.EmeraldCool, if (tel.dataTotalGb > 0f) "${"%.0f".format(tel.storageMediaGb)}G" else null)
                    StorageLegendItem(tr("disk_leg_other"), ObsidianColors.AmberWarn, if (tel.dataTotalGb > 0f) "${"%.0f".format(tel.storageOtherGb)}G" else null)
                    StorageLegendItem(tr("disk_leg_free"), Color(0xFF607089), if (tel.dataTotalGb > 0f) "${"%.0f".format(tel.dataFreeGb)}G" else null)
                }
            }
        }

        // ==================== ACTIONABLE ALERTS ====================
        item {
            AlertActionRow(
                icon = Icons.Rounded.Memory,
                title = tr("disk_extram_title"),
                subtitle = tr("disk_extram_sub"),
                isIssue = tel.isMemoryExtensionOn,
                okLabel = tr("disk_ufs_ok"),
                actionLabel = tr("disk_extram_disable"),
                issueAccent = ObsidianColors.CoralDanger,
                enabled = connected && !state.isBusy,
                onAction = onDisableMemExt
            )
        }
        item {
            AlertActionRow(
                icon = Icons.Rounded.PersonOff,
                title = tr("disk_ghost_title"),
                subtitle = tr("disk_ghost_sub"),
                isIssue = tel.hasGhostUser999,
                okLabel = tr("disk_ufs_ok"),
                actionLabel = tr("disk_ghost_btn"),
                issueAccent = ObsidianColors.AmberWarn,
                enabled = connected && !state.isBusy,
                onAction = onRemoveGhost999
            )
        }

        // ==================== SELECTIVE AOT COMPILER ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.CyanNeon.copy(alpha = 0.42f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.Bolt, accent = ObsidianColors.CyanNeon, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("disk_art_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.5.sp)
                        Text(tr("disk_art_sub"), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("disk_art_info_title"),
                                whatItDoes = s.str("disk_art_info_body"),
                                whatItAffects = s.str("disk_art_info_affects"),
                                howToRevert = s.str("disk_art_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(10.dp))
                if (state.compiledApps.isEmpty()) {
                    OutlinedButton(
                        onClick = onLoadCompiledApps,
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).fillMaxWidth(),
                        border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = ObsidianColors.CyanNeon)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("disk_art_scan"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ObsidianColors.CyanNeon)
                    }
                } else {
                    val pendingAny = state.compiledApps.count { it.status != "speed" }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onLoadCompiledApps,
                            enabled = connected && !state.isBusy,
                            modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).weight(1f),
                            border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(11.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = ObsidianColors.CyanNeon)
                            Spacer(Modifier.width(5.dp))
                            Text(tr("disk_art_refresh", state.compiledApps.size), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ObsidianColors.CyanNeon, maxLines = 1)
                        }
                        Button(
                            onClick = { showBulkDialog = true },
                            enabled = connected && !state.isBusy,
                            modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.CobaltElectric),
                            shape = RoundedCornerShape(11.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (pendingAny > 0) tr("disk_art_boost_all", pendingAny) else tr("disk_art_boost_all_plain"), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (state.isBusy && state.compiledApps.isEmpty()) {
            item { ShimmerSkeletonCard() }
        } else {
            items(state.compiledApps, key = { it.packageName }) { app ->
                val (statusLabel, statusAccent, statusIcon) = when (app.status) {
                    "speed" -> Triple(tr("disk_art_status_speed"), ObsidianColors.EmeraldCool, Icons.Rounded.CheckCircle)
                    "speed-profile" -> Triple(tr("disk_art_status_profile"), ObsidianColors.CyanNeon, Icons.Rounded.CheckCircle)
                    else -> Triple(tr("disk_art_status_pending", app.status), ObsidianColors.AmberWarn, Icons.Rounded.Schedule)
                }
                ObsidianGlassCard(
                    modifier = Modifier.animateItem(),
                    accentBorder = when (app.status) {
                        "speed" -> ObsidianColors.EmeraldCool.copy(alpha = 0.42f)
                        "speed-profile" -> ObsidianColors.CyanNeon.copy(alpha = 0.36f)
                        else -> ObsidianColors.BorderSubtle.copy(alpha = 0.55f)
                    }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        RealAppIcon(packageName = app.packageName, fallbackIcon = Icons.Rounded.Apps, accent = statusAccent, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = app.label, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            StatusPill(label = statusLabel, accent = statusAccent, icon = statusIcon)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ObsidianSegmentedBar(
                        options = listOf(
                            SegmentOption("speed-profile", "Profile", Icons.Rounded.Tune, ObsidianColors.CyanNeon),
                            SegmentOption("speed", "Speed", Icons.Rounded.Bolt, ObsidianColors.EmeraldCool)
                        ),
                        selected = app.status,
                        enabled = connected && !state.isBusy,
                        compact = true,
                        onSelect = { mode -> onCompileApp(app.packageName, app.label, mode) }
                    )
                }
            }
        }

        // ==================== ZERO MYTHS MODAL TRIGGER ====================
        item {
            ObsidianGlassCard(
                accentBorder = ObsidianColors.CoralDanger.copy(alpha = 0.45f),
                onClick = { showMythsSheet = true }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    LeadingIconBadge(icon = Icons.Rounded.VerifiedUser, accent = ObsidianColors.CoralDanger, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("disk_myths_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                        Text(tr("disk_myths_sub", MythsCatalog.myths.size), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ObsidianColors.CoralDanger, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    // Zero Myths ModalBottomSheet
    if (showMythsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMythsSheet = false },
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(tr("disk_myths_title"), style = MaterialTheme.typography.titleLarge, color = ObsidianColors.CoralDanger)
                Text(tr("disk_myths_sub", MythsCatalog.myths.size), style = MaterialTheme.typography.bodySmall, color = ObsidianColors.TextSecondary)
                MythsCatalog.myths.forEachIndexed { idx, myth ->
                    val mText = s.myth(idx, myth)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianColors.BgDeep.copy(alpha = 0.72f))
                            .border(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(11.dp)
                    ) {
                        StatusPill(mText.verdict, ObsidianColors.CoralDanger, Icons.Rounded.Block)
                        Spacer(Modifier.height(5.dp))
                        Text(mText.claim, style = MaterialTheme.typography.titleMedium, fontSize = 13.5.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(mText.explanation, style = MaterialTheme.typography.bodySmall, color = ObsidianColors.TextSecondary)
                    }
                }
            }
        }
    }

    if (showBulkDialog) {
        val pendingProfile = state.compiledApps.count { it.status != "speed-profile" && it.status != "speed" }
        val pendingSpeed = state.compiledApps.count { it.status != "speed" }
        AlertDialog(
            onDismissRequest = { showBulkDialog = false },
            containerColor = ObsidianColors.BgElevated,
            titleContentColor = ObsidianColors.CyanNeon,
            textContentColor = ObsidianColors.TextPrimary,
            shape = RoundedCornerShape(20.dp),
            title = { Text(tr("disk_bulk_title"), style = MaterialTheme.typography.titleLarge, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("disk_bulk_body", state.compiledApps.size), style = MaterialTheme.typography.bodySmall, color = ObsidianColors.TextSecondary)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianColors.BgDeep.copy(alpha = 0.75f))
                            .border(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable(enabled = pendingProfile > 0) {
                                showBulkDialog = false
                                onCompileAllApps("speed-profile")
                            }
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = ObsidianColors.CyanNeon, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("disk_bulk_profile_title", pendingProfile), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.CyanNeon)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(tr("disk_bulk_profile_desc"), fontSize = 11.5.sp, color = ObsidianColors.TextSecondary)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianColors.BgDeep.copy(alpha = 0.75f))
                            .border(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable(enabled = pendingSpeed > 0) {
                                showBulkDialog = false
                                onCompileAllApps("speed")
                            }
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ObsidianColors.EmeraldCool, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("disk_bulk_speed_title", pendingSpeed), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.EmeraldCool)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(tr("disk_bulk_speed_desc"), fontSize = 11.5.sp, color = ObsidianColors.TextSecondary)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBulkDialog = false }) {
                    Text(tr("cancel"), color = ObsidianColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StorageLegendItem(label: String, dotColor: Color, value: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(
            text = if (value != null) "$label $value" else label,
            fontSize = 10.5.sp,
            color = ObsidianColors.TextSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AlertActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isIssue: Boolean,
    okLabel: String,
    actionLabel: String,
    issueAccent: Color,
    enabled: Boolean,
    onAction: () -> Unit
) {
    val accent = if (isIssue) issueAccent else ObsidianColors.EmeraldCool
    ObsidianGlassCard(accentBorder = accent.copy(alpha = if (isIssue) 0.55f else 0.35f), cornerRadius = 15.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LeadingIconBadge(icon = icon, accent = accent, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            if (isIssue) {
                Button(
                    onClick = onAction,
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(containerColor = issueAccent.copy(alpha = 0.22f), contentColor = issueAccent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(actionLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                StatusPill(okLabel, ObsidianColors.EmeraldCool, Icons.Rounded.CheckCircle)
            }
        }
    }
}
