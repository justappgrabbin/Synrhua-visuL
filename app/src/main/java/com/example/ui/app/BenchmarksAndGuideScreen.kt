package com.example.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engines.automation.MacroStepKind
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalKeyCap
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismEmerald
import com.example.ui.theme.PrismRose

@Composable
fun BenchmarksAndGuideScreen(
    viewModel: PrismHubViewModel,
    modifier: Modifier = Modifier
) {
    val macros by viewModel.macros.collectAsState()
    val macroLogs by viewModel.macroLogs.collectAsState()
    val benchmarks by viewModel.benchmarks.collectAsState()
    val provenance by viewModel.provenanceResults.collectAsState()
    val notice by viewModel.hubNotice.collectAsState()

    var macroName by remember { mutableStateOf("") }
    var macroTrigger by remember { mutableStateOf("/upper") }
    var macroVoice by remember { mutableStateOf("uppercase text") }
    var macroKind by remember { mutableStateOf(MacroStepKind.UPPERCASE) }
    var macroParam by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Macros, Benchmarks & Provenance", style = MaterialTheme.typography.titleLarge)
            if (notice.isNotBlank()) {
                Text(notice, style = MaterialTheme.typography.labelMedium, color = PrismCyan)
            }
        }

        // Visual Macro Builder Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create AUTOMATA Macro (${macros.size} active)", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(macroName, { macroName = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(macroTrigger, { macroTrigger = it }, singleLine = true, label = { Text("/trigger") }, modifier = Modifier.weight(0.7f))
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MacroStepKind.entries.forEach { k ->
                            Surface(
                                color = if (macroKind == k) MaterialTheme.colorScheme.primary else CharcoalKeyCap,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { macroKind = k }
                            ) {
                                Text(
                                    k.name,
                                    fontSize = 10.sp,
                                    color = if (macroKind == k) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(macroParam, { macroParam = it }, singleLine = true, label = { Text("Step Param (optional)") }, modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                viewModel.createMacro(macroName.ifBlank { "Custom ${macroKind.name}" }, macroTrigger, macroVoice, macroKind, macroParam)
                                macroName = ""
                            },
                            modifier = Modifier.height(48.dp).testTag("btn_save_macro")
                        ) { Text("Save") }
                    }
                    if (macroLogs.isNotEmpty()) {
                        Text("Recent run: ${macroLogs.first().macroName} -> ${macroLogs.first().outputPreview}", style = MaterialTheme.typography.labelSmall, color = PrismEmerald)
                    }
                }
            }
        }

        // Self-Benchmark Suite Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Live Engine Benchmark Suite", style = MaterialTheme.typography.titleSmall)
                        Button(
                            onClick = viewModel::runBenchmarks,
                            modifier = Modifier.height(42.dp).testTag("btn_run_benchmarks")
                        ) { Text("Run Benchmarks", fontSize = 12.sp) }
                    }
                    benchmarks.forEach { b ->
                        Surface(color = CharcoalKeyCap, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(b.suiteName, style = MaterialTheme.typography.labelMedium, color = PrismCyan)
                                    Text(
                                        "${if (b.passed) "PASS" else "FAIL"} · ${"%.1f".format(b.latencyMs)} ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (b.passed) PrismEmerald else PrismRose
                                    )
                                }
                                Text("${b.metricLabel} — ${b.details}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Provenance Audit Card
        item {
            val verifiedCount = provenance.count { it.verified }
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Upstream Repository Provenance", style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(onClick = viewModel::loadProvenanceAudit, modifier = Modifier.height(36.dp)) {
                            Text("$verifiedCount/${provenance.size} SHA-256 OK", fontSize = 10.sp)
                        }
                    }
                    Text(
                        "Preserved sources & verified ports for SynthAi, Generative-address-system (AUTOLING, DISEMINER, ComputationalGrammarCoder, LanguageContactModel), and Simlish (KleinContextRuntime, FoundryParser, MorphEvolutionEngine, MorphicExpressionEngine).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    provenance.take(6).forEach { p ->
                        Text(
                            "${if (p.verified) "[OK]" else "[!]"} ${p.entry.assetPath} (${p.entry.commitSha.take(8)}..)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (p.verified) PrismEmerald else PrismAmber
                        )
                    }
                }
            }
        }

        // User Guide & Honest Android Limitations Disclosure
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Echo Automata 11 Modes & Android Capabilities", style = MaterialTheme.typography.titleSmall)
                    val guideItems = listOf(
                        "TYPE: Trie + Bigram + Damerau-Levenshtein fuzzy repair, Spacebar cursor drag, Undo/Redo, Clipboard drawer.",
                        "DRAW: Native procedural visuals (fractals, plots, graphs, 3D cubes, freehand symmetry, animations) -> PNG, GIF89a, SVG, OBJ, JSON & direct IME rich insertion.",
                        "PRISM: 13-style rephrasing (Concise, Academic, Sassy, Bullet, etc.) + Clarity passive/jargon/readability diagnostics.",
                        "MATH: Symbolic AST parser, differentiation, quadratic solver, definite integrals, unit conversions, identities, and live plot preview.",
                        "ETYMO: Multi-system root decomposition (Greek/Latin/Arabic/Chinese/Sanskrit) + false-cognate audit + Etymology tree export.",
                        "RECEIPTS: Claim type classifier + local BM25 evidence retrieval + optional Wikipedia/Crossref research.",
                        "DISCOVER: Sequence law detector, autocorrelation, Needleman-Wunsch alignment, Bonferroni coincidence guard, 9-step cross-domain protocol.",
                        "DEV: Syntax highlighting, static checks, math-to-code, and isolated local Mozilla Rhino JS execution.",
                        "TALK: On-device Android SpeechRecognizer + pitch-cluster speaker separation + Dialogue/Notes/Plain formatting.",
                        "AUTOMATA & HANDS: Multi-step /slash macros + Creator-Program-compliant IME & Clipboard AI Watcher feeding the 24->16->10 Experiential Neural Net."
                    )
                    guideItems.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Honest Platform Disclosure: Background Accessibility screen scraping (BIND_ACCESSIBILITY_SERVICE) and Notification listeners are omitted to comply with Google Play Creator Program rules. Context watching operates transparently through the active IME EditorInfo + Clipboard buffer.",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrismAmber
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
