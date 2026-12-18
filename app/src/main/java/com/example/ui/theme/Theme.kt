package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val PrismShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalPrismKeyboardPalette = staticCompositionLocalOf { PrismAccentPreset.CELESTIAL.palette }

object PrismThemeTokens {
    val palette: PrismKeyboardPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalPrismKeyboardPalette.current
}

@Composable
fun PrismKeysTheme(
    accentPreset: PrismAccentPreset = PrismAccentPreset.CELESTIAL,
    darkTheme: Boolean = !accentPreset.palette.isLight,
    content: @Composable () -> Unit
) {
    val effectivePalette = if (!accentPreset.palette.isLight && !darkTheme) {
        accentPreset.palette.copy(
            voidBg = Color(0xFFFBF8FF),
            surfaceBg = Color(0xFFF3EEFC),
            elevatedBg = Color(0xFFEAE2F8),
            keyCapBg = Color(0xFFFFFFFF),
            keyActionBg = Color(0xFFE2D8F3),
            primaryContainer = Color(0xFFE7DCFF),
            onPrimary = Color.White,
            textPrimary = Color(0xFF1A132B),
            textSecondary = Color(0xFF564A72),
            outline = Color(0xFFCEC1E6),
            isLight = true
        )
    } else {
        accentPreset.palette
    }

    val colorScheme = if (!effectivePalette.isLight) {
        darkColorScheme(
            primary = effectivePalette.primary,
            onPrimary = effectivePalette.onPrimary,
            primaryContainer = effectivePalette.primaryContainer,
            onPrimaryContainer = effectivePalette.textPrimary,
            secondary = effectivePalette.secondary,
            onSecondary = effectivePalette.voidBg,
            secondaryContainer = effectivePalette.elevatedBg,
            onSecondaryContainer = effectivePalette.textPrimary,
            tertiary = effectivePalette.tertiary,
            onTertiary = effectivePalette.voidBg,
            background = effectivePalette.voidBg,
            onBackground = effectivePalette.textPrimary,
            surface = effectivePalette.surfaceBg,
            onSurface = effectivePalette.textPrimary,
            surfaceVariant = effectivePalette.elevatedBg,
            onSurfaceVariant = effectivePalette.textSecondary,
            surfaceContainerLowest = effectivePalette.voidBg,
            surfaceContainerLow = effectivePalette.surfaceBg,
            surfaceContainer = effectivePalette.elevatedBg,
            surfaceContainerHigh = effectivePalette.keyCapBg,
            surfaceContainerHighest = effectivePalette.keyActionBg,
            outline = effectivePalette.outline,
            outlineVariant = effectivePalette.outline.copy(alpha = 0.6f),
            error = PrismRose,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = effectivePalette.primary,
            onPrimary = effectivePalette.onPrimary,
            primaryContainer = effectivePalette.primaryContainer,
            onPrimaryContainer = effectivePalette.textPrimary,
            secondary = effectivePalette.secondary,
            onSecondary = Color.White,
            secondaryContainer = effectivePalette.keyActionBg,
            onSecondaryContainer = effectivePalette.textPrimary,
            tertiary = effectivePalette.tertiary,
            onTertiary = Color.White,
            background = effectivePalette.voidBg,
            onBackground = effectivePalette.textPrimary,
            surface = effectivePalette.surfaceBg,
            onSurface = effectivePalette.textPrimary,
            surfaceVariant = effectivePalette.elevatedBg,
            onSurfaceVariant = effectivePalette.textSecondary,
            surfaceContainerLowest = effectivePalette.voidBg,
            surfaceContainerLow = effectivePalette.surfaceBg,
            surfaceContainer = effectivePalette.elevatedBg,
            surfaceContainerHigh = effectivePalette.keyCapBg,
            surfaceContainerHighest = effectivePalette.keyActionBg,
            outline = effectivePalette.outline,
            outlineVariant = effectivePalette.outline.copy(alpha = 0.55f),
            error = PrismRose,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalPrismKeyboardPalette provides effectivePalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PrismTypography,
            shapes = PrismShapes,
            content = content
        )
    }
}
