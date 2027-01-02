package com.megabyte11.hypersuck.domain.parser

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

enum class PresetFormat { CANTA, HYPERSUCK_JSON, GENERIC_JSON, PLAIN_TEXT }

data class ParsedPreset(
    val format: PresetFormat,
    val name: String = "",
    val description: String = "",
    val version: String = "",
    val createdDateMs: Long? = null,
    val packages: List<String> = emptyList(),
    val invalidEntryCount: Int = 0
)

sealed class PresetParseResult {
    data class Success(val preset: ParsedPreset) : PresetParseResult()
    data class Error(val errorKey: String, val detail: String = "") : PresetParseResult()
}

/**
 * Resilient parser for Debloat presets supporting:
 * 1) Official Canta JSON format (`name`, `description`, `createdDate`, `version`, `apps`)
 * 2) Native HyperSuck JSON format (`app`, `device`, `os`, `packages`)
 * 3) Generic JSON arrays / objects with `list`
 * 4) Plain-text `.txt` package lists (`#`/`//` comments and `package:` prefixes)
 *
 * Safely strips BOMs, smart quotes, Markdown code fences, and garbage text around `{...}` / `[...]`,
 * and deduplicates valid package names while preserving insertion order.
 */
object PresetParser {

    val PKG_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")
    private val CODE_FENCE_REGEX = Regex("```(?:json|txt|text)?\\s*([\\s\\S]*?)\\s*```", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): PresetParseResult {
        var text = rawInput
            .removePrefix("\uFEFF")
            .replace('\u201C', '"')
            .replace('\u201D', '"')
            .replace('\u2018', '\'')
            .replace('\u2019', '\'')
            .trim()

        if (text.isEmpty()) {
            return PresetParseResult.Error("debloat_parse_err_empty")
        }

        // Unwrap Markdown code fences when copied from chat apps
        CODE_FENCE_REGEX.find(text)?.let { match ->
            val inner = match.groupValues[1].trim()
            if (inner.isNotEmpty()) text = inner
        }

        val firstObj = text.indexOf('{')
        val firstArr = text.indexOf('[')
        val jsonStart = when {
            firstObj >= 0 && firstArr >= 0 -> minOf(firstObj, firstArr)
            firstObj >= 0 -> firstObj
            firstArr >= 0 -> firstArr
            else -> -1
        }

        if (jsonStart >= 0) {
            val openChar = text[jsonStart]
            val extracted = extractBalancedJson(text, jsonStart)
                ?: return PresetParseResult.Error(
                    errorKey = "debloat_parse_err_json",
                    detail = if (openChar == '{') "missing '}'" else "missing ']'"
                )
            return parseJsonBlock(extracted)
        }

        return parsePlainText(text)
    }

    private fun extractBalancedJson(text: String, startIndex: Int): String? {
        val openChar = text[startIndex]
        val closeChar = if (openChar == '{') '}' else ']'
        var depth = 0
        var inString = false
        var escaped = false

        for (i in startIndex until text.length) {
            val c = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    openChar -> depth++
                    closeChar -> {
                        depth--
                        if (depth == 0) {
                            return text.substring(startIndex, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun parseJsonBlock(jsonText: String): PresetParseResult {
        val trimmed = jsonText.trim()
        return try {
            if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                val isCanta = obj.has("apps")
                val isHyperSuck = obj.has("packages") ||
                    obj.optString("app").equals("HyperSuck", ignoreCase = true)

                val arr = when {
                    isCanta -> obj.optJSONArray("apps")
                    obj.has("packages") -> obj.optJSONArray("packages")
                    obj.has("list") -> obj.optJSONArray("list")
                    else -> null
                } ?: return PresetParseResult.Error("debloat_parse_err_no_apps")

                val format = when {
                    isCanta -> PresetFormat.CANTA
                    isHyperSuck -> PresetFormat.HYPERSUCK_JSON
                    else -> PresetFormat.GENERIC_JSON
                }

                val name = obj.optString("name").trim().ifBlank {
                    if (format == PresetFormat.HYPERSUCK_JSON) obj.optString("device").trim() else ""
                }
                val description = obj.optString("description").trim()
                val version = obj.optString("version").trim()
                val createdDateMs = if (obj.has("createdDate")) {
                    obj.optLong("createdDate", 0L).takeIf { it > 0L }
                } else null

                val (pkgs, invalidCount) = extractPackagesFromArray(arr)
                if (pkgs.isEmpty()) {
                    return PresetParseResult.Error("debloat_parse_err_no_valid_pkgs")
                }

                PresetParseResult.Success(
                    ParsedPreset(
                        format = format,
                        name = name,
                        description = description,
                        version = version,
                        createdDateMs = createdDateMs,
                        packages = pkgs,
                        invalidEntryCount = invalidCount
                    )
                )
            } else {
                val arr = JSONArray(trimmed)
                val (pkgs, invalidCount) = extractPackagesFromArray(arr)
                if (pkgs.isEmpty()) {
                    return PresetParseResult.Error("debloat_parse_err_no_valid_pkgs")
                }
                PresetParseResult.Success(
                    ParsedPreset(
                        format = PresetFormat.GENERIC_JSON,
                        packages = pkgs,
                        invalidEntryCount = invalidCount
                    )
                )
            }
        } catch (e: JSONException) {
            PresetParseResult.Error(
                errorKey = "debloat_parse_err_json",
                detail = e.message.orEmpty().take(90)
            )
        }
    }

    private fun extractPackagesFromArray(arr: JSONArray): Pair<List<String>, Int> {
        val found = linkedSetOf<String>()
        var invalidCount = 0

        for (i in 0 until arr.length()) {
            val elem = arr.opt(i)
            val raw = when (elem) {
                is String -> elem
                is JSONObject -> elem.optString("packageName")
                    .ifBlank { elem.optString("package") }
                    .ifBlank { elem.optString("id") }
                else -> ""
            }
            val cleaned = cleanToken(raw)
            if (cleaned.isEmpty()) {
                if (elem != null && elem != JSONObject.NULL) invalidCount++
            } else if (PKG_REGEX.matches(cleaned)) {
                found.add(cleaned)
            } else {
                invalidCount++
            }
        }
        return found.toList() to invalidCount
    }

    private fun parsePlainText(text: String): PresetParseResult {
        val found = linkedSetOf<String>()
        var invalidCount = 0

        text.lineSequence().forEach { rawLine ->
            val noHash = rawLine.substringBefore('#')
            val noSlash = noHash.substringBefore("//")
            val trimmed = noSlash.trim()
            if (trimmed.isEmpty()) return@forEach
            val firstToken = trimmed.split(Regex("[\\s,;]+")).firstOrNull().orEmpty()
            val cleaned = cleanToken(firstToken)
            if (cleaned.isEmpty()) return@forEach
            if (PKG_REGEX.matches(cleaned)) found.add(cleaned) else invalidCount++
        }

        return if (found.isEmpty()) {
            PresetParseResult.Error("debloat_parse_err_no_valid_pkgs")
        } else {
            PresetParseResult.Success(
                ParsedPreset(
                    format = PresetFormat.PLAIN_TEXT,
                    packages = found.toList(),
                    invalidEntryCount = invalidCount
                )
            )
        }
    }

    private fun cleanToken(token: String): String =
        token.trim()
            .removePrefix("package:")
            .trim()
            .trim('"', '\'', ',', ';')
}
