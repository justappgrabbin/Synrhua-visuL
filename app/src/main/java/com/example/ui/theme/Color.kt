package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Prism Keys & Echo Automata Core Dark Aesthetic:
// Deep Charcoal, Mauve, Ultraviolet Purple, and Cyan Prism Accents
val CharcoalVoid = Color(0xFF0C0A12)
val CharcoalSurface = Color(0xFF14111D)
val CharcoalElevated = Color(0xFF1C1728)
val CharcoalKeyCap = Color(0xFF231D33)
val CharcoalKeyAction = Color(0xFF2E2542)

val UltravioletPrimary = Color(0xFF8B5CF6)
val UltravioletBright = Color(0xFFA78BFA)
val UltravioletDeep = Color(0xFF4C1D95)

val MauveSecondary = Color(0xFFC084FC)
val MauveSoft = Color(0xFFD8B4FE)
val MauveMuted = Color(0xFF8E729E)

val PrismCyan = Color(0xFF38BDF8)
val PrismTeal = Color(0xFF2DD4BF)
val PrismEmerald = Color(0xFF10B981)
val PrismAmber = Color(0xFFF59E0B)
val PrismRose = Color(0xFFF43F5E)

val TextPrimary = Color(0xFFF4F0FA)
val TextSecondary = Color(0xFFB6ABC8)
val OutlineSubtle = Color(0xFF342B4A)

enum class PrismAccentPreset(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
) {
    ULTRAVIOLET("ultraviolet", "Ultraviolet Mauve", UltravioletPrimary, MauveSecondary, PrismCyan),
    PRISM_CYAN("prism_cyan", "Prism Refraction", PrismCyan, UltravioletBright, PrismTeal),
    MAUVE_ROSE("mauve_rose", "Electric Mauve", MauveSecondary, PrismRose, UltravioletPrimary),
    EMERALD_LOGIC("emerald_logic", "Logic Emerald", PrismEmerald, PrismCyan, UltravioletPrimary),
    AMBER_SYNTH("amber_synth", "Solar Amber", PrismAmber, MauveSecondary, PrismCyan);

    companion object {
        fun fromId(id: String): PrismAccentPreset =
            entries.firstOrNull { it.id == id } ?: ULTRAVIOLET
    }
}
