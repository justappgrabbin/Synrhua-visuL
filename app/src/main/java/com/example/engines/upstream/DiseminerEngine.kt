package com.example.engines.upstream

import kotlin.math.ln
import kotlin.math.min

/**
 * Exact Kotlin port of:
 * - Generative-address-system/.../tool-15-diseminer.js (DiseminerEngine, Klein/Lieman/Lindstrom 1968)
 * - SynthAi/.../UPGRADES/adapters/EnhancedDiseminer.js (EnhancedDiseminer)
 * - Generative-address-system/.../engine/klein-distributional.js (DistributionalLexicon)
 */

fun mulberry32(seed: Long): () -> Double {
    var a = seed.toInt()
    return {
        a = (a + 0x6D2B79F5)
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        val unsigned = (t xor (t ushr 14)).toLong() and 0xFFFFFFFFL
        unsigned.toDouble() / 4294967296.0
    }
}

fun fnv1a32(str: String): Long {
    var h = 0x811c9dc5.toInt()
    for (ch in str) {
        h = h xor ch.code
        h *= 0x01000193
    }
    return h.toLong() and 0xFFFFFFFFL
}

data class ContextWindow(
    val left: List<String>,
    val right: List<String>,
    val position: Int
)

class DistributionalVector(val word: String) {
    val contexts = mutableListOf<ContextWindow>()
    val cooccurrence = linkedMapOf<String, Int>()
}

data class DiseminerSense(
    val alert: Boolean,
    val familiar: Double,
    val wordCount: Int,
    val knownWords: Int,
    val avgExposure: Double
)

data class DiseminerObserveResult(
    val sense: DiseminerSense,
    val words: Int
)

data class ClaimEvidenceSnippet(
    val text: String,
    val strength: Double
)

data class DiseminerClaim(
    val id: String,
    val text: String,
    val source: String,
    val subject: String,
    val predicate: String,
    val `object`: String,
    val confidence: Double,
    val evidence: List<ClaimEvidenceSnippet>,
    val contradictions: MutableList<String> = mutableListOf(),
    val supports: MutableList<String> = mutableListOf(),
    val modality: String
)

data class MonteCarloSimulation(
    val query: String,
    val seed: Long,
    val iterations: Int,
    val hypotheses: Int,
    val bestHypothesis: String,
    val bestProbability: Double,
    val confidenceInterval: List<Double>,
    val doubtBypassed: Boolean
)

data class EnhancedSenseResult(
    val alert: Double,
    val familiar: Boolean,
    val wordCount: Int,
    val knownWords: Int,
    val avgExposure: Double
)

class DiseminerEngine {
    val distributionalSpace = linkedMapOf<String, DistributionalVector>()
    val claims = linkedMapOf<String, DiseminerClaim>()
    val simulationHistory = mutableListOf<MonteCarloSimulation>()
    private var sequence = 0

    companion object {
        private val VERB_AUX = setOf(
            "is", "are", "was", "were", "has", "have", "had", "does", "do", "did",
            "can", "could", "will", "would", "shall", "should", "may", "might", "must"
        )
        private val NEGATION_WORDS = listOf("not", "no", "never", "none", "without", "against")
    }

