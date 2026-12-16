package com.example.ui.app

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.ime.KeyboardSessionController
import com.example.ui.ime.KeyboardTargetAdapter
import com.example.ui.ime.PrismKeyboardRoot
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalKeyCap
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismEmerald

@Composable
fun SandboxKeyboardScreen(
    viewModel: PrismHubViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imeStatus by viewModel.imeStatus.collectAsState()
    val settings by viewModel.settings.collectAsState()

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    var sandboxText by remember { mutableStateOf("") }
    var cursorPos by remember { mutableIntStateOf(0) }
    var insertedRichPreview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var simulatedPackage by remember { mutableStateOf("com.openai.chatgpt") }

    val adapter = remember {
        object : KeyboardTargetAdapter {
            override fun getTextBeforeCursor(maxChars: Int): String = sandboxText.takeLast(maxChars)
            override fun commitText(text: String) {
                sandboxText += text
                cursorPos = sandboxText.length
            }
            override fun replaceAllBuffer(newText: String) {
                sandboxText = newText
                cursorPos = newText.length
            }
            override fun deleteCharsBeforeCursor(count: Int) {
                sandboxText = sandboxText.dropLast(count.coerceAtMost(sandboxText.length))
                cursorPos = sandboxText.length
            }
            override fun moveCursor(delta: Int) {
                cursorPos = (cursorPos + delta).coerceIn(0, sandboxText.length)
            }
            override fun sendEnterAction() {
                sandboxText += "\n"
                cursorPos = sandboxText.length
            }
            override fun commitRichImage(uri: Uri, mimeType: String, description: String): Boolean {
                val bmp = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                }.getOrNull()
                if (bmp != null) {
                    insertedRichPreview = bmp
                    return true
                }
                return false
            }
        }
    }

    val controller = remember(viewModel.hub) {
        KeyboardSessionController(context, viewModel.hub, adapter).apply {
            onInputSessionStarted(simulatedPackage, false, sandboxText)
        }
    }
    val kbState by controller.state.collectAsState()

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            controller.toggleVoiceListening()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // IME Activation Banner Card
        Card(
            colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (imeStatus.isSelectedAsDefault) Icons.Filled.CheckCircle else Icons.Filled.Keyboard,
                        contentDescription = null,
                        tint = if (imeStatus.isSelectedAsDefault) PrismEmerald else PrismCyan
                    )
                    Column(Modifier.weight(1f)) {
                        Text("System-Wide Android Keyboard", style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                imeStatus.isSelectedAsDefault -> "Prism Keys is active as your default IME across apps."
                                imeStatus.isEnabledInSystem -> "Enabled in Android Settings. Switch active keyboard now."
                                else -> "Enable Prism Keys in Android Keyboard Settings, then select it."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::openInputMethodSettings,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_enable_ime")
                    ) {
                        Text("1. Enable IME", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = viewModel::showInputMethodPicker,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_pick_ime")
                    ) {
                        Text("2. Select IME", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier.height(48.dp).testTag("btn_grant_mic")
                    ) {
                        Icon(Icons.Filled.Mic, "Grant microphone", Modifier.size(18.dp))
                    }
                }
            }
        }

        // Simulated App Context Switcher (ChatGPT, Claude, Browser, IDE) + Auto-Reward Test
        Card(
            colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Psychology, null, tint = PrismCyan, modifier = Modifier.size(18.dp))
                    Text("Live Sandbox & Context-Aware Watcher", style = MaterialTheme.typography.titleSmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "com.openai.chatgpt" to "ChatGPT",
                        "com.anthropic.claude" to "Claude",
                        "com.google.android.apps.bard" to "Gemini App",
                        "com.termux" to "Code / Termux",
                        "org.mozilla.firefox" to "Browser"
                    ).forEach { (pkg, title) ->
                        val active = simulatedPackage == pkg
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else CharcoalKeyCap,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clickable {
                                    simulatedPackage = pkg
                                    controller.onInputSessionStarted(pkg, false, sandboxText)
                                }
                                .testTag("sim_pkg_$title")
                        ) {
                            Text(
                                title,
                                fontSize = 11.sp,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = sandboxText,
                    onValueChange = {
                        sandboxText = it
                        controller.onBufferChanged(it)
                    },
                    label = { Text("Active Sandbox Target ($simulatedPackage)") },
                    placeholder = { Text("Type text, math (d/dx(x^3)), claims, code, or /solve ...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("sandbox_editor_input")
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val sampleAi = "Here is the explanation: Claude Shannon proved in 1948 that H = -sum p log2 p bounds lossless compression."
                            controller.onClipboardCopied(sampleAi, simulatedPackage)
                        },
                        modifier = Modifier.weight(1f).height(44.dp).testTag("btn_sim_chatgpt_copy")
                    ) {
                        Text("Simulate AI Copy -> Auto-Reward", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            sandboxText = ""
                            insertedRichPreview = null
                            controller.onBufferChanged("")
                        },
                        modifier = Modifier.height(44.dp).testTag("btn_clear_sandbox")
                    ) {
                        Text("Clear", fontSize = 11.sp)
                    }
                }

                if (insertedRichPreview != null) {
                    Text("Committed Rich Content from DRAW Engine:", style = MaterialTheme.typography.labelSmall, color = PrismEmerald)
                    Image(
                        bitmap = insertedRichPreview!!.asImageBitmap(),
                        contentDescription = "Committed visual",
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    )
                }
            }
        }

        // Full Live Interactive Prism Keys Keyboard Widget
        PrismKeyboardRoot(
            state = kbState,
            settings = settings,
            controller = controller,
            onToggleIncognito = {
                viewModel.updateSettings { it.copy(incognitoMode = !it.incognitoMode) }
            },
            modifier = Modifier.testTag("sandbox_keyboard_root")
        )
        Spacer(Modifier.height(12.dp))
    }
}
