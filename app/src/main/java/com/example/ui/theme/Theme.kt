package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorMixAmberDark = androidx.compose.ui.graphics.Color(0xFF423012)

private val AnalogConsoleDarkScheme = darkColorScheme(
    primary = EqMidAmber,
    onPrimary = ConsoleBgDeep,
    primaryContainer = ColorMixAmberDark,
    onPrimaryContainer = VuFaceWarmTop,
    secondary = EqHighCyan,
    onSecondary = ConsoleBgDeep,
    secondaryContainer = ConsoleStripAlt,
    onSecondaryContainer = SilkscreenPrimary,
    tertiary = EqLowCoral,
    onTertiary = ConsoleBgDeep,
    background = ConsoleBgDeep,
    onBackground = SilkscreenPrimary,
    surface = ConsoleChassis,
    onSurface = SilkscreenPrimary,
    surfaceVariant = ConsoleStripSurface,
    onSurfaceVariant = SilkscreenSecondary,
    outline = ConsoleBorder,
    outlineVariant = ConsoleHairline,
    error = LedClipRed,
    onError = SilkscreenPrimary,
)

val ConsoleShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun NadaDeskTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = AnalogConsoleDarkScheme,
        typography = AppTypography,
        shapes = ConsoleShapes,
        content = content,
    )
}