    fun tokenize(text: String): List<String> =
        text.lowercase()
            .replace(Regex("[^a-zA-Z0-9\\s]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.length > 2 }

    fun observe(text: String): DiseminerObserveResult {
        val tokens = tokenize(text)
        val knownWords = tokens.count { distributionalSpace.containsKey(it) }
        val exposures = tokens.map { distributionalSpace[it]?.contexts?.size ?: 0 }

        for (i in tokens.indices) {
            val word = tokens[i]
            val vec = distributionalSpace.getOrPut(word) { DistributionalVector(word) }
            val left = tokens.subList(maxOf(0, i - 5), i).toList()
            val right = tokens.subList(i + 1, min(tokens.size, i + 6)).toList()
            vec.contexts.add(ContextWindow(left, right, i))
            for (cw in left + right) {
                vec.cooccurrence[cw] = (vec.cooccurrence[cw] ?: 0) + 1
            }
        }
        val wc = tokens.size
        val familiar = if (wc > 0) knownWords.toDouble() / wc else 0.0
        val avgExposure = if (wc > 0) exposures.sum().toDouble() / wc else 0.0
        return DiseminerObserveResult(
            sense = DiseminerSense(familiar < 0.5, familiar, wc, knownWords, avgExposure),
            words = distributionalSpace.size
        )
    }

    fun extractClaims(text: String, source: String = "observation"): List<DiseminerClaim> {
        val sentences = text.split(Regex("[.!?]+")).map { it.trim() }.filter { it.length > 10 }
        val extracted = mutableListOf<DiseminerClaim>()
        for (sentence in sentences) {
            val claim = extractClaimFromSentence(sentence, source)
            if (claim != null) {
                extracted.add(claim)
                claims[claim.id] = claim
            }
        }
        crossReferenceClaims(extracted)
        return extracted
    }

    fun extractClaimFromSentence(sentence: String, source: String): DiseminerClaim? {
        val tokens = tokenize(sentence)
        if (tokens.size < 3) return null
        val subject = tokens[0]
        val predIdx = tokens.indexOfFirstIndexed { idx, t -> idx > 0 && isVerb(t) }
        val predicate = if (predIdx >= 0) tokens[predIdx] else tokens[1]
        val actualPredIdx = tokens.indexOf(predicate)
        val obj = tokens.drop(actualPredIdx + 1).joinToString(" ").ifEmpty { tokens.last() }
        val modality = inferModality(sentence)
        val evidence = findEvidence(subject, predicate, obj)
        val conf = evidence.sumOf { it.strength } / (evidence.size.coerceAtLeast(1))
        return DiseminerClaim(
            id = "claim_${++sequence}",
            text = sentence,
            source = source,
            subject = subject,
            predicate = predicate,
            `object` = obj,
            confidence = conf,
            evidence = evidence,
            modality = modality
        )
    }

    private inline fun <T> List<T>.indexOfFirstIndexed(predicate: (Int, T) -> Boolean): Int {
        for (i in indices) if (predicate(i, this[i])) return i
        return -1
    }

    fun isVerb(word: String): Boolean =
        word.lowercase() in VERB_AUX || Regex("(ing|ed|en|s)$").containsMatchIn(word)

    fun inferModality(sentence: String): String {
        val lower = sentence.lowercase()
        return when {
            Regex("\\b(must|certainly|definitely|always|never|all)\\b").containsMatchIn(lower) -> "certain"
            Regex("\\b(probably|likely|most|generally|usually)\\b").containsMatchIn(lower) -> "probable"
            Regex("\\b(might|could|possibly|maybe|some)\\b").containsMatchIn(lower) -> "possible"
            Regex("\\b(think|believe|suggest|hypothesize|speculate)\\b").containsMatchIn(lower) -> "speculative"
            else -> "probable"
        }
    }

    fun findEvidence(subject: String, predicate: String, obj: String): List<ClaimEvidenceSnippet> {
        val evidence = mutableListOf<ClaimEvidenceSnippet>()
        for ((word, vec) in distributionalSpace) {
            if (word == subject || word == obj) {
                for (ctx in vec.contexts) {
                    val contextText = (ctx.left + word + ctx.right).joinToString(" ")
                    if (predicate in contextText || obj in contextText) {
                        evidence.add(ClaimEvidenceSnippet(contextText, 0.1))
                    }
                }
            }
        }
        return evidence.take(5)
    }

    fun crossReferenceClaims(list: List<DiseminerClaim>) {
        for (i in list.indices) {
            for (j in i + 1 until list.size) {
                val a = list[i]
                val b = list[j]
                if (a.subject == b.subject && a.predicate != b.predicate) {
                    val aNeg = NEGATION_WORDS.any { it in a.text.lowercase() }
                    val bNeg = NEGATION_WORDS.any { it in b.text.lowercase() }
                    if (aNeg != bNeg) {
                        a.contradictions.add(b.id)
                        b.contradictions.add(a.id)
                    }
                }
                if (a.subject == b.subject && a.predicate == b.predicate) {
                    a.supports.add(b.id)
                    b.supports.add(a.id)
                }
            }
        }
    }

    fun runMonteCarlo(query: String, iterations: Int = 1000, seed: Long? = null): MonteCarloSimulation {
        val actualSeed = seed ?: fnv1a32(query)
        val random = mulberry32(actualSeed)
        val hypotheses = generateHypotheses(query)
        val samples = mutableListOf<Pair<String, Double>>()
        var iteration = 0
        var converged = false
        while (iteration < iterations && !converged) {
            for (h in hypotheses) {
                val prior = 1.0 / hypotheses.size.coerceAtLeast(1)
                val jitter = 0.95 + random() * 0.1
                val evidenceWeight = min(calculateEvidenceWeight(h, query) * jitter, 1.0)
                val posterior = (prior * evidenceWeight) /
                    (prior * evidenceWeight + (1.0 - prior) * (1.0 - evidenceWeight) + 0.001)
                samples.add(h to posterior)
            }
            iteration += hypotheses.size
            if (iteration >= 100) {
                val recent = samples.takeLast(100)
                val mean = recent.sumOf { it.second } / recent.size
                val variance = recent.sumOf { (it.second - mean) * (it.second - mean) } / recent.size
                converged = variance < 0.01
            }
        }
        val best = samples.maxByOrNull { it.second } ?: ("" to 0.0)
        val probs = samples.map { it.second }.sorted()
        val ci = listOf(
            probs[(probs.size * 0.025).toInt().coerceIn(probs.indices)],
            probs[min((probs.size * 0.975).toInt(), probs.lastIndex)]
        )
        val sim = MonteCarloSimulation(
            query = query,
            seed = actualSeed,
            iterations = iteration,
            hypotheses = hypotheses.size,
            bestHypothesis = best.first,
            bestProbability = best.second,
            confidenceInterval = ci,
            doubtBypassed = best.second > 0.7 && ci[0] > 0.5
        )
        simulationHistory.add(sim)
        return sim
    }

    private fun generateHypotheses(query: String): List<String> {
        val tokens = tokenize(query)
        val set = linkedSetOf<String>()
        for (t in tokens) {
            distributionalSpace[t]?.cooccurrence?.keys?.forEach { target ->
                set.add("$t associates with $target")
            }
        }
        set.add("The answer to \"$query\" is positive")
        set.add("The answer to \"$query\" is negative")
        set.add("The answer to \"$query\" requires more context")
        return set.toList()
    }

    private fun calculateEvidenceWeight(hypothesis: String, query: String): Double {
        val hTokens = tokenize(hypothesis)
        val qTokens = tokenize(query)
        var weight = 0
        for (ht in hTokens) {
            val vec = distributionalSpace[ht] ?: continue
            for (qt in qTokens) {
                weight += vec.cooccurrence[qt] ?: 0
            }
        }
        return min(weight / 10.0, 1.0)
    }
}

class EnhancedDiseminer(val deep: DiseminerEngine = DiseminerEngine()) {
    private val cooccurrence = linkedMapOf<String, LinkedHashMap<String, Int>>()
    private val wordSeenCount = linkedMapOf<String, Int>()
    var messageCount = 0
        private set

    fun observe(text: String): EnhancedSenseResult {
        messageCount++
        val words = text.lowercase()
            .replace(Regex("[^\\w\\s]"), "")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.length > 2 }
        for (w in words) {
            wordSeenCount[w] = (wordSeenCount[w] ?: 0) + 1
            val ctx = cooccurrence.getOrPut(w) { linkedMapOf() }
            for (w2 in words) {
                if (w2 != w) ctx[w2] = (ctx[w2] ?: 0) + 1
            }
        }
        deep.observe(text)
        return sense(words)
    }

    fun sense(words: List<String>): EnhancedSenseResult {
        var totalEntropy = 0.0
        var known = 0
        var totalExposure = 0
        for (w in words) {
            val ctx = cooccurrence[w]
            totalExposure += wordSeenCount[w] ?: 0
            if (ctx == null || ctx.isEmpty()) {
                totalEntropy += 1.0
                continue
            }
            known++
            val total = ctx.values.sum().toDouble()
            var entropy = 0.0
            for (v in ctx.values) {
                val p = v / total
                entropy -= p * ln(p + 1e-9)
            }
            totalEntropy += min(1.0, entropy / ln(maxOf(ctx.size, 2).toDouble()))
        }
        val alert = if (words.isNotEmpty()) totalEntropy / words.size else 0.5
        val avgExposure = if (words.isNotEmpty()) totalExposure.toDouble() / words.size else 0.0
        return EnhancedSenseResult(
            alert = alert,
            familiar = known > 0 && avgExposure >= 3.0,
            wordCount = words.size,
            knownWords = known,
            avgExposure = avgExposure
        )
    }
}

/** Port of klein-distributional.js DistributionalLexicon (0.7 / 0.3 thresholds). */
class DistributionalLexicon(
    private val synonymThreshold: Double = 0.7,
    private val relatedThreshold: Double = 0.3
) {
    private val vocabulary = linkedMapOf<String, LinkedHashMap<String, Int>>()

    fun observe(symbolId: String, content: String): Int {
        val tokens = content.lowercase().trim().split(Regex("\\s+")).filter { it.length > 1 }
        for (token in tokens) {
            val contexts = vocabulary.getOrPut(token) { linkedMapOf() }
            contexts[symbolId] = (contexts[symbolId] ?: 0) + 1
        }
        return tokens.size
    }

    fun computeOverlap(a: Map<String, Int>, b: Map<String, Int>): Double {
        var intersection = 0
        val union = (a.keys + b.keys).size
        for ((k, count) in a) {
            val bCount = b[k]
            if (bCount != null) intersection += min(count, bCount)
        }
        return if (union > 0) intersection.toDouble() / union else 0.0
    }

    fun infer(word: String): Pair<List<String>, List<String>> {
        val key = word.lowercase()
        val entry = vocabulary[key] ?: return emptyList<String>() to emptyList()
        val synonyms = mutableListOf<String>()
        val related = mutableListOf<String>()
        for ((other, otherEntry) in vocabulary) {
            if (other == key) continue
            val overlap = computeOverlap(entry, otherEntry)
            if (overlap > synonymThreshold) synonyms.add(other)
            else if (overlap > relatedThreshold) related.add(other)
        }
        return synonyms to related
    }

    val size: Int get() = vocabulary.size
}
