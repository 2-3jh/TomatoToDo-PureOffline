package com.offline.tomatotodo.pure.presentation.theme

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val TomatoBlue = Color(0xFF728AA6)
val TomatoBlueDark = Color(0xFF8CA3BE)

val MorandiMistBlue = Color(0xFF728AA6)
val MorandiSage = Color(0xFF7EA08F)
val MorandiClay = Color(0xFFC48984)
val MorandiOat = Color(0xFFBEA282)

val PresetSwatchColors = listOf(
    Color(0xFF728AA6), // 雾霭蓝
    Color(0xFF7EA08F), // 鼠尾草绿
    Color(0xFFC48984), // 陶土粉
    Color(0xFFBEA282), // 燕麦暖棕
    Color(0xFF968CAD), // 烟熏薰衣草
    Color(0xFF738694), // 海盐板岩
    Color(0xFFB87A82), // 干枯玫瑰
    Color(0xFF5F8278)  // 雾松青
)

@Composable
fun TomatoPureTheme(
    darkTheme: Boolean = false,
    primaryColor: Color = TomatoBlue,
    statusBarColor: Color? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            secondary = MorandiSage,
            primaryContainer = primaryColor.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFECEFF4),
            background = Color(0xFF12161F),
            surface = Color(0xFF1C2230),
            surfaceVariant = Color(0xFF252D3D),
            outlineVariant = Color(0xFF2D3648),
            onPrimary = Color.White,
            onBackground = Color(0xFFECEFF4),
            onSurface = Color(0xFFECEFF4),
            onSurfaceVariant = Color(0xFF9AA4B4)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            secondary = MorandiSage,
            primaryContainer = primaryColor.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF2A2E34),
            background = Color(0xFFF4F2EE),
            surface = Color.White,
            surfaceVariant = Color(0xFFEBE8E1),
            outlineVariant = Color(0xFFE4E0D9),
            onPrimary = Color.White,
            onBackground = Color(0xFF2A2E34),
            onSurface = Color(0xFF2A2E34),
            onSurfaceVariant = Color(0xFF7C8188)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme && statusBarColor == null
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
