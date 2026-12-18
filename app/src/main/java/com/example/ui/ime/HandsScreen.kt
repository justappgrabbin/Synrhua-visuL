package com.example.ui.ime

import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityNodeInfo as Node
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
internal fun HandsScreen(state: KeyboardSessionUiState, controller: KeyboardSessionController, close: () -> Unit) {
    val context = LocalContext.current
    val ime = context as? PrismKeysImeService
    val pkg = state.activePackageName
    val prefs by controller.hub.settings.collectAsState()
    val rules by remember(controller) { controller.hub.dao.observePrivacyRules() }
        .collectAsState(initial = null)
    val allowed = rules != null && rules?.none { it.packageName == pkg && !it.watcherEnabled } == true &&
        !state.isPasswordField && !prefs.incognitoMode && prefs.proactiveWatcherEnabled
    val session = ime?.handsSession?.value
    var rows by remember(pkg, allowed, session) { mutableStateOf(emptyList<SynthiaAccessibilityService.Item>()) }
    var message by remember(pkg, allowed, session) { mutableStateOf("Scan visible labels and controls in $pkg") }

    fun service(): SynthiaAccessibilityService? {
        if (!allowed || ime == null || !ime.canUseHands(pkg, session)) return null
        return SynthiaAccessibilityService.getInstance()
    }
    fun act(command: (SynthiaAccessibilityService) -> Boolean) {
        val ok = runCatching { service()?.let(command) == true }.getOrDefault(false)
        rows = emptyList()
        message = if (ok) "Action accepted. Scan again to check the result." else "Target unavailable or changed. Scan again."
    }

    Column(Modifier.fillMaxWidth().height(290.dp).padding(6.dp)) {
        Row {
            TextButton(onClick = close) { Text("Close") }
            TextButton(enabled = allowed && ime != null, modifier = Modifier.testTag("hands_scan"), onClick = {
                val source = service()
                rows = runCatching { source?.screenSnapshot(pkg).orEmpty() }.getOrDefault(emptyList())
                message = when {
                    source == null -> "Check Accessibility and return to an active text field."
                    rows.isEmpty() -> "No accessible controls or labels in this window."
                    else -> "$pkg · Choose a control to activate it."
                }
            }) { Text("Scan") }
            TextButton(onClick = {
                rows = emptyList()
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure { message = "Open Android Accessibility settings and select Prism Keys Hands." }
            }) { Text("Accessibility") }
        }
        Text(when {
            ime == null -> "Use Prism Keys in another app to scan. The sandbox cannot control apps."
            !allowed -> "Screen controls paused by privacy or Watcher settings."
            else -> message
        }, style = MaterialTheme.typography.bodySmall)
        LazyColumn(Modifier.weight(1f)) {
            if (rows.isNotEmpty()) {
                val window = rows.first().windowId
                item { OutlinedButton(onClick = { act { it.back(pkg, window) } }) { Text("Android Back") } }
            }
            items(rows) { row ->
                if (row.click) {
                    OutlinedButton(onClick = { act { it.act(pkg, row, Node.ACTION_CLICK) } }) { Text(row.label) }
                } else Text(row.label, Modifier.padding(vertical = 4.dp))
                if (row.scroll) Row {
                    TextButton(onClick = { act { it.act(pkg, row, Node.ACTION_SCROLL_BACKWARD) } }) { Text("Scroll up") }
                    TextButton(onClick = { act { it.act(pkg, row, Node.ACTION_SCROLL_FORWARD) } }) { Text("Scroll down") }
                }
            }
        }
    }
}
