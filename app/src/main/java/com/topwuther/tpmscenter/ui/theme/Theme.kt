package com.topwuther.tpmscenter.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

/** Apply the accent without changing the theme's background or surface levels. */
internal fun accentColorScheme(seedColor: Color, darkTheme: Boolean): ColorScheme {
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    val seed = seedColor.copy(alpha = 1f)
    val isMonochrome = seed == Color.Black
    val accent = when {
        isMonochrome -> if (darkTheme) Color.White else Color.Black
        darkTheme -> lerp(seed, Color.White, 0.65f)
        else -> seed
    }
    val container = if (darkTheme) {
        lerp(base.surfaceContainerHigh, accent, 0.15f)
    } else {
        lerp(seed, Color.White, 0.9f)
    }
    val onAccent = if (darkTheme) base.surface else Color.White

    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = accent,
        inversePrimary = if (isMonochrome) {
            if (darkTheme) Color.Black else Color.White
        } else {
            if (darkTheme) seed else lerp(seed, Color.White, 0.65f)
        },
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = container,
        onSecondaryContainer = accent,
        tertiary = accent,
        onTertiary = onAccent,
        tertiaryContainer = container,
        onTertiaryContainer = accent,
        onBackground = accent,
        onSurface = accent,
        onSurfaceVariant = accent,
        surfaceTint = accent,
        outline = accent,
        outlineVariant = lerp(base.surfaceContainerHigh, accent, 0.4f)
    )
}

@Composable
fun TPMSCenterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    seedColor: Color? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = remember(seedColor, darkTheme, dynamicColor, context) {
        when {
            seedColor != null -> accentColorScheme(seedColor, darkTheme)
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> darkColorScheme(
                primary = Purple80, secondary = PurpleGrey80, tertiary = Pink80
            )
            else -> lightColorScheme(
                primary = Purple40, secondary = PurpleGrey40, tertiary = Pink40
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
