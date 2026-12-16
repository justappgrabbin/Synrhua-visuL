package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val PrismShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PrismKeysTheme(
    accentPreset: PrismAccentPreset = PrismAccentPreset.ULTRAVIOLET,
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color(0xFF0E0A18),
            primaryContainer = UltravioletDeep,
            onPrimaryContainer = TextPrimary,
            secondary = accentPreset.secondary,
            onSecondary = Color(0xFF140D20),
            secondaryContainer = CharcoalElevated,
            onSecondaryContainer = MauveSoft,
            tertiary = accentPreset.tertiary,
            onTertiary = Color(0xFF06151E),
            background = CharcoalVoid,
            onBackground = TextPrimary,
            surface = CharcoalSurface,
            onSurface = TextPrimary,
            surfaceVariant = CharcoalElevated,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLowest = CharcoalVoid,
            surfaceContainerLow = CharcoalSurface,
            surfaceContainer = CharcoalElevated,
            surfaceContainerHigh = CharcoalKeyCap,
            surfaceContainerHighest = CharcoalKeyAction,
            outline = OutlineSubtle,
            outlineVariant = Color(0xFF28203B),
            error = PrismRose,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            secondary = accentPreset.secondary,
            tertiary = accentPreset.tertiary,
            background = Color(0xFFF8F5FC),
            onBackground = Color(0xFF151022),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF151022),
            surfaceVariant = Color(0xFFEDE7F6),
            onSurfaceVariant = Color(0xFF4A3E63),
            outline = Color(0xFFD0C4E4)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PrismTypography,
        shapes = PrismShapes,
        content = content
    )
}
