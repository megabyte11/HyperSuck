package com.megabyte11.hypersuck.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.model.DebloatEntry
import com.megabyte11.hypersuck.domain.model.DebloatTier
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@Composable
fun DebloatScreen(
    state: MainUiState,
    onLoad: () -> Unit,
    onRemove: (DebloatEntry, Boolean) -> Unit,
    onRestore: (DebloatEntry) -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    val s = LocalStrings.current
    var selectedFilter by remember { mutableStateOf("SAFE") }
    var searchQuery by remember { mutableStateOf("") }
    var pendingProtectedEntry by remember { mutableStateOf<DebloatEntry?>(null) }
    var protectedRiskAccepted by remember { mutableStateOf(false) }

    pendingProtectedEntry?.let { riskyEntry ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                pendingProtectedEntry = null
                protectedRiskAccepted = false
            },
            containerColor = ObsidianColors.BgElevated,
            titleContentColor = ObsidianColors.CoralDanger,
            icon = {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier
                        .size(52.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(ObsidianColors.CoralDanger.copy(alpha = 0.18f)),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = ObsidianColors.CoralDanger,
                        modifier = androidx.compose.ui.Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    tr("debloat_warn_title"),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    color = ObsidianColors.CoralDanger
                )
            },
            text = {
                val riskyText = s.debloat(riskyEntry)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr("debloat_warn_intro"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextPrimary
                    )
                    Surface(
                        color = ObsidianColors.CoralDanger.copy(alpha = 0.14f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            ObsidianColors.CoralDanger.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = androidx.compose.ui.Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "${riskyText.name} (${riskyEntry.packageName})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = ObsidianColors.TextPrimary
                            )
                            Text(
                                riskyText.ecosystemWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.CoralDanger,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        tr("debloat_warn_risk"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextMuted
                    )
                    Row(
                        modifier = androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .clickable { protectedRiskAccepted = !protectedRiskAccepted }
                            .padding(vertical = 4.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = protectedRiskAccepted,
                            onCheckedChange = { protectedRiskAccepted = it },
                            colors = androidx.compose.material3.CheckboxDefaults.colors(
                                checkedColor = ObsidianColors.CoralDanger,
                                uncheckedColor = ObsidianColors.CoralDanger
                            )
                        )
                        Text(
                            tr("debloat_warn_check"),
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianColors.TextPrimary,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        pendingProtectedEntry = null
                        protectedRiskAccepted = false
                        onRemove(riskyEntry, true)
                    },
                    enabled = protectedRiskAccepted && !state.isBusy,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = ObsidianColors.CoralDanger,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    )
                ) {
                    Text(tr("debloat_warn_confirm"), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        pendingProtectedEntry = null
                        protectedRiskAccepted = false
                    }
                ) {
                    Text(tr("cancel"), color = ObsidianColors.TextPrimary)
                }
            }
        )
    }

    LaunchedEffect(connected) {
        if (connected && state.debloatList.isEmpty()) onLoad()
    }

    val safeCount = remember(state.debloatList) {
        state.debloatList.count { it.tier == DebloatTier.SAFE && it.isInstalled && !it.isSuspended }
    }
    val ecoCount = remember(state.debloatList) {
        state.debloatList.count { it.tier == DebloatTier.CAUTION_ECOSYSTEM && it.isInstalled && !it.isSuspended }
    }
    val lockedCount = remember(state.debloatList) {
        state.debloatList.count { it.tier == DebloatTier.PROTECTED_LOCKED && it.isInstalled && !it.isSuspended }
    }
    val trashCount = remember(state.debloatList) {
        state.debloatList.count { !it.isInstalled || it.isSuspended }
    }

    val filtered = remember(state.debloatList, selectedFilter, searchQuery) {
        val base = when (selectedFilter) {
            "SAFE" -> state.debloatList.filter { it.tier == DebloatTier.SAFE && it.isInstalled && !it.isSuspended }
            "CAUTION" -> state.debloatList.filter { it.tier == DebloatTier.CAUTION_ECOSYSTEM && it.isInstalled && !it.isSuspended }
            "LOCKED" -> state.debloatList.filter { it.tier == DebloatTier.PROTECTED_LOCKED && it.isInstalled && !it.isSuspended }
            else -> state.debloatList.filter { !it.isInstalled || it.isSuspended }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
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
                icon = Icons.Rounded.CleaningServices,
                title = tr("debloat_title"),
                subtitle = tr("debloat_sub"),
                accent = ObsidianColors.EmeraldCool,
                trailing = {
                    IconButton(onClick = onLoad, enabled = connected && !state.isBusy) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr("reload"), tint = ObsidianColors.EmeraldCool)
                    }
                }
            )
        }

        // Symmetrical 4-segment visual bar with semantic icons + live counters
        item {
            ObsidianSegmentedBar(
                options = listOf(
                    SegmentOption("SAFE", tr("debloat_tab_safe"), Icons.Rounded.CheckCircle, ObsidianColors.EmeraldCool, safeCount),
                    SegmentOption("CAUTION", tr("debloat_tab_eco"), Icons.Rounded.DevicesOther, ObsidianColors.AmberWarn, ecoCount),
                    SegmentOption("LOCKED", tr("debloat_tab_locked"), Icons.Rounded.Shield, ObsidianColors.CoralDanger, lockedCount),
                    SegmentOption("TRASH", tr("debloat_tab_trash"), Icons.Rounded.RestoreFromTrash, ObsidianColors.CyanNeon, trashCount)
                ),
                selected = selectedFilter,
                onSelect = { selectedFilter = it }
            )
        }

        item {
            ObsidianSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = tr("debloat_search"),
                accent = ObsidianColors.EmeraldCool
            )
        }

        // Compact 1-line zone strip (full explanation disclosed on (i) tap)
        item {
            val (zoneIcon, zoneTitle, zoneDetail, zoneColor) = when (selectedFilter) {
                "SAFE" -> QuadInfo(
                    Icons.Rounded.Verified,
                    tr("debloat_zone_safe"),
                    tr("debloat_zone_safe_detail"),
                    ObsidianColors.EmeraldCool
                )
                "CAUTION" -> QuadInfo(
                    Icons.Rounded.WarningAmber,
                    tr("debloat_zone_eco"),
                    tr("debloat_zone_eco_detail"),
                    ObsidianColors.AmberWarn
                )
                "LOCKED" -> QuadInfo(
                    Icons.Rounded.Lock,
                    tr("debloat_zone_locked"),
                    tr("debloat_zone_locked_detail"),
                    ObsidianColors.CoralDanger
                )
                else -> QuadInfo(
                    Icons.Rounded.History,
                    tr("debloat_zone_trash"),
                    tr("debloat_zone_trash_detail"),
                    ObsidianColors.CyanNeon
                )
            }
            val animatedZoneColor by animateColorAsState(
                targetValue = zoneColor,
                animationSpec = HyperMotion.ColorSpec,
                label = "zoneStripColor"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(animatedZoneColor.copy(alpha = 0.11f))
                    .border(1.dp, animatedZoneColor.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = Triple(zoneIcon, zoneTitle, animatedZoneColor),
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                    modifier = Modifier.weight(1f),
                    label = "zoneStripContent"
                ) { (zIcon, zTitle, zColor) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(zIcon, contentDescription = null, tint = zColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = zTitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = zColor,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                InfoIconButton(onClick = {
                    onShowInfo(
                        InfoDialogContent(
                            title = zoneTitle,
                            whatItDoes = zoneDetail,
                            whatItAffects = if (selectedFilter == "CAUTION")
                                s.str("debloat_info_affects_eco")
                            else
                                s.str("debloat_info_affects_other"),
                            howToRevert = s.str("debloat_info_revert")
                        )
                    )
                })
            }
        }

        // Skeleton loading state while scanning packages
        if (state.isBusy && state.debloatList.isEmpty()) {
            items(5) { ShimmerSkeletonCard() }
        } else if (filtered.isEmpty()) {
            item {
                ObsidianGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LeadingIconBadge(
                            icon = Icons.Rounded.DoneAll,
                            accent = ObsidianColors.EmeraldCool,
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (selectedFilter == "SAFE")
                                tr("debloat_empty_safe")
                            else
                                tr("debloat_empty_other"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ObsidianColors.TextPrimary
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { entry ->
                val dText = s.debloat(entry)
                val accent = when (entry.tier) {
                    DebloatTier.SAFE -> ObsidianColors.EmeraldCool
                    DebloatTier.CAUTION_ECOSYSTEM -> ObsidianColors.AmberWarn
                    DebloatTier.PROTECTED_LOCKED -> ObsidianColors.CoralDanger
                }
                val fallbackIcon = when (entry.tier) {
                    DebloatTier.SAFE -> Icons.Rounded.Extension
                    DebloatTier.CAUTION_ECOSYSTEM -> Icons.Rounded.DevicesOther
                    DebloatTier.PROTECTED_LOCKED -> Icons.Rounded.Shield
                }

                ObsidianGlassCard(
                    modifier = Modifier.animateItem(),
                    accentBorder = accent.copy(alpha = 0.4f)
                ) {
                    // Row 1: Real App Icon + Large Crisp Name + 1-line summary + (i)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RealAppIcon(
                            packageName = entry.packageName,
                            fallbackIcon = fallbackIcon,
                            accent = accent,
                            size = 46.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dText.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dText.whatItDoes,
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (entry.tier == DebloatTier.CAUTION_ECOSYSTEM && selectedFilter != "TRASH") {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = dText.ecosystemWarning,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ObsidianColors.AmberWarn,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        InfoIconButton(onClick = {
                            onShowInfo(
                                InfoDialogContent(
                                    title = "${dText.name}\n(${entry.packageName})",
                                    whatItDoes = dText.whatItDoes,
                                    whatItAffects = dText.ecosystemWarning,
                                    howToRevert = if (entry.tier == DebloatTier.PROTECTED_LOCKED)
                                        s.str("debloat_info_revert_locked")
                                    else
                                        s.str("debloat_info_revert")
                                )
                            )
                        })
                    }

                    Spacer(Modifier.height(10.dp))

                    // Row 2: Symmetrical bottom bar — Left Status Pill, Right Action Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        when {
                            selectedFilter == "TRASH" -> {
                                if (entry.isSuspended) {
                                    StatusPill(tr("debloat_pill_frozen"), ObsidianColors.VioletCyber, Icons.Rounded.AcUnit)
                                } else {
                                    StatusPill(tr("debloat_pill_removed"), ObsidianColors.CyanNeon, Icons.Rounded.DeleteOutline)
                                }
                            }
                            entry.tier == DebloatTier.PROTECTED_LOCKED -> {
                                StatusPill(tr("debloat_pill_locked"), ObsidianColors.CoralDanger, Icons.Rounded.Security)
                            }
                            entry.isAppOpsNeutralized && entry.isInstalled -> {
                                StatusPill(tr("debloat_pill_sleeping"), ObsidianColors.CyanNeon, Icons.Rounded.Bedtime)
                            }
                            entry.tier == DebloatTier.CAUTION_ECOSYSTEM -> {
                                StatusPill(tr("debloat_pill_eco"), ObsidianColors.AmberWarn, Icons.Rounded.DevicesOther)
                            }
                            else -> {
                                StatusPill(tr("debloat_pill_safe"), ObsidianColors.EmeraldCool, Icons.Rounded.CheckCircle)
                            }
                        }

                        when {
                            entry.tier == DebloatTier.PROTECTED_LOCKED && entry.isInstalled && !entry.isSuspended -> {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = {
                                        protectedRiskAccepted = false
                                        pendingProtectedEntry = entry
                                    },
                                    enabled = connected && !state.isBusy,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        ObsidianColors.CoralDanger.copy(alpha = 0.7f)
                                    ),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        containerColor = ObsidianColors.CoralDanger.copy(alpha = 0.12f),
                                        contentColor = ObsidianColors.CoralDanger
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = androidx.compose.ui.Modifier
                                        .tactilePressScale(enabled = connected && !state.isBusy)
                                        .height(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = null,
                                        modifier = androidx.compose.ui.Modifier.size(14.dp)
                                    )
                                    Spacer(androidx.compose.ui.Modifier.width(5.dp))
                                    Text(
                                        tr("debloat_btn_remove_risk"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                    )
                                }
                            }
                            selectedFilter == "TRASH" -> {
                                OutlinedButton(
                                    onClick = { onRestore(entry) },
                                    enabled = connected && !state.isBusy,
                                    modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy),
                                    border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = ObsidianColors.CyanNeon)
                                    Spacer(Modifier.width(5.dp))
                                    Text(tr("debloat_btn_restore"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ObsidianColors.CyanNeon)
                                }
                            }
                            else -> {
                                Button(
                                    onClick = { onRemove(entry, false) },
                                    enabled = connected && !state.isBusy,
                                    modifier = Modifier.tactilePressScale(enabled = connected && !state.isBusy),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent.copy(alpha = 0.22f),
                                        contentColor = accent
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (entry.isAppOpsNeutralized) tr("profiles_apply_btn") else tr("debloat_btn_remove"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuadInfo(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val detail: String,
    val color: androidx.compose.ui.graphics.Color
)
