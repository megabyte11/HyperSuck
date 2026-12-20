package com.megabyte11.hypersuck.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    val s = LocalStrings.current
    val tel = state.telemetry
    var showMyths by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                icon = Icons.Rounded.Storage,
                title = tr("disk_title"),
                subtitle = tr("disk_sub", tel.storageType),
                accent = ObsidianColors.AmberWarn,
                trailing = {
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
                        Icon(
                            Icons.Rounded.Battery5Bar,
                            contentDescription = tr("bat_open_btn"),
                            tint = ObsidianColors.EmeraldCool,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("bat_short_label"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianColors.EmeraldCool
                        )
                    }
                }
            )
        }

        // ==================== SYMMETRICAL 2x2 DISK & SYSTEM HEALTH TILES ====================
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactHealthTile(
                    title = tr("disk_ufs_title", tel.storageType),
                    value = if (tel.ufsLatencyMs >= 0) "${tel.ufsLatencyMs} ms" else "-- ms",
                    badge = if (tel.ufsLatencyMs in 0..3) tr("disk_ufs_ok") else tr("disk_ufs_trim"),
                    icon = Icons.Rounded.Speed,
                    accent = ObsidianColors.EmeraldCool,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("disk_ufs_title", tel.storageType),
                                whatItDoes = s.str("disk_ufs_info_body"),
                                whatItAffects = s.str("disk_ufs_info_affects"),
                                howToRevert = s.str("disk_ufs_info_revert")
                            )
                        )
                    }
                )
                CompactHealthTile(
                    title = tr("disk_space_title"),
                    value = if (tel.dataFreePercent >= 0) "${tel.dataFreePercent}%" else "--%",
                    badge = if (tel.batteryHealthPercent > 0) tr("tile_temp_bat", tel.batteryHealthPercent) else tr("disk_space_sub"),
                    icon = Icons.Rounded.DiscFull,
                    accent = ObsidianColors.CyanNeon,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("disk_space_info_title"),
                                whatItDoes = s.str("disk_space_info_body"),
                                whatItAffects = s.str("disk_space_info_affects"),
                                howToRevert = s.str("disk_space_info_revert")
                            )
                        )
                    }
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactHealthTile(
                    title = tr("disk_extram_title"),
                    value = if (tel.isMemoryExtensionOn) tr("active") else tr("inactive"),
                    badge = if (tel.isMemoryExtensionOn) tr("disk_extram_disable") else tr("disk_ufs_ok"),
                    icon = Icons.Rounded.Memory,
                    accent = if (tel.isMemoryExtensionOn) ObsidianColors.CoralDanger else ObsidianColors.EmeraldCool,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (tel.isMemoryExtensionOn && connected && !state.isBusy) {
                            onDisableMemExt()
                        } else {
                            onShowInfo(
                                InfoDialogContent(
                                    title = s.str("disk_extram_title"),
                                    whatItDoes = s.str("disk_extram_sub"),
                                    whatItAffects = s.str("disk_ufs_info_affects"),
                                    howToRevert = s.str("disk_ufs_info_revert")
                                )
                            )
                        }
                    }
                )
                CompactHealthTile(
                    title = tr("disk_ghost_title"),
                    value = if (tel.hasGhostUser999) "999" else tr("disk_ufs_ok"),
                    badge = if (tel.hasGhostUser999) tr("disk_ghost_btn") else "0",
                    icon = Icons.Rounded.PersonOff,
                    accent = if (tel.hasGhostUser999) ObsidianColors.AmberWarn else ObsidianColors.EmeraldCool,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (tel.hasGhostUser999 && connected && !state.isBusy) {
                            onRemoveGhost999()
                        } else {
                            onShowInfo(
                                InfoDialogContent(
                                    title = s.str("disk_ghost_title"),
                                    whatItDoes = s.str("disk_ghost_sub"),
                                    whatItAffects = s.str("disk_ufs_info_affects"),
                                    howToRevert = s.str("disk_ufs_info_revert")
                                )
                            )
                        }
                    }
                )
            }
        }

        // ==================== CLEAN PRIMARY CTA: UFS TRIM + ART CLEANUP ====================
        item {
            ObsidianGlassCard(accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.48f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.CleaningServices, accent = ObsidianColors.EmeraldCool, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("disk_trim_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.5.sp)
                        Text(
                            tr("disk_trim_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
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
                Button(
                    onClick = onRunFstrimArt,
                    enabled = connected && !state.isBusy,
                    modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.CobaltElectric),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("disk_trim_btn"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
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
                        Text(
                            tr("disk_art_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                        Text(
                            tr("disk_art_scan"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianColors.CyanNeon
                        )
                    }
                } else {
                    val pendingAny = state.compiledApps.count { it.status != "speed" }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLoadCompiledApps,
                            enabled = connected && !state.isBusy,
                            modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).weight(1f),
                            border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(11.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = ObsidianColors.CyanNeon)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                tr("disk_art_refresh", state.compiledApps.size),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ObsidianColors.CyanNeon,
                                maxLines = 1
                            )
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
                            Text(
                                if (pendingAny > 0) tr("disk_art_boost_all", pendingAny) else tr("disk_art_boost_all_plain"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RealAppIcon(
                            packageName = app.packageName,
                            fallbackIcon = Icons.Rounded.Apps,
                            accent = statusAccent,
                            size = 42.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            StatusPill(
                                label = statusLabel,
                                accent = statusAccent,
                                icon = statusIcon
                            )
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

        // ==================== PROGRESSIVE DISCLOSURE: ZERO MYTHS ACCORDION ====================
        item {
            val mythsChevronRot by animateFloatAsState(
                targetValue = if (showMyths) 180f else 0f,
                animationSpec = HyperMotion.RevealSpring,
                label = "mythsChevron"
            )
            ObsidianGlassCard(
                modifier = Modifier.animateContentSize(),
                accentBorder = ObsidianColors.CoralDanger.copy(alpha = 0.42f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMyths = !showMyths },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.VerifiedUser, accent = ObsidianColors.CoralDanger, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("disk_myths_title"), style = MaterialTheme.typography.titleMedium, fontSize = 15.5.sp)
                        Text(
                            tr("disk_myths_sub", MythsCatalog.myths.size),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = ObsidianColors.CoralDanger,
                        modifier = Modifier.graphicsLayer { rotationZ = mythsChevronRot }
                    )
                }

                AnimatedVisibility(
                    visible = showMyths,
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MythsCatalog.myths.forEachIndexed { idx, myth ->
                            val mText = s.myth(idx, myth)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianColors.BgDeep.copy(alpha = 0.72f))
                                    .border(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                StatusPill(mText.verdict, ObsidianColors.CoralDanger, Icons.Rounded.Block)
                                Spacer(Modifier.height(5.dp))
                                Text(mText.claim, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                                Spacer(Modifier.height(2.dp))
                                Text(mText.explanation, style = MaterialTheme.typography.bodySmall)
                            }
                        }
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
            title = {
                Text(
                    tr("disk_bulk_title"),
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr("disk_bulk_body", state.compiledApps.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary
                    )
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
                            Text(
                                tr("disk_bulk_profile_title", pendingProfile),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.CyanNeon
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tr("disk_bulk_profile_desc"),
                            fontSize = 11.5.sp,
                            color = ObsidianColors.TextSecondary
                        )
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
                            Text(
                                tr("disk_bulk_speed_title", pendingSpeed),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.EmeraldCool
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tr("disk_bulk_speed_desc"),
                            fontSize = 11.5.sp,
                            color = ObsidianColors.TextSecondary
                        )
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
private fun CompactHealthTile(
    title: String,
    value: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .tactilePressScale()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianColors.SurfaceGlass)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LeadingIconBadge(icon = icon, accent = accent, size = 34.dp)
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = ObsidianColors.TextMuted.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        AnimatedMetricValue(
            text = value,
            style = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            color = ObsidianColors.TextPrimary
        )
        Text(title, fontSize = 12.sp, color = ObsidianColors.TextSecondary, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(badge, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
