package com.megabyte11.hypersuck.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.domain.model.RobloxExtrasState
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RobloxExtrasSheet(
    state: RobloxExtrasState,
    connected: Boolean,
    isBusy: Boolean,
    onApply: (RobloxExtrasState) -> Unit,
    onRevert: () -> Unit,
    onPurgePageCache: () -> Unit,
    onCompileRobloxSpeed: () -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(state) { mutableStateOf(state) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianColors.BgMid,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            // ==================== HEADER ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LeadingIconBadge(
                    icon = Icons.Rounded.AutoAwesome,
                    accent = ObsidianColors.CyanNeon,
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("roblox_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianColors.TextPrimary
                    )
                    Text(
                        text = tr("roblox_subtitle"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = tr("close"),
                        tint = ObsidianColors.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Status pills row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val hzAccent = if (state.isPowerKeeper120HzActive) ObsidianColors.EmeraldCool else ObsidianColors.AmberWarn
                StatusPill(
                    label = if (state.isPowerKeeper120HzActive) tr("roblox_pill_120") else tr("roblox_pill_60"),
                    accent = hzAccent,
                    icon = Icons.Rounded.Speed
                )
                StatusPill(
                    label = tr("roblox_pill_json", state.activeJsonFlagCount),
                    accent = if (state.hasActiveJsonFile) ObsidianColors.CyanNeon else ObsidianColors.TextMuted,
                    icon = Icons.Rounded.DataObject
                )
                StatusPill(
                    label = tr("roblox_pill_zero_bg"),
                    accent = ObsidianColors.VioletCyber,
                    icon = Icons.Rounded.Shield
                )
            }

            Spacer(Modifier.height(10.dp))

            // ==================== SCROLLABLE CONTENT ====================
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Conditional FastStrap background daemon warning
                if (state.fastStrapDaemonDetected) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianColors.AmberWarn.copy(alpha = 0.14f))
                            .border(1.dp, ObsidianColors.AmberWarn.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = ObsidianColors.AmberWarn,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("roblox_faststrap_warn"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.AmberWarn,
                            fontSize = 11.5.sp
                        )
                    }
                }

                // -------- 1-Tap Optimal Preset (Max FPS · Zero Visual Loss) --------
                ObsidianGlassCard(accentBorder = ObsidianColors.VioletCyber.copy(alpha = 0.7f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeadingIconBadge(
                            icon = Icons.Rounded.Bolt,
                            accent = ObsidianColors.CyanNeon,
                            size = 36.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("roblox_optimal_title"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.TextPrimary
                            )
                            Text(
                                text = tr("roblox_optimal_sub"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        InfoIconButton(onClick = {
                            onShowInfo(
                                InfoDialogContent(
                                    title = s.str("roblox_optimal_info_title"),
                                    whatItDoes = s.str("roblox_optimal_info_body"),
                                    whatItAffects = s.str("roblox_optimal_info_affects"),
                                    howToRevert = s.str("roblox_optimal_info_revert")
                                )
                            )
                        })
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val opt = draft.withOptimalPreset()
                            draft = opt
                            onApply(opt)
                        },
                        enabled = connected && !isBusy,
                        modifier = Modifier
                            .tactilePressScale(enabled = connected && !isBusy)
                            .fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.VioletCyber),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr("roblox_optimal_btn"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // -------- Section 1: HyperOS 120 Hz PowerKeeper Fix --------
                ObsidianGlassCard(accentBorder = ObsidianColors.EmeraldCool.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeadingIconBadge(
                            icon = Icons.Rounded.Speed,
                            accent = ObsidianColors.EmeraldCool,
                            size = 34.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("roblox_hz_title"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.TextPrimary
                            )
                            Text(
                                text = if (state.hasPowerKeeper) {
                                    if (state.isPowerKeeper120HzActive) tr("roblox_hz_sub_on")
                                    else tr("roblox_hz_sub_off")
                                } else {
                                    tr("roblox_hz_sub_aosp")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        InfoIconButton(onClick = {
                            onShowInfo(
                                InfoDialogContent(
                                    title = s.str("roblox_hz_info_title"),
                                    whatItDoes = s.str("roblox_hz_info_body"),
                                    whatItAffects = s.str("roblox_hz_info_affects"),
                                    howToRevert = s.str("roblox_hz_info_revert")
                                )
                            )
                        })
                        ObsidianGlowSwitch(
                            checked = draft.unlock120HzHyperOs,
                            enabled = connected && !isBusy,
                            activeColor = ObsidianColors.EmeraldCool,
                            onCheckedChange = { draft = draft.copy(unlock120HzHyperOs = it) }
                        )
                    }
                }

                // -------- Section 2: FPS & Dynamic Resolution --------
                ObsidianGlassCard(accentBorder = ObsidianColors.CyanNeon.copy(alpha = 0.42f)) {
                    Text(
                        text = tr("roblox_sec_fps"),
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianColors.CyanNeon,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))

                    RobloxToggleRow(
                        icon = Icons.Rounded.Bolt,
                        title = tr("roblox_uncap_title"),
                        subtitle = tr("roblox_uncap_sub"),
                        checked = draft.uncapFps,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.CyanNeon,
                        onCheckedChange = { draft = draft.copy(uncapFps = it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f)
                    )
                    RobloxToggleRow(
                        icon = Icons.Rounded.Tune,
                        title = tr("roblox_fps_settings_title"),
                        subtitle = tr("roblox_fps_settings_sub"),
                        checked = draft.unlockFpsInSettings,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.CyanNeon,
                        onCheckedChange = { draft = draft.copy(unlockFpsInSettings = it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f)
                    )
                    RobloxToggleRow(
                        icon = Icons.Rounded.MonitorHeart,
                        title = tr("roblox_fps_counter_title"),
                        subtitle = tr("roblox_fps_counter_sub"),
                        checked = draft.fpsCounter,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.EmeraldCool,
                        onCheckedChange = { draft = draft.copy(fpsCounter = it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f)
                    )
                    RobloxToggleRow(
                        icon = Icons.Rounded.Speed,
                        title = tr("roblox_perf_mode_title"),
                        subtitle = tr("roblox_perf_mode_sub"),
                        checked = draft.performanceMode,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.EmeraldCool,
                        onCheckedChange = { draft = draft.copy(performanceMode = it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f)
                    )
                    RobloxToggleRow(
                        icon = Icons.Rounded.AutoAwesomeMotion,
                        title = tr("roblox_adaptive_res_title"),
                        subtitle = tr("roblox_adaptive_res_sub"),
                        checked = draft.adaptiveResolution,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.CyanNeon,
                        onCheckedChange = { draft = draft.copy(adaptiveResolution = it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f)
                    )
                    RobloxToggleRow(
                        icon = Icons.Rounded.AutoGraph,
                        title = tr("roblox_adaptive_qual_title"),
                        subtitle = tr("roblox_adaptive_qual_sub"),
                        checked = draft.adaptiveQualityMaxFps,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.VioletCyber,
                        onCheckedChange = { draft = draft.copy(adaptiveQualityMaxFps = it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AspectRatio,
                            contentDescription = null,
                            tint = ObsidianColors.VioletCyber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("roblox_dynres_title"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        InfoIconButton(onClick = {
                            onShowInfo(
                                InfoDialogContent(
                                    title = s.str("roblox_dynres_info_title"),
                                    whatItDoes = s.str("roblox_dynres_info_body"),
                                    whatItAffects = s.str("roblox_dynres_info_affects"),
                                    howToRevert = s.str("roblox_dynres_info_revert")
                                )
                            )
                        })
                    }
                    Spacer(Modifier.height(6.dp))
                    ObsidianSegmentedBar(
                        options = listOf(
                            SegmentOption(0, tr("roblox_dynres_native"), Icons.Rounded.HighQuality, ObsidianColors.EmeraldCool),
                            SegmentOption(1440, tr("roblox_dynres_1440"), Icons.Rounded.Star, ObsidianColors.CyanNeon),
                            SegmentOption(921, tr("roblox_dynres_921"), Icons.Rounded.AcUnit, ObsidianColors.VioletCyber)
                        ),
                        selected = draft.dynamicResKiloPixels,
                        enabled = connected && !isBusy,
                        compact = true,
                        onSelect = { draft = draft.copy(dynamicResKiloPixels = it) }
                    )
                }

                // -------- Section 3: Graphics, Vulkan & Engine --------
                ObsidianGlassCard(accentBorder = ObsidianColors.VioletCyber.copy(alpha = 0.42f)) {
                    Text(
                        text = tr("roblox_sec_engine"),
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianColors.VioletCyber,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))

                    RobloxToggleRow(
                        icon = Icons.Rounded.Storage,
                        title = tr("roblox_cache_title"),
                        subtitle = tr("roblox_cache_sub"),
                        checked = draft.fastRamMeshCache,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.CyanNeon,
                        onCheckedChange = { draft = draft.copy(fastRamMeshCache = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = tr("roblox_hsr_title"),
                        subtitle = tr("roblox_hsr_sub"),
                        checked = draft.smartOcclusionHsr,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.EmeraldCool,
                        onCheckedChange = { draft = draft.copy(smartOcclusionHsr = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.AutoFixHigh,
                        title = tr("roblox_hq_shaders_title"),
                        subtitle = tr("roblox_hq_shaders_sub"),
                        checked = draft.hqShadersExcludedGpus,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.VioletCyber,
                        onCheckedChange = { draft = draft.copy(hqShadersExcludedGpus = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.Layers,
                        title = tr("roblox_vulkan_title"),
                        subtitle = tr("roblox_vulkan_sub"),
                        warning = tr("roblox_vulkan_warn"),
                        checked = draft.unblockVulkan,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.CyanNeon,
                        onCheckedChange = { draft = draft.copy(unblockVulkan = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.Memory,
                        title = tr("roblox_threads_title"),
                        subtitle = tr("roblox_threads_sub"),
                        checked = draft.moreWorkerThreads,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.CobaltElectric,
                        onCheckedChange = { draft = draft.copy(moreWorkerThreads = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.Landscape,
                        title = tr("roblox_draw_title"),
                        subtitle = tr("roblox_draw_sub"),
                        warning = tr("roblox_draw_warn"),
                        checked = draft.ultraDrawDistance,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.AmberWarn,
                        onCheckedChange = { draft = draft.copy(ultraDrawDistance = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.RocketLaunch,
                        title = tr("roblox_loading_title"),
                        subtitle = tr("roblox_loading_sub"),
                        checked = draft.fasterGameLoading,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.EmeraldCool,
                        onCheckedChange = { draft = draft.copy(fasterGameLoading = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.SyncAlt,
                        title = tr("roblox_netphys_title"),
                        subtitle = tr("roblox_netphys_sub"),
                        warning = tr("roblox_netphys_warn"),
                        checked = draft.networkPhysicsSmoothing,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.CyanNeon,
                        onCheckedChange = { draft = draft.copy(networkPhysicsSmoothing = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.FitScreen,
                        title = tr("roblox_dpi_title"),
                        subtitle = tr("roblox_dpi_sub"),
                        warning = tr("roblox_dpi_warn"),
                        checked = draft.disableDpiDownscaling,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.AmberWarn,
                        onCheckedChange = { draft = draft.copy(disableDpiDownscaling = it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                    RobloxToggleRow(
                        icon = Icons.Rounded.SportsEsports,
                        title = tr("roblox_gamepad_cursor_title"),
                        subtitle = tr("roblox_gamepad_cursor_sub"),
                        warning = tr("roblox_gamepad_cursor_warn"),
                        checked = draft.fixGamepadCursor,
                        enabled = connected && !isBusy,
                        accent = ObsidianColors.EmeraldCool,
                        onCheckedChange = { draft = draft.copy(fixGamepadCursor = it) }
                    )
                }

                // -------- Section 4: Quick Actions (0% background) --------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPurgePageCache,
                        enabled = connected && !isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !isBusy).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.EmeraldCool),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("roblox_btn_ram"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onCompileRobloxSpeed,
                        enabled = connected && !isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !isBusy).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.VioletCyber.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.VioletCyber),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.FlashOn, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("roblox_btn_aot"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // -------- Credits Footer (MIT FastStrap) --------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianColors.BgDeep.copy(alpha = 0.6f))
                        .border(0.8.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/chardxDev/FastStrap"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = ObsidianColors.TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("roblox_credit"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextMuted,
                        fontSize = 10.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = ObsidianColors.CyanNeon.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))
            }

            Spacer(Modifier.height(10.dp))

            // ==================== STICKY ACTION BAR ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRevert,
                    enabled = connected && !isBusy,
                    modifier = Modifier.tactilePressScale(enabled = connected && !isBusy),
                    border = BorderStroke(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.CoralDanger),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("roblox_revert_btn"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onApply(draft) },
                    enabled = connected && !isBusy,
                    modifier = Modifier
                        .tactilePressScale(enabled = connected && !isBusy)
                        .weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.CyanNeon),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = ObsidianColors.BgDeep
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        tr("roblox_apply_btn"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianColors.BgDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RobloxToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    warning: String? = null,
    checked: Boolean,
    enabled: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) accent else ObsidianColors.TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = ObsidianColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ObsidianColors.TextMuted,
                fontSize = 11.sp
            )
            if (!warning.isNullOrBlank()) {
                Text(
                    text = "⚠ $warning",
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianColors.AmberWarn.copy(alpha = 0.9f),
                    fontSize = 10.5.sp
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        ObsidianGlowSwitch(
            checked = checked,
            enabled = enabled,
            activeColor = accent,
            onCheckedChange = onCheckedChange
        )
    }
}
