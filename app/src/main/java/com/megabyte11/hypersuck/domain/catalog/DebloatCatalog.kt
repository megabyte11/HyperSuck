package com.megabyte11.hypersuck.domain.catalog

import com.megabyte11.hypersuck.domain.model.DebloatEntry
import com.megabyte11.hypersuck.domain.model.DebloatTier

/**
 * Curated, crash-loop-free Debloat catalog for HyperOS 2/3/4 (Global / POCO / Redmi / Xiaomi).
 * Zero placebo /overlay/ RROs. Every single entry documents explicitly what it affects or breaks.
 */
object DebloatCatalog {

    val entries: List<DebloatEntry> = listOf(
        // ==================== GREEN · 100 % SAFE (30 PACKAGES) ====================
        DebloatEntry(
            packageName = "com.miui.msa.global",
            name = "MSA (MIUI System Ads)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Motor principal de anuncios dentro de las apps del sistema de HyperOS.",
            ecosystemWarning = "No rompe nada útil. Elimina anuncios nativos y ahorra datos/batería."
        ),
        DebloatEntry(
            packageName = "com.miui.analytics",
            name = "Xiaomi Analytics",
            tier = DebloatTier.SAFE,
            whatItDoes = "Demonio de recolección de telemetría y estadísticas de uso.",
            ecosystemWarning = "No rompe nada. Mejora privacidad y reduce actividad en 2.º plano."
        ),
        DebloatEntry(
            packageName = "com.miui.daemon",
            name = "MIUI Daemon",
            tier = DebloatTier.SAFE,
            whatItDoes = "Servicio oculto de diagnóstico y métricas del sistema.",
            ecosystemWarning = "No rompe nada en ROM Global."
        ),
        DebloatEntry(
            packageName = "com.miui.bugreport",
            name = "Informes de Errores Xiaomi",
            tier = DebloatTier.SAFE,
            whatItDoes = "Recopila y sube logs de errores del sistema a servidores de Xiaomi.",
            ecosystemWarning = "Solo quita el generador de reportes de fallos de Xiaomi; no afecta la estabilidad."
        ),
        DebloatEntry(
            packageName = "com.miui.miservice",
            name = "Servicios y Comentarios",
            tier = DebloatTier.SAFE,
            whatItDoes = "App de soporte y envío de feedback a Xiaomi.",
            ecosystemWarning = "No rompe nada del sistema; solo quita la opción 'Comentarios' de Ajustes."
        ),
        DebloatEntry(
            packageName = "com.miui.yellowpage",
            name = "Páginas Amarillas Xiaomi",
            tier = DebloatTier.SAFE,
            whatItDoes = "Identificador comercial de números heredado de MIUI China.",
            ecosystemWarning = "No afecta llamadas ni el identificador de spam de Google Teléfono."
        ),
        DebloatEntry(
            packageName = "com.miui.hybrid",
            name = "Quick Apps (Hybrid)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Motor de mini-apps web sin instalación de Xiaomi.",
            ecosystemWarning = "No rompe apps normales ni Play Store."
        ),
        DebloatEntry(
            packageName = "com.miui.hybrid.accessory",
            name = "Accesorio Quick Apps",
            tier = DebloatTier.SAFE,
            whatItDoes = "Complemento en segundo plano de Quick Apps.",
            ecosystemWarning = "No rompe ninguna función útil."
        ),
        DebloatEntry(
            packageName = "com.miui.thirdappassistant",
            name = "Third App Assistant",
            tier = DebloatTier.SAFE,
            whatItDoes = "Asistente oculto de recomendaciones y telemetría de apps de terceros.",
            ecosystemWarning = "No rompe ninguna app instalada."
        ),
        DebloatEntry(
            packageName = "com.miui.android.fashiongallery",
            name = "Carrusel de Fondos (Glance)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Cambia el fondo de bloqueo por noticias y anuncios en segundo plano.",
            ecosystemWarning = "Quita solo el carrusel promocional; tus fondos normales siguen intactos."
        ),
        DebloatEntry(
            packageName = "com.miui.global.minusscreen",
            name = "Bóveda de Apps (App Vault)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Pantalla -1 de noticias y widgets promocionales a la izquierda del inicio.",
            ecosystemWarning = "No afecta el launcher ni widgets del escritorio principal."
        ),
        DebloatEntry(
            packageName = "com.miui.videoplayer",
            name = "Mi Video",
            tier = DebloatTier.SAFE,
            whatItDoes = "Reproductor con anuncios y notificaciones frecuentes de Xiaomi.",
            ecosystemWarning = "La Galería sigue reproduciendo videos normal (o usa VLC / MX Player)."
        ),
        DebloatEntry(
            packageName = "com.miui.player",
            name = "Mi Música",
            tier = DebloatTier.SAFE,
            whatItDoes = "Reproductor de música preinstalado con anuncios y recomendaciones.",
            ecosystemWarning = "No afecta Spotify, YouTube Music ni otros reproductores."
        ),
        DebloatEntry(
            packageName = "com.android.browser",
            name = "Mi Browser (Clásico)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Navegador nativo de Xiaomi con feed de noticias y telemetría.",
            ecosystemWarning = "No afecta Chrome, Brave ni Firefox."
        ),
        DebloatEntry(
            packageName = "com.mi.globalbrowser",
            name = "Mi Browser Global",
            tier = DebloatTier.SAFE,
            whatItDoes = "Navegador global de Xiaomi con notificaciones promocionales.",
            ecosystemWarning = "Asegúrate de tener otro navegador (Chrome/Brave) antes de quitarlo."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.mipicks",
            name = "GetApps (Tienda Xiaomi)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Tienda alternativa de Xiaomi con notificaciones de anuncios.",
            ecosystemWarning = "No afecta Google Play Store ni el Actualizador de Apps del Sistema."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.glgm",
            name = "Game Center Xiaomi",
            tier = DebloatTier.SAFE,
            whatItDoes = "Portal promocional de juegos (NO es Game Turbo).",
            ecosystemWarning = "Quitarlo NO afecta Game Turbo ni WildBoost."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.payment",
            name = "Mi Coin / Pagos Xiaomi",
            tier = DebloatTier.SAFE,
            whatItDoes = "Servicio de monedas virtuales de la tienda de temas china/global.",
            ecosystemWarning = "No afecta Google Wallet, NFC ni pagos bancarios."
        ),
        DebloatEntry(
            packageName = "com.mipay.wallet.in",
            name = "Mi Pay / Mi Credit (Stub)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Servicio financiero regional preinstalado de Xiaomi.",
            ecosystemWarning = "No afecta Google Wallet ni tus apps bancarias."
        ),
        DebloatEntry(
            packageName = "com.android.bookmarkprovider",
            name = "Bookmark Provider",
            tier = DebloatTier.SAFE,
            whatItDoes = "Proveedor heredado de marcadores de navegadores antiguos.",
            ecosystemWarning = "No afecta a Chrome, Brave ni navegadores modernos."
        ),
        DebloatEntry(
            packageName = "com.android.dreams.phototable",
            name = "Salvapantallas Photo Table",
            tier = DebloatTier.SAFE,
            whatItDoes = "Salvapantallas clásico de fotos en base de carga.",
            ecosystemWarning = "No rompe nada; no afecta el Always-On Display (AOD)."
        ),
        DebloatEntry(
            packageName = "com.android.dreams.basic",
            name = "Salvapantallas Básicos",
            tier = DebloatTier.SAFE,
            whatItDoes = "Salvapantallas genérico de colores al cargar.",
            ecosystemWarning = "No rompe nada ni afecta el AOD."
        ),
        DebloatEntry(
            packageName = "com.google.android.partnersetup",
            name = "Google Partner Setup",
            tier = DebloatTier.SAFE,
            whatItDoes = "Asistente usado solo durante la primera configuración del equipo nuevo.",
            ecosystemWarning = "Innecesario tras configurar el teléfono; no afecta Google Play."
        ),
        DebloatEntry(
            packageName = "com.google.android.feedback",
            name = "Agente de Comentarios Google",
            tier = DebloatTier.SAFE,
            whatItDoes = "Envía capturas y reportes cuando una app de Google se cierra.",
            ecosystemWarning = "No afecta el funcionamiento de ninguna app de Google."
        ),
        DebloatEntry(
            packageName = "com.google.android.safetycore",
            name = "Android System SafetyCore",
            tier = DebloatTier.SAFE,
            whatItDoes = "Clasificador local de imágenes en segundo plano de Google.",
            ecosystemWarning = "Solo desactiva el filtro local de contenido sensible en Google Mensajes."
        ),
        DebloatEntry(
            packageName = "com.facebook.services",
            name = "Facebook Services",
            tier = DebloatTier.SAFE,
            whatItDoes = "Servicio oculto de actualización silenciosa de Meta.",
            ecosystemWarning = "No rompe Facebook, Instagram ni WhatsApp."
        ),
        DebloatEntry(
            packageName = "com.facebook.system",
            name = "Facebook App Installer",
            tier = DebloatTier.SAFE,
            whatItDoes = "Instalador silencioso preinstalado de Meta.",
            ecosystemWarning = "No rompe ninguna app de Meta."
        ),
        DebloatEntry(
            packageName = "com.facebook.appmanager",
            name = "Facebook App Manager",
            tier = DebloatTier.SAFE,
            whatItDoes = "Gestor en segundo plano de Meta.",
            ecosystemWarning = "No rompe ninguna app de Meta."
        ),
        DebloatEntry(
            packageName = "com.amazon.appmanager",
            name = "Amazon App Manager",
            tier = DebloatTier.SAFE,
            whatItDoes = "Stub promocional preinstalado de Amazon.",
            ecosystemWarning = "No rompe la app de Amazon Compras ni Prime Video."
        ),
        DebloatEntry(
            packageName = "cn.wps.xiaomi.abroad.lite",
            name = "Mi Doc Viewer (WPS Lite)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Visor de documentos WPS preinstalado con anuncios.",
            ecosystemWarning = "Solo quita el visor integrado; puedes abrir PDFs/Docs con Google Drive u otra app."
        ),
        DebloatEntry(
            packageName = "android.autoinstalls.config.Xiaomi.model",
            name = "Auto-Instalador Inicial Xiaomi",
            tier = DebloatTier.SAFE,
            whatItDoes = "Configura descargas automáticas de apps promocionales tras el primer inicio.",
            ecosystemWarning = "Ninguno en uso diario tras la configuración inicial."
        ),
        DebloatEntry(
            packageName = "com.android.providers.partnerbookmarks",
            name = "Marcadores de Socio",
            tier = DebloatTier.SAFE,
            whatItDoes = "Provee marcadores patrocinados de operadores/socios en navegadores.",
            ecosystemWarning = "Ninguno; tus marcadores personales no se tocan."
        ),
        DebloatEntry(
            packageName = "com.android.traceur",
            name = "Trazas del Sistema (Traceur)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Herramienta interna de captura de rendimiento Perfetto/systrace para desarrolladores.",
            ecosystemWarning = "Ninguno en uso diario."
        ),
        DebloatEntry(
            packageName = "com.android.egg",
            name = "Huevo de Pascua Android",
            tier = DebloatTier.SAFE,
            whatItDoes = "Minijuego oculto al tocar repetidamente la versión de Android en Ajustes.",
            ecosystemWarning = "Ninguno; solo es el minijuego easter egg."
        ),
        DebloatEntry(
            packageName = "com.android.microdroid.empty_payload",
            name = "Carga Virtual Microdroid",
            tier = DebloatTier.SAFE,
            whatItDoes = "Payload de ejemplo vacío para la máquina virtual Microdroid.",
            ecosystemWarning = "Ninguno en uso diario."
        ),
        DebloatEntry(
            packageName = "com.jiiov.fingerprint_factorytest",
            name = "Test Fábrica Huella (JIIOV)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Aplicación residual de diagnóstico biométrico de fábrica (/odm/app/JVFactoryTest).",
            ecosystemWarning = "100 % seguro; no afecta el lector de huella normal."
        ),
        DebloatEntry(
            packageName = "com.mediatek.engineermode",
            name = "Modo Ingeniería MediaTek",
            tier = DebloatTier.SAFE,
            whatItDoes = "Suite interna MTK con 21 servicios y 10 receptores de arranque.",
            ecosystemWarning = "Solo desactiva el menú oculto *#*#3646633#*#*."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.ugd",
            name = "Stub Updatable Game Driver",
            tier = DebloatTier.SAFE,
            whatItDoes = "Paquete vacío de 25 KB sin servicios ni código activo (el SoC usa el driver nativo de /vendor).",
            ecosystemWarning = "100 % seguro."
        ),
        DebloatEntry(
            packageName = "com.android.webapp.service",
            name = "Servicio WebApps del Sistema",
            tier = DebloatTier.SAFE,
            whatItDoes = "Servicio auxiliar para instalar mini-aplicaciones web del navegador nativo.",
            ecosystemWarning = "Seguro si usas Chrome, Brave, Firefox u otros navegadores."
        ),
        DebloatEntry(
            packageName = "com.bsp.catchlog",
            name = "Capturador de Logs BSP",
            tier = DebloatTier.SAFE,
            whatItDoes = "Recopila registros de bajo nivel del Board Support Package (hardware).",
            ecosystemWarning = "Ninguno; libera escritura y despertadores de diagnóstico."
        ),
        DebloatEntry(
            packageName = "com.debug.loggerui",
            name = "DebugLoggerUI (MediaTek)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Interfaz y demonio de depuración para capturar logs de módem/kernel MTK.",
            ecosystemWarning = "Ninguno; ahorra RAM y ciclos en segundo plano."
        ),
        DebloatEntry(
            packageName = "com.android.devicediagnostics",
            name = "Device Diagnostics (AOSP)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Herramienta del sistema para pruebas y diagnóstico de fábrica (appId no-UID1000).",
            ecosystemWarning = "Seguro suspender o quitar; sin dependencias de arranque ni impacto diario."
        ),
        DebloatEntry(
            packageName = "com.google.android.adservices.api",
            name = "Google Privacy Sandbox / AdServices",
            tier = DebloatTier.SAFE,
            whatItDoes = "API publicitaria de Google para medir anuncios y temas de interés.",
            ecosystemWarning = "Ninguno en apps ni en Play Store."
        ),
        DebloatEntry(
            packageName = "com.google.android.ondevicepersonalization.services",
            name = "Personalización On-Device (Anuncios)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Analiza preferencias localmente para segmentación publicitaria.",
            ecosystemWarning = "Ninguno; mejora la privacidad sin romper apps."
        ),
        DebloatEntry(
            packageName = "com.google.android.federatedcompute",
            name = "Aprendizaje Federado Google",
            tier = DebloatTier.SAFE,
            whatItDoes = "Entrenamiento distribuido de modelos de telemetría de Google en reposo.",
            ecosystemWarning = "Ninguno; evita cómputo y red en segundo plano."
        ),
        DebloatEntry(
            packageName = "com.google.android.gms.location.history",
            name = "Historial de Ubicación Heredado",
            tier = DebloatTier.SAFE,
            whatItDoes = "Módulo heredado de seguimiento continuo del historial de ubicaciones.",
            ecosystemWarning = "GPS y Google Maps funcionan normal; solo detiene el historial antiguo."
        ),
        DebloatEntry(
            packageName = "com.google.android.as.oss",
            name = "Private Compute Services",
            tier = DebloatTier.SAFE,
            whatItDoes = "Puente de red para descargar modelos IA de Android System Intelligence.",
            ecosystemWarning = "Solo deja de actualizar modelos locales de Live Caption."
        ),
        DebloatEntry(
            packageName = "com.mi.globalminusscreen",
            name = "Bóveda de Aplicaciones (App Vault)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Pantalla izquierda del launcher con widgets promocionales, clima y noticias.",
            ecosystemWarning = "Quita esa pantalla lateral (-1) del launcher; puedes usar Google Discover o desactivarla."
        ),
        DebloatEntry(
            packageName = "com.mi.appfinder",
            name = "Buscador Global Xiaomi (App Finder)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Motor de búsqueda interna con sugerencias online de la tienda.",
            ecosystemWarning = "El cajón de apps de POCO Launcher conserva su buscador local."
        ),
        DebloatEntry(
            packageName = "com.miui.misightservice",
            name = "Telemetría MiSight",
            tier = DebloatTier.SAFE,
            whatItDoes = "Recopila diagnósticos de fallos y métricas de estabilidad para Xiaomi.",
            ecosystemWarning = "Ninguno en el uso diario."
        ),
        DebloatEntry(
            packageName = "com.miui.audiomonitor",
            name = "Monitor de Audio MIUI",
            tier = DebloatTier.SAFE,
            whatItDoes = "Servicio interno de diagnóstico y captura de métricas de audio.",
            ecosystemWarning = "Ninguno; el sonido, llamadas y Bluetooth siguen igual."
        ),
        DebloatEntry(
            packageName = "com.miui.vsimcore",
            name = "Roaming Virtual Xiaomi (vSIM)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Infraestructura para planes de datos virtuales de Xiaomi en viajes internacionales.",
            ecosystemWarning = "Ninguno; tus tarjetas SIM y eSIM físicas funcionan normal."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.barrage",
            name = "Notificaciones Flotantes (Barrage)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Muestra mensajes desplazándose sobre juegos o videos (estilo danmaku).",
            ecosystemWarning = "Solo quita las burbujas flotantes danmaku; tus notificaciones normales siguen intactas."
        ),
        DebloatEntry(
            packageName = "com.mediatek.atmwifimeta",
            name = "Prueba de Fábrica WiFi MediaTek",
            tier = DebloatTier.SAFE,
            whatItDoes = "Herramienta META de calibración en línea de producción MediaTek.",
            ecosystemWarning = "Ninguno; el Wi-Fi del sistema sigue intacto."
        ),
        DebloatEntry(
            packageName = "com.mediatek.lbs.em2.ui",
            name = "Modo Ingeniero GPS MediaTek",
            tier = DebloatTier.SAFE,
            whatItDoes = "Interfaz de pruebas de laboratorio para el receptor GNSS.",
            ecosystemWarning = "Ninguno; el GPS funciona con total normalidad."
        ),
        DebloatEntry(
            packageName = "com.mediatek.location.mtkgeofence",
            name = "Geocercas GPS MediaTek",
            tier = DebloatTier.SAFE,
            whatItDoes = "Servicio de geocercas propietario MTK redundante frente a Google Location.",
            ecosystemWarning = "Ninguno en mapas ni apps de transporte."
        ),
        DebloatEntry(
            packageName = "com.mediatek.mdmconfig",
            name = "Configurador Módem MediaTek",
            tier = DebloatTier.SAFE,
            whatItDoes = "Herramienta de diagnóstico de parámetros de radio para pruebas.",
            ecosystemWarning = "Ninguno; los datos móviles y 5G funcionan normal."
        ),
        DebloatEntry(
            packageName = "com.mediatek.mdmlsample",
            name = "Telemetría Módem MediaTek (MDML)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Muestreador de logs de radio y telefonía para depuración de ingeniería.",
            ecosystemWarning = "Ninguno en llamadas ni red móvil."
        ),
        DebloatEntry(
            packageName = "com.google.mainline.adservices",
            name = "Mainline AdServices (Metapaquete)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Metapaquete Mainline de Google Privacy Sandbox / AdServices.",
            ecosystemWarning = "Ninguno en Play Store, pagos ni apps diarias."
        ),
        DebloatEntry(
            packageName = "com.google.mainline.telemetry",
            name = "Mainline Telemetría Google",
            tier = DebloatTier.SAFE,
            whatItDoes = "Metapaquete Mainline encargado de recopilar telemetría de módulos Google.",
            ecosystemWarning = "Ninguno en uso diario ni actualizaciones OTA."
        ),
        DebloatEntry(
            packageName = "com.goodix.fingerprint.setting",
            name = "Calibración Fábrica Goodix",
            tier = DebloatTier.SAFE,
            whatItDoes = "Utilidad de calibración de fábrica para el lector de huella Goodix (/odm/app/goodix_sz_rodin).",
            ecosystemWarning = "100 % seguro; el sensor de huella normal funciona con el driver de /vendor."
        ),
        DebloatEntry(
            packageName = "com.mi.globallayout",
            name = "Diseño Inicial Promocional HyperOS",
            tier = DebloatTier.SAFE,
            whatItDoes = "Distribuye carpetas y accesos promocionales del escritorio durante la configuración inicial.",
            ecosystemWarning = "Innecesario tras el primer arranque; no afecta tu escritorio actual."
        ),
        DebloatEntry(
            packageName = "com.mediatek.ygps",
            name = "Utilidad YGPS MediaTek",
            tier = DebloatTier.SAFE,
            whatItDoes = "App de diagnóstico de satélites usada en test de fábrica.",
            ecosystemWarning = "Ninguno; Google Maps y Waze siguen igual."
        ),
        DebloatEntry(
            packageName = "com.wdstechnology.android.kryten",
            name = "Aprovisionamiento Operador (Kryten)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Cliente heredado OMA DM para mensajes automáticos de configuración APN.",
            ecosystemWarning = "Ninguno; los APN ya configurados se conservan."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.mtb",
            name = "ModemTestBox Xiaomi",
            tier = DebloatTier.SAFE,
            whatItDoes = "Herramienta interna de laboratorio para pruebas de módem en fábrica.",
            ecosystemWarning = "Ninguno; llamadas, 4G/5G y Wi-Fi funcionan normal."
        ),
        DebloatEntry(
            packageName = "com.mediatek.miravision.ui",
            name = "MiraVision Legacy (MediaTek)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Interfaz antigua de color MediaTek (HyperOS gestiona pantalla con DisplayFeature).",
            ecosystemWarning = "Ninguno; los modos de color nativos de HyperOS siguen intactos."
        ),
        DebloatEntry(
            packageName = "com.android.bluetoothmidiservice",
            name = "Bluetooth MIDI Service",
            tier = DebloatTier.SAFE,
            whatItDoes = "Soporte para instrumentos musicales MIDI inalámbricos por Bluetooth.",
            ecosystemWarning = "Solo quita MIDI musical; audífonos y mandos Bluetooth siguen igual."
        ),
        DebloatEntry(
            packageName = "com.google.android.onetimeinitializer",
            name = "Google OneTime Initializer",
            tier = DebloatTier.SAFE,
            whatItDoes = "Asistente de un solo uso ejecutado solo tras el primer encendido del equipo.",
            ecosystemWarning = "Ninguno tras la configuración inicial."
        ),
        DebloatEntry(
            packageName = "com.android.virtualization.terminal",
            name = "Terminal VM Linux (AVF)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Aplicación experimental de terminal Linux basada en Android Virtualization Framework.",
            ecosystemWarning = "Ninguno si no usas la máquina virtual Linux integrada."
        ),
        DebloatEntry(
            packageName = "com.mediatek.display.pqtuningbridge",
            name = "MediaTek PQ Tuning Bridge",
            tier = DebloatTier.SAFE,
            whatItDoes = "Puente de calibración de calidad de imagen (PQ) usado en fábrica.",
            ecosystemWarning = "Ninguno en el uso diario de pantalla."
        ),
        DebloatEntry(
            packageName = "com.android.apps.tag",
            name = "Etiquetas NFC Legacy (Tag)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Visor AOSP antiguo para etiquetas NFC de texto plano.",
            ecosystemWarning = "No afecta Google Wallet, pagos sin contacto ni lectura NFC de apps modernas."
        ),
        DebloatEntry(
            packageName = "com.android.htmlviewer",
            name = "Visor HTML del Sistema",
            tier = DebloatTier.SAFE,
            whatItDoes = "Visor básico de archivos HTML locales preinstalado en Android.",
            ecosystemWarning = "Ninguno usando un navegador normal (Chrome/Brave/Firefox)."
        ),
        DebloatEntry(
            packageName = "com.android.simappdialog",
            name = "Diálogo Promocional SIM",
            tier = DebloatTier.SAFE,
            whatItDoes = "Ventana emergente de operadores para instalar su app al insertar una SIM.",
            ecosystemWarning = "No afecta llamadas, SMS ni datos móviles."
        ),
        DebloatEntry(
            packageName = "com.google.android.hotspot2.osulogin",
            name = "Passpoint / Hotspot 2.0 Login",
            tier = DebloatTier.SAFE,
            whatItDoes = "Portal de suscripción automática Passpoint para redes Wi-Fi comerciales.",
            ecosystemWarning = "No afecta Wi-Fi normal ni portales cautivos estándar."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.nbu.files",
            name = "Files de Google",
            tier = DebloatTier.SAFE,
            whatItDoes = "Explorador de archivos de Google con tareas de limpieza y análisis en segundo plano (19 jobs en auditoría).",
            ecosystemWarning = "Ninguno si usas otro explorador (ZArchiver, Solid Explorer o Archivos Xiaomi); reinstalable desde Play Store."
        ),
        DebloatEntry(
            packageName = "com.google.ar.core",
            name = "Servicios de Google Play para RA (ARCore)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Motor de realidad aumentada de Google para apps de cámara 3D o medición.",
            ecosystemWarning = "Solo deja de funcionar la vista RA/3D en juegos como Pokémon GO o Google Maps Live View."
        ),
        DebloatEntry(
            packageName = "com.android.musicfx",
            name = "MusicFX (Ecualizador Legacy)",
            tier = DebloatTier.SAFE,
            whatItDoes = "Ecualizador heredado de Android AOSP (HyperOS gestiona el sonido con Dolby Atmos / Efectos Xiaomi).",
            ecosystemWarning = "Ninguno; el audio del sistema, Bluetooth y Dolby Atmos siguen funcionando normal."
        ),
        DebloatEntry(
            packageName = "com.android.avatarpicker",
            name = "Selector de Avatar Android",
            tier = DebloatTier.SAFE,
            whatItDoes = "Interfaz auxiliar para elegir foto de perfil de usuario local en Android.",
            ecosystemWarning = "Solo quita el selector de avatar del menú multiusuario; no afecta tus fotos ni apps."
        ),
        DebloatEntry(
            packageName = "com.android.eyedropper",
            name = "Cuentagotas del Sistema",
            tier = DebloatTier.SAFE,
            whatItDoes = "Herramienta auxiliar AOSP para muestrear colores de pantalla.",
            ecosystemWarning = "Ninguno en uso diario."
        ),
        DebloatEntry(
            packageName = "com.android.sharedstoragebackup",
            name = "Backup Almacenamiento Compartido",
            tier = DebloatTier.SAFE,
            whatItDoes = "Módulo heredado AOSP para respaldos ADB de archivos compartidos.",
            ecosystemWarning = "Ninguno; no afecta copias de Google Drive ni WhatsApp."
        ),

        // ==================== YELLOW · OPTIONAL / ECOSYSTEM (72 PACKAGES) ====================
        DebloatEntry(
            packageName = "com.xiaomi.xmsfkeeper",
            name = "Vigilante XMSF (XMSF Keeper)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Mantiene vivo y reactiva por la fuerza el demonio push Xiaomi (com.xiaomi.xmsf).",
            ecosystemWarning = "Rompe: recuperación automática de MiPush / Buscar Dispositivo si usas servicios push de Xiaomi (FCM/WhatsApp/Telegram siguen igual)."
        ),
        DebloatEntry(
            packageName = "com.milink.service",
            name = "MiLink / HyperConnect Cast",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Proyección inalámbrica a TV, Mi Share y continuidad Xiaomi.",
            ecosystemWarning = "Rompe: proyectar pantalla a TV (Cast) y Mi Share con otros equipos Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.continuity.sdkapp",
            name = "HyperOS Continuity SDK",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Portapapeles compartido y apps continuas entre dispositivos Xiaomi.",
            ecosystemWarning = "Rompe: copiar/pegar y abrir apps entre tu celular y una Xiaomi Pad o PC."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.hypercomm",
            name = "Xiaomi HyperComm",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Llamadas y red compartida dentro del ecosistema HyperOS.",
            ecosystemWarning = "Rompe: contestar llamadas o compartir 5G automáticamente con tablet/laptop Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.mis",
            name = "Xiaomi Interconnectivity (MIS)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Núcleo de descubrimiento cercano del ecosistema Xiaomi.",
            ecosystemWarning = "Rompe: conexión rápida automática con tablets, bocinas o PCs Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.aicr",
            name = "Galería IA (AICR)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Motor IA para borrador mágico, recorte de sujetos y expansión en Galería.",
            ecosystemWarning = "Rompe: Borrador IA y edición inteligente dentro de la Galería de Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.aiservice",
            name = "Xiaomi AI Service",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Servicios auxiliares de HyperAI en segundo plano.",
            ecosystemWarning = "Rompe: funciones nativas de HyperAI (subtítulos/resúmenes IA de Xiaomi)."
        ),
        DebloatEntry(
            packageName = "com.mi.healthglobal",
            name = "Mi Fitness (Salud Global)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App de seguimiento físico y relojes/pulseras Xiaomi.",
            ecosystemWarning = "Rompe: vinculación y datos de Xiaomi Band / Xiaomi Watch."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.discover",
            name = "Actualizador de Apps Sistema",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Descarga actualizaciones de POCO Launcher, Galería y Seguridad.",
            ecosystemWarning = "Rompe: 'Actualizador de aplicaciones del sistema' en Ajustes (mejor congélalo en Apps)."
        ),
        DebloatEntry(
            packageName = "com.miui.cleaner",
            name = "Limpiador Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Módulo limpiador de caché integrado en la app Seguridad.",
            ecosystemWarning = "Rompe: el botón 'Limpiador' dentro de Seguridad (no afecta el resto de Seguridad)."
        ),
        DebloatEntry(
            packageName = "com.google.android.aicore",
            name = "Google AICore (Gemini Nano)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Motor local de modelos Gemini Nano de Google en segundo plano.",
            ecosystemWarning = "Rompe: funciones IA sin conexión en apps de Google (no afecta la app normal de Gemini web)."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.midrop",
            name = "ShareMe (Mi Drop)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App de envío de archivos por Wi-Fi Direct de Xiaomi.",
            ecosystemWarning = "Rompe: solo ShareMe (Quick Share de Google y Bluetooth siguen intactos)."
        ),
        DebloatEntry(
            packageName = "com.duokan.phone.remotecontroller",
            name = "Mi Remote (Infrarrojo IR)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Control remoto para TV/aire acondicionado por el emisor IR.",
            ecosystemWarning = "Rompe: el control remoto nativo por infrarrojo (puedes usar otra app IR)."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.scanner",
            name = "Escáner Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App independiente para escanear QR y documentos.",
            ecosystemWarning = "Rompe: la app Escáner y el acceso directo de escaneo (la cámara sigue leyendo QR)."
        ),
        DebloatEntry(
            packageName = "com.miui.compass",
            name = "Brújula Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App de brújula y nivelador preinstalada.",
            ecosystemWarning = "Rompe: solo la app de Brújula (Google Maps y el sensor magnético siguen normales)."
        ),
        DebloatEntry(
            packageName = "com.miui.phrase",
            name = "Frases Frecuentes Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Accesos rápidos de texto al seleccionar campos de escritura.",
            ecosystemWarning = "Rompe: solo la función 'Frases frecuentes' del menú emergente al escribir."
        ),
        DebloatEntry(
            packageName = "com.miui.cloudbackup",
            name = "Copia en la Nube Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Respaldos automáticos de fotos/ajustes en Xiaomi Cloud.",
            ecosystemWarning = "Rompe: backups automáticos en Xiaomi Cloud (NO afecta Google Fotos ni Google Drive)."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.wellbeing",
            name = "Bienestar Digital",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Rastrea tiempo de uso de cada app en segundo plano.",
            ecosystemWarning = "Rompe: 'Bienestar digital y controles parentales' en Ajustes."
        ),
        DebloatEntry(
            packageName = "com.google.android.projection.gearhead",
            name = "Android Auto",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Conecta el celular con la pantalla multimedia de un automóvil.",
            ecosystemWarning = "Rompe: proyección en pantalla de autos con Android Auto."
        ),
        DebloatEntry(
            packageName = "com.google.android.videos",
            name = "Google TV",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App de películas y control remoto de Google TV.",
            ecosystemWarning = "Rompe: solo la app Google TV (YouTube y Chromecast siguen normales)."
        ),
        DebloatEntry(
            packageName = "com.google.android.play.games",
            name = "Google Play Juegos",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Perfil, logros y guardado en la nube de Play Games.",
            ecosystemWarning = "Rompe: inicio de sesión automático y partidas en la nube de juegos que usan Play Games."
        ),
        DebloatEntry(
            packageName = "com.google.android.marvin.talkback",
            name = "TalkBack (Accesibilidad)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Lector de pantalla por voz de Google para accesibilidad.",
            ecosystemWarning = "Rompe: TalkBack y menús de accesibilidad hablada."
        ),
        DebloatEntry(
            packageName = "com.android.bips",
            name = "Servicio de Impresión Wi-Fi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Descubre impresoras en tu red Wi-Fi local.",
            ecosystemWarning = "Rompe: imprimir directamente por Wi-Fi desde Android."
        ),
        DebloatEntry(
            packageName = "com.android.wallpaper.livepicker",
            name = "Selector de Fondos Animados",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Permite aplicar fondos de pantalla animados 3D de terceros.",
            ecosystemWarning = "Rompe: establecer fondos animados (Live Wallpapers); los fondos normales siguen igual."
        ),
        DebloatEntry(
            packageName = "com.android.DeviceAsWebcam",
            name = "Teléfono como Webcam USB",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Permite usar las cámaras del móvil como cámara web UVC al conectar por cable a un PC.",
            ecosystemWarning = "Rompe: modo Webcam USB nativo al conectar al ordenador."
        ),
        DebloatEntry(
            packageName = "com.android.printspooler",
            name = "Cola de Impresión Android",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Gestiona trabajos enviados a impresoras locales o en red desde el sistema.",
            ecosystemWarning = "Rompe: imprimir directamente desde Android sin una app externa."
        ),
        DebloatEntry(
            packageName = "com.android.privatespace",
            name = "Espacio Privado Android",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Contenedor aislado de Android para ocultar apps y cuentas bajo bloqueo separado.",
            ecosystemWarning = "Rompe: crear o abrir la sección de Espacio Privado."
        ),
        DebloatEntry(
            packageName = "com.android.stk",
            name = "Menú SIM Toolkit",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Interfaz para menús interactivos y mensajes flash enviados por tu operador SIM.",
            ecosystemWarning = "Rompe: acceso al menú de servicios de la SIM (saldo/operador antiguo); llamadas e internet siguen igual."
        ),
        DebloatEntry(
            packageName = "com.android.systemui.accessibility.accessibilitymenu",
            name = "Menú Flotante de Accesibilidad",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Botón flotante en pantalla con atajos de volumen, captura y apagado.",
            ecosystemWarning = "Rompe: el botón flotante del Menú de Accesibilidad."
        ),
        DebloatEntry(
            packageName = "com.android.wallpaperbackup",
            name = "Respaldo de Fondo en Nube",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Guarda tu fondo de pantalla actual en la copia de seguridad de Google.",
            ecosystemWarning = "Rompe: restauración automática del wallpaper al cambiar de móvil."
        ),
        DebloatEntry(
            packageName = "com.android.hotwordenrollment.okgoogle",
            name = "Escucha \"Hey Google\"",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Detecta el comando de voz \"Ok/Hey Google\" mediante el DSP del micrófono.",
            ecosystemWarning = "Rompe: activar Gemini/Assistant por voz con pantalla apagada; sigue funcionando por botón."
        ),
        DebloatEntry(
            packageName = "com.android.hotwordenrollment.xgoogle",
            name = "Motor Auxiliar \"Ok Google\"",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Modelo acústico complementario de reconocimiento de palabra clave de Google.",
            ecosystemWarning = "Rompe: activación manos libres de Google Assistant/Gemini."
        ),
        DebloatEntry(
            packageName = "com.google.ambient.streaming",
            name = "Transmisión Cross-Device Google",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Permite transmitir apps del móvil a un Chromebook mediante Phone Hub.",
            ecosystemWarning = "Rompe: streaming de aplicaciones hacia Chromebook."
        ),
        DebloatEntry(
            packageName = "com.google.android.accessibility.switchaccess",
            name = "Accesibilidad Switch Access",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Control del dispositivo mediante interruptores externos o gestos faciales.",
            ecosystemWarning = "Rompe: soporte para pulsadores de accesibilidad externa."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.bard",
            name = "Google Gemini (Asistente IA)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Cliente oficial del asistente conversacional Gemini de Google.",
            ecosystemWarning = "Rompe: acceso directo al asistente Gemini integrado; la web sigue funcionando."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.photos",
            name = "Google Fotos",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Galería y copia de seguridad automática de fotos/videos en la nube de Google.",
            ecosystemWarning = "Rompe: respaldo en Google Fotos y sus álbumes en la nube; la Galería Xiaomi no se afecta."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.restore",
            name = "Migración / Restauración Google",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Asistente para transferir datos por cable o nube desde otro móvil Android/iPhone.",
            ecosystemWarning = "Rompe: migración inicial guiada de copias de Google Drive."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.safetyhub",
            name = "Emergencias Personales (Safety Hub)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Información médica en pantalla de bloqueo, alertas de sismo y comprobación de seguridad.",
            ecosystemWarning = "Rompe: tarjeta médica de emergencia, alertas de terremoto y detección SOS Google."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.setupwizard.searchselector",
            name = "Selector de Buscador",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Muestra la pantalla regulatoria para elegir buscador predeterminado al iniciar.",
            ecosystemWarning = "Solo necesario en configuraciones iniciales bajo normativa DMA."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.subscriptions.red",
            name = "Google One",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Gestión de almacenamiento ampliado, beneficios y respaldos en Google One.",
            ecosystemWarning = "Rompe: app de gestión de Google One y copias desde esa app."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.tachyon",
            name = "Google Meet (Videollamadas)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Cliente de videollamadas Google Meet preinstalado en el sistema.",
            ecosystemWarning = "Rompe: videollamadas desde Google Meet."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.youtube.music",
            name = "YouTube Music",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Reproductor oficial de música en streaming de YouTube.",
            ecosystemWarning = "Rompe: app oficial YouTube Music (puedes reinstalar desde Play Store)."
        ),
        DebloatEntry(
            packageName = "com.google.android.gms.policy_sidecar_aps",
            name = "Políticas Auxiliares Play Services",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Módulo auxiliar de configuración dinámica para componentes de Google Play.",
            ecosystemWarning = "Puede retrasar actualizaciones silenciosas de flags en Google Play."
        ),
        DebloatEntry(
            packageName = "com.google.android.gms.supervision",
            name = "Control Parental Family Link",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Motor de supervisión parental y límites de pantalla de Google Family Link.",
            ecosystemWarning = "Rompe: control parental Family Link en el dispositivo."
        ),
        DebloatEntry(
            packageName = "com.google.android.health.connect.backuprestore",
            name = "Respaldo Health Connect",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Guarda y restaura en la nube los registros médicos/fitness de Health Connect.",
            ecosystemWarning = "Rompe: copia en la nube de datos de Health Connect."
        ),
        DebloatEntry(
            packageName = "com.google.android.healthconnect.controller",
            name = "Salud Conectada (Health Connect)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Puente central de Android para compartir pasos, sueño y pulso entre apps fitness.",
            ecosystemWarning = "Rompe: sincronización entre Mi Fitness / Strava / Google Fit / Samsung Health."
        ),
        DebloatEntry(
            packageName = "com.google.android.printservice.recommendation",
            name = "Recomendador de Impresoras",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Detecta impresoras Wi-Fi cercanas y sugiere plugins de marcas.",
            ecosystemWarning = "Rompe: descubrimiento automático de impresoras nuevas por Wi-Fi."
        ),
        DebloatEntry(
            packageName = "com.google.android.syncadapters.calendar",
            name = "Sincronizador Google Calendar",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Sincroniza eventos de tu cuenta Google hacia apps de calendario del sistema.",
            ecosystemWarning = "Rompe: sincronización de eventos Google dentro del Calendario nativo de Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.google.android.verifier",
            name = "Android System Key Verifier",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Verifica claves criptográficas E2EE entre contactos en Mensajes de Google.",
            ecosystemWarning = "Rompe: verificación por código QR de claves cifradas en Google Mensajes."
        ),
        DebloatEntry(
            packageName = "com.google.android.youtube",
            name = "YouTube (Sistema)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App preinstalada de YouTube en partición de sistema.",
            ecosystemWarning = "Quita YouTube oficial (útil si usas alternativa o navegador)."
        ),
        DebloatEntry(
            packageName = "com.mi.android.globalFileexplorer",
            name = "Gestor de Archivos Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Explorador de archivos preinstalado con limpiador y pestaña de descargas.",
            ecosystemWarning = "Rompe: app Archivos de Xiaomi (instala Solid Explorer, ZArchiver o Files de Google antes)."
        ),
        DebloatEntry(
            packageName = "com.microsoft.appmanager",
            name = "Enlace a Windows (Compañero)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Sincroniza notificaciones, fotos, llamadas y portapapeles con Windows 11.",
            ecosystemWarning = "Rompe: Enlace Móvil / Phone Link con PC Windows."
        ),
        DebloatEntry(
            packageName = "com.microsoft.deviceintegrationservice",
            name = "Integración de Dispositivos Microsoft",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Daemon auxiliar en segundo plano para Enlace a Windows y continuidad PC.",
            ecosystemWarning = "Rompe: continuidad y reflejo de pantalla en Windows 11."
        ),
        DebloatEntry(
            packageName = "com.microsoftsdk.crossdeviceservicebroker",
            name = "Broker Cross-Device Microsoft",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Canal de descubrimiento de dispositivos Microsoft cercanos.",
            ecosystemWarning = "Rompe: detección automática de tu PC Windows cercano."
        ),
        DebloatEntry(
            packageName = "com.miui.accessibility",
            name = "Suite de Accesibilidad MIUI",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Servicios de voz, subtítulos y ampliador propios de Xiaomi.",
            ecosystemWarning = "Rompe: funciones de accesibilidad integradas de HyperOS."
        ),
        DebloatEntry(
            packageName = "com.miui.cloudservice",
            name = "Núcleo Xiaomi Cloud",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Infraestructura principal de almacenamiento en la nube de Xiaomi.",
            ecosystemWarning = "Rompe: Xiaomi Cloud, respaldo de Galería/Notas/Ajustes y acceso web i.mi.com."
        ),
        DebloatEntry(
            packageName = "com.miui.micloudsync",
            name = "Sincronizador Xiaomi Cloud",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Mantiene sincronizados Contactos, Notas, Grabaciones y claves Wi-Fi en cuenta Mi.",
            ecosystemWarning = "Rompe: sincronización automática con Xiaomi Cloud."
        ),
        DebloatEntry(
            packageName = "com.miui.extraphoto",
            name = "IA Galería (ExtraPhoto)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Módulos de edición avanzada como Borrador IA, cielo dinámico y expansión.",
            ecosystemWarning = "Rompe: herramientas de edición IA dentro de la Galería de Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.miui.mediaviewer",
            name = "Visor Multimedia MIUI",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Visor ligero interno para previsualizar fotos/PDF/videos desde el gestor de archivos.",
            ecosystemWarning = "Rompe: vista previa rápida desde Archivos Xiaomi (abrirá con otras apps)."
        ),
        DebloatEntry(
            packageName = "com.miui.mishare.connectivity",
            name = "Xiaomi Share (Envío Rápido)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Protocolo Wi-Fi Direct de alta velocidad para enviar archivos a móviles Xiaomi/OPPO/vivo.",
            ecosystemWarning = "Rompe: botón Compartir con Xiaomi Share (Quick Share de Google sigue igual)."
        ),
        DebloatEntry(
            packageName = "com.miui.qr",
            name = "Escáner QR Nativo",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Lector de códigos QR integrado en el Centro de Control y cámara rápida.",
            ecosystemWarning = "Rompe: acceso directo Escanear QR del panel rápido."
        ),
        DebloatEntry(
            packageName = "com.miui.touchassistant",
            name = "Bola Flotante (Quick Ball)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Botón flotante lateral personalizable con 5 accesos rápidos.",
            ecosystemWarning = "Rompe: función Bola Flotante de Ajustes adicionales."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.aiasst.vision",
            name = "Visión IA HyperOS",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Motor OCR para copiar texto de imágenes, traducir en pantalla y escanear documentos.",
            ecosystemWarning = "Rompe: extraer texto de capturas/fotos y traducción visual HyperAI."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.aon",
            name = "Sensor Inteligente AON",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Cámara frontal de bajo consumo para mantener pantalla encendida al mirarla o gestos en el aire.",
            ecosystemWarning = "Rompe: pantalla activa por detección de mirada y bloqueo al alejarte."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.cameramind",
            name = "CameraMind (IA de Cámara)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Motor neuronal de reconocimiento de escenas, tracking de enfoque y HDR adaptativo.",
            ecosystemWarning = "Rompe: detección automática de escenas IA y seguimiento de enfoque en Cámara."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.cameratools",
            name = "CameraTools Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Biblioteca auxiliar de filtros, marca de agua y efectos en la app de Cámara.",
            ecosystemWarning = "Rompe: algunos filtros avanzados o marcas de agua personalizadas en Cámara."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.mi_connect_service",
            name = "HyperOS Interconnectivity (Mi Connect)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Bus principal para conectar Xiaomi Pad, Smart Hub, audio compartido y portapapeles PC.",
            ecosystemWarning = "Rompe: HyperOS Interconnectivity, Smart Hub y continuidad con tablet/laptop Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.mirror",
            name = "HyperOS Mirror (Pantalla PC/Tablet)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Permite abrir y controlar ventanas del teléfono desde una Xiaomi Pad o PC.",
            ecosystemWarning = "Rompe: proyectar pantalla en Xiaomi Pad / Smart Connect."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.simactivate.service",
            name = "Servicio Activación SIM Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Envía verificación SMS silenciosa para activar Buscar Dispositivo, Mi Message y Sincronización SMS.",
            ecosystemWarning = "Rompe: reactivación por SMS de Mi Cloud / Buscar Dispositivo tras cambiar SIM."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.trustservice",
            name = "Xiaomi Trust Service",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Verifica identidad confiable entre dispositivos vinculados a la misma cuenta Mi.",
            ecosystemWarning = "Rompe: desbloqueo de confianza y handoff seguro con relojes/tablets Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.tencent.soter.soterserver",
            name = "Soter Biometric Framework",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Estándar biométrico de Tencent usado por pagos chinos (WeChat Pay).",
            ecosystemWarning = "Rompe: pagos con huella dentro de WeChat o apps bancarias chinas."
        ),
        DebloatEntry(
            packageName = "org.ifaa.aidl.manager",
            name = "IFAA Biometric Manager",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Estándar chino de autenticación biométrica (Alipay / ecosistemas CN).",
            ecosystemWarning = "Rompe: huella digital en Alipay y apps financieras chinas."
        ),
        DebloatEntry(
            packageName = "com.mediatek.atci.service",
            name = "MediaTek ATCI Service",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Servicio de comandos AT de pruebas de fábrica MediaTek (sharedUser=system).",
            ecosystemWarning = "Servicio de pruebas de fábrica MTK (sharedUser=system). En HyperOS 4 se congela sin riesgo; en ROMs MTK antiguas puede afectar diagnósticos USB."
        ),
        DebloatEntry(
            packageName = "com.android.chrome",
            name = "Google Chrome",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Navegador web preinstalado de Google.",
            ecosystemWarning = "Rompe: Google Chrome (instala Brave/Firefox/Edge antes; WebView separado sigue intacto)."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.docs",
            name = "Google Drive",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App de almacenamiento en la nube y visor de documentos de Google.",
            ecosystemWarning = "Rompe: app oficial de Google Drive (reinstalable desde Play Store)."
        ),
        DebloatEntry(
            packageName = "com.google.android.gm",
            name = "Gmail",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Cliente oficial de correo Gmail preinstalado.",
            ecosystemWarning = "Rompe: app oficial de Gmail (reinstalable desde Play Store)."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.maps",
            name = "Google Maps",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App oficial de mapas y navegación GPS de Google.",
            ecosystemWarning = "Rompe: app oficial de Google Maps (reinstalable desde Play Store)."
        ),
        DebloatEntry(
            packageName = "com.google.android.googlequicksearchbox",
            name = "App de Google / Buscador",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Buscador de Google, feed Discover y host del Asistente / Gemini por voz.",
            ecosystemWarning = "Rompe: barra de búsqueda Google, Asistente/Gemini por voz y Circle to Search."
        ),
        DebloatEntry(
            packageName = "com.google.android.tts",
            name = "Síntesis de Voz Google (TTS)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Motor de texto a voz usado por navegación, lectores y accesibilidad.",
            ecosystemWarning = "Rompe: lectura de texto en voz alta, indicaciones habladas y accesibilidad por voz."
        ),
        DebloatEntry(
            packageName = "com.android.calllogbackup",
            name = "Respaldo de Registro de Llamadas",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Copia automáticamente el historial de llamadas en tu cuenta Google.",
            ecosystemWarning = "Rompe: copia de seguridad automática del historial de llamadas en Google Drive."
        ),
        DebloatEntry(
            packageName = "com.miui.backup",
            name = "Copia de Seguridad Local HyperOS",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Herramienta integrada de respaldo y restauración local de Xiaomi.",
            ecosystemWarning = "Rompe: 'Hacer copia de seguridad y restaurar' local en Ajustes de Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.mediatek.voicecommand",
            name = "Comandos de Voz MediaTek",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Reconocimiento local de comandos de voz propietario de MediaTek.",
            ecosystemWarning = "Rompe: comandos de voz locales de MediaTek en cámara y llamadas."
        ),
        DebloatEntry(
            packageName = "com.mediatek.voiceunlock",
            name = "Desbloqueo por Voz MediaTek",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Módulo heredado de desbloqueo mediante huella vocal MediaTek.",
            ecosystemWarning = "Rompe: desbloqueo legacy por reconocimiento de voz de MediaTek."
        ),
        DebloatEntry(
            packageName = "com.android.pacprocessor",
            name = "Procesador Proxy PAC",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Evalúa scripts automáticos de proxy (PAC) en redes gestionadas.",
            ecosystemWarning = "Rompe: scripts automáticos de proxy PAC en redes Wi-Fi corporativas o universitarias."
        ),
        DebloatEntry(
            packageName = "com.android.proxyhandler",
            name = "Gestor de Proxy HTTP",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Administra conexiones de proxy HTTP configuradas manualmente en Wi-Fi.",
            ecosystemWarning = "Rompe: configuración manual de proxy HTTP en redes Wi-Fi."
        ),
        DebloatEntry(
            packageName = "com.android.providers.calendar",
            name = "Almacenamiento de Calendario",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Proveedor central de eventos para apps de calendario (genera wakeups periódicos).",
            ecosystemWarning = "Rompe: base de datos de eventos para TODAS las apps de calendario del teléfono."
        ),
        DebloatEntry(
            packageName = "com.miui.autoui.ext",
            name = "AutoUI Pantalla Dividida",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Extensión de HyperOS para adaptar interfaces en pantalla dividida y ventanas.",
            ecosystemWarning = "Rompe: adaptación automática de diseño en pantalla dividida / ventana flotante."
        ),
        DebloatEntry(
            packageName = "com.google.android.as",
            name = "Android System Intelligence (AiAi)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Servicios IA de Google en segundo plano: Subtítulos en vivo, sugerencias contextuales y Content Capture (4 procesos, 17 jobs en auditoría).",
            ecosystemWarning = "Rompe: Live Caption (Subtítulos en vivo), respuestas inteligentes y selección contextual de texto IA."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.walletnfcrel",
            name = "Billetera de Google (Wallet)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App de pagos sin contacto NFC, tarjetas bancarias y pases (7 jobs en auditoría).",
            ecosystemWarning = "Rompe: pagos NFC con Google Wallet y tarjetas/boletos guardados allí."
        ),
        DebloatEntry(
            packageName = "com.google.android.contactkeys",
            name = "Verificador de Claves de Contactos",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Módulo E2EE de Google para validar claves criptográficas de contactos.",
            ecosystemWarning = "Rompe: verificación por código QR de cifrado extremo a extremo en Google Mensajes."
        ),
        DebloatEntry(
            packageName = "com.google.android.contacts",
            name = "Contactos de Google",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Interfaz oficial de agenda de Google (la base de datos del sistema es aparte).",
            ecosystemWarning = "Rompe: la app Contactos de Google (instala otra app de contactos antes; el proveedor central no se toca)."
        ),
        DebloatEntry(
            packageName = "com.android.settings.intelligence",
            name = "Sugerencias de Ajustes",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Motor de recomendaciones y búsqueda inteligente en la pantalla principal de Ajustes.",
            ecosystemWarning = "Rompe: las sugerencias superiores y puede limitar resultados del buscador en Ajustes."
        ),
        DebloatEntry(
            packageName = "com.android.managedprovisioning",
            name = "Perfil de Trabajo (MDM)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Aprovisionador de perfiles corporativos administrados (Android Enterprise / Island / Shelter).",
            ecosystemWarning = "Rompe: crear o configurar Perfil de Trabajo empresarial o apps de clonación por perfil de trabajo."
        ),
        DebloatEntry(
            packageName = "com.mediatek.callrecorder",
            name = "Grabador de Llamadas MediaTek",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Servicio nativo de grabación de llamadas para plataformas MediaTek.",
            ecosystemWarning = "Rompe: grabación nativa de llamadas si tu región/operador la tiene habilitada."
        ),
        DebloatEntry(
            packageName = "com.hyper.gallery.plugin",
            name = "Plugin IA Galería HyperOS",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Complemento de edición inteligente e IA para la app Galería de HyperOS.",
            ecosystemWarning = "Rompe: herramientas avanzadas de edición IA dentro de la Galería de Xiaomi."
        ),
        DebloatEntry(
            packageName = "com.miui.securityadd",
            name = "Complemento Seguridad / Barra Lateral",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Componente auxiliar de Seguridad que dibuja la barra lateral flotante y utilidades de video (~125 MB RAM).",
            ecosystemWarning = "Rompe: barra lateral flotante de Game Turbo y Caja de Herramientas de Video (Joyose y el motor Game Turbo siguen intactos)."
        ),
        DebloatEntry(
            packageName = "com.miui.misound",
            name = "Dolby Atmos / Xiaomi Sound (MiSound)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Servicio de efectos de sonido, ecualizador Xiaomi Sound y Dolby Atmos (~170 MB RAM).",
            ecosystemWarning = "Rompe: ecualizador Dolby Atmos y ajustes Xiaomi Sound en Ajustes (el audio normal sigue funcionando)."
        ),
        DebloatEntry(
            packageName = "com.miui.gallery",
            name = "Galería Xiaomi",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "App de galería fotográfica nativa y editor de Xiaomi (~84 MB RAM).",
            ecosystemWarning = "Rompe: Galería Xiaomi y la vista previa directa desde la miniatura de la Cámara (instala Google Fotos o Fossify Gallery antes)."
        ),
        DebloatEntry(
            packageName = "com.android.thememanager",
            name = "Temas Xiaomi (Theme Manager)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Tienda y gestor de temas, íconos, fuentes y estilos de pantalla de bloqueo.",
            ecosystemWarning = "Rompe: cambiar temas, estilos de bloqueo, paquetes de íconos y fuentes del sistema."
        ),
        DebloatEntry(
            packageName = "com.miui.aod",
            name = "Pantalla Siempre Activa (AOD)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Controlador de Always-On Display y animaciones de reloj en pantalla apagada (UID 1000).",
            ecosystemWarning = "Rompe: Pantalla Siempre Activa (AOD). Al ser UID 1000, HyperOS 4 solo lo congela de forma reversible."
        ),
        DebloatEntry(
            packageName = "com.google.android.dialer",
            name = "Teléfono de Google",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Aplicación predeterminada de marcador y llamadas de Google.",
            ecosystemWarning = "Rompe: la app Teléfono de Google (instala otra app de llamadas antes de quitarla)."
        ),
        DebloatEntry(
            packageName = "com.miuix.editor",
            name = "Editor Contextual MIUIX",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Menú flotante extendido de edición de texto en aplicaciones nativas de HyperOS.",
            ecosystemWarning = "Rompe: el menú contextual extendido de texto en algunas apps nativas de MIUI/HyperOS."
        ),
        DebloatEntry(
            packageName = "com.android.updater",
            name = "Actualizador del Sistema (OTA)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Buscador y descargador oficial de actualizaciones de HyperOS.",
            ecosystemWarning = "Rompe: búsqueda y descarga de actualizaciones OTA de HyperOS hasta restaurarlo desde la Papelera."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.touchservice",
            name = "Motor Lápiz / Stylus Xiaomi (TouchService)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "APK de 48 KB (PencilEngineManagerService) exclusivo para lápiz Xiaomi Smart Pen; no controla el muestreo táctil de pantalla (miui-services.jar lo omite en teléfonos).",
            ecosystemWarning = "Rompe: solo soporte de lápiz Xiaomi Smart Pen (tablets/Fold). Seguro en teléfonos sin lápiz."
        ),
        DebloatEntry(
            packageName = "com.android.providers.downloads.ui",
            name = "App Descargas Xiaomi (UI con Anuncios)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Interfaz visual de Descargas de Xiaomi (incluye SDKs de anuncios Google/Meta; el motor real de descargas es com.android.providers.downloads, que sigue protegido).",
            ecosystemWarning = "Rompe: solo el icono/app 'Descargas' de Xiaomi. Chrome, Play Store y Files siguen descargando normal."
        ),
        DebloatEntry(
            packageName = "com.miui.cit",
            name = "Menú Técnico CIT (Calibración)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Herramienta bajo demanda de diagnóstico de fábrica y calibración de sensores (*#*#6484#*#*). Sin servicios en arranque ni procesos residentes.",
            ecosystemWarning = "Rompe: solo el menú oculto *#*#6484#*#* para recalibrar giroscopio, proximidad o huella; no afecta el arranque ni el uso diario."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.micloud.sdk",
            name = "SDK Xiaomi Cloud (MiCloud)",
            tier = DebloatTier.CAUTION_ECOSYSTEM,
            whatItDoes = "Librería auxiliar de sincronización y copias en Xiaomi Cloud (sin referencias en services.jar ni miui-services.jar).",
            ecosystemWarning = "Rompe: sincronización y respaldos en Xiaomi Cloud (no afecta Google Drive ni Buscar Dispositivo)."
        ),

        // ==================== RED · EXPERT UNLOCK / SYSTEM CRITICAL (13 PACKAGES) ====================
        DebloatEntry(
            packageName = "com.xiaomi.joyose",
            name = "Joyose (Game Turbo & Térmicas)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Coordina perfiles de Game Turbo, FPSGO, MAGT y protección térmica de 44 °C.",
            ecosystemWarning = "BLOQUEADO: Quitarlo rompe Game Turbo y puede sobrecalentar la batería."
        ),
        DebloatEntry(
            packageName = "com.miui.powerkeeper",
            name = "PowerKeeper (Energía y 120 Hz)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Controla tasa adaptativa 60–120 Hz, restricciones por app y energía.",
            ecosystemWarning = "BLOQUEADO: Quitarlo rompe los 120 Hz dinámicos y causa drenaje anormal."
        ),
        DebloatEntry(
            packageName = "com.miui.powerinsight",
            name = "PowerInsight (Batería HyperOS 4)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Recolector privilegiado (DataCollectService / IPowerInsightManager) invocado directo por miui-services.jar y mipowerhal.",
            ecosystemWarning = "BLOQUEADO: Quitarlo o restringirlo provoca cierres repetitivos (BackgroundServiceStartNotAllowedException) y rompe gráficas de batería."
        ),
        DebloatEntry(
            packageName = "com.miui.securitycenter",
            name = "Security Center",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Núcleo de permisos, bloqueo de apps, Game Turbo y batería.",
            ecosystemWarning = "BLOQUEADO: Eliminarlo provoca bootloop seguro en HyperOS."
        ),
        DebloatEntry(
            packageName = "com.miui.guardprovider",
            name = "GuardProvider",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Proveedor de escaneo antivirus (SecurityService/VirusScanService) vinculado por Seguridad e Instalador MIUI.",
            ecosystemWarning = "BLOQUEADO: Quitarlo rompe el escaneo de Seguridad y puede trabar o cerrar el instalador MIUI de APKs."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.finddevice",
            name = "Find Device Framework",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Framework de seguridad de cuenta Xiaomi en arranque.",
            ecosystemWarning = "BLOQUEADO: Eliminarlo garantiza bootloop inmediato."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.account",
            name = "Cuenta Xiaomi (Mi Account)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Autenticación de cuenta Xiaomi, seguridad y ajustes de sistema.",
            ecosystemWarning = "BLOQUEADO: Quitarlo rompe Seguridad, Mi Account y puede impedir iniciar sesión tras OTA."
        ),
        DebloatEntry(
            packageName = "com.mi.android.globallauncher",
            name = "POCO / HyperOS Launcher",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Escritorio principal, gestos de navegación y apps recientes.",
            ecosystemWarning = "BLOQUEADO: Eliminarlo deja pantalla negra y rompe gestos del sistema."
        ),
        DebloatEntry(
            packageName = "com.mediatek.mt6989.gamedriver",
            name = "MediaTek Game Driver (Mali-G720)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Paquete asignado a ro.gfx.driver.0 en /vendor/priv-app para el entorno gráfico de juegos MediaTek.",
            ecosystemWarning = "RIESGO ALTO: Quitarlo puede forzar fallback gráfico o fallos de inicialización en juegos/emuladores."
        ),
        DebloatEntry(
            packageName = "com.google.android.inputmethod.latin",
            name = "Gboard (Teclado Google)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Teclado principal del sistema para escribir contraseñas y texto.",
            ecosystemWarning = "RIESGO CRÍTICO: Si no instalaste OTRO teclado antes (SwiftKey, HeliBoard, etc.), te quedarás SIN TECLADO en pantalla."
        ),
        DebloatEntry(
            packageName = "com.google.android.apps.messaging",
            name = "Mensajes de Google (SMS / RCS)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "App predeterminada para recibir mensajes SMS y códigos OTP bancarios.",
            ecosystemWarning = "RIESGO ALTO: Dejarás de recibir códigos bancarios por SMS si no instalaste otra app SMS."
        ),
        DebloatEntry(
            packageName = "com.xiaomi.bluetooth",
            name = "Núcleo Bluetooth HyperOS",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Controlador propietario de códecs Bluetooth, baja latencia y perfiles de audio.",
            ecosystemWarning = "RIESGO ALTO: Puede romper audífonos Bluetooth, mandos (GameSir), LHDC/LDAC y relojes."
        ),
        DebloatEntry(
            packageName = "com.google.android.setupwizard",
            name = "Asistente Inicial Google (SetupWizard)",
            tier = DebloatTier.PROTECTED_LOCKED,
            whatItDoes = "Flujo de bienvenida al iniciar tras formatear o actualizar Android.",
            ecosystemWarning = "RIESGO CRÍTICO: Tras una actualización OTA o reinicio de fábrica puede dejar el teléfono bloqueado."
        )
    )

