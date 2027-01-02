package com.megabyte11.hypersuck.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.megabyte11.hypersuck.core.i18n.DebloatText
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.core.shizuku.ShizukuStatus
import com.megabyte11.hypersuck.domain.catalog.DebloatCatalog
import com.megabyte11.hypersuck.domain.model.DebloatEntry
import com.megabyte11.hypersuck.domain.model.DebloatImportCandidate
import com.megabyte11.hypersuck.domain.model.DebloatImportMode
import com.megabyte11.hypersuck.domain.model.DebloatImportPreview
import com.megabyte11.hypersuck.domain.model.DebloatInactiveCandidate
import com.megabyte11.hypersuck.domain.model.DebloatInactiveStatus
import com.megabyte11.hypersuck.domain.model.DebloatTier
import com.megabyte11.hypersuck.domain.model.InfoDialogContent
import com.megabyte11.hypersuck.ui.components.*
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import com.megabyte11.hypersuck.ui.viewmodel.MainUiState

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DebloatScreen(
    state: MainUiState,
    onLoad: () -> Unit,
    onRemove: (DebloatEntry, Boolean) -> Unit,
    onRestore: (DebloatEntry) -> Unit,
    onStartSelectionWith: (String) -> Unit,
    onExitSelectionMode: () -> Unit,
    onToggleSelectPackage: (String) -> Unit,
    onSelectAllPackages: (List<String>) -> Unit,
    onClearSelection: () -> Unit,
    onBatchRemove: (List<DebloatEntry>, Boolean) -> Unit,
    onBatchRestore: (List<String>) -> Unit,
    onImportFileContent: (String, String) -> Unit,
    onSetImportMode: (DebloatImportMode) -> Unit,
    onToggleImportCandidate: (String) -> Unit,
    onDeselectDangerousImport: () -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImport: () -> Unit,
    onBuildExportContent: (List<String>, Boolean) -> String,
    onExportResult: (Boolean, Int, String) -> Unit,
    onShowInfo: (InfoDialogContent) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val connected = state.shizukuStatus == ShizukuStatus.CONNECTED
    val s = LocalStrings.current

    var selectedFilter by remember { mutableStateOf("SAFE") }
    var searchQuery by remember { mutableStateOf("") }
    var pendingProtectedEntry by remember { mutableStateOf<DebloatEntry?>(null) }
    var protectedRiskAccepted by remember { mutableStateOf(false) }

    var pendingBatchProtected by remember { mutableStateOf<List<DebloatEntry>?>(null) }
    var batchProtectedAccepted by remember { mutableStateOf(false) }

    var showImportSourceSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportPackagesPending by remember { mutableStateOf<List<String>>(emptyList()) }
    var showImportDangerConfirm by remember { mutableStateOf(false) }
    var importDangerAccepted by remember { mutableStateOf(false) }

    // Exit multi-select cleanly when pressing Back
    BackHandler(enabled = state.isDebloatSelectionMode) {
        onExitSelectionMode()
    }

    fun queryDisplayName(uri: Uri, fallback: String): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
            }
        }.getOrNull() ?: fallback
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = queryDisplayName(uri, "preset.json")
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (raw != null) {
            onImportFileContent(name, raw)
        } else {
            onExportResult(false, 0, name)
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val pkgs = exportPackagesPending
        val fileName = queryDisplayName(uri, "hypersuck_debloat.txt")
        val payload = onBuildExportContent(pkgs, false)
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(payload) }
        }.isSuccess
        onExportResult(ok, pkgs.size, fileName)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val pkgs = exportPackagesPending
        val fileName = queryDisplayName(uri, "hypersuck_debloat.json")
        val payload = onBuildExportContent(pkgs, true)
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(payload) }
        }.isSuccess
        onExportResult(ok, pkgs.size, fileName)
    }

    // BottomSheet: Import Preset (File .json or Clipboard JSON)
    if (showImportSourceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showImportSourceSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianColors.BgElevated,
            dragHandle = { BottomSheetDefaults.DragHandle(color = ObsidianColors.BorderSubtle) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tr("debloat_import_sheet_title"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = ObsidianColors.TextPrimary
                )
                Text(
                    text = tr("debloat_import_sheet_sub"),
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianColors.TextSecondary
                )
                ImportSourceOptionRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = tr("debloat_import_from_file"),
                    subtitle = tr("debloat_import_from_file_sub"),
                    accent = ObsidianColors.EmeraldCool,
                    onClick = {
                        showImportSourceSheet = false
                        importLauncher.launch(arrayOf("application/json", "text/plain", "text/*", "*/*"))
                    }
                )
                ImportSourceOptionRow(
                    icon = Icons.Rounded.ContentPaste,
                    title = tr("debloat_import_from_clipboard"),
                    subtitle = tr("debloat_import_from_clipboard_sub"),
                    accent = ObsidianColors.CyanNeon,
                    onClick = {
                        showImportSourceSheet = false
                        val clipText = clipboardManager.getText()?.text.orEmpty()
                        onImportFileContent(s.str("debloat_source_clipboard"), clipText)
                    }
                )
            }
        }
    }

    // Single-entry protected confirmation dialog
    pendingProtectedEntry?.let { riskyEntry ->
        val riskyText = s.debloat(riskyEntry)
        RedDangerConfirmDialog(
            title = tr("debloat_warn_title"),
            intro = tr("debloat_warn_intro"),
            dangerousPackages = listOf("${riskyText.name} (${riskyEntry.packageName}) — ${riskyText.ecosystemWarning}"),
            riskNote = tr("debloat_warn_risk"),
            checkboxLabel = tr("debloat_warn_check"),
            confirmLabel = tr("debloat_warn_confirm"),
            accepted = protectedRiskAccepted,
            busy = state.isBusy,
            onToggleAccepted = { protectedRiskAccepted = it },
            onConfirm = {
                pendingProtectedEntry = null
                protectedRiskAccepted = false
                onRemove(riskyEntry, true)
            },
            onDismiss = {
                pendingProtectedEntry = null
                protectedRiskAccepted = false
            }
        )
    }

    // Batch protected confirmation dialog
    pendingBatchProtected?.let { batchEntries ->
        val riskyNames = batchEntries.filter { it.tier == DebloatTier.PROTECTED_LOCKED }.map { it.packageName }
        RedDangerConfirmDialog(
            title = tr("debloat_import_confirm_title"),
            intro = tr("debloat_import_confirm_body", riskyNames.size),
            dangerousPackages = riskyNames,
            riskNote = tr("debloat_warn_risk"),
            checkboxLabel = tr("debloat_warn_check"),
            confirmLabel = tr("debloat_warn_confirm"),
            accepted = batchProtectedAccepted,
            busy = state.isBusy,
            onToggleAccepted = { batchProtectedAccepted = it },
            onConfirm = {
                pendingBatchProtected = null
                batchProtectedAccepted = false
                onBatchRemove(batchEntries, true)
            },
            onDismiss = {
                pendingBatchProtected = null
                batchProtectedAccepted = false
            }
        )
    }

    // Export format picker dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = ObsidianColors.BgElevated,
            title = {
                Text(
                    tr("debloat_export_dialog_title"),
                    fontWeight = FontWeight.Bold,
                    color = ObsidianColors.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr("debloat_export_dialog_body", exportPackagesPending.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary
                    )
                    Button(
                        onClick = {
                            showExportDialog = false
                            exportTxtLauncher.launch("hypersuck_debloat.txt")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianColors.EmeraldCool.copy(alpha = 0.22f),
                            contentColor = ObsidianColors.EmeraldCool
                        ),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("debloat_export_txt"), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            exportJsonLauncher.launch("hypersuck_debloat.json")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.CyanNeon),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Icon(Icons.Rounded.DataObject, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("debloat_export_json"), fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(tr("cancel"), color = ObsidianColors.TextPrimary)
                }
            }
        )
    }

    // 3-Section Import Preview Dialog + Second Red Confirmation when risky apps are checked
    state.debloatImportPreview?.let { preview ->
        if (showImportDangerConfirm) {
            RedDangerConfirmDialog(
                title = tr("debloat_import_confirm_title"),
                intro = tr("debloat_import_confirm_body", preview.selectedRisky.size),
                dangerousPackages = preview.selectedRisky.map { cand ->
                    val impact = resolveImportImpactText(cand, s)
                    if (impact.isNotBlank()) "${cand.displayName} (${cand.packageName}) — $impact"
                    else "${cand.displayName} (${cand.packageName})"
                },
                riskNote = tr("debloat_warn_risk"),
                checkboxLabel = tr("debloat_warn_check"),
                confirmLabel = tr("debloat_warn_confirm"),
                accepted = importDangerAccepted,
                busy = state.isBusy,
                onToggleAccepted = { importDangerAccepted = it },
                onConfirm = {
                    showImportDangerConfirm = false
                    importDangerAccepted = false
                    onConfirmImport()
                },
                onDismiss = {
                    showImportDangerConfirm = false
                    importDangerAccepted = false
                }
            )
        } else {
            DebloatImportPreviewDialog(
                preview = preview,
                busy = state.isBusy,
                onSetMode = onSetImportMode,
                onToggleCandidate = onToggleImportCandidate,
                onDeselectDangerous = onDeselectDangerousImport,
                onApplyClick = {
                    if (preview.mode == DebloatImportMode.REMOVE && preview.selectedRisky.isNotEmpty()) {
                        importDangerAccepted = false
                        showImportDangerConfirm = true
                    } else {
                        onConfirmImport()
                    }
                },
                onDismiss = {
                    showImportDangerConfirm = false
                    importDangerAccepted = false
                    onDismissImport()
                }
            )
        }
    }

    LaunchedEffect(connected) {
        if (connected && state.debloatList.isEmpty()) onLoad()
    }

    val safeCount = remember(state.debloatList) {
        state.debloatList.count { !it.isCustom && it.tier == DebloatTier.SAFE && it.isInstalled && !it.isSuspended }
    }
    val ecoCount = remember(state.debloatList) {
        state.debloatList.count { !it.isCustom && it.tier == DebloatTier.CAUTION_ECOSYSTEM && it.isInstalled && !it.isSuspended }
    }
    val lockedCount = remember(state.debloatList) {
        state.debloatList.count { !it.isCustom && it.tier == DebloatTier.PROTECTED_LOCKED && it.isInstalled && !it.isSuspended }
    }
    val trashCount = remember(state.debloatList) {
        state.debloatList.count { !it.isInstalled || it.isSuspended }
    }

    val filtered = remember(state.debloatList, selectedFilter, searchQuery) {
        val base = when (selectedFilter) {
            "SAFE" -> state.debloatList.filter { !it.isCustom && it.tier == DebloatTier.SAFE && it.isInstalled && !it.isSuspended }
            "CAUTION" -> state.debloatList.filter { !it.isCustom && it.tier == DebloatTier.CAUTION_ECOSYSTEM && it.isInstalled && !it.isSuspended }
            "LOCKED" -> state.debloatList.filter { !it.isCustom && it.tier == DebloatTier.PROTECTED_LOCKED && it.isInstalled && !it.isSuspended }
            else -> state.debloatList.filter { !it.isInstalled || it.isSuspended }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    val selectedInFiltered = remember(filtered, state.selectedDebloatPackages) {
        filtered.filter { it.packageName in state.selectedDebloatPackages }
    }
    val allFilteredSelected = filtered.isNotEmpty() && selectedInFiltered.size == filtered.size

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = if (state.isDebloatSelectionMode) 172.dp else 110.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OptionalMascotSlot(
                        variant = MascotVariant.MAID,
                        slotLabel = tr("debloat_title"),
                        size = 56.dp,
                        accent = ObsidianColors.EmeraldCool
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = tr("debloat_title"), style = MaterialTheme.typography.titleLarge)
                        Text(text = tr("debloat_sub"), style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = onLoad, enabled = connected && !state.isBusy) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr("reload"), tint = ObsidianColors.EmeraldCool)
                    }
                }
            }

            // Streamlined 2-button toolbar: Import Preset (File / Clipboard) & Export
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToolbarChipButton(
                        icon = Icons.Rounded.FileOpen,
                        label = tr("debloat_import_preset_btn"),
                        accent = ObsidianColors.EmeraldCool,
                        active = true,
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.weight(1.35f),
                        onClick = { showImportSourceSheet = true }
                    )
                    ToolbarChipButton(
                        icon = Icons.Rounded.FileDownload,
                        label = tr("debloat_export_btn"),
                        accent = ObsidianColors.VioletCyber,
                        active = false,
                        enabled = connected && !state.isBusy,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val pkgs = when {
                                state.isDebloatSelectionMode && selectedInFiltered.isNotEmpty() ->
                                    selectedInFiltered.map { it.packageName }
                                trashCount > 0 ->
                                    state.debloatList.filter { !it.isInstalled || it.isSuspended }.map { it.packageName }
                                else ->
                                    filtered.map { it.packageName }
                            }
                            if (pkgs.isNotEmpty()) {
                                exportPackagesPending = pkgs
                                showExportDialog = true
                            }
                        }
                    )
                }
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
                    onSelect = {
                        if (it != selectedFilter) {
                            selectedFilter = it
                            onClearSelection()
                        }
                    }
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
                    val dText = if (entry.isCustom) {
                        DebloatText(
                            name = entry.name,
                            whatItDoes = entry.packageName,
                            ecosystemWarning = s.str("debloat_custom_badge")
                        )
                    } else s.debloat(entry)
                    val accent = when {
                        entry.isCustom -> ObsidianColors.CyanNeon
                        entry.tier == DebloatTier.SAFE -> ObsidianColors.EmeraldCool
                        entry.tier == DebloatTier.CAUTION_ECOSYSTEM -> ObsidianColors.AmberWarn
                        else -> ObsidianColors.CoralDanger
                    }
                    val fallbackIcon = when {
                        entry.isCustom -> Icons.Rounded.Apps
                        entry.tier == DebloatTier.SAFE -> Icons.Rounded.Extension
                        entry.tier == DebloatTier.CAUTION_ECOSYSTEM -> Icons.Rounded.DevicesOther
                        else -> Icons.Rounded.Shield
                    }
                    val isChecked = entry.packageName in state.selectedDebloatPackages

                    ObsidianGlassCard(
                        modifier = Modifier
                            .animateItem()
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                enabled = connected && !state.isBusy,
                                onClick = {
                                    if (state.isDebloatSelectionMode) {
                                        onToggleSelectPackage(entry.packageName)
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (state.isDebloatSelectionMode) {
                                        onToggleSelectPackage(entry.packageName)
                                    } else {
                                        onStartSelectionWith(entry.packageName)
                                    }
                                }
                            ),
                        accentBorder = if (state.isDebloatSelectionMode && isChecked) {
                            accent.copy(alpha = 0.9f)
                        } else accent.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.isDebloatSelectionMode) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { onToggleSelectPackage(entry.packageName) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = accent,
                                        uncheckedColor = accent.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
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
                                if (!entry.isCustom && entry.tier == DebloatTier.CAUTION_ECOSYSTEM && selectedFilter != "TRASH") {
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
                                        howToRevert = if (!entry.isCustom && entry.tier == DebloatTier.PROTECTED_LOCKED)
                                            s.str("debloat_info_revert_locked")
                                        else
                                            s.str("debloat_info_revert")
                                    )
                                )
                            })
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            when {
                                selectedFilter == "TRASH" -> {
                                    if (entry.isCustom) {
                                        StatusPill(tr("debloat_custom_badge"), ObsidianColors.CyanNeon, Icons.Rounded.Apps)
                                    } else if (entry.isSuspended) {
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

                            if (!state.isDebloatSelectionMode) {
                                when {
                                    entry.tier == DebloatTier.PROTECTED_LOCKED && entry.isInstalled && !entry.isSuspended -> {
                                        OutlinedButton(
                                            onClick = {
                                                protectedRiskAccepted = false
                                                pendingProtectedEntry = entry
                                            },
                                            enabled = connected && !state.isBusy,
                                            border = BorderStroke(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.7f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = ObsidianColors.CoralDanger.copy(alpha = 0.12f),
                                                contentColor = ObsidianColors.CoralDanger
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .tactilePressScale(enabled = connected && !state.isBusy)
                                                .height(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                tr("debloat_btn_remove_risk"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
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

        // Animated contextual batch bar (activated via long-press; auto-exits when count hits 0 or Back pressed)
        AnimatedVisibility(
            visible = state.isDebloatSelectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
        ) {
            val isTrash = selectedFilter == "TRASH"
            val barAccent = if (isTrash) ObsidianColors.CyanNeon else ObsidianColors.EmeraldCool
            Surface(
                color = ObsidianColors.BgElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, barAccent.copy(alpha = 0.6f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onExitSelectionMode,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = tr("cancel"),
                            tint = ObsidianColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("debloat_selected_count", selectedInFiltered.size),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (allFilteredSelected) tr("debloat_select_none") else tr("debloat_select_all"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = barAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    if (allFilteredSelected) onClearSelection()
                                    else onSelectAllPackages(filtered.map { it.packageName })
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                    Button(
                        onClick = {
                            if (isTrash) {
                                onBatchRestore(selectedInFiltered.map { it.packageName })
                            } else {
                                if (selectedInFiltered.any { it.tier == DebloatTier.PROTECTED_LOCKED }) {
                                    batchProtectedAccepted = false
                                    pendingBatchProtected = selectedInFiltered
                                } else {
                                    onBatchRemove(selectedInFiltered, false)
                                }
                            }
                        },
                        enabled = connected && !state.isBusy && selectedInFiltered.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = barAccent.copy(alpha = 0.25f),
                            contentColor = barAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            if (isTrash) Icons.Rounded.Restore else Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isTrash) {
                                tr("debloat_batch_restore_btn", selectedInFiltered.size)
                            } else {
                                tr("debloat_batch_remove_btn", selectedInFiltered.size)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportSourceOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LeadingIconBadge(icon = icon, accent = accent, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ObsidianColors.TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ObsidianColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ToolbarChipButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    active: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (active) accent.copy(alpha = 0.18f) else ObsidianColors.SurfaceGlassStrong
    val border = if (active) accent.copy(alpha = 0.65f) else ObsidianColors.BorderSubtle.copy(alpha = 0.55f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) accent else ObsidianColors.TextMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) accent else ObsidianColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebloatImportPreviewDialog(
    preview: DebloatImportPreview,
    busy: Boolean,
    onSetMode: (DebloatImportMode) -> Unit,
    onToggleCandidate: (String) -> Unit,
    onDeselectDangerous: () -> Unit,
    onApplyClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var showInactiveExpanded by remember { mutableStateOf(false) }

    val displayTitle = preview.presetName.ifBlank { preview.sourceLabel }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianColors.BgElevated,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = displayTitle,
                        fontWeight = FontWeight.ExtraBold,
                        color = ObsidianColors.TextPrimary,
                        fontSize = 16.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (preview.presetFormatLabel.isNotBlank()) {
                        StatusPill(
                            label = preview.presetFormatLabel,
                            accent = ObsidianColors.CyanNeon,
                            icon = Icons.Rounded.DataObject
                        )
                    }
                }
                if (preview.presetDescription.isNotBlank()) {
                    Text(
                        text = preview.presetDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                // Mode switcher if there are already-uninstalled apps that can be restored
                if (preview.restoreCandidates.isNotEmpty() && (preview.safeCandidates.isNotEmpty() || preview.riskyCandidates.isNotEmpty())) {
                    ObsidianSegmentedBar(
                        options = listOf(
                            SegmentOption("REMOVE", tr("debloat_import_mode_remove"), Icons.Rounded.DeleteSweep, ObsidianColors.EmeraldCool, preview.safeCandidates.size + preview.riskyCandidates.size),
                            SegmentOption("RESTORE", tr("debloat_import_mode_restore"), Icons.Rounded.Restore, ObsidianColors.CyanNeon, preview.restoreCandidates.size)
                        ),
                        selected = preview.mode.name,
                        compact = true,
                        onSelect = { sel ->
                            onSetMode(if (sel == "RESTORE") DebloatImportMode.RESTORE else DebloatImportMode.REMOVE)
                        }
                    )
                }

                // Breakdown summary pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (preview.mode == DebloatImportMode.REMOVE) {
                        StatusPill(
                            label = tr("debloat_summary_ready", preview.safeCandidates.size),
                            accent = ObsidianColors.EmeraldCool,
                            icon = Icons.Rounded.CheckCircle
                        )
                        if (preview.riskyCandidates.isNotEmpty()) {
                            StatusPill(
                                label = tr("debloat_summary_risky", preview.riskyCandidates.size),
                                accent = ObsidianColors.CoralDanger,
                                icon = Icons.Rounded.Shield
                            )
                        }
                        if (preview.inactiveCandidates.isNotEmpty()) {
                            StatusPill(
                                label = tr("debloat_summary_inactive", preview.inactiveCandidates.size),
                                accent = ObsidianColors.TextMuted,
                                icon = Icons.Rounded.RemoveCircleOutline
                            )
                        }
                    } else {
                        StatusPill(
                            label = tr("debloat_batch_restore_btn", preview.restoreCandidates.size),
                            accent = ObsidianColors.CyanNeon,
                            icon = Icons.Rounded.Restore
                        )
                    }
                }

                if (preview.selfExcluded) {
                    Text(
                        tr("debloat_import_self_excluded"),
                        fontSize = 11.sp,
                        color = ObsidianColors.CyanNeon
                    )
                }

                // Scrollable 3-section list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (preview.mode == DebloatImportMode.REMOVE) {
                        // Section 1: Ready to uninstall (safe & installed, checked by default)
                        if (preview.safeCandidates.isNotEmpty()) {
                            item(key = "hdr_safe") {
                                SectionMiniHeader(
                                    label = tr("debloat_sec_ready", preview.safeCandidates.size),
                                    accent = ObsidianColors.EmeraldCool,
                                    icon = Icons.Rounded.CheckCircle
                                )
                            }
                            items(preview.safeCandidates, key = { "safe:${it.packageName}" }) { cand ->
                                ImportCandidateRow(
                                    candidate = cand,
                                    reasonLabel = "",
                                    impactText = resolveImportImpactText(cand, s),
                                    customLabel = s.str("debloat_custom_badge"),
                                    onToggle = { onToggleCandidate(cand.packageName) }
                                )
                            }
                        }

                        // Section 2: Blocked / Risky (Anti-Bootloop Shield, unchecked by default)
                        if (preview.riskyCandidates.isNotEmpty()) {
                            item(key = "hdr_risky") {
                                Column(
                                    modifier = Modifier.padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = ObsidianColors.CoralDanger.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, ObsidianColors.CoralDanger.copy(alpha = 0.75f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Rounded.WarningAmber,
                                                    contentDescription = null,
                                                    tint = ObsidianColors.CoralDanger,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    tr("debloat_import_danger_banner", preview.riskyCandidates.size),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ObsidianColors.CoralDanger
                                                )
                                            }
                                            if (preview.selectedRisky.isNotEmpty()) {
                                                OutlinedButton(
                                                    onClick = onDeselectDangerous,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    border = BorderStroke(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.8f)),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        containerColor = ObsidianColors.BgDeep.copy(alpha = 0.5f),
                                                        contentColor = ObsidianColors.CoralDanger
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    shape = RoundedCornerShape(9.dp)
                                                ) {
                                                    Icon(Icons.Rounded.RemoveModerator, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        tr("debloat_import_deselect_danger", preview.selectedRisky.size),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    SectionMiniHeader(
                                        label = tr("debloat_sec_risky", preview.riskyCandidates.size),
                                        accent = ObsidianColors.CoralDanger,
                                        icon = Icons.Rounded.Shield
                                    )
                                }
                            }
                            items(preview.riskyCandidates, key = { "risky:${it.packageName}" }) { cand ->
                                ImportCandidateRow(
                                    candidate = cand,
                                    reasonLabel = s.str(cand.dangerReasonKey),
                                    impactText = resolveImportImpactText(cand, s),
                                    customLabel = s.str("debloat_custom_badge"),
                                    onToggle = { onToggleCandidate(cand.packageName) }
                                )
                            }
                        }

                        // Section 3: Collapsible — Already uninstalled or not present (disabled, omitted from batch)
                        if (preview.inactiveCandidates.isNotEmpty()) {
                            item(key = "hdr_inactive") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianColors.BgDeep.copy(alpha = 0.5f))
                                        .border(1.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                        .clickable { showInactiveExpanded = !showInactiveExpanded }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = null,
                                        tint = ObsidianColors.TextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = tr("debloat_sec_inactive", preview.inactiveCandidates.size),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ObsidianColors.TextMuted,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (showInactiveExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = ObsidianColors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (showInactiveExpanded) {
                                items(preview.inactiveCandidates, key = { "inact:${it.packageName}" }) { item ->
                                    InactiveCandidateRow(
                                        item = item,
                                        statusLabel = if (item.status == DebloatInactiveStatus.ALREADY_UNINSTALLED) {
                                            s.str("debloat_status_already_uninstalled")
                                        } else {
                                            s.str("debloat_status_not_present")
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        items(preview.restoreCandidates, key = { "rest:${it.packageName}" }) { cand ->
                            ImportCandidateRow(
                                candidate = cand,
                                reasonLabel = "",
                                customLabel = s.str("debloat_custom_badge"),
                                onToggle = { onToggleCandidate(cand.packageName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val confirmColor = when {
                preview.mode == DebloatImportMode.RESTORE -> ObsidianColors.CyanNeon
                preview.selectedRisky.isNotEmpty() -> ObsidianColors.CoralDanger
                else -> ObsidianColors.EmeraldCool
            }
            Button(
                onClick = onApplyClick,
                enabled = !busy && preview.selectedCount > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = confirmColor,
                    contentColor = if (confirmColor == ObsidianColors.CoralDanger) Color.White else ObsidianColors.BgDeep
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (preview.mode == DebloatImportMode.RESTORE) {
                        tr("debloat_batch_restore_btn", preview.selectedCount)
                    } else {
                        tr("debloat_import_apply_btn", preview.selectedCount)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("cancel"), color = ObsidianColors.TextPrimary)
            }
        }
    )
}

@Composable
private fun SectionMiniHeader(
    label: String,
    accent: Color,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun InactiveCandidateRow(
    item: DebloatInactiveCandidate,
    statusLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.58f)
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianColors.BgDeep.copy(alpha = 0.35f))
            .border(1.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Block,
            contentDescription = null,
            tint = ObsidianColors.TextMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ObsidianColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.packageName,
                fontSize = 10.sp,
                color = ObsidianColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = statusLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = ObsidianColors.TextMuted,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(ObsidianColors.BorderSubtle.copy(alpha = 0.25f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun resolveImportImpactText(
    candidate: DebloatImportCandidate,
    s: com.megabyte11.hypersuck.core.i18n.AppStrings
): String {
    val catalogEntry = DebloatCatalog.findEntry(candidate.packageName)
    return if (candidate.isDangerous) {
        val catWarn = catalogEntry?.let { s.debloat(it).ecosystemWarning }.orEmpty()
        if (catWarn.isNotBlank()) catWarn
        else if (candidate.impactDetailKey.isNotBlank()) s.str(candidate.impactDetailKey)
        else ""
    } else {
        if (catalogEntry != null && catalogEntry.tier == DebloatTier.CAUTION_ECOSYSTEM) {
            s.debloat(catalogEntry).ecosystemWarning
        } else ""
    }
}

@Composable
private fun ImportCandidateRow(
    candidate: DebloatImportCandidate,
    reasonLabel: String,
    impactText: String = "",
    customLabel: String,
    onToggle: () -> Unit
) {
    val bg = if (candidate.isDangerous) {
        ObsidianColors.CoralDanger.copy(alpha = 0.14f)
    } else {
        ObsidianColors.BgDeep.copy(alpha = 0.55f)
    }
    val border = if (candidate.isDangerous) {
        ObsidianColors.CoralDanger.copy(alpha = 0.65f)
    } else {
        ObsidianColors.BorderSubtle.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = candidate.selected,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = if (candidate.isDangerous) ObsidianColors.CoralDanger else ObsidianColors.EmeraldCool,
                uncheckedColor = if (candidate.isDangerous) ObsidianColors.CoralDanger else ObsidianColors.TextMuted
            ),
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = candidate.displayName,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (candidate.isDangerous) ObsidianColors.CoralDanger else ObsidianColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = candidate.packageName,
                fontSize = 10.5.sp,
                color = ObsidianColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (candidate.isDangerous && reasonLabel.isNotBlank()) {
                Text(
                    text = reasonLabel,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ObsidianColors.CoralDanger,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (candidate.isDangerous && impactText.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianColors.BgDeep.copy(alpha = 0.52f))
                        .border(0.7.dp, ObsidianColors.CoralDanger.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = impactText,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        color = ObsidianColors.TextPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (!candidate.isDangerous && impactText.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = impactText,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = ObsidianColors.AmberWarn,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (candidate.isCustom && !candidate.isDangerous) {
                Text(
                    text = customLabel,
                    fontSize = 10.sp,
                    color = ObsidianColors.CyanNeon
                )
            }
        }
    }
}

@Composable
private fun RedDangerConfirmDialog(
    title: String,
    intro: String,
    dangerousPackages: List<String>,
    riskNote: String,
    checkboxLabel: String,
    confirmLabel: String,
    accepted: Boolean,
    busy: Boolean,
    onToggleAccepted: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianColors.BgElevated,
        titleContentColor = ObsidianColors.CoralDanger,
        icon = {
            OptionalMascotSlot(
                variant = MascotVariant.WARNING,
                slotLabel = title,
                size = 76.dp,
                accent = ObsidianColors.CoralDanger
            )
        },
        title = {
            Text(title, fontWeight = FontWeight.ExtraBold, color = ObsidianColors.CoralDanger)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(intro, style = MaterialTheme.typography.bodySmall, color = ObsidianColors.TextPrimary)
                Surface(
                    color = ObsidianColors.CoralDanger.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        dangerousPackages.forEach { pkg ->
                            Text(
                                text = "• $pkg",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianColors.CoralDanger,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(riskNote, style = MaterialTheme.typography.bodySmall, color = ObsidianColors.TextMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleAccepted(!accepted) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = accepted,
                        onCheckedChange = onToggleAccepted,
                        colors = CheckboxDefaults.colors(
                            checkedColor = ObsidianColors.CoralDanger,
                            uncheckedColor = ObsidianColors.CoralDanger
                        )
                    )
                    Text(
                        checkboxLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = accepted && !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianColors.CoralDanger,
                    contentColor = Color.White
                )
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("cancel"), color = ObsidianColors.TextPrimary)
            }
        }
    )
}

private data class QuadInfo(
    val icon: ImageVector,
    val title: String,
    val detail: String,
    val color: Color
)
