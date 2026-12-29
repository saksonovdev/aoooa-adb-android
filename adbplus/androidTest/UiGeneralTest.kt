package com.aoooa.adb

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.settings.SettingsRootPage
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Rule
import org.junit.Test

class UiGeneralTest {
    @get:Rule val compose = createComposeRule()

    @Test fun generalMatchesFork() {
        val language = mutableStateOf("ru")
        compose.setContent {
            AoooaAdbTheme { SettingsRootPage(I18n.forLanguage(language.value), language.value) {} }
        }
        for ((code, prefix) in mapOf("ru" to "Прокси ADB", "en" to "ADB proxy", "zh" to "ADB 代理")) {
            compose.runOnIdle { language.value = code }
            val label = hasText(prefix, substring = true)
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(label)
            compose.onNode(label).assertIsDisplayed()
            compose.onNodeWithText(I18n.forLanguage(code).settingsGeneralDesc).assertDoesNotExist()
            val about = hasText(I18n.forLanguage(code).settingsAboutTitle)
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(about)
            compose.onNode(about).assertIsDisplayed()
            compose.onNodeWithText(I18n.forLanguage(code).settingsAboutDesc).assertDoesNotExist()
        }
    }
}
