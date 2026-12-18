package com.example.ui.ime

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ClipboardItemEntity
import com.example.ui.theme.PrismThemeTokens

@Composable
fun KeyboardKeysGrid(
    state: KeyboardSessionUiState,
    showNumberRow: Boolean,
    keyHeightScale: Float,
    hapticEnabled: Boolean,
    onChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onShift: () -> Unit,
    onSymbolPage: (Int) -> Unit,
    onCursorMove: (Int) -> Unit,
    onVoiceClick: () -> Unit,
    onEmojiClick: () -> Unit = {}
) {
    val palette = PrismThemeTokens.palette
    val rowHeight = (44f * keyHeightScale.coerceIn(0.8f, 1.3f)).dp
    val haptics = LocalHapticFeedback.current
    val doHaptic = {
        if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        when (state.symbolPage) {
            0 -> {
                if (showNumberRow) {
                    KeyRow(
                        keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                        shiftMode = 0,
                        rowHeight = 36.dp,
                        haptic = doHaptic,
                        onKey = onChar
                    )
                }
                KeyRow(
                    keys = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                    shiftMode = state.shiftMode,
                    rowHeight = rowHeight,
                    haptic = doHaptic,
                    onKey = onChar
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").forEach { k ->
                        val label = if (state.shiftMode > 0) k.uppercase() else k
                        KeyCapButton(
                            label = label,
                            modifier = Modifier.weight(1f).height(rowHeight).testTag("key_$k"),
                            onClick = { doHaptic(); onChar(k) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ActionKeyButton(
                        modifier = Modifier.weight(1.45f).height(rowHeight).testTag("key_shift"),
                        highlighted = state.shiftMode > 0,
                        onClick = { doHaptic(); onShift() }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardCapslock,
                            contentDescription = stringResource(R.string.cd_shift),
                            tint = if (state.shiftMode == 2) palette.primary else palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    listOf("z", "x", "c", "v", "b", "n", "m").forEach { k ->
                        val label = if (state.shiftMode > 0) k.uppercase() else k
                        KeyCapButton(
                            label = label,
                            modifier = Modifier.weight(1f).height(rowHeight).testTag("key_$k"),
                            onClick = { doHaptic(); onChar(k) }
                        )
                    }
                    ActionKeyButton(
                        modifier = Modifier.weight(1.45f).height(rowHeight).testTag("key_backspace"),
                        onClick = { doHaptic(); onBackspace() }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.cd_backspace),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
            1 -> {
                KeyRow(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), 0, rowHeight, doHaptic, onChar)
                KeyRow(listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/"), 0, rowHeight, doHaptic, onChar)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActionKeyButton(
                        modifier = Modifier.weight(1.3f).height(rowHeight).testTag("key_math_page"),
                        onClick = { doHaptic(); onSymbolPage(2) }
                    ) {
                        Text("∑λ", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.secondary)
                    }
                    listOf("*", "\"", "'", ":", ";", "!", "?").forEach { sym ->
                        KeyCapButton(sym, Modifier.weight(1f).height(rowHeight)) { doHaptic(); onChar(sym) }
                    }
                    ActionKeyButton(
                        modifier = Modifier.weight(1.3f).height(rowHeight).testTag("key_backspace_sym"),
                        onClick = { doHaptic(); onBackspace() }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(R.string.cd_backspace), Modifier.size(19.dp))
                    }
                }
            }
            else -> {
                KeyRow(listOf("(", ")", "{", "}", "[", "]", "<", ">", "=", "=>"), 0, rowHeight, doHaptic, onChar)
                KeyRow(listOf("∑", "∫", "√", "π", "θ", "Δ", "≈", "≠", "≤", "≥"), 0, rowHeight, doHaptic, onChar)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActionKeyButton(
                        modifier = Modifier.weight(1.3f).height(rowHeight),
                        onClick = { doHaptic(); onSymbolPage(1) }
                    ) {
                        Text("?123", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    listOf("->", "^", "_", "|", "~", "`", "\\").forEach { sym ->
                        KeyCapButton(sym, Modifier.weight(1f).height(rowHeight)) { doHaptic(); onChar(sym) }
                    }
                    ActionKeyButton(
                        modifier = Modifier.weight(1.3f).height(rowHeight),
                        onClick = { doHaptic(); onBackspace() }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(R.string.cd_backspace), Modifier.size(19.dp))
                    }
                }
            }
        }

        // Bottom control row with Spacebar cursor-drag
        var dragAccum by remember { mutableFloatStateOf(0f) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionKeyButton(
                modifier = Modifier.weight(1.35f).height(rowHeight).testTag("key_symbols_toggle"),
                onClick = {
                    doHaptic()
                    onSymbolPage(if (state.symbolPage == 0) 1 else 0)
                }
            ) {
                Text(
                    if (state.symbolPage == 0) "?123" else "ABC",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            ActionKeyButton(
                modifier = Modifier.weight(0.95f).height(rowHeight).testTag("key_emoji_glyphs"),
                onClick = { doHaptic(); onEmojiClick() }
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEmotions,
                    contentDescription = "Open emoji and glyphs",
                    tint = palette.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            KeyCapButton(
                label = ",",
                modifier = Modifier.weight(0.75f).height(rowHeight).testTag("key_comma"),
                onClick = { doHaptic(); onChar(",") }
            )
            Surface(
                modifier = Modifier
                    .weight(3.2f)
                    .height(rowHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, palette.outline.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .testTag("key_space")
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = { dragAccum = 0f },
                            onHorizontalDrag = { _, delta ->
                                dragAccum += delta
                                if (dragAccum > 22f) {
                                    onCursorMove(1)
                                    dragAccum = 0f
                                } else if (dragAccum < -22f) {
                                    onCursorMove(-1)
                                    dragAccum = 0f
                                }
                            }
                        )
                    }
                    .clickable { doHaptic(); onChar(" ") },
                color = palette.keyCapBg,
                shape = RoundedCornerShape(8.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.textSecondary)
                        Text(
                            text = if (state.isPasswordField) "Secure Field" else "Prism Keys",
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            KeyCapButton(
                label = ".",
                modifier = Modifier.weight(0.75f).height(rowHeight).testTag("key_period"),
                onClick = { doHaptic(); onChar(".") }
            )
            ActionKeyButton(
                modifier = Modifier.weight(1.45f).height(rowHeight).testTag("key_enter"),
                highlighted = true,
                onClick = { doHaptic(); onEnter() }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                    contentDescription = stringResource(R.string.cd_enter),
                    tint = palette.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<String>,
    shiftMode: Int,
    rowHeight: Dp,
    haptic: () -> Unit,
    onKey: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { k ->
            val display = if (shiftMode > 0 && k.length == 1 && k[0].isLetter()) k.uppercase() else k
            KeyCapButton(
                label = display,
                modifier = Modifier.weight(1f).height(rowHeight).testTag("key_$k"),
                onClick = { haptic(); onKey(k) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyCapButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = PrismThemeTokens.palette
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(0.75.dp, palette.outline.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onClick),
        color = palette.keyCapBg,
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = if (label.length > 2) 13.sp else 17.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
private fun ActionKeyButton(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = PrismThemeTokens.palette
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = if (highlighted) palette.primary else palette.keyActionBg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun ClipboardDrawerPanel(
    items: List<ClipboardItemEntity>,
    onInsert: (String) -> Unit,
    onEvaluateAi: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = PrismThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(palette.elevatedBg)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.ContentPaste, null, tint = palette.secondary, modifier = Modifier.size(16.dp))
                Text("Clipboard & AI Watcher Buffer", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            }
            Text(
                "Close",
                color = palette.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("close_clipboard_drawer")
            )
        }
        Spacer(Modifier.height(6.dp))
        if (items.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("No clipboard entries yet. Copy text from ChatGPT or any app.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 6.dp)
            ) {
                items(items.take(20), key = { it.id }) { clip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                            .background(palette.keyCapBg)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onInsert(clip.text) }
                        ) {
                            Text(
                                clip.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                            Text(
                                clip.sourcePackage.ifBlank { "clipboard" },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = palette.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clickable { onEvaluateAi(clip.text) }
                                .padding(2.dp)
                        ) {
                            Text(
                                "Eval",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
