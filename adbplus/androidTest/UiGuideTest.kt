package com.aoooa.adb

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.FORK
import com.aoooa.adb.ui.ProjectLinks
import com.aoooa.adb.mcp.McpStrings
import java.util.Locale
import com.aoooa.adb.ui.helpAction
import com.aoooa.adb.ui.guideBlocks
import com.aoooa.adb.ui.guideLanguage
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiGuideTest {
    @get:Rule val compose = createComposeRule()

    @Test fun systemLocaleSelectsGuideAndMcp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(context)
        val saved = Prefs.languageChoice
        val locale = Locale.getDefault()
        try {
            for ((code, expected) in mapOf("ru" to "ru", "en" to "en", "zh" to "zh", "ja" to "en")) {
                Prefs.lang = expected
                val message = McpStrings.shellEmptyCmd
                Locale.setDefault(Locale.forLanguageTag(code))
                Prefs.lang = Prefs.SYSTEM_LANGUAGE
                assertEquals(expected, Prefs.lang)
                assertEquals(message, McpStrings.shellEmptyCmd)
                val guide = context.assets.open("docs/${I18n.helpFile(Prefs.lang)}").bufferedReader().use { it.readText() }
                assertTrue(guide.contains(when (expected) {
                    "ru" -> "2. Настройка MCP"
                    "zh" -> "2 MCP 设置"
                    else -> "2 MCP Setup"
                }))
            }
        } finally {
            Locale.setDefault(locale)
            Prefs.lang = saved
        }
    }

    @Test fun bundledLanguagesResolveLocally() {
        for (from in listOf("ru", "en", "zh")) {
            val links = ProjectLinks("test", from) { error("Unexpected browser") }
            for (to in listOf("ru", "en", "zh")) {
                val prefix = if (from == "zh") "" else "../"
                assertEquals(to, links.guideLanguage(prefix + I18n.helpFile(to)))
            }
            assertNull(links.guideLanguage("https://example.invalid/help.md"))
        }
    }

    @Test fun offlineNavigationAndCopy() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val language = mutableStateOf("ru")
        compose.setContent {
            AoooaAdbTheme {
                val links = ProjectLinks("test", language.value) { error("Unexpected browser") }
                TextButton(onClick = helpAction(links)) { Text("Guide") }
            }
        }
        for ((lang, menu) in mapOf("ru" to "Содержание", "en" to "Contents", "zh" to "目录")) {
            compose.runOnIdle { language.value = lang }
            val s = I18n.forLanguage(lang)
            val blocks = context.assets.open("docs/${I18n.helpFile(lang)}").bufferedReader().use {
                guideBlocks(it.readText())
            }
            val list = compose.onNode(hasScrollToIndexAction())
            fun copyAndCheck(value: String) {
                val index = blocks.indexOf("`$value`")
                assertTrue("Missing copyable block in $lang: $value", index >= 0)
                list.performScrollToIndex(index)
                compose.onNodeWithContentDescription("${s.copy}: $value")
                    .assertIsDisplayed().performTouchInput { click() }
                compose.runOnIdle {
                    assertEquals(value, context.getSystemService(ClipboardManager::class.java)
                        .primaryClip?.getItemAt(0)?.text?.toString())
                }
            }
            compose.onNodeWithText("Guide").performClick()
            compose.onNodeWithContentDescription(menu).performClick()
            compose.onNode(hasText("MCP", substring = true) and hasClickAction()).performScrollTo().performClick()
            val heading = when (lang) {
                "ru" -> "2. Настройка MCP"
                "en" -> "2 MCP Setup"
                else -> "2 MCP 设置"
            }
            compose.onNodeWithText(heading).assertIsDisplayed()
            copyAndCheck("dumpsys battery")
            compose.onNodeWithContentDescription(menu).performClick()
            val updates = when (lang) {
                "ru" -> "7. Резервные копии и обновления"
                "en" -> "7 Backup, Restore, and Updates"
                else -> "7 备份、恢复与更新"
            }
            compose.onNode(hasText(updates) and hasClickAction()).performScrollTo().performClick()
            compose.onNodeWithText(updates).assertIsDisplayed()
            val warning = blocks.indexOfFirst { "ObtainX" in it && "com.aoooa.adb" in it }
            assertTrue("Missing ObtainX instructions in $lang", warning >= 0)
            list.performScrollToIndex(warning)
            compose.onNode(hasText("ObtainX", substring = true) and
                hasText("com.aoooa.adb", substring = true)).assertIsDisplayed()
            copyAndCheck(FORK)
            copyAndCheck(BuildConfig.APPLICATION_ID)
            compose.onNodeWithContentDescription(s.close).assertIsDisplayed().performTouchInput { click() }
            compose.onNodeWithContentDescription(menu).assertDoesNotExist()
        }
    }
}
