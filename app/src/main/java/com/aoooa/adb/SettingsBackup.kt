package com.aoooa.adb

import android.content.SharedPreferences
import android.util.JsonReader
import android.util.JsonToken
import com.aoooa.adb.mcp.McpRuleType
import com.aoooa.adb.model.CommandItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val bearerToken = Regex("[A-Za-z0-9._~+/-]+=*")
internal fun validMcpToken(value: String) = bearerToken.matches(value)

internal fun writeDocument(stream: OutputStream?, content: String) {
    checkNotNull(stream).use { it.write(content.toByteArray(Charsets.UTF_8)) }
}

/** Version 1. Only a fully validated file can produce an editor transaction. */
internal class SettingsBackup private constructor(
    val theme: Int?, val color: Long?, val lang: String?, val scan: Int?,
    private val categories: String?, commands: JSONArray, private val rules: String?,
    private val auth: Boolean?, private val token: String?, private val port: Int?
) {
    val affectsMcp = rules != null || auth != null || token != null || port != null
    val commandCount = commands.length()

    private val values = mapOf(
        "theme_mode" to theme, "theme_primary_color" to color, "lang" to lang,
        "lan_scan_action" to scan, "user_custom_categories_json" to categories,
        "custom_commands_json" to commands.toString(), "mcp_rules_json" to rules, "mcp_auth_enabled" to auth,
        "mcp_auth_token" to token, "mcp_port" to port, "mcp_enabled" to if (affectsMcp) false else null
    ).filterValues { it != null }

    private fun stage(editor: SharedPreferences.Editor, data: Map<String, Any?>) = editor.apply {
        for ((key, value) in data) when (value) {
            null -> remove(key)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is String -> if (key == "lang" && value == Prefs.SYSTEM_LANGUAGE) remove(key) else putString(key, value)
            is Boolean -> putBoolean(key, value)
            else -> error(key)
        }
    }

    fun applyTo(storage: SharedPreferences) {
        val before = storage.all
        val rollback = stage(storage.edit(), values.keys.associateWith { before[it] })
        try {
            check(stage(storage.edit(), values).commit())
        } catch (e: Exception) {
            // A failed disk write can already have changed the in-memory map.
            rollback.commit()
            throw e
        }
    }

    companion object {
        fun export(includeMcp: Boolean) = JSONObject().apply {
            put("version", 1)
            put("appName", "aoooa-adb")
            put("exportTime", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).format(Date()))
            put("preferences", JSONObject().apply {
                put("themeMode", Prefs.themeMode)
                put("themePrimaryColor", Prefs.themePrimaryColor)
                put("lang", Prefs.lang)
                // Older ADB+ and upstream 2.10.3 read different keys in version 1 backups.
                val followSystem = Prefs.isLanguageFollowSystem
                put("followSystemLanguage", followSystem)
                put("langFollowSystem", followSystem)
                put("lanScanAction", Prefs.lanScanAction)
            })
            put("customCategories", JSONArray(Prefs.loadCustomCategories()))
            put("commands", JSONArray(Prefs.loadCommands().map { it.toJson() }))
            if (includeMcp) {
                put("mcpRules", JSONArray(Prefs.mcpRulesJson.ifBlank { "[]" }))
                put("mcpAuthEnabled", Prefs.mcpAuthEnabled)
                put("mcpAuthToken", Prefs.mcpAuthToken.also { require(validMcpToken(it)) })
                put("mcpPort", Prefs.mcpPort)
            }
        }

        // Android's JSONObject accepts trailing input, duplicate names and non-JSON syntax.
        private fun JsonReader.value(depth: Int = 0): Any {
            require(depth <= 6)
            return when (peek()) {
                JsonToken.BEGIN_OBJECT -> JSONObject().also { obj ->
                    beginObject()
                    while (hasNext()) {
                        val key = nextName()
                        require(!obj.has(key))
                        obj.put(key, value(depth + 1))
                    }
                    endObject()
                }
                JsonToken.BEGIN_ARRAY -> JSONArray().also { array ->
                    beginArray()
                    while (hasNext()) array.put(value(depth + 1))
                    endArray()
                }
                JsonToken.STRING -> nextString()
                JsonToken.NUMBER -> nextString().toLongOrNull() ?: error("number")
                JsonToken.BOOLEAN -> nextBoolean()
                else -> error("value")
            }
        }

        private inline fun <reified T> JSONObject.field(key: String): T? =
            if (!has(key)) null else get(key) as? T ?: error(key)

        private fun JSONObject.number(key: String, range: IntRange) =
            field<Long>(key)?.also { require(it in range) }?.toInt()

        private fun JSONArray.strings() = (0 until length()).map {
            (get(it) as String).also { text -> require(text.isNotBlank()) }
        }.also { require(it.distinct().size == it.size) }

        private fun JSONArray.records(validate: (JSONObject) -> Unit): JSONArray {
            val ids = mutableSetOf<String>()
            for (i in 0 until length()) {
                val obj = getJSONObject(i)
                val id = obj.field<String>("id") ?: java.util.UUID.randomUUID().toString()
                require(id.isNotBlank() && ids.add(id))
                obj.put("id", id)
                validate(obj)
            }
            return this
        }

        // JsonReader on older Android tolerates uppercase literals and unknown escapes.
        private fun checkTokens(text: String) {
            var quoted = false
            var index = 0
            while (index < text.length) {
                val c = text[index++]
                when {
                    c == '"' -> quoted = !quoted
                    quoted && c == '\\' -> {
                        val escape = text[index++]
                        require(escape in "\"\\/bfnrtu")
                        if (escape == 'u') repeat(4) { require(text[index++] in "0123456789abcdefABCDEF") }
                    }
                    quoted -> require(c >= ' ')
                    c == 't' -> { require(text.startsWith("rue", index)); index += 3 }
                    c == 'f' -> { require(text.startsWith("alse", index)); index += 4 }
                    else -> require(c in " \r\n\t{}[],:-0123456789")
                }
            }
            require(!quoted)
        }

        fun parse(text: String): SettingsBackup {
            checkTokens(text)
            val root = JsonReader(text.reader()).use {
                val obj = it.value() as JSONObject
                require(it.peek() == JsonToken.END_DOCUMENT)
                obj
            }
            require(root.field<Long>("version") == 1L)
            require((root.field<String>("appName") ?: "aoooa-adb") == "aoooa-adb")
            val prefs = root.field<JSONObject>("preferences") ?: JSONObject()
            val savedLang = prefs.field<String>("lang")
            val supported = setOf("ru", "en", "zh")
            require(savedLang == null || savedLang in supported)
            val plusFollow = prefs.field<Boolean>("followSystemLanguage")
            val upstreamFollow = prefs.field<Boolean>("langFollowSystem")
            require(plusFollow == null || upstreamFollow == null || plusFollow == upstreamFollow)
            val lang = if ((plusFollow ?: upstreamFollow) == true) Prefs.SYSTEM_LANGUAGE else savedLang
            val color = prefs.field<Long>("themePrimaryColor")
            require(color == null || color in Int.MIN_VALUE.toLong()..0xffffffffL)
            val categories = root.field<JSONArray>("customCategories")?.also { it.strings() }
            val commands = root.getJSONArray("commands").records { obj ->
                require(!obj.getString("id").startsWith("header_"))
                require(!obj.field<String>("command").isNullOrBlank())
                require((obj.field<String>("category") ?: "custom").isNotBlank())
                obj.field<Boolean>("isBuiltin")
                obj.field<Boolean>("favorite")
                obj.field<Boolean>("confirmRun")
                val names = mapOf("zh" to obj.field<String>("nameZh"), "en" to obj.field<String>("nameEn"),
                    "ru" to obj.field<String>("nameRu"))
                require(names.values.any { !it.isNullOrBlank() })
                obj.field<JSONArray>("explicitTitles")?.strings()?.forEach {
                    require(it in supported && !names[it].isNullOrBlank())
                }
                CommandItem.fromJson(obj)
            }
            val rules = root.field<JSONArray>("mcpRules")?.records {
                McpRuleType.valueOf(requireNotNull(it.field<String>("type")))
                require(!it.field<String>("pattern").isNullOrBlank())
                it.field<String>("description")
            }
            val token = root.field<String>("mcpAuthToken")
            require(token == null || validMcpToken(token))
            return SettingsBackup(prefs.number("themeMode", 0..2), color, lang,
                prefs.number("lanScanAction", 0..1), categories?.toString(), commands, rules?.toString(),
                root.field<Boolean>("mcpAuthEnabled"), token, root.number("mcpPort", 1024..65535))
        }
    }
}
