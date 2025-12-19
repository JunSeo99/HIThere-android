package com.dku.junseo.hithere.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

// HIThere Dark Theme (Figma Design)
private val DarkColorScheme = darkColorScheme(
    primary = Primary500,
    onPrimary = SurfaceWhite,
    primaryContainer = Primary600,
    onPrimaryContainer = TextPrimary,

    secondary = Primary400,
    onSecondary = SurfaceWhite,

    background = BackgroundDark,
    onBackground = TextPrimary,

    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceWhite,
    onSurfaceVariant = TextDark,

    error = Error,
    onError = SurfaceWhite
)

// HIThere Light Theme (Optional - 다크 테마 권장)
private val LightColorScheme = lightColorScheme(
    primary = Primary500,
    onPrimary = SurfaceWhite,
    primaryContainer = Primary400,
    onPrimaryContainer = TextDark,

    secondary = Primary600,
    onSecondary = SurfaceWhite,

    background = BackgroundLight,
    onBackground = TextDark,

    surface = SurfaceWhite,
    onSurface = TextDark,
    surfaceVariant = SurfaceDark,
    onSurfaceVariant = TextPrimary,

    error = Error,
    onError = SurfaceWhite
)

@Composable
fun HIThereTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}