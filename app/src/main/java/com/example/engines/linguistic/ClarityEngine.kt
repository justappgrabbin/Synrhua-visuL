package com.example.engines.linguistic

import com.example.engines.upstream.ComputationalGrammarCoder
import com.example.engines.upstream.DiseminerEngine

/**
 * Communication Clarity Engine:
 * Identifies ambiguity, unclear pronoun references, contradictory statements,
 * tone-misinterpretation risks, speech-act confusion, literal vs figurative ambiguity,
 * and topic shifts without softening or censoring the user's position.
 */

data class ClarityIssue(
    val category: String,
    val span: String,
    val explanation: String,
    val suggestion: String
)

data class ClarityReport(
    val score: Double, // 0..100 clarity score
    val speechAct: String, // Question, Instruction, Claim, Observation
    val issues: List<ClarityIssue>,
    val ambiguousWords: List<String>
)

class ClarityEngine(
    private val grammarCoder: ComputationalGrammarCoder,
    private val diseminer: DiseminerEngine
) {
    private val vaguePronouns = Regex("\\b(it|this|that|they|them|those|these)\\b", RegexOption.IGNORE_CASE)
    private val figurativeMarkers = Regex("\\b(kill|dead|fire|insane|crazy|exploded|literally|forever|always|never)\\b", RegexOption.IGNORE_CASE)
    private val terseCommand = Regex("^(fix|do|send|stop|check|give|make)\\b", RegexOption.IGNORE_CASE)

    fun analyze(
        outgoing: String,
        incomingContext: String = ""
    ): ClarityReport {
        val text = outgoing.trim()
        if (text.isEmpty()) {
            return ClarityReport(100.0, "Observation", emptyList(), emptyList())
        }

        val issues = mutableListOf<ClarityIssue>()
        val coded = grammarCoder.code(text)
        val claims = diseminer.extractClaims(text, "clarity-outgoing")

        // 1. Speech-act classification (Question vs Instruction vs Claim vs Observation)
        val hasQuestionWord = Regex("^(who|what|when|where|why|how|is|are|can|could|would|should|do|does)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)
        val speechAct = when {
            text.endsWith("?") -> "Question"
            hasQuestionWord && !text.endsWith("?") -> {
                issues.add(
                    ClarityIssue(
                        category = "Question vs Statement Confusion",
                        span = text.take(40),
                        explanation = "Starts like a question ('${text.split(" ").firstOrNull()}') without a trailing '?'; a reader may read this as a claim or instruction.",
                        suggestion = "${text.trimEnd('.')}?"
                    )
                )
                "Question / Ambiguous"
            }
            terseCommand.containsMatchIn(text) -> "Instruction"
            claims.isNotEmpty() -> "Claim"
            else -> "Observation"
        }

        // 2. Unclear references (dangling pronouns at sentence start or without antecedent)
        val firstWord = text.split(Regex("\\s+")).firstOrNull().orEmpty()
        if (vaguePronouns.matches(firstWord) && incomingContext.isBlank()) {
            issues.add(
                ClarityIssue(
                    category = "Unclear Reference",
                    span = firstWord,
                    explanation = "Opening with '$firstWord' without naming the referent can cause the reader to attach it to the wrong prior noun.",
                    suggestion = "Replace '$firstWord' with the explicit noun or subject."
                )
            )
        }

        // 3. Lexical / syntactic ambiguity from ComputationalGrammarCoder
        if (coded.ambiguous.size >= 3) {
            issues.add(
                ClarityIssue(
                    category = "Grammatical / Lexical Ambiguity",
                    span = coded.ambiguous.take(3).joinToString(", "),
                    explanation = "Multiple tokens (${coded.ambiguous.take(3).joinToString(", ")}) have unresolved noun/verb/modifier roles without bracketing context.",
                    suggestion = "Add explicit determiners or prepositions to pin down the intended role."
                )
            )
        }

        // 4. Contradictions detected by Diseminer
        val contradictions = claims.filter { it.contradictions.isNotEmpty() }
        if (contradictions.isNotEmpty()) {
            issues.add(
                ClarityIssue(
                    category = "Internal Contradiction",
                    span = contradictions.first().text,
                    explanation = "Two clauses assert opposing polarity about '${contradictions.first().subject}'.",
                    suggestion = "Clarify the condition or scope separating the two statements."
                )
            )
        }

        // 5. Literal vs figurative risk
        val fig = figurativeMarkers.find(text)
        if (fig != null) {
            issues.add(
                ClarityIssue(
                    category = "Literal vs Figurative Distinction",
                    span = fig.value,
                    explanation = "'${fig.value}' is frequently interpreted either literally/hyperbolically or figuratively depending on domain.",
                    suggestion = "State whether '${fig.value}' is strict/quantitative or idiomatic if precision matters."
                )
            )
        }

        // 6. Topic shift vs incoming message
        if (incomingContext.isNotBlank()) {
            val inTokens = diseminer.tokenize(incomingContext).toSet()
            val outTokens = diseminer.tokenize(text).toSet()
            if (inTokens.isNotEmpty() && outTokens.isNotEmpty()) {
                val overlap = inTokens.count { it in outTokens }
                if (overlap == 0 && outTokens.size >= 3) {
                    issues.add(
                        ClarityIssue(
                            category = "Conversation Subject Shift",
                            span = text.take(40),
                            explanation = "No shared content terms with the incoming message; the reader may think this answers the previous question when you changed topics.",
                            suggestion = "Add a brief transition marker (e.g., 'On a separate topic: ...')."
                        )
                    )
                }
            }
        }

        // 7. Potentially misinterpreted terse tone
        if (text.length < 25 && text.endsWith(".") && terseCommand.containsMatchIn(text)) {
            issues.add(
                ClarityIssue(
                    category = "Potentially Misinterpreted Tone",
                    span = text,
                    explanation = "Short imperative ending in a period may read as abrupt or urgent when intended neutrally.",
                    suggestion = "Keep your exact point, and optionally specify urgency/priority explicitly."
                )
            )
        }

        val score = (100.0 - issues.size * 14.0).coerceIn(15.0, 100.0)
        return ClarityReport(score, speechAct, issues, coded.ambiguous)
    }
}
