package com.aoooa.adb

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.settings.SettingsPreferencesPage
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import com.aoooa.adb.ui.theme.ThemeMode
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class UiLanguageTest {
    @get:Rule val compose = createComposeRule()

    @Test fun systemLanguageSurvivesTransfer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(context)
        val saved = Prefs.languageChoice
        val storage = context.getSharedPreferences("aoooa_adb_prefs", Context.MODE_PRIVATE)
        try {
            compose.setContent {
                AoooaAdbTheme {
                    SettingsPreferencesPage(I18n.current, Prefs.languageChoice, ThemeMode.SYSTEM,
                        0xff2563ebL, {}, {}, { Prefs.lang = it }, {}, {})
                }
            }
            fun picker(): SemanticsNodeInteraction {
                // A translation can change the height of earlier cards and recycle this lazy item.
                compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("languagePicker"))
                return compose.onNodeWithTag("languagePicker").performScrollTo().assertIsDisplayed()
            }
            fun openPicker() {
                picker().performClick()
                compose.onAllNodes(isSelected() and hasAnyAncestor(isPopup())).assertCountEquals(1)
            }
            fun choice(label: String) = compose.onNode(hasText(label) and hasAnyAncestor(isPopup()))
                .performScrollTo().assertIsDisplayed()
            compose.runOnIdle { Prefs.useSystemLanguage() }
            for ((lang, label) in listOf("ru" to "Русский", "zh" to "中文", "en" to "English")) {
                openPicker()
                choice(I18n.current.langSystem).assertIsSelected()
                choice(label).assertIsNotSelected().performClick()
                picker().assertTextEquals(label)
                compose.runOnIdle {
                    assertEquals(lang, storage.getString("lang", null))
                    assertEquals(lang, Prefs.languageChoice)
                    val json = SettingsBackup.export(false)
                    val prefs = json.getJSONObject("preferences")
                    assertFalse(prefs.getBoolean("langFollowSystem"))
                    assertFalse(prefs.getBoolean("followSystemLanguage"))
                    assertEquals(lang, SettingsBackup.parse(json.toString()).lang)
                }
                openPicker()
                choice(label).assertIsSelected()
                choice(I18n.current.langSystem).assertIsNotSelected().performClick()
                picker().assertTextEquals(I18n.current.langSystem)
                compose.runOnIdle {
                    assertFalse(storage.contains("lang"))
                    assertEquals(Prefs.resolveLanguage(null, Locale.getDefault()), Prefs.lang)
                    val json = SettingsBackup.export(false)
                    val prefs = json.getJSONObject("preferences")
                    assertEquals(Prefs.lang, prefs.getString("lang"))
                    assertTrue(prefs.getBoolean("langFollowSystem"))
                    assertTrue(prefs.getBoolean("followSystemLanguage"))
                    val backup = SettingsBackup.parse(json.toString())
                    assertEquals("system", backup.lang)
                    Prefs.lang = lang
                    Prefs.restore(backup)
                    assertEquals("system", Prefs.languageChoice)
                    Prefs.init(context)
                    assertEquals("system", Prefs.languageChoice)
                    assertEquals(I18n.helpFile(Prefs.lang), I18n.helpFile(Prefs.localizedResources.configuration.locales[0].language))
                }
            }
        } finally {
            Prefs.lang = saved
        }
    }
}
