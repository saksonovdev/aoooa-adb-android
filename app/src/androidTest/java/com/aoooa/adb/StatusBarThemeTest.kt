package com.aoooa.adb

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import com.aoooa.adb.ui.theme.DarkBg
import com.aoooa.adb.ui.theme.LightBg
import com.aoooa.adb.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StatusBarThemeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun exposedBackgroundAndStatusIconsFollowAppWhileNavigationFollowsSystem() {
        val mode = mutableStateOf(ThemeMode.SYSTEM)
        val night = mutableStateOf(false)
        val window = compose.activity.window
        // A resize can expose the window behind the transparent bar.
        // Leave that background uncovered, starting with the dark splash color.
        compose.runOnUiThread { window.setBackgroundDrawable(DarkBg.toArgb().toDrawable()) }
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (night.value) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                AoooaAdbTheme(mode.value) {}
            }
        }

        fun checkTheme(choice: ThemeMode, systemDark: Boolean, dark: Boolean) {
            compose.runOnIdle {
                night.value = systemDark
                mode.value = choice
            }
            compose.runOnIdle {
                val decor = window.decorView
                val background = (decor.background as ColorDrawable).color
                if (Build.VERSION.SDK_INT >= 35) {
                    assertEquals((if (dark) DarkBg else LightBg).toArgb(), background)
                    val controller = WindowCompat.getInsetsController(window, decor)
                    assertEquals(!dark, controller.isAppearanceLightStatusBars)
                    assertEquals(!systemDark, controller.isAppearanceLightNavigationBars)
                } else {
                    assertEquals(DarkBg.toArgb(), background)
                }
            }
        }
        checkTheme(ThemeMode.SYSTEM, systemDark = false, dark = false)
        checkTheme(ThemeMode.SYSTEM, systemDark = true, dark = true)
        checkTheme(ThemeMode.LIGHT, systemDark = true, dark = false)
        checkTheme(ThemeMode.LIGHT, systemDark = false, dark = false)
        checkTheme(ThemeMode.DARK, systemDark = false, dark = true)
        checkTheme(ThemeMode.DARK, systemDark = true, dark = true)
        checkTheme(ThemeMode.SYSTEM, systemDark = false, dark = false)
    }
}
