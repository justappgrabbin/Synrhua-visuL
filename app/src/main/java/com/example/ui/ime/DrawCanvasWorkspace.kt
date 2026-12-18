package com.example.ui.ime

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engines.visual.Point2D
import com.example.ui.theme.PrismThemeTokens
import kotlinx.coroutines.delay

private data class DrawActivity(
    val title: String,
    val prompt: String,
    val symmetryFolds: Int = 1,
    val animate: Boolean = false
)

private enum class DrawActivityCategory(val label: String, val activities: List<DrawActivity>) {
    FREEHAND(
        "Freehand & Mirror",
        listOf(
            DrawActivity("Freehand Canvas", "freehand sketch", symmetryFolds = 1),
            DrawActivity("4x Mandala Mirror", "freehand mandala", symmetryFolds = 4),
            DrawActivity("6x Crystal Mirror", "freehand crystal", symmetryFolds = 6),
            DrawActivity("8x Kaleidoscope", "8x kaleidoscope animated", symmetryFolds = 8, animate = true)
        )
    ),
    SACRED(
        "Sacred & Cosmic",
        listOf(
            DrawActivity("Hex Prism", "hexagonal prism geometry", symmetryFolds = 6),
            DrawActivity("Flower of Life", "flower of life #FF6EC7 animated", symmetryFolds = 6, animate = true),
            DrawActivity("Golden Spiral", "golden spiral particle animated", symmetryFolds = 1, animate = true),
            DrawActivity("Metatron Web", "metatron sacred #00E5C4", symmetryFolds = 6),
            DrawActivity("Orbital Swarm", "particle orbit animated", symmetryFolds = 1, animate = true)
        )
    ),
    FRACTALS(
        "Fractals & Automata",
        listOf(
            DrawActivity("Fractal Fern", "fractal fern #39FF14 animated", symmetryFolds = 1, animate = true),
            DrawActivity("Sierpinski", "sierpinski fractal #9D7BFF", symmetryFolds = 1),
            DrawActivity("Koch Crystal", "koch fractal #38BDF8", symmetryFolds = 1),
            DrawActivity("Dragon Curve", "dragon fractal #FF1F8F", symmetryFolds = 1),
            DrawActivity("Cellular Rule 90", "cellular automaton rule 90 animated", symmetryFolds = 1, animate = true)
        )
    ),
    MATH_DIAGRAMS(
        "Math & Diagrams",
        listOf(
            DrawActivity("Sine/Cos Wave", "plot sin(x)+cos(2*x) animated", symmetryFolds = 1, animate = true),
            DrawActivity("Flowchart", "flowchart Idea -> Parse -> Verify -> Emit", symmetryFolds = 1),
            DrawActivity("Etymology Tree", "etymology philosophy", symmetryFolds = 1),
            DrawActivity("Knowledge Web", "knowledge discovery graph", symmetryFolds = 1),
            DrawActivity("Data Bar Chart", "chart 18, 34, 27, 45, 31", symmetryFolds = 1)
        )
    ),
    MODELS_3D(
        "3D & Textures",
        listOf(
            DrawActivity("3D Parametric Cube", "3d cube #38BDF8", symmetryFolds = 1, animate = true),
            DrawActivity("3D Torus", "3d torus #FF1F8F", symmetryFolds = 1, animate = true),
            DrawActivity("3D Helix", "3d helix #00E5C4", symmetryFolds = 1, animate = true),
            DrawActivity("Hex Tessellation", "tessellation hex symmetry", symmetryFolds = 6),
            DrawActivity("Procedural Terrain", "procedural noise terrain", symmetryFolds = 1)
        )
    )
}

