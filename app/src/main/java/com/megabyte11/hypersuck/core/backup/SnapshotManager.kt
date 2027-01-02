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
}
