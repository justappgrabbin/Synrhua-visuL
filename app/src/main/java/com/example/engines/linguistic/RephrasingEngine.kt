package com.example.engines.linguistic

/**
 * Non-LLM Real-Time Rephrasing Engine supporting all 13 Prism styles
 * with adjustable tone intensity (0.0..1.0) while preserving factual claims & intent.
 */

enum class RephraseStyle(val label: String) {
    ORIGINAL("Original"),
    SASSY("Sassy"),
    ASSERTIVE("Assertive"),
    PROFESSIONAL("Professional"),
    ACADEMIC("Academic"),
    TECHNICAL("Technical"),
    DIPLOMATIC("Diplomatic"),
    CASUAL("Casual"),
    PERSUASIVE("Persuasive"),
    CONCISE("Concise"),
    ELABORATIVE("Elaborative"),
    DIRECT("Direct"),
    HUMOROUS("Humorous")
}

data class RephraseAlternative(
    val style: RephraseStyle,
    val intensity: Float,
    val output: String,
    val transformationsApplied: List<String>
)

class RephrasingEngine {
    private val casualToProfessional = mapOf(
        "can't" to "cannot", "won't" to "will not", "don't" to "do not", "doesn't" to "does not",
        "didn't" to "did not", "i'm" to "I am", "it's" to "it is", "we're" to "we are",
        "fix" to "resolve", "broken" to "non-operational", "check" to "verify", "need" to "require",
        "want" to "would like", "help" to "assist", "tell" to "inform", "show" to "demonstrate",
        "get" to "obtain", "make" to "produce", "big" to "substantial", "fast" to "rapid",
        "wrong" to "incorrect", "good" to "effective", "bad" to "suboptimal", "maybe" to "potentially",
        "really" to "significantly", "a lot" to "substantially", "stuff" to "items", "things" to "elements"
    )

    private val academicLexicon = mapOf(
        "shows" to "demonstrates", "show" to "demonstrate", "proves" to "establishes",
        "use" to "utilize", "uses" to "utilizes", "think" to "hypothesize", "look at" to "examine",
        "find" to "identify", "change" to "modify", "same" to "isomorphic", "about" to "regarding",
        "but" to "however", "so" to "consequently", "also" to "furthermore", "because" to "given that"
    )

    private val technicalLexicon = mapOf(
        "break" to "degrade", "works" to "executes deterministically", "work" to "execute",
        "run" to "execute", "save" to "persist", "send" to "transmit", "check" to "validate",
        "problem" to "fault condition", "bug" to "defect", "idea" to "architecture",
        "connect" to "integrate", "data" to "structured payload", "fast" to "low-latency"
    )

    private val conciseReplacements = listOf(
        Regex("\\bin order to\\b", RegexOption.IGNORE_CASE) to "to",
        Regex("\\bdue to the fact that\\b", RegexOption.IGNORE_CASE) to "because",
        Regex("\\bat this point in time\\b", RegexOption.IGNORE_CASE) to "now",
        Regex("\\bfor the purpose of\\b", RegexOption.IGNORE_CASE) to "for",
        Regex("\\bi think that\\b", RegexOption.IGNORE_CASE) to "",
        Regex("\\bbasically\\b", RegexOption.IGNORE_CASE) to "",
        Regex("\\bactually\\b", RegexOption.IGNORE_CASE) to "",
        Regex("\\bjust\\b", RegexOption.IGNORE_CASE) to ""
    )

    fun rephrase(
        text: String,
        style: RephraseStyle,
        intensity: Float = 0.7f
    ): RephraseAlternative {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || style == RephraseStyle.ORIGINAL) {
            return RephraseAlternative(style, intensity, trimmed, listOf("Preserved original personal expression"))
        }

        val high = intensity >= 0.65f
        val ops = mutableListOf<String>()
        var result = trimmed

