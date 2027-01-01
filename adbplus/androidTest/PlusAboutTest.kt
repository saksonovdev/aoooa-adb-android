package com.aoooa.adb

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.SettingsAboutPage
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlusAboutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun versionMatchesApkWithoutAnExtraPrefix() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(context)
        val strings = mutableStateOf(I18n.ru)
        compose.setContent {
            AoooaAdbTheme {
                SettingsAboutPage(strings.value, context, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong(),
                    { _, _ -> }, onNavigate = {})
            }
        }
        for (s in listOf(I18n.ru, I18n.en, I18n.zh)) {
            compose.runOnIdle { strings.value = s }
            compose.onNodeWithText("${s.aboutCurrentVersion}: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                .performScrollTo().assertIsDisplayed()
            val date = (BuildConfig.VERSION_CODE / 100).toString()
            val year = date.take(4)
            val month = date.substring(4, 6)
            val day = date.takeLast(2)
            val expected = if (s == I18n.ru) "$day.$month.$year" else "$year-$month-$day"
            compose.onNodeWithText("© 2026 aoooa · ORCID 0009-0006-1511-466X")
                .performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("ADB+ © saksonovdev · $expected")
                .performScrollTo().assertIsDisplayed()
        }
    }

    @Test fun attributionSourcesAndLocalLicensesAreAccessible() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(context)
        val ref = context.assets.open("plus-source.txt").bufferedReader().use { it.readText().trim() }
        val fork = "https://github.com/saksonovdev/aoooa-adbplus"
        val opened = mutableListOf<String>()
        val browser = object : UriHandler {
            override fun openUri(uri: String) { opened.add(uri) }
        }
        compose.setContent {
            AoooaAdbTheme {
                CompositionLocalProvider(LocalUriHandler provides browser) {
                    SettingsAboutPage(I18n.ru, context, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong(),
                        { _, _ -> }, onNavigate = {})
                }
            }
        }
        fun click(label: String) = compose.onNodeWithText(label).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Aoooa ADB+").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Aoooa ADB+").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(I18n.ru.checkUpdate).assertDoesNotExist()
        click("© 2026 aoooa · ORCID 0009-0006-1511-466X")
        compose.onNodeWithText("saksonovdev", substring = true).performScrollTo().assertIsDisplayed()
        click("Исходный код этой сборки")
        click("Скачать исходники (ZIP)")
        click("Релизы Aoooa ADB+")
        click("Обновления через Obtainium")
        compose.onNodeWithText(fork).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(I18n.ru.close).performClick()
        click("Оригинальный проект aoooa-adb")
        compose.runOnIdle {
            assertEquals(listOf("https://orcid.org/0009-0006-1511-466X", "$fork/tree/$ref",
                "$fork/archive/$ref.zip", "$fork/releases", "https://github.com/aoooa101/aoooa-adb-android"), opened)
        }
        for ((label, file, end) in listOf(
            Triple("Лицензия GNU GPL v3", "LICENSE", "Copyright (C) 2026 aoooa"),
            Triple("Сторонние компоненты", "THIRD_PARTY_NOTICES", "END OF TERMS AND CONDITIONS")
        )) {
            val paragraphs = context.assets.open(file).bufferedReader().use { it.readText() }.split("\n\n")
            click(label)
            compose.onNodeWithText(paragraphs.first()).assertIsDisplayed()
            compose.onNode(hasScrollToIndexAction()).performScrollToIndex(paragraphs.indexOfFirst { end in it })
            compose.onNodeWithText(end, substring = true).assertIsDisplayed()
            compose.onNodeWithText(I18n.ru.close).assertIsDisplayed().performClick()
        }
    }
}
