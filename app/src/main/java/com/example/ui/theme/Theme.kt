package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.ThemeMode

val TygramShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TygramTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.SKY,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val rawAccent = Color(accentPreset.hex)
    val accent = if (!isDark && accentPreset == AccentPreset.MONO) TygramLightTextPrimary else rawAccent
    val onAccent = if (accent.luminance() > 0.55f) Color.Black else Color.White

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.16f),
            onPrimaryContainer = accent,
            secondary = TygramDarkTextSecondary,
            onSecondary = TygramBlack,
            secondaryContainer = TygramDarkSurfaceHigh,
            onSecondaryContainer = TygramDarkTextPrimary,
            tertiary = TygramPositive,
            onTertiary = TygramBlack,
            background = TygramBlack,
            onBackground = TygramDarkTextPrimary,
            surface = TygramBlack,
            onSurface = TygramDarkTextPrimary,
            surfaceVariant = TygramDarkSurface,
            onSurfaceVariant = TygramDarkTextSecondary,
            surfaceContainerLowest = TygramBlack,
            surfaceContainerLow = TygramDarkSurface,
            surfaceContainer = TygramDarkSurfaceHigh,
            surfaceContainerHigh = TygramDarkSurfaceHigh,
            outline = TygramDarkDivider,
            outlineVariant = TygramDarkDivider.copy(alpha = 0.7f),
            error = TygramDanger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.12f),
            onPrimaryContainer = accent,
            secondary = TygramLightTextSecondary,
            onSecondary = TygramWhite,
            secondaryContainer = TygramLightSurfaceHigh,
            onSecondaryContainer = TygramLightTextPrimary,
            tertiary = TygramPositive,
            onTertiary = TygramWhite,
            background = TygramWhite,
            onBackground = TygramLightTextPrimary,
            surface = TygramWhite,
            onSurface = TygramLightTextPrimary,
            surfaceVariant = TygramLightSurface,
            onSurfaceVariant = TygramLightTextSecondary,
            surfaceContainerLowest = TygramWhite,
            surfaceContainerLow = TygramLightSurface,
            surfaceContainer = TygramLightSurfaceHigh,
            surfaceContainerHigh = TygramLightSurfaceHigh,
            outline = TygramLightDivider,
            outlineVariant = TygramLightDivider,
            error = TygramDanger,
            onError = Color.White,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TygramTypography,
        shapes = TygramShapes,
        content = content,
    )
}
