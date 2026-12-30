package com.aoooa.adb

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.CommandsScreen
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiNewCategoryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun activeCategoryAndVisibility() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val categories = Prefs.loadCustomCategories()
        val s = I18n.en
        try {
            Prefs.saveCommands(emptyList())
            Prefs.saveCustomCategories(emptyList())
            compose.setContent { AoooaAdbTheme { CommandsScreen(s, "en") } }
            fun menu(action: String) {
                compose.onNodeWithContentDescription(s.cmdManage).performClick()
                compose.onNodeWithText(action).performScrollTo().performClick()
            }
            fun field(label: String, value: String) {
                compose.onNode(hasSetTextAction() and hasText(label) and hasAnyAncestor(isDialog()))
                    .performScrollTo().performTextReplacement(value)
            }
            fun add(title: String) {
                menu(s.cmdAddTitle)
                compose.onNode(hasText("Lab") and hasAnyAncestor(isDialog())).performScrollTo().assertIsSelected()
                field("${s.cmdNameLabel} (${s.langEn})", title)
                field(s.cmdContentLabel, "pwd")
                compose.onNodeWithText(s.cmdAddBtn).performClick()
                compose.runOnIdle { assertEquals("Lab", Prefs.loadCommands().last().category) }
                compose.onNodeWithText(title).assertIsDisplayed()
            }
            menu(s.cmdAddCategory)
            compose.onNode(hasSetTextAction()).performTextReplacement(" all ")
            compose.onNodeWithText(s.confirm).assertIsNotEnabled()
            compose.onNode(hasSetTextAction()).performTextReplacement("Lab")
            compose.onNodeWithText(s.confirm).performClick()
            add("First")
            compose.onNodeWithText("Lab (1)").performClick()
            menu(s.searchCommands)
            compose.onNode(hasSetTextAction()).performTextReplacement("no match")
            add("Second")
        } finally {
            Prefs.saveCommands(saved)
            Prefs.saveCustomCategories(categories)
        }
    }
}
