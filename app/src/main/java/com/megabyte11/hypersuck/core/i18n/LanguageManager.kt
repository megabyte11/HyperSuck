package com.megabyte11.hypersuck.core.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.megabyte11.hypersuck.domain.model.DebloatEntry
import com.megabyte11.hypersuck.domain.model.MythEntry
import com.megabyte11.hypersuck.domain.model.QuickProfile
import com.megabyte11.hypersuck.domain.model.TweakItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class TweakText(
    val title: String = "",
    val shortDesc: String = "",
    val detailedInfo: String = "",
    val impactNote: String = "",
    val revertNote: String = "",
    val warningNote: String = ""
)

@Serializable
data class ProfileText(
    val name: String = "",
    val tagline: String = "",
    val badge: String = "",
    val whatItDoesList: List<String> = emptyList(),
    val whatItDoesNotTouch: String = ""
)

@Serializable
data class MythText(
    val claim: String = "",
    val verdict: String = "",
    val explanation: String = ""
)

@Serializable
data class DebloatText(
    val name: String = "",
    val whatItDoes: String = "",
    val ecosystemWarning: String = ""
)

@Serializable
data class LanguagePack(
    val code: String,
    val name: String,
    val shortCode: String,
    val flag: String = "🌐",
    val strings: Map<String, String> = emptyMap(),
    val tweaks: Map<String, TweakText> = emptyMap(),
    val profiles: Map<String, ProfileText> = emptyMap(),
    val myths: Map<String, MythText> = emptyMap(),
    val debloat: Map<String, DebloatText> = emptyMap()
)

class AppStrings(
    val pack: LanguagePack,
    private val fallback: LanguagePack
) {
    val code: String get() = pack.code
    val shortCode: String get() = pack.shortCode
    val flag: String get() = pack.flag
    val displayName: String get() = pack.name

    fun str(key: String, vararg args: Any): String {
        var template = pack.strings[key] ?: fallback.strings[key] ?: key
        args.forEachIndexed { idx, arg ->
            template = template.replace("{$idx}", arg.toString())
        }
        return template
    }

    fun tweak(item: TweakItem): TweakText {
        val loc = pack.tweaks[item.id]
        val fb = fallback.tweaks[item.id]
        return TweakText(
            title = loc?.title?.takeIf { it.isNotBlank() }
                ?: fb?.title?.takeIf { it.isNotBlank() } ?: item.title,
            shortDesc = loc?.shortDesc?.takeIf { it.isNotBlank() }
                ?: fb?.shortDesc?.takeIf { it.isNotBlank() } ?: item.shortDesc,
            detailedInfo = loc?.detailedInfo?.takeIf { it.isNotBlank() }
                ?: fb?.detailedInfo?.takeIf { it.isNotBlank() } ?: item.detailedInfo,
            impactNote = loc?.impactNote?.takeIf { it.isNotBlank() }
                ?: fb?.impactNote?.takeIf { it.isNotBlank() } ?: item.impactNote,
            revertNote = loc?.revertNote?.takeIf { it.isNotBlank() }
                ?: fb?.revertNote?.takeIf { it.isNotBlank() } ?: item.revertNote,
            warningNote = if (item.warningNote.isBlank()) ""
            else loc?.warningNote?.takeIf { it.isNotBlank() }
                ?: fb?.warningNote?.takeIf { it.isNotBlank() } ?: item.warningNote
        )
    }

    fun profile(item: QuickProfile, postCount: Int, masterCount: Int): ProfileText {
        val loc = pack.profiles[item.id]
        val fb = fallback.profiles[item.id]
        fun fmt(s: String): String = s
            .replace("{post_count}", postCount.toString())
            .replace("{master_count}", masterCount.toString())

        val name = fmt(loc?.name?.takeIf { it.isNotBlank() } ?: fb?.name?.takeIf { it.isNotBlank() } ?: item.name)
        val tagline = fmt(loc?.tagline?.takeIf { it.isNotBlank() } ?: fb?.tagline?.takeIf { it.isNotBlank() } ?: item.tagline)
        val badge = fmt(loc?.badge?.takeIf { it.isNotBlank() } ?: fb?.badge?.takeIf { it.isNotBlank() } ?: item.badge)
        val list = (loc?.whatItDoesList?.takeIf { it.isNotEmpty() }
            ?: fb?.whatItDoesList?.takeIf { it.isNotEmpty() } ?: item.whatItDoesList).map(::fmt)
        val notTouch = fmt(
            loc?.whatItDoesNotTouch?.takeIf { it.isNotBlank() }
                ?: fb?.whatItDoesNotTouch?.takeIf { it.isNotBlank() } ?: item.whatItDoesNotTouch
        )
        return ProfileText(name, tagline, badge, list, notTouch)
    }

    fun myth(index: Int, item: MythEntry): MythText {
        val key = index.toString()
        val loc = pack.myths[key]
        val fb = fallback.myths[key]
        return MythText(
            claim = loc?.claim?.takeIf { it.isNotBlank() } ?: fb?.claim?.takeIf { it.isNotBlank() } ?: item.claim,
            verdict = loc?.verdict?.takeIf { it.isNotBlank() } ?: fb?.verdict?.takeIf { it.isNotBlank() } ?: item.verdict,
            explanation = loc?.explanation?.takeIf { it.isNotBlank() } ?: fb?.explanation?.takeIf { it.isNotBlank() } ?: item.explanation
        )
    }

    fun debloat(item: DebloatEntry): DebloatText {
        val loc = pack.debloat[item.packageName]
        val fb = fallback.debloat[item.packageName]
        return DebloatText(
            name = loc?.name?.takeIf { it.isNotBlank() } ?: fb?.name?.takeIf { it.isNotBlank() } ?: item.name,
            whatItDoes = loc?.whatItDoes?.takeIf { it.isNotBlank() }
                ?: fb?.whatItDoes?.takeIf { it.isNotBlank() } ?: item.whatItDoes,
            ecosystemWarning = loc?.ecosystemWarning?.takeIf { it.isNotBlank() }
                ?: fb?.ecosystemWarning?.takeIf { it.isNotBlank() } ?: item.ecosystemWarning
        )
    }
}

class LanguageManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    val availableLanguages: List<LanguagePack>
    private val byCode: Map<String, LanguagePack>
    private val fallbackPack: LanguagePack

    private val _currentStrings: MutableStateFlow<AppStrings>
    val currentStrings: StateFlow<AppStrings>

    init {
        val discovered = discoverLanguagePacks(context)
        val priority = listOf("es", "en", "pt-BR")
        availableLanguages = discovered.sortedWith(
            compareBy<LanguagePack> {
                val idx = priority.indexOfFirst { p -> p.equals(it.code, ignoreCase = true) }
                if (idx >= 0) idx else 100
            }.thenBy { it.name.lowercase(Locale.ROOT) }
        )
        byCode = availableLanguages.associateBy { it.code.lowercase(Locale.ROOT) }
        fallbackPack = byCode["en"]
            ?: byCode["es"]
            ?: availableLanguages.firstOrNull()
            ?: LanguagePack(code = "en", name = "English", shortCode = "EN", flag = "🇺🇸")

        val saved = prefs.getString(KEY_LANG, null)
        val initial = resolveInitialPack(saved)
        _currentStrings = MutableStateFlow(AppStrings(initial, fallbackPack))
        currentStrings = _currentStrings.asStateFlow()
    }

    fun selectLanguage(code: String) {
        val pack = byCode[code.lowercase(Locale.ROOT)] ?: return
        prefs.edit().putString(KEY_LANG, pack.code).apply()
        _currentStrings.value = AppStrings(pack, fallbackPack)
    }

    private fun resolveInitialPack(savedCode: String?): LanguagePack {
        if (!savedCode.isNullOrBlank()) {
            byCode[savedCode.lowercase(Locale.ROOT)]?.let { return it }
        }
        val sys = Locale.getDefault()
        val langTag = sys.toLanguageTag().lowercase(Locale.ROOT)
        val lang = sys.language.lowercase(Locale.ROOT)

        // 1. Exact BCP-47 tag match
        byCode[langTag]?.let { return it }
        // 2. Spanish family (es, es-CO, es-MX, es-ES, es-VE, es-419, etc.)
        if (lang == "es") byCode["es"]?.let { return it }
        // 3. Portuguese family (pt, pt-BR, pt-PT)
        if (lang == "pt") {
            byCode["pt-br"]?.let { return it }
            availableLanguages.firstOrNull { it.code.lowercase(Locale.ROOT).startsWith("pt") }?.let { return it }
        }
        // 4. English family (en, en-US, en-GB, etc.)
        if (lang == "en") byCode["en"]?.let { return it }
        // 5. Any community language matching system language prefix
        availableLanguages.firstOrNull {
            val c = it.code.lowercase(Locale.ROOT)
            c == lang || c.startsWith("$lang-")
        }?.let { return it }
        // 6. Default fallback -> English
        return fallbackPack
    }

    private fun discoverLanguagePacks(context: Context): List<LanguagePack> {
        val found = linkedMapOf<String, LanguagePack>()
        val candidates = mutableListOf<String>()
        runCatching { context.assets.list("") }.getOrNull()
            ?.filter { it.endsWith(".json", ignoreCase = true) }
            ?.forEach { candidates.add(it) }
        runCatching { context.assets.list("lang") }.getOrNull()
            ?.filter { it.endsWith(".json", ignoreCase = true) }
            ?.forEach { candidates.add("lang/$it") }

        candidates.forEach { assetPath ->
            runCatching {
                val raw = context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val pack = json.decodeFromString(LanguagePack.serializer(), raw)
                if (pack.code.isNotBlank() && pack.name.isNotBlank()) {
                    found[pack.code.lowercase(Locale.ROOT)] = pack
                }
            }
        }
        return found.values.toList()
    }

    companion object {
        private const val PREFS_NAME = "hypersuck_prefs"
        private const val KEY_LANG = "selected_lang_code"
    }
}

val LocalStrings = staticCompositionLocalOf<AppStrings> {
    error("LocalStrings not provided")
}

@Composable
fun tr(key: String, vararg args: Any): String = LocalStrings.current.str(key, *args)
