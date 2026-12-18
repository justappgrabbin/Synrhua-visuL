package com.example.engines.neural

import com.example.engines.upstream.ComputationalGrammarCoder
import com.example.engines.upstream.EnhancedDiseminer
import kotlin.math.min

/**
 * Creator-Program-compliant Context-Aware Watcher & Auto-Reward Evaluator.
 * Operates strictly within Android InputMethodService boundaries:
 * - Reads active app package via EditorInfo.packageName (ChatGPT, Claude, Gemini, IDEs, Messaging, Browsers)
 * - Observes typed/selected input text & active clipboard changes when user copies AI responses
 * - Computes automatic experience rewards without BIND_ACCESSIBILITY_SERVICE or NotificationListenerService
 */

enum class AppContextCategory(val label: String) {
    AI_ASSISTANT("AI Assistant (ChatGPT/Claude/Gemini)"),
    CODE_EDITOR("Code / Terminal"),
    MESSAGING("Messaging / Social"),
    BROWSER("Browser / Research"),
    NOTES_DOCS("Notes / Writing"),
    GENERAL("General App")
}

data class WatchedContextState(
    val packageName: String,
    val appCategory: AppContextCategory,
    val currentText: String,
    val clipboardResponse: String,
    val proactiveAction: ProactiveAction,
    val proactiveConfidence: Double,
    val proactiveReason: String,
    val lastAutoReward: Double?,
    val lastRewardReason: String,
    val featureVector: DoubleArray
)

data class AutoRewardOutcome(
    val reward: Double,
    val tdError: Double,
    val reason: String,
    val action: ProactiveAction
)

