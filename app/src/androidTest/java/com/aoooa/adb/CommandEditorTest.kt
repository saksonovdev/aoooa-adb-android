package com.aoooa.adb

import android.graphics.Rect
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.aoooa.adb.model.CommandItem
import com.aoooa.adb.ui.CommandsScreen
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

// performTextReplacement requests focus first, which starts a keyboard transition.
// Populate fixtures without moving focus while other controls are being measured.
internal fun SemanticsNodeInteraction.setTextWithoutFocus(text: String) =
    performSemanticsAction(SemanticsActions.SetText) { assertTrue(it(AnnotatedString(text))) }
        .assert(hasText(text))

class CommandEditorTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun createWithKeyboardOpen() = saveLongCommand("en", edit = false)
    @Test fun editWithKeyboardOpen() = saveLongCommand("en", edit = true)
    @Test fun createInRussian() = saveLongCommand("ru", edit = false)
    @Test fun editInRussian() = saveLongCommand("ru", edit = true)
    @Test fun createInChinese() = saveLongCommand("zh", edit = false)
    @Test fun editInChinese() = saveLongCommand("zh", edit = true)

    private fun swipeToActions(form: SemanticsNodeInteraction) {
        repeat(10) {
            val node = form.fetchSemanticsNode()
            val atEnd = compose.runOnIdle {
                val range = node.config[SemanticsProperties.VerticalScrollAxisRange]
                range.value() >= range.maxValue()
            }
            if (atEnd) return
            form.performTouchInput {
                // Swipe in the margin, outside the multiline field's own scroll area.
                val x = width - 10.dp.toPx()
                swipe(Offset(x, height * .85f), Offset(x, height * .15f))
            }
        }
        fail("Could not swipe to the end of the command editor")
    }

    private fun saveLongCommand(lang: String, edit: Boolean) {
        Prefs.init(compose.activity.applicationContext)
        val saved = Prefs.loadCommands()
        val original = CommandItem("existing", "名称", "Existing", "pwd", "system", nameRu = "Команда")
        val lines = List(20) { "echo example" }.joinToString("\n")
        val s = I18n.forLanguage(lang)
        try {
            Prefs.saveCommands(listOf(original))
            compose.setContent { AoooaAdbTheme { CommandsScreen(s, lang) } }
            if (edit) {
                compose.onNodeWithContentDescription(s.cmdEditTitle).performClick()
            } else {
                compose.onNodeWithContentDescription(s.cmdManage).performClick()
                compose.onNodeWithText(s.cmdAddTitle).performScrollTo().performClick()
                fun name(label: String, value: String) {
                    compose.onNode(hasSetTextAction() and hasText("${s.cmdNameLabel} ($label)"))
                        .performScrollTo().setTextWithoutFocus(value)
                }
                name(s.langEn, "New")
                if (lang == "ru") name(s.langRu, "Новая") else name(s.langZh, "新建")
            }

            val field = compose.onNode(hasSetTextAction() and hasText(s.cmdContentLabel))
            field.performScrollTo().performTouchInput { click() }
            val decor = compose.activity.window.decorView
            fun keyboardOpen() = ViewCompat.getRootWindowInsets(decor)
                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
            compose.waitUntil(timeoutMillis = 10_000) { compose.runOnUiThread { keyboardOpen() } }
            // While the IME is animating, matching the label in the merged
            // tree can race with Compose 1.7 laying out its children.
            compose.onNode(isFocused() and hasSetTextAction(), useUnmergedTree = true)
                .performTextReplacement(lines)

            // Compose can report a control as displayed even behind the IME.
            // Compare screen coordinates with the visible area of the host activity.
            fun assertAboveKeyboard(control: SemanticsNodeInteraction, label: String) {
                val node = control.assertIsDisplayed().fetchSemanticsNode()
                compose.runOnIdle {
                    assertTrue("Keyboard closed at $label", keyboardOpen())
                    val frame = Rect().also(decor::getWindowVisibleDisplayFrame)
                    val (x, y) = node.positionOnScreen
                    assertTrue(
                        "$label at ($x, $y), size ${node.size} outside $frame",
                        x >= frame.left && x + node.size.width <= frame.right &&
                            y >= frame.top && y + node.size.height <= frame.bottom
                    )
                }
            }
            fun reveal(label: String): SemanticsNodeInteraction {
                val control = compose.onNode(hasText(label) and hasAnyAncestor(isDialog()))
                control.performScrollTo().assertIsEnabled()
                assertAboveKeyboard(control, label)
                return control
            }
            assertAboveKeyboard(field.assertIsFocused().assert(hasText(lines)), s.cmdContentLabel)
            if (lang == "en" && !edit) {
                val form = compose.onNode(hasScrollAction() and hasAnyAncestor(isDialog()) and
                    !hasAnyAncestor(hasScrollAction()))
                assertAboveKeyboard(form, s.cmdAddTitle)
                swipeToActions(form)
                assertAboveKeyboard(compose.onNodeWithText(s.cmdAddBtn), s.cmdAddBtn)
            }
            reveal(s.catFastboot).performTouchInput { click() }.assertIsSelected()
            if (edit) reveal(s.delete)
            reveal(s.cancel)
            reveal(if (edit) s.confirm else s.cmdAddBtn).performTouchInput { click() }
            compose.onNode(isDialog()).assertDoesNotExist()
            val result = Prefs.loadCommands()
            assertEquals(if (edit) 1 else 2, result.size)
            if (edit) {
                assertEquals(original.copy(command = lines, category = "fastboot"), result.single())
            } else {
                assertEquals(original, result.first())
                assertEquals("New", result.last().nameEn)
                if (lang == "ru") assertEquals("Новая", result.last().nameRu)
                else assertEquals("新建", result.last().nameZh)
            }
            assertEquals("fastboot", result.last().category)
            assertEquals(lines, result.last().command)
        } finally {
            Prefs.saveCommands(saved)
        }
    }
}
