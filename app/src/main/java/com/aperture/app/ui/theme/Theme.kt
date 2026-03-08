package com.aperture.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val ApertureDarkColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Foreground,
    primaryContainer = AccentHover,
    onPrimaryContainer = Foreground,
    secondary = Muted,
    onSecondary = Foreground,
    secondaryContainer = SurfaceBright,
    onSecondaryContainer = Foreground,
    tertiary = Success,
    onTertiary = Background,
    tertiaryContainer = Success,
    onTertiaryContainer = Background,
    error = Destructive,
    onError = Foreground,
    errorContainer = Destructive,
    onErrorContainer = Foreground,
    background = Background,
    onBackground = Foreground,
    surface = Card,
    onSurface = Foreground,
    surfaceVariant = SurfaceBright,
    onSurfaceVariant = OnSurfaceVariant,
    outline = Border,
    outlineVariant = Border,
    inverseSurface = Foreground,
    inverseOnSurface = Background,
    inversePrimary = Accent,
    surfaceDim = SurfaceDim,
    surfaceBright = SurfaceBright,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Card,
    surfaceContainer = Card,
    surfaceContainerHigh = SurfaceBright,
    surfaceContainerHighest = SurfaceBright
)

@Composable
fun ApertureTheme(content: @Composable () -> Unit) {
    val colorScheme = ApertureDarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Background.toArgb()
            window.navigationBarColor = Background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ApertureTypography,
        content = content
    )
}
