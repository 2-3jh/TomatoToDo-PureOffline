package com.offline.tomatotodo.pure.presentation.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val TomatoBlue = Color(0xFF4A90E2)
val TomatoBlueDark = Color(0xFF6BA8F0)

val PresetSwatchColors = listOf(
    Color(0xFF788FC2),
    Color(0xFF26A7E6),
    Color(0xFFFCA6C3),
    Color(0xFF76CAC4),
    Color(0xFF9F8BCF),
    Color(0xFFF85648),
    Color(0xFFC98E63),
    Color(0xFF708090),
    Color(0xFFEB738B),
    Color(0xFF498BC9)
)

@Composable
fun TomatoPureTheme(
    darkTheme: Boolean = false,
    primaryColor: Color = TomatoBlue,
    statusBarColor: Color = primaryColor,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            primaryContainer = primaryColor.copy(alpha = 0.25f),
            onPrimaryContainer = Color.White,
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            surfaceVariant = Color(0xFF242426),
            onPrimary = Color.White,
            onBackground = Color(0xFFF2F2F2),
            onSurface = Color(0xFFF2F2F2)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            primaryContainer = primaryColor.copy(alpha = 0.16f),
            onPrimaryContainer = Color(0xFF1C1C1E),
            background = Color(0xFFF5F6F8),
            surface = Color.White,
            surfaceVariant = Color(0xFFF0F2F5),
            onPrimary = Color.White,
            onBackground = Color(0xFF1C1C1E),
            onSurface = Color(0xFF1C1C1E)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = statusBarColor.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
