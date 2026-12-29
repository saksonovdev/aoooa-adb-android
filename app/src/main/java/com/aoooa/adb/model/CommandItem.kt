package com.aoooa.adb.model

import com.aoooa.adb.Prefs
import org.json.JSONArray
import org.json.JSONObject

/**
 * 快捷命令数据实体
 */
data class CommandItem(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val command: String,
    val category: String = "framework", // framework / system / power / fastboot / custom
    val isBuiltin: Boolean = false,
    val nameRu: String = "",
    val explicitTitles: Set<String>? = null,
    val favorite: Boolean = false,
    val confirmRun: Boolean = false
) {
    val requiresConfirmation: Boolean
        get() = confirmRun || (isBuiltin && presetNeedsConfirmation(command))

    fun displayName(lang: String): String = when (lang) {
        "zh" -> nameZh.ifBlank { nameEn.ifBlank { nameRu } }
        "ru" -> nameRu.ifBlank { nameEn.ifBlank { nameZh } }
        else -> nameEn.ifBlank { nameZh.ifBlank { nameRu } }
    }

    fun edited(lang: String, name: String, command: String, category: String): CommandItem {
        val updated = copy(command = command, category = category)
        val renamed = if (name == displayName(lang)) updated else when (lang) {
            "zh" -> updated.copy(nameZh = name)
            "ru" -> updated.copy(nameRu = name)
            else -> updated.copy(nameEn = name)
        }
        if (!isBuiltin || (command == this.command && name == displayName(lang))) return renamed
        val preset = Prefs.getDefaultCommands().firstOrNull { it.id == id } ?: return renamed
        val language = if (lang == "ru" || lang == "zh") lang else "en"
        val titles = explicitTitles ?: legacyTitles(preset)
        val changed = name != displayName(lang)
        val own = if (changed) titles + language else titles
        if (command == preset.command && this.command == preset.command) return renamed.copy(explicitTitles = own)
        val translations = own.map { renamed.displayName(it) }
        val previous = listOf("en", "ru", "zh").firstOrNull {
            it !in own && displayName(it) in translations
        }
        val fallback = when {
            changed -> name
            own.isEmpty() -> command
            previous != null -> displayName(previous)
            else -> renamed.displayName(listOf("en", "ru", "zh").first { it in own })
        }
        fun title(code: String) = if (code in own) renamed.displayName(code) else fallback
        return renamed.copy(nameZh = title("zh"), nameEn = title("en"), nameRu = title("ru"), explicitTitles = own)
    }

    internal fun legacyTitles(preset: CommandItem): Set<String> {
        // Old copies lack provenance. Keep the shared title in its likely source
        // language, with English as the fallback for ambiguous scripts.
        if (command != preset.command && nameEn == nameZh && nameEn == nameRu && nameEn.isNotBlank() && nameEn != command) {
            return setOf(when {
                nameEn.any { it in '\u0400'..'\u04ff' } -> "ru"
                nameEn.any { it in '\u4e00'..'\u9fff' } -> "zh"
                else -> "en"
            })
        }
        return buildSet {
            if (nameEn.isNotBlank() && nameEn != preset.nameEn && nameEn != command) add("en")
            if (nameZh.isNotBlank() && nameZh != preset.nameZh && nameZh != command) add("zh")
            if (nameRu.isNotBlank() && nameRu != preset.nameRu && nameRu != command) add("ru")
        }
    }

    fun toJson() = JSONObject().apply {
        put("id", id)
        put("nameZh", nameZh)
        put("nameEn", nameEn)
        put("nameRu", nameRu)
        put("command", command)
        put("category", category)
        put("isBuiltin", isBuiltin)
        put("favorite", favorite)
        put("confirmRun", confirmRun)
        explicitTitles?.let { put("explicitTitles", JSONArray(it)) }
    }

    companion object {
        fun presetNeedsConfirmation(command: String): Boolean {
            val words = command.trim().split(Regex("\\s+"), limit = 3)
            val verb = words.first().substringAfterLast('/')
            return verb == "reboot" || verb.startsWith("reboot-") ||
                (verb == "dpm" && words.getOrNull(1) == "set-device-owner") ||
                (verb == "pm" && words.getOrNull(1) == "clear") ||
                verb.startsWith("erase:") || verb.startsWith("wipe-")
        }

        fun fromJson(obj: JSONObject) = CommandItem(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            nameZh = obj.optString("nameZh"),
            nameEn = obj.optString("nameEn"),
            nameRu = obj.optString("nameRu"),
            command = obj.optString("command"),
            category = obj.optString("category", "custom"),
            isBuiltin = obj.optBoolean("isBuiltin"),
            favorite = obj.optBoolean("favorite"),
            confirmRun = obj.optBoolean("confirmRun"),
            explicitTitles = obj.optJSONArray("explicitTitles")?.let { a ->
                (0 until a.length()).map { a.getString(it) }.filter { it in setOf("ru", "zh", "en") }.toSet()
            }
        )
    }
}

private val lineIdGenerator = java.util.concurrent.atomic.AtomicLong(1L)

/**
 * 终端行数据模型，携带唯一 ID 供列表渲染
 */
data class TerminalLine(
    val id: Long = lineIdGenerator.getAndIncrement(),
    val text: String,
    val kind: Kind = Kind.OUTPUT
) {
    enum class Kind { OUTPUT, DISCONNECTED }

    companion object {
        fun disconnected(text: String) = TerminalLine(text = text, kind = Kind.DISCONNECTED)
    }
}