        when (style) {
            RephraseStyle.PROFESSIONAL -> {
                result = replaceLexicon(result, casualToProfessional, ops)
                if (high && !result.endsWith(".") && !result.endsWith("?") && !result.endsWith("!")) {
                    result += "."
                }
                result = capitalizeSentence(result)
            }
            RephraseStyle.ACADEMIC -> {
                result = replaceLexicon(result, casualToProfessional + academicLexicon, ops)
                if (high && !result.startsWith("Notably,", true)) {
                    result = "Notably, ${lowercaseFirst(result)}"
                    ops.add("Added academic discourse marker")
                }
            }
            RephraseStyle.TECHNICAL -> {
                result = replaceLexicon(result, casualToProfessional + technicalLexicon, ops)
                if (high && !result.startsWith("Specification:", true)) {
                    result = "Spec: $result"
                    ops.add("Applied technical specification framing")
                }
            }
            RephraseStyle.DIPLOMATIC -> {
                result = result.replace(Regex("\\byou are wrong\\b", RegexOption.IGNORE_CASE), "our readings differ on this point")
                    .replace(Regex("\\byou failed to\\b", RegexOption.IGNORE_CASE), "this step appears incomplete")
                    .replace(Regex("\\bmust\\b", RegexOption.IGNORE_CASE), "would benefit from")
                if (high) {
                    result = "To align clearly on next steps: ${lowercaseFirst(result)}"
                }
                ops.add("Softened confrontational framing while keeping claim intact")
            }
            RephraseStyle.ASSERTIVE -> {
                result = result.replace(Regex("\\b(maybe|perhaps|sort of|kind of|i guess|just)\\b", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("\\s{2,}"), " ").trim()
                if (high) {
                    result = result.replace(Regex("\\bcould\\b", RegexOption.IGNORE_CASE), "will")
                        .replace(Regex("\\bmight\\b", RegexOption.IGNORE_CASE), "will")
                }
                result = capitalizeSentence(result)
                ops.add("Removed hedging modifiers")
            }
            RephraseStyle.SASSY -> {
                result = result.replace(Regex("\\bplease\\b", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("\\s{2,}"), " ").trim()
                val prefix = if (high) "Let's be real — " else "Quick reality check: "
                val suffix = if (high) " Obviously." else ""
                result = "$prefix${lowercaseFirst(result).trimEnd('.')}$suffix"
                ops.add("Injected sassy rhetorical emphasis")
            }
            RephraseStyle.CASUAL -> {
                result = result.replace("cannot", "can't")
                    .replace("do not", "don't")
                    .replace("will not", "won't")
                    .replace("require", "need")
                    .replace("verify", "check")
                if (high && !result.startsWith("Hey,", true)) result = "Hey — ${lowercaseFirst(result)}"
                ops.add("Relaxed register and contracted auxiliaries")
            }
            RephraseStyle.PERSUASIVE -> {
                val lead = if (high) "Here is why this matters directly: " else "Notice the key advantage: "
                result = "$lead${lowercaseFirst(result)}"
                ops.add("Added causal-value framing")
            }
            RephraseStyle.CONCISE -> {
                for ((regex, repl) in conciseReplacements) {
                    result = result.replace(regex, repl)
                }
                result = result.replace(Regex("\\s{2,}"), " ").trim()
                result = capitalizeSentence(result)
                ops.add("Pruned redundant filler phrases")
            }
            RephraseStyle.ELABORATIVE -> {
                result = replaceLexicon(result, academicLexicon, ops)
                val ext = if (high) " Specifically, every premise and boundary condition remains explicit so the conclusion stays verifiable." else " In practice, this clarifies both the mechanism and expected outcome."
                result = "${result.trimEnd('.')}.$ext"
                ops.add("Expanded structural explanation")
            }
            RephraseStyle.DIRECT -> {
                result = result.replace(Regex("^(hey|hi|hello|please note that|i just wanted to say that)[,\\s]+", RegexOption.IGNORE_CASE), "")
                for ((regex, repl) in conciseReplacements) result = result.replace(regex, repl)
                result = capitalizeSentence(result.replace(Regex("\\s{2,}"), " ").trim())
                ops.add("Stripped preamble for direct delivery")
            }
            RephraseStyle.HUMOROUS -> {
                val tag = if (high) " (no crystal ball required, just pure math)." else " (yes, really)."
                result = "${result.trimEnd('.')}$tag"
                ops.add("Appended dry wit parenthetical")
            }
            RephraseStyle.ORIGINAL -> Unit
        }
        return RephraseAlternative(style, intensity, result, ops.distinct())
    }

    private fun replaceLexicon(input: String, map: Map<String, String>, ops: MutableList<String>): String {
        var out = input
        for ((src, dst) in map) {
            val re = Regex("\\b${Regex.escape(src)}\\b", RegexOption.IGNORE_CASE)
            if (re.containsMatchIn(out)) {
                out = out.replace(re) { match ->
                    val orig = match.value
                    if (orig.firstOrNull()?.isUpperCase() == true) dst.replaceFirstChar { it.uppercaseChar() } else dst
                }
                ops.add("Substituted '$src' -> '$dst'")
            }
        }
        return out
    }

    private fun capitalizeSentence(s: String): String =
        s.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    private fun lowercaseFirst(s: String): String =
        s.trim().replaceFirstChar { it.lowercase() }
}
