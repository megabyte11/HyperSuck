package com.megabyte11.hypersuck.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.domain.model.TweakBackend
import com.megabyte11.hypersuck.domain.model.TweakCategory
import com.megabyte11.hypersuck.domain.model.TweakItem
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TweaksScreen(
    state: MainUiState,
    onToggleTweak: (TweakItem, Boolean) -> Unit,
    onSetPrivateDns: (String, String) -> Unit,
    onSetScreenTimeout: (Int) -> Unit,
    onSetRefreshRate: (String) -> Unit,
    onToggleExtraDim: (Boolean) -> Unit,
    onToggleGrayscale: (Boolean) -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    val s = LocalStrings.current
    var selectedCategory by remember { mutableStateOf<TweakCategory?>(null) }

    val visibleAll = remember(state.capabilities) {
        VerifiedTweaksCatalog.visibleTweaks(state.capabilities)
    }
    val itemsToShow = remember(selectedCategory, visibleAll) {
        if (selectedCategory == null) visibleAll
        else visibleAll.filter { it.category == selectedCategory }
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
                icon = Icons.Rounded.Tune,
                title = tr("tweaks_title"),
                subtitle = tr("tweaks_sub", visibleAll.size),
                accent = ObsidianColors.CobaltElectric
            )
        }

        // Visual Category Bar with clear semantic icons and animated scrolling
        item {
            val catListState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            LazyRow(
                state = catListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CategoryIconPill(
                        label = tr("tweaks_cat_all"),
                        icon = Icons.Rounded.GridView,
                        accent = ObsidianColors.CyanNeon,
                        selected = selectedCategory == null,
                        onClick = {
                            selectedCategory = null
                            scope.launch { catListState.animateScrollToItem(0) }
                        }
                    )
                }
                items(TweakCategory.entries) { cat ->
                    val (catIcon, labelKey, catColor) = categoryVisuals(cat)
                    val targetIdx = TweakCategory.entries.indexOf(cat) + 1
                    CategoryIconPill(
                        label = tr(labelKey),
                        icon = catIcon,
                        accent = catColor,
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            scope.launch { catListState.animateScrollToItem(targetIdx) }
                        }
                    )
                }
            }
        }

        // Private DNS & Screen Timeout Symmetrical Control Card
        item {
            val dnsCurrent = when {
                state.telemetry.privateDnsMode == "hostname" && state.telemetry.privateDnsHost.contains("adguard") -> "adguard"
                state.telemetry.privateDnsMode == "hostname" && state.telemetry.privateDnsHost.contains("cloudflare") -> "cf"
                else -> "off"
            }

            ObsidianGlassCard(accentBorder = ObsidianColors.CyanNeon.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.Dns, accent = ObsidianColors.CyanNeon, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("tweaks_dns_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("tweaks_dns_info_title"),
                                whatItDoes = s.str("tweaks_dns_info_body"),
                                whatItAffects = s.str("tweaks_dns_info_affects"),
                                howToRevert = s.str("tweaks_dns_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(8.dp))
                ObsidianSegmentedBar(
                    options = listOf(
                        SegmentOption("adguard", "AdGuard", Icons.Rounded.Shield, ObsidianColors.EmeraldCool),
                        SegmentOption("cf", "Cloudflare", Icons.Rounded.Bolt, ObsidianColors.CyanNeon),
                        SegmentOption("off", tr("tweaks_dns_off"), Icons.Rounded.PowerSettingsNew, ObsidianColors.TextSecondary)
                    ),
                    selected = dnsCurrent,
                    enabled = connected && !state.isBusy,
                    compact = true,
                    onSelect = { sel ->
                        when (sel) {
                            "adguard" -> onSetPrivateDns("hostname", "dns.adguard-dns.com")
                            "cf" -> onSetPrivateDns("hostname", "1dot1dot1dot1.cloudflare-dns.com")
                            else -> onSetPrivateDns("off", "")
                        }
                    }
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.ScreenLockPortrait, accent = ObsidianColors.VioletCyber, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("tweaks_timeout_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                ObsidianSegmentedBar(
                    options = listOf(
                        SegmentOption(60_000, "1 min", Icons.Rounded.Timer, ObsidianColors.CyanNeon),
                        SegmentOption(120_000, "2 min", Icons.Rounded.Timer, ObsidianColors.CobaltElectric),
                        SegmentOption(300_000, "5 min", Icons.Rounded.Timer, ObsidianColors.VioletCyber)
                    ),
                    selected = state.telemetry.screenTimeoutMs,
                    enabled = connected && !state.isBusy,
                    compact = true,
                    onSelect = { onSetScreenTimeout(it) }
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                Spacer(Modifier.height(12.dp))

                val refreshCurrent = when {
                    state.telemetry.refreshRateMode == 1 && state.telemetry.userRefreshRate in 85..95 -> "90hz"
                    state.telemetry.refreshRateMode == 1 && state.telemetry.userRefreshRate in 55..65 -> "60hz"
                    else -> "adaptive"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.Speed, accent = ObsidianColors.EmeraldCool, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("tweaks_hz_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("tweaks_hz_info_title"),
                                whatItDoes = s.str("tweaks_hz_info_body"),
                                whatItAffects = s.str("tweaks_hz_info_affects"),
                                howToRevert = s.str("tweaks_hz_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(8.dp))
                ObsidianSegmentedBar(
                    options = buildList {
                        add(SegmentOption("adaptive", tr("tweaks_hz_adaptive"), Icons.Rounded.AutoAwesome, ObsidianColors.EmeraldCool))
                        if (state.capabilities.supports90Hz) {
                            add(SegmentOption("90hz", "90 Hz", Icons.Rounded.Speed, ObsidianColors.CyanNeon))
                        }
                        add(SegmentOption("60hz", "60 Hz", Icons.Rounded.BatterySaver, ObsidianColors.AmberWarn))
                    },
                    selected = refreshCurrent,
                    enabled = connected && !state.isBusy,
                    compact = true,
                    onSelect = { onSetRefreshRate(it) }
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.35f))
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(icon = Icons.Rounded.BrightnessLow, accent = ObsidianColors.VioletCyber, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("tweaks_oled_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    InfoIconButton(onClick = {
                        onShowInfo(
                            InfoDialogContent(
                                title = s.str("tweaks_oled_info_title"),
                                whatItDoes = s.str("tweaks_oled_info_body"),
                                whatItAffects = s.str("tweaks_oled_info_affects"),
                                howToRevert = s.str("tweaks_oled_info_revert")
                            )
                        )
                    })
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.NightlightRound,
                        contentDescription = null,
                        tint = if (state.telemetry.extraDimEnabled) ObsidianColors.VioletCyber else ObsidianColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("tweaks_oled_extradim"), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            tr("tweaks_oled_extradim_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ObsidianGlowSwitch(
                        checked = state.telemetry.extraDimEnabled,
                        enabled = connected && !state.isBusy,
                        activeColor = ObsidianColors.VioletCyber,
                        onCheckedChange = onToggleExtraDim
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Contrast,
                        contentDescription = null,
                        tint = if (state.telemetry.displaySaturation == 0) ObsidianColors.CyanNeon else ObsidianColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("tweaks_oled_grayscale"), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            tr("tweaks_oled_grayscale_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ObsidianGlowSwitch(
                        checked = state.telemetry.displaySaturation == 0,
                        enabled = connected && !state.isBusy,
                        activeColor = ObsidianColors.CyanNeon,
                        onCheckedChange = onToggleGrayscale
                    )
                }
            }
        }

        // Symmetrical Tweak Cards with Icon Anchoring + Minimal Cognitive Load
        items(itemsToShow, key = { it.id }) { tweak ->
            val tText = s.tweak(tweak)
            val isOn = state.tweakStates[tweak.id] == true
            val (catIcon, _, catColor) = categoryVisuals(tweak.category)

            ObsidianGlassCard(
                modifier = Modifier.animateItem(),
                accentBorder = if (isOn) catColor.copy(alpha = 0.5f) else ObsidianColors.BorderSubtle.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeadingIconBadge(
                        icon = catIcon,
                        accent = catColor,
                        size = 38.dp,
                        active = isOn
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tText.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tText.shortDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(5.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                label = if (isOn) tr("tweaks_status_opt") else tr("tweaks_status_stock"),
                                accent = if (isOn) catColor else ObsidianColors.TextMuted,
                                icon = if (isOn) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked
                            )
                            if (tweak.resetsOnReboot) {
                                StatusPill(
                                    label = tr("tweaks_badge_reboot"),
                                    accent = ObsidianColors.AmberWarn,
                                    icon = Icons.Rounded.RestartAlt
                                )
                            }
                            if (!tweak.includeInMasterProfile) {
                                StatusPill(
                                    label = tr("optional"),
                                    accent = ObsidianColors.VioletCyber,
                                    icon = Icons.Rounded.Tune
                                )
                            }
                        }
                    }
                    InfoIconButton(onClick = {
                        val backendLabel = when (tweak.backend) {
                            TweakBackend.SETTINGS_GLOBAL -> "settings global"
                            TweakBackend.SETTINGS_SECURE -> "settings secure"
                            TweakBackend.SETTINGS_SYSTEM -> "settings system"
                            TweakBackend.DEVICE_CONFIG -> "device_config"
                            TweakBackend.DEVICE_CONFIG_OVERRIDE -> "device_config override"
                            TweakBackend.SYSPROP -> "sysprop"
                            TweakBackend.DOZE_REMOVE -> "deviceidle whitelist"
                            TweakBackend.APPOPS_CONTAIN -> "appops + netpolicy"
                            TweakBackend.SHELL_ACTION -> "shell"
                        }
                        val nsPrefix = if (tweak.namespace.isNotBlank()) "${tweak.namespace}/" else ""
                        val valLabel = tweak.optimizedValue.ifBlank { "(empty)" }
                        val rebootNote = if (tweak.resetsOnReboot) s.str("tweaks_info_reboot_note") else ""
                        onShowInfo(
                            InfoDialogContent(
                                title = tText.title,
                                whatItDoes = "${tText.detailedInfo}$rebootNote\n\n$backendLabel · $nsPrefix${tweak.key} → $valLabel",
                                whatItAffects = if (tText.warningNote.isNotBlank()) {
                                    "${tText.warningNote}\n\n${tText.impactNote}"
                                } else {
                                    tText.impactNote
                                },
                                howToRevert = tText.revertNote
                            )
                        )
                    })
                    Spacer(Modifier.width(4.dp))
                    ObsidianGlowSwitch(
                        checked = isOn,
                        enabled = connected && !state.isBusy,
                        activeColor = catColor,
                        onCheckedChange = { enable -> onToggleTweak(tweak, enable) }
                    )
                }
                if (tText.warningNote.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(ObsidianColors.AmberWarn.copy(alpha = 0.10f))
                            .border(
                                1.dp,
                                ObsidianColors.AmberWarn.copy(alpha = 0.32f),
                                RoundedCornerShape(9.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = ObsidianColors.AmberWarn,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tText.warningNote,
                            fontSize = 11.sp,
                            color = ObsidianColors.AmberWarn,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryIconPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else ObsidianColors.SurfaceGlass,
        animationSpec = HyperMotion.ColorSpec,
        label = "catBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.72f) else ObsidianColors.BorderSubtle,
        animationSpec = HyperMotion.ColorSpec,
        label = "catBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) accent else ObsidianColors.TextSecondary,
        animationSpec = HyperMotion.ColorSpec,
        label = "catIconTint"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) accent else ObsidianColors.TextPrimary,
        animationSpec = HyperMotion.ColorSpec,
        label = "catTextColor"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = HyperMotion.PressSpring,
        label = "catScale"
    )
    Row(
        modifier = Modifier
            .tactilePressScale()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!selected) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

private fun categoryVisuals(cat: TweakCategory): Triple<ImageVector, String, Color> = when (cat) {
    TweakCategory.BLE_ECOSYSTEM -> Triple(Icons.Rounded.BluetoothDisabled, "tweaks_cat_ble", ObsidianColors.CyanNeon)
    TweakCategory.NETWORK_DNS -> Triple(Icons.Rounded.Wifi, "tweaks_cat_net", ObsidianColors.CobaltElectric)
    TweakCategory.TELEMETRY_AI -> Triple(Icons.Rounded.PrivacyTip, "tweaks_cat_tel", ObsidianColors.EmeraldCool)
    TweakCategory.DISPLAY_UX -> Triple(Icons.Rounded.Speed, "tweaks_cat_ux", ObsidianColors.VioletCyber)
    TweakCategory.ANDROID_ENGINE -> Triple(Icons.Rounded.BatteryChargingFull, "tweaks_cat_eng", ObsidianColors.AmberWarn)
}
