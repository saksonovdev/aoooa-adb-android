package com.aoooa.adb

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.settings.SettingsMcpConfigPage
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiTokenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun tokenChangesOnlyOnSave() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.mcpAuthToken
        val auth = Prefs.mcpAuthEnabled
        try {
            Prefs.mcpAuthEnabled = true
            Prefs.mcpAuthToken = "initial"
            val s = I18n.ru
            compose.setContent { AoooaAdbTheme { SettingsMcpConfigPage(s) {} } }
            fun node(label: String): SemanticsNodeInteraction {
                compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(label))
                return compose.onNodeWithText(label).performScrollTo()
            }
            node("initial").performTextReplacement("prefix")
            node("prefix").performTextReplacement("prefix@")
            node(s.save).assertIsNotEnabled()
            node(s.mcpSwitchAuth).performClick()
            node(s.mcpSwitchAuth).performClick()
            node("prefix@").assertIsDisplayed()
            compose.runOnIdle { assertEquals("initial", Prefs.mcpAuthToken) }
            node(s.cancel).performClick()
            node("initial").assertIsDisplayed()
            node(s.mcpTokenGenerate).performClick()
            node(s.save).assertIsEnabled()
            compose.runOnIdle { assertEquals("initial", Prefs.mcpAuthToken) }
            node(s.cancel).performClick()
            node("initial").performTextReplacement("confirmed")
            node(s.save).performClick()
            compose.runOnIdle { assertEquals("confirmed", Prefs.mcpAuthToken) }
            node(s.mcpTokenGenerate).performClick()
            node(s.save).performClick()
            compose.runOnIdle { assertTrue(Prefs.mcpAuthToken.matches(Regex("[a-f0-9]{32}"))) }
        } finally {
            Prefs.mcpAuthToken = saved
            Prefs.mcpAuthEnabled = auth
        }
    }
}
