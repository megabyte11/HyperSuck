package com.megabyte11.hypersuck.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.megabyte11.hypersuck.R
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.domain.model.ApkInstallOptions
import com.megabyte11.hypersuck.domain.model.ApkInstallResult
import com.megabyte11.hypersuck.domain.model.ApkSelectionInfo
import com.megabyte11.hypersuck.domain.model.MaterialYouState
import com.megabyte11.hypersuck.domain.model.MaterialYouStyle
import com.megabyte11.hypersuck.ui.theme.ObsidianColors

private val MATERIAL_YOU_PRESETS = listOf(
    "00E5FF", "2979FF", "9C4DFF", "00E676", "FFB300", "FF5252",
    "FF4081", "536DFE", "1DE9B6", "FF6E40", "607D8B", "B0BEC5"
)

private fun parseHexColorSafe(hex: String, fallback: Color = ObsidianColors.CyanNeon): Color {
    val clean = hex.trim().removePrefix("#").uppercase()
    if (clean.length != 6) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor("#$clean"))
    }.getOrDefault(fallback)
}

private fun colorToHex6(r: Float, g: Float, b: Float): String {
    val ri = r.toInt().coerceIn(0, 255)
    val gi = g.toInt().coerceIn(0, 255)
    val bi = b.toInt().coerceIn(0, 255)
    return "%02X%02X%02X".format(ri, gi, bi)
}

private fun formatFileSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "--"
    val mb = bytes / (1024f * 1024f)
    return if (mb >= 1f) "${"%.2f".format(mb)} MB" else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}

