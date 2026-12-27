package com.aoooa.adb.model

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
    val nameRu: String = ""
) {
    fun displayName(lang: String): String = when (lang) {
        "zh" -> nameZh
        "ru" -> nameRu.ifBlank { nameEn.ifBlank { nameZh } }
        else -> nameEn
    }

    fun edited(lang: String, name: String, command: String, category: String): CommandItem {
        // Only built-in commands inherit translations from the preset catalog.
        if (isBuiltin && command != this.command) {
            val title = if (name == displayName(lang)) command else name
            return copy(nameZh = title, nameEn = title, nameRu = if (lang == "ru") title else "",
                command = command, category = category)
        }
        val updated = copy(command = command, category = category)
        if (name == displayName(lang)) return updated
        return when (lang) {
            "zh" -> updated.copy(nameZh = name)
            "ru" -> updated.copy(nameRu = name)
            else -> updated.copy(nameEn = name)
        }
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

