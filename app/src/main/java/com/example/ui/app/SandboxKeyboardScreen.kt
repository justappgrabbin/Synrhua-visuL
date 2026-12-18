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
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismEmerald
import com.example.ui.theme.PrismThemeTokens

@Composable
fun SandboxKeyboardScreen(
    viewModel: PrismHubViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imeStatus by viewModel.imeStatus.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val palette = PrismThemeTokens.palette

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
    var showEmbeddedPreview by remember(imeStatus.isSelectedAsDefault) {
        mutableStateOf(!imeStatus.isSelectedAsDefault)
    }
    val hubNotice by viewModel.hubNotice.collectAsState()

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
    DisposableEffect(controller) { onDispose { controller.dispose() } }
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
            colors = CardDefaults.cardColors(containerColor = palette.elevatedBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, palette.outline, RoundedCornerShape(16.dp))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (imeStatus.isSelectedAsDefault) Icons.Filled.CheckCircle else Icons.Filled.Keyboard,
                        contentDescription = null,
                        tint = if (imeStatus.isSelectedAsDefault) PrismEmerald else palette.secondary
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Set Prism Keys as Android Keyboard", style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                imeStatus.isSelectedAsDefault ->
                                    "Active! Tap the text field below (or switch to Chrome, Messages, or ChatGPT) to pop up the real bottom keyboard."
                                imeStatus.isEnabledInSystem ->
                                    "Enabled in Settings. Now tap '2. Select IME' below and pick Prism Keys Smart Keyboard."
                                else ->
                                    "Tap '1. Enable IME', then flip the toggle SWITCH on the right (tapping the keyboard name opens this Companion App)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (imeStatus.isEnabledInSystem) MaterialTheme.colorScheme.primaryContainer else palette.keyCapBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (imeStatus.isEnabledInSystem) "1. Enabled ✓" else "1. Not Enabled",
                            fontSize = 11.sp,
                            color = if (imeStatus.isEnabledInSystem) PrismEmerald else PrismAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        color = if (imeStatus.isSelectedAsDefault) MaterialTheme.colorScheme.primaryContainer else palette.keyCapBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (imeStatus.isSelectedAsDefault) "2. Active IME ✓" else "2. Not Selected",
                            fontSize = 11.sp,
                            color = if (imeStatus.isSelectedAsDefault) PrismEmerald else PrismAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                if (hubNotice.isNotBlank()) {
                    Text(
                        hubNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                }
            }
        }

        // Simulated App Context Switcher (ChatGPT, Claude, Browser, IDE) + Auto-Reward Test
        Card(
            colors = CardDefaults.cardColors(containerColor = palette.elevatedBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, palette.outline, RoundedCornerShape(16.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Psychology, null, tint = palette.secondary, modifier = Modifier.size(18.dp))
                    Text("Test Keyboard & Context-Aware Watcher", style = MaterialTheme.typography.titleSmall)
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
                            color = if (active) MaterialTheme.colorScheme.primary else palette.keyCapBg,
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
                    label = {
                        Text(
                            if (imeStatus.isSelectedAsDefault) "Tap here to open system Prism Keys"
                            else "Sandbox Editor ($simulatedPackage)"
                        )
                    },
                    placeholder = { Text("Tap to summon your active Android keyboard, or type math, claims, code, /solve ...") },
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
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_sim_chatgpt_copy")
                    ) {
                        Text("Simulate AI Copy -> Auto-Reward", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { showEmbeddedPreview = !showEmbeddedPreview },
                        modifier = Modifier.height(48.dp).testTag("btn_toggle_preview")
                    ) {
                        Text(if (showEmbeddedPreview) "Hide Preview" else "Preview", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            sandboxText = ""
                            insertedRichPreview = null
                            controller.onBufferChanged("")
                        },
                        modifier = Modifier.height(48.dp).testTag("btn_clear_sandbox")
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

        if (showEmbeddedPreview) {
            Text(
                "In-App Keyboard Preview (outside apps show the real bottom-docked system IME once Step 1 & 2 are complete):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PrismKeyboardRoot(
                state = kbState,
                settings = settings,
                controller = controller,
                onToggleIncognito = {
                    viewModel.updateSettings { it.copy(incognitoMode = !it.incognitoMode) }
                },
                modifier = Modifier.testTag("sandbox_keyboard_root")
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
