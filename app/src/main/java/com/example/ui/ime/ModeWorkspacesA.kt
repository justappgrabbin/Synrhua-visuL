package com.example.ui.ime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalKeyCap
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismEmerald
import com.example.ui.theme.PrismRose

@Composable
fun PrismRephraseWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(275.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("PRISM · 13 Styles & Clarity Engine", style = MaterialTheme.typography.titleSmall)
            Button(
                onClick = { controller.runRephraseAndClarity(state.bufferText) },
                modifier = Modifier.height(38.dp).testTag("prism_analyze_btn")
            ) {
                Text("Analyze", fontSize = 11.sp)
            }
        }
        state.clarityReport?.let { clarity ->
            Surface(
                color = CharcoalKeyCap,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(8.dp)) {
                    Text(
                        "Clarity ${clarity.score.toInt()}/100 · ${clarity.speechAct}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (clarity.score >= 70.0) PrismEmerald else PrismAmber
                    )
                    if (clarity.issues.isNotEmpty()) {
                        Text(
                            clarity.issues.take(2).joinToString(" | ") { "${it.category}: ${it.suggestion}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(state.rephraseAlternatives, key = { it.style.name }) { alt ->
                Surface(
                    color = CharcoalKeyCap,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                        .clickable { controller.applyRephraseStyle(alt) }
                        .testTag("rephrase_style_${alt.style.name.lowercase()}")
                ) {
                    Column(Modifier.padding(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(alt.style.label, style = MaterialTheme.typography.labelMedium, color = PrismCyan)
                            Text("Tap to apply", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(alt.output, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun MathWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    var query by remember(state.mathInput) { mutableStateOf(state.mathInput.ifBlank { "d/dx(x^3 + 2*x)" }) }
    val presets = listOf("d/dx(x^3 + 2*x)", "x^2 - 5*x + 6 = 0", "integrate(x^2, 0, 3)", "100 km to miles", "identity: (x+1)^2 = x^2+2*x+1", "mean([2, 4, 8, 10])")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Expression, derivative, equation, units...", fontSize = 12.sp) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("math_query_input")
            )
            Button(
                onClick = { controller.evaluateMath(query) },
                modifier = Modifier.height(48.dp).testTag("math_solve_btn")
            ) {
                Text("Solve", fontSize = 12.sp)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { p ->
                Surface(
                    color = CharcoalKeyCap,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable { query = p; controller.evaluateMath(p) }
                ) {
                    Text(p, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
            }
        }

        val res = state.mathResult
        if (res != null) {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Surface(
                        color = CharcoalKeyCap,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(res.primaryResult, style = MaterialTheme.typography.titleSmall, color = PrismCyan)
                                OutlinedButton(
                                    onClick = { controller.commitTextDirect(res.primaryResult) },
                                    modifier = Modifier.height(34.dp).testTag("math_insert_result")
                                ) {
                                    Text("Insert", fontSize = 11.sp)
                                }
                            }
                            if (res.latex.isNotBlank()) {
                                Text("LaTeX: ${res.latex}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            res.steps.take(4).forEach { step ->
                                Text("• $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                val plotExpr = res.plottableExpression
                if (plotExpr != null) {
                    item {
                        val plotSamples: List<Pair<Double, Double>> = remember(plotExpr) {
                            runCatching {
                                val ast = controller.hub.mathEngine.parse(plotExpr)
                                (0..40).mapNotNull { i ->
                                    val xv = -5.0 + i * 0.25
                                    val yv = controller.hub.mathEngine.evaluate(ast, mapOf("x" to xv))
                                    if (yv.isFinite()) xv to yv else null
                                }
                            }.getOrDefault(emptyList())
                        }
                        if (plotSamples.size >= 2) {
                            Column {
                                Text("Interactive Plot Preview: y = $plotExpr", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(78.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0E0C14))
                                        .padding(4.dp)
                                ) {
                                    val minX = plotSamples.minOf { it.first }
                                    val maxX = plotSamples.maxOf { it.first }.let { if (it == minX) minX + 1.0 else it }
                                    val minY = plotSamples.minOf { it.second }
                                    val maxY = plotSamples.maxOf { it.second }.let { if (it == minY) minY + 1.0 else it }
                                    val path = Path()
                                    plotSamples.forEachIndexed { idx, (px, py) ->
                                        val sx = ((px - minX) / (maxX - minX) * size.width).toFloat()
                                        val sy = (size.height - (py - minY) / (maxY - minY) * size.height).toFloat()
                                        if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                                    }
                                    drawLine(Color(0xFF342B4A), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1f)
                                    drawPath(path, PrismCyan, style = Stroke(width = 3f))
                                }
                            }
                        }
                    }
                }
                res.detectedConcepts.firstOrNull()?.let { info ->
                    item {
                        Surface(color = CharcoalKeyCap, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp)) {
                                Text("Concept: ${info.name} (${info.domain})", style = MaterialTheme.typography.labelMedium, color = PrismEmerald)
                                Text(info.definition, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EtymoWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    var wordInput by remember { mutableStateOf("philosophy") }
    var compareB by remember { mutableStateOf("logos") }
    var system by remember { mutableStateOf("auto") }
    val systems = listOf("auto", "greek", "latin", "arabic", "chinese", "sanskrit")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = wordInput,
                onValueChange = { wordInput = it },
                singleLine = true,
                placeholder = { Text("Word or root...", fontSize = 12.sp) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("etymo_word_input")
            )
            Button(
                onClick = { controller.analyzeEtymology(wordInput, system) },
                modifier = Modifier.height(48.dp).testTag("etymo_analyze_btn")
            ) {
                Text("Roots", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    controller.generateVisualFromPrompt("etymology $wordInput")
                    controller.setMode(PrismMode.DRAW)
                },
                modifier = Modifier.height(48.dp)
            ) {
                Text("Tree", fontSize = 11.sp)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            systems.forEach { sys ->
                Surface(
                    color = if (system == sys) MaterialTheme.colorScheme.primary else CharcoalKeyCap,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { system = sys; controller.analyzeEtymology(wordInput, sys) }
                ) {
                    Text(
                        sys.uppercase(),
                        fontSize = 10.sp,
                        color = if (system == sys) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.etymoEntry?.let { entry ->
                item {
                    Surface(color = CharcoalKeyCap, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${entry.word} · ${entry.sourceLanguage} (${entry.basis.label})",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrismCyan
                            )
                            Text("Chain: ${entry.pathway.joinToString(" -> ")}", style = MaterialTheme.typography.bodySmall)
                            if (entry.semanticShifts.isNotEmpty()) {
                                Text("Evolution: ${entry.semanticShifts.joinToString("; ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (entry.morphemes.isNotEmpty()) {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    entry.morphemes.forEach { m ->
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                            Text("${m.text} (${m.role}: ${m.gloss})", fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                            if (entry.cognates.isNotEmpty()) {
                                Text("Cognates: ${entry.cognates.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = PrismEmerald)
                            }
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = compareB,
                        onValueChange = { compareB = it },
                        singleLine = true,
                        placeholder = { Text("Compare word B", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f).height(46.dp)
                    )
                    OutlinedButton(
                        onClick = { controller.compareEtymology(wordInput, "en", compareB, "el") },
                        modifier = Modifier.height(46.dp)
                    ) {
                        Text("Compare", fontSize = 11.sp)
                    }
                }
            }
            state.comparativeReport?.let { cmp ->
                item {
                    Surface(color = CharcoalKeyCap, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                "${cmp.relationship} · ${cmp.basis.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (cmp.basis == com.example.engines.etymo.EvidentiaryBasis.PHONETIC_ONLY) PrismRose else PrismEmerald
                            )
                            Text(cmp.explanation, style = MaterialTheme.typography.bodySmall)
                            Text("Shared/Source: ${cmp.sharedRootOrBorrowing}", style = MaterialTheme.typography.labelSmall, color = PrismAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptsWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    var claimQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = claimQuery,
                onValueChange = { claimQuery = it },
                singleLine = true,
                placeholder = { Text("Claim or empty = inspect active text", fontSize = 11.sp) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("receipts_query_input")
            )
            Button(
                onClick = { controller.analyzeClaimsAndReceipts(claimQuery.ifBlank { state.bufferText }) },
                modifier = Modifier.height(48.dp).testTag("receipts_verify_btn")
            ) {
                Text("Cite", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { controller.runOnlineReceiptsSearch(claimQuery.ifBlank { state.bufferText.ifBlank { "Shannon entropy" } }) },
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (state.isSearchingOnline) "..." else "Web", fontSize = 11.sp)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (state.detectedClaims.isNotEmpty()) {
                item {
                    val claim = state.detectedClaims.first()
                    Text(
                        "Claim Type: ${claim.type.label} (${if (claim.verifiable) "Verifiable" else "Qualitative"})",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrismAmber
                    )
                }
            }
            items(state.receipts, key = { it.id }) { r ->
                val idx = state.receipts.indexOf(r) + 1
                Surface(
                    color = CharcoalKeyCap,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("[$idx] ${r.title}", style = MaterialTheme.typography.labelMedium, color = PrismCyan, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(r.stance.label, style = MaterialTheme.typography.labelSmall, color = PrismEmerald)
                        }
                        Text("\"${r.passage}\"", style = MaterialTheme.typography.bodySmall)
                        Text("${r.author} (${r.date}) · ${r.location}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { controller.commitTextDirect(" " + r.formatNumberedCitation(idx)) },
                                modifier = Modifier.height(32.dp)
                            ) { Text("Insert [$idx]", fontSize = 10.sp) }
                            OutlinedButton(
                                onClick = { controller.commitTextDirect("\n" + r.formatQuoteAttachment(idx)) },
                                modifier = Modifier.height(32.dp)
                            ) { Text("Insert Quote", fontSize = 10.sp) }
                        }
                    }
                }
            }
        }
    }
}
