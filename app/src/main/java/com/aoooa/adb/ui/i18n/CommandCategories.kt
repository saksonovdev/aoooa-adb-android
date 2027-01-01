package com.aoooa.adb.ui.i18n

internal object CommandCategories {
    private val labels = mapOf(
        "all" to Strings::catAll,
        "framework" to Strings::catFramework,
        "system" to Strings::catSystem,
        "power" to Strings::catPower,
        "fastboot" to Strings::catFastboot,
        "custom" to Strings::catCustom
    )
    val ids = labels.keys.toList()

    fun displayName(strings: Strings, id: String) = labels[id]?.get(strings) ?: id

    // Only compare normalized names. Existing categories and command references stay intact.
    private val whitespace = Regex("[\\s\\p{Z}]+")
    private fun key(value: String) = value.trim().replace(whitespace, " ").lowercase()
    private val reserved by lazy {
        (ids + listOf(I18n.en, I18n.ru, I18n.zh).flatMap { s ->
            ids.map { displayName(s, it) }
        }).map(::key).toSet()
    }

    fun isTaken(name: String, custom: List<String>): Boolean {
        val candidate = key(name)
        return candidate in reserved || custom.any { key(it) == candidate }
    }
}
