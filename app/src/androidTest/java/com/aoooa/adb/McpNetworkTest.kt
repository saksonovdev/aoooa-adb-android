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
        val context = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(context)
        val notifications = context.getSystemService(android.app.NotificationManager::class.java)
        fun notified() = notifications.activeNotifications.firstOrNull { it.id == 10088 }?.notification
        val server = AdbMcpServer
        val previousPort = Prefs.mcpPort
        val previousLan = Prefs.mcpAllowLan
        val previousEnabled = Prefs.mcpEnabled
        val previousAuth = Prefs.mcpAuthEnabled
        val loopback = InetAddress.getByName("127.0.0.1")
        try {
            Prefs.mcpAllowLan = false
            Prefs.mcpAuthEnabled = true
            val port = ServerSocket(0, 1, loopback).use { it.localPort }
            Prefs.mcpPort = port
            server.start(context)
            compose.waitUntil(5000) { !server.isStarting }
            val bound = requireNotNull(server.active)
            assertEquals(listOf("http://127.0.0.1:$port"), bound.addresses)
            if (notifications.areNotificationsEnabled()) compose.waitUntil(5000) {
                notified()?.extras?.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString() == bound.addresses.first()
            }
            val strings = mutableStateOf(I18n.ru)
            compose.setContent {
                AoooaAdbTheme { SettingsMcpPage(strings.value) {} }
            }
            fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
            click(I18n.ru.mcpSwitchLan)
            compose.onNodeWithText(I18n.ru.mcpLanWarnConfirm).performClick()
            compose.onNodeWithText(I18n.ru.mcpRestartCancel).performClick()
            server.refreshListeningAddresses()
            for (s in listOf(I18n.ru, I18n.en, I18n.zh)) {
                compose.runOnIdle { strings.value = s }
                compose.onNodeWithText(s.mcpSwitchLan).performScrollTo().assertIsNotSelected()
                compose.onNodeWithText("LAN:$port", substring = true).performScrollTo().assertIsDisplayed()
            }
            compose.onNodeWithText(I18n.zh.cancel).performScrollTo().performClick()
            compose.waitForIdle()
            assertFalse(Prefs.mcpAllowLan)
            assertEquals(bound, server.active)
            click(I18n.zh.mcpSwitchLan)
            compose.onNodeWithText(I18n.zh.mcpLanWarnConfirm).performClick()
            compose.onNodeWithText(I18n.zh.mcpRestartConfirm).performClick()
            compose.waitUntil(5000) { !server.isStarting }
            assertEquals(server.startFailure.toString(), true, server.active?.allowLan)
            click(I18n.zh.mcpSwitchLan)
            compose.waitUntil(5000) { server.active == bound }
            ServerSocket(0, 1, loopback).use { busy ->
                Prefs.mcpPort = busy.localPort
                Socket(loopback, port).use { client ->
                    client.soTimeout = 3000
                    compose.waitUntil(5000) { server.clientCount == 1 }
                    server.restart()
                    compose.waitUntil(5000) { !server.isStarting }
                    assertNull(server.active)
                    assertFalse(Prefs.mcpEnabled)
                    assertEquals(busy.localPort, server.startFailure?.first)
                    compose.waitUntil(5000) { notified() == null }
                    assertEquals(-1, try { client.getInputStream().read() } catch (_: java.net.SocketException) { -1 })
                }
            }
            compose.onNodeWithText(I18n.zh.mcpStatusStopped).performScrollTo().assertIsDisplayed()
        } finally {
            server.stop()
            Prefs.mcpPort = previousPort
            Prefs.mcpAllowLan = previousLan
            Prefs.mcpEnabled = previousEnabled
            Prefs.mcpAuthEnabled = previousAuth
        }
    }
}
