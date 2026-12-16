package com.example.engines.upstream

import kotlin.math.sqrt

/**
 * Exact Kotlin port of Generative-address-system/.../engine/klein-context-runtime.js
 * and engine/klein.js:
 * - kleinOperator: (C) -> { relation, intensity, direction }
 * - kleinCompose: J(Ki, Kj, C) -> relation 'channel:a~b', geometric mean sqrt(Ii*Ij), downstream direction
 * - kleinInvariants: deterministic, contextDependent, compositionalEmergence
 * - KleinContextRuntime: witnessed joint evaluation + deterministic collapse verification
 */

data class KleinReading(
    val relation: String?,
    val intensity: Double,
    val direction: String // toward, away, neutral
)

data class KleinToolInvocation(
    val toolId: String,
    val inputSummary: String,
    val statesGenerated: Int,
    val stateCapacity: Int,
    val internalTransitions: List<String>,
    val accepted: Boolean = true,
    val outputSummary: String = ""
)

data class KleinEvaluationRecord(
    val evaluationId: String,
    val sequence: Int,
    val contextHash: String,
    val nodeId: String,
    val eventType: String,
    val activeToolIds: List<String>,
    val result: KleinReading,
    val witnessed: Boolean = true,
    val deterministicAfterCollapse: Boolean = true
)

data class KleinInvariantReport(
    val deterministic: Boolean,
    val contextDependent: Boolean,
    val compositionalEmergence: Boolean,
    val composed: KleinReading?
)

class KleinContextRuntime {
    private val evaluations = mutableListOf<KleinEvaluationRecord>()
    private val collapsed = linkedMapOf<String, KleinReading>()
    private var counter = 0

    companion object {
        private val ENVELOPE_TRANSITIONS = setOf("ignition", "becoming", "core", "chain")
        fun clamp01(v: Double): Double = v.coerceIn(0.0, 1.0)

        fun kleinCompose(
            toolA: String,
            readingA: KleinReading,
            toolB: String,
            readingB: KleinReading
        ): KleinReading = KleinReading(
            relation = "channel:$toolA~$toolB",
            intensity = clamp01(sqrt(clamp01(readingA.intensity) * clamp01(readingB.intensity))),
            direction = readingB.direction
        )
    }

    fun evaluate(
        nodeId: String = "prism-keys",
        eventType: String = "klein-context",
        invocations: List<KleinToolInvocation>,
        meshActivation: Double? = null
    ): KleinEvaluationRecord {
        require(invocations.isNotEmpty()) { "KleinContextRuntime.evaluate requires non-empty invocations" }
        val activeToolIds = invocations.map { it.toolId }.distinct()
        val payloadKey = "$nodeId|$eventType|${invocations.joinToString(";") { "${it.toolId}:${it.inputSummary}" }}"
        val contextHash = fnv1a32(payloadKey).toString(16).padStart(8, '0')
        val evalId = "klein-eval-${(++counter).toString().padStart(4, '0')}"

        val internalSteps = invocations.flatMap { it.internalTransitions }
            .filter { it !in ENVELOPE_TRANSITIONS }
        val dominant = internalSteps
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .firstOrNull()?.key

        val relation = dominant?.let { "joint:${activeToolIds.joinToString("~")}:$it" }
        val statesGenerated = invocations.sumOf { it.statesGenerated }
        val totalCapacity = invocations.sumOf { maxOf(1, it.stateCapacity) }.coerceAtLeast(1)
        var intensity = statesGenerated.toDouble() / (statesGenerated + totalCapacity)
        if (meshActivation != null) {
            intensity = (intensity + clamp01(meshActivation)) / 2.0
        }
        intensity = clamp01(intensity)

        val anyRejected = invocations.any { !it.accepted }
        val direction = when {
            anyRejected -> "away"
            internalSteps.isNotEmpty() -> "toward"
            else -> "neutral"
        }
        val reading = KleinReading(relation, intensity, direction)
        val prev = collapsed[contextHash]
        if (prev != null && prev != reading) {
            error("KLEIN_COLLAPSE_MISMATCH for context $contextHash")
        }
        collapsed.putIfAbsent(contextHash, reading)

        val record = KleinEvaluationRecord(
            evaluationId = evalId,
            sequence = evaluations.size + 1,
            contextHash = contextHash,
            nodeId = nodeId,
            eventType = eventType,
            activeToolIds = activeToolIds,
            result = reading
        )
        evaluations.add(record)
        return record
    }

    fun checkInvariants(
        toolA: String,
        sampleA1: KleinToolInvocation,
        sampleA2: KleinToolInvocation,
        toolB: String,
        sampleB: KleinToolInvocation
    ): KleinInvariantReport {
        val r1 = evaluate("inv-test", "probe", listOf(sampleA1)).result
        val r1Again = evaluate("inv-test", "probe", listOf(sampleA1)).result
        val r2 = evaluate("inv-test", "probe2", listOf(sampleA2)).result
        val rB = evaluate("inv-test", "probe", listOf(sampleB)).result
        val composed = kleinCompose(toolA, r1, toolB, rB)
        val naiveSum = KleinReading(
            relation = "${r1.relation}+${rB.relation}",
            intensity = clamp01(r1.intensity + rB.intensity),
            direction = if (r1.direction == rB.direction) r1.direction else "neutral"
        )
        return KleinInvariantReport(
            deterministic = r1 == r1Again,
            contextDependent = r1 != r2,
            compositionalEmergence = composed.relation == "channel:$toolA~$toolB" && composed != naiveSum,
            composed = composed
        )
    }

    fun ledger(): List<KleinEvaluationRecord> = evaluations.toList()
}
