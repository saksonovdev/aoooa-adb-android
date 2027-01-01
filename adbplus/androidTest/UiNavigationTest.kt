package com.aoooa.adb

import android.content.Context
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.MainScreen
import com.aoooa.adb.ui.i18n.DiagnosticsStrings
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.proxy
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import com.aoooa.adb.ui.theme.ThemeMode
import org.junit.Rule

/** Exercise the real menus without a USB device, network listener or active shell. */
class UiNavigationTest {
    @get:Rule val compose = createComposeRule()

    private fun tab(label: String) = compose.onNode(hasText(label) and hasClickAction() and
        isNotSelected()).assertIsDisplayed().performClick()

    private fun menu(label: String, destination: String) {
        compose.onNode(hasContentDescription(label) and !hasText(label)).performClick()
        compose.onNode(hasText(destination) and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithText(destination).assertIsDisplayed()
    }

    private fun setting(label: String): SemanticsNodeInteraction {
        // Compose 1.7 can inspect siblings on the test thread during lazy prefetch.
        // Scroll on the UI thread and target the text itself so inspecting its
        // siblings stays within the card instead of walking the lazy list.
        var index = 0
        while (compose.onAllNodesWithText(label, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) {
            val list = compose.onAllNodes(hasScrollToIndexAction(), useUnmergedTree = true)
                .fetchSemanticsNodes().single()
            compose.runOnIdle {
                val range = list.config[SemanticsProperties.VerticalScrollAxisRange]
                check(index == 0 || range.value() < range.maxValue()) { "Setting not found: $label" }
                check(list.config[SemanticsActions.ScrollToIndex].action?.invoke(index) == true)
            }
            index++
        }
        return compose.onNodeWithText(label, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    private fun card(label: String) = setting(label).performClick()

    @org.junit.Test()
    fun allRoutes() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        check(!AdbManager.connected.value)
        val mode = AdbManager.currentTerminalMode.value
        val warning = Prefs.hideFastbootExperimentalWarning
        val lang = mutableStateOf("ru")
        try {
            Prefs.hideFastbootExperimentalWarning = true
            AdbManager.currentTerminalMode.value = TerminalMode.SHELL
            compose.setContent {
                AoooaAdbTheme {
                    key(lang.value) {
                        MainScreen(I18n.forLanguage(lang.value), lang.value, ThemeMode.SYSTEM,
                            onThemeChange = {}, onLangChange = {}, onConnectUsb = {},
                            onConnectFastboot = {}, onSelfPairing = {})
                    }
                }
            }
            for (code in listOf("ru", "en", "zh")) {
                compose.runOnIdle {
                    AdbManager.currentTerminalMode.value = TerminalMode.SHELL
                    lang.value = code
                }
                val s = I18n.forLanguage(code)
                val d = DiagnosticsStrings(code)
                compose.onNodeWithText(s.wirelessDebug).assertIsDisplayed()
                menu(s.menuTitle, s.wiredDebug)
                menu(s.menuTitle, s.fastbootDebug)
                menu(s.menuTitle, s.wirelessDebug)
                tab(s.tabTerminal)
                compose.onNodeWithText(s.terminalModeShell).assertIsDisplayed()
                for (title in listOf(s.terminalModeAdb, s.terminalModeControl, s.terminalModeAppManager,
                    s.terminalModeFileManager, s.terminalModeShell)) menu(s.terminalSwitchTitle, title)
                tab(s.tabTools)
                menu(s.tabTools, s.tabCommands)
                compose.onNodeWithContentDescription(s.cmdManage).assertIsDisplayed()
                tab(s.tabSettings)
                fun back() = compose.onNodeWithContentDescription(s.back).performClick()
                for (title in listOf(s.settingsPrefTitle, s.settingsStorageTitle, s.settingsBackupTitle)) {
                    card(title)
                    compose.onNodeWithText(title).assertIsDisplayed()
                    back()
                }
                card(s.settingsGeneralTitle)
                setting(s.batteryOptTitle)
                compose.onNode(hasText(s.batteryOptGoGrant) or hasText(s.batteryOptGranted))
                    .performScrollTo().assertIsDisplayed()
                card(s.proxy.title)
                compose.onNodeWithText(s.proxy.enable).performScrollTo().assertIsDisplayed()
                compose.onNodeWithContentDescription(s.proxy.back).performClick()
                back()
                card(d.title)
                compose.onNodeWithText(d.list).performScrollTo().performClick()
                compose.onNodeWithContentDescription(d.edit).assertIsDisplayed()
                compose.onNodeWithText(d.back).performClick()
                compose.onNodeWithText(d.back).performScrollTo().performClick()
                card(s.settingsMcpTitle)
                card(s.mcpMenuRulesTitle)
                compose.onNodeWithText(s.mcpRulesPageTitle).assertIsDisplayed()
                back()
                card(s.mcpMenuConfigTitle)
                compose.onNodeWithText(s.mcpConfigPageTitle).assertIsDisplayed()
                back()
                back()
                card(s.settingsAboutTitle)
                compose.onNodeWithText(s.aboutCurrentVersion, substring = true).performScrollTo().assertIsDisplayed()
                back()
                tab(s.tabHome)
                compose.onNodeWithText(s.wirelessDebug).assertIsDisplayed()
            }
        } finally {
            Prefs.hideFastbootExperimentalWarning = warning
            AdbManager.currentTerminalMode.value = mode
        }
    }
}
