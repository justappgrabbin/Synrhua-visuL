package com.example.ui.ime

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

    private lateinit var hub: PrismCoreHub
    private lateinit var controller: KeyboardSessionController
    private var clipboardManager: ClipboardManager? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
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
            val ic = currentInputConnection ?: return
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
            if (extracted != null && extracted.text != null) {
                ic.beginBatchEdit()
                ic.setSelection(0, extracted.text.length)
                ic.commitText(newText, 1)
                ic.endBatchEdit()
            } else {
                val before = ic.getTextBeforeCursor(2000, 0)?.length ?: 0
                val after = ic.getTextAfterCursor(500, 0)?.length ?: 0
                ic.beginBatchEdit()
                ic.deleteSurroundingText(before, after)
                ic.commitText(newText, 1)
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
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        hub = PrismCoreHub.getInstance(this)
        controller = KeyboardSessionController(this, hub, imeTargetAdapter)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipListener) }
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        return ComposeView(this).apply {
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
                    PrismKeyboardRoot(
                        state = uiState,
                        settings = settings,
                        controller = controller,
                        onToggleIncognito = {
                            hub.scope.launch {
                                hub.preferences.update { it.copy(incognitoMode = !it.incognitoMode) }
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        val pkg = info?.packageName.orEmpty()
        val variation = (info?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
        val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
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
        super.onFinishInputView(finishingInput)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onDestroy() {
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipListener) }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }
}
