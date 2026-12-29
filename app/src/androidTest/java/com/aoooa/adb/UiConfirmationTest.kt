package com.aoooa.adb

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.model.CommandItem
import com.aoooa.adb.ui.CommandsScreen
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiConfirmationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cancelAndChangeDevice() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val strings = mutableStateOf(I18n.en)
        val originalDevice = AdbManager.deviceName.value
        val originalSession = AdbManager.sessionId.intValue
        check(!AdbManager.connected.value)
        try {
            val item = CommandItem("test", "测试", "Test", "echo test", "custom", confirmRun = true)
            Prefs.saveCommands(listOf(item))
            assertTrue(Prefs.loadCommands().single().requiresConfirmation)
            AdbManager.connected.value = true
            AdbManager.deviceName.value = "Test device"
            compose.setContent { AoooaAdbTheme { CommandsScreen(strings.value, "en") } }
            for (s in listOf(I18n.en, I18n.ru, I18n.zh)) {
                compose.runOnIdle { strings.value = s }
                compose.onNodeWithText("Test").performClick()
                compose.onNodeWithText("ADB · Test device").performScrollTo().assertIsDisplayed()
                compose.onNodeWithText("echo test").performScrollTo().assertIsDisplayed()
                compose.onNodeWithText(s.cancel).performClick()
                compose.onNode(isDialog()).assertDoesNotExist()
            }
            compose.onNodeWithText("Test").performClick()
            compose.onNode(isDialog()).assertExists()
            compose.runOnIdle { AdbManager.sessionId.intValue++ }
            compose.onNode(isDialog()).assertDoesNotExist()
            compose.onNodeWithText("Test").performClick()
            compose.onNodeWithText(I18n.zh.confirm).performClick()
            compose.waitUntil(5000) {
                compose.onAllNodesWithText(I18n.current.statusDisconnected, substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            AdbManager.connected.value = false
            AdbManager.deviceName.value = originalDevice
            AdbManager.sessionId.intValue = originalSession
            Prefs.saveCommands(saved)
        }
    }

    @Test fun presetPolicy() {
        assertTrue(CommandItem.presetNeedsConfirmation("/system/bin/reboot"))
        val presets = Prefs.getDefaultCommands()
        for (item in presets) {
            if (item.command.startsWith("reboot") || item.command.startsWith("dpm ")) assertTrue(item.requiresConfirmation)
            if (item.command.startsWith("getvar:") || item.id == "cmd_battery") assertFalse(item.requiresConfirmation)
        }
    }
}
