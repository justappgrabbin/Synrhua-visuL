package com.example.ui.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalKeyCap
import com.example.ui.theme.CharcoalVoid
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismEmerald
import com.example.ui.theme.UltravioletPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LibraryAndGraphScreen(
    viewModel: PrismHubViewModel,
    modifier: Modifier = Modifier
) {
    val docs by viewModel.knowledgeDocs.collectAsState()
    val nodes by viewModel.discoveryNodes.collectAsState()
    val edges by viewModel.discoveryEdges.collectAsState()
    val recipes by viewModel.visualRecipes.collectAsState()
    val notice by viewModel.hubNotice.collectAsState()

    var searchQuery by remember { mutableStateOf("") }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importKnowledgeUri(uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Knowledge, Discovery & Visuals", style = MaterialTheme.typography.titleLarge)
                    Text("Local BM25 documents, cross-domain graph, and procedural recipes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { importLauncher.launch(arrayOf("text/*", "application/json")) },
                    modifier = Modifier.height(48.dp).testTag("btn_import_doc")
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import", fontSize = 12.sp)
                }
            }
        }

        if (notice.isNotBlank()) {
            item {
                Text(notice, style = MaterialTheme.typography.labelMedium, color = PrismCyan)
            }
        }

        // Discovery Graph Visualization Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Hub, null, tint = PrismEmerald, modifier = Modifier.size(18.dp))
                        Text("Discovery Graph (${nodes.size} nodes · ${edges.size} links)", style = MaterialTheme.typography.titleSmall)
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CharcoalVoid)
                            .testTag("discovery_graph_canvas")
                    ) {
                        val positions = mutableMapOf<String, Offset>()
                        val count = nodes.size.coerceAtLeast(1)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rx = size.width * 0.34f
                        val ry = size.height * 0.34f
                        nodes.forEachIndexed { idx, n ->
                            val ang = (2.0 * PI * idx / count) - PI / 2.0
                            positions[n.id] = Offset(
                                (cx + rx * cos(ang)).toFloat(),
                                (cy + ry * sin(ang)).toFloat()
                            )
                        }
                        edges.forEach { e ->
                            val a = positions[e.fromId]
                            val b = positions[e.toId]
                            if (a != null && b != null) {
                                drawLine(
                                    color = if (e.status.contains("verified")) PrismEmerald else PrismCyan,
                                    start = a,
                                    end = b,
                                    strokeWidth = 3f
                                )
                            }
                        }
                        nodes.forEach { n ->
                            val pos = positions[n.id] ?: return@forEach
                            drawCircle(UltravioletPrimary, radius = 16f, center = pos)
                            drawCircle(Color.White, radius = 5f, center = pos)
                        }
                    }
                    nodes.take(6).forEach { n ->
                        Text("• ${n.label} [${n.domain}]: ${n.summary}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Saved Procedural Visual Recipes
        item {
            Text("Saved Procedural Visual Recipes (${recipes.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (recipes.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = CharcoalKeyCap), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "Create a drawing or fractal in DRAW mode and tap 'Save Recipe' to store editable procedural JSON recipes here.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        } else {
            items(recipes, key = { it.id }) { recipe ->
                val bmp = remember(recipe.recipeJson) {
                    runCatching {
                        val doc = viewModel.hub.visualRenderer.decodeRecipeJson(recipe.recipeJson)
                        viewModel.hub.visualRenderer.renderBitmap(doc, widthOverride = 220, heightOverride = 140)
                    }.getOrNull()
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = recipe.title,
                                    modifier = Modifier.size(84.dp, 58.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(recipe.title, style = MaterialTheme.typography.titleSmall, color = PrismCyan)
                                Text("${recipe.category} · ${recipe.promptSource.take(48)}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { viewModel.deleteRecipe(recipe.id) }) {
                                Icon(Icons.Filled.Delete, "Delete recipe")
                            }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("svg", "png", "gif", "obj", "json").forEach { fmt ->
                                OutlinedButton(
                                    onClick = { viewModel.exportVisualRecipe(recipe, fmt) },
                                    modifier = Modifier.height(36.dp)
                                ) { Text(fmt.uppercase(), fontSize = 10.sp) }
                            }
                        }
                    }
                }
            }
        }

        // Local Knowledge Documents
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                label = { Text("Filter Local Knowledge Library (${docs.size} user + starter corpus)") },
                modifier = Modifier.fillMaxWidth().testTag("knowledge_filter_input")
            )
        }
        val filteredDocs = docs.filter {
            searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.content.contains(searchQuery, true)
        }
        items(filteredDocs, key = { it.id }) { doc ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalKeyCap),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text(doc.title, style = MaterialTheme.typography.labelLarge, color = PrismCyan)
                    Text("${doc.author} (${doc.date})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(doc.content.take(180), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
