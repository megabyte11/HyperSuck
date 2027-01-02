package com.megabyte11.hypersuck.core.backup

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class BackupSnapshot(
    val createdAtIso: String,
    val deviceModel: String,
    val osVersion: String,
    val settingsValues: Map<String, String?> = emptyMap(),
    val deviceConfigValues: Map<String, String?> = emptyMap(),
    val propValues: Map<String, String?> = emptyMap()
)

class SnapshotManager(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val backupFile: File
        get() = File(context.filesDir, "hypersuck_original_snapshot.json")

    fun hasSnapshot(): Boolean = backupFile.exists()

    fun loadSnapshot(): BackupSnapshot? {
        if (!backupFile.exists()) return null
        return runCatching {
            json.decodeFromString<BackupSnapshot>(backupFile.readText())
        }.getOrNull()
    }

    fun saveSnapshot(snapshot: BackupSnapshot) {
        backupFile.writeText(json.encodeToString(snapshot))
    }

    private val customDebloatFile: File
        get() = File(context.filesDir, "hypersuck_custom_debloat.txt")

    fun saveIfMissing(snapshot: BackupSnapshot): Boolean {
        if (backupFile.exists()) return false
        saveSnapshot(snapshot)
        return true
    }

    fun loadCustomDebloatPackages(): Set<String> {
        if (!customDebloatFile.exists()) return emptySet()
        return runCatching {
            customDebloatFile.readLines()
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("#") }
                .toSet()
        }.getOrDefault(emptySet())
    }

    fun addCustomDebloatPackages(packages: Collection<String>) {
        if (packages.isEmpty()) return
        val merged = (loadCustomDebloatPackages() + packages.map { it.trim() }.filter { it.isNotBlank() }).sorted()
        runCatching { customDebloatFile.writeText(merged.joinToString("\n")) }
    }

    fun removeCustomDebloatPackages(packages: Collection<String>) {
        if (packages.isEmpty() || !customDebloatFile.exists()) return
        val toRemove = packages.map { it.trim() }.toSet()
        val remaining = loadCustomDebloatPackages().filterNot { it in toRemove }.sorted()
        runCatching {
            if (remaining.isEmpty()) customDebloatFile.delete()
            else customDebloatFile.writeText(remaining.joinToString("\n"))
        }
    }

    private val rebootPrefs by lazy {
        context.getSharedPreferences("hypersuck_reboot_prefs", Context.MODE_PRIVATE)
    }

    fun loadTrackedVolatileTweaks(): Set<String> =
        rebootPrefs.getStringSet("tracked_volatile_tweaks", emptySet())?.toSet() ?: emptySet()

    fun markVolatileTweaksEnabled(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val updated = loadTrackedVolatileTweaks().toMutableSet()
        updated.addAll(ids)
        rebootPrefs.edit().putStringSet("tracked_volatile_tweaks", updated).apply()
    }

    fun unmarkVolatileTweak(id: String) {
        val updated = loadTrackedVolatileTweaks().toMutableSet()
        if (updated.remove(id)) {
            rebootPrefs.edit().putStringSet("tracked_volatile_tweaks", updated).apply()
        }
    }

    fun clearTrackedVolatileTweaks() {
        rebootPrefs.edit().remove("tracked_volatile_tweaks").apply()
    }

    fun hasSeededVolatileTweaks(): Boolean =
        rebootPrefs.getBoolean("volatile_tweaks_seeded", false)

    fun markVolatileTweaksSeeded() {
        rebootPrefs.edit().putBoolean("volatile_tweaks_seeded", true).apply()
    }

    fun getLastBootId(): String? =
        rebootPrefs.getString("last_boot_id", null)

    fun saveLastBootId(bootId: String) {
        if (bootId.isBlank()) return
        rebootPrefs.edit().putString("last_boot_id", bootId).apply()
    }

    fun saveOriginalMaterialYouIfMissing(raw: String?) {
        if (rebootPrefs.getBoolean("material_you_orig_saved", false)) return
        rebootPrefs.edit()
            .putBoolean("material_you_orig_saved", true)
            .putString("material_you_orig_raw", raw)
            .apply()
    }

    fun loadOriginalMaterialYou(): Pair<Boolean, String?> {
        val hasSaved = rebootPrefs.getBoolean("material_you_orig_saved", false)
        val raw = if (hasSaved) rebootPrefs.getString("material_you_orig_raw", null) else null
        return hasSaved to raw
    }
}
