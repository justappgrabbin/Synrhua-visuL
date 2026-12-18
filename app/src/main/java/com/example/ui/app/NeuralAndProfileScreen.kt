package com.example.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PrismAccentPreset
import com.example.ui.theme.PrismEmerald
import com.example.ui.theme.PrismRose
import com.example.ui.theme.PrismThemeTokens

@Composable
fun NeuralAndProfileScreen(
    viewModel: PrismHubViewModel,
    modifier: Modifier = Modifier
) {
    val palette = PrismThemeTokens.palette
    val settings by viewModel.settings.collectAsState()
    val words by viewModel.personalWords.collectAsState()
    val experiences by viewModel.neuralExperiences.collectAsState()
    val privacyRules by viewModel.privacyRules.collectAsState()
    val inducedRules by viewModel.inducedRules.collectAsState()
    val notice by viewModel.hubNotice.collectAsState()

    var speakerName by remember { mutableStateOf(settings.enrolledSpeakerName.ifBlank { "Primary Speaker" }) }
    var customPkg by remember { mutableStateOf("com.openai.chatgpt") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Neural Watcher, Language & Privacy", style = MaterialTheme.typography.titleLarge)
            if (notice.isNotBlank()) {
                Text(notice, style = MaterialTheme.typography.labelMedium, color = palette.secondary)
            }
        }

        // Experiential Neural Net Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.elevatedBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Experiential Neural Net (24->16->10 MLP)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Updates: ${viewModel.hub.neuralNet.updateCount} · Baseline Reward: ${"%+.2f".format(viewModel.hub.neuralNet.baselineReward)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondary
                            )
                        }
                        OutlinedButton(
                            onClick = viewModel::resetNeuralNetwork,
                            modifier = Modifier.height(40.dp).testTag("btn_reset_neural")
                        ) { Text("Reset NN", fontSize = 11.sp) }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Proactive Context-Aware Watcher (IME + Clipboard)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.proactiveWatcherEnabled,
                            onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(proactiveWatcherEnabled = enabled) } },
                            modifier = Modifier.testTag("switch_proactive_watcher")
                        )
                    }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-sharpen AI prompts after a pause", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall)
                    Switch(checked = settings.autoSharpen, enabled = settings.proactiveWatcherEnabled,
                        onCheckedChange = { value -> viewModel.updateSettings { it.copy(autoSharpen = value) } })
                }
                    Text(
                        "Creator-Program compliant: inspects active IME field & copied AI responses without background Accessibility screen scraping.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Theme, Ergonomics & Keyboard Customization
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.elevatedBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("5 Keyboard & Hub Themes", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrismAccentPreset.entries.forEach { preset ->
                            val selected = PrismAccentPreset.fromId(settings.accentPresetId) == preset
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) preset.palette.primaryContainer else MaterialTheme.colorScheme.surface)
                                    .border(1.5.dp, if (selected) preset.primary else palette.outline, RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.updateSettings {
                                            it.copy(
                                                accentPresetId = preset.id,
                                                darkTheme = !preset.palette.isLight
                                            )
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("hub_theme_${preset.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(preset.primary).border(1.dp, preset.secondary, CircleShape))
                                Column {
                                    Text(preset.label, fontSize = 11.sp)
                                    Text(preset.subtitle, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dark Surface Mode", style = MaterialTheme.typography.bodySmall)
                        Switch(settings.darkTheme, { d -> viewModel.updateSettings { it.copy(darkTheme = d) } })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Show Number Row", style = MaterialTheme.typography.bodySmall)
                        Switch(settings.showNumberRow, { n -> viewModel.updateSettings { it.copy(showNumberRow = n) } })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Floating Frame Mode", style = MaterialTheme.typography.bodySmall)
                        Switch(settings.floatingMode, { f -> viewModel.updateSettings { it.copy(floatingMode = f) } })
                    }
                    Text("Key Height Scale: ${"%.2f".format(settings.keyHeightScale)}x", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = settings.keyHeightScale,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(keyHeightScale = v) } },
                        valueRange = 0.8f..1.25f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("none" to "Full Width", "left" to "Left Hand", "right" to "Right Hand").forEach { (id, label) ->
                            Surface(
                                color = if (settings.oneHandedMode == id) MaterialTheme.colorScheme.primary else palette.keyCapBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { viewModel.updateSettings { it.copy(oneHandedMode = id) } }
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    color = if (settings.oneHandedMode == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Privacy & Network Consent
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.elevatedBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy, Permissions & Per-App Controls", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Incognito Mode (Pause all learning)", style = MaterialTheme.typography.bodySmall)
                        Switch(settings.incognitoMode, { i -> viewModel.updateSettings { it.copy(incognitoMode = i) } })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Allow Online Receipts Search (Wikipedia/Crossref)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(settings.networkResearchEnabled, { r -> viewModel.updateSettings { it.copy(networkResearchEnabled = r) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(customPkg, { customPkg = it }, singleLine = true, label = { Text("App Package") }, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { viewModel.setPrivacyRule(customPkg, learningAllowed = false, watcherAllowed = false, networkAllowed = false) }) {
                            Text("Lock", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { viewModel.setPrivacyRule(customPkg, learningAllowed = true, watcherAllowed = true, networkAllowed = true) }) {
                            Text("Allow", fontSize = 11.sp)
                        }
                    }
                    privacyRules.forEach { rule ->
                        Text(
                            "• ${rule.packageName}: learn=${rule.learningEnabled}, watch=${rule.watcherEnabled}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondary
                        )
                    }
                    Button(
                        onClick = viewModel::clearAllPersonalData,
                        colors = ButtonDefaults.buttonColors(containerColor = PrismRose),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("btn_wipe_personal_data")
                    ) {
                        Text("Erase Learned Words, Neural Log & Unpinned Clips", fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }

        // Speaker Voice Enrollment + AUTOLING Rule Lab
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.elevatedBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Speaker Voice Profile & AUTOLING Induction", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(speakerName, { speakerName = it }, singleLine = true, label = { Text("Enrolled Speaker") }, modifier = Modifier.weight(1f))
                        Button(onClick = { viewModel.enrollVoiceProfile(speakerName) }) { Text("Enroll") }
                    }
                    Text(
                        "Current pitch centroid: ${settings.enrolledSpeakerPitchHz.toInt()} Hz (${settings.enrolledSpeakerName.ifBlank { "Unenrolled" }})",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Induced AUTOLING Rules: ${inducedRules.size}", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { viewModel.induceSampleMorphRule("walk", "talk", "walked", "talked") }) {
                            Text("Induce Morph Rule", fontSize = 11.sp)
                        }
                    }
                    Text(
                        "Klein Runtime Ledger Evaluations: ${viewModel.hub.kleinRuntime.ledger().size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrismEmerald
                    )
                }
            }
        }

        // Recent Neural Reward History
        item {
            Text("Recent Neural Experiences (${experiences.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(experiences.take(10), key = { it.id }) { exp ->
            Surface(color = palette.keyCapBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${exp.chosenAction} (${exp.packageName})", style = MaterialTheme.typography.labelMedium, color = palette.secondary)
                        Text(exp.reason, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "%+.2f".format(exp.reward),
                        color = if (exp.reward >= 0) PrismEmerald else PrismRose,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Personal Learned Words
        item {
            Text("Learned Vocabulary (${words.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(words.take(25), key = { it.word }) { w ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.keyCapBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${w.word} (freq ${w.frequency})", style = MaterialTheme.typography.bodySmall)
                IconButton(onClick = { viewModel.deletePersonalWord(w.word) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Delete, "Delete word", Modifier.size(16.dp))
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
