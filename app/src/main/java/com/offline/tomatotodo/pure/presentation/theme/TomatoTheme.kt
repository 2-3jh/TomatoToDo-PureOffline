package com.offline.tomatotodo.pure.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
    darkTheme: Boolean = isSystemInDarkTheme(),
    primaryColor: Color = TomatoBlue,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = TomatoBlueDark,
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            surfaceVariant = Color(0xFF242426),
            onPrimary = Color.Black,
            onBackground = Color(0xFFF2F2F2),
            onSurface = Color(0xFFF2F2F2)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            background = Color(0xFFF5F6F8),
            surface = Color.White,
            surfaceVariant = Color(0xFFF0F2F5),
            onPrimary = Color.White,
            onBackground = Color(0xFF1C1C1E),
            onSurface = Color(0xFF1C1C1E)
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
