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
        val empty = SettingsBackup.parse("""{"version":1,"commands":[],"preferences":{"lang":"ru"},"mcpPort":8181}""")
        val withoutMcp = SettingsBackup.parse("""{"version":1,"commands":[],"preferences":{"themeMode":1}}""")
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
        for ((s, phrase, warning) in listOf(
            Triple(I18n.en, "Delete all commands", "will replace the corresponding current settings"),
            Triple(I18n.ru, "Удалить все команды", "заменят соответствующие текущие настройки"),
            Triple(I18n.zh, "删除全部命令", "将覆盖对应的当前设置")
        )) {
            compose.runOnIdle { strings.value = s; backup.value = empty }
            compose.onNodeWithText(phrase).assertIsDisplayed()
            val consequences = hasText(warning, substring = true) and
                hasText(if (s == I18n.zh) "3 条命令" else "(3)", substring = true)
            compose.onNode(consequences and hasText("MCP", substring = true)).assertIsDisplayed()
            compose.onNodeWithText(s.cancel).performClick()
            compose.runOnIdle { backup.value = withoutMcp }
            compose.onNode(consequences).assertIsDisplayed()
            compose.onNodeWithText("MCP", substring = true).assertDoesNotExist()
            compose.onNodeWithText(s.cancel).performClick()
        }
        compose.runOnIdle {
            assertEquals(6, cancelled)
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