@Composable
fun DrawCanvasWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    val paletteColors = PrismThemeTokens.palette
    val brushPalette = listOf("#9D7BFF", "#FF1F8F", "#00E5C4", "#39FF14", "#38BDF8", "#F59E0B", "#FFF8F0")

    var selectedCategory by remember { mutableStateOf(DrawActivityCategory.FREEHAND) }
    var timeSec by remember { mutableFloatStateOf(0f) }
    val doc = state.visualDoc
    LaunchedEffect(doc?.animationEnabled, doc?.id) {
        if (doc?.animationEnabled == true) {
            while (true) {
                delay(70L)
                timeSec = (timeSec + 0.08f) % 6.28f
            }
        } else {
            timeSec = 0f
        }
    }

    val renderedBitmap = remember(doc, timeSec) {
        doc?.let { controller.hub.visualRenderer.renderBitmap(it, timeSec = timeSec, widthOverride = 480, heightOverride = 280) }
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val activeStroke = remember { mutableStateListOf<Point2D>() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(paletteColors.elevatedBg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Activity category selector strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DrawActivityCategory.entries.forEach { cat ->
                val active = selectedCategory == cat
                Surface(
                    color = if (active) paletteColors.primary else paletteColors.keyCapBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, if (active) paletteColors.primary else paletteColors.outline, RoundedCornerShape(10.dp))
                        .clickable { selectedCategory = cat }
                        .testTag("draw_cat_${cat.name.lowercase()}")
                ) {
                    Text(
                        cat.label,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) paletteColors.onPrimary else paletteColors.textPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Activities in selected category
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            selectedCategory.activities.forEachIndexed { idx, act ->
                Surface(
                    color = paletteColors.keyActionBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .border(1.dp, paletteColors.outline, RoundedCornerShape(14.dp))
                        .clickable { controller.launchDrawActivity(act.prompt, act.symmetryFolds, act.animate) }
                        .testTag("draw_activity_${selectedCategory.name.lowercase()}_$idx")
                ) {
                    Text(
                        act.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = paletteColors.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Prompt generator row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = state.drawPrompt,
                onValueChange = controller::updateDrawPrompt,
                singleLine = true,
                placeholder = { Text("Describe shape, plot, mandala, L-system...", fontSize = 11.sp) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("draw_prompt_input")
            )
            Button(
                onClick = { controller.generateVisualFromPrompt(state.drawPrompt) },
                colors = ButtonDefaults.buttonColors(containerColor = paletteColors.primary),
                modifier = Modifier.height(48.dp).testTag("draw_generate_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, null, tint = paletteColors.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gen", fontSize = 12.sp, color = paletteColors.onPrimary)
            }
        }

        // Interactive Procedural + Freehand Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(paletteColors.voidBg)
                .border(1.dp, paletteColors.outline, RoundedCornerShape(12.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(state.drawColorHex, state.drawSymmetryFolds, doc?.id) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            activeStroke.clear()
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            if (w > 0f && h > 0f) {
                                activeStroke.add(Point2D(pos.x / w, pos.y / h))
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            if (w > 0f && h > 0f) {
                                activeStroke.add(
                                    Point2D(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        },
                        onDragEnd = {
                            if (activeStroke.size >= 2) {
                                controller.addFreehandStroke(activeStroke.toList())
                            }
                            activeStroke.clear()
                        }
                    )
                }
                .testTag("draw_interactive_canvas")
        ) {
            if (renderedBitmap != null) {
                Image(
                    bitmap = renderedBitmap.asImageBitmap(),
                    contentDescription = doc?.title ?: "Procedural canvas",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (doc != null) {
                Text(
                    "${doc.category} · ${state.drawSymmetryFolds}x mirror · ${doc.layers.sumOf { it.primitives.size }} prims",
                    style = MaterialTheme.typography.labelSmall,
                    color = paletteColors.textSecondary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
        }

        // Color palette + symmetry + animation + clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                brushPalette.forEach { hex ->
                    val parsed = Color(android.graphics.Color.parseColor(hex))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(parsed)
                            .border(
                                width = if (state.drawColorHex == hex) 2.5.dp else 1.dp,
                                color = if (state.drawColorHex == hex) paletteColors.textPrimary else paletteColors.outline,
                                shape = CircleShape
                            )
                            .clickable { controller.setDrawBrush(colorHex = hex) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1, 4, 6, 8).forEach { folds ->
                    Surface(
                        color = if (state.drawSymmetryFolds == folds) paletteColors.primary else paletteColors.keyCapBg,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable { controller.setDrawBrush(symmetryFolds = folds) }
                    ) {
                        Text(
                            "${folds}x",
                            fontSize = 10.sp,
                            color = if (state.drawSymmetryFolds == folds) paletteColors.onPrimary else paletteColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { controller.updateVisualTransform(animated = !(doc?.animationEnabled ?: false)) }
                ) {
                    Icon(
                        if (doc?.animationEnabled == true) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Toggle animation",
                        tint = paletteColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { controller.clearVisualCanvas() },
                    modifier = Modifier.testTag("draw_clear_button")
                ) {
                    Icon(Icons.Filled.Clear, stringResource(R.string.cd_clear_canvas), tint = paletteColors.textPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Layer transform quick slider (Rotation)
        val currentRot = doc?.layers?.firstOrNull()?.rotationDeg ?: 0f
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Rotate ${currentRot.toInt()}°", style = MaterialTheme.typography.labelSmall, color = paletteColors.textSecondary, modifier = Modifier.width(68.dp))
            Slider(
                value = currentRot,
                onValueChange = { controller.updateVisualTransform(rotationDeg = it) },
                valueRange = -180f..180f,
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }

        // Insert & Export Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { controller.saveAndExportVisual("png", insertToTarget = true) },
                colors = ButtonDefaults.buttonColors(containerColor = paletteColors.primary),
                modifier = Modifier.height(40.dp).testTag("draw_insert_png")
            ) {
                Text("Insert PNG", fontSize = 11.sp, color = paletteColors.onPrimary)
            }
            OutlinedButton(
                onClick = { controller.saveAndExportVisual("gif", insertToTarget = true) },
                modifier = Modifier.height(40.dp).testTag("draw_insert_gif")
            ) {
                Text("Insert GIF", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { controller.saveAndExportVisual("svg", insertToTarget = false) },
                modifier = Modifier.height(40.dp).testTag("draw_export_svg")
            ) {
                Text("Export SVG", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { controller.saveAndExportVisual("obj", insertToTarget = false) },
                modifier = Modifier.height(40.dp).testTag("draw_export_obj")
            ) {
                Text("Export 3D OBJ", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { controller.saveAndExportVisual("json", insertToTarget = false) },
                modifier = Modifier.height(40.dp).testTag("draw_save_recipe")
            ) {
                Icon(Icons.Filled.Save, null, Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Recipe", fontSize = 11.sp)
            }
        }
        if (state.exportedArtifactMessage.isNotBlank()) {
            Text(state.exportedArtifactMessage, style = MaterialTheme.typography.labelSmall, color = paletteColors.secondary)
        }
    }
}
