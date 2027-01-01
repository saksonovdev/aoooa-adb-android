package com.aoooa.adb.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat

/**
 * 主题模式：暗色 / 亮色 / 跟随系统
 */
enum class ThemeMode(val id: Int, val labelZh: String, val labelEn: String, val labelRu: String) {
    SYSTEM(0, "跟随系统", "Follow System", "Как в системе"),
    DARK(1, "暗色", "Dark", "Тёмная"),
    LIGHT(2, "亮色", "Light", "Светлая");

    companion object {
        fun fromId(id: Int): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

private val DarkColors = darkColorScheme(
    primary = AoooaAdbBlueLight,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = AoooaAdbBlueDark,
    background = DarkBg,
    onBackground = androidx.compose.ui.graphics.Color(0xFFF8FAFC),
    surface = DarkCard,
    onSurface = androidx.compose.ui.graphics.Color(0xFFF8FAFC),
    surfaceVariant = DarkCardSub,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF94A3B8),
    outline = DarkBorder,
    error = ErrorRed,
)

private val LightColors = lightColorScheme(
    primary = AoooaAdbBlue,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = AoooaAdbBlueLight,
    background = LightBg,
    onBackground = androidx.compose.ui.graphics.Color(0xFF0F172A),
    surface = LightCard,
    onSurface = androidx.compose.ui.graphics.Color(0xFF0F172A),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFF1F5F9),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF64748B),
    outline = LightBorder,
    error = ErrorRed,
)

@Composable
fun AoooaAdbTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    primaryColor: androidx.compose.ui.graphics.Color? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val baseScheme = if (darkTheme) DarkColors else LightColors
    // After a split-screen resize Android 15 can inset the Compose view below
    // the transparent status bar, exposing the window's dark splash background.
    val view = LocalView.current
    if (Build.VERSION.SDK_INT >= 35 && !view.isInEditMode) {
        val background = remember(view, darkTheme) { baseScheme.background.toArgb().toDrawable() }
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.setBackgroundDrawable(background)
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            // Taskbar can tint its buttons using the system theme even with
            // an app override. Android 15 still uses this color for the
            // three-button scrim; gesture navigation stays transparent.
            @Suppress("DEPRECATION")
            window.navigationBarColor = (if (systemDark) DarkBg else LightBg).toArgb()
            controller.isAppearanceLightNavigationBars = !systemDark
        }
    }
    val finalScheme = if (primaryColor != null) {
        baseScheme.copy(
            primary = primaryColor,
            primaryContainer = primaryColor.copy(alpha = if (darkTheme) 0.35f else 0.2f),
            onPrimaryContainer = if (darkTheme) androidx.compose.ui.graphics.Color.White else primaryColor
        )
    } else baseScheme

    MaterialTheme(
        colorScheme = finalScheme,
        content = content
    )
}
