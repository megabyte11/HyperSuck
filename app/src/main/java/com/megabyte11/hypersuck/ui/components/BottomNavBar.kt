package com.megabyte11.hypersuck.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LanguagePack
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

enum class AppTab(
    val route: String,
    val labelKey: String,
    val icon: ImageVector,
    val accent: Color
) {
    DASHBOARD("dashboard", "tab_home", Icons.Rounded.SpaceDashboard, ObsidianColors.CyanNeon),
    DEBLOAT("debloat", "tab_debloat", Icons.Rounded.CleaningServices, ObsidianColors.EmeraldCool),
    TWEAKS("tweaks", "tab_tweaks", Icons.Rounded.Tune, ObsidianColors.CobaltElectric),
    CONTAINMENT("apps", "tab_apps", Icons.Rounded.AcUnit, ObsidianColors.CyanNeon),
    GAMING("gaming", "tab_gaming", Icons.Rounded.SportsEsports, ObsidianColors.VioletCyber),
    MAINTENANCE("storage", "tab_disk", Icons.Rounded.Memory, ObsidianColors.AmberWarn)
}

@Composable
fun ObsidianBottomNavBar(
    currentTab: AppTab,
    hazeState: HazeState,
    currentLanguage: LanguagePack,
    onSelect: (AppTab) -> Unit,
    onOpenLanguagePicker: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val strings = LocalStrings.current
    val tabs = AppTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val indicatorColor by animateColorAsState(
        targetValue = currentTab.accent,
        animationSpec = HyperMotion.ColorSpec,
        label = "navAccent"
    )
    val capsuleShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(capsuleShape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = ObsidianColors.BgDeep,
                    tint = HazeTint(ObsidianColors.BgElevated.copy(alpha = 0.56f)),
                    blurRadius = 22.dp,
                    noiseFactor = 0.04f
                )
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent,
                        ObsidianColors.BgDeep.copy(alpha = 0.18f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.26f),
                        indicatorColor.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                shape = capsuleShape
            )
            .padding(horizontal = 5.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val slotWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = HyperMotion.SlideSpring,
                    label = "navSlideOffset"
                )

                // Sliding Liquid Glass glowing pill behind active tab
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp, horizontal = 1.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    indicatorColor.copy(alpha = 0.26f),
                                    indicatorColor.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    indicatorColor.copy(alpha = 0.65f),
                                    indicatorColor.copy(alpha = 0.28f)
                                )
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .width(20.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == currentTab
                        val label = strings.str(tab.labelKey)
                        val fg by animateColorAsState(
                            targetValue = if (selected) tab.accent else ObsidianColors.TextSecondary.copy(alpha = 0.78f),
                            animationSpec = HyperMotion.ColorSpec,
                            label = "tabFg"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = HyperMotion.PressSpring,
                            label = "tabScale"
                        )
                        val iconLift by animateDpAsState(
                            targetValue = if (selected) (-1.5).dp else 0.dp,
                            animationSpec = HyperMotion.SlideSpring,
                            label = "tabLift"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(tab)
                                    }
                                }
                                .padding(top = 5.dp, bottom = 3.dp, start = 1.dp, end = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = label,
                                tint = fg,
                                modifier = Modifier
                                    .offset(y = iconLift)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                    .size(19.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 9.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )
            Spacer(Modifier.width(4.dp))

            // Compact integrated Language Button showing current flag + shortCode
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .height(44.dp)
                    .tactilePressScale(pressedScale = 0.9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(
                        width = 0.8.dp,
                        color = ObsidianColors.CyanNeon.copy(alpha = 0.34f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenLanguagePicker()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = currentLanguage.flag,
                    fontSize = 13.sp,
                    lineHeight = 14.sp
                )
                Text(
                    text = currentLanguage.shortCode,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ObsidianColors.CyanNeon,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSheet(
    languages: List<LanguagePack>,
    activeCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianColors.BgElevated,
        contentColor = ObsidianColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LeadingIconBadge(
                    icon = Icons.Rounded.Translate,
                    accent = ObsidianColors.CyanNeon,
                    size = 38.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("lang_picker_title"),
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianColors.TextPrimary,
                        fontSize = 18.sp
                    )
                    Text(
                        text = tr("lang_picker_subtitle"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary
                    )
                }
            }

            languages.forEach { pack ->
                val isSelected = pack.code.equals(activeCode, ignoreCase = true)
                val borderCol = if (isSelected) ObsidianColors.CyanNeon.copy(alpha = 0.72f)
                else ObsidianColors.BorderSubtle.copy(alpha = 0.55f)
                val bgCol = if (isSelected) ObsidianColors.CyanNeon.copy(alpha = 0.14f)
                else ObsidianColors.BgDeep.copy(alpha = 0.65f)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePressScale()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(pack.code)
                            onDismiss()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = bgCol,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = pack.flag, fontSize = 22.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pack.name,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = ObsidianColors.TextPrimary
                            )
                            Text(
                                text = "${pack.code}.json",
                                fontSize = 11.sp,
                                color = ObsidianColors.TextMuted
                            )
                        }
                        if (isSelected) {
                            StatusPill(
                                label = tr("lang_active"),
                                accent = ObsidianColors.CyanNeon,
                                icon = Icons.Rounded.CheckCircle
                            )
                        } else {
                            StatusPill(
                                label = pack.shortCode,
                                accent = ObsidianColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Text(
                text = tr("lang_picker_hint"),
                fontSize = 11.5.sp,
                color = ObsidianColors.TextMuted,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianColors.BorderSubtle)
            ) {
                Text(tr("close"), color = ObsidianColors.TextSecondary)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
