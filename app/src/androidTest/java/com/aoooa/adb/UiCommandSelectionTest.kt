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
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UiCommandSelectionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun moveSkipsCollapsedGroup() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val a = CommandItem("a", "甲", "Alpha", "id", "framework")
        val b = CommandItem("b", "乙", "Beta", "pwd", "system")
        val s = I18n.en
        try {
            Prefs.saveCommands(listOf(a, b))
            compose.setContent { AoooaAdbTheme { CommandsScreen(s, "en") } }
            fun click(label: String) = compose.onNodeWithText(label).performClick()
            click("${s.catFramework} (1)")
            compose.onNodeWithContentDescription(s.cmdManage).performClick()
            click(s.cmdManage)
            click(s.selectAll)
            click(s.cmdMoveToCategory)
            compose.onNodeWithText("${s.cmdMoveToCategory} (1)").assertExists()
            click(s.confirm)
            compose.runOnIdle { assertEquals(listOf(a, b.copy(category = "custom")), Prefs.loadCommands()) }
        } finally {
            Prefs.saveCommands(saved)
        }
    }

    @Test fun filteredBatch() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val strings = mutableStateOf(I18n.en)
        val a = CommandItem("a", "甲", "Alpha", "id", "framework")
        val b = CommandItem("b", "乙", "Beta", "pwd", "system")
        try {
            Prefs.saveCommands(listOf(a, b))
            compose.setContent {
                AoooaAdbTheme { CommandsScreen(strings.value, "en") }
            }
            fun click(label: String) = compose.onNodeWithText(label).performClick()
            val s = I18n.en
            compose.onNodeWithContentDescription(s.cmdManage).performClick()
            click(s.cmdManage)
            click(s.catFramework)
            click(s.selectAll)
            click(s.catSystem)
            for (labels in listOf(I18n.ru, I18n.zh, I18n.en)) {
                compose.runOnIdle { strings.value = labels }
                compose.onNodeWithText(labels.selectAll).assertIsEnabled()
                compose.onNodeWithText(labels.cmdDeleteBatch).assertIsNotEnabled()
                compose.onNodeWithText(labels.cmdMoveToCategory).assertIsNotEnabled()
            }
            click(s.catAll)
            click(s.selectAll)
            compose.onNodeWithContentDescription(s.cmdManage).performClick()
            click(s.searchCommands)
            compose.onNode(hasSetTextAction()).performTextReplacement("no-match")
            compose.onNodeWithText(s.selectAll).assertIsNotEnabled()
            compose.onNodeWithText(s.cmdDeleteBatch).assertIsNotEnabled()
            compose.onNode(hasSetTextAction()).performTextReplacement("Beta")
            click(s.selectAll)
            click(s.cmdDeleteBatch)
            compose.onNodeWithText(String.format(s.cmdDeleteBatchConfirm, 1)).assertExists()
            click(s.confirm)
            compose.runOnIdle { assertEquals(listOf(a), Prefs.loadCommands()) }
        } finally {
            Prefs.saveCommands(saved)
        }
    }
}
