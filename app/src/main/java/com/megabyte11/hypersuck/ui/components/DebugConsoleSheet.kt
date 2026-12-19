package com.megabyte11.hypersuck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.debug.LogLevel
import com.megabyte11.hypersuck.core.i18n.LocalStrings
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.ui.theme.ObsidianColors

/**
 * 3-tap Diagnostics & Persistent Audit Log Console with 1-tap .txt export to Downloads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugConsoleSheet(
    diagnosticsLine: String,
    onRunSelfTest: () -> Unit,
    onForceDirectEngine: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val entries by DebugLogger.entries.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var exportIsError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianColors.BgElevated,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 640.dp)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = ObsidianColors.CyanNeon)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("dbg_title"), style = MaterialTheme.typography.titleMedium, color = ObsidianColors.CyanNeon)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("close"), tint = ObsidianColors.TextSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianColors.BgDeep)
                    .border(1.dp, ObsidianColors.BorderSubtle, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = diagnosticsLine,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = ObsidianColors.EmeraldCool
                )
            }

            Spacer(Modifier.height(10.dp))

            // Primary Row: Export .txt to Downloads + Copy to Clipboard (50/50 symmetrical)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        DebugLogger.exportToDownloads(context, diagnosticsLine)
                            .onSuccess { path ->
                                exportIsError = false
                                exportStatus = s.str("dbg_saved_in", path)
                            }
                            .onFailure { err ->
                                exportIsError = true
                                exportStatus = s.str("dbg_export_err", err.message.orEmpty())
                            }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianColors.EmeraldCool.copy(alpha = 0.22f),
                        contentColor = ObsidianColors.EmeraldCool
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("dbg_export_btn"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString("$diagnosticsLine\n\n${DebugLogger.exportAllText()}"))
                        copiedNotice = true
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = ObsidianColors.CyanNeon)
                    Spacer(Modifier.width(6.dp))
                    Text(if (copiedNotice) tr("dbg_copied") else tr("dbg_copy_btn"), fontSize = 12.sp, color = ObsidianColors.CyanNeon)
                }
            }

            // Export status notice
            exportStatus?.let { msg ->
                Spacer(Modifier.height(8.dp))
                val noticeColor = if (exportIsError) ObsidianColors.CoralDanger else ObsidianColors.EmeraldCool
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(noticeColor.copy(alpha = 0.14f))
                        .border(1.dp, noticeColor.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (exportIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = noticeColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = msg,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = noticeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Secondary Tools Row (3 equal symmetrical buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onForceDirectEngine,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, ObsidianColors.CyanNeon.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text(tr("dbg_force_direct"), fontSize = 11.sp, color = ObsidianColors.CyanNeon, maxLines = 1) }

                OutlinedButton(
                    onClick = onRunSelfTest,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, ObsidianColors.VioletCyber.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text(tr("dbg_test_id"), fontSize = 11.sp, color = ObsidianColors.VioletCyber, maxLines = 1) }

                OutlinedButton(
                    onClick = {
                        DebugLogger.clear()
                        exportStatus = null
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, ObsidianColors.CoralDanger.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text(tr("dbg_clear"), fontSize = 11.sp, color = ObsidianColors.CoralDanger, maxLines = 1) }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianColors.BgDeep)
                    .border(1.dp, ObsidianColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(entries.reversed()) { entry ->
                    val color = when (entry.level) {
                        LogLevel.OK -> ObsidianColors.EmeraldCool
                        LogLevel.WARN -> ObsidianColors.AmberWarn
                        LogLevel.ERROR -> ObsidianColors.CoralDanger
                        LogLevel.CMD -> ObsidianColors.CyanNeon
                        LogLevel.INFO -> ObsidianColors.TextSecondary
                    }
                    Text(
                        text = entry.formatLine(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (entry.level == LogLevel.ERROR) FontWeight.Bold else FontWeight.Normal,
                        color = color
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
