package com.example.ui.ime

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.MacroExecutionOutcomeInfo
import com.example.core.PrismCoreHub
import com.example.data.local.ClipboardItemEntity
import com.example.data.local.DefaultFrontGoodies
import com.example.data.local.DiscoveryEdgeEntity
import com.example.data.local.DiscoveryNodeEntity
import com.example.data.local.KnowledgeDocEntity
import com.example.data.local.MacroEntity
import com.example.data.local.SavedWordGoodie
import com.example.data.local.VisualRecipeEntity
import com.example.engines.automation.MacroExecutionOutcome
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.example.engines.dev.CodeExecutionResult
import com.example.engines.dev.StaticAnalysisReport
import com.example.engines.etymo.ComparativeReport
import com.example.engines.etymo.EtymologyEntry
import com.example.engines.linguistic.ClarityReport
import com.example.engines.linguistic.RephraseAlternative
import com.example.engines.linguistic.RephraseStyle
import com.example.engines.linguistic.WordSuggestion
import com.example.engines.math.MathAnalysisResult
import com.example.engines.neural.AppContextCategory
import com.example.engines.neural.ProactiveAction
import com.example.engines.neural.WatchedContextState
import com.example.engines.pattern.CrossDomainDiscovery
import com.example.engines.pattern.DetectedPattern
import com.example.engines.receipts.DetectedClaim
import com.example.engines.receipts.EvidenceReceipt
import com.example.engines.visual.Point2D
import com.example.engines.visual.VisualDocument
import com.example.engines.visual.VisualLayer
import com.example.engines.visual.VisualPrimitive
import com.example.engines.voice.TranscriptSegment
import com.example.engines.voice.VoiceCommandResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import java.util.UUID

enum class PrismMode(val label: String, val badge: String) {
    TYPE("TYPE", "Keys"),
    EMOJI("EMOJI", "Glyphs"),
    DRAW("DRAW", "Visual"),
    PRISM("PRISM", "Style"),
    MATH("MATH", "Calc"),
    ETYMO("ETYMO", "Roots"),
    RECEIPTS("RECEIPTS", "Cite"),
    DISCOVER("DISCOVER", "Graph"),
    DEV("DEV", "Code"),
    TALK("TALK", "Voice"),
    AUTOMATA("AUTOMATA", "Macro"),
    HANDS("HANDS", "Watch"),
    TOOLS("TOOLS", "Page 2")
}

interface KeyboardTargetAdapter {
    fun getTextBeforeCursor(maxChars: Int = 2000): String
    fun commitText(text: String)
    fun replaceAllBuffer(newText: String)
    fun replaceChecked(expected: String, replacement: String, requireEnd: Boolean = false): Boolean {
        if (getTextBeforeCursor(expected.length + 1) != expected) return false
        replaceAllBuffer(replacement)
        return true
    }
    fun deleteCharsBeforeCursor(count: Int)
    fun moveCursor(delta: Int)
    fun sendEnterAction()
    fun commitRichImage(uri: Uri, mimeType: String, description: String): Boolean
}

data class KeyboardSessionUiState(
    val activeMode: PrismMode = PrismMode.TYPE,
    val shiftMode: Int = 0, // 0=lower, 1=shiftOnce, 2=capsLock
    val symbolPage: Int = 0, // 0=ABC, 1=?123, 2=MATH/DEV
    val showClipboardDrawer: Boolean = false,
    val showMiniKeyboardInMode: Boolean = false,
    val activePackageName: String = "com.example.sandbox",
    val isPasswordField: Boolean = false,
    val bufferText: String = "",
    val suggestions: List<WordSuggestion> = emptyList(),
    val clipboardHistory: List<ClipboardItemEntity> = emptyList(),
    val copiedClipboardLatest: String = "",
    val watchedContext: WatchedContextState? = null,
    val neuralUpdateCount: Int = 0,
    val neuralBaselineReward: Double = 0.0,
    val statusBanner: String = "",

    // Mode outputs
    val rephraseAlternatives: List<RephraseAlternative> = emptyList(),
    val clarityReport: ClarityReport? = null,
    val mathResult: MathAnalysisResult? = null,
    val mathInput: String = "",
    val etymoEntry: EtymologyEntry? = null,
    val comparativeReport: ComparativeReport? = null,
    val detectedClaims: List<DetectedClaim> = emptyList(),
    val receipts: List<EvidenceReceipt> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val detectedPatterns: List<DetectedPattern> = emptyList(),
    val crossDomainDiscovery: CrossDomainDiscovery? = null,
    val discoveryNodes: List<DiscoveryNodeEntity> = emptyList(),
    val discoveryEdges: List<DiscoveryEdgeEntity> = emptyList(),
    val knowledgeDocs: List<KnowledgeDocEntity> = emptyList(),
    val savedRecipes: List<VisualRecipeEntity> = emptyList(),
    val visualDoc: VisualDocument? = null,
    val drawPrompt: String = "hexagonal prism geometry",
    val drawColorHex: String = "#8B5CF6",
    val drawStrokeWidth: Float = 5f,
    val drawSymmetryFolds: Int = 1,
    val devCode: String = "const sum = [1, 2, 3, 5, 8].reduce((a, b) => a + b, 0);\nconsole.log('Sum =', sum);\nsum;",
    val devExecResult: CodeExecutionResult? = null,
    val devStaticReport: StaticAnalysisReport? = null,
    val isVoiceListening: Boolean = false,
    val voicePartial: String = "",
    val voiceSegments: List<TranscriptSegment> = emptyList(),
    val voiceFormat: String = "dialogue",
    val macros: List<MacroEntity> = emptyList(),
    val lastMacroOutcome: MacroExecutionOutcome? = null,
    val exportedArtifactMessage: String = "",
    val pinnedFrontModes: List<String> = DefaultFrontGoodies.defaultPinnedModes,
    val savedWordGoodies: List<SavedWordGoodie> = DefaultFrontGoodies.defaultSavedWordGoodies,
    val recentGlyphs: List<String> = listOf("◈", "✦", "✧", "⟁", "☽", "∑", "π", "→", "✨", "💜", "🔥", "🚀")
)

