package com.example.engines.upstream

import kotlin.math.abs

/**
 * Ports of:
 * - Pure-Synthia Foundry glyphParser.ts & foundry-engine.mjs
 * - SynthAi MorphicExpressionEngine.mjs
 * - Simlish frame-morph.mjs & EvolutionEngine
 */

data class ParsedFoundryMetadata(
    val glyph: String? = null,
    val type: String? = null,
    val quality: String? = null,
    val origin: String? = null,
    val source: String? = null,
    val created: String? = null,
    val tags: List<String> = emptyList(),
    val intent: String? = null,
    val locked: Boolean = false
)

object FoundryParser {
    private val patterns = listOf(
        Regex("@foundry-(\\w+):\\s*(.+)"),
        Regex("\\*\\s*@foundry-(\\w+):\\s*(.+)")
    )

    fun parseGlyphMetadata(content: String): ParsedFoundryMetadata? {
        var found = false
        var glyph: String? = null
        var type: String? = null
        var quality: String? = null
        var origin: String? = null
        var source: String? = null
        var created: String? = null
        var tags: List<String> = emptyList()
        var intent: String? = null
        var locked = false

        for (pattern in patterns) {
            for (match in pattern.findAll(content)) {
                found = true
                val key = match.groupValues[1]
                val value = match.groupValues[2].trim()
                when (key) {
                    "glyph" -> glyph = value
                    "type" -> type = value
                    "quality" -> if (value in setOf("draft", "tested", "production", "archived")) quality = value
                    "origin" -> origin = value
                    "source" -> source = value
                    "created" -> created = value
                    "tags" -> tags = value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    "intent" -> intent = value
                    "locked" -> locked = value.lowercase().contains("true")
                }
            }
        }
        return if (found) ParsedFoundryMetadata(glyph, type, quality, origin, source, created, tags, intent, locked) else null
    }
}

data class MorphicExpressionSpec(
    val mode: String, // field, network, habitat, body, symbol
    val openness: Double,
    val density: Double,
    val coherence: Double,
    val motion: Double,
    val change: Double,
    val pressure: Double,
    val activeGate: Int,
    val orientationDegrees: Double,
    val frequencyHz: Double
)

class MorphicExpressionEngine {
    fun resolve(
        coherence: Double,
        activeCount: Int,
        pressure: Double,
        hasInquiry: Boolean,
        movementActivation: Double = 0.4,
        spaceActivation: Double = 0.5,
        evolutionActivation: Double = 0.45,
        activeGate: Int = 1
    ): MorphicExpressionSpec {
        val c = coherence.coerceIn(0.0, 1.0)
        val p = pressure.coerceIn(0.0, 1.0)
        val mode = when {
            c > 0.68 -> "body"
            activeCount > 6 -> "network"
            p > 0.45 -> "habitat"
            hasInquiry -> "symbol"
            else -> "field"
        }
        return MorphicExpressionSpec(
            mode = mode,
            openness = spaceActivation.coerceIn(0.0, 1.0),
            density = (activeCount / 16.0).coerceIn(0.0, 1.0),
            coherence = c,
            motion = movementActivation.coerceIn(0.0, 1.0),
            change = evolutionActivation.coerceIn(0.0, 1.0),
            pressure = p,
            activeGate = activeGate.coerceIn(1, 64),
            orientationDegrees = ((activeGate * 5.625) % 360.0),
            frequencyHz = 110.0 + activeGate * 4.07
        )
    }
}

data class MorphEvolutionProposal(
    val id: String,
    val category: String,
    val title: String,
    val deltaScore: Double,
    val approved: Boolean = false
)

/**
 * Integrates EvolutionEngine lifecycle + frame-morph structural grid interpolation.
 */
class MorphEvolutionEngine {
    fun interpolatePoints(
        source: List<Pair<Float, Float>>,
        target: List<Pair<Float, Float>>,
        t: Float
    ): List<Pair<Float, Float>> {
        val clampedT = t.coerceIn(0f, 1f)
        return source.mapIndexed { idx, p ->
            val q = target.getOrElse(idx) { p }
            (p.first + (q.first - p.first) * clampedT) to (p.second + (q.second - p.second) * clampedT)
        }
    }

    fun evaluateEvolutionProposals(
        totalNodes: Int,
        verifiedNodes: Int,
        averageResonance: Double
    ): List<MorphEvolutionProposal> {
        val proposals = mutableListOf<MorphEvolutionProposal>()
        if (totalNodes > verifiedNodes * 2) {
            proposals.add(
                MorphEvolutionProposal(
                    id = "evo-verify-1",
                    category = "verification",
                    title = "Verify ${totalNodes - verifiedNodes} unverified graph concepts",
                    deltaScore = 0.25,
                    approved = averageResonance >= 0.85
                )
            )
        }
        if (abs(averageResonance) < 0.5) {
            proposals.add(
                MorphEvolutionProposal(
                    id = "evo-coherence-2",
                    category = "coherence",
                    title = "Synthesize cross-domain correspondences to lift coherence",
                    deltaScore = 0.18,
                    approved = false
                )
            )
        }
        return proposals
    }
}
