package com.example.ui.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PrismThemeTokens

private enum class GlyphCategory(val label: String) {
    EMOJI("Emoji"),
    GEOMETRIC("Geometric"),
    ASTRAL("Astral & Runes"),
    MATH_LOGIC("Math & Arrows"),
    RECENT("Recent"),
    WORDS("Saved Words")
}

private val EMOJI_ITEMS = listOf(
    "✨", "💜", "🩷", "🩵", "💚", "🖤", "🔥", "⚡",
    "🌙", "⭐", "🌌", "🪐", "☄️", "🌈", "🔮", "💎",
    "😊", "😂", "🥹", "😍", "🤩", "😎", "🤯", "🧠",
    "🫶", "🙌", "👏", "🤝", "✌️", "🤙", "👍", "💯",
    "🎨", "✏️", "📐", "🔬", "🧬", "🛰️", "🚀", "🛸"
)

private val GEOMETRIC_GLYPHS = listOf(
    "◈", "◇", "◆", "❖", "✦", "✧", "✪", "⍟",
    "⟁", "△", "▽", "▲", "▼", "◁", "▷", "⬟",
    "◯", "◉", "◎", "●", "◐", "◑", "◒", "◓",
    "⬡", "⬢", "⬣", "★", "☆", "✶", "✸", "✹",
    "✺", "❇", "❈", "※", "⊞", "⊟", "⊠", "⊡"
)

private val ASTRAL_RUNES = listOf(
    "☉", "☽", "☾", "☿", "♀", "♁", "♂", "♃",
    "♄", "♅", "♆", "♇", "♈", "♉", "♊", "♋",
    "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓",
    "⌘", "⌥", "⌬", "⏣", "⏥", "✴", "✵", "⚜",
    "ᚠ", "ᚢ", "ᚦ", "ᚨ", "ᚱ", "ᚲ", "ᚷ", "ᛟ"
)

private val MATH_ARROW_GLYPHS = listOf(
    "∑", "∫", "√", "π", "θ", "Δ", "λ", "Ω",
    "∞", "≈", "≠", "≤", "≥", "±", "×", "÷",
    "→", "←", "↑", "↓", "↔", "↕", "⇒", "⇔",
    "↦", "∀", "∃", "∈", "∉", "⊂", "⊆", "∪",
    "∩", "∧", "∨", "¬", "⊕", "⊗", "⊥", "∴"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiGlyphWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    val palette = PrismThemeTokens.palette
    var selectedCategory by remember { mutableStateOf(GlyphCategory.GEOMETRIC) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(270.dp)
            .background(palette.elevatedBg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Category tabs + Backspace + ABC return
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                GlyphCategory.entries.forEach { cat ->
                    val active = selectedCategory == cat
                    Surface(
                        color = if (active) palette.primary else palette.keyCapBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, if (active) palette.primary else palette.outline, RoundedCornerShape(10.dp))
                            .clickable { selectedCategory = cat }
                            .testTag("glyph_tab_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = cat.label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.onPrimary else palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = { controller.backspace() },
                modifier = Modifier.testTag("glyph_backspace")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Grid content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (selectedCategory == GlyphCategory.WORDS) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.savedWordGoodies.forEach { goodie ->
                        Surface(
                            color = palette.keyCapBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                                .clickable { controller.insertWordGoodie(goodie) }
                        ) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text(goodie.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.secondary)
                                Text(goodie.textToInsert.trim(), fontSize = 10.sp, color = palette.textSecondary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = palette.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { controller.setMode(PrismMode.TOOLS) }
                ) {
                    Text(
                        "+ Add or customize word goodies in Page 2",
                        fontSize = 11.sp,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            } else {
                val items = when (selectedCategory) {
                    GlyphCategory.EMOJI -> EMOJI_ITEMS
                    GlyphCategory.GEOMETRIC -> GEOMETRIC_GLYPHS
                    GlyphCategory.ASTRAL -> ASTRAL_RUNES
                    GlyphCategory.MATH_LOGIC -> MATH_ARROW_GLYPHS
                    GlyphCategory.RECENT -> state.recentGlyphs
                    GlyphCategory.WORDS -> emptyList()
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items.forEachIndexed { idx, glyph ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.keyCapBg)
                                .border(1.dp, palette.outline.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .clickable { controller.insertEmojiOrGlyph(glyph) }
                                .testTag("glyph_item_${selectedCategory.name.lowercase()}_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = glyph,
                                fontSize = 20.sp,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
