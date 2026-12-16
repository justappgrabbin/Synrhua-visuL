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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engines.visual.Point2D
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalVoid
import com.example.ui.theme.OutlineSubtle
import kotlinx.coroutines.delay

@Composable
fun DrawCanvasWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    val presets = listOf(
        "hexagonal prism",
        "fractal tree fern",
        "sine wave y = sin(x) + cos(2*x)",
        "flowchart Input -> Parse -> Verify -> Emit",
        "etymology philosophy",
        "neural knowledge graph",
        "tessellation symmetry",
        "particle orbit animated",
        "3d parametric cube"
    )
    val palette = listOf("#8B5CF6", "#38BDF8", "#C084FC", "#10B981", "#F59E0B", "#F43F5E", "#F4F0FA")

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

    var canvasSize by remember { androidx.compose.runtime.mutableStateOf(IntSize.Zero) }
    val activeStroke = remember { mutableStateListOf<Point2D>() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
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
                placeholder = { Text("Describe shape, plot, tree, or L-system...", fontSize = 12.sp) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("draw_prompt_input")
            )
            Button(
                onClick = { controller.generateVisualFromPrompt(state.drawPrompt) },
                modifier = Modifier.height(48.dp).testTag("draw_generate_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gen", fontSize = 12.sp)
            }
        }

        // Preset chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
                        .clickable { controller.generateVisualFromPrompt(preset) }
                ) {
                    Text(
                        preset,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Interactive Procedural + Freehand Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CharcoalVoid)
                .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp))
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
                    "${doc.category} · ${doc.layers.sumOf { it.primitives.size }} primitives",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
        }

        // Color palette + symmetry + animation + layer transform
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                palette.forEach { hex ->
                    val parsed = Color(android.graphics.Color.parseColor(hex))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(parsed)
                            .border(
                                width = if (state.drawColorHex == hex) 2.5.dp else 1.dp,
                                color = if (state.drawColorHex == hex) Color.White else OutlineSubtle,
                                shape = CircleShape
                            )
                            .clickable { controller.setDrawBrush(colorHex = hex) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1, 4, 6).forEach { folds ->
                    Surface(
                        color = if (state.drawSymmetryFolds == folds) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable { controller.setDrawBrush(symmetryFolds = folds) }
                    ) {
                        Text(
                            "${folds}x",
                            fontSize = 11.sp,
                            color = if (state.drawSymmetryFolds == folds) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { controller.updateVisualTransform(animated = !(doc?.animationEnabled ?: false)) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        if (doc?.animationEnabled == true) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Toggle animation",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { controller.clearVisualCanvas() },
                    modifier = Modifier.size(36.dp).testTag("draw_clear_button")
                ) {
                    Icon(Icons.Filled.Clear, stringResource(R.string.cd_clear_canvas), modifier = Modifier.size(18.dp))
                }
            }
        }

        // Layer transform quick slider (Rotation)
        val currentRot = doc?.layers?.firstOrNull()?.rotationDeg ?: 0f
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Rotate ${currentRot.toInt()}°", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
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
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.height(40.dp).testTag("draw_insert_png")
            ) {
                Text("Insert PNG", fontSize = 11.sp)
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
            Text(state.exportedArtifactMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

