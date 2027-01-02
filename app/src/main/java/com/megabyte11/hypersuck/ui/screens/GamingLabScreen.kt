package com.megabyte11.hypersuck.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.data.repository.RobloxExtrasRepository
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
    onSilentRefresh: () -> Unit,
    onEnableMtkAll: () -> Unit,
    onToggleMtk: (GameEntry, Boolean) -> Unit,
    onToggleAngle: (GameEntry, Boolean) -> Unit,
    onToggleSsruVip: (GameEntry, Boolean) -> Unit,
    onTogglePowerKeeper120Hz: (GameEntry, Boolean) -> Unit,
    onSetCmdGame: (GameEntry, String, Int) -> Unit,
    onCompileGameSpeed: (GameEntry) -> Unit,
    onPrepareGameSession: (GameEntry) -> Unit,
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
    val gpuLabel = state.telemetry.gpuName.ifBlank { "GPU" }
    val socLabel = state.telemetry.socName.ifBlank { "SoC" }

    var selectedGamePkg by remember { mutableStateOf<String?>(null) }
    var expandStack by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(connected) {
        if (connected && state.gamesList.isEmpty()) onLoad()
    }
    DisposableEffect(lifecycleOwner, connected) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && connected && state.gamesList.isNotEmpty()) {
                onSilentRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val selectedGame = remember(state.gamesList, selectedGamePkg) {
        state.gamesList.firstOrNull { it.packageName == selectedGamePkg }
            ?: state.gamesList.firstOrNull()
    }

    val refreshCurrent = when {
        state.telemetry.refreshRateMode == 1 && state.telemetry.userRefreshRate in 85..95 -> "90hz"
        state.telemetry.refreshRateMode == 1 && state.telemetry.userRefreshRate in 55..65 -> "60hz"
        else -> "adaptive"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Gaming Mascot Slot
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OptionalMascotSlot(
                    variant = MascotVariant.GAMING,
                    slotLabel = tr("gaming_title"),
                    size = 60.dp,
                    accent = ObsidianColors.VioletCyber
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = tr("gaming_title"), style = MaterialTheme.typography.titleLarge)
                    Text(text = tr("gaming_sub", gpuLabel, socLabel), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onLoad, enabled = connected && !state.isBusy) {
                    Icon(Icons.Rounded.Refresh, contentDescription = tr("reload"), tint = ObsidianColors.VioletCyber)
                }
            }
        }

        // ==================== FIRST: MODO JUEGO 1-TOQUE (LOCKED SCREENSHOT LAYOUT) ====================
        item {
            val modeOn = state.oneTapGameMode || state.fixedPerformanceMode
            ObsidianGlassCard(
                accentBorder = if (modeOn) ObsidianColors.CoralDanger.copy(alpha = 0.72f) else ObsidianColors.BorderGlowCyan.copy(alpha = 0.45f),
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("gaming_onetap_title"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        )
                        Text(
                            text = if (state.capabilities.hasSsruService) tr("gaming_onetap_sub") else tr("gaming_onetap_sub_no_ssru"),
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
                        checked = modeOn,
                        enabled = connected && !state.isBusy,
                        activeColor = ObsidianColors.CoralDanger,
                        onCheckedChange = onToggleOneTapGameMode
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Refresh Rate Segmented Bar: Auto Hz / 90 Hz / 60 Hz
                ObsidianSegmentedBar(
                    options = buildList {
                        add(SegmentOption("adaptive", tr("gaming_hz_auto_short"), Icons.Rounded.AutoAwesome, ObsidianColors.CyanNeon))
                        if (state.capabilities.supports90Hz) {
                            add(SegmentOption("90hz", "90 Hz", Icons.Rounded.Speed, ObsidianColors.VioletCyber))
                        }
                        add(SegmentOption("60hz", "60 Hz", Icons.Rounded.BatterySaver, ObsidianColors.EmeraldCool))
                    },
                    selected = refreshCurrent,
                    enabled = connected && !state.isBusy,
                    compact = true,
                    onSelect = onSetRefreshRate
                )

                Spacer(Modifier.height(10.dp))

                // Silencio de red en fondo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianColors.BgDeep.copy(alpha = 0.55f))
                        .border(1.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("gaming_net_silence"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianColors.TextPrimary
                        )
                        Text(
                            text = tr("gaming_net_sub"),
                            fontSize = 10.5.sp,
                            color = ObsidianColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    ObsidianGlowSwitch(
                        checked = state.telemetry.restrictBackgroundEnabled,
                        enabled = connected && !state.isBusy,
                        activeColor = ObsidianColors.EmeraldCool,
                        onCheckedChange = onToggleRestrictBackground
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Side-by-side buttons: RAM Todos (N) & Purgar Caché
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEnableMtkAll,
                        enabled = connected && state.gamesList.isNotEmpty() && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && state.gamesList.isNotEmpty() && !state.isBusy).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.EmeraldCool.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianColors.EmeraldCool.copy(alpha = 0.1f),
                            contentColor = ObsidianColors.EmeraldCool
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("gaming_ram_all_short", state.gamesList.size), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onPurgePageCache,
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy).weight(1f),
                        border = BorderStroke(1.dp, ObsidianColors.AmberWarn.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianColors.AmberWarn.copy(alpha = 0.1f),
                            contentColor = ObsidianColors.AmberWarn
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("gaming_purge_cache_short"), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // ==================== COMPACT EXPANDABLE HARDWARE STACK STRIP ====================
        item {
            val batTemp = state.telemetry.batteryTempC
            val marginPct = state.telemetry.thermalMarginPercent
            val thermalColor = when {
                batTemp >= 42.0f || marginPct in 0..19 -> ObsidianColors.CoralDanger
                batTemp >= 39.0f || marginPct in 20..35 -> ObsidianColors.AmberWarn
                else -> ObsidianColors.EmeraldCool
            }
            ObsidianGlassCard(
                modifier = Modifier.animateContentSize(),
                accentBorder = ObsidianColors.VioletCyber.copy(alpha = 0.35f),
                cornerRadius = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandStack = !expandStack },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = ObsidianColors.VioletCyber, modifier = Modifier.size(16.dp))
                    Text(
                        text = buildString {
                            append(if (joy.fpsgoRunning) "FPSGO ON" else "FPSGO --")
                            append(" · TurboSched ")
                            append(if (joy.turboSchedV2) "v2" else "OFF")
                            if (batTemp > 0f) append(" · ${"%.1f".format(batTemp)}°C")
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ObsidianColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (marginPct >= 0) {
                        StatusPill("${marginPct}%", thermalColor)
                    }
                    Icon(
                        if (expandStack) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = ObsidianColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = expandStack) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                value = if (marginPct >= 0) tr("gaming_margin_val", marginPct) else joy.thermalThresholdRaw.ifBlank { "44 °C" },
                                icon = Icons.Rounded.Thermostat,
                                accent = thermalColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // ==================== LAUNCHPAD GAME CAROUSEL ====================
        if (state.isBusy && state.gamesList.isEmpty()) {
            item { ShimmerSkeletonCard(showBottomBar = true) }
        } else if (state.gamesList.isNotEmpty()) {
            item {
                Text(
                    text = tr("gaming_launchpad_title", state.gamesList.size),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ObsidianColors.CyanNeon,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(state.gamesList, key = { it.packageName }) { game ->
                        val isSel = selectedGame?.packageName == game.packageName
                        val borderCol = if (isSel) ObsidianColors.CyanNeon else ObsidianColors.BorderSubtle.copy(alpha = 0.5f)
                        Column(
                            modifier = Modifier
                                .width(78.dp)
                                .tactilePressScale()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSel) ObsidianColors.CyanNeon.copy(alpha = 0.14f)
                                    else ObsidianColors.SurfaceGlass
                                )
                                .border(if (isSel) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(16.dp))
                                .clickable { selectedGamePkg = game.packageName }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            RealAppIcon(
                                packageName = game.packageName,
                                fallbackIcon = Icons.Rounded.SportsEsports,
                                accent = if (isSel) ObsidianColors.CyanNeon else ObsidianColors.VioletCyber,
                                size = 46.dp
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = game.label,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) ObsidianColors.CyanNeon else ObsidianColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // ==================== DEDICATED SELECTED-GAME PANEL ====================
            selectedGame?.let { game ->
                item(key = "panel:${game.packageName}") {
                    val currentProfileKey = when {
                        game.downscaleInfo.contains("1080p · 45") -> "eco45"
                        game.downscaleInfo.contains("HD+ · 45") -> "cold45"
                        game.downscaleInfo.contains("1080p · 60") -> "bal60"
                        game.downscaleInfo.contains("60 FPS") -> "native60"
                        game.downscaleInfo.contains("90 FPS") -> "native90"
                        else -> "native"
                    }

                    ObsidianGlassCard(
                        accentBorder = ObsidianColors.VioletCyber.copy(alpha = 0.55f),
                        cornerRadius = 18.dp
                    ) {
                        // Header + ▶ Preparar CTA
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RealAppIcon(
                                packageName = game.packageName,
                                fallbackIcon = Icons.Rounded.SportsEsports,
                                accent = ObsidianColors.VioletCyber,
                                size = 48.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = game.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    StatusPill(game.downscaleInfo, ObsidianColors.CyanNeon, Icons.Rounded.HighQuality)
                                    StatusPill(
                                        label = if (game.aotStatus == "speed") "AOT: Speed" else "AOT: ${game.aotStatus}",
                                        accent = if (game.aotStatus == "speed") ObsidianColors.EmeraldCool else ObsidianColors.AmberWarn,
                                        icon = Icons.Rounded.Bolt
                                    )
                                    if (game.isPowerKeeper120Hz) {
                                        StatusPill("120 Hz", ObsidianColors.EmeraldCool, Icons.Rounded.Speed)
                                    }
                                    if (game.isInGameTurbo) {
                                        StatusPill("Game Turbo", ObsidianColors.VioletCyber, Icons.Rounded.SportsEsports)
                                    }
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = { onPrepareGameSession(game) },
                                enabled = connected && !state.isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ObsidianColors.CyanNeon,
                                    contentColor = ObsidianColors.BgDeep
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(11.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(tr("gaming_prepare_btn"), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Toggles
                        GameToggleRow(
                            icon = Icons.Rounded.Memory,
                            label = tr("gaming_ram_optin"),
                            checked = game.mtkDriverEnabled,
                            enabled = connected && !state.isBusy,
                            accent = ObsidianColors.VioletCyber,
                            onCheckedChange = { onToggleMtk(game, it) }
                        )

                        if (state.capabilities.hasPowerKeeper) {
                            Spacer(Modifier.height(8.dp))
                            GameToggleRow(
                                icon = Icons.Rounded.Speed,
                                label = tr("gaming_120hz_label"),
                                checked = game.isPowerKeeper120Hz,
                                enabled = connected && !state.isBusy,
                                accent = ObsidianColors.EmeraldCool,
                                onInfoClick = {
                                    onShowInfo(
                                        InfoDialogContent(
                                            title = s.str("gaming_120hz_info_title"),
                                            whatItDoes = s.str("gaming_120hz_info_body"),
                                            whatItAffects = s.str("gaming_120hz_info_affects"),
                                            howToRevert = s.str("gaming_120hz_info_revert")
                                        )
                                    )
                                },
                                onCheckedChange = { onTogglePowerKeeper120Hz(game, it) }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        GameToggleRow(
                            icon = Icons.Rounded.AutoFixHigh,
                            label = tr("gaming_angle_label"),
                            checked = game.angleEnabled,
                            enabled = connected && !state.isBusy,
                            accent = ObsidianColors.CyanNeon,
                            onInfoClick = {
                                onShowInfo(
                                    InfoDialogContent(
                                        title = s.str("gaming_angle_info_title"),
                                        whatItDoes = s.str("gaming_angle_info_body"),
                                        whatItAffects = s.str("gaming_angle_info_affects"),
                                        howToRevert = s.str("gaming_angle_info_revert")
                                    )
                                )
                            },
                            onCheckedChange = { onToggleAngle(game, it) }
                        )

                        // SSRU VIP strictly gated by live Switch: 1 probe
                        if (state.capabilities.hasSsruService) {
                            Spacer(Modifier.height(8.dp))
                            GameToggleRow(
                                icon = Icons.Rounded.Star,
                                label = tr("gaming_ssru_label"),
                                checked = game.isSsruVip,
                                enabled = connected && !state.isBusy,
                                accent = ObsidianColors.AmberWarn,
                                onInfoClick = {
                                    onShowInfo(
                                        InfoDialogContent(
                                            title = s.str("gaming_ssru_info_title"),
                                            whatItDoes = s.str("gaming_ssru_info_body"),
                                            whatItAffects = s.str("gaming_ssru_info_affects"),
                                            howToRevert = s.str("gaming_ssru_info_revert")
                                        )
                                    )
                                },
                                onCheckedChange = { onToggleSsruVip(game, it) }
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Resolution & FPS with readable icons & names (NO raw 0.90/0.85/0.80)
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
                        Text(tr("gaming_row_native"), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = ObsidianColors.TextMuted)
                        Spacer(Modifier.height(3.dp))
                        ObsidianSegmentedBar(
                            options = listOf(
                                SegmentOption("native", tr("gaming_preset_native"), Icons.Rounded.HighQuality, ObsidianColors.EmeraldCool),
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
                        Text(tr("gaming_row_eff"), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = ObsidianColors.TextMuted)
                        Spacer(Modifier.height(3.dp))
                        ObsidianSegmentedBar(
                            options = listOf(
                                SegmentOption("eco45", tr("gaming_res_1080p_45"), Icons.Rounded.Hd, ObsidianColors.EmeraldCool),
                                SegmentOption("cold45", tr("gaming_res_hdp_45"), Icons.Rounded.Sd, ObsidianColors.CobaltElectric),
                                SegmentOption("bal60", tr("gaming_res_1080p_60"), Icons.Rounded.HighQuality, ObsidianColors.VioletCyber)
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
                        Text(
                            text = when (currentProfileKey) {
                                "eco45" -> tr("gaming_sum_eco45")
                                "cold45" -> tr("gaming_sum_cold45")
                                "bal60" -> tr("gaming_sum_bal60")
                                "native90" -> tr("gaming_sum_native90")
                                "native60" -> tr("gaming_sum_native60")
                                else -> tr("gaming_sum_native")
                            },
                            fontSize = 11.sp,
                            color = ObsidianColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(10.dp))

                        // ART Speed Compile row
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
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ObsidianColors.EmeraldCool, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("gaming_aot_done"), fontSize = 11.5.sp, color = ObsidianColors.TextSecondary, modifier = Modifier.weight(1f))
                                Text(tr("gaming_aot_recompile"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ObsidianColors.TextMuted)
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
                                Text(tr("gaming_aot_compile_btn"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Roblox Extras Button
                        if (game.packageName == RobloxExtrasRepository.ROBLOX_PKG) {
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
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianColors.CyanNeon, modifier = Modifier.size(16.dp))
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
                                        Text("120 Hz", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.EmeraldCool)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                if (rx.activeFastFlagTogglesCount > 0) {
                                    Text("${rx.activeFastFlagTogglesCount}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.TextSecondary)
                                    Spacer(Modifier.width(4.dp))
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ObsidianColors.CyanNeon, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    enabled: Boolean,
    accent: Color,
    onInfoClick: (() -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (checked) accent else ObsidianColors.TextMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onInfoClick != null) InfoIconButton(onClick = onInfoClick)
        ObsidianGlowSwitch(checked = checked, enabled = enabled, activeColor = accent, onCheckedChange = onCheckedChange)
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
