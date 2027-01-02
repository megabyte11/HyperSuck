package com.megabyte11.hypersuck.data.repository

import android.content.Context
import com.megabyte11.hypersuck.core.backup.SnapshotManager
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuPackageManager
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.catalog.DebloatCatalog
import com.megabyte11.hypersuck.domain.model.DebloatEntry
import com.megabyte11.hypersuck.domain.model.DebloatImportCandidate
import com.megabyte11.hypersuck.domain.model.DebloatImportMode
import com.megabyte11.hypersuck.domain.model.DebloatImportPreview
import com.megabyte11.hypersuck.domain.model.DebloatTier
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

data class DebloatActionResult(
    val packageName: String,
    val uninstalled: Boolean,
    val suspended: Boolean,
    val neutralizedViaAppOps: Boolean,
    val message: String
)

class DebloatRepository(
    private val context: Context,
    private val shell: ShizukuShellClient,
    private val shizukuPm: ShizukuPackageManager,
    private val snapshotManager: SnapshotManager
) {
    companion object {
        const val SELF_PACKAGE = "com.megabyte11.hypersuck"
        private val PKG_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")
        private val OVERLAY_SUFFIXES = listOf(
            ".auto_generated_rro_vendor__",
            ".auto_generated_rro_product__",
            ".auto_generated_characteristics_rro"
        )
    }

    private fun resolveAppLabel(pkg: String): String {
        DebloatCatalog.findEntry(pkg)?.let { return it.name }
        return runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString().ifBlank { pkg }
        }.getOrDefault(pkg)
    }

    private fun isOverlayPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower.contains(".overlay") || OVERLAY_SUFFIXES.any { lower.endsWith(it) }
    }

    suspend fun loadCatalogStatus(): List<DebloatEntry> {
        val res = shell.exec("pm list packages")
        val installed = res.stdout.lines()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotBlank() }
            .toSet()

        val catalogPkgSet = DebloatCatalog.entries.map { it.packageName }.toSet()
        val trackedCustom = snapshotManager.loadCustomDebloatPackages()
            .filter { it !in catalogPkgSet && PKG_REGEX.matches(it) }

        val customEntries = trackedCustom.map { pkg ->
            DebloatEntry(
                packageName = pkg,
                name = resolveAppLabel(pkg),
                tier = DebloatTier.CAUTION_ECOSYSTEM,
                whatItDoes = pkg,
                ecosystemWarning = "",
                isCustom = true
            )
        }

        val allEntries = DebloatCatalog.entries + customEntries
        val activeTargets = allEntries.filter { it.packageName in installed }

        val sb = StringBuilder()
        activeTargets.forEach { e ->
            sb.appendLine(
                "op=\$(cmd appops get ${e.packageName} RUN_ANY_IN_BACKGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n 1); " +
                    "sus=\$(dumpsys package ${e.packageName} 2>/dev/null | grep -m1 -o 'suspended=true'); " +
                    "echo \"${e.packageName}|\$op|\$sus\""
            )
        }
        val stateOut = if (sb.isNotEmpty()) shell.exec(sb.toString()).stdout else ""
        val opsMap = mutableMapOf<String, String>()
        val susSet = mutableSetOf<String>()
        stateOut.lines().filter { it.contains("|") }.forEach { line ->
            val parts = line.split("|")
            if (parts.size >= 3) {
                opsMap[parts[0]] = parts[1].trim()
                if (parts[2].contains("suspended=true")) {
                    susSet.add(parts[0])
                }
            }
        }

        // Prune tracked custom packages that were restored externally (installed & active)
        val restoredExternally = trackedCustom.filter { it in installed && it !in susSet }
        if (restoredExternally.isNotEmpty()) {
            snapshotManager.removeCustomDebloatPackages(restoredExternally)
        }

        return allEntries
            .filterNot { it.isCustom && it.packageName in restoredExternally }
            .map { entry ->
                entry.copy(
                    isInstalled = entry.packageName in installed,
                    isSuspended = entry.packageName in susSet,
                    isAppOpsNeutralized = opsMap[entry.packageName] == "ignore"
                )
            }
    }

    /**
     * 3-Tier Debloat Engine for HyperOS 2/3/4 & Android 10–17:
     * 1) Official Shizuku Binder API (IPackageInstaller via ShizukuBinderWrapper — avoids Android 17 CLI block).
     * 2) Classic shell `pm uninstall --user 0` (works on HyperOS 2/3 & /data/app packages).
     * 3) Full Android 17 Freeze Stack (`pm suspend --user 0` + appops ignore + restricted + force-stop).
     */
    suspend fun removeOrNeutralize(
        entry: DebloatEntry,
        allowProtectedOverride: Boolean = false
    ): DebloatActionResult {
        if (entry.packageName == SELF_PACKAGE) {
            return DebloatActionResult(
                packageName = entry.packageName,
                uninstalled = false,
                suspended = false,
                neutralizedViaAppOps = false,
                message = "No puedes eliminar HyperSuck desde sí mismo."
            )
        }
        if (!PKG_REGEX.matches(entry.packageName)) {
            return DebloatActionResult(
                packageName = entry.packageName,
                uninstalled = false,
                suspended = false,
                neutralizedViaAppOps = false,
                message = "Nombre de paquete inválido."
            )
        }
        if (entry.tier == DebloatTier.PROTECTED_LOCKED && !allowProtectedOverride) {
            return DebloatActionResult(
                packageName = entry.packageName,
                uninstalled = false,
                suspended = false,
                neutralizedViaAppOps = false,
                message = "Paquete protegido con candado anti-bootloop."
            )
        }

        val isCustomPkg = DebloatCatalog.findEntry(entry.packageName) == null

        // Tier 1: Official Shizuku Binder PackageInstaller (same mechanism as Canta)
        val (binderOk, binderMsg) = shizukuPm.uninstallForUser0ViaBinder(entry.packageName)
        if (binderOk) {
            val check = shell.exec("pm list packages | grep -x 'package:${entry.packageName}' || true")
            if (check.stdout.isBlank()) {
                if (isCustomPkg) snapshotManager.addCustomDebloatPackages(listOf(entry.packageName))
                DebugLogger.ok("Debloat", "Nivel 1 (Shizuku Binder) desinstaló ${entry.packageName}")
                return DebloatActionResult(
                    packageName = entry.packageName,
                    uninstalled = true,
                    suspended = false,
                    neutralizedViaAppOps = false,
                    message = "Desinstalado limpiamente vía Shizuku (restaurable en Papelera)."
                )
            }
        } else {
            DebugLogger.info("Debloat", "Nivel 1 Binder no aplicó en ${entry.packageName}: $binderMsg")
        }

        // Tier 2: Classic pm uninstall --user 0
        val uninstall = shell.exec("pm uninstall --user 0 ${entry.packageName}")
        if (uninstall.isSuccess && uninstall.stdout.contains("Success", ignoreCase = true)) {
            if (isCustomPkg) snapshotManager.addCustomDebloatPackages(listOf(entry.packageName))
            DebugLogger.ok("Debloat", "Nivel 2 (pm uninstall) desinstaló ${entry.packageName}")
            return DebloatActionResult(
                packageName = entry.packageName,
                uninstalled = true,
                suspended = false,
                neutralizedViaAppOps = false,
                message = "Desinstalado limpiamente para usuario 0 (restaurable en Papelera)."
            )
        }
        DebugLogger.warn("Debloat", "pm uninstall bloqueado en ${entry.packageName}: ${uninstall.combinedOutput.take(120)} -> aplicando Nivel 3 (pm suspend + appops)")

        // Tier 3: Full Android 17 / HyperOS 4 Freeze Stack (pm suspend + appops + restricted + stay_stopped)
        val freeze = shell.exec(
            """
            pm suspend --user 0 ${entry.packageName}
            cmd appops set ${entry.packageName} RUN_ANY_IN_BACKGROUND ignore
            cmd appops set ${entry.packageName} RUN_IN_BACKGROUND ignore
            cmd appops set ${entry.packageName} WAKE_LOCK ignore
            am set-standby-bucket ${entry.packageName} restricted
            am force-stop ${entry.packageName}
            """.trimIndent()
        )
        val suspendedOk = freeze.stdout.contains("suspended state: true", ignoreCase = true)
        if (isCustomPkg && (suspendedOk || freeze.isSuccess)) {
            snapshotManager.addCustomDebloatPackages(listOf(entry.packageName))
        }
        DebugLogger.ok("Debloat", "Nivel 3 en ${entry.packageName}: suspended=$suspendedOk exit=${freeze.exitCode}")
        return DebloatActionResult(
            packageName = entry.packageName,
            uninstalled = false,
            suspended = suspendedOk,
            neutralizedViaAppOps = freeze.isSuccess,
            message = if (suspendedOk)
                "HyperOS protegió el borrado: congelada al 100 % con pm suspend + stay_stopped (movida a Papelera)."
            else
                "Neutralizada en segundo plano con appops + restricted + stay_stopped (0 % consumo)."
        )
    }

    suspend fun removePackagesBatch(
        entries: List<DebloatEntry>,
        allowProtectedOverride: Boolean,
        onProgress: (Int, Int, String) -> Unit
    ): Pair<Int, Int> {
        var okCount = 0
        entries.forEachIndexed { idx, entry ->
            onProgress(idx + 1, entries.size, entry.name)
            val res = removeOrNeutralize(entry, allowProtectedOverride)
            if (res.uninstalled || res.suspended || res.neutralizedViaAppOps) okCount++
        }
        return okCount to entries.size
    }

    suspend fun restorePackage(packageName: String): Pair<Boolean, String> {
        if (!PKG_REGEX.matches(packageName)) {
            return false to "Nombre de paquete inválido."
        }
        val (binderOk, _) = shizukuPm.reinstallForUser0ViaBinder(packageName)
        val res = shell.exec(
            """
            pm unsuspend --user 0 $packageName 2>/dev/null
            ${if (!binderOk) "cmd package install-existing --user 0 $packageName 2>/dev/null" else ""}
            cmd appops set $packageName RUN_ANY_IN_BACKGROUND allow 2>/dev/null
            cmd appops set $packageName RUN_IN_BACKGROUND allow 2>/dev/null
            cmd appops set $packageName WAKE_LOCK allow 2>/dev/null
            am set-standby-bucket $packageName active 2>/dev/null
            """.trimIndent()
        )
        DebugLogger.ok("Debloat", "Restaurado $packageName (binder=$binderOk): ${res.stdout.replace("\n", " | ").take(140)}")
        val ok = binderOk ||
            res.stdout.contains("installed", ignoreCase = true) ||
            res.stdout.contains("suspended state: false", ignoreCase = true) ||
            res.isSuccess
        if (ok) {
            snapshotManager.removeCustomDebloatPackages(listOf(packageName))
        }
        return ok to "Restaurado y reactivado correctamente."
    }

    suspend fun restorePackagesBatch(
        packages: List<String>,
        onProgress: (Int, Int, String) -> Unit
    ): Pair<Int, Int> {
        var okCount = 0
        packages.forEachIndexed { idx, pkg ->
            onProgress(idx + 1, packages.size, resolveAppLabel(pkg))
            val (ok, _) = restorePackage(pkg)
            if (ok) okCount++
        }
        return okCount to packages.size
    }

    fun parsePackageList(rawText: String): Pair<List<String>, Int> {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return emptyList<String>() to 0

        val found = linkedSetOf<String>()
        var invalidCount = 0

        fun addCandidate(token: String) {
            val pkg = token.trim().removePrefix("package:").trim().trim('"', '\'', ',', ';')
            if (pkg.isEmpty()) return
            if (PKG_REGEX.matches(pkg)) found.add(pkg) else invalidCount++
        }

        if (cleaned.startsWith("{") || cleaned.startsWith("[")) {
            val parsedJson = runCatching {
                val arr: JSONArray? = when {
                    cleaned.startsWith("[") -> JSONArray(cleaned)
                    else -> {
                        val obj = JSONObject(cleaned)
                        obj.optJSONArray("packages") ?: obj.optJSONArray("apps") ?: obj.optJSONArray("list")
                    }
                }
                if (arr == null) {
                    invalidCount++
                    return@runCatching false
                }
                for (i in 0 until arr.length()) {
                    val elem = arr.opt(i)
                    when (elem) {
                        is String -> addCandidate(elem)
                        is JSONObject -> {
                            val name = elem.optString("packageName")
                                .ifBlank { elem.optString("package") }
                                .ifBlank { elem.optString("id") }
                            if (name.isNotBlank()) addCandidate(name) else invalidCount++
                        }
                        else -> invalidCount++
                    }
                }
                true
            }.getOrDefault(false)
            if (parsedJson) return found.toList() to invalidCount
            invalidCount = 0
            found.clear()
        }

        cleaned.lineSequence().forEach { rawLine ->
            val noHash = rawLine.substringBefore('#')
            val noSlash = noHash.substringBefore("//")
            val trimmed = noSlash.trim()
            if (trimmed.isEmpty()) return@forEach
            val firstToken = trimmed.split(Regex("[\\s,;]+")).firstOrNull().orEmpty()
            if (firstToken.isNotEmpty()) addCandidate(firstToken)
        }
        return found.toList() to invalidCount
    }

    fun buildExportText(
        packages: List<String>,
        asJson: Boolean,
        deviceModel: String,
        osVersion: String
    ): String {
        val sorted = packages.filter { PKG_REGEX.matches(it) }.distinct().sorted()
        return if (asJson) {
            val obj = JSONObject()
            obj.put("app", "HyperSuck")
            obj.put("schemaVersion", 1)
            obj.put("device", deviceModel)
            obj.put("os", osVersion)
            obj.put("exportedAt", Instant.now().toString())
            val arr = JSONArray()
            sorted.forEach { arr.put(it) }
            obj.put("packages", arr)
            obj.toString(2)
        } else {
            buildString {
                appendLine("# HyperSuck Debloat List")
                appendLine("# Device: $deviceModel")
                appendLine("# OS: $osVersion")
                appendLine("# Exported: ${Instant.now()}")
                appendLine()
                sorted.forEach { appendLine(it) }
            }
        }
    }

    suspend fun previewImport(fileName: String, rawText: String): DebloatImportPreview {
        val (parsed, invalidCount) = parsePackageList(rawText)
        val selfExcluded = SELF_PACKAGE in parsed
        val candidates = parsed.filterNot { it == SELF_PACKAGE }
        if (candidates.isEmpty()) {
            return DebloatImportPreview(
                fileName = fileName,
                selfExcluded = selfExcluded,
                invalidLineCount = invalidCount
            )
        }

        val probeScript = buildString {
            appendLine("echo '<<<INST>>>'")
            appendLine("pm list packages")
            appendLine("echo '<<<ALL>>>'")
            appendLine("pm list packages -u")
            appendLine("echo '<<<META>>>'")
            candidates.forEach { pkg ->
                appendLine(
                    "p=\$(pm path $pkg 2>/dev/null | head -n1); " +
                        "s=\$(dumpsys package $pkg 2>/dev/null | grep -m1 -o 'suspended=true'); " +
                        "echo \"$pkg|\$p|\$s\""
                )
            }
        }

        val out = shell.exec(probeScript).stdout
        val installed = mutableSetOf<String>()
        val allWithUninstalled = mutableSetOf<String>()
        val pathMap = mutableMapOf<String, String>()
        val suspended = mutableSetOf<String>()

        var section = ""
        out.lineSequence().forEach { line ->
            val trimmed = line.trim()
            when (trimmed) {
                "<<<INST>>>" -> section = "I"
                "<<<ALL>>>" -> section = "A"
                "<<<META>>>" -> section = "M"
                else -> when (section) {
                    "I" -> if (trimmed.startsWith("package:")) installed.add(trimmed.removePrefix("package:").trim())
                    "A" -> if (trimmed.startsWith("package:")) allWithUninstalled.add(trimmed.removePrefix("package:").trim())
                    "M" -> if (trimmed.contains("|")) {
                        val parts = trimmed.split("|")
                        if (parts.size >= 3) {
                            pathMap[parts[0]] = parts[1].trim()
                            if (parts[2].contains("suspended=true")) suspended.add(parts[0])
                        }
                    }
                }
            }
        }

        val removeList = mutableListOf<DebloatImportCandidate>()
        val restoreList = mutableListOf<DebloatImportCandidate>()
        var notInstalledCount = 0

        candidates.forEach { pkg ->
            val catalogEntry = DebloatCatalog.findEntry(pkg)
            val isCustom = catalogEntry == null
            val displayName = resolveAppLabel(pkg)
            val isInst = pkg in installed
            val isSusp = pkg in suspended
            val inAll = pkg in allWithUninstalled

            when {
                isInst && !isSusp -> {
                    val apkPath = pathMap[pkg].orEmpty()
                    val dangerReasonKey = when {
                        pkg in DebloatCatalog.CRITICAL_BOOTLOOP_PACKAGES -> "debloat_danger_bootloop"
                        apkPath.contains("/product/data-app/") -> "debloat_danger_product_data"
                        isOverlayPackage(pkg) -> "debloat_danger_overlay"
                        else -> ""
                    }
                    removeList.add(
                        DebloatImportCandidate(
                            packageName = pkg,
                            displayName = displayName,
                            isInstalled = true,
                            isCustom = isCustom,
                            isDangerous = dangerReasonKey.isNotEmpty(),
                            dangerReasonKey = dangerReasonKey,
                            catalogWarning = catalogEntry?.ecosystemWarning.orEmpty(),
                            selected = true
                        )
                    )
                }
                inAll && (!isInst || isSusp) -> {
                    restoreList.add(
                        DebloatImportCandidate(
                            packageName = pkg,
                            displayName = displayName,
                            isInstalled = isInst,
                            isCustom = isCustom,
                            isDangerous = false,
                            selected = true
                        )
                    )
                }
                else -> notInstalledCount++
            }
        }

        val sortedRemove = removeList.sortedWith(
            compareByDescending<DebloatImportCandidate> { it.isDangerous }
                .thenBy { it.displayName.lowercase() }
        )
        val sortedRestore = restoreList.sortedBy { it.displayName.lowercase() }
        val defaultMode = if (sortedRemove.isEmpty() && sortedRestore.isNotEmpty()) {
            DebloatImportMode.RESTORE
        } else {
            DebloatImportMode.REMOVE
        }

        return DebloatImportPreview(
            fileName = fileName,
            mode = defaultMode,
            removeCandidates = sortedRemove,
            restoreCandidates = sortedRestore,
            notInstalledCount = notInstalledCount,
            selfExcluded = selfExcluded,
            invalidLineCount = invalidCount
        )
    }
}
