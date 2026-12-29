package com.aoooa.adb

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoooa.adb.ui.HistoryDialog
import com.aoooa.adb.ui.TerminalInputState
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiHistoryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun historyChoices() {
        val language = mutableStateOf(I18n.en)
        var index = -2
        val history = listOf("echo old", "id", "echo new")
        compose.setContent {
            AoooaAdbTheme {
                HistoryDialog(language.value, history, true, {}, { index = it }, { index = -3 })
            }
        }
        compose.onNode(hasSetTextAction()).performTextReplacement("ECHO")
        compose.onNodeWithText("id").assertDoesNotExist()
        fun click(label: String) {
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(label))
            compose.onNodeWithText(label).assertIsDisplayed().performClick()
        }
        click("echo new")
        assertEquals(2, index)
        compose.runOnIdle { language.value = I18n.ru }
        click("Вернуть черновик")
        assertEquals(-1, index)
        compose.runOnIdle { language.value = I18n.zh }
        compose.onNodeWithText(I18n.zh.clear).performClick()
        assertEquals(-3, index)
    }

    @Test fun clearPreservesUnsentChanges() {
        for (edited in listOf(false, true)) {
            val input = TerminalInputState()
            input.history.add("pwd")
            input.draft.value = "draft"
            input.index.intValue = 0
            input.text.value = if (edited) "pwd -P" else "pwd"
            input.clearHistory()
            assertEquals(if (edited) "pwd -P" else "draft", input.text.value)
            assertTrue(input.history.isEmpty())
            assertEquals(-1, input.index.intValue)
        }
    }

    @Test fun editingStartsNewDraft() {
        val input = TerminalInputState()
        input.history.addAll(listOf("B", "C"))
        input.edit("A")
        input.selectHistory(0)
        input.selectHistory(1)
        input.selectHistory(-1)
        assertEquals("A", input.text.value)
        input.selectHistory(0)
        input.edit("B edited")
        input.selectHistory(1)
        input.selectHistory(-1)
        assertEquals("B edited", input.text.value)
    }
}