private fun styleLabelKey(style: MaterialYouStyle): String = when (style) {
    MaterialYouStyle.TONAL_SPOT -> "myou_style_tonal_spot"
    MaterialYouStyle.VIBRANT -> "myou_style_vibrant"
    MaterialYouStyle.EXPRESSIVE -> "myou_style_expressive"
    MaterialYouStyle.SPRITZ -> "myou_style_spritz"
    MaterialYouStyle.RAINBOW -> "myou_style_rainbow"
    MaterialYouStyle.FRUIT_SALAD -> "myou_style_fruit_salad"
    MaterialYouStyle.MONOCHROMATIC -> "myou_style_monochromatic"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApkInstallerSheet(
    selection: ApkSelectionInfo?,
    lastResult: ApkInstallResult?,
    usbInstallEnabled: Boolean?,
    isCheckingUsbInstall: Boolean,
    connected: Boolean,
    isBusy: Boolean,
    onRecheckUsbInstall: () -> Unit,
    onPickUri: (Uri) -> Unit,
    onInstallConfirmed: (ApkInstallOptions) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bypassLowTarget by remember { mutableStateOf(Build.VERSION.SDK_INT >= 34) }
    var reinstall by remember { mutableStateOf(true) }
    var allowDowngrade by remember { mutableStateOf(false) }
    var grantPermissions by remember { mutableStateOf(false) }
    var abiOverride by remember { mutableStateOf("") }
    var showDisclaimer by remember { mutableStateOf(false) }
    var acceptedRisk by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRecheckUsbInstall()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openUsbInstallSettings: () -> Unit = {
        val deepLinkIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(":settings:fragment_args_key", "adb_install")
            putExtra(
                ":settings:show_fragment_args",
                Bundle().apply { putString(":settings:fragment_args_key", "adb_install") }
            )
        }
        val openedDeep = runCatching { context.startActivity(deepLinkIntent); true }.getOrDefault(false)
        if (!openedDeep) {
            val openedDev = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
            if (!openedDev) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickUri(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianColors.BgElevated,
        dragHandle = { BottomSheetDefaults.DragHandle(color = ObsidianColors.BorderSubtle) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LeadingIconBadge(
                    icon = Icons.Rounded.InstallMobile,
                    accent = ObsidianColors.AmberWarn,
                    size = 42.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("apk_inst_title"),
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianColors.TextPrimary
                    )
                    Text(
                        text = tr("apk_inst_sub"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary
                    )
                }
            }

            if (connected && usbInstallEnabled == null && isCheckingUsbInstall) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = ObsidianColors.AmberWarn,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = tr("apk_usb_checking"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary
                    )
                }
            } else if (connected && usbInstallEnabled == false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianColors.BgDeep.copy(alpha = 0.78f))
                        .border(1.dp, ObsidianColors.AmberWarn.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MascotSlot(
                        drawableRes = R.drawable.mascot_shizuku_idle,
                        slotLabel = tr("apk_usb_mascot_label"),
                        size = 96.dp,
                        accent = ObsidianColors.AmberWarn
                    )
                    Text(
                        text = tr("apk_usb_off_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianColors.AmberWarn,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = tr("apk_usb_off_body"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = tr("apk_usb_off_auto_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = ObsidianColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.tactilePressScale().weight(1f),
                            border = BorderStroke(1.dp, ObsidianColors.BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.TextSecondary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(tr("cancel"), maxLines = 1)
                        }
                        Button(
                            onClick = openUsbInstallSettings,
                            modifier = Modifier.tactilePressScale().weight(1.45f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianColors.AmberWarn,
                                contentColor = ObsidianColors.BgDeep
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("apk_usb_open_settings_btn"), fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            } else {

            // File selection card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianColors.BgDeep.copy(alpha = 0.72f))
                    .border(1.dp, ObsidianColors.AmberWarn.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selection == null) {
                    Text(
                        text = tr("apk_inst_empty_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextSecondary
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (selection.isSplitArchive) Icons.Rounded.FolderZip else Icons.Rounded.Android,
                            contentDescription = null,
                            tint = if (selection.isSplitArchive) ObsidianColors.CyanNeon else ObsidianColors.EmeraldCool,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selection.displayName,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ObsidianColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selection.isSplitArchive) {
                                    tr("apk_inst_split_meta", formatFileSizeMb(selection.sizeBytes), selection.splitApkCount)
                                } else {
                                    tr("apk_inst_single_meta", formatFileSizeMb(selection.sizeBytes))
                                },
                                fontSize = 11.sp,
                                color = ObsidianColors.TextSecondary
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { pickerLauncher.launch(arrayOf("*/*")) },
                    enabled = !isBusy,
                    modifier = Modifier.tactilePressScale(enabled = !isBusy).fillMaxWidth(),
                    border = BorderStroke(1.dp, ObsidianColors.AmberWarn.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.AmberWarn),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr(if (selection == null) "apk_inst_pick_btn" else "apk_inst_change_btn"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Options section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianColors.BgDeep.copy(alpha = 0.58f))
                    .border(0.8.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ApkOptionToggleRow(
                    title = tr("apk_inst_opt_bypass_sdk"),
                    subtitle = if (Build.VERSION.SDK_INT >= 34) {
                        tr("apk_inst_opt_bypass_sdk_sub")
                    } else {
                        tr("apk_inst_opt_bypass_sdk_na")
                    },
                    checked = bypassLowTarget && Build.VERSION.SDK_INT >= 34,
                    enabled = Build.VERSION.SDK_INT >= 34 && !isBusy,
                    onCheckedChange = { bypassLowTarget = it }
                )
                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.25f))
                ApkOptionToggleRow(
                    title = tr("apk_inst_opt_reinstall"),
                    subtitle = tr("apk_inst_opt_reinstall_sub"),
                    checked = reinstall,
                    enabled = !isBusy,
                    onCheckedChange = { reinstall = it }
                )
                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.25f))
                ApkOptionToggleRow(
                    title = tr("apk_inst_opt_downgrade"),
                    subtitle = tr("apk_inst_opt_downgrade_sub"),
                    checked = allowDowngrade,
                    enabled = !isBusy,
                    onCheckedChange = { allowDowngrade = it }
                )
                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.25f))
                ApkOptionToggleRow(
                    title = tr("apk_inst_opt_grant"),
                    subtitle = tr("apk_inst_opt_grant_sub"),
                    checked = grantPermissions,
                    enabled = !isBusy,
                    onCheckedChange = { grantPermissions = it }
                )
                HorizontalDivider(color = ObsidianColors.BorderSubtle.copy(alpha = 0.25f))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("apk_inst_opt_abi"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ObsidianColors.TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                ObsidianSegmentedBar(
                    options = listOf(
                        SegmentOption("", tr("apk_inst_abi_auto"), Icons.Rounded.AutoAwesome, ObsidianColors.CyanNeon),
                        SegmentOption("arm64-v8a", "arm64", Icons.Rounded.Memory, ObsidianColors.EmeraldCool),
                        SegmentOption("armeabi-v7a", "arm32", Icons.Rounded.Memory, ObsidianColors.AmberWarn)
                    ),
                    selected = abiOverride,
                    enabled = !isBusy,
                    compact = true,
                    onSelect = { abiOverride = it }
                )
                Spacer(Modifier.height(4.dp))
            }

            // Last install result (verbatim pm output on failure!)
            lastResult?.let { res ->
                val accent = if (res.success) ObsidianColors.EmeraldCool else ObsidianColors.CoralDanger
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (res.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(if (res.success) "apk_inst_res_ok" else "apk_inst_res_fail", res.fileName),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    if (res.rawOutput.isNotBlank()) {
                        Text(
                            text = res.rawOutput,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = ObsidianColors.TextPrimary,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Actions
            val canInstall = connected && !isBusy && selection != null &&
                (!selection.isSplitArchive || selection.splitApkCount > 0)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(tr("close"), maxLines = 1)
                }
                Button(
                    onClick = {
                        acceptedRisk = false
                        showDisclaimer = true
                    },
                    enabled = canInstall,
                    modifier = Modifier.tactilePressScale(enabled = canInstall).weight(1.7f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianColors.AmberWarn,
                        contentColor = ObsidianColors.BgDeep
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("apk_inst_go_btn"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            }
        }
    }

    if (showDisclaimer) {
        AlertDialog(
            onDismissRequest = { showDisclaimer = false },
            containerColor = ObsidianColors.BgElevated,
            icon = {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = ObsidianColors.CoralDanger,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = tr("apk_disc_title"),
                    color = ObsidianColors.CoralDanger,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("apk_disc_b1"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextPrimary
                    )
                    Text(
                        text = tr("apk_disc_b2"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr("apk_disc_b3"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.AmberWarn
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianColors.CoralDanger.copy(alpha = 0.1f))
                            .border(0.8.dp, ObsidianColors.CoralDanger.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { acceptedRisk = !acceptedRisk }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = acceptedRisk,
                            onCheckedChange = { acceptedRisk = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ObsidianColors.CoralDanger,
                                uncheckedColor = ObsidianColors.TextSecondary
                            )
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("apk_disc_check"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianColors.TextPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisclaimer = false
                        onInstallConfirmed(
                            ApkInstallOptions(
                                bypassLowTargetSdk = bypassLowTarget && Build.VERSION.SDK_INT >= 34,
                                reinstall = reinstall,
                                allowDowngrade = allowDowngrade,
                                grantAllPermissions = grantPermissions,
                                abiOverride = abiOverride
                            )
                        )
                    },
                    enabled = acceptedRisk,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianColors.CoralDanger,
                        contentColor = ObsidianColors.TextPrimary
                    )
                ) {
                    Text(tr("apk_disc_confirm_btn"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisclaimer = false }) {
                    Text(tr("cancel"), color = ObsidianColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ApkOptionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) ObsidianColors.TextPrimary else ObsidianColors.TextMuted
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = ObsidianColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianColors.BgDeep,
                checkedTrackColor = ObsidianColors.AmberWarn
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MaterialYouSheet(
    current: MaterialYouState,
    connected: Boolean,
    isBusy: Boolean,
    onApply: (String, MaterialYouStyle) -> Unit,
    onRestoreSystem: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hexInput by remember(current.seedHex) { mutableStateOf(current.seedHex.uppercase()) }
    var selectedStyle by remember(current.style) { mutableStateOf(current.style) }

    val validHex = remember(hexInput) {
        val clean = hexInput.trim().removePrefix("#").uppercase()
        if (Regex("^[0-9A-F]{6}$").matches(clean)) clean else null
    }
    val previewColor by animateColorAsState(
        targetValue = parseHexColorSafe(validHex ?: current.seedHex),
        label = "myouPreview"
    )
    val rgb = remember(validHex) {
        val c = parseHexColorSafe(validHex ?: "00E5FF")
        Triple(c.red * 255f, c.green * 255f, c.blue * 255f)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianColors.BgElevated,
        dragHandle = { BottomSheetDefaults.DragHandle(color = ObsidianColors.BorderSubtle) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LeadingIconBadge(
                    icon = Icons.Rounded.Palette,
                    accent = previewColor,
                    size = 42.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("myou_title"),
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianColors.TextPrimary
                    )
                    Text(
                        text = if (current.isCustomPreset) {
                            tr("myou_status_custom", current.seedHex, tr(styleLabelKey(current.style)))
                        } else {
                            tr("myou_status_dynamic")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (current.isCustomPreset) previewColor else ObsidianColors.TextSecondary
                    )
                }
            }

            // Live preview bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(previewColor.copy(alpha = 0.14f))
                    .border(1.dp, previewColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(previewColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "#${validHex ?: current.seedHex} · ${tr(styleLabelKey(selectedStyle))}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianColors.TextPrimary,
                        fontFamily = FontFamily.Monospace
                    )
                }
                StatusPill(
                    label = tr(if (current.isCustomPreset) "myou_badge_preset" else "myou_badge_auto"),
                    accent = previewColor
                )
            }

            // 12 curated presets (2 rows of 6)
            Text(
                text = tr("myou_presets_label"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ObsidianColors.TextSecondary
            )
            MATERIAL_YOU_PRESETS.chunked(6).forEach { rowHexes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    rowHexes.forEach { preset ->
                        val c = parseHexColorSafe(preset)
                        val isSelected = validHex.equals(preset, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else ObsidianColors.BorderSubtle.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                                .padding(if (isSelected) 4.dp else 2.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { hexInput = preset },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = ObsidianColors.BgDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Custom HEX input + quick RGB sliders
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val filtered = raw.uppercase().removePrefix("#").filter { it in "0123456789ABCDEF" }.take(6)
                    hexInput = filtered
                },
                label = { Text(tr("myou_hex_label")) },
                prefix = { Text("#", fontFamily = FontFamily.Monospace, color = previewColor) },
                trailingIcon = {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(previewColor)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                },
                singleLine = true,
                isError = validHex == null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RgbMiniSlider("R", rgb.first, Color(0xFFFF5252)) { newR ->
                    hexInput = colorToHex6(newR, rgb.second, rgb.third)
                }
                RgbMiniSlider("G", rgb.second, Color(0xFF00E676)) { newG ->
                    hexInput = colorToHex6(rgb.first, newG, rgb.third)
                }
                RgbMiniSlider("B", rgb.third, Color(0xFF448AFF)) { newB ->
                    hexInput = colorToHex6(rgb.first, rgb.second, newB)
                }
            }

            // 7 Verified HyperOS 4 styles
            Text(
                text = tr("myou_styles_label"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ObsidianColors.TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MaterialYouStyle.entries.forEach { st ->
                    val selected = st == selectedStyle
                    FilterChip(
                        selected = selected,
                        onClick = { selectedStyle = st },
                        label = {
                            Text(
                                text = tr(styleLabelKey(st)),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = previewColor.copy(alpha = 0.22f),
                            selectedLabelColor = previewColor
                        )
                    )
                }
            }

            // Note on instant overlay behavior
            Text(
                text = tr("myou_note"),
                style = MaterialTheme.typography.bodySmall,
                color = ObsidianColors.TextMuted,
                lineHeight = 16.sp
            )

            // Bottom buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRestoreSystem,
                    enabled = connected && !isBusy,
                    modifier = Modifier.tactilePressScale(enabled = connected && !isBusy).weight(1f),
                    border = BorderStroke(1.dp, ObsidianColors.BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianColors.TextSecondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("myou_restore_btn"), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = { validHex?.let { onApply(it, selectedStyle) } },
                    enabled = connected && !isBusy && validHex != null,
                    modifier = Modifier.tactilePressScale(enabled = connected && !isBusy && validHex != null).weight(1.1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = previewColor,
                        contentColor = ObsidianColors.BgDeep
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("myou_apply_btn"), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RgbMiniSlider(
    channel: String,
    value: Float,
    color: Color,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = channel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.width(16.dp)
        )
        Slider(
            value = value.coerceIn(0f, 255f),
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f).height(26.dp),
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = ObsidianColors.BorderSubtle.copy(alpha = 0.4f)
            )
        )
        Text(
            text = value.toInt().toString().padStart(3, ' '),
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            color = ObsidianColors.TextMuted,
            modifier = Modifier.width(28.dp)
        )
    }
}
