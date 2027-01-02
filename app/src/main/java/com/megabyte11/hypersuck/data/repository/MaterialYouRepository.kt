package com.megabyte11.hypersuck.data.repository

import com.megabyte11.hypersuck.core.backup.SnapshotManager
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.model.MaterialYouState
import com.megabyte11.hypersuck.domain.model.MaterialYouStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Customizes Android Material You dynamic color palette via `secure.theme_customization_overlay_packages`
 * using Shizuku (`UID 2000`, zero root, immediate Fabricated Overlay update, 100% reversible).
 */
class MaterialYouRepository(
    private val shell: ShizukuShellClient,
    private val snapshotManager: SnapshotManager
) {
    companion object {
        private const val TAG = "MaterialYou"
        private const val SETTING_KEY = "theme_customization_overlay_packages"
        private const val KEY_COLOR_BOTH = "android.theme.customization.color_both"
        private const val KEY_COLOR_SOURCE = "android.theme.customization.color_source"
        private const val KEY_SYSTEM_PALETTE = "android.theme.customization.system_palette"
        private const val KEY_ACCENT_COLOR = "android.theme.customization.accent_color"
        private const val KEY_THEME_STYLE = "android.theme.customization.theme_style"
        private const val KEY_TIMESTAMP = "_applied_timestamp"
        private val HEX_REGEX = Regex("^[0-9A-F]{6}$")
    }

    suspend fun readCurrentState(): MaterialYouState = withContext(Dispatchers.IO) {
        val res = shell.exec("settings get secure $SETTING_KEY")
        val raw = res.stdout.trim().let { if (it == "null") "" else it }
        parseRawJson(raw)
    }

    suspend fun applyCustomColor(hex: String, style: MaterialYouStyle): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cleanHex = normalizeHex(hex)
            ?: return@withContext false to "Invalid hex color"

        val currentRes = shell.exec("settings get secure $SETTING_KEY")
        val currentRaw = currentRes.stdout.trim().let { if (it == "null" || it.isBlank()) null else it }
        snapshotManager.saveOriginalMaterialYouIfMissing(currentRaw)

        val payload = JSONObject().apply {
            put(KEY_COLOR_BOTH, "1")
            put(KEY_COLOR_SOURCE, "preset")
            put(KEY_SYSTEM_PALETTE, cleanHex)
            put(KEY_ACCENT_COLOR, cleanHex)
            put(KEY_THEME_STYLE, style.key)
            put(KEY_TIMESTAMP, System.currentTimeMillis())
        }.toString()

        val escaped = payload.replace("'", "'\\''")
        val putRes = shell.exec("settings put secure $SETTING_KEY '$escaped'")
        if (!putRes.isSuccess) {
            DebugLogger.error(TAG, "apply failed: ${putRes.combinedOutput}")
            return@withContext false to putRes.combinedOutput.ifBlank { "exit=${putRes.exitCode}" }
        }

        val verify = shell.exec("settings get secure $SETTING_KEY").stdout.trim()
        val ok = verify.contains(cleanHex, ignoreCase = true) && verify.contains(style.key, ignoreCase = true)
        if (ok) {
            DebugLogger.ok(TAG, "Aplicado #$cleanHex · ${style.key}")
        } else {
            DebugLogger.warn(TAG, "Verificación no coincidió: $verify")
        }
        ok to (if (ok) "#$cleanHex · ${style.key}" else verify)
    }

    suspend fun restoreSystemColor(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val (hasSaved, savedRaw) = snapshotManager.loadOriginalMaterialYou()
        val savedIsPreset = savedRaw?.contains("\"preset\"") == true

        val res = if (hasSaved && savedRaw.isNullOrBlank()) {
            shell.exec("settings delete secure $SETTING_KEY")
        } else if (hasSaved && !savedRaw.isNullOrBlank() && !savedIsPreset) {
            val escaped = savedRaw.replace("'", "'\\''")
            shell.exec("settings put secure $SETTING_KEY '$escaped'")
        } else {
            val fallbackDynamic = JSONObject().apply {
                put(KEY_COLOR_BOTH, "0")
                put(KEY_COLOR_SOURCE, "home_wallpaper")
                put(KEY_TIMESTAMP, System.currentTimeMillis())
            }.toString()
            val escaped = fallbackDynamic.replace("'", "'\\''")
            shell.exec("settings put secure $SETTING_KEY '$escaped'")
        }

        if (res.isSuccess) {
            DebugLogger.ok(TAG, "Restaurado color dinámico del sistema")
        } else {
            DebugLogger.error(TAG, "Error restaurando color: ${res.combinedOutput}")
        }
        res.isSuccess to res.combinedOutput
    }

    private fun parseRawJson(raw: String): MaterialYouState {
        if (raw.isBlank()) return MaterialYouState(rawJson = "")
        return runCatching {
            val obj = JSONObject(raw)
            val source = obj.optString(KEY_COLOR_SOURCE, "home_wallpaper").ifBlank { "home_wallpaper" }
            val seedRaw = obj.optString(KEY_SYSTEM_PALETTE, "")
                .ifBlank { obj.optString(KEY_ACCENT_COLOR, "") }
            val seed = normalizeHex(seedRaw) ?: "00E5FF"
            val style = MaterialYouStyle.fromKey(obj.optString(KEY_THEME_STYLE, null))
            MaterialYouState(
                isCustomPreset = source.equals("preset", ignoreCase = true) && normalizeHex(seedRaw) != null,
                seedHex = seed,
                style = style,
                colorSource = source,
                rawJson = raw
            )
        }.getOrDefault(MaterialYouState(rawJson = raw))
    }

    private fun normalizeHex(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removePrefix("#").uppercase()
        return if (HEX_REGEX.matches(cleaned)) cleaned else null
    }
}
