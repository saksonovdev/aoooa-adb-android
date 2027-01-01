package com.aoooa.adb

import com.aoooa.adb.ui.ProjectLinks
import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectLinksTest {
    @Test fun linksBelongToInstalledBuild() {
        val plus = BuildConfig.APPLICATION_ID == "com.github.saksonovdev.aoooa.adb"
        for (lang in listOf("zh", "ru", "en")) {
            val links = ProjectLinks("abc", lang) {}
            val repo = if (plus) "saksonovdev/aoooa-adbplus" else "aoooa101/aoooa-adb-android"
            val file = when {
                lang == "zh" -> "help.md"
                plus -> "$lang/help.md"
                lang == "ru" -> "help_ru.md"
                else -> "help_en.md"
            }
            assertEquals("https://github.com/$repo/blob/${if (plus) "abc" else "main"}/docs/$file", links.help)
            assertEquals("https://github.com/$repo/issues" + if (plus) "" else "/new/choose", links.feedback)
        }
    }
}
