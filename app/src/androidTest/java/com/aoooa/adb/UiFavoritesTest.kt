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

class UiFavoritesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun toggleAndFilter() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val a = CommandItem("a", "甲", "Alpha", "id", "framework", nameRu = "Альфа")
        val b = CommandItem("b", "乙", "Beta", "pwd", "system")
        val lang = mutableStateOf("en")
        try {
            Prefs.saveCommands(listOf(a, b))
            compose.setContent {
                AoooaAdbTheme { CommandsScreen(I18n.forLanguage(lang.value), lang.value) }
            }
            fun star(label: String) = compose.onNodeWithContentDescription(label).performClick()
            star("Add to favorites: Alpha")
            compose.runOnIdle {
                val savedFavorite = Prefs.loadCommands().first()
                assertEquals(a.copy(favorite = true), savedFavorite)
                assertTrue(savedFavorite.edited("ru", "Новое", "id", "system").favorite)
                lang.value = "ru"
            }
            star("Только избранное")
            compose.onNodeWithText("Альфа").assertExists()
            compose.onNodeWithText("Beta").assertDoesNotExist()
            compose.runOnIdle { lang.value = "zh" }
            star("取消收藏: 甲")
            compose.runOnIdle { assertEquals(listOf(a, b), Prefs.loadCommands()) }
            compose.onNodeWithText("甲").assertDoesNotExist()
            compose.onNodeWithText("此处没有收藏", substring = true).assertExists()
        } finally {
            Prefs.saveCommands(saved)
        }
    }
}
