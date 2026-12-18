package com.example.ui.ime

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
import androidx.compose.ui.platform.testTag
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
fun DiscoverWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    var seqInput by remember { mutableStateOf("1, 1, 2, 3, 5, 8, 13") }
    var elemA by remember { mutableStateOf("Fibonacci") }
    var elemB by remember { mutableStateOf("Phyllotaxis") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = seqInput,
                onValueChange = { seqInput = it },
                singleLine = true,
                placeholder = { Text("Sequence or structure...", fontSize = 11.sp) },
                modifier = Modifier.weight(1f).height(46.dp).testTag("discover_seq_input")
            )
            Button(
                onClick = { controller.analyzePatterns(seqInput) },
                modifier = Modifier.height(46.dp).testTag("discover_scan_btn")
            ) { Text("Scan", fontSize = 11.sp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(elemA, { elemA = it }, singleLine = true, modifier = Modifier.weight(1f).height(44.dp))
            OutlinedTextField(elemB, { elemB = it }, singleLine = true, modifier = Modifier.weight(1f).height(44.dp))
            OutlinedButton(
                onClick = { controller.runCrossDomainCompare(elemA, "Math", elemB, "Biology") },
                modifier = Modifier.height(44.dp)
            ) { Text("Link", fontSize = 11.sp) }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.detectedPatterns) { pat ->
                Surface(color = CharcoalKeyCap, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(8.dp)) {
                        Text("${pat.title} (${pat.evidentiaryStatus})", style = MaterialTheme.typography.labelMedium, color = PrismCyan)
                        Text(pat.structureSummary, style = MaterialTheme.typography.bodySmall)
                        Text(pat.statisticalNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            state.crossDomainDiscovery?.let { d ->
                item {
                    Surface(
                        color = CharcoalKeyCap,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, PrismEmerald, RoundedCornerShape(10.dp))
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Text("9-Step Cross-Domain: ${d.elementA} <-> ${d.elementB}", style = MaterialTheme.typography.labelMedium, color = PrismEmerald)
                            Text(d.correspondence, style = MaterialTheme.typography.bodySmall)
                            Text("Test: ${d.empiricalTestResult}", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                            OutlinedButton(
                                onClick = {
                                    controller.generateVisualFromPrompt("knowledge graph")
                                    controller.setMode(PrismMode.DRAW)
                                },
                                modifier = Modifier.height(34.dp)
                            ) { Text("Visualize Graph in DRAW", fontSize = 10.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DevWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = state.devCode,
            onValueChange = controller::updateDevCode,
            maxLines = 4,
            placeholder = { Text("Enter JS / Kotlin / Python / JSON...", fontSize = 11.sp) },
            modifier = Modifier.fillMaxWidth().height(92.dp).testTag("dev_code_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { controller.executeDevJs(state.devCode) },
                modifier = Modifier.height(38.dp).testTag("dev_run_js_btn")
            ) { Text("Run Local JS", fontSize = 11.sp) }
            OutlinedButton(
                onClick = { controller.analyzeDevCode(state.devCode) },
                modifier = Modifier.height(38.dp)
            ) { Text("Static Audit", fontSize = 11.sp) }
            OutlinedButton(
                onClick = {
                    val output = state.devExecResult?.returnValue?.ifBlank { state.devExecResult.stdout.joinToString("\n") } ?: state.devCode
                    controller.commitTextDirect(output)
                },
                modifier = Modifier.height(38.dp)
            ) { Text("Insert Output", fontSize = 11.sp) }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.devStaticReport?.let { rep ->
                item {
                    Surface(color = CharcoalKeyCap, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                "Detected: ${rep.language} · ${if (rep.valid) "Valid" else "Issues"} · ${rep.detectedAlgorithms.joinToString()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrismCyan
                            )
                            val highlighted = remember(state.devCode) { controller.hub.devModeEngine.highlightSyntax(state.devCode) }
                            Text(highlighted, style = MaterialTheme.typography.bodySmall)
                            if (rep.issues.isNotEmpty()) {
                                Text("Issues: ${rep.issues.joinToString("; ")}", style = MaterialTheme.typography.labelSmall, color = PrismAmber)
                            }
                        }
                    }
                }
            }
            state.devExecResult?.let { exec ->
                item {
                    Surface(
                        color = CharcoalKeyCap,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, if (exec.ok) PrismEmerald else PrismRose, RoundedCornerShape(8.dp))
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                if (exec.ok) "Rhino Sandbox OK (${exec.durationMs} ms)" else "Execution Error",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (exec.ok) PrismEmerald else PrismRose
                            )
                            if (exec.stdout.isNotEmpty()) Text("stdout: ${exec.stdout.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall)
                            if (exec.returnValue.isNotBlank()) Text("return: ${exec.returnValue}", style = MaterialTheme.typography.bodySmall, color = PrismCyan)
                            exec.error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = PrismRose) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TalkWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .background(CharcoalElevated)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("TALK · Offline Speaker-Aware Dictation", style = MaterialTheme.typography.titleSmall)
            Button(
                onClick = { controller.toggleVoiceListening() },
                modifier = Modifier.height(42.dp).testTag("talk_mic_toggle")
            ) {
                Text(if (state.isVoiceListening) "Stop Mic" else "Start Mic", fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("dialogue", "notes", "plain").forEach { fmt ->
                Surface(
                    color = if (state.voiceFormat == fmt) MaterialTheme.colorScheme.primary else CharcoalKeyCap,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { controller.setVoiceFormat(fmt) }
                ) {
                    Text(
                        fmt.uppercase(),
                        fontSize = 10.sp,
                        color = if (state.voiceFormat == fmt) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        if (state.voicePartial.isNotBlank()) {
            Text("Live: ${state.voicePartial}", style = MaterialTheme.typography.bodySmall, color = PrismCyan)
        }
        val formatted = controller.hub.voiceEngine.formatTranscript(state.voiceSegments, state.voiceFormat)
        Surface(color = CharcoalKeyCap, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.padding(8.dp)) {
                Text(
                    formatted.ifBlank { "Tap Start Mic and speak. Supports spoken punctuation ('comma', 'period') and voice commands ('switch to math', 'switch to draw')." },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun AutomataWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("AUTOMATA · Macros & Triggers (also type /solve, /pro, /pat, /js)", style = MaterialTheme.typography.titleSmall)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.macros, key = { it.id }) { macro ->
                Surface(
                    color = CharcoalKeyCap,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("${macro.name} (${macro.triggerAbbrev})", style = MaterialTheme.typography.labelMedium, color = PrismCyan)
                            Text("Voice: \"${macro.voiceTrigger}\"", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { controller.runMacro(macro) },
                            modifier = Modifier.height(38.dp).testTag("run_macro_${macro.id}")
                        ) { Text("Run", fontSize = 11.sp) }
                    }
                }
            }
            state.lastMacroOutcome?.let { out ->
                item {
                    Text("Last Output: ${out.outputText}", style = MaterialTheme.typography.labelSmall, color = PrismEmerald)
                }
            }
        }
    }
}

@Composable
fun HandsWorkspace(
    state: KeyboardSessionUiState,
    controller: KeyboardSessionController
) {
    var screen by remember(state.activePackageName, state.isPasswordField) { mutableStateOf(false) }
    if (screen) {
        HandsScreen(state, controller) { screen = false }
        return
    }
    var pasteEvalInput by remember { mutableStateOf("") }
    val w = state.watchedContext

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(CharcoalElevated)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("HANDS · ${state.neuralUpdateCount} updates", Modifier.weight(1f))
            OutlinedButton(onClick = { screen = true }, modifier = Modifier.testTag("hands_screen")) {
                Text("Screen controls")
            }
        }
        Surface(
            color = CharcoalKeyCap,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
        ) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Target: ${w?.appCategory?.label ?: "Local"} (${state.activePackageName})",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrismCyan
                )
                Text(
                    "Proactive Choice: ${w?.proactiveAction?.label ?: "Complete Phrase"} (${"%.0f".format((w?.proactiveConfidence ?: 0.0) * 100)}%)",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Baseline Reward: ${"%+.2f".format(state.neuralBaselineReward)} · ${w?.lastRewardReason ?: "Observing active IME + clipboard"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Direct AI Response Evaluator (paste or auto-picked from clipboard)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = pasteEvalInput,
                onValueChange = { pasteEvalInput = it },
                singleLine = true,
                placeholder = { Text("Paste ChatGPT/Claude response to auto-reward...", fontSize = 11.sp) },
                modifier = Modifier.weight(1f).height(46.dp).testTag("watcher_eval_input")
            )
            Button(
                onClick = {
                    val txt = pasteEvalInput.ifBlank { state.copiedClipboardLatest }
                    if (txt.isNotBlank()) controller.onClipboardCopied(txt, state.activePackageName)
                },
                modifier = Modifier.height(46.dp).testTag("watcher_eval_btn")
            ) { Text("Reward", fontSize = 11.sp) }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { controller.sendNeuralReward(+1.0) },
                modifier = Modifier.weight(1f).height(40.dp).testTag("neural_reward_plus")
            ) { Text("Reinforce (+1)", fontSize = 11.sp) }
            OutlinedButton(
                onClick = { controller.sendNeuralReward(-0.8) },
                modifier = Modifier.weight(1f).height(40.dp).testTag("neural_reward_minus")
            ) { Text("Penalize (-0.8)", fontSize = 11.sp) }
        }
    }
}
