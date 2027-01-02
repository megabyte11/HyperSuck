package com.megabyte11.hypersuck.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.catalog.DebloatCatalog
import com.megabyte11.hypersuck.domain.model.AppContainmentItem
import com.megabyte11.hypersuck.domain.model.ContainmentLevel
import com.megabyte11.hypersuck.domain.model.DrainCause
import com.megabyte11.hypersuck.domain.model.DrainSeverity
import com.megabyte11.hypersuck.domain.model.IntruderAlertItem
import kotlin.math.roundToInt

class AppContainmentRepository(
    private val context: Context,
    private val shell: ShizukuShellClient
) {
    private val prefs by lazy {
        context.getSharedPreferences("hypersuck_protection_prefs", Context.MODE_PRIVATE)
    }

    @Volatile
    private var cachedAutoCritical: Set<String> = emptySet()

    fun isPackageEffectivelyProtected(
        pkg: String,
        autoCriticalSet: Set<String> = cachedAutoCritical
    ): Boolean {
        val userProtected = prefs.getStringSet("user_protected_pkgs", emptySet()) ?: emptySet()
        val userUnprotected = prefs.getStringSet("user_unprotected_pkgs", emptySet()) ?: emptySet()
        if (pkg in userUnprotected) return false
        return (pkg in userProtected) || (pkg in PROTECTED_CRITICAL_PACKAGES) || (pkg in autoCriticalSet)
    }

    fun toggleUserProtection(pkg: String): Boolean {
        val userProtected = (prefs.getStringSet("user_protected_pkgs", emptySet()) ?: emptySet()).toMutableSet()
        val userUnprotected = (prefs.getStringSet("user_unprotected_pkgs", emptySet()) ?: emptySet()).toMutableSet()
        val currentlyProtected = isPackageEffectivelyProtected(pkg)
        val isDefaultCritical = (pkg in PROTECTED_CRITICAL_PACKAGES) || (pkg in cachedAutoCritical)
        val newProtected = !currentlyProtected
        if (newProtected) {
            userUnprotected.remove(pkg)
            if (!isDefaultCritical) userProtected.add(pkg)
        } else {
            userProtected.remove(pkg)
            if (isDefaultCritical) userUnprotected.add(pkg)
        }
        prefs.edit()
            .putStringSet("user_protected_pkgs", userProtected)
            .putStringSet("user_unprotected_pkgs", userUnprotected)
            .apply()
        DebugLogger.info("Protection", "$pkg -> protected=$newProtected (default=$isDefaultCritical)")
        return newProtected
    }

    fun getIgnoredDrainers(): Set<String> =
        prefs.getStringSet("ignored_drainer_pkgs", emptySet())?.toSet() ?: emptySet()

    fun isIgnoredDrainer(pkg: String): Boolean = pkg in getIgnoredDrainers()

    fun toggleIgnoreDrainer(pkg: String): Boolean {
        val current = getIgnoredDrainers().toMutableSet()
        val nowIgnored = if (pkg in current) {
            current.remove(pkg)
            false
        } else {
            current.add(pkg)
            true
        }
        prefs.edit().putStringSet("ignored_drainer_pkgs", current).apply()
        DebugLogger.info("DrainerIgnore", "$pkg -> ignored=$nowIgnored")
        return nowIgnored
    }

    private data class ParasiteProbeData(
        val lockedRaw: String = "",
        val autoCriticalSet: Set<String> = emptySet(),
        val gameTurboSet: Set<String> = emptySet(),
        val wakeupCounts: Map<String, Int> = emptyMap(),
        val jobCounts: Map<String, Int> = emptyMap(),
        val ramMbByPkg: Map<String, Int> = emptyMap(),
        val activeServiceCounts: Map<String, Int> = emptyMap(),
        val fgMahByPkg: Map<String, Float> = emptyMap(),
        val fgMinByPkg: Map<String, Float> = emptyMap(),
        val bgMahByPkg: Map<String, Float> = emptyMap(),
        val bgMinByPkg: Map<String, Float> = emptyMap(),
        val activeMediaPkgs: Set<String> = emptySet()
    )

    private data class ParasiteEval(
        val score: Int,
        val severity: DrainSeverity,
        val cause: DrainCause
    )

    private fun parseDurationMinutes(raw: String?): Float {
        if (raw.isNullOrBlank()) return 0f
        var total = 0f
        DURATION_TOKEN_REGEX.findAll(raw).forEach { m ->
            val n = m.groupValues[1].toFloatOrNull() ?: return@forEach
            total += when (m.groupValues[2]) {
                "d" -> n * 1440f
                "h" -> n * 60f
                "m" -> n
                "s" -> n / 60f
                "ms" -> n / 60000f
                else -> 0f
            }
        }
        return total
    }

    private fun resolveActiveLauncherPackage(): String? = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager
            .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo
            ?.packageName
            ?.takeIf { it.isNotBlank() && it != "android" }
    }.getOrNull()

    private suspend fun runParasiteTelemetryProbe(installedApps: List<ApplicationInfo>): ParasiteProbeData {
        val uidToPkg = HashMap<Int, String>(installedApps.size)
        installedApps.forEach { app ->
            uidToPkg.putIfAbsent(app.uid, app.packageName)
        }
        val activeLauncherPkg = resolveActiveLauncherPackage()

        val script = """
            echo "<<<LOCK>>>"
            settings get system locked_apps
            echo "<<<IME>>>"
            settings get secure default_input_method
            echo "<<<SMS>>>"
            settings get secure sms_default_application
            echo "<<<GTB>>>"
            dumpsys activity service com.miui.securitycenter/com.miui.gamebooster.service.GameBoosterService 2>/dev/null | grep -m1 'Gtb gamelist:'
            echo "<<<ALARM>>>"
            dumpsys alarm 2>/dev/null | awk '/Alarm Stats:/,0' | grep -E '^  u0a[0-9]+:'
            echo "<<<JOBS>>>"
            dumpsys jobscheduler 2>/dev/null | grep -E '^  JOB '
            echo "<<<RSS>>>"
            ps -A -o USER,RSS,NAME 2>/dev/null | grep '^u0_a'
            echo "<<<SVC>>>"
            dumpsys activity services 2>/dev/null | grep -oE 'ServiceRecord\{[^ ]+ u0 [^/]+' | awk '{print ${'$'}3}'
            echo "<<<PWR>>>"
            dumpsys batterystats --charged 2>/dev/null | awk '/Estimated power use/,/^${'$'}/' | grep -E 'UID u0a'
            echo "<<<MEDIA>>>"
            dumpsys media_session 2>/dev/null | grep -E 'package=|state=PlaybackState \{state=3'
        """.trimIndent()

        val out = shell.exec(script).stdout
        var section = ""
        var lockedRaw = ""
        var activeImePkg = ""
        var defaultSmsPkg = ""
        var gtbRaw = ""
        val wakeupCounts = mutableMapOf<String, Int>()
        val jobCounts = mutableMapOf<String, Int>()
        val rssKbByPkg = mutableMapOf<String, Long>()
        val activeServiceCounts = mutableMapOf<String, Int>()
        val fgMahByPkg = mutableMapOf<String, Float>()
        val fgMinByPkg = mutableMapOf<String, Float>()
        val bgMahByPkg = mutableMapOf<String, Float>()
        val bgMinByPkg = mutableMapOf<String, Float>()
        val activeMediaPkgs = mutableSetOf<String>()
        var lastMediaPkg = ""

        out.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            when (line) {
                "<<<LOCK>>>" -> section = "LOCK"
                "<<<IME>>>" -> section = "IME"
                "<<<SMS>>>" -> section = "SMS"
                "<<<GTB>>>" -> section = "GTB"
                "<<<ALARM>>>" -> section = "ALARM"
                "<<<JOBS>>>" -> section = "JOBS"
                "<<<RSS>>>" -> section = "RSS"
                "<<<SVC>>>" -> section = "SVC"
                "<<<PWR>>>" -> section = "PWR"
                "<<<MEDIA>>>" -> section = "MEDIA"
                else -> when (section) {
                    "LOCK" -> if (lockedRaw.isEmpty()) lockedRaw = line
                    "IME" -> if (activeImePkg.isEmpty()) activeImePkg = line.substringBefore("/").trim()
                    "SMS" -> if (defaultSmsPkg.isEmpty()) defaultSmsPkg = line.trim()
                    "GTB" -> if (gtbRaw.isEmpty()) gtbRaw = line
                    "ALARM" -> ALARM_WAKEUP_REGEX.find(line)?.let { m ->
                        val pkg = m.groupValues[2]
                        val count = m.groupValues[3].toIntOrNull() ?: 0
                        if (count > 0 && pkg.contains('.')) {
                            wakeupCounts[pkg] = (wakeupCounts[pkg] ?: 0) + count
                        }
                    }
                    "JOBS" -> if (line.startsWith("JOB ")) {
                        val tok = line.substringAfterLast(' ').trim()
                        val beforeSlash = tok.substringBefore('/').substringAfterLast('@').trim()
                        if (beforeSlash.contains('.')) {
                            jobCounts[beforeSlash] = (jobCounts[beforeSlash] ?: 0) + 1
                        }
                    }
                    "RSS" -> {
                        val parts = line.split(WS_REGEX)
                        if (parts.size >= 3) {
                            val appId = parts[0].removePrefix("u0_a").toIntOrNull()
                            val rssKb = parts[1].toLongOrNull() ?: 0L
                            val procPkg = parts[2].substringBefore(':').takeIf { it.contains('.') }
                            val pkg = appId?.let { uidToPkg[10000 + it] } ?: procPkg
                            if (pkg != null && rssKb > 0L) {
                                rssKbByPkg[pkg] = (rssKbByPkg[pkg] ?: 0L) + rssKb
                            }
                        }
                    }
                    "SVC" -> if (line.contains('.')) {
                        val pkg = line.substringBefore(':').trim()
                        activeServiceCounts[pkg] = (activeServiceCounts[pkg] ?: 0) + 1
                    }
                    "PWR" -> PWR_UID_REGEX.find(line)?.let { um ->
                        val appId = um.groupValues[1].toIntOrNull() ?: return@let
                        val pkg = uidToPkg[10000 + appId] ?: return@let
                        val fgM = PWR_FG_REGEX.find(line)
                        val bgM = PWR_BG_REGEX.find(line)
                        val fgsM = PWR_FGS_REGEX.find(line)
                        val fgMah = fgM?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: 0f
                        val fgMin = parseDurationMinutes(fgM?.groupValues?.getOrNull(2))
                        val bgMah = (bgM?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: 0f) +
                            (fgsM?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: 0f)
                        val bgMin = parseDurationMinutes(bgM?.groupValues?.getOrNull(2)) +
                            parseDurationMinutes(fgsM?.groupValues?.getOrNull(2))
                        if (fgMah > 0f) fgMahByPkg[pkg] = (fgMahByPkg[pkg] ?: 0f) + fgMah
                        if (fgMin > 0f) fgMinByPkg[pkg] = (fgMinByPkg[pkg] ?: 0f) + fgMin
                        if (bgMah > 0f) bgMahByPkg[pkg] = (bgMahByPkg[pkg] ?: 0f) + bgMah
                        if (bgMin > 0f) bgMinByPkg[pkg] = (bgMinByPkg[pkg] ?: 0f) + bgMin
                    }
                    "MEDIA" -> {
                        if (line.startsWith("package=")) {
                            lastMediaPkg = line.removePrefix("package=").trim()
                        } else if (line.contains("PlaybackState {state=3") && lastMediaPkg.isNotBlank()) {
                            activeMediaPkgs.add(lastMediaPkg)
                        }
                    }
                }
            }
        }

        val gameTurboSet = if (gtbRaw.contains("[") && gtbRaw.contains("]")) {
            gtbRaw.substringAfter("[").substringBefore("]")
                .split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        } else emptySet()

        val autoCriticalSet = buildSet {
            if (activeImePkg.isNotBlank() && activeImePkg != "null") add(activeImePkg)
            if (defaultSmsPkg.isNotBlank() && defaultSmsPkg != "null") add(defaultSmsPkg)
            if (!activeLauncherPkg.isNullOrBlank()) add(activeLauncherPkg)
        }
        cachedAutoCritical = autoCriticalSet

        return ParasiteProbeData(
            lockedRaw = lockedRaw,
            autoCriticalSet = autoCriticalSet,
            gameTurboSet = gameTurboSet,
            wakeupCounts = wakeupCounts,
            jobCounts = jobCounts,
            ramMbByPkg = rssKbByPkg.mapValues { (it.value / 1024L).toInt() },
            activeServiceCounts = activeServiceCounts,
            fgMahByPkg = fgMahByPkg,
            fgMinByPkg = fgMinByPkg,
            bgMahByPkg = bgMahByPkg,
            bgMinByPkg = bgMinByPkg,
            activeMediaPkgs = activeMediaPkgs
        )
    }

    private fun evaluateParasiteMetrics(
        pkg: String,
        isSystem: Boolean,
        isProtectedCritical: Boolean,
        isIgnoredDrainer: Boolean,
        isGame: Boolean,
        hasLaunchIntent: Boolean,
        activeMediaPkgs: Set<String>,
        currentBgMode: String,
        fgMah: Float,
        fgMin: Float,
        bgMah: Float,
        wakeups: Int,
        jobs: Int,
        activeSvcs: Int,
        ramMb: Int
    ): ParasiteEval {
        val isHeadlessCoreSys = isSystem && pkg !in CONTAINABLE_PREINSTALLED_PACKAGES && !hasLaunchIntent
        if (pkg in DebloatCatalog.CRITICAL_BOOTLOOP_PACKAGES ||
            isProtectedCritical ||
            isIgnoredDrainer ||
            isGame ||
            pkg in activeMediaPkgs ||
            isHeadlessCoreSys
        ) {
            return ParasiteEval(0, DrainSeverity.NONE, DrainCause.NONE)
        }

        val fgDamp = when {
            fgMin < 5f -> 1.0f
            fgMin < 30f -> 0.75f
            fgMin < 90f -> 0.55f
            else -> 0.45f
        }
        val bgRatio = if (bgMah > 0f) bgMah / maxOf(fgMah, 1f) else 0f
        val abuseBoost = when {
            fgMin < 5f && (bgMah >= 5f || wakeups >= 8 || jobs >= 10) -> 1.4f
            bgMah >= 30f && bgRatio >= 0.25f -> 1.25f
            else -> 1.0f
        }
        val isContained = currentBgMode == "ignore" || currentBgMode == "deny"
        val wakePts = wakeups * 2.5f
        val mahPts = bgMah * 1.6f * fgDamp * abuseBoost
        val jobSvcPts = (jobs * (if (isContained) 0.6f else 2.5f) + activeSvcs * 14f) * (if (fgMin < 5f) 1.2f else 0.85f)
        val ramPts = if (activeSvcs > 0 || wakeups > 0 || (jobs >= 5 && !isContained)) ramMb / 40f else 0f
        val score = (wakePts + mahPts + jobSvcPts + ramPts).roundToInt()

        val cause = when {
            score < 10 -> DrainCause.NONE
            wakePts >= mahPts && wakePts >= jobSvcPts && wakeups >= 5 -> DrainCause.BG_WAKER
            jobSvcPts >= mahPts && (jobs >= 8 || activeSvcs >= 1) -> DrainCause.INSISTENT_PROCESS
            else -> DrainCause.HIDDEN_DRAIN
        }
        val severity = when {
            !isContained && score >= 35 -> DrainSeverity.HIGH
            score >= 10 -> DrainSeverity.MODERATE
            else -> DrainSeverity.NONE
        }
        return ParasiteEval(score, severity, cause)
    }

    companion object {
        private val ALARM_WAKEUP_REGEX = Regex("^u0a(\\d+):(\\S+)\\s+.*running,\\s+(\\d+)\\s+wakeups")
        private val WS_REGEX = Regex("\\s+")
        private val PWR_UID_REGEX = Regex("UID u0a(\\d+):")
        private val PWR_FG_REGEX = Regex("\\bfg:\\s*([0-9.]+)(?:\\s*\\(([^)]*)\\))?")
        private val PWR_BG_REGEX = Regex("\\bbg:\\s*([0-9.]+)(?:\\s*\\(([^)]*)\\))?")
        private val PWR_FGS_REGEX = Regex("\\bfgs:\\s*([0-9.]+)(?:\\s*\\(([^)]*)\\))?")
        private val DURATION_TOKEN_REGEX = Regex("(\\d+)\\s*(ms|d|h|m|s)\\b")

        val PRIVACY_APPOPS = listOf(
            "READ_CLIPBOARD",
            "ACCESS_LOCAL_NETWORK",
            "BLUETOOTH_SCAN",
            "NEARBY_WIFI_DEVICES",
            "ACTIVITY_RECOGNITION",
            "GET_USAGE_STATS"
        )

        // Universal ~160+ critical packages (editable per-app via shield button)
        val PROTECTED_CRITICAL_PACKAGES = setOf(
            // Messaging & Calls
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "org.telegram.plus",
            "org.thunderdog.challegram",
            "tw.nekomimi.nekogram",
            "com.discord",
            "org.thoughtcrime.securesms",
            "com.viber.voip",
            "jp.naver.line.android",
            "com.Slack",
            "com.microsoft.teams",
            "us.zoom.videomeetings",
            "com.google.android.apps.dynamite",
            "com.skype.raider",
            "com.facebook.orca",

            // Email
            "com.google.android.gm",
            "com.microsoft.office.outlook",
            "me.proton.android.mail",
            "com.fsck.k9",
            "net.thunderbird.android",
            "com.yahoo.mobile.client.android.mail",

            // Banking & Fintech (Colombia, LatAm, Spain, US, Global)
            "com.nequi.MobileApp",
            "com.nu.production",
            "co.com.bancolombia.personas.superapp",
            "com.todo1.mobile",
            "com.davivienda.daviviendaapp",
            "com.davivienda.daviplataapp",
            "com.bbva.bbvacontigo",
            "com.bbva.netcash",
            "com.banco.bogota.bancamovil",
            "co.com.scotiabankcolpatria.bancamovil",
            "com.bcp.bank.bcp",
            "pe.com.interbank.mobilebanking",
            "com.bcp.innovacxion.yapeapp",
            "com.mercadopago.wallet",
            "com.mercadolibre",
            "com.paypal.android.p2pmobile",
            "com.revolut.revolut",
            "com.transferwise.android",
            "com.santander.app",
            "es.caixabank.caixabanknow",
            "es.openbank.mobile",
            "com.ing.mobile",
            "com.chase.sig.android",
            "com.infonow.bofa",
            "com.wf.wellsfargomobile",
            "com.citibank.mobile.android",
            "com.itau",
            "com.bradesco",
            "com.banamex.android",
            "mx.bancos.banorte",
            "com.binance.dev",
            "com.coinbase.android",
            "com.wallet.crypto.trustapp",
            "io.metamask",
            "com.google.android.apps.walletnfcrel",

            // 2FA, Password Managers & Auth
            "com.google.android.apps.authenticator2",
            "com.authy.authy",
            "com.microsoft.authenticator",
            "com.duosecurity.duomobile",
            "com.okta.android.auth",
            "org.fedorahosted.freeotp",
            "com.x8bit.bitwarden",
            "keepass2android.keepass2android",
            "com.kunzisoft.keepass.free",
            "com.agilebits.onepassword",
            "com.valvesoftware.android.steam.community",
            "com.blizzard.bma",
            "com.riotgames.mobile.leagueclient",
            "com.epicgames.portal",

            // Alarms, Clocks, Keyboards, Launchers & Essential Tools
            "com.android.deskclock",
            "com.google.android.deskclock",
            "com.paget96.batteryguru",
            "moe.shizuku.privileged.api",
            "com.termux",
            "com.google.android.inputmethod.latin",
            "com.touchtype.swiftkey",
            "org.dslul.openboard.inputmethod.latin",
            "helium314.keyboard",
            "com.teslacoilsw.launcher",
            "bitpit.launcher",
            "app.lawnchair",
            "ginlemon.flowerfree",
            "com.microsoft.launcher",

            // VPNs, DNS & Security
            "com.nordvpn.android",
            "com.protonvpn.android",
            "com.wireguard.android",
            "org.strongswan.android",
            "com.tailscale.ipn",
            "com.cloudflare.onedotonedotonedotone",
            "com.mullvad.mullvadvpn",
            "com.surfshark.vpnclient.android",
            "com.expressvpn.vpn",
            "com.adguard.android",
            "app.rethinkdns.app",
            "net.mullvad.mullvadvpn",

            // Browsers & Downloaders
            "com.brave.browser",
            "com.android.chrome",
            "org.mozilla.firefox",
            "org.mozilla.fenix",
            "com.opera.browser",
            "com.opera.gx",
            "com.vivaldi.browser",
            "com.kiwibrowser.browser",
            "com.duckduckgo.mobile.android",
            "com.microsoft.emmx",
            "idm.internet.download.manager.plus",
            "com.deniscerri.ytdl",
            "com.junkfood.seal",

            // Maps, Navigation, Rideshare & Delivery (keep GPS/push alive)
            "com.google.android.apps.maps",
            "com.waze",
            "com.ubercab",
            "com.ubercab.eats",
            "com.didiglobal.passenger",
            "ee.mtakso.client",
            "com.indriver.client",
            "com.cabify.rider",
            "com.grability.rappi",
            "com.pedidosya",
            "net.osmand.plus",

            // Music & Audio Playback (avoid choppy playback in background)
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.apple.android.music",
            "deezer.android.app",
            "com.aspiro.tidal",
            "com.soundcloud.android",
            "com.maxmpz.audioplayer",
            "app.revanced.android.apps.youtube.music",

            // Wearables, Smart Devices, Health & Smart Home
            "com.xiaomi.wearable",
            "com.huami.watch.hmwatchmanager",
            "com.garmin.android.apps.connectmobile",
            "com.samsung.android.app.watchmanager",
            "com.strava",
            "com.tuya.smartlife",
            "com.google.android.apps.chromecast.app",
            "io.homeassistant.companion.android",

            // Cloud, Work, Connectivity & User Personal Apps
            "com.dropbox.android",
            "mega.privacy.android.app",
            "com.nextcloud.client",
            "com.notion.id",
            "md.obsidian",
            "ph.spacedesk.beta",
            "com.zarz.mornye",
            "com.dusky.streamingmanager",

            // Xiaomi Essential Utilities & Core
            "com.miui.gallery",
            "com.miui.misound",
            "com.miui.notes",
            "com.xiaomi.calendar",
            "com.miui.weather2",
            "com.miui.screenrecorder",
            "com.android.soundrecorder",
            "com.miui.calculator",
            "com.miui.compass",
            "com.xiaomi.scanner",
            "com.miui.mediaeditor",
            "com.duokan.phone.remotecontroller",
            "com.google.android.gms",
            "com.megabyte11.hypersuck"
        )

        val HIGH_DRAIN_STRICT_PACKAGES = setOf(
            // Shopping & Tracking Commerce
            "com.alibaba.aliexpresshd",
            "com.einnovation.temu",
            "com.zzkko",
            "com.shopee.co",
            "com.shopee.mx",
            "com.contextlogic.wish",
            "com.amazon.mShop.android.shopping",
            "com.ebay.mobile",
            "com.walmart.android",
            "co.com.myWom",

            // High-Wakeup Social, Video & Community Feeds
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.aweme",
            "com.ss.android.ugc.trill",
            "com.instagram.android",
            "com.instagram.lite",
            "com.instagram.barcelona",
            "com.facebook.katana",
            "com.facebook.lite",
            "com.snapchat.android",
            "com.twitter.android",
            "com.reddit.frontpage",
            "com.pinterest",
            "com.kwai.video",
            "tv.twitch.android.app",
            "com.ss.android.article.news",
            "com.linkedin.android",

            // Heavy Travel / Food / Utility / Office Bloat
            "cn.wps.moffice_eng",
            "com.duolingo",
            "com.booking",
            "com.airbnb.android",
            "com.tripadvisor.tripadvisor",
            "com.adobe.reader",
            "com.adobe.lrmobile",
            "com.camscanner.android",
            "com.radolyn.ayugram",
            "en.hyperosdownloader",
            "com.mi.global.bbs",
            "com.speedsoftware.explorer",
            "com.cleanmaster.mguard"
        )

        val CONTAINABLE_PREINSTALLED_PACKAGES = setOf(
            "com.google.android.apps.photos",
            "com.google.android.apps.docs",
            "com.miui.gallery",
            "com.miui.misound"
        )

        val UNUSED_SYSTEM_DAEMONS = listOf(
            "com.xiaomi.continuity.sdkapp",
            "com.xiaomi.hypercomm",
            "com.xiaomi.mis",
            "com.xiaomi.aiservice",
            "com.xiaomi.aicr",
            "com.milink.service",
            "com.xiaomi.discover",
            "com.android.settings.intelligence",
            "com.android.htmlviewer",
            "com.android.thememanager",
            "com.miui.thirdappassistant",
            "com.miui.cleaner",
            "com.miui.phrase",
            "com.google.android.apps.restore",
            "com.google.android.apps.setupwizard.searchselector",
            "com.android.dreams.phototable",
            "com.android.bookmarkprovider",
            "com.google.android.partnersetup",
            "com.miui.securityadd"
        )

        val KNOWN_GAME_PACKAGES = setOf(
            // Emulators & PC/Console Translators
            "com.armsx2",
            "app.gamenative",
            "com.winlator",
            "xyz.aethersx2.android",
            "org.ppsspp.ppsspp",
            "org.ppsspp.ppssppgold",
            "org.dolphinemu.dolphinemu",
            "org.citra.citra_emu",
            "org.yuzu.yuzu_emu",
            "org.suyu.suyu_emu",
            "io.github.lime3ds.android",
            "com.retroarch",
            "com.retroarch.aarch64",
            "com.explusalpha.Snes9xPlus",
            "com.dsemu.drastic",
            "org.melonds.melonds_android",
            "com.github.stenzek.duckstation",
            "me.magnum.melonds",
            "com.termux.x11",

            // Heavy AAA, Gacha, Shooter & Indie Ports
            "com.roblox.client",
            "com.epicgames.fortnite",
            "com.cotl.port",
            "com.msandroid.mobileNF",
            "org.nx2a.t010035f022078000",
            "com.tboi.rebirth",
            "com.kurogame.wutheringwaves.global",
            "com.HoYoverse.Nap",
            "com.HoYoverse.hkrpgoversea",
            "com.miHoYo.GenshinImpact",
            "com.miHoYo.bh3global",
            "com.activision.callofduty.shooter",
            "com.activision.callofduty.warzone",
            "com.tencent.ig",
            "com.pubg.imobile",
            "com.pubg.newstate",
            "com.dts.freefireth",
            "com.dts.freefiremax",
            "com.mobile.legends",
            "com.riotgames.league.wildrift",
            "com.riotgames.league.teamfighttactics",
            "com.supercell.brawlstars",
            "com.supercell.clashroyale",
            "com.supercell.clashofclans",
            "com.mojang.minecraftpe",
            "com.innersloth.spacemafia",
            "com.ea.gp.fifamobile",
            "jp.konami.pesam",
            "com.rockstargames.gtasa",
            "com.netflix.NGP.Hades",
            "com.netflix.NGP.DeadCells",
            "com.playdigious.deadcells.mobile",
            "com.FeralInteractive.GridAutosport",
            "com.chucklefish.stardewvalley",
            "com.devolver.balatro",
            "com.miniclip.eightballpool",
            "com.kiloo.subwaysurf",
            "com.nianticlabs.pokemongo",
            "com.levelinfinite.sgameGlobal",
            "com.proximabeta.nikke",
            "com.YoStarEN.Arknights",
            "com.bluearchive.global"
        )
    }

    suspend fun loadUserAppsContainment(): List<AppContainmentItem> {
        val pm = context.packageManager
        val allInstalled = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val probe = runParasiteTelemetryProbe(allInstalled)
        val ignoredSet = getIgnoredDrainers()

        val netBlockedUids = shell.exec("cmd netpolicy list restrict-background-blacklist 2>/dev/null").stdout
            .let { out -> Regex("\\b\\d{4,6}\\b").findAll(out).map { it.value.toInt() }.toSet() }
        val chain3Enabled = shell.exec("cmd connectivity get-chain3-enabled 2>/dev/null").stdout.contains("enabled")
        val savedSensorIdle = prefs.getStringSet("user_sensor_idle_pkgs", emptySet()) ?: emptySet()

        val installedApps = allInstalled
            .filter {
                (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                    it.packageName in CONTAINABLE_PREINSTALLED_PACKAGES
            }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }

        val sb = StringBuilder()
        installedApps.forEach { app ->
            val p = app.packageName
            val c3Check = if (chain3Enabled) {
                "\$(cmd connectivity get-package-networking-enabled $p 2>/dev/null | grep -q ':deny' && echo 1 || echo 0)"
            } else "0"
            sb.appendLine(
                "echo \"$p|\$(am get-standby-bucket $p 2>/dev/null)|\$(cmd appops get $p RUN_ANY_IN_BACKGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)|\$(cmd appops get $p WAKE_LOCK 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)|\$(cmd app_hibernation get-state $p 2>/dev/null)|\$(cmd appops get $p 10008 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)|\$(cmd appops get $p READ_CLIPBOARD 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)|$c3Check|\$(cmd appops get $p START_FOREGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)\""
            )
        }
        val out = shell.exec(sb.toString()).stdout
        val stateMap = out.lines()
            .filter { it.contains("|") }
            .associate { line ->
                val parts = line.split("|")
                parts[0] to parts
            }

        return installedApps.map { app ->
            val pkg = app.packageName
            val isSys = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isGame = (app.category == ApplicationInfo.CATEGORY_GAME) || pkg in KNOWN_GAME_PACKAGES || pkg in probe.gameTurboSet
            val isProtected = isPackageEffectivelyProtected(pkg, probe.autoCriticalSet)
            val isIgnored = pkg in ignoredSet
            val recommended = when {
                isProtected -> ContainmentLevel.FREE
                pkg in HIGH_DRAIN_STRICT_PACKAGES -> ContainmentLevel.STRICT_RESTRICTED
                else -> ContainmentLevel.ON_DEMAND_RARE
            }
            val parts = stateMap[pkg]
            val bucket = parts?.getOrNull(1)?.trim()?.toIntOrNull() ?: 10
            val bg = parts?.getOrNull(2)?.trim().orEmpty().ifBlank { "allow" }
            val wl = parts?.getOrNull(3)?.trim().orEmpty().ifBlank { "allow" }
            val hib = parts?.getOrNull(4)?.trim() == "true"
            val autoStartMode = parts?.getOrNull(5)?.trim().orEmpty()
            val clipMode = parts?.getOrNull(6)?.trim().orEmpty()
            val totalNetDenied = parts?.getOrNull(7)?.trim() == "1"
            val fgMode = parts?.getOrNull(8)?.trim().orEmpty()
            val wakeups = probe.wakeupCounts[pkg] ?: 0
            val jobs = probe.jobCounts[pkg] ?: 0
            val activeSvcs = probe.activeServiceCounts[pkg] ?: 0
            val ramMb = probe.ramMbByPkg[pkg] ?: 0
            val fgMah = probe.fgMahByPkg[pkg] ?: 0f
            val fgMin = probe.fgMinByPkg[pkg] ?: 0f
            val bgMah = probe.bgMahByPkg[pkg] ?: 0f
            val bgMin = probe.bgMinByPkg[pkg] ?: 0f
            val hasLaunch = pm.getLaunchIntentForPackage(pkg) != null
            val eval = evaluateParasiteMetrics(
                pkg = pkg,
                isSystem = isSys,
                isProtectedCritical = isProtected,
                isIgnoredDrainer = isIgnored,
                isGame = isGame,
                hasLaunchIntent = hasLaunch,
                activeMediaPkgs = probe.activeMediaPkgs,
                currentBgMode = bg,
                fgMah = fgMah,
                fgMin = fgMin,
                bgMah = bgMah,
                wakeups = wakeups,
                jobs = jobs,
                activeSvcs = activeSvcs,
                ramMb = ramMb
            )
            AppContainmentItem(
                packageName = pkg,
                label = pm.getApplicationLabel(app).toString(),
                isSystem = isSys,
                isProtectedCritical = isProtected,
                isGame = isGame,
                recommendedLevel = recommended,
                currentBgMode = bg,
                currentWakeLockMode = wl,
                currentBucket = bucket,
                isInLockedApps = probe.lockedRaw.contains("\"$pkg\""),
                isNetBlocked = app.uid in netBlockedUids,
                isHibernated = hib,
                isAutoStartBlocked = autoStartMode == "ignore" || autoStartMode == "deny",
                isTotalNetBlocked = totalNetDenied,
                isSensorsIdle = pkg in savedSensorIdle,
                isPrivacyHardened = clipMode == "ignore" || clipMode == "deny",
                isForegroundServiceBlocked = fgMode == "ignore" || fgMode == "deny",
                pendingJobCount = jobs,
                drainScore = eval.score,
                drainSeverity = eval.severity,
                drainCause = eval.cause,
                fgMinutes = fgMin,
                bgMinutes = bgMin,
                drainBgMah = bgMah,
                drainWakeups = wakeups,
                drainActiveServices = activeSvcs,
                drainRamMb = ramMb,
                isIgnoredDrainer = isIgnored
            )
        }
    }

    /**
     * Fast (<1 s) on-demand scan for uncontained HIGH-severity intrusive background apps.
     * Checks RUN_ANY_IN_BACKGROUND only on candidates whose preliminary score >= 35.
     */
    suspend fun scanHighSeverityIntruders(): List<IntruderAlertItem> {
        val pm = context.packageManager
        val allInstalled = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val probe = runParasiteTelemetryProbe(allInstalled)
        val ignoredSet = getIgnoredDrainers()

        data class Candidate(
            val app: ApplicationInfo,
            val isSys: Boolean,
            val isGame: Boolean,
            val wakeups: Int,
            val jobs: Int,
            val activeSvcs: Int,
            val ramMb: Int,
            val fgMah: Float,
            val fgMin: Float,
            val bgMah: Float,
            val bgMin: Float,
            val hasLaunch: Boolean
        )

        val candidates = mutableListOf<Candidate>()
        allInstalled.forEach { app ->
            val pkg = app.packageName
            val isSys = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSys && pkg !in CONTAINABLE_PREINSTALLED_PACKAGES) return@forEach
            val isProtected = isPackageEffectivelyProtected(pkg, probe.autoCriticalSet)
            val isIgnored = pkg in ignoredSet
            val isGame = (app.category == ApplicationInfo.CATEGORY_GAME) || pkg in KNOWN_GAME_PACKAGES || pkg in probe.gameTurboSet
            val wakeups = probe.wakeupCounts[pkg] ?: 0
            val jobs = probe.jobCounts[pkg] ?: 0
            val activeSvcs = probe.activeServiceCounts[pkg] ?: 0
            val ramMb = probe.ramMbByPkg[pkg] ?: 0
            val fgMah = probe.fgMahByPkg[pkg] ?: 0f
            val fgMin = probe.fgMinByPkg[pkg] ?: 0f
            val bgMah = probe.bgMahByPkg[pkg] ?: 0f
            val bgMin = probe.bgMinByPkg[pkg] ?: 0f
            val hasLaunch = pm.getLaunchIntentForPackage(pkg) != null
            val prelim = evaluateParasiteMetrics(
                pkg = pkg,
                isSystem = isSys,
                isProtectedCritical = isProtected,
                isIgnoredDrainer = isIgnored,
                isGame = isGame,
                hasLaunchIntent = hasLaunch,
                activeMediaPkgs = probe.activeMediaPkgs,
                currentBgMode = "allow",
                fgMah = fgMah,
                fgMin = fgMin,
                bgMah = bgMah,
                wakeups = wakeups,
                jobs = jobs,
                activeSvcs = activeSvcs,
                ramMb = ramMb
            )
            if (prelim.score >= 35) {
                candidates.add(
                    Candidate(
                        app = app,
                        isSys = isSys,
                        isGame = isGame,
                        wakeups = wakeups,
                        jobs = jobs,
                        activeSvcs = activeSvcs,
                        ramMb = ramMb,
                        fgMah = fgMah,
                        fgMin = fgMin,
                        bgMah = bgMah,
                        bgMin = bgMin,
                        hasLaunch = hasLaunch
                    )
                )
            }
        }
        if (candidates.isEmpty()) return emptyList()

        val modeCmd = candidates.joinToString("\n") { c ->
            val p = c.app.packageName
            "echo \"$p|\$(cmd appops get $p RUN_ANY_IN_BACKGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)\""
        }
        val bgModeMap = shell.exec(modeCmd).stdout.lineSequence()
            .filter { it.contains("|") }
            .associate { line ->
                val pkg = line.substringBefore("|").trim()
                val mode = line.substringAfter("|").trim().ifBlank { "allow" }
                pkg to mode
            }

        return candidates.mapNotNull { c ->
            val pkg = c.app.packageName
            val bgMode = bgModeMap[pkg] ?: "allow"
            val eval = evaluateParasiteMetrics(
                pkg = pkg,
                isSystem = c.isSys,
                isProtectedCritical = false,
                isIgnoredDrainer = false,
                isGame = c.isGame,
                hasLaunchIntent = c.hasLaunch,
                activeMediaPkgs = probe.activeMediaPkgs,
                currentBgMode = bgMode,
                fgMah = c.fgMah,
                fgMin = c.fgMin,
                bgMah = c.bgMah,
                wakeups = c.wakeups,
                jobs = c.jobs,
                activeSvcs = c.activeSvcs,
                ramMb = c.ramMb
            )
            if (eval.severity == DrainSeverity.HIGH) {
                IntruderAlertItem(
                    packageName = pkg,
                    label = pm.getApplicationLabel(c.app).toString(),
                    drainScore = eval.score,
                    cause = eval.cause,
                    fgMinutes = c.fgMin,
                    bgMinutes = c.bgMin,
                    bgMah = c.bgMah,
                    wakeups = c.wakeups,
                    pendingJobs = c.jobs,
                    activeServices = c.activeSvcs,
                    ramMb = c.ramMb
                )
            } else null
        }
            .sortedByDescending { it.drainScore }
            .take(3)
    }

    /**
     * Strongest possible non-root containment so apps stay asleep even after stopping Shizuku.
     * In STRICT mode, also applies kernel-level BPF/netd background network block via cmd netpolicy.
     * Returns the verified updated item so the UI updates in ~180 ms without rescanning 60 apps.
     */
    suspend fun applyContainment(item: AppContainmentItem, level: ContainmentLevel): AppContainmentItem {
        val p = item.packageName
        val uid = runCatching { context.packageManager.getApplicationInfo(p, 0).uid }.getOrDefault(-1)
        val cmd = when (level) {
            ContainmentLevel.FREE -> buildString {
                appendLine("cmd app_hibernation set-state $p false 2>/dev/null")
                appendLine("cmd app_hibernation set-state --global $p false 2>/dev/null")
                appendLine("cmd appops set $p RUN_ANY_IN_BACKGROUND allow")
                appendLine("cmd appops set $p RUN_IN_BACKGROUND allow")
                appendLine("cmd appops set $p 10008 allow 2>/dev/null")
                appendLine("cmd appops set $p WAKE_LOCK allow")
                appendLine("cmd appops set $p SCHEDULE_EXACT_ALARM default")
                appendLine("cmd appops set --user 0 $p START_FOREGROUND default 2>/dev/null")
                appendLine("am set-standby-bucket $p active")
                if (uid > 0) appendLine("cmd netpolicy remove restrict-background-blacklist $uid 2>/dev/null")
                appendLine("cmd connectivity set-package-networking-enabled true $p 2>/dev/null")
                appendLine("cmd sensorservice reset-uid-state $p 2>/dev/null")
                PRIVACY_APPOPS.forEach { op -> appendLine("cmd appops set $p $op default 2>/dev/null") }
            }

            ContainmentLevel.ON_DEMAND_RARE -> buildString {
                // Keep cached apps warm in RAM so cgroup v2 freezer & Xiaomi greezer freeze them at 0% CPU without cold-start battery spikes
                appendLine("cmd app_hibernation set-state $p false 2>/dev/null")
                appendLine("cmd app_hibernation set-state --global $p false 2>/dev/null")
                appendLine("cmd appops set $p RUN_ANY_IN_BACKGROUND ignore")
                appendLine("cmd appops set $p RUN_IN_BACKGROUND ignore")
                if (!item.isGame) {
                    appendLine("cmd appops set $p WAKE_LOCK ignore")
                }
                appendLine("am set-standby-bucket $p rare")
                appendLine("cmd deviceidle whitelist -$p 2>/dev/null")
                if (uid > 0) appendLine("cmd netpolicy remove restrict-background-blacklist $uid 2>/dev/null")
            }

            ContainmentLevel.STRICT_RESTRICTED -> buildString {
                appendLine("cmd app_hibernation set-state $p false 2>/dev/null")
                appendLine("cmd app_hibernation set-state --global $p false 2>/dev/null")
                appendLine("cmd appops set $p RUN_ANY_IN_BACKGROUND ignore")
                appendLine("cmd appops set $p RUN_IN_BACKGROUND ignore")
                appendLine("cmd appops set $p 10008 ignore 2>/dev/null")
                if (!item.isGame) {
                    appendLine("cmd appops set $p WAKE_LOCK ignore")
                    appendLine("cmd appops set $p SCHEDULE_EXACT_ALARM ignore")
                }
                appendLine("am set-standby-bucket $p restricted")
                appendLine("cmd deviceidle whitelist -$p 2>/dev/null")
                if (uid > 0 && !item.isProtectedCritical) {
                    appendLine("cmd netpolicy add restrict-background-blacklist $uid 2>/dev/null")
                }
                appendLine("cmd jobscheduler cancel -u 0 $p 2>/dev/null")
                appendLine("am force-stop $p")
            }

            ContainmentLevel.HIBERNATED -> buildString {
                if (!item.isProtectedCritical && !item.isGame && !item.isSystem) {
                    appendLine("cmd app_hibernation set-state $p true 2>/dev/null")
                    appendLine("cmd app_hibernation set-state --global $p true 2>/dev/null")
                    appendLine("cmd appops set $p RUN_ANY_IN_BACKGROUND ignore")
                    appendLine("cmd appops set $p RUN_IN_BACKGROUND ignore")
                    appendLine("cmd appops set $p 10008 ignore 2>/dev/null")
                    if (!item.isGame) {
                        appendLine("cmd appops set $p WAKE_LOCK ignore")
                        appendLine("cmd appops set $p SCHEDULE_EXACT_ALARM ignore")
                    }
                    appendLine("am set-standby-bucket $p restricted")
                    appendLine("cmd deviceidle whitelist -$p 2>/dev/null")
                    if (uid > 0) appendLine("cmd netpolicy add restrict-background-blacklist $uid 2>/dev/null")
                    appendLine("cmd jobscheduler cancel -u 0 $p 2>/dev/null")
                    appendLine("am force-stop $p")
                }
            }
        }
        shell.exec(cmd)
        if (level == ContainmentLevel.FREE) {
            val saved = (prefs.getStringSet("user_sensor_idle_pkgs", emptySet()) ?: emptySet()).toMutableSet()
            if (saved.remove(p)) prefs.edit().putStringSet("user_sensor_idle_pkgs", saved).apply()
        }
        val verify = shell.exec(
            "echo \"\$(am get-standby-bucket $p 2>/dev/null)|\$(cmd appops get $p RUN_ANY_IN_BACKGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)|\$(cmd appops get $p WAKE_LOCK 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)|\$(cmd netpolicy list restrict-background-blacklist 2>/dev/null | grep -qw '$uid' && echo 1 || echo 0)|\$(cmd app_hibernation get-state $p 2>/dev/null)|\$(cmd appops get $p 10008 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1)\""
        ).stdout.split("|")
        val afterBkt = verify.getOrNull(0)?.trim()?.toIntOrNull() ?: when (level) {
            ContainmentLevel.FREE -> 10
            ContainmentLevel.ON_DEMAND_RARE -> 40
            ContainmentLevel.STRICT_RESTRICTED, ContainmentLevel.HIBERNATED -> 45
        }
        val afterBg = verify.getOrNull(1)?.trim().orEmpty().ifBlank { if (level == ContainmentLevel.FREE) "allow" else "ignore" }
        val afterWl = verify.getOrNull(2)?.trim().orEmpty().ifBlank { if (level == ContainmentLevel.FREE || item.isGame) "allow" else "ignore" }
        val afterNet = verify.getOrNull(3)?.trim() == "1"
        val afterHib = verify.getOrNull(4)?.trim() == "true"
        val afterAutoStart = verify.getOrNull(5)?.trim().let { it == "ignore" || it == "deny" }
        DebugLogger.ok("Containment", "$p -> ${level.label} | bg=$afterBg wl=$afterWl bkt=$afterBkt net=$afterNet hib=$afterHib m10008=$afterAutoStart")
        return item.copy(
            currentBgMode = afterBg,
            currentWakeLockMode = afterWl,
            currentBucket = afterBkt,
            isNetBlocked = afterNet,
            isHibernated = afterHib,
            isAutoStartBlocked = afterAutoStart,
            isTotalNetBlocked = if (level == ContainmentLevel.FREE) false else item.isTotalNetBlocked,
            isSensorsIdle = if (level == ContainmentLevel.FREE) false else item.isSensorsIdle,
            isPrivacyHardened = if (level == ContainmentLevel.FREE) false else item.isPrivacyHardened,
            isForegroundServiceBlocked = if (level == ContainmentLevel.FREE) false else item.isForegroundServiceBlocked,
            pendingJobCount = if (level == ContainmentLevel.STRICT_RESTRICTED || level == ContainmentLevel.HIBERNATED) 0 else item.pendingJobCount
        )
    }

    suspend fun toggleForegroundServiceBlock(item: AppContainmentItem, block: Boolean): AppContainmentItem {
        val p = item.packageName
        val mode = if (block) "ignore" else "default"
        shell.exec("cmd appops set --user 0 $p START_FOREGROUND $mode 2>/dev/null")
        val after = shell.exec("cmd appops get $p START_FOREGROUND 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1").stdout.trim()
        val verified = after == "ignore" || after == "deny"
        DebugLogger.ok("Foreground", "$p -> block=$block mode=$after verified=$verified")
        return item.copy(isForegroundServiceBlocked = verified)
    }

    suspend fun cancelPackageJobs(item: AppContainmentItem): AppContainmentItem {
        val p = item.packageName
        shell.exec("cmd jobscheduler cancel -u 0 $p 2>/dev/null")
        val remaining = shell.exec("dumpsys jobscheduler 2>/dev/null | grep -E '^  JOB ' | grep -c '$p/'").stdout.trim().toIntOrNull() ?: 0
        DebugLogger.ok("Jobs", "$p -> cancelled, remaining=$remaining")
        return item.copy(pendingJobCount = remaining)
    }

    suspend fun applyPreset(item: AppContainmentItem, preset: String): AppContainmentItem {
        val targetLevel = when (preset) {
            "normal" -> ContainmentLevel.FREE
            "strict" -> ContainmentLevel.ON_DEMAND_RARE
            "max" -> if (!item.isProtectedCritical && !item.isGame && !item.isSystem) {
                ContainmentLevel.HIBERNATED
            } else {
                ContainmentLevel.STRICT_RESTRICTED
            }
            else -> ContainmentLevel.ON_DEMAND_RARE
        }
        return applyContainment(item, targetLevel)
    }

    suspend fun toggleTotalFirewall(item: AppContainmentItem, block: Boolean): AppContainmentItem {
        if (item.isProtectedCritical) return item
        val p = item.packageName
        val cmd = if (block) {
            "cmd connectivity set-chain3-enabled true 2>/dev/null\ncmd connectivity set-package-networking-enabled false $p 2>/dev/null"
        } else {
            "cmd connectivity set-package-networking-enabled true $p 2>/dev/null"
        }
        shell.exec(cmd)
        val verified = shell.exec("cmd connectivity get-package-networking-enabled $p 2>/dev/null").stdout.contains(":deny")
        DebugLogger.ok("Firewall", "$p chain3 -> block=$block verified=$verified")
        return item.copy(isTotalNetBlocked = verified)
    }

    suspend fun toggleSensorsIdle(item: AppContainmentItem, idle: Boolean): AppContainmentItem {
        if (item.isProtectedCritical) return item
        val p = item.packageName
        val cmd = if (idle) {
            "cmd sensorservice set-uid-state $p idle 2>/dev/null"
        } else {
            "cmd sensorservice reset-uid-state $p 2>/dev/null"
        }
        val res = shell.exec(cmd)
        val saved = (prefs.getStringSet("user_sensor_idle_pkgs", emptySet()) ?: emptySet()).toMutableSet()
        if (idle && res.isSuccess) saved.add(p) else saved.remove(p)
        prefs.edit().putStringSet("user_sensor_idle_pkgs", saved).apply()
        DebugLogger.ok("Sensors", "$p -> idle=$idle exit=${res.exitCode}")
        return item.copy(isSensorsIdle = idle && res.isSuccess)
    }

    suspend fun togglePrivacyHardening(item: AppContainmentItem, harden: Boolean): AppContainmentItem {
        if (item.isProtectedCritical) return item
        val p = item.packageName
        val mode = if (harden) "ignore" else "default"
        val cmd = PRIVACY_APPOPS.joinToString("\n") { op -> "cmd appops set $p $op $mode 2>/dev/null" }
        shell.exec(cmd)
        val clipMode = shell.exec("cmd appops get $p READ_CLIPBOARD 2>/dev/null | grep -oE 'allow|ignore|deny' | head -n1").stdout.trim()
        val verified = clipMode == "ignore" || clipMode == "deny"
        DebugLogger.ok("Privacy", "$p -> harden=$harden clip=$clipMode verified=$verified")
        return item.copy(isPrivacyHardened = verified)
    }

    suspend fun applyRecommendedBatch(items: List<AppContainmentItem>): Int {
        val targets = items.filter { !it.isProtectedCritical }
        val sb = StringBuilder()
        targets.forEach { item ->
            val p = item.packageName
            val uid = runCatching { context.packageManager.getApplicationInfo(p, 0).uid }.getOrDefault(-1)
            sb.appendLine("cmd appops set $p RUN_ANY_IN_BACKGROUND ignore 2>/dev/null")
            sb.appendLine("cmd appops set $p RUN_IN_BACKGROUND ignore 2>/dev/null")
            sb.appendLine("cmd deviceidle whitelist -$p 2>/dev/null")
            if (!item.isGame) {
                sb.appendLine("cmd appops set $p WAKE_LOCK ignore 2>/dev/null")
            }
            if (item.recommendedLevel == ContainmentLevel.STRICT_RESTRICTED) {
                if (!item.isGame) sb.appendLine("cmd appops set $p SCHEDULE_EXACT_ALARM ignore 2>/dev/null")
                sb.appendLine("cmd appops set $p 10008 ignore 2>/dev/null")
                sb.appendLine("am set-standby-bucket $p restricted 2>/dev/null")
                if (uid > 0) sb.appendLine("cmd netpolicy add restrict-background-blacklist $uid 2>/dev/null")
                sb.appendLine("am force-stop $p 2>/dev/null")
            } else {
                // Allow use_freezer / greezer to freeze Dormida apps in RAM without cold-start eviction
                sb.appendLine("am set-standby-bucket $p rare 2>/dev/null")
            }
        }
        // Also cold-stop unused system daemons using Android 17 stay_stopped=true + 10008
        UNUSED_SYSTEM_DAEMONS.forEach { d ->
            sb.appendLine("cmd appops set $d RUN_ANY_IN_BACKGROUND ignore 2>/dev/null")
            sb.appendLine("cmd appops set $d WAKE_LOCK ignore 2>/dev/null")
            sb.appendLine("cmd appops set $d 10008 ignore 2>/dev/null")
            sb.appendLine("cmd appops set $d SCHEDULE_EXACT_ALARM ignore 2>/dev/null")
            sb.appendLine("am set-standby-bucket $d restricted 2>/dev/null")
            sb.appendLine("am force-stop $d 2>/dev/null")
        }
        shell.exec(sb.toString())
        return targets.size + UNUSED_SYSTEM_DAEMONS.size
    }

    suspend fun coldStopSystemDaemonsOnly(): Int {
        val sb = StringBuilder()
        UNUSED_SYSTEM_DAEMONS.forEach { d ->
            sb.appendLine("cmd appops set $d RUN_ANY_IN_BACKGROUND ignore 2>/dev/null")
            sb.appendLine("cmd appops set $d WAKE_LOCK ignore 2>/dev/null")
            sb.appendLine("cmd appops set $d 10008 ignore 2>/dev/null")
            sb.appendLine("cmd appops set $d SCHEDULE_EXACT_ALARM ignore 2>/dev/null")
            sb.appendLine("am set-standby-bucket $d restricted 2>/dev/null")
            sb.appendLine("am force-stop $d 2>/dev/null")
        }
        shell.exec(sb.toString())
        return UNUSED_SYSTEM_DAEMONS.size
    }

    suspend fun restoreAllUserApps(items: List<AppContainmentItem>): Int {
        val sb = StringBuilder()
        items.forEach { item ->
            val p = item.packageName
            val uid = runCatching { context.packageManager.getApplicationInfo(p, 0).uid }.getOrDefault(-1)
            sb.appendLine("cmd app_hibernation set-state $p false 2>/dev/null")
            sb.appendLine("cmd app_hibernation set-state --global $p false 2>/dev/null")
            sb.appendLine("cmd appops set $p RUN_ANY_IN_BACKGROUND allow 2>/dev/null")
            sb.appendLine("cmd appops set $p RUN_IN_BACKGROUND allow 2>/dev/null")
            sb.appendLine("cmd appops set $p 10008 allow 2>/dev/null")
            sb.appendLine("cmd appops set $p WAKE_LOCK allow 2>/dev/null")
            sb.appendLine("cmd appops set $p SCHEDULE_EXACT_ALARM default 2>/dev/null")
            sb.appendLine("am set-standby-bucket $p active 2>/dev/null")
            if (uid > 0) sb.appendLine("cmd netpolicy remove restrict-background-blacklist $uid 2>/dev/null")
            sb.appendLine("cmd connectivity set-package-networking-enabled true $p 2>/dev/null")
            sb.appendLine("cmd sensorservice reset-uid-state $p 2>/dev/null")
            PRIVACY_APPOPS.forEach { op -> sb.appendLine("cmd appops set $p $op default 2>/dev/null") }
        }
        sb.appendLine("cmd connectivity set-chain3-enabled false 2>/dev/null")
        prefs.edit().remove("user_sensor_idle_pkgs").apply()
        shell.exec(sb.toString())
        DebugLogger.ok("Containment", "Restauradas ${items.size} apps de usuario a estado Libre.")
        return items.size
    }

    suspend fun cleanLockedAppsKeepingOnly(keepPackages: List<String>): Boolean {
        val pkgsJson = keepPackages.joinToString(",") { "\"$it\"" }
        val payload = """[{"u":0,"pkgs":[$pkgsJson]},{"u":-100,"pkgs":["com.xiaomi.bsgamecenter","com.jeejen.family.miui"]}]"""
        return shell.exec("settings put system locked_apps '$payload'").isSuccess
    }
}
