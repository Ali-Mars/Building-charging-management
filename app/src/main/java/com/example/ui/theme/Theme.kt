package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = SystemBlueDark,
    onPrimary = Color.White,
    primaryContainer = SystemBlueDark.copy(alpha = 0.2f),
    onPrimaryContainer = SystemBlueDark,
    secondary = SystemOrangeDark,
    onSecondary = Color.White,
    secondaryContainer = SystemGray6Dark,
    onSecondaryContainer = Color.White,
    tertiary = SystemGreenDark,
    onTertiary = Color.White,
    background = IosDarkBackground,
    onBackground = TextPrimaryDark,
    surface = IosDarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = IosDarkCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = SystemGrayDark.copy(alpha = 0.3f),
    error = SystemRedDark,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = SystemBlue,
    onPrimary = Color.White,
    primaryContainer = SystemBlue.copy(alpha = 0.1f),
    onPrimaryContainer = SystemBlue,
    secondary = SystemOrange,
    onSecondary = Color.White,
    secondaryContainer = SystemGray6Light,
    onSecondaryContainer = Color.Black,
    tertiary = SystemGreen,
    onTertiary = Color.White,
    background = IosLightBackground,
    onBackground = TextPrimaryLight,
    surface = IosLightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = IosLightCard,
    onSurfaceVariant = TextSecondaryLight,
    outline = SystemGray.copy(alpha = 0.2f),
    error = SystemRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = RavaghFontFamily),
            content = content
        )
    }
}