class KeyboardSessionController(
    private val context: Context,
    val hub: PrismCoreHub,
    var target: KeyboardTargetAdapter
) {
    private val _state = MutableStateFlow(
        KeyboardSessionUiState(
            visualDoc = hub.visualNLParser.generateFromPrompt("hexagonal prism geometry")
        )
    )
    val state: StateFlow<KeyboardSessionUiState> = _state.asStateFlow()

    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private val observers = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)

    fun dispose() {
        endSession()
        observers.cancel()
    }

    private fun watcherAllowed(): Boolean {
        val st = _state.value
        val prefs = hub.settings.value
        return !st.isPasswordField && !prefs.incognitoMode && prefs.proactiveWatcherEnabled &&
            hub.appRules.value?.none { it.packageName == st.activePackageName && !it.watcherEnabled } == true
    }

    private fun learningAllowed(): Boolean {
        val st = _state.value
        return watcherAllowed() && hub.settings.value.learningEnabled &&
            hub.appRules.value?.none { it.packageName == st.activePackageName && !it.learningEnabled } == true
    }

    private val timer = android.os.Handler(android.os.Looper.getMainLooper())
    private var pending: Runnable? = null
    private var sessionId = 0L
    private var rephraseSource: String? = null

    fun cancelSharpen() {
        pending?.let { timer.removeCallbacks(it) }
        pending = null
    }

    fun endSession() {
        sessionId++
        cancelSharpen()
        if (_state.value.isVoiceListening) hub.voiceEngine.stopListening()
        undoStack.clear()
        redoStack.clear()
        previousWord = ""
        rephraseSource = null
        _state.update { it.copy(bufferText = "", isVoiceListening = false, voicePartial = "",
            watchedContext = null, suggestions = emptyList(), statusBanner = "",
            showClipboardDrawer = false, activeMode = PrismMode.TYPE, shiftMode = 0,
            rephraseAlternatives = emptyList(), copiedClipboardLatest = "") }
    }

    private fun canSharpen(): Boolean {
        val st = _state.value
        val prefs = hub.settings.value
        return !st.isPasswordField && !prefs.incognitoMode && prefs.proactiveWatcherEnabled &&
            prefs.autoSharpen && hub.contextWatcher.isKnownAssistant(st.activePackageName) &&
            st.activeMode in setOf(PrismMode.TYPE, PrismMode.TALK) && !st.showClipboardDrawer
    }

    private fun scheduleSharpen(text: String) {
        cancelSharpen()
        if (!canSharpen() || text.length !in 12..1499) return
        val task = Runnable {
            pending = null
            if (!canSharpen() || !watcherAllowed() || _state.value.bufferText != text) return@Runnable
            val result = sharpenPrompt(text)
            if (result != text && target.replaceChecked(text, result, requireEnd = true)) {
                pushUndoSnapshot(text)
                _state.update { it.copy(bufferText = result, statusBanner = "Prompt sharpened") }
                refreshIntelligence(result)
            }
        }
        pending = task
        timer.postDelayed(task, 1200L)
    }

    private var previousWord: String = ""

    init {
        observers.launch {
            hub.dao.observeClipboard().collect { items ->
                _state.update { it.copy(clipboardHistory = items) }
            }
        }
        observers.launch {
            hub.dao.observeMacros().collect { list ->
                _state.update { it.copy(macros = list) }
            }
        }
        observers.launch {
            hub.dao.observeVisualRecipes().collect { recipes ->
                _state.update { it.copy(savedRecipes = recipes) }
            }
        }
        observers.launch {
            hub.dao.observeKnowledgeDocs().collect { docs ->
                _state.update { it.copy(knowledgeDocs = docs) }
            }
        }
        observers.launch {
            hub.dao.observeDiscoveryNodes().collect { nodes ->
                _state.update { it.copy(discoveryNodes = nodes) }
            }
        }
        observers.launch {
            hub.dao.observeDiscoveryEdges().collect { edges ->
                _state.update { it.copy(discoveryEdges = edges) }
            }
        }
        observers.launch {
            hub.settings.collect { prefs ->
                val frontModes = runCatching {
                    if (prefs.pinnedFrontModesJson.isBlank()) DefaultFrontGoodies.defaultPinnedModes
                    else Json.decodeFromString<List<String>>(prefs.pinnedFrontModesJson)
                }.getOrDefault(DefaultFrontGoodies.defaultPinnedModes)
                val goodies = runCatching {
                    if (prefs.savedGoodiesJson.isBlank()) DefaultFrontGoodies.defaultSavedWordGoodies
                    else Json.decodeFromString<List<SavedWordGoodie>>(prefs.savedGoodiesJson)
                }.getOrDefault(DefaultFrontGoodies.defaultSavedWordGoodies)
                _state.update {
                    it.copy(
                        pinnedFrontModes = frontModes.ifEmpty { DefaultFrontGoodies.defaultPinnedModes },
                        savedWordGoodies = goodies
                    )
                }
            }
        }
    }

    fun onInputSessionStarted(packageName: String, isPassword: Boolean, initialText: String) {
        endSession()
        _state.update {
            it.copy(
                activePackageName = packageName.ifBlank { "com.example.sandbox" },
                isPasswordField = isPassword,
                bufferText = initialText,
                symbolPage = 0
            )
        }
        refreshIntelligence(initialText)
    }

    fun onBufferChanged(newText: String) {
        cancelSharpen()
        undoStack.clear()
        redoStack.clear()
        _state.update { it.copy(bufferText = newText) }
        refreshIntelligence(newText)
    }

    fun onClipboardCopied(copiedText: String, sourcePackage: String = _state.value.activePackageName) {
        val clean = copiedText.trim()
        if (clean.isBlank() || _state.value.isPasswordField || hub.settings.value.incognitoMode) return
        if (hub.appRules.value?.none { it.packageName == sourcePackage && !it.clipboardEnabled } != true) return
        hub.recordClipboardAsync(clean, sourcePackage)
        val outcome = if (learningAllowed() && hub.contextWatcher.isKnownAssistant(sourcePackage) && _state.value.bufferText.isNotBlank()) {
            hub.contextWatcher.evaluateCopiedAiResponse(sourcePackage, _state.value.bufferText, clean)
        } else null
        if (outcome != null) {
            hub.recordNeuralRewardAsync(
                outcome = outcome,
                packageName = sourcePackage,
                featureSummary = "clipboard_eval len=${clean.length}",
                textPreview = clean
            )
        }
        val watched = if (watcherAllowed()) hub.contextWatcher.observeContext(sourcePackage, _state.value.bufferText, clean) else null
        _state.update {
            it.copy(
                copiedClipboardLatest = clean,
                watchedContext = watched,
                neuralUpdateCount = hub.neuralNet.updateCount,
                neuralBaselineReward = hub.neuralNet.baselineReward,
                statusBanner = outcome?.let { o -> "Auto-Reward ${"%+.2f".format(o.reward)}: ${o.reason}" } ?: it.statusBanner
            )
        }
    }

    fun setMode(mode: PrismMode) {
        if (_state.value.isPasswordField && mode != PrismMode.TYPE) return
        _state.update { it.copy(activeMode = mode, showClipboardDrawer = false) }
        val text = _state.value.bufferText
        when (mode) {
            PrismMode.PRISM -> runRephraseAndClarity(text)
            PrismMode.MATH -> if (_state.value.mathInput.isBlank() && text.isNotBlank()) evaluateMath(text)
            PrismMode.ETYMO -> analyzeEtymology(extractLastWord(text).ifBlank { "philosophy" })
            PrismMode.RECEIPTS -> analyzeClaimsAndReceipts(text)
            PrismMode.DISCOVER -> analyzePatterns(text)
            PrismMode.DEV -> analyzeDevCode(_state.value.devCode)
            else -> Unit
        }
    }

    fun toggleMiniKeyboard() {
        _state.update { it.copy(showMiniKeyboardInMode = !it.showMiniKeyboardInMode) }
    }

    fun toggleClipboardDrawer() {
        _state.update { it.copy(showClipboardDrawer = !it.showClipboardDrawer) }
    }

    fun toggleShift() {
        _state.update { it.copy(shiftMode = (it.shiftMode + 1) % 3) }
    }

    fun setSymbolPage(page: Int) {
        _state.update { it.copy(symbolPage = page) }
    }

    fun typeCharacter(charStr: String) {
        val st = _state.value
        val output = if (st.shiftMode > 0 && charStr.length == 1 && charStr[0].isLetter()) {
            charStr.uppercase()
        } else {
            charStr
        }
        if (st.isPasswordField) {
            target.commitText(output)
            if (st.shiftMode == 1) _state.update { it.copy(shiftMode = 0) }
            return
        }
        if (output == " ") {
            val token = st.bufferText.takeLastWhile { !it.isWhitespace() }
            val macro = st.macros.firstOrNull { token.isNotEmpty() && it.enabled && it.triggerAbbrev == token }
            if (macro != null) {
                runMacro(macro, replaceTrigger = token)
                return
            }
        }
        pushUndoSnapshot(st.bufferText)
        target.commitText(output)
        val updated = st.bufferText + output

        if (output == " " || output == "\n" || output in listOf(".", ",", "!", "?")) {
            val lastWord = extractLastWord(st.bufferText)
            if (lastWord.isNotBlank() && !st.isPasswordField) {
                hub.recordCommittedWordAsync(lastWord, previousWord, st.activePackageName)
                previousWord = lastWord
            }
        }

        val nextShift = if (st.shiftMode == 1) 0 else st.shiftMode
        _state.update { it.copy(bufferText = updated, shiftMode = nextShift) }
        refreshIntelligence(updated)
        scheduleSharpen(updated)
    }

    fun backspace() {
        cancelSharpen()
        val st = _state.value
        if (st.bufferText.isEmpty()) {
            target.deleteCharsBeforeCursor(1)
            return
        }
        pushUndoSnapshot(st.bufferText)
        val count = Character.charCount(st.bufferText.codePointBefore(st.bufferText.length))
        target.deleteCharsBeforeCursor(count)
        val updated = st.bufferText.dropLast(count)
        _state.update { it.copy(bufferText = updated) }
        refreshIntelligence(updated)
    }

    fun pressEnter() {
        cancelSharpen()
        val st = _state.value
        if (learningAllowed() && st.watchedContext?.appCategory == AppContextCategory.AI_ASSISTANT && st.bufferText.isNotBlank()) {
            val penalty = hub.contextWatcher.detectUserRepromptPenalty(st.activePackageName, st.bufferText)
            if (penalty != null) {
                hub.recordNeuralRewardAsync(penalty, st.activePackageName, "reprompt_check", st.bufferText)
            }
        }
        target.sendEnterAction()
    }

    fun applySuggestion(suggestion: WordSuggestion) {
        val st = _state.value
        val before = st.bufferText
        val token = currentPartialToken(before)
        pushUndoSnapshot(before)
        if (token.isNotEmpty()) {
            target.deleteCharsBeforeCursor(token.length)
        }
        val insert = suggestion.word + " "
        target.commitText(insert)
        val nextText = before.dropLast(token.length) + insert
        if (learningAllowed()) {
            hub.recordCommittedWordAsync(suggestion.word, previousWord, st.activePackageName)
            previousWord = suggestion.word
            val outcome = hub.contextWatcher.recordUserFeedback(accepted = true, action = ProactiveAction.TYPE_PREDICT)
            hub.recordNeuralRewardAsync(outcome, st.activePackageName, "accept_suggestion", suggestion.word)
        }
        _state.update {
            it.copy(
                bufferText = nextText,
                neuralUpdateCount = hub.neuralNet.updateCount,
                neuralBaselineReward = hub.neuralNet.baselineReward
            )
        }
        refreshIntelligence(nextText)
        scheduleSharpen(nextText)
    }

    fun commitTextDirect(text: String, replaceBuffer: Boolean = false) {
        if (_state.value.isPasswordField) return
        cancelSharpen()
        val before = _state.value.bufferText
        if (replaceBuffer && !target.replaceChecked(before, text)) return
        pushUndoSnapshot(before)
        if (replaceBuffer) {
            _state.update { it.copy(bufferText = text) }
        } else {
            target.commitText(text)
            _state.update { it.copy(bufferText = it.bufferText + text) }
        }
        refreshIntelligence(_state.value.bufferText)
        if (!replaceBuffer) scheduleSharpen(_state.value.bufferText)
    }

    fun undo() {
        cancelSharpen()
        val prev = undoStack.lastOrNull() ?: return
        if (!target.replaceChecked(_state.value.bufferText, prev)) return
        undoStack.removeLast()
        redoStack.addLast(_state.value.bufferText)
        _state.update { it.copy(bufferText = prev, statusBanner = "Undid edit") }
        refreshIntelligence(prev)
    }

    fun redo() {
        cancelSharpen()
        val next = redoStack.lastOrNull() ?: return
        if (!target.replaceChecked(_state.value.bufferText, next)) return
        redoStack.removeLast()
        undoStack.addLast(_state.value.bufferText)
        _state.update { it.copy(bufferText = next, statusBanner = "Redid edit") }
        refreshIntelligence(next)
    }

    fun refreshIntelligence(text: String) {
        val st = _state.value
        val token = currentPartialToken(text)
        val prevWord = extractWordBeforePartial(text)
        val suggestions = if (st.isPasswordField) {
            emptyList()
        } else if (token.isNotEmpty()) {
            hub.trieLexicon.suggestForPrefix(token, prevWord, limit = 5)
        } else {
            hub.trieLexicon.predictNextWords(prevWord, limit = 5)
        }

        val watched = if (watcherAllowed()) {
            hub.contextWatcher.observeContext(st.activePackageName, text, st.copiedClipboardLatest)
        } else null

        _state.update {
            it.copy(
                suggestions = suggestions,
                watchedContext = watched,
                neuralUpdateCount = hub.neuralNet.updateCount,
                neuralBaselineReward = hub.neuralNet.baselineReward
            )
        }
    }

    fun triggerProactiveAction() {
        val action = _state.value.watchedContext?.proactiveAction ?: return
        if (learningAllowed()) {
            val outcome = hub.contextWatcher.recordUserFeedback(accepted = true, action = action)
            hub.recordNeuralRewardAsync(outcome, _state.value.activePackageName, "proactive_accept", _state.value.bufferText)
        }
        val targetMode = PrismMode.entries.firstOrNull { it.name == action.targetMode } ?: PrismMode.PRISM
        setMode(targetMode)
    }

    fun sendNeuralReward(reward: Double, action: ProactiveAction? = null) {
        if (!learningAllowed()) return
        val targetAction = action ?: _state.value.watchedContext?.proactiveAction ?: ProactiveAction.TYPE_PREDICT
        val outcome = hub.contextWatcher.recordUserFeedback(
            accepted = reward >= 0.0,
            action = targetAction,
            explicitSignal = reward
        )
        hub.recordNeuralRewardAsync(outcome, _state.value.activePackageName, "manual_reward", _state.value.bufferText)
        _state.update {
            it.copy(
                neuralUpdateCount = hub.neuralNet.updateCount,
                neuralBaselineReward = hub.neuralNet.baselineReward,
                statusBanner = "Neural updated (${if (reward >= 0) "+" else ""}${"%.1f".format(reward)}) -> ${targetAction.label}"
            )
        }
    }

    // --- Mode Actions ---
    fun runRephraseAndClarity(inputText: String = _state.value.bufferText) {
        rephraseSource = inputText
        if (inputText.isBlank() || _state.value.isPasswordField) {
            _state.update { it.copy(rephraseAlternatives = emptyList(), statusBanner = "Type something first") }
            return
        }
        val source = inputText
        val alts = RephraseStyle.entries.map { style -> hub.rephrasingEngine.rephrase(source, style) }
        val clarity = hub.clarityEngine.analyze(source)
        _state.update { it.copy(rephraseAlternatives = alts, clarityReport = clarity) }
    }

    fun applyRephraseStyle(alt: RephraseAlternative) {
        if (rephraseSource != _state.value.bufferText) {
            runRephraseAndClarity()
            return
        }
        commitTextDirect(alt.output, replaceBuffer = _state.value.bufferText.isNotBlank())
        sendNeuralReward(+0.85, ProactiveAction.PRISM_REPHRASE)
    }

    fun evaluateMath(input: String = _state.value.mathInput.ifBlank { _state.value.bufferText }) {
        val query = input.trim().ifBlank { "d/dx(x^3 + 2*x)" }
        val result = hub.mathEngine.analyze(query)
        _state.update { it.copy(mathInput = query, mathResult = result) }
    }

    fun analyzeEtymology(word: String, system: String = "auto") {
        val clean = word.trim().ifBlank { "philosophy" }
        val entry = hub.etymoEngine.analyzeWord(clean, system)
        _state.update { it.copy(etymoEntry = entry) }
    }

    fun compareEtymology(wordA: String, langA: String, wordB: String, langB: String) {
        val rep = hub.etymoEngine.compareWords(wordA, langA, wordB, langB)
        _state.update { it.copy(comparativeReport = rep) }
    }

    fun analyzeClaimsAndReceipts(inputText: String = _state.value.bufferText.ifBlank { _state.value.copiedClipboardLatest }) {
        if (inputText.isBlank()) {
            _state.update { it.copy(detectedClaims = emptyList(), receipts = emptyList(), statusBanner = "Enter a claim first") }
            return
        }
        val text = inputText
        val claims = hub.knowledgeEngine.detectAndClassifyClaims(text)
        val targetClaim = claims.firstOrNull()?.text ?: text
        val localReceipts = hub.knowledgeEngine.investigateLocal(targetClaim, _state.value.knowledgeDocs)
        _state.update { it.copy(detectedClaims = claims, receipts = localReceipts) }
    }

    fun runOnlineReceiptsSearch(query: String) {
        if (_state.value.isPasswordField || hub.settings.value.incognitoMode ||
            hub.appRules.value?.none { it.packageName == _state.value.activePackageName && !it.networkResearchAllowed } != true) {
            _state.update { it.copy(statusBanner = "Research paused by privacy settings") }
            return
        }
        if (!hub.settings.value.networkResearchEnabled) {
            _state.update { it.copy(statusBanner = "Enable Network Research in Settings to query Wikipedia.") }
            return
        }
        _state.update { it.copy(isSearchingOnline = true) }
        hub.scope.launch {
            val online = hub.knowledgeEngine.investigateOnline(query)
            _state.update { st ->
                st.copy(
                    isSearchingOnline = false,
                    receipts = (st.receipts.filter { it.id != "rcpt-none" } + online).take(8),
                    statusBanner = "Retrieved ${online.size} online reference(s)"
                )
            }
        }
    }

    fun analyzePatterns(inputText: String = _state.value.bufferText) {
        val query = inputText
        val detected = hub.patternEngine.analyzeInput(query)
        _state.update { it.copy(detectedPatterns = detected) }
    }

    fun runCrossDomainCompare(elementA: String, domainA: String, elementB: String, domainB: String) {
        fun terms(input: String) = input.lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotEmpty() }.take(48)
        val tokensA = terms(elementA)
        val tokensB = terms(elementB)
        if (tokensA.isEmpty() || tokensB.isEmpty()) return
        val discovery = hub.patternEngine.compareCrossDomain(
            elementA, domainA, tokensA, elementB, domainB, tokensB
        )
        hub.scope.launch { hub.persistDiscovery(discovery) }
        _state.update { it.copy(crossDomainDiscovery = discovery) }
    }

    // --- DRAW / Procedural Visual Mode ---
    fun updateDrawPrompt(prompt: String) {
        _state.update { it.copy(drawPrompt = prompt) }
    }

    fun generateVisualFromPrompt(prompt: String = _state.value.drawPrompt) {
        val doc = hub.visualNLParser.generateFromPrompt(
            rawPrompt = prompt,
            seed = (System.currentTimeMillis() % 10_000L),
            discoveryNodes = _state.value.discoveryNodes,
            discoveryEdges = _state.value.discoveryEdges
        )
        _state.update { it.copy(drawPrompt = prompt, visualDoc = doc, statusBanner = "Generated ${doc.category}: ${doc.title}") }
    }

    fun addFreehandStroke(pointsNorm: List<Point2D>) {
        if (pointsNorm.size < 2) return
        val st = _state.value
        val doc = st.visualDoc ?: hub.visualNLParser.generateFromPrompt("canvas")
        val prims = mutableListOf<VisualPrimitive>(
            VisualPrimitive.FreehandPath(
                id = "fh-${UUID.randomUUID().toString().take(6)}",
                points = pointsNorm,
                strokeHex = st.drawColorHex,
                strokeWidth = st.drawStrokeWidth
            )
        )
        if (st.drawSymmetryFolds > 1) {
            val folds = st.drawSymmetryFolds
            for (k in 1 until folds) {
                val angle = (2.0 * Math.PI * k) / folds
                val cosA = kotlin.math.cos(angle).toFloat()
                val sinA = kotlin.math.sin(angle).toFloat()
                val rotPts = pointsNorm.map { p ->
                    val dx = p.x - 0.5f
                    val dy = p.y - 0.5f
                    Point2D(0.5f + dx * cosA - dy * sinA, 0.5f + dx * sinA + dy * cosA)
                }
                prims.add(
                    VisualPrimitive.FreehandPath(
                        id = "fh-sym-${k}-${UUID.randomUUID().toString().take(4)}",
                        points = rotPts,
                        strokeHex = st.drawColorHex,
                        strokeWidth = st.drawStrokeWidth
                    )
                )
            }
        }
        val firstLayer = doc.layers.firstOrNull() ?: VisualLayer("layer-1", "Sketch Layer")
        val updatedLayer = firstLayer.copy(primitives = firstLayer.primitives + prims)
        val updatedDoc = doc.copy(
            layers = listOf(updatedLayer) + doc.layers.drop(1)
        )
        _state.update { it.copy(visualDoc = updatedDoc) }
    }

    fun updateVisualTransform(scale: Float? = null, rotationDeg: Float? = null, opacity: Float? = null, animated: Boolean? = null) {
        val doc = _state.value.visualDoc ?: return
        val updatedLayers = doc.layers.mapIndexed { idx, layer ->
            if (idx == 0) {
                layer.copy(
                    scale = scale ?: layer.scale,
                    rotationDeg = rotationDeg ?: layer.rotationDeg,
                    opacity = opacity ?: layer.opacity
                )
            } else layer
        }
        _state.update {
            it.copy(
                visualDoc = doc.copy(
                    layers = updatedLayers,
                    animationEnabled = animated ?: doc.animationEnabled
                )
            )
        }
    }

    fun setDrawBrush(colorHex: String? = null, width: Float? = null, symmetryFolds: Int? = null) {
        _state.update {
            it.copy(
                drawColorHex = colorHex ?: it.drawColorHex,
                drawStrokeWidth = width ?: it.drawStrokeWidth,
                drawSymmetryFolds = symmetryFolds ?: it.drawSymmetryFolds
            )
        }
    }

    fun launchDrawActivity(prompt: String, symmetryFolds: Int = 1, animate: Boolean = false) {
        val doc = hub.visualNLParser.generateFromPrompt(
            rawPrompt = prompt,
            seed = System.currentTimeMillis() % 10000L,
            discoveryNodes = _state.value.discoveryNodes,
            discoveryEdges = _state.value.discoveryEdges
        ).copy(animationEnabled = animate)
        _state.update {
            it.copy(
                activeMode = PrismMode.DRAW,
                drawPrompt = prompt,
                drawSymmetryFolds = symmetryFolds,
                visualDoc = doc,
                statusBanner = "DRAW Activity: ${doc.title}"
            )
        }
    }

    fun insertEmojiOrGlyph(glyph: String) {
        commitTextDirect(glyph, replaceBuffer = false)
        _state.update { st ->
            val updated = (listOf(glyph) + st.recentGlyphs.filterNot { it == glyph }).take(16)
            st.copy(recentGlyphs = updated)
        }
    }

    fun togglePinFrontMode(modeName: String) {
        if (modeName == PrismMode.TYPE.name) return
        val current = _state.value.pinnedFrontModes.toMutableList()
        if (modeName in current) {
            current.remove(modeName)
        } else {
            current.add(modeName)
        }
        val encoded = Json.encodeToString(current)
        _state.update { it.copy(pinnedFrontModes = current) }
        hub.scope.launch {
            hub.preferences.update { prefs -> prefs.copy(pinnedFrontModesJson = encoded) }
        }
    }

    fun saveWordGoodie(label: String, textToInsert: String, pinToFront: Boolean = true) {
        val cleanText = textToInsert.ifBlank { label }.trim()
        if (cleanText.isBlank()) return
        val cleanLabel = label.ifBlank { cleanText.take(12) }.trim()
        val entry = SavedWordGoodie(
            id = "wg-${UUID.randomUUID().toString().take(8)}",
            label = cleanLabel,
            textToInsert = if (cleanText.endsWith(" ")) cleanText else "$cleanText ",
            pinnedToFront = pinToFront
        )
        val updated = listOf(entry) + _state.value.savedWordGoodies
        val encoded = Json.encodeToString(updated)
        _state.update {
            it.copy(
                savedWordGoodies = updated,
                statusBanner = "Saved goodie '${entry.label}'${if (pinToFront) " to front bar" else ""}"
            )
        }
        hub.scope.launch {
            hub.preferences.update { prefs -> prefs.copy(savedGoodiesJson = encoded) }
        }
    }

    fun togglePinWordGoodie(id: String) {
        val updated = _state.value.savedWordGoodies.map {
            if (it.id == id) it.copy(pinnedToFront = !it.pinnedToFront) else it
        }
        val encoded = Json.encodeToString(updated)
        _state.update { it.copy(savedWordGoodies = updated) }
        hub.scope.launch {
            hub.preferences.update { prefs -> prefs.copy(savedGoodiesJson = encoded) }
        }
    }

    fun deleteWordGoodie(id: String) {
        val updated = _state.value.savedWordGoodies.filterNot { it.id == id }
        val encoded = Json.encodeToString(updated)
        _state.update { it.copy(savedWordGoodies = updated) }
        hub.scope.launch {
            hub.preferences.update { prefs -> prefs.copy(savedGoodiesJson = encoded) }
        }
    }

    fun insertWordGoodie(goodie: SavedWordGoodie) {
        commitTextDirect(goodie.textToInsert, replaceBuffer = false)
    }

    fun selectThemePreset(presetId: String) {
        val preset = com.example.ui.theme.PrismAccentPreset.fromId(presetId)
        hub.scope.launch {
            hub.preferences.update {
                it.copy(
                    accentPresetId = preset.id,
                    darkTheme = !preset.palette.isLight
                )
            }
        }
        _state.update { it.copy(statusBanner = "Theme: ${preset.label}") }
    }

    fun clearVisualCanvas() {
        _state.update {
            it.copy(
                visualDoc = VisualDocument(
                    id = "vis-blank-${UUID.randomUUID().toString().take(6)}",
                    title = "Blank Procedural Canvas",
                    category = "Sketch",
                    promptSource = "",
                    layers = listOf(VisualLayer("layer-1", "Main Layer", primitives = emptyList()))
                )
            )
        }
    }

    fun saveAndExportVisual(format: String, insertToTarget: Boolean) {
        val doc = _state.value.visualDoc ?: return
        hub.scope.launch {
            hub.saveVisualRecipe(doc)
            val (file, uri) = hub.exportVisualArtifact(doc, format)
            val mime = when (format.lowercase()) {
                "svg" -> "image/svg+xml"
                "gif" -> "image/gif"
                "obj" -> "text/plain"
                "json" -> "application/json"
                else -> "image/png"
            }
            var inserted = false
            if (insertToTarget && (mime == "image/png" || mime == "image/gif")) {
                inserted = target.commitRichImage(uri, mime, doc.title)
            }
            if (insertToTarget && !inserted) {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, doc.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(share, "Share ${doc.title}").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            }
            _state.update {
                it.copy(
                    exportedArtifactMessage = if (inserted) {
                        "Inserted ${format.uppercase()} into app (${file.name})"
                    } else {
                        "Saved & exported ${format.uppercase()}: ${file.name}"
                    },
                    statusBanner = "Visual recipe saved (${format.uppercase()})"
                )
            }
        }
    }

    // --- DEV Mode ---
    fun updateDevCode(code: String) {
        _state.update { it.copy(devCode = code) }
    }

    fun analyzeDevCode(code: String = _state.value.devCode) {
        val staticRep = hub.devModeEngine.analyzeStatic(code)
        _state.update { it.copy(devStaticReport = staticRep) }
    }

    fun executeDevJs(code: String = _state.value.devCode) {
        val exec = hub.devModeEngine.executeJavaScript(code)
        val staticRep = hub.devModeEngine.analyzeStatic(code)
        _state.update { it.copy(devExecResult = exec, devStaticReport = staticRep) }
    }

    // --- TALK Mode ---
    fun setVoiceFormat(fmt: String) {
        _state.update { it.copy(voiceFormat = fmt) }
    }

    fun toggleVoiceListening() {
        if (_state.value.isPasswordField) return
        if (_state.value.isVoiceListening) {
            hub.voiceEngine.stopListening()
            _state.update { it.copy(isVoiceListening = false) }
            return
        }
        if (!hub.voiceEngine.hasRecordAudioPermission()) {
            _state.update { it.copy(statusBanner = "Microphone permission needed — grant RECORD_AUDIO in TALK or Hub.") }
            return
        }
        _state.update { it.copy(isVoiceListening = true, voicePartial = "Listening on-device...") }
        val session = sessionId
        hub.voiceEngine.startListening(
            allowNetworkFallback = hub.settings.value.voiceExternalUploadAllowed,
            enrolledSpeakerName = hub.settings.value.enrolledSpeakerName,
            enrolledPitchHz = hub.settings.value.enrolledSpeakerPitchHz,
            onPartial = { partial -> if (session == sessionId) _state.update { it.copy(voicePartial = partial) } },
            onSegmentReady = segment@{ seg, cmd ->
                if (session != sessionId) return@segment
                _state.update { it.copy(isVoiceListening = false, voicePartial = "") }
                when (cmd) {
                    VoiceCommandResult.SWITCH_MATH -> setMode(PrismMode.MATH)
                    VoiceCommandResult.SWITCH_DRAW -> setMode(PrismMode.DRAW)
                    VoiceCommandResult.SWITCH_PRISM -> setMode(PrismMode.PRISM)
                    VoiceCommandResult.SWITCH_RECEIPTS -> setMode(PrismMode.RECEIPTS)
                    VoiceCommandResult.UNDO -> undo()
                    VoiceCommandResult.REPHRASE_SASSY -> {
                        val sassy = hub.rephrasingEngine.rephrase(seg.text, RephraseStyle.SASSY)
                        commitTextDirect(sassy.output + " ")
                    }
                    VoiceCommandResult.NONE -> {
                        _state.update { st -> st.copy(voiceSegments = st.voiceSegments + seg, voicePartial = "") }
                        commitTextDirect(seg.text + " ")
                    }
                }
            },
            onError = { err -> if (session == sessionId) _state.update { it.copy(isVoiceListening = false, statusBanner = err) } }
        )
    }

    // --- AUTOMATA Mode ---
    fun runMacro(macro: MacroEntity, replaceTrigger: String? = null) {
        val current = if (replaceTrigger != null) {
            _state.value.bufferText.removeSuffix(replaceTrigger).trimEnd()
        } else {
            _state.value.bufferText
        }
        val outcome = hub.automationEngine.execute(macro, current, _state.value.copiedClipboardLatest)
        if (outcome.ok && outcome.outputText.isNotBlank() && replaceTrigger != null) {
            commitTextDirect(_state.value.bufferText.removeSuffix(replaceTrigger) + outcome.outputText, true)
        } else if (outcome.ok && outcome.outputText.isNotBlank()) {
            commitTextDirect(outcome.outputText, replaceBuffer = replaceTrigger == null && _state.value.bufferText.isNotBlank())
        }
        if (learningAllowed()) hub.scope.launch {
            hub.logMacroRun(
                MacroExecutionOutcomeInfo(macro.id, macro.name, current, outcome.outputText, outcome.ok)
            )
        }
        _state.update { it.copy(lastMacroOutcome = outcome, statusBanner = if (outcome.ok) "Macro '${macro.name}' executed" else "Macro failed") }
    }

    private fun pushUndoSnapshot(text: String) {
        if (_state.value.isPasswordField) return
        if (undoStack.lastOrNull() != text) {
            undoStack.addLast(text)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
        }
    }

    private fun currentPartialToken(text: String): String {
        if (text.isEmpty()) return ""
        val last = text.last()
        if (last.isWhitespace() || last in setOf('.', ',', '!', '?', ';', ':', ')', ']', '}')) return ""
        return text.takeLastWhile { it.isLetterOrDigit() || it == '\'' || it == '-' || it == '/' }
    }

    private fun extractWordBeforePartial(text: String): String {
        val trimmed = text.dropLast(currentPartialToken(text).length).trimEnd()
        return trimmed.takeLastWhile { it.isLetter() || it == '\'' }
    }

    private fun extractLastWord(text: String): String {
        val trimmed = text.trimEnd { !it.isLetterOrDigit() }
        return trimmed.takeLastWhile { it.isLetter() || it == '\'' || it == '-' }
    }
}

/** Keep automatic edits narrower than optional tone rewrites. */
internal fun sharpenPrompt(text: String): String {
    if (text.length !in 12..1499 || text.trimStart().startsWith("/") ||
        text.any { it in "\n\r\t\"“”{}[]<>" || it.code == 96 } ||
        text.contains("://") || text.contains('@')) return text
    val cleaned = text
        .replace(Regex("^(?:hey[, ]+)?(?:can|could|would) you (?:please )?(?=(?:help|write|show|explain|find|check|fix|review|list|compare|build|create|give|tell|make|summarize|look)\\b)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\bin order to\\b", RegexOption.IGNORE_CASE), "to")
        .replace(Regex("\\bdue to the fact that\\b", RegexOption.IGNORE_CASE), "because")
        .replace(Regex("\\bat this point in time\\b", RegexOption.IGNORE_CASE), "now")
        .replace(Regex(" {2,}"), " ")
    return if (cleaned != text) cleaned.replaceFirstChar { it.uppercase() } else text
}
