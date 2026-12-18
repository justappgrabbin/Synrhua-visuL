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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tune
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
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismEmerald
import com.example.ui.theme.PrismThemeTokens

@Composable
fun PrismKeyboardRoot(
    state: KeyboardSessionUiState,
    settings: PrismSettings,
    controller: KeyboardSessionController,
    onToggleIncognito: () -> Unit,
    modifier: Modifier = Modifier,
    onSwitchIme: (() -> Unit)? = null
) {
    val palette = PrismThemeTokens.palette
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
            .background(palette.surfaceBg)
            .padding(
                horizontal = if (settings.floatingMode) 12.dp else 0.dp,
                vertical = if (settings.floatingMode) 6.dp else 0.dp
            ),
        contentAlignment = boxAlignment
    ) {
        Column(
            modifier = alignedWidthModifier
                .clip(
                    RoundedCornerShape(
                        topStart = 14.dp,
                        topEnd = 14.dp,
                        bottomStart = if (settings.floatingMode) 14.dp else 0.dp,
                        bottomEnd = if (settings.floatingMode) 14.dp else 0.dp
                    )
                )
                .background(palette.surfaceBg)
                .border(1.dp, palette.outline, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
        ) {
            // 1. Top Non-Intrusive Intelligence & Suggestion Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.elevatedBg)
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
                    if (state.activeMode != PrismMode.TYPE) {
                    // Proactive Neural Action Chip
                    state.watchedContext?.let { watched ->
                        if (settings.proactiveWatcherEnabled && !state.isPasswordField) {
                            Surface(
                                color = palette.primaryContainer,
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
                                    Icon(Icons.Filled.AutoAwesome, null, tint = palette.secondary, modifier = Modifier.size(13.dp))
                                    Text(
                                        watched.proactiveAction.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.secondary
                                    )
                                }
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
                                color = if (idx == 0) palette.keyActionBg else palette.keyCapBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable { controller.applySuggestion(sug) }
                                    .testTag("suggestion_chip_$idx")
                            ) {
                                Text(
                                    sug.word,
                                    fontSize = 13.sp,
                                    fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (state.activeMode == PrismMode.TYPE && !state.isPasswordField) {
                    IconButton(onClick = { controller.setMode(PrismMode.TOOLS) },
                        modifier = Modifier.testTag("mode_tab_tools")) {
                        Icon(Icons.Filled.Apps, "Open tools", tint = palette.secondary)
                    }
                }
                if (!state.isPasswordField) {
                IconButton(onClick = { controller.undo() }, modifier = Modifier.size(34.dp).testTag("kb_undo")) {
                    Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.cd_undo), tint = palette.textPrimary, modifier = Modifier.size(17.dp))
                }
                if (state.activeMode == PrismMode.TOOLS) {
                IconButton(onClick = { controller.redo() }, modifier = Modifier.size(34.dp).testTag("kb_redo")) {
                    Icon(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.cd_redo), tint = palette.textPrimary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = { controller.toggleClipboardDrawer() }, modifier = Modifier.size(34.dp).testTag("kb_clipboard")) {
                    Icon(Icons.Filled.ContentPaste, "Clipboard", tint = if (state.showClipboardDrawer) palette.primary else palette.textPrimary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onToggleIncognito, modifier = Modifier.size(34.dp).testTag("kb_incognito")) {
                    Icon(
                        Icons.Filled.VisibilityOff,
                        stringResource(R.string.cd_toggle_incognito),
                        tint = if (settings.incognitoMode) PrismAmber else palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                }
                IconButton(
                    onClick = { controller.setMode(PrismMode.TALK); controller.toggleVoiceListening() },
                    modifier = Modifier.size(34.dp).testTag("kb_mic")
                ) {
                    Icon(
                        Icons.Filled.Mic,
                        stringResource(R.string.cd_voice_mic),
                        tint = if (state.isVoiceListening) PrismEmerald else palette.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                }
                if (onSwitchIme != null) {
                    IconButton(
                        onClick = onSwitchIme,
                        modifier = Modifier.testTag("kb_switch_ime")
                    ) {
                        Icon(
                            Icons.Filled.Language,
                            "Switch Android keyboard",
                            tint = palette.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (state.activeMode != PrismMode.TYPE) {
            // 2. Gboard-Style Front Strip: Page 2 Grid + Pinned Main Goodies + Saved Word Goodies
            val pinnedModes = state.pinnedFrontModes
                .mapNotNull { name -> PrismMode.entries.firstOrNull { it.name == name } }
                .let { list -> if (PrismMode.TYPE in list) list else listOf(PrismMode.TYPE) + list }
                .let { list ->
                    if (state.activeMode != PrismMode.TOOLS && state.activeMode !in list) list + state.activeMode else list
                }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Page 2 Grid Launcher (like Gboard's 4-square tools menu)
                val toolsSelected = state.activeMode == PrismMode.TOOLS
                Surface(
                    color = if (toolsSelected) palette.primary else palette.keyActionBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, if (toolsSelected) palette.primary else palette.outline, RoundedCornerShape(10.dp))
                        .clickable {
                            controller.setMode(if (toolsSelected) PrismMode.TYPE else PrismMode.TOOLS)
                        }
                        .testTag("mode_tab_tools")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Apps,
                            contentDescription = "Open tools and categories page",
                            tint = if (toolsSelected) palette.onPrimary else palette.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "Tools",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (toolsSelected) palette.onPrimary else palette.secondary
                        )
                    }
                }

                // Pinned Main Goodie Modes
                pinnedModes.forEach { mode ->
                    val selected = state.activeMode == mode
                    Surface(
                        color = if (selected) palette.primary else palette.elevatedBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, if (selected) palette.primary else palette.outline, RoundedCornerShape(10.dp))
                            .clickable { controller.setMode(mode) }
                            .testTag("mode_tab_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.onPrimary else palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                // User's Pinned Saved Word / Phrase / Glyph Goodies right on the front bar
                if (!state.isPasswordField) {
                    state.savedWordGoodies.filter { it.pinnedToFront }.forEach { goodie ->
                        Surface(
                            color = palette.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, palette.secondary.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clickable { controller.insertWordGoodie(goodie) }
                                .testTag("front_word_goodie_${goodie.id}")
                        ) {
                            Text(
                                text = goodie.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Customize front bar shortcut
                Surface(
                    color = palette.keyCapBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                        .clickable { controller.setMode(PrismMode.TOOLS) }
                        .testTag("btn_customize_front_goodies")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.Tune, "Customize front bar", tint = palette.textSecondary, modifier = Modifier.size(12.dp))
                        Text("Pick", fontSize = 10.sp, color = palette.textSecondary)
                    }
                }

                if (state.activeMode != PrismMode.TYPE) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        color = palette.keyActionBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable { controller.toggleMiniKeyboard() }
                    ) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Keyboard, null, Modifier.size(13.dp), tint = palette.secondary)
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.showMiniKeyboardInMode) "Hide Keys" else "Keys", fontSize = 10.sp, color = palette.secondary)
                        }
                    }
                }
            }
            }

            // Optional brief status banner (reward updates, exports, theme switches)
            if (state.statusBanner.isNotBlank() && state.activeMode != PrismMode.TYPE) {
                Text(
                    state.statusBanner,
                    fontSize = 10.sp,
                    color = palette.secondary,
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
                        onVoiceClick = { controller.setMode(PrismMode.TALK); controller.toggleVoiceListening() },
                        onEmojiClick = { controller.setMode(PrismMode.EMOJI) }
                    )
                    PrismMode.EMOJI -> EmojiGlyphWorkspace(state, controller)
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
                    PrismMode.TOOLS -> ToolsPageWorkspace(state, settings, controller)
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
                        onVoiceClick = { controller.setMode(PrismMode.TALK); controller.toggleVoiceListening() },
                        onEmojiClick = { controller.setMode(PrismMode.EMOJI) }
                    )
                }
            }
        }
    }
}
