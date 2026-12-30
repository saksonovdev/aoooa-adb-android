package com.aoooa.adb

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoooa.adb.ui.ImportSettingsDialog
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiEmptyBackupTest {
    @get:Rule val compose = createComposeRule()

    @Test fun warnBeforeClearingExistingCommands() {
        val empty = SettingsBackup.parse("""{"version":1,"commands":[],"mcpPort":8181}""")
        val populated = SettingsBackup.parse("""{"version":1,"commands":[{"nameEn":"Test","command":"pwd"}]}""")
        val backup = mutableStateOf(empty)
        val count = mutableStateOf(3)
        val strings = mutableStateOf(I18n.en)
        var imports = 0
        var cancelled = 0
        compose.setContent {
            AoooaAdbTheme {
                ImportSettingsDialog(strings.value, backup.value, count.value, { cancelled++ }, { imports++ })
            }
        }
        for ((s, phrase) in listOf(I18n.en to "Delete all commands", I18n.ru to "Удалить все команды",
            I18n.zh to "删除全部命令")) {
            compose.runOnIdle { strings.value = s }
            compose.onNodeWithText(phrase).assertIsDisplayed()
            compose.onNode(hasText("MCP", substring = true) and hasText("3", substring = true)).assertIsDisplayed()
            compose.onNodeWithText(s.cancel).performClick()
        }
        compose.runOnIdle {
            assertEquals(3, cancelled)
            assertEquals(0, imports)
            count.value = 0
        }
        compose.onNodeWithText(I18n.zh.confirm).assertExists()
        compose.runOnIdle {
            count.value = 3
            backup.value = populated
        }
        compose.onNodeWithText(I18n.zh.confirm).assertExists()
        compose.runOnIdle { backup.value = empty }
        compose.onNodeWithText("删除全部命令").performClick()
        compose.runOnIdle { assertEquals(1, imports) }
    }
}
