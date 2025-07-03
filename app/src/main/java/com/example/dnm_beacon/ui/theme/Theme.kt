package com.example.dnm_beacon.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// ======================
// Light Color Scheme
// ======================
private val LightColorScheme =
        lightColorScheme(
                // Primary colors
                primary = Primary500,
                onPrimary = Color.White,
                primaryContainer = Primary100,
                onPrimaryContainer = Primary800,

                // Secondary colors (Wood Brown)
                secondary = WoodBrown500,
                onSecondary = Color.White,
                secondaryContainer = WoodBrown100,
                onSecondaryContainer = WoodBrown700,

                // Tertiary colors (Slate Blue)
                tertiary = SlateBlue500,
                onTertiary = Color.White,
                tertiaryContainer = SlateBlue100,
                onTertiaryContainer = SlateBlue700,

                // Error colors
                error = Error500,
                onError = Color.White,
                errorContainer = Error50,
                onErrorContainer = Error600,

                // Background colors
                background = CreamWhite100,
                onBackground = WoodBrown700,

                // Surface colors
                surface = CreamWhite100,
                onSurface = WoodBrown700,
                surfaceVariant = CreamWhite200,
                onSurfaceVariant = WoodBrown600,

                // Outline colors
                outline = SlateBlue400,
                outlineVariant = SlateBlue200,

                // Container colors
                surfaceContainer = CreamWhite200,
                surfaceContainerHigh = CreamWhite300,
                surfaceContainerHighest = CreamWhite400,
                surfaceContainerLow = CreamWhite100,
                surfaceContainerLowest = Color.White,

                // Inverse colors
                inverseSurface = WoodBrown700,
                inverseOnSurface = CreamWhite100,
                inversePrimary = Primary200,

                // Additional surface tint
                surfaceTint = Primary500,

                // Scrim
                scrim = Color.Black
        )

// ======================
// Dark Color Scheme
// ======================
private val DarkColorScheme =
        darkColorScheme(
                // Primary colors
                primary = Primary300,
                onPrimary = Primary900,
                primaryContainer = Primary700,
                onPrimaryContainer = Primary100,

                // Secondary colors (Wood Brown)
                secondary = WoodBrown300,
                onSecondary = WoodBrown700,
                secondaryContainer = WoodBrown600,
                onSecondaryContainer = WoodBrown100,

                // Tertiary colors (Slate Blue)
                tertiary = SlateBlue300,
                onTertiary = SlateBlue700,
                tertiaryContainer = SlateBlue600,
                onTertiaryContainer = SlateBlue100,

                // Error colors
                error = Error500,
                onError = Error50,
                errorContainer = Error600,
                onErrorContainer = Error50,

                // Background colors
                background = WoodBrown700,
                onBackground = CreamWhite200,

                // Surface colors
                surface = WoodBrown700,
                onSurface = CreamWhite200,
                surfaceVariant = SlateBlue600,
                onSurfaceVariant = SlateBlue200,

                // Outline colors
                outline = SlateBlue400,
                outlineVariant = SlateBlue600,

                // Container colors
                surfaceContainer = SlateBlue700,
                surfaceContainerHigh = SlateBlue600,
                surfaceContainerHighest = SlateBlue500,
                surfaceContainerLow = WoodBrown700,
                surfaceContainerLowest = Color.Black,

                // Inverse colors
                inverseSurface = CreamWhite200,
                inverseOnSurface = WoodBrown700,
                inversePrimary = Primary600,

                // Additional surface tint
                surfaceTint = Primary300,

                // Scrim
                scrim = Color.Black
        )

@Composable
fun MyAppTheme(
        darkTheme: Boolean = isSystemInDarkTheme(),
        // Dynamic color is available on Android 12+
        dynamicColor: Boolean = false, // Disabled by default to use custom palette
        content: @Composable () -> Unit
) {
    val colorScheme =
            when {
                dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    val context = LocalContext.current
                    if (darkTheme) dynamicDarkColorScheme(context)
                    else dynamicLightColorScheme(context)
                }
                darkTheme -> LightColorScheme
                else -> LightColorScheme
            }

    MaterialTheme(colorScheme = colorScheme, typography = MyTypography, content = content)
}

@Composable
@Deprecated("Use MyAppTheme instead", ReplaceWith("MyAppTheme(darkTheme, dynamicColor, content)"))
fun DnmBeaconTheme(
        darkTheme: Boolean = isSystemInDarkTheme(),
        // Dynamic color is available on Android 12+
        dynamicColor: Boolean = false,
        content: @Composable () -> Unit
) {
    MyAppTheme(darkTheme, dynamicColor, content)
}
