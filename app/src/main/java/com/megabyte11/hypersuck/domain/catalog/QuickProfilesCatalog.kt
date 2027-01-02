package com.megabyte11.hypersuck.domain.catalog

import com.megabyte11.hypersuck.domain.model.MythEntry
import com.megabyte11.hypersuck.domain.model.QuickProfile

object QuickProfilesCatalog {

    val profiles: List<QuickProfile> = listOf(
        QuickProfile(
            id = "post_reboot",
            name = "Re-aplicar tras reiniciar",
            tagline = "Manual: toca aquí tras encender el equipo (${VerifiedTweaksCatalog.postRebootResetIds.size} ajustes que HyperOS 4 borra al reiniciar)",
            badge = "Se restablecen al reiniciar",
            whatItDoesList = listOf(
                "Solo se ejecuta cuando tocas este botón (0 % segundo plano). Re-aplica los ${VerifiedTweaksCatalog.postRebootResetIds.size} ajustes verificados que HyperOS 4 resetea al encender.",
                "Apaga de nuevo enable_ble_broadcast, fastconnect_service_cloud y miao_xiang (que com.xiaomi.bluetooth reescribe al arrancar).",
                "Apaga wifi_wakeup_enabled, misettings_support_repost, odi_captions_volume_ui_enabled, screensaver_activate_on_dock y refuerza disable_voicetrigger.",
                "Re-desacopla Content Capture (3.er candado default-service-enabled=false) y Autofill IA aumentado (default-augmented-service-enabled=false).",
                "Apaga profilers volátiles (looper_stats, binder_calls_stats) y reduce búferes logcat a 64 KiB (logcat -G 64K).",
                "Saca com.xiaomi.discover, com.milink.service y com.xiaomi.aicr de Doze y aplica force-stop a demonios contenidos."
            ),
            whatItDoesNotTouch = "No toca tus juegos, resolución, DPI, Circle to Search, blur visual, sys-whitelist (que ya persiste), grabador de pantalla ni apps protegidas (WhatsApp, Telegram, bancos, BatteryGuru).",
            tweakIds = VerifiedTweaksCatalog.postRebootResetIds,
            runPostRebootCleanup = true
        ),
        QuickProfile(
            id = "daily_max_battery",
            name = "Plan Maestro Batería + Fluidez",
            tagline = "${VerifiedTweaksCatalog.masterProfileIds.size} claves verificadas + contención + TRIM",
            badge = "COMPLETO",
            whatItDoesList = listOf(
                "Guarda primero un Backup JSON automático de tus valores originales si aún no existe.",
                "Aplica ${VerifiedTweaksCatalog.masterProfileIds.size} ajustes verificados: BLE/Offline Find, Xiaomi GNSS GPO v4, filtro Wi-Fi RA 180 s + sondeo APF 600 s, LinkTurbo OFF, 12 overrides AdServices + 6 ODP, MediaMetrics OFF, DropBox 100, Smart Idle UFS 4 h, contadores internos OFF, logd 64 KiB, loteo de podómetro y táctil 250 ms.",
                "Contiene 8 demonios ocultos (incl. securityadd ads/analytics) con Auto-Inicio Xiaomi 10008 + netpolicy, y saca 4 bloatwares de Doze sys-whitelist (incl. updater).",
                "Contiene apps drenadoras con appops + 10008 + Doze whitelist + cortafuegos kernel netpolicy sin forzar cierre a apps en Dormida (deja actuar al freezer nativo y greezer).",
                "Ejecuta fstrim y pm art cleanup para mantener la latencia del almacenamiento flash en rango óptimo."
            ),
            whatItDoesNotTouch = "NO desactiva blur visual, NO bloquea Rodea para buscar (Circle to Search), NO apaga el Asistente ni Live Caption, NO toca xmsf, Joyose/PowerKeeper/GMS ni el Grabador de Pantalla nativo.",
            tweakIds = VerifiedTweaksCatalog.masterProfileIds,
            runPostRebootCleanup = true,
            runStrictContainment = true,
            runStorageTrim = true
        ),
        QuickProfile(
            id = "clean_telemetry_only",
            name = "Solo Privacidad y Cero Escaneos",
            tagline = "Corta BLE pasivo, AdServices y telemetría Xiaomi sin tocar apps",
            badge = "LIGERO",
            whatItDoesList = listOf(
                "Apaga los 15 escaneos BLE/Offline Find/XiaoAi/TV/Gafas/AirPods verificados en HyperOS 4.",
                "Aplica los 12 kill switches sticky de AdServices / Privacy Sandbox / Cobalt + 6 flags residuales ODP.",
                "Corta send_action_app_error (Global + Secure), MediaMetrics (statsd), DropBox (100 entradas), reportes de seguridad, quality_service, smart_replies y misettings_repost.",
                "Desactiva Content Capture, Live Captions residente, Feed de noticias, Perfetto y reduce logcat a errores (E)."
            ),
            whatItDoesNotTouch = "No restringe apps de usuario, no modifica pantalla/blur ni Circle to Search ni juegos.",
            tweakIds = VerifiedTweaksCatalog.allTweaks
                .filter { it.includeInMasterProfile && it.category.name in listOf("BLE_ECOSYSTEM", "TELEMETRY_AI") }
                .map { it.id }
        )
    )
}

