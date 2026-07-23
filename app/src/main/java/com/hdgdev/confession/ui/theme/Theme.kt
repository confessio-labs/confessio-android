package com.hdgdev.confession.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    // Couleurs principales
    primary = DarkPrimary,
    onPrimary = LightText,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = LightText,

    // Couleurs secondaires
    secondary = DarkSecondary,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = LightText,

    // Background et Surface
    background = DarkBackground,
    onBackground = LightText,
    surface = DarkSurface,
    onSurface = LightText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = LightText.copy(alpha = 0.7f),

    // Erreurs
    error = DarkError,
    onError = DarkBackground,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkError,

    // Outline
    outline = LightText.copy(alpha = 0.3f),
    outlineVariant = LightText.copy(alpha = 0.2f),

    // Inverse
    inverseSurface = LightText,
    inverseOnSurface = DarkBackground,
    inversePrimary = LightPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightBackground,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = DarkText,

    secondary = LightSecondary,
    onSecondary = LightBackground,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = DarkText,

    background = LightBackground,
    onBackground = DarkText,
    surface = LightSurface,
    onSurface = DarkText,
    surfaceVariant = LightSecondaryContainer,
    onSurfaceVariant = DarkText.copy(alpha = 0.7f),

    error = DarkErrorContainer,
    onError = LightBackground,
    errorContainer = DarkError,
    onErrorContainer = DarkErrorContainer,

    outline = DarkText.copy(alpha = 0.3f),
    outlineVariant = DarkText.copy(alpha = 0.2f)
)

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ConfessionTheme(
    darkTheme: Boolean = true, // Forcer le thème sombre par défaut
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            view.context.findActivity()?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}