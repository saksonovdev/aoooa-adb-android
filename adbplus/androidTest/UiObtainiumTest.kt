package com.aoooa.adb

import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.ObtainiumDialog
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiObtainiumTest {
    @get:Rule val compose = createComposeRule()
    private val repo = "https://github.com/saksonovdev/aoooa-adbplus"

    @Test fun previewAndImport() {
        val language = mutableStateOf(I18n.ru)
        val sent = mutableListOf<Intent>()
        var closed = 0
        compose.setContent {
            AoooaAdbTheme {
                ObtainiumDialog(language.value, { closed++ }) {
                    if (language.value == I18n.zh && it.`package` == "dev.imranr.obtainium") {
                        throw ActivityNotFoundException()
                    }
                    sent.add(it)
                }
            }
        }
        compose.onNodeWithText(repo).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(I18n.ru.close).performClick()
        compose.runOnIdle {
            assertEquals(1, closed)
            assertTrue(sent.isEmpty())
        }
        for (include in listOf(false, true)) {
            compose.runOnIdle { language.value = if (include) I18n.zh else I18n.en }
            val option = compose.onNode(isToggleable()).performScrollTo().assertIsOff()
            if (include) option.performClick().assertIsOn()
            compose.runOnIdle { assertTrue(sent.isEmpty()) }
            compose.onNodeWithText(if (include) "打开" else "Open").assertIsDisplayed().performClick()
            compose.runOnIdle {
                val intent = sent.single()
                sent.clear()
                assertEquals(Intent.ACTION_VIEW, intent.action)
                assertEquals(if (include) "dev.imranr.obtainium.fdroid" else "dev.imranr.obtainium", intent.`package`)
                val uri = requireNotNull(intent.data)
                assertEquals("obtainium", uri.scheme)
                assertEquals("app", uri.host)
                val app = JSONObject(uri.pathSegments.single())
                assertEquals(repo, app.getString("url"))
                assertEquals("Aoooa ADB+", app.getString("name"))
                assertEquals(BuildConfig.APPLICATION_ID, app.getString("id"))
                val settings = JSONObject(app.getString("additionalSettings"))
                assertEquals(include, settings.getBoolean("includePrereleases"))
                assertEquals("date", settings.getString("sortMethodChoice"))
                assertEquals("source", settings.getString("versionSource"))
                assertEquals("name", settings.getString("installedVersionMatch"))
                assertTrue(settings.getBoolean("naiveStandardVersionDetection"))
                val regex = Regex(settings.getString("versionExtractionRegEx"))
                val group = settings.getString("matchGroupToUse").toInt()
                for (revision in listOf(9, 10)) {
                    val tag = "2026.12.29-$revision(v2.10.1)"
                    assertEquals(tag, regex.find(tag)?.groupValues?.get(group))
                }
            }
        }
    }

    @Test fun unavailableOffersManualSetup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        compose.setContent {
            AoooaAdbTheme {
                ObtainiumDialog(I18n.ru, { fail() }) { throw ActivityNotFoundException() }
            }
        }
        compose.onNodeWithText("Скопировать адрес").performScrollTo()
        compose.onNodeWithText("Открыть").performClick()
        compose.onNodeWithText("Не удалось открыть Obtainium", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Скопировать адрес").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(repo, context.getSystemService(ClipboardManager::class.java)
                .primaryClip?.getItemAt(0)?.text?.toString())
        }
    }
}
