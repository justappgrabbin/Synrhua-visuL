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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PrismSettings
import com.example.ui.theme.PrismAccentPreset
import com.example.ui.theme.PrismThemeTokens

private data class CategoryTile(
    val title: String,
    val subtitle: String,
    val badge: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsPageWorkspace(
    state: KeyboardSessionUiState,
    settings: PrismSettings,
    controller: KeyboardSessionController
) {
    val palette = PrismThemeTokens.palette
    var newLabel by remember { mutableStateOf("") }
    var newText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(palette.elevatedBg)
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Themes Carousel (5 Requested Themes)
        Text(
            "Themes (5 Palettes)",
            style = MaterialTheme.typography.labelMedium,
            color = palette.secondary,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PrismAccentPreset.entries.forEach { preset ->
                val selected = settings.accentPresetId == preset.id ||
                    PrismAccentPreset.fromId(settings.accentPresetId) == preset
                Surface(
                    color = if (selected) preset.palette.primaryContainer else palette.keyCapBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) preset.primary else palette.outline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { controller.selectThemePreset(preset.id) }
                        .testTag("theme_chip_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(preset.primary)
                                .border(1.dp, preset.secondary, CircleShape)
                        )
                        Text(
                            preset.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        // 2. Gboard-Style Categorized Second Page
        val creativeTiles = listOf(
            CategoryTile("DRAW Studio", "Canvas & AI-free gen", "◈") { controller.setMode(PrismMode.DRAW) },
            CategoryTile("Freehand Mirror", "4x & 8x kaleidoscope", "✦") { controller.launchDrawActivity("8x kaleidoscope mirror", symmetryFolds = 8, animate = false) },
            CategoryTile("Flower of Life", "Sacred geometry", "❂") { controller.launchDrawActivity("flower of life sacred geometry", symmetryFolds = 6, animate = true) },
            CategoryTile("Fractal Lab", "Fern & Sierpinski", "🌿") { controller.launchDrawActivity("fractal fern tree animated", symmetryFolds = 1, animate = true) },
            CategoryTile("Emoji & Glyphs", "Astral, runes, math", "☾") { controller.setMode(PrismMode.EMOJI) },
            CategoryTile("3D Orbit Mesh", "Parametric & OBJ", "🧊") { controller.launchDrawActivity("3d parametric torus", symmetryFolds = 1, animate = true) }
        )

        val smartTiles = listOf(
            CategoryTile("PRISM Rephrase", "13 tones & clarity", "✦") { controller.setMode(PrismMode.PRISM) },
            CategoryTile("MATH Engine", "CAS, units, integrals", "∑") { controller.setMode(PrismMode.MATH) },
            CategoryTile("ETYMO Roots", "Morphology & origin", "🏛") { controller.setMode(PrismMode.ETYMO) },
            CategoryTile("RECEIPTS", "Claims & citations", "📑") { controller.setMode(PrismMode.RECEIPTS) },
            CategoryTile("DISCOVER", "Patterns & graph", "🕸") { controller.setMode(PrismMode.DISCOVER) },
            CategoryTile("DEV Sandbox", "JS & static audit", "{ }") { controller.setMode(PrismMode.DEV) },
            CategoryTile("TALK Voice", "Speaker dictation", "🎙") { controller.setMode(PrismMode.TALK) },
            CategoryTile("AUTOMATA", "/trigger macros", "⚙") { controller.setMode(PrismMode.AUTOMATA) },
            CategoryTile("HANDS Watch", "Neural & context", "🧠") { controller.setMode(PrismMode.HANDS) },
            CategoryTile("Clipboard", "Clips & AI eval", "📋") { controller.toggleClipboardDrawer() }
        )

        Text(
            "Creative & Drawing Activities (Page 2)",
            style = MaterialTheme.typography.labelMedium,
            color = palette.secondary,
            fontWeight = FontWeight.Bold
        )
        CategoryTileGrid(creativeTiles)

        Text(
            "Intelligence, Language & Code Categories",
            style = MaterialTheme.typography.labelMedium,
            color = palette.secondary,
            fontWeight = FontWeight.Bold
        )
        CategoryTileGrid(smartTiles)

        // 3. Pick Main Front Goodies (Pin/Unpin Modes on Front Strip)
        Text(
            "Pin Main Modes to Front Bar",
            style = MaterialTheme.typography.labelMedium,
            color = palette.secondary,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PrismMode.entries.filter { it != PrismMode.TYPE && it != PrismMode.TOOLS }.forEach { mode ->
                val pinned = mode.name in state.pinnedFrontModes
                Surface(
                    color = if (pinned) palette.primary else palette.keyCapBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, if (pinned) palette.primary else palette.outline, RoundedCornerShape(10.dp))
                        .clickable { controller.togglePinFrontMode(mode.name) }
                        .testTag("pin_mode_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            if (pinned) "★ ${mode.label}" else mode.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (pinned) palette.onPrimary else palette.textPrimary
                        )
                    }
                }
            }
        }

        // 4. Custom Word / Phrase / Glyph Goodies Creator + Saved List
        Text(
            "Save Custom Word & Glyph Goodies to Front Bar",
            style = MaterialTheme.typography.labelMedium,
            color = palette.secondary,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newLabel,
                onValueChange = { newLabel = it },
                singleLine = true,
                placeholder = { Text("Button label", fontSize = 11.sp) },
                modifier = Modifier.weight(0.9f).height(48.dp).testTag("goodie_label_input")
            )
            OutlinedTextField(
                value = newText,
                onValueChange = { newText = it },
                singleLine = true,
                placeholder = { Text("Words or glyphs to insert...", fontSize = 11.sp) },
                modifier = Modifier.weight(1.4f).height(48.dp).testTag("goodie_text_input")
            )
            Button(
                onClick = {
                    controller.saveWordGoodie(newLabel, newText, pinToFront = true)
                    newLabel = ""
                    newText = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                modifier = Modifier.height(48.dp).testTag("goodie_save_btn")
            ) {
                Icon(Icons.Filled.Add, "Save goodie", tint = palette.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("Save", fontSize = 11.sp, color = palette.onPrimary)
            }
        }

        state.savedWordGoodies.forEach { goodie ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.keyCapBg)
                    .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { controller.insertWordGoodie(goodie) }
                ) {
                    Text(goodie.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    Text(goodie.textToInsert.trim(), fontSize = 10.sp, color = palette.textSecondary)
                }
                IconButton(onClick = { controller.togglePinWordGoodie(goodie.id) }) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = if (goodie.pinnedToFront) "Unpin from front" else "Pin to front",
                        tint = if (goodie.pinnedToFront) palette.primary else palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = { controller.deleteWordGoodie(goodie.id) }) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete goodie",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryTileGrid(tiles: List<CategoryTile>) {
    val palette = PrismThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tiles.chunked(3).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowTiles.forEach { tile ->
                    Surface(
                        color = palette.keyCapBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, palette.outline, RoundedCornerShape(12.dp))
                            .clickable(onClick = tile.onClick)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("${tile.badge} ${tile.title}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            Text(tile.subtitle, fontSize = 9.sp, color = palette.textSecondary)
                        }
                    }
                }
                repeat(3 - rowTiles.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
