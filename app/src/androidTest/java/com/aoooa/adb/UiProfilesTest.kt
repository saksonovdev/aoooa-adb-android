package com.aoooa.adb

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.WifiProfiles
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiProfilesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun createEditChooseDelete() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.wifiProfiles
        val strings = mutableStateOf(I18n.en)
        var selected = ""
        try {
            Prefs.wifiProfiles = emptyMap()
            compose.setContent {
                AoooaAdbTheme { WifiProfiles(strings.value, "192.0.2.1:5555") { selected = it } }
            }
            fun click(text: String) = compose.onNodeWithText(text).performClick()
            click("Wi-Fi profiles")
            click(I18n.en.add)
            compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("One")
            click(I18n.en.save)
            compose.runOnIdle {
                assertEquals("192.0.2.1:5555", Prefs.wifiProfiles.getValue("One").display)
                strings.value = I18n.ru
            }
            fun action(label: String) {
                val match = hasContentDescription(label)
                compose.onNode(hasScrollToIndexAction()).performScrollToNode(match)
                compose.onNode(match).performClick()
            }
            action("${I18n.ru.edit}: One")
            compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Two")
            compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("[fe80::1%${"x".repeat(98)}]:5555")
            compose.onNodeWithText(I18n.ru.save).assertIsNotEnabled()
            compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("[2001:db8::1]:4321")
            click(I18n.ru.save)
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Two"))
            click("Two")
            compose.runOnIdle {
                assertEquals("[2001:db8::1]:4321", selected)
                assertEquals(setOf("Two"), Prefs.wifiProfiles.keys)
                strings.value = I18n.zh
            }
            click("Wi-Fi 配置")
            action("${I18n.zh.delete}: Two")
            compose.onNode(hasText(I18n.zh.delete) and hasClickAction()).performClick()
            compose.runOnIdle { assertTrue(Prefs.wifiProfiles.isEmpty()) }
        } finally {
            Prefs.wifiProfiles = saved
        }
    }
}
