package com.aoooa.adb

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.SettingsAboutPage
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlusAboutTest {
    @get:Rule val compose = createComposeRule()
    private val author = "© 2026 aoooa\nORCID 0009-0006-1511-466X"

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
            compose.onNodeWithText(author).performScrollTo().assertIsDisplayed().assertHasClickAction()
            compose.onNodeWithText("ADB+ © saksonovdev · $expected")
                .performScrollTo().assertIsDisplayed()
        }
    }

    @Test fun authorAndOrcidWrapBetweenGroupsOnNarrowScreens() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(context)
        val scale = mutableStateOf(1f)
        compose.setContent {
            AoooaAdbTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.value)) {
                    Box(Modifier.width(320.dp)) {
                        SettingsAboutPage(I18n.ru, context, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong(),
                            { _, _ -> }, onNavigate = {})
                    }
                }
            }
        }
        for (size in listOf(1f, 1.3f, 2f)) {
            compose.runOnIdle { scale.value = size }
            val results = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(author, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            val layout = results.single()
            assertEquals(TextAlign.Center, layout.layoutInput.style.textAlign)
            assertFalse(layout.didOverflowHeight)
            // Android uses the layout's line offsets to navigate the plain accessibility text.
            assertEquals(author, layout.layoutInput.text.text.replace('\u2012', '-'))
            val lines = (0 until layout.lineCount).map { line ->
                assertFalse(layout.isLineEllipsized(line))
                // Compose 1.7 reconstructs the semantics paragraph at the parent's maximum width.
                val width = layout.getLineRight(line) - layout.getLineLeft(line)
                assertTrue("Line $line clipped at font scale $size", width <= layout.size.width + 1f)
                val end = layout.getLineEnd(line, visibleEnd = true)
                author.substring(layout.getLineStart(line), end)
            }
            assertEquals("© 2026 aoooa", lines.first())
            assertEquals("ORCID 0009-0006-1511-466X", lines.drop(1).joinToString(""))
            if (size == 1f) assertEquals(2, lines.size)
            if (size == 2f) assertTrue(lines.size > 2)
            assertTrue(lines.toString(), lines.drop(1).dropLast(1).all { it.endsWith('-') })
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
        click(author)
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
