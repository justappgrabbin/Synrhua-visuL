package com.example.ui.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PrismSettings
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalKeyAction
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismEmerald

@Composable
fun PrismKeyboardRoot(
    state: KeyboardSessionUiState,
    settings: PrismSettings,
    controller: KeyboardSessionController,
    onToggleIncognito: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alignedWidthModifier = when (settings.oneHandedMode) {
        "left", "right" -> Modifier.fillMaxWidth(0.86f)
        else -> Modifier.fillMaxWidth()
    }
    val boxAlignment = when (settings.oneHandedMode) {
        "left" -> Alignment.CenterStart
        "right" -> Alignment.CenterEnd
        else -> Alignment.Center
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CharcoalSurface)
            .padding(
                horizontal = if (settings.floatingMode) 12.dp else 0.dp,
                vertical = if (settings.floatingMode) 6.dp else 0.dp
            ),
        contentAlignment = boxAlignment
    ) {
        Column(
            modifier = alignedWidthModifier
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = if (settings.floatingMode) 14.dp else 0.dp, bottomEnd = if (settings.floatingMode) 14.dp else 0.dp))
                .background(CharcoalSurface)
                .border(1.dp, OutlineSubtle, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
        ) {
            // 1. Top Non-Intrusive Intelligence Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CharcoalElevated)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Proactive Neural Action Chip
                    state.watchedContext?.let { watched ->
                        if (settings.proactiveWatcherEnabled && !state.isPasswordField) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .clickable { controller.triggerProactiveAction() }
                                    .testTag("proactive_neural_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, null, tint = PrismCyan, modifier = Modifier.size(13.dp))
                                    Text(
                                        watched.proactiveAction.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrismCyan
                                    )
                                }
                            }
                        }
                    }

                    // Adaptive Word Prediction Chips
                    if (state.isPasswordField || settings.incognitoMode) {
                        Text(
                            if (state.isPasswordField) "Password protection active (Zero learning)" else "Incognito active",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrismAmber,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    } else {
                        state.suggestions.forEachIndexed { idx, sug ->
                            Surface(
                                color = if (idx == 0) CharcoalKeyAction else CharcoalSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable { controller.applySuggestion(sug) }
                                    .testTag("suggestion_chip_$idx")
                            ) {
                                Text(
                                    sug.word,
                                    fontSize = 13.sp,
                                    fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = { controller.undo() }, modifier = Modifier.size(34.dp).testTag("kb_undo")) {
                    Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.cd_undo), Modifier.size(17.dp))
                }
                IconButton(onClick = { controller.redo() }, modifier = Modifier.size(34.dp).testTag("kb_redo")) {
                    Icon(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.cd_redo), Modifier.size(17.dp))
                }
                IconButton(onClick = { controller.toggleClipboardDrawer() }, modifier = Modifier.size(34.dp).testTag("kb_clipboard")) {
                    Icon(Icons.Filled.ContentPaste, "Clipboard", tint = if (state.showClipboardDrawer) PrismCyan else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onToggleIncognito, modifier = Modifier.size(34.dp).testTag("kb_incognito")) {
                    Icon(
                        Icons.Filled.VisibilityOff,
                        stringResource(R.string.cd_toggle_incognito),
                        tint = if (settings.incognitoMode) PrismAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { controller.setMode(PrismMode.TALK); controller.toggleVoiceListening() },
                    modifier = Modifier.size(34.dp).testTag("kb_mic")
                ) {
                    Icon(
                        Icons.Filled.Mic,
                        stringResource(R.string.cd_voice_mic),
                        tint = if (state.isVoiceListening) PrismEmerald else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // 2. Echo Automata 11-Mode Switcher Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CharcoalSurface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrismMode.entries.forEach { mode ->
                    val selected = state.activeMode == mode
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primary else CharcoalElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else OutlineSubtle, RoundedCornerShape(10.dp))
                            .clickable { controller.setMode(mode) }
                            .testTag("mode_tab_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                if (state.activeMode != PrismMode.TYPE) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        color = CharcoalKeyAction,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable { controller.toggleMiniKeyboard() }
                    ) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Keyboard, null, Modifier.size(13.dp), tint = PrismCyan)
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.showMiniKeyboardInMode) "Hide Keys" else "Keys", fontSize = 10.sp, color = PrismCyan)
                        }
                    }
                }
            }

            // Optional brief status banner (reward updates, exports)
            if (state.statusBanner.isNotBlank()) {
                Text(
                    state.statusBanner,
                    fontSize = 10.sp,
                    color = PrismCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }

            // 3. Active Mode Workspace or Keys
            if (state.showClipboardDrawer) {
                ClipboardDrawerPanel(
                    items = state.clipboardHistory,
                    onInsert = { txt -> controller.commitTextDirect(txt); controller.toggleClipboardDrawer() },
                    onEvaluateAi = { txt ->
                        controller.onClipboardCopied(txt, state.activePackageName)
                        controller.toggleClipboardDrawer()
                        controller.setMode(PrismMode.HANDS)
                    },
                    onClose = { controller.toggleClipboardDrawer() }
                )
            } else {
                when (state.activeMode) {
                    PrismMode.TYPE -> KeyboardKeysGrid(
                        state = state,
                        showNumberRow = settings.showNumberRow,
                        keyHeightScale = settings.keyHeightScale,
                        hapticEnabled = settings.hapticEnabled,
                        onChar = controller::typeCharacter,
                        onBackspace = controller::backspace,
                        onEnter = controller::pressEnter,
                        onShift = controller::toggleShift,
                        onSymbolPage = controller::setSymbolPage,
                        onCursorMove = { delta -> controller.target.moveCursor(delta) },
                        onVoiceClick = { controller.setMode(PrismMode.TALK); controller.toggleVoiceListening() }
                    )
                    PrismMode.DRAW -> DrawCanvasWorkspace(state, controller)
                    PrismMode.PRISM -> PrismRephraseWorkspace(state, controller)
                    PrismMode.MATH -> MathWorkspace(state, controller)
                    PrismMode.ETYMO -> EtymoWorkspace(state, controller)
                    PrismMode.RECEIPTS -> ReceiptsWorkspace(state, controller)
                    PrismMode.DISCOVER -> DiscoverWorkspace(state, controller)
                    PrismMode.DEV -> DevWorkspace(state, controller)
                    PrismMode.TALK -> TalkWorkspace(state, controller)
                    PrismMode.AUTOMATA -> AutomataWorkspace(state, controller)
                    PrismMode.HANDS -> HandsWorkspace(state, controller)
                }

                if (state.activeMode != PrismMode.TYPE && state.showMiniKeyboardInMode) {
                    KeyboardKeysGrid(
                        state = state,
                        showNumberRow = false,
                        keyHeightScale = 0.85f,
                        hapticEnabled = settings.hapticEnabled,
                        onChar = controller::typeCharacter,
                        onBackspace = controller::backspace,
                        onEnter = controller::pressEnter,
                        onShift = controller::toggleShift,
                        onSymbolPage = controller::setSymbolPage,
                        onCursorMove = { delta -> controller.target.moveCursor(delta) },
                        onVoiceClick = { controller.setMode(PrismMode.TALK); controller.toggleVoiceListening() }
                    )
                }
            }
        }
    }
}
