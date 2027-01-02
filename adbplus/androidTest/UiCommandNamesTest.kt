package com.aoooa.adb

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.CommandsScreen
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

// These tests check persisted names and selection. Invoke the visible control
// directly so a moving dialog cannot swallow a tap. CommandEditorTest uses touch.
internal fun SemanticsNodeInteraction.activateEditorControl() =
    performScrollTo().assertIsDisplayed().assertIsEnabled()
        .performSemanticsAction(SemanticsActions.OnClick) { assertTrue(it()) }

class UiCommandNamesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun oneTranslationSuffices() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val saved = Prefs.loadCommands()
        val lang = mutableStateOf("en")
        try {
            Prefs.saveCommands(emptyList())
            compose.setContent {
                AoooaAdbTheme { CommandsScreen(I18n.forLanguage(lang.value), lang.value) }
            }
            val names = mapOf("en" to "Status", "ru" to "Статус", "zh" to "状态")
            for ((code, name) in names) {
                compose.runOnIdle { lang.value = code }
                val s = I18n.forLanguage(code)
                compose.onNodeWithContentDescription(s.cmdManage).performClick()
                compose.onNodeWithText(s.cmdAddTitle).performScrollTo().performClick()
                val add = compose.onNodeWithText(s.cmdAddBtn)
                val label = when (code) {
                    "ru" -> s.langRu
                    "zh" -> s.langZh
                    else -> s.langEn
                }
                compose.onNode(hasSetTextAction() and hasText(s.cmdContentLabel))
                    .performScrollTo().setTextWithoutFocus("echo test")
                add.assertIsNotEnabled()
                compose.onNode(hasSetTextAction() and hasText("${s.cmdNameLabel} ($label)"))
                    .performScrollTo().setTextWithoutFocus(name)
                add.activateEditorControl()
                compose.onNode(isDialog()).assertDoesNotExist()
                compose.runOnIdle {
                    val item = Prefs.loadCommands().last()
                    assertEquals(if (code == "en") name else "", item.nameEn)
                    assertEquals(if (code == "ru") name else "", item.nameRu)
                    assertEquals(if (code == "zh") name else "", item.nameZh)
                    for (locale in names.keys) assertEquals(name, item.displayName(locale))
                }
            }
        } finally {
            Prefs.saveCommands(saved)
        }
    }
}
