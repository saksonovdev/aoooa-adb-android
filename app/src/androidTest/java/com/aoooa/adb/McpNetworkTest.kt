package com.aoooa.adb

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.mcp.AdbMcpServer
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.settings.SettingsMcpPage
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class McpNetworkTest {
    @get:Rule val compose = createComposeRule()

    @Test fun delayedAccessAndFailedRestart() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        val server = AdbMcpServer
        val previousPort = Prefs.mcpPort
        val previousLan = Prefs.mcpAllowLan
        val previousEnabled = Prefs.mcpEnabled
        val loopback = InetAddress.getByName("127.0.0.1")
        try {
            Prefs.mcpAllowLan = false
            val port = ServerSocket(0, 1, loopback).use { it.localPort }
            Prefs.mcpPort = port
            server.start()
            compose.waitUntil(5000) { !server.isStarting }
            val bound = requireNotNull(server.active)
            assertEquals(listOf("http://127.0.0.1:$port"), bound.addresses)
            Prefs.mcpAllowLan = true
            server.refreshListeningAddresses()
            val strings = mutableStateOf(I18n.ru)
            compose.setContent {
                AoooaAdbTheme { SettingsMcpPage(strings.value) {} }
            }
            for (s in listOf(I18n.ru, I18n.en, I18n.zh)) {
                compose.runOnIdle { strings.value = s }
                compose.onNodeWithText(s.mcpSwitchLan).performScrollTo().assertIsNotSelected()
                compose.onNodeWithText("LAN:$port", substring = true).performScrollTo().assertIsDisplayed()
            }
            compose.onNodeWithText(I18n.zh.cancel).performScrollTo().performClick()
            compose.waitForIdle()
            assertFalse(Prefs.mcpAllowLan)
            assertEquals(bound, server.active)
            ServerSocket(0, 1, loopback).use { busy ->
                Prefs.mcpPort = busy.localPort
                Socket(loopback, port).use { client ->
                    client.soTimeout = 3000
                    server.restart()
                    compose.waitUntil(5000) { !server.isStarting }
                    assertNull(server.active)
                    assertFalse(Prefs.mcpEnabled)
                    assertEquals(-1, try { client.getInputStream().read() } catch (_: java.net.SocketException) { -1 })
                }
            }
            compose.onNodeWithText(I18n.zh.mcpStatusStopped).performScrollTo().assertIsDisplayed()
        } finally {
            server.stop()
            Prefs.mcpPort = previousPort
            Prefs.mcpAllowLan = previousLan
            Prefs.mcpEnabled = previousEnabled
        }
    }
}