object MythsCatalog {

    val myths: List<MythEntry> = listOf(
        MythEntry(
            claim = "device_idle_constants (Doze agresivo de XDA con idle_to=300000)",
            verdict = "EMPEORA BATERÍA",
            explanation = "HyperOS 4 ya entra en Deep Doze a los 15 s (inactive_to=15s) y duerme 1 hora; forzar idle_to=300000 despierta el teléfono 12× más seguido en reposo."
        ),
        MythEntry(
            claim = "Desinstalar com.xiaomi.xmsf, Joyose o PowerKeeper da más FPS y batería",
            verdict = "PELIGROSO / BOOTLOOP",
            explanation = "Desinstalar xmsf puede causar bootloop en rodin (solo es seguro contenerlo con appops). Quitar Joyose/PowerKeeper rompe Game Turbo, 60–120 Hz y control térmico de 44 °C."
        ),
        MythEntry(
            claim = "settings put global cpu_boost / gpu_boost / touch_sampling_rate / speed_mode 1",
            verdict = "PLACEBO PURO",
            explanation = "Claves inventadas por scripts virales sin ningún lector en el kernel Linux 6.6 ni en TurboSched v2 de HyperOS 4."
        ),
        MythEntry(
            claim = "setprop debug.hwui.renderer skiavk mejora gráficos en POCO X7 Pro",
            verdict = "REDUNDANTE / VOLÁTIL",
            explanation = "ro.hwui.use_vulkan=true ya viene activo de fábrica para HWUI en Dimensity 8400-Ultra y las propiedades debug.* se borran al reiniciar."
        ),
        MythEntry(
            claim = "cmd power set-fixed-performance-mode-enabled true para uso diario",
            verdict = "SOLO BENCHMARK",
            explanation = "No salta los cortes térmicos de 44 °C/85 °C; solo calienta más el SoC y dispara el consumo si no usas cooler activo."
        ),
        MythEntry(
            claim = "Restringir PowerKeeper porque 'despierta demasiado la CPU'",
            verdict = "MITO EN HYPEROS 4",
            explanation = "En auditoría real en HyperOS 4.0.2.0, PowerKeeper registró 0 wakeups en 214 alarmas (no despierta el equipo dormido). Bloquearlo puede descontrolar refresco y térmicas."
        ),
        MythEntry(
            claim = "cmd tare ahorra batería en HyperOS 4",
            verdict = "NO EXISTE EN HYPEROS",
            explanation = "Probado en vivo en POCO X7 Pro: el servicio TARE está desactivado porque Xiaomi usa PowerKeeper + Millet."
        ),
        MythEntry(
            claim = "device_config set_sync_disabled_for_tests persistent",
            verdict = "RIESGOSO (USA OVERRIDE)",
            explanation = "Congela todas las actualizaciones globales de Phenotype. En Android 17 lo correcto es 'device_config override' (sticky solo para los flags que tocas)."
        ),
        MythEntry(
            claim = "Quitar Facebook Services / Link to Windows / Updater con 'deviceidle whitelist -'",
            verdict = "USA SYS-WHITELIST",
            explanation = "Los paquetes en sysconfig 'system,' ignoran 'deviceidle whitelist -' sin root. En Android 17 HyperSuck usa 'cmd deviceidle sys-whitelist -<pkg>' (verificado en vivo) solo sobre los 4 bloat seguros."
        ),
        MythEntry(
            claim = "Sacar com.miui.powerinsight de sys-whitelist o restringirlo en segundo plano",
            verdict = "CAUSA CRASHES",
            explanation = "PIApplication.onCreate() llama startService(DataCollectService) al despertar; sin sys-whitelist, Android 17 mata el proceso con BackgroundServiceStartNotAllowedException y muestra diálogos de error recurrentes."
        ),
        MythEntry(
            claim = "setprop persist.sys.enable_miui_coredump / perfdebug / computility sin root",
            verdict = "BLOQUEADO SELINUX",
            explanation = "Sin root (uid=2000) SELinux rechaza estas propiedades; modificarlas requiere root o explotar servicios OEM inseguros."
        ),
        MythEntry(
            claim = "debug.sf.hw=1 / windowsmgr.max_events_per_sec=300",
            verdict = "PLACEBO OBSOLETO",
            explanation = "Propiedades de Android 4 ignoradas por completo en Android 17."
        ),
        MythEntry(
            claim = "Poner Google Play Services (GMS) en bucket restricted o appops ignore",
            verdict = "ROMPE APPS",
            explanation = "Retrasa notificaciones push de WhatsApp/Telegram y rompe validaciones de Nequi, Nu, Google Wallet y Play Integrity."
        ),
        MythEntry(
            claim = "Apagar 'Optimización de MIUI/HyperOS' en Desarrollador",
            verdict = "ROMPE PERMISOS",
            explanation = "Desordena permisos, ventanas flotantes, menú compartir y gestión de memoria."
        ),
        MythEntry(
            claim = "cmd package compile --compile-layouts",
            verdict = "ELIMINADO ANDROID 17",
            explanation = "Opción eliminada en Android 17 (devuelve Unknown option: --compile-layouts)."
        ),
        MythEntry(
            claim = "cmd wifi force-low-latency-mode enabled",
            verdict = "BLOQUEADO SIN ROOT",
            explanation = "Android rechaza Uid 2000 (Shizuku/ADB) con SecurityException para forzar baja latencia Wi-Fi."
        ),
        MythEntry(
            claim = "device_config override game_overlay / runtime_native / appsearch / aicore",
            verdict = "BLOQUEADO ALLOWLIST",
            explanation = "Android 17 bloquea flags fuera de allowlist con SecurityException ('must add flag to the allowlist')."
        ),
        MythEntry(
            claim = "device_config override activity_manager use_compaction true",
            verdict = "IGNORADO HYPEROS 4",
            explanation = "Aunque device_config lo acepta, dumpsys activity mantiene use_compaction=false bajo la gestión de memoria de HyperOS."
        ),
        MythEntry(
            claim = "settings put system deviceLevelList v:1,c:1,g:1",
            verdict = "CENTRO DE CONTROL GRIS",
            explanation = "No activa modo negro ni transparencia limpia: cae al respaldo de gama baja de HyperOS y vuelve gris sólido el Centro de Control."
        ),
        MythEntry(
            claim = "settings put global wifi_suspend_optimizations_enabled 1",
            verdict = "PLACEBO ANDROID 17",
            explanation = "Clave heredada deprecada desde Android 10 y ausente en el stack Wi-Fi moderno de HyperOS 4 (solo crea una fila huérfana sin efecto)."
        ),
        MythEntry(
            claim = "Updatable Game Driver (UGD) cuando SUPPORT_UGD=false / stub 8 KB",
            verdict = "NATIVO EN /VENDOR",
            explanation = "En POCO X7 Pro (OS4.0.2.0) SUPPORT_UGD=false y el APK GpuGameDriver es un stub vacío de 8.6 KB: Mali-G720 ya usa el driver nativo de /vendor directamente."
        ),
        MythEntry(
            claim = "PowerModeSettings (persist.sys.aries.power_profile) y dhcp_rapid_commit_enabled",
            verdict = "PLACEBO ELIMINADO",
            explanation = "Auditoría DEX en OS4.0.2.0 confirmó 0 lectores para persist.sys.aries.power_profile (herencia del Xiaomi Mi 2 de 2012) y 0 referencias para dhcp_rapid_commit_enabled en NetworkStack Android 17. Usa el menú real de Batería (PowerCenter) para Modo ultimate / Balanceado."
        ),
        MythEntry(
            claim = "cmd activity compact system",
            verdict = "SIN EFECTO HYPEROS 4",
            explanation = "Verificado en vivo mediante /proc/vmstat en HyperOS 4: pswpout, compact_migrate_scanned y compact_free_scanned movieron 0 páginas porque use_compaction=false bajo la gestión de memoria nativa."
        )
    )
}
