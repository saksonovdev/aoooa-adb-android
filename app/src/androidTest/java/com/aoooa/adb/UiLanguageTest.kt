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
            for (lang in listOf("ru", "zh", "en")) {
                compose.runOnIdle { Prefs.lang = lang }
                compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("languagePicker"))
                val picker = compose.onNodeWithTag("languagePicker")
                picker.performScrollTo().assertIsDisplayed().performClick()
                compose.onNode(hasText(I18n.current.langSystem) and hasAnyAncestor(isPopup()))
                    .performScrollTo().assertIsNotSelected().performClick()
                picker.assertTextEquals(I18n.current.langSystem)
                compose.runOnIdle {
                    assertFalse(storage.contains("lang"))
                    assertEquals(Prefs.resolveLanguage(null, Locale.getDefault()), Prefs.lang)
                    val json = SettingsBackup.export(false)
                    assertEquals(Prefs.lang, json.getJSONObject("preferences").getString("lang"))
                    val backup = SettingsBackup.parse(json.toString())
                    assertEquals("system", backup.lang)
                    Prefs.lang = lang
                    backup.applyTo(storage)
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
