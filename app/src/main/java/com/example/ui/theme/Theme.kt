package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.model.ThemePreset

val LocalApexSemanticColors = staticCompositionLocalOf {
    semanticColorsFor(ThemePreset.APEX_CYBER_BLUE)
}

val ApexShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    themePreset: ThemePreset = ThemePreset.APEX_CYBER_BLUE,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeFor(themePreset)
    val semanticColors = semanticColorsFor(themePreset)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !themePreset.isDark
                controller.isAppearanceLightNavigationBars = !themePreset.isDark
            }
        }
    }

    CompositionLocalProvider(LocalApexSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ApexShapes,
            content = content
        )
    }
}
