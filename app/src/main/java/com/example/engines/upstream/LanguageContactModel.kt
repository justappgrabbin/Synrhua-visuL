package com.example.engines.upstream

/**
 * Exact Kotlin port of:
 * - Generative-address-system/.../integration/language-contact-models.js (PublicLanguageContactModel & DeepLanguageContactModel)
 * - Generative-address-system/.../automata/tools/tool-06-historical-monte-carlo.js
 */

data class PublicContactResult(
    val mode: String,
    val parties: List<String>,
    val finalGrammar: Map<String, String>,
    val borrowedRules: List<String>,
    val borrowedCount: Int,
    val trajectory: List<Map<String, String>>,
    val privacyBoundary: String
)

data class HistoricalMonteCarloResult(
    val finalWeights: Map<String, Double>,
    val dominantVariant: String?,
    val trajectory: List<Map<String, Double>>
)

class PublicLanguageContactModel {
    fun run(
        partyAAddress: String,
        partyBAddress: String,
        grammarA: Map<String, String>,
        grammarB: Map<String, String>,
        contactRate: Double = 0.15,
        generations: Int = 10,
        seed: Long = 1L
    ): PublicContactResult {
        val rng = mulberry32(seed)
        var current = LinkedHashMap(grammarA)
        val trajectory = mutableListOf<Map<String, String>>(current.toMap())
        val donorKeys = grammarB.keys.sorted()

        for (gen in 1..generations) {
            val next = LinkedHashMap(current)
            for (rule in donorKeys) {
                if (rng() < contactRate) {
                    next[rule] = grammarB[rule]!!
                }
            }
            current = next
            trajectory.add(current.toMap())
        }
        val borrowed = grammarB.keys.filter { rule ->
            current[rule] == grammarB[rule] && grammarA[rule] != grammarB[rule]
        }
        return PublicContactResult(
            mode = "public-contact-through-base",
            parties = listOf(partyAAddress, partyBAddress),
            finalGrammar = current,
            borrowedRules = borrowed,
            borrowedCount = borrowed.size,
            trajectory = trajectory,
            privacyBoundary = "Base"
        )
    }
}

class HistoricalMonteCarloEngine {
    private fun normalize(weights: Map<String, Double>): Map<String, Double> {
        val total = weights.values.sum().takeIf { it != 0.0 } ?: 1.0
        return weights.mapValues { (_, v) -> v / total }
    }

    fun run(
        variants: Map<String, Double>,
        seed: Long = 7L,
        mutationScale: Double = 0.1,
        generations: Int = 20
    ): HistoricalMonteCarloResult {
        val rng = mulberry32(seed)
        var weights = LinkedHashMap(variants)
        val trajectory = mutableListOf(normalize(weights))
        for (gen in 1..generations) {
            val next = linkedMapOf<String, Double>()
            for ((name, value) in weights) {
                next[name] = maxOf(0.0, value * (1.0 + (rng() - 0.5) * 2.0 * mutationScale))
            }
            weights = next
            trajectory.add(normalize(weights))
        }
        val finalWeights = normalize(weights)
        val dominant = finalWeights.entries
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .firstOrNull()?.key
        return HistoricalMonteCarloResult(finalWeights, dominant, trajectory)
    }
}
