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

internal fun writeDocument(stream: OutputStream?, content: String) {
    checkNotNull(stream).use { it.write(content.toByteArray(Charsets.UTF_8)) }
}

/** Version 1. Only a fully validated file can produce an editor transaction. */
internal class SettingsBackup private constructor(
    val theme: Int?, val color: Long?, val lang: String?, val scan: Int?,
    private val categories: String?, private val commands: String, private val rules: String?,
    private val auth: Boolean?, private val token: String?, private val port: Int?
) {
    val affectsMcp = rules != null || auth != null || token != null || port != null

    fun stage(editor: SharedPreferences.Editor) = editor.apply {
        theme?.let { putInt("theme_mode", it) }
        color?.let { putLong("theme_primary_color", it) }
        lang?.let { putString("lang", it) }
        scan?.let { putInt("lan_scan_action", it) }
        categories?.let { putString("user_custom_categories_json", it) }
        putString("custom_commands_json", commands)
        rules?.let { putString("mcp_rules_json", it) }
        auth?.let { putBoolean("mcp_auth_enabled", it) }
        token?.let { putString("mcp_auth_token", it) }
        port?.let { putInt("mcp_port", it) }
        if (affectsMcp) putBoolean("mcp_enabled", false)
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
                put("lanScanAction", Prefs.lanScanAction)
            })
            put("customCategories", JSONArray(Prefs.loadCustomCategories()))
            put("commands", JSONArray(Prefs.loadCommands().map { it.toJson() }))
            if (includeMcp) {
                put("mcpRules", JSONArray(Prefs.mcpRulesJson.ifBlank { "[]" }))
                put("mcpAuthEnabled", Prefs.mcpAuthEnabled)
                put("mcpAuthToken", Prefs.mcpAuthToken)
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

        fun parse(text: String): SettingsBackup {
            val root = JsonReader(text.reader()).use {
                val obj = it.value() as JSONObject
                require(it.peek() == JsonToken.END_DOCUMENT)
                obj
            }
            require(root.field<Long>("version") == 1L)
            require((root.field<String>("appName") ?: "aoooa-adb") == "aoooa-adb")
            val prefs = root.field<JSONObject>("preferences") ?: JSONObject()
            val lang = prefs.field<String>("lang")
            val supported = setOf("ru", "en", "zh")
            require(lang == null || lang in supported)
            val color = prefs.field<Long>("themePrimaryColor")
            require(color == null || color in Int.MIN_VALUE.toLong()..0xffffffffL)
            val categories = root.field<JSONArray>("customCategories")?.also { it.strings() }
            val commands = root.getJSONArray("commands").records { obj ->
                require(!obj.field<String>("command").isNullOrBlank())
                require((obj.field<String>("category") ?: "custom").isNotBlank())
                obj.field<Boolean>("isBuiltin")
                val names = mapOf("zh" to obj.field<String>("nameZh"), "en" to obj.field<String>("nameEn"),
                    "ru" to obj.field<String>("nameRu"))
                require(names.values.any { !it.isNullOrBlank() })
                obj.field<JSONArray>("explicitTitles")?.strings()?.forEach {
                    require(it in supported && !names[it].isNullOrBlank())
                }
                CommandItem.fromJson(obj)
            }
            require(commands.length() > 0)
            val rules = root.field<JSONArray>("mcpRules")?.records {
                McpRuleType.valueOf(requireNotNull(it.field<String>("type")))
                require(!it.field<String>("pattern").isNullOrBlank())
                it.field<String>("description")
            }
            val token = root.field<String>("mcpAuthToken")
            require(token == null || (token.isNotBlank() && token.none(Char::isISOControl)))
            return SettingsBackup(prefs.number("themeMode", 0..2), color, lang,
                prefs.number("lanScanAction", 0..1), categories?.toString(), commands.toString(), rules?.toString(),
                root.field<Boolean>("mcpAuthEnabled"), token, root.number("mcpPort", 1024..65535))
        }
    }
}