    val CRITICAL_BOOTLOOP_PACKAGES: Set<String> = (
        entries.filter { it.tier == DebloatTier.PROTECTED_LOCKED }.map { it.packageName } +
            listOf(
                "android",
                "com.android.systemui",
                "com.android.settings",
                "com.android.phone",
                "com.android.providers.telephony",
                "com.android.providers.settings",
                "com.android.providers.contacts",
                "com.android.providers.media",
                "com.android.providers.media.module",
                "com.android.packageinstaller",
                "com.google.android.packageinstaller",
                "com.miui.packageinstaller",
                "com.android.permissioncontroller",
                "com.google.android.permissioncontroller",
                "com.android.keychain",
                "com.android.se",
                "com.android.rkpdapp",
                "com.android.shell",
                "com.android.webview",
                "com.google.android.webview",
                "com.google.android.gms",
                "com.google.android.gsf",
                "com.android.vending",
                "com.mediatek.ims",
                "com.miui.home",
                "com.miui.core",
                "com.miui.rom",
                "com.miui.system",
                "com.miui.securitycore",
                "com.xiaomi.xmsf",
                "com.xiaomi.trustservice",
                "com.miui.screenrecorder",
                "com.android.setupwizard",
                "com.miui.cloudservice.sysbase",
                "com.android.networkstack",
                "com.google.android.networkstack",
                "com.android.wifi.resources",
                "com.android.bluetooth",
                "com.google.android.bluetooth",
                "com.novatek.novavis",
                "com.android.ons",
                "com.android.mms.service",
                "com.xiaomi.phone",
                "com.android.contacts",
                "com.android.mms",
                "com.android.cellbroadcastservice",
                "com.google.android.cellbroadcastreceiver",
                "com.android.cellbroadcastreceiver",
                "com.android.emergency",
                "com.google.android.captiveportallogin",
                "com.google.android.appsearch.apk",
                "com.android.virtualmachine.res",
                "com.google.android.verifier",
                "com.google.android.wifi.resources.xiaomi",
                "com.mediatek.gbaservice",
                "com.android.cts.ctsshim",
                // Core HyperOS / UI / UID 1000
                "com.xiaomi.misettings",
                "com.lbe.security.miui",
                "miui.systemui.plugin",
                "com.miui.notification",
                "com.miui.miwallpaper",
                "com.miui.global.packageinstaller",
                "com.android.wm.shell",
                "com.android.intentresolver",
                "com.android.provision",
                "com.mediatek",
                "com.android.inputdevices",
                "com.android.localtransport",
                "com.android.dynsystem",
                // Storage / Downloads / Security / System Pickers
                "com.google.android.documentsui",
                "com.android.providers.downloads",
                "com.android.externalstorage",
                "com.android.mtp",
                "com.android.certinstaller",
                "com.android.credentialmanager",
                "com.android.contactspicker",
                "com.android.soundpicker",
                "com.android.wallpapercropper",
                "com.android.companiondevicemanager",
                "com.google.android.configupdater",
                // Telephony / Calls / Modem MTK UID 1001 / Network / Location
                "com.android.server.telecom",
                "com.android.server.telecomui",
                "com.android.incallui",
                "com.xiaomi.incallui",
                "com.mediatek.telephony",
                "com.mediatek.capctrl.service",
                "com.mediatek.datachannel.service",
                "com.xiaomi.ecc",
                "com.android.carrierconfig",
                "com.xiaomi.carrierconfig",
                "com.xiaomi.apn",
                "com.android.imsserviceentitlement",
                "com.android.location.fused",
                "com.mediatek.location.lppe.main",
                "com.android.vpndialogs",
                "com.android.wifi.dialog",
                "com.google.android.wifi.resources",
                "com.google.android.wifi.dialog",
                "com.google.android.networkstack.tethering",
                // Core Android 17 APEX / Mainline Modules
                "com.google.android.ext.services",
                "com.google.android.ext.shared",
                "com.google.android.rkpdapp",
                "com.google.android.providers.media.module",
                "com.google.android.photopicker",
                "com.google.android.modulemetadata",
                "com.google.android.cellbroadcastservice",
                "com.google.android.connectivity.resources",
                "com.google.android.devicelockcontroller",
                "com.google.android.sdksandbox",
                "com.android.cts.priv.ctsshim",
                "com.android.compos.payload"
            )
        ).toSet()

    fun findEntry(packageName: String): DebloatEntry? =
        entries.firstOrNull { it.packageName == packageName }
}
