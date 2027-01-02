package com.aoooa.adb

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.CommandsScreen
import com.aoooa.adb.model.CommandItem
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiNewCategoryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun reservedNamesDoNotDependOnDisplayLanguage() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val language = mutableStateOf("en")
        val before = Prefs.loadCustomCategories()
        compose.setContent {
            AoooaAdbTheme { CommandsScreen(I18n.forLanguage(language.value), language.value) }
        }
        for ((code, blocked) in listOf("en" to "Все", "ru" to "系统诊断", "zh" to "FRAMEWORKS")) {
            compose.runOnIdle { language.value = code }
            val s = I18n.forLanguage(code)
            compose.onNodeWithContentDescription(s.cmdManage).performClick()
            compose.onNodeWithText(s.cmdAddCategory).performScrollTo().performClick()
            compose.onNode(hasSetTextAction()).performTextReplacement(blocked)
            compose.onNodeWithText(s.confirm).assertIsNotEnabled()
            compose.onNodeWithText(s.cancel).performClick()
        }
        compose.runOnIdle { assertEquals(before, Prefs.loadCustomCategories()) }
    }

    @Test fun addPreservesOnlyVisibleSelection() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val s = I18n.en
        val original = CommandItem("first", "", "First", "pwd", "framework")
        try {
            Prefs.saveCommands(listOf(original))
            compose.setContent { AoooaAdbTheme { CommandsScreen(s, "en") } }
            fun click(text: String) = compose.onNodeWithText(text).performClick()
            fun menu(text: String) {
                compose.onNodeWithContentDescription(s.cmdManage).performClick()
                compose.onNodeWithText(text).performScrollTo().performClick()
            }
            fun add(name: String, changeGroup: Boolean = false) {
                menu(s.cmdAddTitle)
                fun fill(label: String, text: String) = compose.onNode(hasSetTextAction() and hasText(label))
                    .performScrollTo().setTextWithoutFocus(text)
                fill("${s.cmdNameLabel} (${s.langEn})", name)
                fill(s.cmdContentLabel, "pwd")
                if (changeGroup) compose.onNode(hasText(s.catSystem) and hasAnyAncestor(isDialog()))
                    .activateEditorControl().assertIsSelected()
                compose.onNodeWithText(s.cmdAddBtn).activateEditorControl()
                compose.onNode(isDialog()).assertDoesNotExist()
            }
            click(s.catFramework)
            menu(s.cmdManage)
            click(s.selectAll)
            menu(s.cmdAddTitle)
            compose.onNodeWithText(s.cancel).activateEditorControl()
            compose.onNode(isDialog()).assertDoesNotExist()
            compose.onNodeWithText(s.deselectAll).assertIsEnabled()
            add("Second")
            click(s.cmdDeleteBatch)
            compose.onNodeWithText(String.format(s.cmdDeleteBatchConfirm, 1)).assertExists()
            click(s.confirm)
            compose.runOnIdle { assertEquals("Second", Prefs.loadCommands().single().nameEn) }
            menu(s.cmdManage)
            click(s.selectAll)
            add("Third", changeGroup = true)
            compose.onNodeWithText(s.cmdDeleteBatch).assertIsNotEnabled()
            compose.onNodeWithText(s.selectAll).assertIsEnabled()
            compose.runOnIdle { assertEquals("system", Prefs.loadCommands().last().category) }
        } finally {
            Prefs.saveCommands(saved)
        }
    }

    @Test fun activeCategoryAndVisibility() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val categories = Prefs.loadCustomCategories()
        val s = I18n.en
        try {
            Prefs.saveCommands(emptyList())
            val legacy = listOf("Все", "Test Lab")
            Prefs.saveCustomCategories(legacy)
            compose.setContent { AoooaAdbTheme { CommandsScreen(s, "en") } }
            fun menu(action: String) {
                compose.onNodeWithContentDescription(s.cmdManage).performClick()
                compose.onNodeWithText(action).performScrollTo().performClick()
            }
            fun field(label: String, value: String) {
                compose.onNode(hasSetTextAction() and hasText(label) and hasAnyAncestor(isDialog()))
                    .performScrollTo().setTextWithoutFocus(value)
            }
            fun add(title: String) {
                menu(s.cmdAddTitle)
                compose.onNode(hasText("Lab") and hasAnyAncestor(isDialog())).performScrollTo().assertIsSelected()
                field("${s.cmdNameLabel} (${s.langEn})", title)
                field(s.cmdContentLabel, "pwd")
                compose.onNodeWithText(s.cmdAddBtn).activateEditorControl()
                compose.onNode(isDialog()).assertDoesNotExist()
                compose.runOnIdle { assertEquals("Lab", Prefs.loadCommands().last().category) }
                compose.onNodeWithText(title).assertIsDisplayed()
            }
            menu(s.cmdAddCategory)
            for (name in listOf(" ALL ", "  СвОи ", "框架特权", "FrAmEwOrK", "test\u00a0  LAB")) {
                compose.onNode(hasSetTextAction()).performTextReplacement(name)
                compose.onNodeWithText(s.confirm).assertIsNotEnabled()
            }
            compose.onNode(hasSetTextAction()).performTextReplacement("Lab")
            compose.onNodeWithText(s.confirm).performClick()
            compose.runOnIdle { assertEquals(legacy + "Lab", Prefs.loadCustomCategories()) }
            add("First")
            compose.onNodeWithText("Lab (1)").performClick()
            menu(s.searchCommands)
            compose.onNode(hasSetTextAction()).setTextWithoutFocus("no match")
            add("Second")
        } finally {
            Prefs.saveCommands(saved)
            Prefs.saveCustomCategories(categories)
        }
    }
}
