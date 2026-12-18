package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Legacy aliases kept for compatibility while theme-aware callers migrate to PrismThemeTokens.palette
val CharcoalVoid = Color(0xFF060714)
val CharcoalSurface = Color(0xFF0E1128)
val CharcoalElevated = Color(0xFF151938)
val CharcoalKeyCap = Color(0xFF1D234B)
val CharcoalKeyAction = Color(0xFF2B2E66)

val UltravioletPrimary = Color(0xFF9D7BFF)
val UltravioletBright = Color(0xFFA78BFA)
val UltravioletDeep = Color(0xFF31216B)

val MauveSecondary = Color(0xFFC084FC)
val MauveSoft = Color(0xFFD8B4FE)
val MauveMuted = Color(0xFF8E729E)

val PrismCyan = Color(0xFF38BDF8)
val PrismTeal = Color(0xFF00E5C4)
val PrismEmerald = Color(0xFF10B981)
val PrismAmber = Color(0xFFF59E0B)
val PrismRose = Color(0xFFFF1F8F)

val TextPrimary = Color(0xFFF5F3FF)
val TextSecondary = Color(0xFFB4BCE6)
val OutlineSubtle = Color(0xFF373E7A)

data class PrismKeyboardPalette(
    val voidBg: Color,
    val surfaceBg: Color,
    val elevatedBg: Color,
    val keyCapBg: Color,
    val keyActionBg: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val tertiary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outline: Color,
    val isLight: Boolean
)

enum class PrismAccentPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val palette: PrismKeyboardPalette
) {
    CELESTIAL(
        id = "celestial",
        label = "Celestial",
        subtitle = "Cosmic astral night & starlight",
        primary = Color(0xFF9D7BFF),
        secondary = Color(0xFF38BDF8),
        tertiary = Color(0xFFE879F9),
        palette = PrismKeyboardPalette(
            voidBg = Color(0xFF060714),
            surfaceBg = Color(0xFF0E1128),
            elevatedBg = Color(0xFF151938),
            keyCapBg = Color(0xFF1D234B),
            keyActionBg = Color(0xFF2B2E66),
            primary = Color(0xFF9D7BFF),
            onPrimary = Color(0xFF090617),
            primaryContainer = Color(0xFF31216B),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFFE879F9),
            textPrimary = Color(0xFFF5F3FF),
            textSecondary = Color(0xFFB4BCE6),
            outline = Color(0xFF373E7A),
            isLight = false
        )
    ),
    SIREN_PINK(
        id = "siren_pink",
        label = "Siren Pink",
        subtitle = "Electric hot pink & midnight rose",
        primary = Color(0xFFFF1F8F),
        secondary = Color(0xFFFF6EC7),
        tertiary = Color(0xFF67E8F9),
        palette = PrismKeyboardPalette(
            voidBg = Color(0xFF140610),
            surfaceBg = Color(0xFF1F0B1A),
            elevatedBg = Color(0xFF2B1024),
            keyCapBg = Color(0xFF3A1530),
            keyActionBg = Color(0xFF5E1747),
            primary = Color(0xFFFF1F8F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFF6E1148),
            secondary = Color(0xFFFF6EC7),
            tertiary = Color(0xFF67E8F9),
            textPrimary = Color(0xFFFFF0F8),
            textSecondary = Color(0xFFF5A8CE),
            outline = Color(0xFF7A245D),
            isLight = false
        )
    ),
    ECHO_TEAL(
        id = "echo_teal",
        label = "Echo Teal",
        subtitle = "Echo teal & soft lavender resonance",
        primary = Color(0xFF00E5C4),
        secondary = Color(0xFFC4B5FD),
        tertiary = Color(0xFF38BDF8),
        palette = PrismKeyboardPalette(
            voidBg = Color(0xFF061316),
            surfaceBg = Color(0xFF0B1D22),
            elevatedBg = Color(0xFF112A30),
            keyCapBg = Color(0xFF17363E),
            keyActionBg = Color(0xFF1F4A54),
            primary = Color(0xFF00E5C4),
            onPrimary = Color(0xFF031F1B),
            primaryContainer = Color(0xFF0E4A45),
            secondary = Color(0xFFC4B5FD),
            tertiary = Color(0xFF38BDF8),
            textPrimary = Color(0xFFECFEFF),
            textSecondary = Color(0xFFA9D6D2),
            outline = Color(0xFF275A63),
            isLight = false
        )
    ),
    LAVENDER_PRIME(
        id = "lavender_prime",
        label = "Lavender Prime",
        subtitle = "Warm cream, blush pink & lavender",
        primary = Color(0xFF9333EA),
        secondary = Color(0xFFEC4899),
        tertiary = Color(0xFFA855F7),
        palette = PrismKeyboardPalette(
            voidBg = Color(0xFFFFF9F2),
            surfaceBg = Color(0xFFFAF0E6),
            elevatedBg = Color(0xFFF8E5EE),
            keyCapBg = Color(0xFFFFFFFF),
            keyActionBg = Color(0xFFFCE7F3),
            primary = Color(0xFF9333EA),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEBD4FF),
            secondary = Color(0xFFEC4899),
            tertiary = Color(0xFFA855F7),
            textPrimary = Color(0xFF2B193D),
            textSecondary = Color(0xFF6E4E7E),
            outline = Color(0xFFE4C3DA),
            isLight = true
        )
    ),
    VENOM_GREEN(
        id = "venom_green",
        label = "Venom Green",
        subtitle = "Obsidian symbiote & bio-venom green",
        primary = Color(0xFF39FF14),
        secondary = Color(0xFFA3E635),
        tertiary = Color(0xFF10B981),
        palette = PrismKeyboardPalette(
            voidBg = Color(0xFF050805),
            surfaceBg = Color(0xFF0A110B),
            elevatedBg = Color(0xFF111C12),
            keyCapBg = Color(0xFF18271A),
            keyActionBg = Color(0xFF223A24),
            primary = Color(0xFF39FF14),
            onPrimary = Color(0xFF031502),
            primaryContainer = Color(0xFF153E14),
            secondary = Color(0xFFA3E635),
            tertiary = Color(0xFF10B981),
            textPrimary = Color(0xFFF0FFF0),
            textSecondary = Color(0xFF93C596),
            outline = Color(0xFF2D5930),
            isLight = false
        )
    );

    companion object {
        fun fromId(id: String): PrismAccentPreset = when (id) {
            "celestial", "ultraviolet" -> CELESTIAL
            "siren_pink", "mauve_rose" -> SIREN_PINK
            "echo_teal", "prism_cyan" -> ECHO_TEAL
            "lavender_prime", "amber_synth" -> LAVENDER_PRIME
            "venom_green", "emerald_logic" -> VENOM_GREEN
            else -> entries.firstOrNull { it.id == id } ?: CELESTIAL
        }
    }
}
