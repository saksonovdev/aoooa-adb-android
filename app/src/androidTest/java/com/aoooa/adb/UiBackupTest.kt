package com.aoooa.adb

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.settings.McpExportChoice
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException

class UiBackupTest {
    @get:Rule val compose = createComposeRule()

    @Test fun explicitChoice() {
        val selected = mutableStateOf(false)
        val language = mutableStateOf(I18n.ru)
        compose.setContent {
            AoooaAdbTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    McpExportChoice(language.value, selected.value) { selected.value = it }
                }
            }
        }
        for ((s, warning) in mapOf(I18n.ru to "без шифрования", I18n.en to "plain text", I18n.zh to "明文")) {
            compose.runOnIdle { language.value = s }
            val toggle = compose.onNode(isToggleable())
            toggle.performScrollTo().assertIsOff().performClick()
            compose.onNodeWithText(warning, substring = true).performScrollTo().assertIsDisplayed()
            toggle.performScrollTo().performClick()
            compose.onNodeWithText(warning, substring = true).assertDoesNotExist()
        }
    }

    @Test fun legacyAndInvalidBackups() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(context)
        val storage = context.getSharedPreferences("syntheticBackup", Context.MODE_PRIVATE)
        val old = """{"version":1,"preferences":{"lang":"ru","themeMode":1},
            "commands":[{"nameEn":"Model","command":"getprop ro.product.model"}],
            "mcpRules":[{"type":"VERB","pattern":"example"}],"mcpAuthToken":"synthetic","mcpPort":8181}"""
        SettingsBackup.parse(old).applyTo(storage)
        assertEquals(8181, storage.getInt("mcp_port", 0))
        val before = storage.all
        for (invalid in listOf(old + "{}", old.replace("8181", "99"), old.replace("8181", "\"8181\""),
            old.replace("VERB", "invalid"), old.replace("getprop ro.product.model", ""), old.replace("ru", "xx"),
            old.replace("version\":1", "version\":2"), old.replace("synthetic", " synthetic"),
            old.replace("Model", "\\q"), old.replace("\"version\"", "\"mcpAuthEnabled\":FALSE,\"version\""),
            old.replace("\"nameEn\"", "\"id\":\"header_custom\",\"nameEn\""))) {
            assertTrue(runCatching { SettingsBackup.parse(invalid).applyTo(storage) }.isFailure)
            assertEquals(before, storage.all)
        }
        val failing = object : android.content.SharedPreferences by storage {
            override fun edit(): android.content.SharedPreferences.Editor {
                val editor = storage.edit()
                return object : android.content.SharedPreferences.Editor by editor {
                    override fun commit(): Boolean { editor.commit(); return false }
                }
            }
        }
        assertTrue(runCatching { SettingsBackup.parse(old.replace("8181", "9000")).applyTo(failing) }.isFailure)
        assertEquals(before, storage.all)
        val safe = SettingsBackup.export(false)
        assertFalse(safe.keys().asSequence().any { it.startsWith("mcp") })
        assertFalse(SettingsBackup.parse(safe.toString()).affectsMcp)
        storage.edit().clear().apply()
    }

    @Test fun documentFailures() {
        val writeError = object : ByteArrayOutputStream() {
            override fun write(bytes: ByteArray) = throw IOException()
        }
        val closeError = object : ByteArrayOutputStream() {
            override fun close() = throw IOException()
        }
        for (stream in listOf(null, writeError, closeError)) {
            assertTrue(runCatching { writeDocument(stream, "synthetic") }.isFailure)
        }
    }

    @Test fun languageFlagsFromBothBackupFormatsMustAgree() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = context.getSharedPreferences("languageBackup", Context.MODE_PRIVATE)
        fun restore(vararg flags: Pair<String, Any>) {
            val prefs = org.json.JSONObject().put("lang", "ru")
            for ((key, value) in flags) prefs.put(key, value)
            val json = org.json.JSONObject().put("version", 1).put("commands", org.json.JSONArray())
                .put("preferences", prefs)
            SettingsBackup.parse(json.toString()).applyTo(storage)
        }
        try {
            for (key in listOf("langFollowSystem", "followSystemLanguage")) {
                restore(key to false)
                assertEquals("ru", storage.getString("lang", null))
                restore(key to true)
                assertFalse(storage.contains("lang"))
            }
            restore()
            assertEquals("ru", storage.getString("lang", null))
            storage.edit().putString("lang", "zh").apply()
            val before = storage.all
            fun reject(vararg flags: Pair<String, Any>) {
                assertTrue(runCatching { restore(*flags) }.isFailure)
                assertEquals(before, storage.all)
            }
            reject("langFollowSystem" to true, "followSystemLanguage" to false)
            reject("langFollowSystem" to false, "followSystemLanguage" to true)
            reject("langFollowSystem" to "true")
            reject("followSystemLanguage" to true, "langFollowSystem" to 1)
        } finally {
            storage.edit().clear().apply()
        }
    }

    @Test fun tokenAndClientJsonRoundTrip() {
        for (bad in listOf("a\"b", "a\\b", "a b", "")) {
            val json = org.json.JSONObject().put("version", 1).put("commands", org.json.JSONArray())
                .put("mcpAuthToken", bad)
            assertTrue(runCatching { SettingsBackup.parse(json.toString()) }.isFailure)
        }
        assertTrue(validMcpToken("test.1_~+/-=="))
        fun server(token: String?) = org.json.JSONObject(
            com.aoooa.adb.ui.settings.clientConfigJson("https://example.invalid", token)
        ).getJSONObject("mcpServers").getJSONObject("aoooa")
        assertFalse(server(null).has("headers"))
        val legacy = "test\"x\\y"
        assertEquals("Bearer $legacy", server(legacy).getJSONObject("headers").getString("Authorization"))
    }
}
