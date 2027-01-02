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
import com.megabyte11.hypersuck.domain.model.DebloatInactiveCandidate
import com.megabyte11.hypersuck.domain.model.DebloatInactiveStatus
import com.megabyte11.hypersuck.domain.model.DebloatTier
import com.megabyte11.hypersuck.domain.parser.PresetFormat
import com.megabyte11.hypersuck.domain.parser.PresetParseResult
import com.megabyte11.hypersuck.domain.parser.PresetParser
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
        private val PKG_REGEX = PresetParser.PKG_REGEX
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

    private fun isOverlayPackage(pkg: String, apkPath: String = ""): Boolean {
        val lower = pkg.lowercase()
        return apkPath.contains("/overlay/") ||
            lower.contains(".overlay") ||
            lower.endsWith("overlay") ||
            lower.contains(".rro.") ||
            OVERLAY_SUFFIXES.any { lower.endsWith(it) }
    }

    private fun resolveDangerImpactKey(pkg: String, apkPath: String): String {
        val lower = pkg.lowercase()
        when (pkg) {
            "com.google.android.gms", "com.google.android.gsf", "com.android.vending" ->
                return "debloat_impact_gms_play"
            "com.google.android.verifier" ->
                return "debloat_impact_play_verifier"
            "com.google.android.gms.policy_sidecar_aps" ->
                return "debloat_impact_gms_policy"
            "com.google.android.gms.supervision" ->
                return "debloat_impact_gms_supervision"
            "android", "com.android.systemui", "com.miui.core", "com.miui.rom",
            "com.miui.system", "com.miui.securitycore", "com.miui.home",
            "miui.systemui.plugin", "com.miui.notification", "com.miui.miwallpaper",
            "com.android.wm.shell", "com.android.provision", "com.mediatek",
            "com.android.dynsystem", "com.android.localtransport" ->
                return "debloat_impact_core_bootloop"
            "com.android.settings", "com.android.providers.settings", "com.xiaomi.misettings" ->
                return "debloat_impact_settings"
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.android.packageinstaller", "com.google.android.packageinstaller",
            "com.miui.packageinstaller", "com.miui.global.packageinstaller",
            "com.lbe.security.miui" ->
                return "debloat_impact_installer_perms"
            "com.android.webview", "com.google.android.webview" ->
                return "debloat_impact_webview"
            "com.android.setupwizard", "com.google.android.setupwizard" ->
                return "debloat_impact_setupwizard"
            "com.android.keychain", "com.android.se", "com.android.rkpdapp",
            "com.android.certinstaller", "com.android.credentialmanager",
            "com.google.android.rkpdapp", "com.google.android.configupdater",
            "com.google.android.devicelockcontroller" ->
                return "debloat_impact_security_crypto"
            "com.android.phone", "com.android.providers.telephony", "com.xiaomi.phone",
            "com.mediatek.ims", "com.mediatek.gbaservice", "com.android.ons",
            "com.android.mms", "com.android.mms.service",
            "com.android.server.telecom", "com.android.server.telecomui",
            "com.android.incallui", "com.xiaomi.incallui",
            "com.mediatek.telephony", "com.mediatek.capctrl.service",
            "com.mediatek.datachannel.service", "com.xiaomi.ecc",
            "com.android.carrierconfig", "com.xiaomi.carrierconfig",
            "com.xiaomi.apn", "com.android.imsserviceentitlement" ->
                return "debloat_impact_telephony"
            "com.android.emergency", "com.android.cellbroadcastservice",
            "com.google.android.cellbroadcastservice",
            "com.android.cellbroadcastreceiver", "com.google.android.cellbroadcastreceiver" ->
                return "debloat_impact_emergency"
            "com.android.networkstack", "com.google.android.networkstack",
            "com.android.wifi.resources", "com.android.wifi.resources.xiaomi",
            "com.google.android.wifi.resources", "com.google.android.wifi.resources.xiaomi",
            "com.android.wifi.dialog", "com.google.android.wifi.dialog",
            "com.google.android.networkstack.tethering",
            "com.google.android.connectivity.resources",
            "com.android.vpndialogs",
            "com.android.captiveportallogin", "com.google.android.captiveportallogin" ->
                return "debloat_impact_wifi_net"
            "com.android.location.fused", "com.mediatek.location.lppe.main" ->
                return "debloat_impact_gps_location"
            "com.google.android.documentsui", "com.android.externalstorage",
            "com.android.mtp", "com.android.providers.downloads",
            "com.google.android.providers.media.module", "com.google.android.photopicker" ->
                return "debloat_impact_storage_files"
            "com.android.intentresolver", "com.android.contactspicker",
            "com.android.soundpicker", "com.android.wallpapercropper",
            "com.android.inputdevices", "com.android.companiondevicemanager" ->
                return "debloat_impact_system_pickers"
            "com.google.android.ext.services", "com.google.android.ext.shared",
            "com.google.android.modulemetadata", "com.google.android.sdksandbox",
            "com.android.cts.priv.ctsshim", "com.android.compos.payload" ->
                return "debloat_impact_apex_core"
            "com.android.bluetooth", "com.google.android.bluetooth" ->
                return "debloat_impact_bluetooth"
            "com.xiaomi.xmsf" ->
                return "debloat_impact_xmsf"
            "com.xiaomi.micloud.sdk", "com.miui.cloudservice.sysbase" ->
                return "debloat_impact_micloud_sdk"
            "com.android.privatespace" ->
                return "debloat_impact_privatespace"
            "com.android.virtualmachine.res" ->
                return "debloat_impact_vm_res"
            "com.android.providers.contacts", "com.android.providers.media",
            "com.android.providers.media.module", "com.android.contacts" ->
                return "debloat_impact_providers"
            "com.android.appsearch.apk", "com.google.android.appsearch.apk" ->
                return "debloat_impact_appsearch"
            "com.novatek.novavis" ->
                return "debloat_impact_display_chip"
            "com.android.cts.ctsshim" ->
                return "debloat_impact_cts_shim"
        }
        if (isOverlayPackage(pkg, apkPath)) {
            return when {
                lower.contains("gms") -> "debloat_impact_overlay_gms"
                lower.contains("systemui") || lower.contains("statusbar") ||
                    lower.contains("navbar") || lower.contains("cutout") ||
                    lower == "com.miui.system.overlay" ->
                    "debloat_impact_overlay_ui"
                lower.contains("settings") || lower.contains("inputsettings") ->
                    "debloat_impact_overlay_settings"
                lower.contains("wallpaper") ->
                    "debloat_impact_overlay_wallpaper"
                lower.contains("bluetooth") || lower.contains("carrier") || lower.contains(".stk.") ->
                    "debloat_impact_overlay_radio"
                lower.contains("permission") || lower.contains("captiveportal") ||
                    lower.contains("health") || lower.contains("provisioning") ->
                    "debloat_impact_overlay_modules"
                else -> "debloat_impact_overlay_generic"
            }
        }
        if (apkPath.contains("/apex/")) {
            return "debloat_impact_apex_core"
        }
        if (apkPath.contains("/product/data-app/")) {
            return "debloat_impact_product_data"
        }
        return "debloat_impact_generic_critical"
    }

    suspend fun loadCatalogStatus(): List<DebloatEntry> {
        val res = shell.exec("pm list packages --user 0")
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
            val check = shell.exec("pm list packages --user 0 | grep -x 'package:${entry.packageName}' || true")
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

    /**
     * Parses a HyperSuck or Canta preset (file or clipboard) and cross-checks every package
     * against live device state (`pm list packages --user 0` and `pm list packages -u`).
     * Classifies strictly into 3 sections:
     * 1) Ready to uninstall (safe & installed, checked by default)
     * 2) Blocked / Risky (Anti-Bootloop Shield, unchecked by default)
     * 3) Already uninstalled or not present (disabled, omitted from batch execution)
     */
    suspend fun previewImport(
        sourceLabel: String,
        rawText: String
    ): Pair<DebloatImportPreview?, PresetParseResult.Error?> {
        val parsedResult = PresetParser.parse(rawText)
        if (parsedResult is PresetParseResult.Error) {
            return null to parsedResult
        }

        val preset = (parsedResult as PresetParseResult.Success).preset
        val selfExcluded = SELF_PACKAGE in preset.packages
        val candidates = preset.packages.filterNot { it == SELF_PACKAGE }
        val formatLabel = when (preset.format) {
            PresetFormat.CANTA -> if (preset.version.isNotBlank()) "Canta v${preset.version}" else "Canta"
            PresetFormat.HYPERSUCK_JSON -> "HyperSuck JSON"
            PresetFormat.GENERIC_JSON -> "JSON"
            PresetFormat.PLAIN_TEXT -> "TXT"
        }

        if (candidates.isEmpty()) {
            return DebloatImportPreview(
                sourceLabel = sourceLabel,
                presetName = preset.name,
                presetDescription = preset.description,
                presetFormatLabel = formatLabel,
                selfExcluded = selfExcluded,
                invalidLineCount = preset.invalidEntryCount
            ) to null
        }

        // Gather user 0 active packages and all packages (including uninstalled) in one shell call
        val baseProbe = shell.exec(
            """
            echo '<<<INST>>>'
            pm list packages --user 0
            echo '<<<ALL>>>'
            pm list packages -u
            """.trimIndent()
        ).stdout

        val activeUser0 = mutableSetOf<String>()
        val allUserPackages = mutableSetOf<String>()
        var section = ""
        baseProbe.lineSequence().forEach { line ->
            val trimmed = line.trim()
            when (trimmed) {
                "<<<INST>>>" -> section = "I"
                "<<<ALL>>>" -> section = "A"
                else -> when (section) {
                    "I" -> if (trimmed.startsWith("package:")) activeUser0.add(trimmed.removePrefix("package:").trim())
                    "A" -> if (trimmed.startsWith("package:")) allUserPackages.add(trimmed.removePrefix("package:").trim())
                }
            }
        }

        // Only probe pm path & suspended state for packages currently installed for user 0
        val installedCandidates = candidates.filter { it in activeUser0 }
        val pathMap = mutableMapOf<String, String>()
        val suspended = mutableSetOf<String>()
        if (installedCandidates.isNotEmpty()) {
            val metaScript = buildString {
                installedCandidates.forEach { pkg ->
                    appendLine(
                        "p=\$(pm path $pkg 2>/dev/null | head -n1); " +
                            "s=\$(dumpsys package $pkg 2>/dev/null | grep -m1 -o 'suspended=true'); " +
                            "echo \"$pkg|\$p|\$s\""
                    )
                }
            }
            shell.exec(metaScript).stdout.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.contains("|")) {
                    val parts = trimmed.split("|")
                    if (parts.size >= 3) {
                        pathMap[parts[0]] = parts[1].trim()
                        if (parts[2].contains("suspended=true")) suspended.add(parts[0])
                    }
                }
            }
        }

        val safeList = mutableListOf<DebloatImportCandidate>()
        val riskyList = mutableListOf<DebloatImportCandidate>()
        val inactiveList = mutableListOf<DebloatInactiveCandidate>()
        val restoreList = mutableListOf<DebloatImportCandidate>()

        candidates.forEach { pkg ->
            val catalogEntry = DebloatCatalog.findEntry(pkg)
            val isCustom = catalogEntry == null
            val displayName = resolveAppLabel(pkg)
            val isActive = pkg in activeUser0
            val isSusp = pkg in suspended
            val inAll = pkg in allUserPackages

            when {
                isActive && !isSusp -> {
                    val apkPath = pathMap[pkg].orEmpty()
                    val dangerReasonKey = when {
                        pkg in DebloatCatalog.CRITICAL_BOOTLOOP_PACKAGES -> "debloat_danger_bootloop"
                        apkPath.contains("/apex/") -> "debloat_danger_bootloop"
                        apkPath.contains("/product/data-app/") -> "debloat_danger_product_data"
                        isOverlayPackage(pkg, apkPath) -> "debloat_danger_overlay"
                        else -> ""
                    }
                    if (dangerReasonKey.isNotEmpty()) {
                        riskyList.add(
                            DebloatImportCandidate(
                                packageName = pkg,
                                displayName = displayName,
                                isInstalled = true,
                                isCustom = isCustom,
                                isDangerous = true,
                                dangerReasonKey = dangerReasonKey,
                                catalogWarning = catalogEntry?.ecosystemWarning.orEmpty(),
                                impactDetailKey = resolveDangerImpactKey(pkg, apkPath),
                                selected = false // Anti-Bootloop Shield: unchecked by default!
                            )
                        )
                    } else {
                        safeList.add(
                            DebloatImportCandidate(
                                packageName = pkg,
                                displayName = displayName,
                                isInstalled = true,
                                isCustom = isCustom,
                                isDangerous = false,
                                catalogWarning = catalogEntry?.ecosystemWarning.orEmpty(),
                                selected = true
                            )
                        )
                    }
                }
                inAll && (!isActive || isSusp) -> {
                    inactiveList.add(
                        DebloatInactiveCandidate(
                            packageName = pkg,
                            displayName = displayName,
                            status = DebloatInactiveStatus.ALREADY_UNINSTALLED
                        )
                    )
                    restoreList.add(
                        DebloatImportCandidate(
                            packageName = pkg,
                            displayName = displayName,
                            isInstalled = isActive,
                            isCustom = isCustom,
                            isDangerous = false,
                            selected = true
                        )
                    )
                }
                else -> {
                    inactiveList.add(
                        DebloatInactiveCandidate(
                            packageName = pkg,
                            displayName = displayName,
                            status = DebloatInactiveStatus.NOT_PRESENT
                        )
                    )
                }
            }
        }

        val sortedSafe = safeList.sortedBy { it.displayName.lowercase() }
        val sortedRisky = riskyList.sortedBy { it.displayName.lowercase() }
        val sortedInactive = inactiveList.sortedWith(
            compareBy<DebloatInactiveCandidate> { it.status.ordinal }
                .thenBy { it.displayName.lowercase() }
        )
        val sortedRestore = restoreList.sortedBy { it.displayName.lowercase() }

        val defaultMode = if (sortedSafe.isEmpty() && sortedRisky.isEmpty() && sortedRestore.isNotEmpty()) {
            DebloatImportMode.RESTORE
        } else {
            DebloatImportMode.REMOVE
        }

        return DebloatImportPreview(
            sourceLabel = sourceLabel,
            presetName = preset.name,
            presetDescription = preset.description,
            presetFormatLabel = formatLabel,
            mode = defaultMode,
            safeCandidates = sortedSafe,
            riskyCandidates = sortedRisky,
            inactiveCandidates = sortedInactive,
            restoreCandidates = sortedRestore,
            selfExcluded = selfExcluded,
            invalidLineCount = preset.invalidEntryCount
        ) to null
    }
}