class ContextAwareWatcher(
    val neuralNet: ExperientialNeuralNet,
    private val diseminer: EnhancedDiseminer,
    private val grammarCoder: ComputationalGrammarCoder
) {
    private var lastPromptSent: String = ""
    private var lastCopiedResponse: String = ""
    private var lastActionProposed: ProactiveAction = ProactiveAction.TYPE_PREDICT
    private var lastFeatures: DoubleArray = DoubleArray(neuralNet.inputSize)
    private var recentAcceptStreak: Double = 0.0

    companion object {
        private val AI_PACKAGES = setOf(
            "com.openai.chatgpt",
            "com.anthropic.claude",
            "com.google.android.apps.bard",
            "ai.perplexity.app.android",
            "com.microsoft.copilot",
            "com.deepseek.chat"
        )
        private val CODE_PACKAGES = setOf(
            "com.termux",
            "com.aide.ui",
            "io.spck",
            "com.github.android",
            "com.foxdebug.acode",
            "com.replit.app"
        )
        private val MESSAGING_PACKAGES = setOf(
            "com.whatsapp",
            "org.telegram.messenger",
            "com.discord",
            "com.slack",
            "com.google.android.apps.messaging",
            "com.instagram.android"
        )
        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.duckduckgo.mobile.android"
        )

        private val MATH_SIGNAL_RE = Regex("(\\d+\\s*[+\\-*/^=]\\s*\\d+|\\b(solve|derivative|integral|matrix|sin|cos|tan|sqrt|equation|sum of|probability|variance|ratio|fibonacci|prime)\\b)", RegexOption.IGNORE_CASE)
        private val CLAIM_SIGNAL_RE = Regex("\\b(always|never|percent|%|according to|study|research|invented|discovered|causes|proves|million|billion|founded in)\\b", RegexOption.IGNORE_CASE)
        private val ETYMO_SIGNAL_RE = Regex("\\b(etymology|root of|origin of|morpheme|prefix|suffix|cognate|latin|greek|sanskrit|means|derived from)\\b", RegexOption.IGNORE_CASE)
        private val PATTERN_SIGNAL_RE = Regex("(\\b(pattern|sequence|symmetry|isomorph|correspond|ratio|cycle|recursive)\\b|\\d+\\s*,\\s*\\d+\\s*,\\s*\\d+)", RegexOption.IGNORE_CASE)
        private val CODE_SIGNAL_RE = Regex("(function\\s+|const\\s+|val\\s+|def\\s+|class\\s+|=>|\\{\\}|SELECT\\s+|git\\s+|regex|json)", RegexOption.IGNORE_CASE)
        private val VISUAL_SIGNAL_RE = Regex("\\b(draw|plot|graph|chart|diagram|fractal|svg|tessellation|l-system|3d|torus|spiral|flowchart|visualize|sketch)\\b", RegexOption.IGNORE_CASE)
        private val REPROMPT_CORRECTION_RE = Regex("\\b(no,|that's wrong|try again|you misunderstood|not what i meant|fix that|re-read|actually i wanted)\\b", RegexOption.IGNORE_CASE)
    }

    fun isKnownAssistant(packageName: String): Boolean = packageName in AI_PACKAGES

    fun classifyPackage(packageName: String): AppContextCategory {
        val pkg = packageName.lowercase()
        return when {
            pkg in AI_PACKAGES || "chatgpt" in pkg || "claude" in pkg || "gemini" in pkg || "perplexity" in pkg -> AppContextCategory.AI_ASSISTANT
            pkg in CODE_PACKAGES || "termux" in pkg || "code" in pkg || "git" in pkg || "ide" in pkg -> AppContextCategory.CODE_EDITOR
            pkg in MESSAGING_PACKAGES || "chat" in pkg || "msg" in pkg || "sms" in pkg || "mail" in pkg -> AppContextCategory.MESSAGING
            pkg in BROWSER_PACKAGES || "browser" in pkg || "chrome" in pkg -> AppContextCategory.BROWSER
            "note" in pkg || "docs" in pkg || "obsidian" in pkg || "notion" in pkg -> AppContextCategory.NOTES_DOCS
            else -> AppContextCategory.GENERAL
        }
    }

    fun extractFeatures(packageName: String, text: String, clipboardText: String): DoubleArray {
        val cat = classifyPackage(packageName)
        val f = DoubleArray(neuralNet.inputSize)
        f[0] = if (cat == AppContextCategory.AI_ASSISTANT) 1.0 else 0.0
        f[1] = if (cat == AppContextCategory.CODE_EDITOR) 1.0 else 0.0
        f[2] = if (cat == AppContextCategory.MESSAGING) 1.0 else 0.0
        f[3] = if (cat == AppContextCategory.BROWSER) 1.0 else 0.0
        f[4] = if (cat == AppContextCategory.NOTES_DOCS) 1.0 else 0.0

        f[5] = if (MATH_SIGNAL_RE.containsMatchIn(text)) 1.0 else 0.0
        f[6] = if (CLAIM_SIGNAL_RE.containsMatchIn(text)) 1.0 else 0.0
        f[7] = if (ETYMO_SIGNAL_RE.containsMatchIn(text)) 1.0 else 0.0
        f[8] = if (PATTERN_SIGNAL_RE.containsMatchIn(text)) 1.0 else 0.0
        f[9] = if (CODE_SIGNAL_RE.containsMatchIn(text)) 1.0 else 0.0
        f[10] = if (VISUAL_SIGNAL_RE.containsMatchIn(text)) 1.0 else 0.0

        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        f[11] = min(words.size / 30.0, 1.0)
        f[12] = if (text.contains("?")) 1.0 else 0.0
        f[13] = if (text.contains("!")) 1.0 else 0.0

        val sense = if (words.size >= 2) diseminer.observe(text) else null
        f[14] = sense?.alert ?: 0.5
        f[15] = if (sense?.familiar == true) 1.0 else 0.0

        val coded = if (words.isNotEmpty() && words.size <= 32) grammarCoder.code(text) else null
        val ambRatio = if (coded != null && coded.words.isNotEmpty()) {
            coded.ambiguous.size.toDouble() / coded.words.size
        } else 0.0
        f[16] = ambRatio
        f[17] = if (clipboardText.length > 30) 1.0 else 0.0
        f[18] = if (clipboardText != lastCopiedResponse && clipboardText.length > 20) 1.0 else 0.0
        f[19] = recentAcceptStreak.coerceIn(-1.0, 1.0)
        f[20] = if (lastPromptSent.isNotBlank()) 1.0 else 0.0
        f[21] = if (REPROMPT_CORRECTION_RE.containsMatchIn(text)) 1.0 else 0.0
        f[22] = if (text.length > 100) 1.0 else 0.0
        f[23] = 1.0 // bias feature
        return f
    }

    fun observeContext(packageName: String, text: String, clipboardText: String): WatchedContextState {
        val category = classifyPackage(packageName)
        val features = extractFeatures(packageName, text, clipboardText)
        val prediction = neuralNet.predict(features)
        lastFeatures = features
        lastActionProposed = prediction.action

        val reason = buildString {
            append(category.label)
            when (prediction.action) {
                ProactiveAction.PROMPT_ENHANCE -> append(" · AI prompt structure detected")
                ProactiveAction.MATH_SOLVE -> append(" · mathematical expression/relationship active")
                ProactiveAction.RECEIPTS_VERIFY -> append(" · verifiable factual claim detected")
                ProactiveAction.ETYMO_DECOMPOSE -> append(" · lexical/etymological query active")
                ProactiveAction.DISCOVER_PATTERN -> append(" · sequence or cross-domain pattern detected")
                ProactiveAction.DEV_ASSIST -> append(" · code syntax/runtime pattern active")
                ProactiveAction.DRAW_VISUAL -> append(" · visual/procedural geometry cue detected")
                ProactiveAction.CLARITY_CHECK -> append(" · ambiguity ratio ${(features[16] * 100).toInt()}%")
                ProactiveAction.PRISM_REPHRASE -> append(" · style/tone modulation ready")
                ProactiveAction.TYPE_PREDICT -> append(" · adaptive predictive flow")
            }
        }

        return WatchedContextState(
            packageName = packageName,
            appCategory = category,
            currentText = text,
            clipboardResponse = clipboardText,
            proactiveAction = prediction.action,
            proactiveConfidence = prediction.probability,
            proactiveReason = reason,
            lastAutoReward = null,
            lastRewardReason = "",
            featureVector = features
        )
    }

    /**
     * Automatically evaluates responses copied/pasted from apps like ChatGPT,
     * comparing prompt intent vs response structure & user follow-up behavior.
     */
    fun evaluateCopiedAiResponse(
        packageName: String,
        promptText: String,
        responseText: String
    ): AutoRewardOutcome {
        val cat = classifyPackage(packageName)
        lastPromptSent = promptText
        lastCopiedResponse = responseText

        val claims = diseminer.deep.extractClaims(responseText, source = packageName)
        val contradictionCount = claims.sumOf { it.contradictions.size }
        val promptTokens = diseminer.deep.tokenize(promptText).toSet()
        val respTokens = diseminer.deep.tokenize(responseText).toSet()
        val overlap = if (promptTokens.isNotEmpty()) {
            promptTokens.count { it in respTokens }.toDouble() / promptTokens.size
        } else 0.5

        val isRefusalOrBoilerplate = Regex(
            "\\b(as an ai language model|cannot answer that|i'm sorry,? i cannot|unable to fulfill|do not have real-time)\\b",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(responseText)

        val reward = when {
            isRefusalOrBoilerplate -> -0.55
            responseText.length < 15 -> -0.35
            contradictionCount > 0 -> -0.45
            overlap >= 0.4 && claims.isNotEmpty() -> 0.75
            overlap >= 0.25 -> 0.55
            cat == AppContextCategory.AI_ASSISTANT && responseText.length > 80 -> 0.45
            else -> 0.15
        }
        val features = extractFeatures(packageName, promptText, responseText)
        val td = neuralNet.learnFromExperience(features, lastActionProposed, reward)
        recentAcceptStreak = (recentAcceptStreak * 0.7 + reward * 0.3).coerceIn(-1.0, 1.0)
        val reason = "Auto-evaluated ${cat.label} response (${claims.size} claims, ${contradictionCount} contradictions, ${(overlap * 100).toInt()}% topic alignment)"
        return AutoRewardOutcome(reward, td, reason, lastActionProposed)
    }

    fun recordUserFeedback(accepted: Boolean, action: ProactiveAction = lastActionProposed, explicitSignal: Double? = null): AutoRewardOutcome {
        val reward = explicitSignal ?: if (accepted) 0.85 else -0.55
        val td = neuralNet.learnFromExperience(lastFeatures, action, reward)
        recentAcceptStreak = (recentAcceptStreak * 0.6 + reward * 0.4).coerceIn(-1.0, 1.0)
        val reason = if (accepted) "Accepted proactive ${action.label}" else "Dismissed/overrode ${action.label}"
        return AutoRewardOutcome(reward, td, reason, action)
    }

    fun detectUserRepromptPenalty(packageName: String, newInput: String): AutoRewardOutcome? {
        if (!REPROMPT_CORRECTION_RE.containsMatchIn(newInput)) return null
        val features = extractFeatures(packageName, newInput, lastCopiedResponse)
        val reward = -0.50
        val td = neuralNet.learnFromExperience(features, lastActionProposed, reward)
        recentAcceptStreak = (recentAcceptStreak * 0.6 + reward * 0.4).coerceIn(-1.0, 1.0)
        return AutoRewardOutcome(reward, td, "Detected corrective re-prompt in $packageName", lastActionProposed)
    }
}
