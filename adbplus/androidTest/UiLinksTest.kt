package com.aoooa.adb

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.i18n.DiagnosticsStrings
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.SettingsAboutPage
import com.aoooa.adb.ui.settings.SettingsDiagnosticsPage
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UiLinksTest {
    @get:Rule val compose = createComposeRule()

    @Test fun liveLanguageAndMissingBrowser() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val ref = context.assets.open("plus-source.txt").bufferedReader().use { it.readText().trim() }
        val fork = "https://github.com/saksonovdev/aoooa-adbplus"
        val language = mutableStateOf("ru")
        val about = mutableStateOf(false)
        Prefs.init(context)
        val browser = object : UriHandler {
            override fun openUri(uri: String) = throw IllegalArgumentException("No browser")
        }
        compose.setContent {
            AoooaAdbTheme {
                CompositionLocalProvider(LocalUriHandler provides browser) {
                    if (about.value) {
                        SettingsAboutPage(I18n.forLanguage(language.value), context, BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE.toLong(), { _, _ -> }, onNavigate = {})
                    } else SettingsDiagnosticsPage(language.value) {}
                }
            }
        }
        fun check(label: String, url: String) {
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed().performClick()
            val guide = url.endsWith("help.md")
            if (guide) compose.onNodeWithContentDescription("GitHub").performClick()
            compose.runOnIdle { assertEquals(url, clipboard.primaryClip?.getItemAt(0)?.text?.toString()) }
            if (guide) compose.onNodeWithContentDescription(I18n.forLanguage(language.value).close).performClick()
        }
        for ((lang, path) in mapOf("ru" to "ru/", "en" to "en/", "zh" to "")) {
            compose.runOnIdle { language.value = lang }
            val d = DiagnosticsStrings(lang)
            check(d.help, "$fork/blob/$ref/docs/${path}help.md")
            check(d.feedback, "$fork/issues")
            compose.runOnIdle { about.value = true }
            check(I18n.forLanguage(lang).aboutHelpDocs, "$fork/blob/$ref/docs/${path}help.md")
            compose.runOnIdle { about.value = false }
        }
    }
}
