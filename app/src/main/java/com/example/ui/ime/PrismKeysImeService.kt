package com.example.ui.ime

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.core.PrismCoreHub
import com.example.ui.theme.PrismAccentPreset
import com.example.ui.theme.PrismKeysTheme
import com.example.ui.theme.PrismThemeTokens
import kotlinx.coroutines.launch

/**
 * System-wide Android InputMethodService for Prism Keys.
 * Operates completely locally without any LLM, wiring all 11 Echo Automata modes,
 * Procedural Visual Engine rich-content commitContent, and Creator-Program-compliant
 * Context-Aware Watcher + Experiential Neural Net.
 */
class PrismKeysImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    internal val handsSession = androidx.compose.runtime.mutableStateOf(0L)
    private var handsActive = false

    internal fun canUseHands(pkg: String, session: Long?): Boolean {
        val info = currentInputEditorInfo ?: return false
        val prefs = hub.settings.value
        return handsActive && handsSession.value == session && info.packageName == pkg &&
            isInputViewShown && info.inputType != InputType.TYPE_NULL &&
            (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) == 0 &&
            !controller.state.value.isPasswordField && !prefs.incognitoMode && prefs.proactiveWatcherEnabled
    }

    private lateinit var hub: PrismCoreHub
    private lateinit var controller: KeyboardSessionController
    private var clipboardManager: ClipboardManager? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!handsActive || !::controller.isInitialized || controller.state.value.isPasswordField || hub.settings.value.incognitoMode) return@OnPrimaryClipChangedListener
        val clip = clipboardManager?.primaryClip ?: return@OnPrimaryClipChangedListener
        val text = (0 until clip.itemCount).firstNotNullOfOrNull { idx ->
            clip.getItemAt(idx).coerceToText(this)?.toString()
        }?.trim() ?: return@OnPrimaryClipChangedListener
        if (::controller.isInitialized && text.isNotBlank()) {
            controller.onClipboardCopied(text, currentInputEditorInfo?.packageName ?: "")
        }
    }

    private val imeTargetAdapter = object : KeyboardTargetAdapter {
        override fun getTextBeforeCursor(maxChars: Int): String {
            return currentInputConnection?.getTextBeforeCursor(maxChars, 0)?.toString().orEmpty()
        }

        override fun commitText(text: String) {
            currentInputConnection?.commitText(text, 1)
        }

        override fun replaceAllBuffer(newText: String) {
            replaceChecked(controller.state.value.bufferText, newText)
        }

        override fun replaceChecked(expected: String, replacement: String, requireEnd: Boolean): Boolean {
            val ic = currentInputConnection ?: return false
            val info = currentInputEditorInfo ?: return false
            if (!handsActive || controller.state.value.isPasswordField ||
                controller.state.value.activePackageName != info.packageName) return false
            if (requireEnd && ((info.inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT ||
                    (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0)) return false
            ic.beginBatchEdit()
            try {
                val snapshot = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return false
                val value = snapshot.text?.toString() ?: return false
                if (snapshot.startOffset != 0 || snapshot.selectionStart != expected.length ||
                    snapshot.selectionEnd != expected.length || !value.startsWith(expected)) return false
                if (requireEnd && (value != expected || ic.getTextAfterCursor(1, 0)?.length != 0)) return false
                if (!ic.setSelection(0, expected.length)) return false
                if (ic.commitText(replacement, 1)) return true
                ic.setSelection(expected.length, expected.length)
                return false
            } finally {
                ic.endBatchEdit()
            }
        }

        override fun deleteCharsBeforeCursor(count: Int) {
            currentInputConnection?.deleteSurroundingText(count, 0)
        }

        override fun moveCursor(delta: Int) {
            val ic = currentInputConnection ?: return
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return
            val pos = (extracted.selectionStart + delta).coerceIn(0, extracted.text?.length ?: 0)
            ic.setSelection(pos, pos)
        }

        override fun sendEnterAction() {
            val ic = currentInputConnection ?: return
            val ei = currentInputEditorInfo
            val action = ei?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(action)
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }

        override fun commitRichImage(uri: Uri, mimeType: String, description: String): Boolean {
            val ic = currentInputConnection ?: return false
            val ei = currentInputEditorInfo ?: return false
            val supported = EditorInfoCompat.getContentMimeTypes(ei)
            val accepted = supported.any { ClipDescription.compareMimeTypes(mimeType, it) || it == "image/*" }
            if (!accepted) return false
            val info = InputContentInfoCompat(uri, ClipDescription(description, arrayOf(mimeType)), null)
            return InputConnectionCompat.commitContent(
                ic,
                ei,
                info,
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        runCatching { lifecycleRegistry.currentState = Lifecycle.State.CREATED }
        hub = PrismCoreHub.getInstance(this)
        controller = KeyboardSessionController(this, hub, imeTargetAdapter)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipListener) }
    }

    /**
     * Never switch into Android's fullscreen extract-text mode; always stay
     * docked at the bottom of the screen over the target app.
     */
    override fun onEvaluateFullscreenMode(): Boolean = false

    private fun switchKeyboardOrShowPicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        return ComposeView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setViewTreeLifecycleOwner(this@PrismKeysImeService)
            setViewTreeViewModelStoreOwner(this@PrismKeysImeService)
            setViewTreeSavedStateRegistryOwner(this@PrismKeysImeService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by hub.settings.collectAsState()
                val uiState by controller.state.collectAsState()
                PrismKeysTheme(
                    accentPreset = PrismAccentPreset.fromId(settings.accentPresetId),
                    darkTheme = settings.darkTheme
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PrismThemeTokens.palette.surfaceBg)
                            .navigationBarsPadding()
                    ) {
                        PrismKeyboardRoot(
                            state = uiState,
                            settings = settings,
                            controller = controller,
                            onToggleIncognito = {
                                hub.scope.launch {
                                    hub.preferences.update { it.copy(incognitoMode = !it.incognitoMode) }
                                }
                            },
                            onSwitchIme = ::switchKeyboardOrShowPicker
                        )
                    }
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        runCatching { lifecycleRegistry.currentState = Lifecycle.State.RESUMED }

        handsSession.value++
        handsActive = true
        val pkg = info?.packageName.orEmpty()
        val variation = (info?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
        val isPassword = (info?.inputType?.and(InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) || variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        val initialText = if (isPassword) "" else imeTargetAdapter.getTextBeforeCursor(1500)
        controller.onInputSessionStarted(pkg, isPassword, initialText)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!::controller.isInitialized || controller.state.value.isPasswordField) return
        val before = imeTargetAdapter.getTextBeforeCursor(1500)
        if (before != controller.state.value.bufferText) {
            controller.onBufferChanged(before)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        handsActive = false
        controller.endSession()
        handsSession.value++
        super.onFinishInputView(finishingInput)
        runCatching { lifecycleRegistry.currentState = Lifecycle.State.CREATED }
    }

    override fun onDestroy() {
        controller.endSession()
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipListener) }
        runCatching { lifecycleRegistry.currentState = Lifecycle.State.DESTROYED }
        store.clear()
        super.onDestroy()
    }
}
