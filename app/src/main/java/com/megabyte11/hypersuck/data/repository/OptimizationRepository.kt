package com.megabyte11.hypersuck.data.repository

import com.megabyte11.hypersuck.core.backup.BackupSnapshot
import com.megabyte11.hypersuck.core.backup.SnapshotManager
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.catalog.VerifiedTweaksCatalog
import com.megabyte11.hypersuck.domain.model.TweakBackend
import com.megabyte11.hypersuck.domain.model.TweakItem
import java.time.Instant

class OptimizationRepository(
    private val shell: ShizukuShellClient,
    private val snapshotManager: SnapshotManager
) {
    companion object {
        private val ADSERVICES_FLAGS = listOf(
            "global_kill_switch" to "true",
            "adservice_enabled" to "false",
            "adservice_system_service_enabled" to "false",
            "adid_kill_switch" to "true",
            "cobalt_logging_enabled" to "false",
            "cobalt_operational_logging_enabled" to "false",
            "background_jobs_logging_kill_switch" to "true",
            "adservice_error_logging_enabled" to "false",
            "fledge_auction_server_api_usage_metrics_enabled" to "false",
            "fledge_auction_server_key_fetch_metrics_enabled" to "false",
            "Measurement__enable_aggregate_debug_reporting" to "false",
            "Measurement__enable_both_side_debug_keys_in_reports" to "false",
            "Fledge__schedule_custom_audience_update_background_job_network_type" to "3"
        )

        private val TIMEZONE_LOCATION_FLAGS = listOf(
            "android.timezone.flags.enable_automatic_time_zone_rejection_logging" to "false",
            "android.timezone.flags.enable_permanent_time_zone_correctness_telemetry_logging" to "false",
            "android.timezone.flags.enable_time_zone_transition_telemetry_logging" to "false"
        )

        private val APF_OFFLOAD_FLAGS = listOf(
            "apf_handle_igmp_offload" to "true",
            "apf_handle_mld_offload" to "true",
            "apf_handle_nd_offload" to "true",
            "apf_handle_ping4_offload" to "true",
            "apf_handle_ping6_offload" to "true"
        )

        private val ODP_TELEMETRY_FLAGS = listOf(
            "odp_background_jobs_logging_enabled" to "false",
            "fcp_enable_background_jobs_logging" to "false",
            "odp_enable_client_error_logging" to "false",
            "fcp_enable_client_error_logging" to "false",
            "enable_eligibility_task" to "false",
            "enable_background_encryption_key_fetch" to "false",
            "shared_isolated_process_feature_enabled" to "false",
            "default_scheduling_period_secs" to "86400",
            "encryption_key_fetch_period_seconds" to "604800"
        )

        private val TELEPHONY_ANOMALY_FLAGS = listOf(
            "is_telephony_anomaly_report_enabled" to "false",
            "anomaly_apn_config_enabled" to "false",
            "anomaly_network_connecting_timeout" to "300000"
        )

        private val SAFETY_CENTER_FLAGS = listOf(
            "safety_center_allow_statsd_logging" to "false",
            "safety_center_background_refresh_is_enabled" to "false",
            "safety_center_periodic_background_interval_millis" to "604800000"
        )

        private val HIDDEN_DAEMONS_LIST = listOf(
            "com.android.settings.intelligence",
            "com.android.htmlviewer",
            "com.xiaomi.discover",
            "com.milink.service",
            "com.xiaomi.aicr",
            "com.xiaomi.aiservice",
            "com.android.thememanager",
            "com.miui.securityadd"
        )

        private val SYS_WHITELIST_BLOAT = listOf(
            "com.facebook.services",
            "com.microsoft.appmanager",
            "com.google.ambient.streaming",
            "com.android.updater"
        )

        private val COMPANION_SETTINGS_KEYS = listOf(
            "global" to "smart_replies_in_notifications_flags",
            "secure" to "voice_interaction_service",
            "global" to "settings_enable_monitor_phantom_procs",
            "secure" to "assist_structure_enabled",
            "secure" to "multi_press_timeout",
            "secure" to "upload_log_pref",
            "secure" to "upload_debug_log_pref",
            "secure" to "miui_bubbles_notification_switch",
            "secure" to "miui_refresh_rate",
            "secure" to "user_refresh_rate",
            "system" to "is_smart_fps",
            "system" to "link_turbo_mode",
            "secure" to "auto_download",
            "secure" to "auto_update",
            "global" to "ambient_tilt_to_wake",
            "global" to "ambient_touch_to_wake",
            "secure" to "screensaver_activate_on_dock",
            "global" to "private_dns_mode",
            "global" to "private_dns_specifier",
            "system" to "screen_off_timeout",
            "system" to "user_refresh_rate",
            "system" to "peak_refresh_rate",
            "system" to "min_refresh_rate",
            "global" to "updatable_driver_production_opt_in_apps",
            "system" to "perf_proc_game_List",
            "system" to "turbo_sched_core_app_list",
            "global" to "angle_gl_driver_selection_pkgs",
            "global" to "angle_gl_driver_selection_values",
            "global" to "isExternalRamOn",
            "system" to "locked_apps",
            "secure" to "SUPPORT_REPORT_BATTERY_L2CAP_FOR_ROM",
            "secure" to "theme_customization_overlay_packages"
        )
    }

    /**
     * Fast 1-pass bulk reader (~180 ms for all 40+ verified controls).
     */
    suspend fun readAllTweakStates(): Map<String, Boolean> {
        val containPkgs = VerifiedTweaksCatalog.allTweaks
            .filter { it.backend == TweakBackend.APPOPS_CONTAIN }
            .map { it.key }
            .distinct()

        val containChecks = containPkgs.joinToString("\n") { pkg ->
            "echo \"$pkg=\$(cmd appops get $pkg RUN_ANY_IN_BACKGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)\""
        }

        val script = """
            echo "<<<GLOBAL>>>"
            settings list global
            echo "<<<SECURE>>>"
            settings list secure
            echo "<<<SYSTEM>>>"
            settings list system
            echo "<<<DC>>>"
            device_config list activity_manager
            echo "<<<DCO>>>"
            cmd device_config list_local_overrides 2>/dev/null
            echo "<<<DOZE>>>"
            cmd deviceidle whitelist 2>/dev/null | grep '^user,'
            echo "<<<PROPS>>>"
            echo "persist.traced.enable=${'$'}(getprop persist.traced.enable)"
            echo "persist.log.tag=${'$'}(getprop persist.log.tag)"
            echo "<<<SHELL>>>"
            echo "looper_binder_stats=${'$'}(_lc=${'$'}(dumpsys looper_stats 2>/dev/null | wc -l); _bc_out=${'$'}(dumpsys binder_calls_stats 2>/dev/null); _bc=${'$'}(printf '%s\n' "${'$'}_bc_out" | wc -l); _bz=${'$'}(printf '%s\n' "${'$'}_bc_out" | grep -q 'calls_count=0' && echo 1 || echo 0); if [ "${'$'}_lc" -ge 1 ] && [ "${'$'}_lc" -le 4 ] && [ "${'$'}_bc" -ge 1 ] && [ "${'$'}_bc" -le 14 ] && [ "${'$'}_bz" = "1" ]; then echo off; else echo on; fi)"
            echo "content_capture_default=${'$'}(if cmd content_capture get default-service-enabled 0 2>/dev/null | grep -q '^false'; then echo off; else echo on; fi)"
            echo "logd_buffer_64k=${'$'}(if logcat -g 2>/dev/null | grep -m1 '^main:' | grep -q '64 KiB'; then echo 64k; else echo default; fi)"
            echo "com.android.bluetooth=${'$'}(if dumpsys package com.android.bluetooth 2>/dev/null | grep -m1 'arm64:' | grep -q 'status=speed'; then echo compiled; else echo verify; fi)"
            echo "autofill_augmented=${'$'}(if cmd autofill get default-augmented-service-enabled 0 2>/dev/null | grep -q '^false'; then echo off; else echo on; fi)"
            echo "doze_sys_whitelist_bloat=${'$'}(if cmd deviceidle sys-whitelist 2>/dev/null | grep -qE 'com\.facebook\.services|com\.microsoft\.appmanager|com\.google\.ambient\.streaming|com\.android\.updater'; then echo default; else echo cleaned; fi)"
            echo "miui_step_counter_throttle=${'$'}(if dumpsys miui_step_counter_service 2>/dev/null | grep -q 'Delay: 1800s'; then echo throttled; else echo default; fi)"
            echo "<<<APPOPS>>>"
            $containChecks
        """.trimIndent()

        val res = shell.exec(script)
        val globalMap = mutableMapOf<String, String>()
        val secureMap = mutableMapOf<String, String>()
        val systemMap = mutableMapOf<String, String>()
        val dcMap = mutableMapOf<String, String>()
        val dcoMap = mutableMapOf<String, String>()
        val propMap = mutableMapOf<String, String>()
        val shellMap = mutableMapOf<String, String>()
        val appOpsMap = mutableMapOf<String, String>()
        val dozeLines = mutableListOf<String>()

        var section = ""
        res.stdout.lines().forEach { line ->
            when (line.trim()) {
                "<<<GLOBAL>>>" -> section = "G"
                "<<<SECURE>>>" -> section = "S"
                "<<<SYSTEM>>>" -> section = "Y"
                "<<<DC>>>" -> section = "D"
                "<<<DCO>>>" -> section = "O"
                "<<<DOZE>>>" -> section = "Z"
                "<<<PROPS>>>" -> section = "P"
                "<<<SHELL>>>" -> section = "H"
                "<<<APPOPS>>>" -> section = "A"
                else -> {
                    if (section == "Z") {
                        dozeLines.add(line)
                    } else {
                        val i = line.indexOf('=')
                        if (i > 0) {
                            val k = line.substring(0, i).trim()
                            val v = line.substring(i + 1).trim().let { if (it == "null") "" else it }
                            when (section) {
                                "G" -> globalMap[k] = v
                                "S" -> secureMap[k] = v
                                "Y" -> systemMap[k] = v
                                "D" -> dcMap[k] = v
                                "O" -> dcoMap[k] = v
                                "P" -> propMap[k] = v
                                "H" -> shellMap[k] = v
                                "A" -> appOpsMap[k] = v
                            }
                        }
                    }
                }
            }
        }
        val dozeBlob = dozeLines.joinToString("\n")

        val map = mutableMapOf<String, Boolean>()
        VerifiedTweaksCatalog.allTweaks.forEach { t ->
            val current = when (t.backend) {
                TweakBackend.SETTINGS_GLOBAL -> globalMap[t.key].orEmpty()
                TweakBackend.SETTINGS_SECURE -> secureMap[t.key].orEmpty()
                TweakBackend.SETTINGS_SYSTEM -> systemMap[t.key].orEmpty()
                TweakBackend.DEVICE_CONFIG -> dcMap[t.key].orEmpty()
                TweakBackend.DEVICE_CONFIG_OVERRIDE -> dcoMap["${t.namespace}/${t.key}"]
                    ?: dcMap[t.key].orEmpty()
                TweakBackend.SYSPROP -> propMap[t.key].orEmpty()
                TweakBackend.DOZE_REMOVE -> if (dozeBlob.contains(",${t.key},")) "whitelisted" else "removed"
                TweakBackend.APPOPS_CONTAIN -> {
                    val mode = appOpsMap[t.key].orEmpty()
                    if (mode == "ignore" || mode == "deny") "contained" else "allowed"
                }
                TweakBackend.SHELL_ACTION -> shellMap[t.key].orEmpty()
            }
            map[t.id] = when (t.id) {
                "content_capture" -> secureMap["content_capture_enabled"] == "0" &&
                    shellMap["content_capture_default"] == "off"
                "screensaver_off" -> secureMap["screensaver_enabled"] == "0" &&
                    secureMap["screensaver_activate_on_dock"] == "0"
                "sla_notif" -> systemMap["sla_notification_state"] == "0" &&
                    systemMap["link_turbo_mode"] == "0"
                "wifi_ra_min_lft_180" ->
                    dcoMap["connectivity/ipclient_accept_ra_min_lft"] == "180" &&
                        dcoMap["connectivity/ipclient_apf_counter_polling_interval_secs"] == "600"
                "wifi_apf_v4_offload" -> APF_OFFLOAD_FLAGS.all { (k, v) ->
                    dcoMap["connectivity/$k"] == v
                }
                "odp_telemetry_kill_switch" -> ODP_TELEMETRY_FLAGS.all { (k, v) ->
                    dcoMap["on_device_personalization/$k"] == v
                }
                "adservices_kill_switch" -> ADSERVICES_FLAGS.all { (k, v) ->
                    dcoMap["adservices/$k"] == v
                }
                "safety_center_telemetry_off" -> SAFETY_CENTER_FLAGS.all { (k, v) ->
                    dcoMap["privacy/$k"] == v
                }
                "textclassifier_telephony_off" ->
                    dcoMap["textclassifier/model_download_manager_enabled"] == "false" &&
                        TELEPHONY_ANOMALY_FLAGS.all { (k, v) -> dcoMap["telephony/$k"] == v }
                "bt_third_party_l2cap_off" ->
                    secureMap["THIRD_PARTY_HEADSET_ENABLE"] == "0" &&
                        secureMap["SUPPORT_REPORT_BATTERY_L2CAP_FOR_ROM"] == "0"
                "wifi_bugreport_storage_maint" ->
                    dcoMap["storage_native_boot/smart_idle_maint_period"] == "240"
                else -> current == t.optimizedValue
            }
        }
        return map
    }

    suspend fun ensureOriginalSnapshot(deviceModel: String, osVersion: String): Boolean {
        if (snapshotManager.hasSnapshot()) return false
        val settingsMap = mutableMapOf<String, String?>()
        val dcMap = mutableMapOf<String, String?>()
        val propMap = mutableMapOf<String, String?>()

        val sb = StringBuilder()
        VerifiedTweaksCatalog.allTweaks.forEach { t ->
            val cmd = when (t.backend) {
                TweakBackend.SETTINGS_GLOBAL -> "settings get global ${t.key}"
                TweakBackend.SETTINGS_SECURE -> "settings get secure ${t.key}"
                TweakBackend.SETTINGS_SYSTEM -> when (t.id) {
                "sla_notif" ->
                    "if [ \"\$(settings get system sla_notification_state)\" = \"0\" ] && [ \"\$(settings get system link_turbo_mode)\" = \"0\" ]; then echo 0; else echo 1; fi"
                else -> "settings get system ${t.key}"
            }
                TweakBackend.DEVICE_CONFIG, TweakBackend.DEVICE_CONFIG_OVERRIDE ->
                    "cmd device_config get ${t.namespace} ${t.key}"
                TweakBackend.SYSPROP -> "getprop ${t.key}"
                TweakBackend.DOZE_REMOVE, TweakBackend.APPOPS_CONTAIN, TweakBackend.SHELL_ACTION -> null
            }
            if (cmd != null) sb.appendLine("echo \"${t.id}=\$($cmd)\"")
        }
        COMPANION_SETTINGS_KEYS.forEach { (table, key) ->
            sb.appendLine("echo \"cmp:$table:$key=\$(settings get $table $key)\"")
        }
        val res = shell.exec(sb.toString())
        val raw = res.stdout.lines().filter { it.contains("=") }.associate {
            val i = it.indexOf('=')
            it.substring(0, i).trim() to it.substring(i + 1).trim()
        }

        VerifiedTweaksCatalog.allTweaks.forEach { t ->
            val v = raw[t.id]
            when (t.backend) {
                TweakBackend.SETTINGS_GLOBAL -> settingsMap["global:${t.key}"] = v
                TweakBackend.SETTINGS_SECURE -> settingsMap["secure:${t.key}"] = v
                TweakBackend.SETTINGS_SYSTEM -> settingsMap["system:${t.key}"] = v
                TweakBackend.DEVICE_CONFIG, TweakBackend.DEVICE_CONFIG_OVERRIDE ->
                    dcMap["${t.namespace}:${t.key}"] = v
                TweakBackend.SYSPROP -> propMap[t.key] = v
                TweakBackend.DOZE_REMOVE, TweakBackend.APPOPS_CONTAIN, TweakBackend.SHELL_ACTION -> Unit
            }
        }
        COMPANION_SETTINGS_KEYS.forEach { (table, key) ->
            val compound = "$table:$key"
            if (!settingsMap.containsKey(compound)) {
                settingsMap[compound] = raw["cmp:$compound"]
            }
        }

        val snap = BackupSnapshot(
            createdAtIso = Instant.now().toString(),
            deviceModel = deviceModel,
            osVersion = osVersion,
            settingsValues = settingsMap,
            deviceConfigValues = dcMap,
            propValues = propMap
        )
        return snapshotManager.saveIfMissing(snap)
    }

    suspend fun applyTweak(tweak: TweakItem, enableOptimized: Boolean): Boolean {
        val target = if (enableOptimized) tweak.optimizedValue else tweak.defaultValue
        val before = readSingleRaw(tweak)
        val cmd = buildFullCommandWithCompanions(tweak, target, enableOptimized)
        val res = shell.exec(cmd)
        val after = readSingleRaw(tweak)
        val verified = when {
            tweak.backend == TweakBackend.DEVICE_CONFIG_OVERRIDE && !enableOptimized ->
                after != tweak.optimizedValue
            tweak.id == "dropbox_max_files_100" && !enableOptimized ->
                after.isEmpty() || after == tweak.defaultValue
            tweak.id == "am_profiler_throttle" && !enableOptimized ->
                after.isEmpty() || after == tweak.defaultValue
            tweak.id in setOf("app_ops_settle_fast", "battery_saver_hardened") && !enableOptimized ->
                after.isEmpty() || after == tweak.defaultValue
            else -> after == target
        }
        if (verified) {
            if (tweak.resetsOnReboot) {
                if (enableOptimized) {
                    snapshotManager.markVolatileTweaksEnabled(listOf(tweak.id))
                } else {
                    snapshotManager.unmarkVolatileTweak(tweak.id)
                }
            }
            DebugLogger.ok("Tweak", "${tweak.id} (${tweak.key}): '$before' -> '$after' [VERIFICADO]")
        } else {
            if (tweak.resetsOnReboot && !enableOptimized) {
                snapshotManager.unmarkVolatileTweak(tweak.id)
            }
            DebugLogger.warn("Tweak", "${tweak.id} (${tweak.key}): '$before' -> '$after' (esperado='$target', exit=${res.exitCode}, err=${res.stderr.take(80)})")
        }
        return verified
    }

    private suspend fun readSingleRaw(t: TweakItem): String {
        val readCmd = when (t.backend) {
            TweakBackend.SETTINGS_GLOBAL -> "settings get global ${t.key}"
            TweakBackend.SETTINGS_SECURE -> when (t.id) {
                "content_capture" ->
                    "if [ \"\$(settings get secure content_capture_enabled)\" = \"0\" ] && cmd content_capture get default-service-enabled 0 2>/dev/null | grep -q '^false'; then echo 0; else echo 1; fi"
                "screensaver_off" ->
                    "if [ \"\$(settings get secure screensaver_enabled)\" = \"0\" ] && [ \"\$(settings get secure screensaver_activate_on_dock)\" = \"0\" ]; then echo 0; else echo 1; fi"
                "bt_third_party_l2cap_off" ->
                    "if [ \"\$(settings get secure THIRD_PARTY_HEADSET_ENABLE)\" = \"0\" ] && [ \"\$(settings get secure SUPPORT_REPORT_BATTERY_L2CAP_FOR_ROM)\" = \"0\" ]; then echo 0; else echo 1; fi"
                else -> "settings get secure ${t.key}"
            }
            TweakBackend.SETTINGS_SYSTEM -> when (t.id) {
                "sla_notif" ->
                    "if [ \"\$(settings get system sla_notification_state)\" = \"0\" ] && [ \"\$(settings get system link_turbo_mode)\" = \"0\" ]; then echo 0; else echo 1; fi"
                else -> "settings get system ${t.key}"
            }
            TweakBackend.DEVICE_CONFIG -> "cmd device_config get ${t.namespace} ${t.key}"
            TweakBackend.DEVICE_CONFIG_OVERRIDE ->
                "cmd device_config list_local_overrides 2>/dev/null | grep '^${t.namespace}/${t.key}=' | head -n1 | cut -d'=' -f2"
            TweakBackend.SYSPROP -> "getprop ${t.key}"
            TweakBackend.DOZE_REMOVE ->
                "cmd deviceidle whitelist 2>/dev/null | grep -q '^user,${t.key},' && echo whitelisted || echo removed"
            TweakBackend.APPOPS_CONTAIN ->
                "cmd appops get ${t.key} RUN_ANY_IN_BACKGROUND 2>/dev/null | grep -qE 'ignore|deny' && echo contained || echo allowed"
            TweakBackend.SHELL_ACTION -> when (t.key) {
                "looper_binder_stats" -> "_lc=\$(dumpsys looper_stats 2>/dev/null | wc -l); _bc_out=\$(dumpsys binder_calls_stats 2>/dev/null); _bc=\$(printf '%s\\n' \"\$_bc_out\" | wc -l); _bz=\$(printf '%s\\n' \"\$_bc_out\" | grep -q 'calls_count=0' && echo 1 || echo 0); if [ \"\$_lc\" -ge 1 ] && [ \"\$_lc\" -le 4 ] && [ \"\$_bc\" -ge 1 ] && [ \"\$_bc\" -le 14 ] && [ \"\$_bz\" = \"1\" ]; then echo off; else echo on; fi"
                "logd_buffer_64k" -> "if logcat -g 2>/dev/null | grep -m1 '^main:' | grep -q '64 KiB'; then echo 64k; else echo default; fi"
                "com.android.bluetooth" -> "if dumpsys package com.android.bluetooth 2>/dev/null | grep -m1 'arm64:' | grep -q 'status=speed'; then echo compiled; else echo verify; fi"
                "autofill_augmented" -> "if cmd autofill get default-augmented-service-enabled 0 2>/dev/null | grep -q '^false'; then echo off; else echo on; fi"
                "doze_sys_whitelist_bloat" -> "if cmd deviceidle sys-whitelist 2>/dev/null | grep -qE 'com\\.facebook\\.services|com\\.microsoft\\.appmanager|com\\.google\\.ambient\\.streaming|com\\.android\\.updater'; then echo default; else echo cleaned; fi"
                "miui_step_counter_throttle" -> "if dumpsys miui_step_counter_service 2>/dev/null | grep -q 'Delay: 1800s'; then echo throttled; else echo default; fi"
                else -> "echo unknown"
            }
        }
        val raw = shell.exec(readCmd).stdout.trim()
        return if (raw == "null") "" else raw
    }

    suspend fun applyTweakBatch(tweakIds: List<String>, enableOptimized: Boolean = true): Pair<Int, Int> {
        val items = VerifiedTweaksCatalog.allTweaks.filter { it.id in tweakIds }
        if (items.isEmpty()) return 0 to 0

        val sb = StringBuilder()
        items.forEach { t ->
            val target = if (enableOptimized) t.optimizedValue else t.defaultValue
            sb.appendLine(buildFullCommandWithCompanions(t, target, enableOptimized))
        }
        shell.exec(sb.toString())

        val verified = readAllTweakStates()
        val matched = items.count { verified[it.id] == enableOptimized }
        val failedIds = items.filter { verified[it.id] != enableOptimized }.map { it.id }
        val volatileItems = items.filter { it.resetsOnReboot }
        if (volatileItems.isNotEmpty()) {
            if (enableOptimized) {
                snapshotManager.markVolatileTweaksEnabled(volatileItems.filter { verified[it.id] == true }.map { it.id })
            } else {
                volatileItems.forEach { snapshotManager.unmarkVolatileTweak(it.id) }
            }
        }
        DebugLogger.info("Batch", "Aplicado lote ${items.size} ajustes: $matched OK | no verificados=$failedIds")
        return matched to items.size
    }

    suspend fun setPrivateDns(mode: String, hostname: String = ""): Boolean {
        val cmd = if (mode == "hostname" && hostname.isNotBlank()) {
            "settings put global private_dns_mode hostname\nsettings put global private_dns_specifier '$hostname'"
        } else {
            "settings put global private_dns_mode $mode"
        }
        return shell.exec(cmd).isSuccess
    }

    suspend fun setScreenTimeout(timeoutMs: Int): Boolean {
        return shell.exec("settings put system screen_off_timeout $timeoutMs").isSuccess
    }

    suspend fun setRefreshRatePreset(preset: String): Boolean {
        val cmd = when (preset) {
            "120hz" -> """
                settings put secure miui_refresh_rate 120
                settings put secure user_refresh_rate 120
                settings put system is_smart_fps 0
                settings put system user_refresh_rate 120
                settings put system peak_refresh_rate 120
                settings put system min_refresh_rate 120
            """.trimIndent()
            "90hz" -> """
                settings put secure miui_refresh_rate 90
                settings put secure user_refresh_rate 90
                settings put system is_smart_fps 0
                settings put system user_refresh_rate 90
                settings put system peak_refresh_rate 90
                settings put system min_refresh_rate 60
            """.trimIndent()
            "60hz" -> """
                settings put secure miui_refresh_rate 60
                settings put secure user_refresh_rate 60
                settings put system is_smart_fps 0
                settings put system user_refresh_rate 60
                settings put system peak_refresh_rate 60
                settings put system min_refresh_rate 60
            """.trimIndent()
            else -> """
                settings put secure miui_refresh_rate 120
                settings put secure user_refresh_rate 120
                settings put system is_smart_fps 1
                settings put system user_refresh_rate 120
                settings put system peak_refresh_rate 120
                settings put system min_refresh_rate 60
            """.trimIndent()
        }
        val res = shell.exec(cmd)
        DebugLogger.ok("Refresh", "Tasa de refresco -> $preset (exit=${res.exitCode})")
        return res.isSuccess
    }

    suspend fun setRestrictBackground(enable: Boolean): Boolean {
        val res = shell.exec("cmd netpolicy set restrict-background $enable")
        DebugLogger.ok("NetPolicy", "Silencio de red en fondo -> $enable (exit=${res.exitCode})")
        return res.isSuccess
    }

    suspend fun restoreFromBackup(): Result<Int> {
        val snap = snapshotManager.loadSnapshot()
            ?: return Result.failure(IllegalStateException("No existe un Backup previo guardado todavía."))

        val sb = StringBuilder()
        var count = 0
        snap.settingsValues.forEach { (compoundKey, value) ->
            val table = compoundKey.substringBefore(":")
            val key = compoundKey.substringAfter(":")
            if (value == null || value == "null") {
                sb.appendLine("settings delete $table $key")
            } else {
                sb.appendLine("settings put $table $key '${value.replace("'", "'\\''")}'")
            }
            count++
        }
        val overrideCompoundKeys = VerifiedTweaksCatalog.allTweaks
            .filter { it.backend == TweakBackend.DEVICE_CONFIG_OVERRIDE }
            .map { "${it.namespace}:${it.key}" }
            .toSet()

        snap.deviceConfigValues.forEach { (compoundKey, value) ->
            val ns = compoundKey.substringBefore(":")
            val key = compoundKey.substringAfter(":")
            sb.appendLine("cmd device_config clear_override $ns $key 2>/dev/null")
            if (compoundKey !in overrideCompoundKeys && !value.isNullOrBlank() && value != "null") {
                sb.appendLine("cmd device_config put $ns $key '$value'")
                count++
            }
        }
        // Clear AdServices, telemetry & profiler overrides cleanly on full restore
        ADSERVICES_FLAGS.forEach { (flag, _) ->
            sb.appendLine("cmd device_config clear_override adservices $flag 2>/dev/null")
        }
        TIMEZONE_LOCATION_FLAGS.forEach { (flag, _) ->
            sb.appendLine("cmd device_config clear_override location $flag 2>/dev/null")
        }
        APF_OFFLOAD_FLAGS.forEach { (flag, _) ->
            sb.appendLine("cmd device_config clear_override connectivity $flag 2>/dev/null")
        }
        ODP_TELEMETRY_FLAGS.forEach { (flag, _) ->
            sb.appendLine("cmd device_config clear_override on_device_personalization $flag 2>/dev/null")
        }
        SAFETY_CENTER_FLAGS.forEach { (flag, _) ->
            sb.appendLine("cmd device_config clear_override privacy $flag 2>/dev/null")
        }
        TELEPHONY_ANOMALY_FLAGS.forEach { (flag, _) ->
            sb.appendLine("cmd device_config clear_override telephony $flag 2>/dev/null")
        }
        listOf(
            "interaction_jank_monitor" to "enabled",
            "latency_tracker" to "enabled",
            "runtime_native_boot" to "disable_lock_profiling",
            "statsd_java" to "include_certificate_hash",
            "autofill" to "android.service.autofill.autofill_w_metrics",
            "textclassifier" to "model_download_manager_enabled",
            "app_hibernation" to "app_hibernation_targets_pre_s_apps",
            "connectivity" to "dhcp_rapid_commit_enabled",
            "connectivity" to "dhcp_init_reboot_enabled",
            "connectivity" to "ipclient_accept_ra_min_lft",
            "connectivity" to "ipclient_apf_counter_polling_interval_secs",
            "media" to "media_metrics_mode",
            "wifi" to "abnormal_connection_failure_bugreport_enabled",
            "storage_native_boot" to "smart_idle_maint_period"
        ).forEach { (ns, flag) ->
            sb.appendLine("cmd device_config clear_override $ns $flag 2>/dev/null")
        }
        // Only fall back for legacy backups lacking these companion keys
        if (!snap.settingsValues.containsKey("global:smart_replies_in_notifications_flags")) {
            sb.appendLine("_cur_sr=\$(settings get global smart_replies_in_notifications_flags 2>/dev/null)")
            sb.appendLine("if echo \"\$_cur_sr\" | grep -q 'enabled=false'; then settings put global smart_replies_in_notifications_flags \"\$(echo \"\$_cur_sr\" | sed 's/enabled=false/enabled=true/g')\"; fi")
        }
        if (!snap.settingsValues.containsKey("secure:voice_interaction_service") &&
            snap.settingsValues["secure:assistant"].isNullOrBlank()
        ) {
            sb.appendLine("settings put secure voice_interaction_service 'com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService'")
        }
        // Restore all contained system daemons + UNUSED_SYSTEM_DAEMONS to default allow + active + remove netpolicy
        // Also ensure com.miui.powerinsight stays healthy in sys-whitelist & allow (prevents BackgroundServiceStartNotAllowedException).
        (listOf(
            "com.xiaomi.xmsf",
            "com.miui.powerinsight",
            "com.google.android.as",
            "com.google.android.as.oss"
        ) + HIDDEN_DAEMONS_LIST + AppContainmentRepository.UNUSED_SYSTEM_DAEMONS).distinct().forEach { pkg ->
            sb.appendLine("cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow 2>/dev/null")
            sb.appendLine("cmd appops set $pkg WAKE_LOCK allow 2>/dev/null")
            sb.appendLine("cmd appops set $pkg 10008 allow 2>/dev/null")
            sb.appendLine("cmd appops set $pkg SCHEDULE_EXACT_ALARM default 2>/dev/null")
            sb.appendLine("am set-standby-bucket $pkg active 2>/dev/null")
            sb.appendLine("_uid=\$(dumpsys package $pkg 2>/dev/null | grep -m1 -oE '(userId|appId)=[0-9]+' | sed 's/.*=//')")
            sb.appendLine("if [ -n \"\$_uid\" ]; then cmd netpolicy remove restrict-background-blacklist \"\$_uid\" 2>/dev/null; fi")
        }
        listOf("com.xiaomi.xmsf", "com.xiaomi.discover", "com.milink.service", "com.xiaomi.aicr").forEach { pkg ->
            sb.appendLine("cmd deviceidle whitelist +$pkg 2>/dev/null")
        }
        sb.appendLine("cmd deviceidle sys-whitelist +com.miui.powerinsight ${SYS_WHITELIST_BLOAT.joinToString(" ") { "+$it" }} 2>/dev/null")
        sb.appendLine("cmd content_capture set default-service-enabled 0 true 2>/dev/null")
        sb.appendLine("cmd autofill set default-augmented-service-enabled 0 true 2>/dev/null")
        sb.appendLine("cmd netpolicy set restrict-background false 2>/dev/null")
        sb.appendLine("cmd power set-fixed-performance-mode-enabled false 2>/dev/null")
        sb.appendLine("cmd ssru clear-vip 2>/dev/null")
        sb.appendLine("cmd miui_step_counter_service set-delay 300 2>/dev/null")
        sb.appendLine("cmd miui_step_counter_service set-record-delay 30 2>/dev/null")
        sb.appendLine("settings put secure reduce_bright_colors_activated 0 2>/dev/null")
        sb.appendLine("cmd color_display set-saturation 100 2>/dev/null")
        sb.appendLine("cmd looper_stats enable 2>/dev/null")
        sb.appendLine("dumpsys binder_calls_stats --enable 2>/dev/null")
        sb.appendLine("logcat -G 4M 2>/dev/null")
        snap.propValues.forEach { (key, value) ->
            if (!value.isNullOrBlank()) {
                sb.appendLine("setprop $key '$value'")
                count++
            }
        }
        val res = shell.exec(sb.toString())
        if (res.isSuccess) {
            snapshotManager.clearTrackedVolatileTweaks()
        }
        return if (res.isSuccess) Result.success(count) else Result.failure(RuntimeException(res.stderr))
    }

    fun hasBackup(): Boolean = snapshotManager.hasSnapshot()

    fun backupDate(): String? = snapshotManager.loadSnapshot()?.createdAtIso

    private fun buildFullCommandWithCompanions(tweak: TweakItem, value: String, enableOptimized: Boolean): String {
        val sb = StringBuilder()
        sb.appendLine(buildWriteCommand(tweak, value, enableOptimized))

        when (tweak.id) {
            "adservices_kill_switch" -> {
                ADSERVICES_FLAGS.forEach { (flag, optVal) ->
                    if (flag != tweak.key) {
                        if (enableOptimized) {
                            sb.appendLine("cmd device_config override adservices $flag '$optVal'")
                        } else {
                            sb.appendLine("cmd device_config clear_override adservices $flag")
                        }
                    }
                }
            }
            "timezone_autofill_telemetry_off" -> {
                TIMEZONE_LOCATION_FLAGS.forEach { (flag, optVal) ->
                    if (enableOptimized) {
                        sb.appendLine("cmd device_config override location $flag '$optVal'")
                    } else {
                        sb.appendLine("cmd device_config clear_override location $flag")
                    }
                }
            }
            "smart_replies_off" -> {
                sb.appendLine("_cur_sr=\$(settings get global smart_replies_in_notifications_flags 2>/dev/null)")
                if (enableOptimized) {
                    sb.appendLine("if [ -z \"\$_cur_sr\" ] || [ \"\$_cur_sr\" = \"null\" ]; then")
                    sb.appendLine("  settings put global smart_replies_in_notifications_flags 'enabled=false'")
                    sb.appendLine("elif echo \"\$_cur_sr\" | grep -q 'enabled='; then")
                    sb.appendLine("  settings put global smart_replies_in_notifications_flags \"\$(echo \"\$_cur_sr\" | sed 's/enabled=true/enabled=false/g')\"")
                    sb.appendLine("else")
                    sb.appendLine("  settings put global smart_replies_in_notifications_flags \"enabled=false,\$_cur_sr\"")
                    sb.appendLine("fi")
                } else {
                    sb.appendLine("if echo \"\$_cur_sr\" | grep -q 'enabled='; then")
                    sb.appendLine("  settings put global smart_replies_in_notifications_flags \"\$(echo \"\$_cur_sr\" | sed 's/enabled=false/enabled=true/g')\"")
                    sb.appendLine("fi")
                }
            }
            "disable_digital_assistant" -> {
                val v = if (enableOptimized) "" else "com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService"
                sb.appendLine("settings put secure voice_interaction_service '$v'")
            }
            "phantom_procs_off" -> {
                val legacy = if (enableOptimized) "false" else "true"
                sb.appendLine("settings put global settings_enable_monitor_phantom_procs $legacy")
            }
            "assist_screen_scan_off" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put secure assist_structure_enabled $v")
            }
            "touch_timeouts_fast" -> {
                val v = if (enableOptimized) "250" else "300"
                sb.appendLine("settings put secure multi_press_timeout $v")
            }
            "security_reports" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put secure upload_log_pref $v")
                sb.appendLine("settings put secure upload_debug_log_pref $v")
            }
            "disable_bubbles" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put secure miui_bubbles_notification_switch $v")
            }
            "adaptive_refresh" -> {
                if (enableOptimized) {
                    sb.appendLine("settings put secure miui_refresh_rate 120")
                    sb.appendLine("settings put system user_refresh_rate 120")
                }
            }
            "sys_app_auto_update" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put secure auto_download $v")
                sb.appendLine("settings put secure auto_update $v")
            }
            "smart_illuminate" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put global ambient_tilt_to_wake $v")
                sb.appendLine("settings put global ambient_touch_to_wake $v")
            }
            "screensaver_off" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put secure screensaver_activate_on_dock $v")
            }
            "contain_xmsf" -> {
                val sign = if (enableOptimized) "-" else "+"
                sb.appendLine("cmd deviceidle whitelist ${sign}com.xiaomi.xmsf 2>/dev/null")
                sb.appendLine("_xuid=\$(dumpsys package com.xiaomi.xmsf 2>/dev/null | grep -m1 -oE '(userId|appId)=[0-9]+' | sed 's/.*=//')")
                if (enableOptimized) {
                    sb.appendLine("if [ -n \"\$_xuid\" ]; then cmd netpolicy add restrict-background-blacklist \"\$_xuid\" 2>/dev/null; fi")
                    sb.appendLine("am set-standby-bucket --user 0 com.xiaomi.xmsf 45 2>/dev/null")
                    sb.appendLine("am force-stop com.xiaomi.xmsf 2>/dev/null")
                } else {
                    sb.appendLine("if [ -n \"\$_xuid\" ]; then cmd netpolicy remove restrict-background-blacklist \"\$_xuid\" 2>/dev/null; fi")
                    sb.appendLine("am set-standby-bucket --user 0 com.xiaomi.xmsf 10 2>/dev/null")
                }
            }
            "contain_hidden_daemons" -> {
                val bgMode = if (enableOptimized) "ignore" else "allow"
                val alMode = if (enableOptimized) "ignore" else "default"
                val bkt = if (enableOptimized) "restricted" else "active"
                HIDDEN_DAEMONS_LIST.forEach { d ->
                    sb.appendLine("cmd appops set $d RUN_ANY_IN_BACKGROUND $bgMode 2>/dev/null")
                    sb.appendLine("cmd appops set $d WAKE_LOCK $bgMode 2>/dev/null")
                    sb.appendLine("cmd appops set $d 10008 $bgMode 2>/dev/null")
                    sb.appendLine("cmd appops set $d SCHEDULE_EXACT_ALARM $alMode 2>/dev/null")
                    sb.appendLine("am set-standby-bucket $d $bkt 2>/dev/null")
                    if (enableOptimized) sb.appendLine("am force-stop $d 2>/dev/null")
                }
            }
            "contain_android_as" -> {
                val bgMode = if (enableOptimized) "ignore" else "allow"
                val alMode = if (enableOptimized) "ignore" else "default"
                sb.appendLine("cmd appops set com.google.android.as.oss RUN_ANY_IN_BACKGROUND $bgMode 2>/dev/null")
                sb.appendLine("cmd appops set com.google.android.as.oss WAKE_LOCK $bgMode 2>/dev/null")
                sb.appendLine("cmd appops set com.google.android.as.oss SCHEDULE_EXACT_ALARM $alMode 2>/dev/null")
            }
            "content_capture" -> {
                val ccState = if (enableOptimized) "false" else "true"
                sb.appendLine("cmd content_capture set default-service-enabled 0 $ccState")
            }
            "safety_center_telemetry_off" -> {
                SAFETY_CENTER_FLAGS.forEach { (flag, optVal) ->
                    if (flag != tweak.key) {
                        if (enableOptimized) {
                            sb.appendLine("cmd device_config override privacy $flag '$optVal'")
                        } else {
                            sb.appendLine("cmd device_config clear_override privacy $flag")
                        }
                    }
                }
            }
            "textclassifier_telephony_off" -> {
                TELEPHONY_ANOMALY_FLAGS.forEach { (flag, optVal) ->
                    if (enableOptimized) {
                        sb.appendLine("cmd device_config override telephony $flag '$optVal'")
                    } else {
                        sb.appendLine("cmd device_config clear_override telephony $flag")
                    }
                }
            }
            "bt_third_party_l2cap_off" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put secure SUPPORT_REPORT_BATTERY_L2CAP_FOR_ROM $v")
            }
            "wifi_ra_min_lft_180" -> {
                if (enableOptimized) {
                    sb.appendLine("cmd device_config override connectivity ipclient_apf_counter_polling_interval_secs 600")
                } else {
                    sb.appendLine("cmd device_config clear_override connectivity ipclient_apf_counter_polling_interval_secs")
                }
            }
            "sla_notif" -> {
                val v = if (enableOptimized) "0" else "1"
                sb.appendLine("settings put system link_turbo_mode $v")
            }
            "wifi_apf_v4_offload" -> {
                APF_OFFLOAD_FLAGS.forEach { (flag, optVal) ->
                    if (flag != tweak.key) {
                        if (enableOptimized) {
                            sb.appendLine("cmd device_config override connectivity $flag '$optVal'")
                        } else {
                            sb.appendLine("cmd device_config clear_override connectivity $flag")
                        }
                    }
                }
            }
            "odp_telemetry_kill_switch" -> {
                ODP_TELEMETRY_FLAGS.forEach { (flag, optVal) ->
                    if (flag != tweak.key) {
                        if (enableOptimized) {
                            sb.appendLine("cmd device_config override on_device_personalization $flag '$optVal'")
                        } else {
                            sb.appendLine("cmd device_config clear_override on_device_personalization $flag")
                        }
                    }
                }
            }
            "wifi_bugreport_storage_maint" -> {
                if (enableOptimized) {
                    sb.appendLine("cmd device_config override wifi abnormal_connection_failure_bugreport_enabled false")
                } else {
                    sb.appendLine("cmd device_config clear_override wifi abnormal_connection_failure_bugreport_enabled")
                }
            }
        }
        return sb.toString().trim()
    }

    private fun buildWriteCommand(tweak: TweakItem, value: String, enableOptimized: Boolean): String {
        val escaped = value.replace("'", "'\\''")
        return when (tweak.backend) {
            TweakBackend.SETTINGS_GLOBAL -> {
                if (tweak.id in setOf("dropbox_max_files_100", "am_profiler_throttle", "app_ops_settle_fast", "battery_saver_hardened") && !enableOptimized) {
                    "settings delete global ${tweak.key}"
                } else {
                    "settings put global ${tweak.key} '$escaped'"
                }
            }
            TweakBackend.SETTINGS_SECURE -> {
                if (tweak.id == "content_capture" && !enableOptimized) {
                    "settings delete secure ${tweak.key}"
                } else {
                    "settings put secure ${tweak.key} '$escaped'"
                }
            }
            TweakBackend.SETTINGS_SYSTEM -> "settings put system ${tweak.key} '$escaped'"
            TweakBackend.DEVICE_CONFIG -> "cmd device_config put ${tweak.namespace} ${tweak.key} '$escaped'"
            TweakBackend.DEVICE_CONFIG_OVERRIDE -> {
                if (enableOptimized) {
                    "cmd device_config override ${tweak.namespace} ${tweak.key} '$escaped'"
                } else {
                    "cmd device_config clear_override ${tweak.namespace} ${tweak.key}"
                }
            }
            TweakBackend.SYSPROP -> "setprop ${tweak.key} '$escaped'"
            TweakBackend.DOZE_REMOVE -> {
                val sign = if (enableOptimized) "-" else "+"
                "cmd deviceidle whitelist ${sign}${tweak.key}"
            }
            TweakBackend.APPOPS_CONTAIN -> {
                val bgMode = if (enableOptimized) "ignore" else "allow"
                val alMode = if (enableOptimized) "ignore" else "default"
                """
                cmd appops set ${tweak.key} RUN_ANY_IN_BACKGROUND $bgMode
                cmd appops set ${tweak.key} WAKE_LOCK $bgMode
                cmd appops set ${tweak.key} 10008 $bgMode 2>/dev/null
                cmd appops set ${tweak.key} SCHEDULE_EXACT_ALARM $alMode
                """.trimIndent()
            }
            TweakBackend.SHELL_ACTION -> when (tweak.key) {
                "looper_binder_stats" -> if (enableOptimized) {
                    """
                    cmd looper_stats disable
                    cmd looper_stats reset
                    dumpsys binder_calls_stats --disable
                    dumpsys binder_calls_stats --reset
                    """.trimIndent()
                } else {
                    """
                    cmd looper_stats enable
                    dumpsys binder_calls_stats --enable
                    """.trimIndent()
                }
                "logd_buffer_64k" -> if (enableOptimized) "logcat -G 64K" else "logcat -G 4M"
                "com.android.bluetooth" -> if (enableOptimized) {
                    "cmd package compile -m speed-profile com.android.bluetooth"
                } else {
                    "cmd package compile --reset com.android.bluetooth"
                }
                "autofill_augmented" -> "cmd autofill set default-augmented-service-enabled 0 ${if (enableOptimized) "false" else "true"}"
                "doze_sys_whitelist_bloat" -> {
                    val sign = if (enableOptimized) "-" else "+"
                    "cmd deviceidle sys-whitelist " + SYS_WHITELIST_BLOAT.joinToString(" ") { "$sign$it" }
                }
                "miui_step_counter_throttle" -> if (enableOptimized) {
                    """
                    cmd miui_step_counter_service set-delay 1800
                    cmd miui_step_counter_service set-record-delay 300
                    cmd miui_step_counter_service logging-disable
                    """.trimIndent()
                } else {
                    """
                    cmd miui_step_counter_service set-delay 300
                    cmd miui_step_counter_service set-record-delay 30
                    """.trimIndent()
                }
                else -> "true"
            }
        }
    }
}
