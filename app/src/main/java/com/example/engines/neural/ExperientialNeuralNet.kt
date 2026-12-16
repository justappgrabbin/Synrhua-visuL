package com.example.engines.neural

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.tanh

/**
 * Genuine on-device trainable Multi-Layer Perceptron (24 -> 16 -> 10)
 * inspired by Simlish neural-formation-adapter.mjs.
 * Learns proactively from experience via REINFORCE / TD-error policy gradient updates
 * without any external LLM or cloud service.
 */

enum class ProactiveAction(val label: String, val targetMode: String) {
    TYPE_PREDICT("Complete Phrase", "TYPE"),
    PRISM_REPHRASE("Rephrase Style", "PRISM"),
    CLARITY_CHECK("Check Clarity", "PRISM"),
    RECEIPTS_VERIFY("Verify Claim", "RECEIPTS"),
    DISCOVER_PATTERN("Inspect Pattern", "DISCOVER"),
    MATH_SOLVE("Solve / Plot Math", "MATH"),
    ETYMO_DECOMPOSE("Etymology & Roots", "ETYMO"),
    DEV_ASSIST("Code / Run JS", "DEV"),
    DRAW_VISUAL("Generate Visual", "DRAW"),
    PROMPT_ENHANCE("Sharpen AI Prompt", "PRISM")
}

@Serializable
data class NeuralWeightsSnapshot(
    val inputSize: Int = 24,
    val hiddenSize: Int = 16,
    val outputSize: Int = 10,
    val w1: List<List<Double>>,
    val b1: List<Double>,
    val w2: List<List<Double>>,
    val b2: List<Double>,
    val baselineReward: Double = 0.0,
    val updateCount: Int = 0
)

data class NeuralPrediction(
    val action: ProactiveAction,
    val probability: Double,
    val confidence: Double,
    val topScores: Map<ProactiveAction, Double>,
    val hiddenActivations: List<Double>
)

class ExperientialNeuralNet(initialJson: String = "") {
    val inputSize = 24
    val hiddenSize = 16
    val outputSize = ProactiveAction.entries.size

    private var w1 = Array(inputSize) { DoubleArray(hiddenSize) }
    private var b1 = DoubleArray(hiddenSize)
    private var w2 = Array(hiddenSize) { DoubleArray(outputSize) }
    private var b2 = DoubleArray(outputSize)
    var baselineReward: Double = 0.0
        private set
    var updateCount: Int = 0
        private set

    private val json = Json { ignoreUnknownKeys = true }

    init {
        if (initialJson.isNotBlank()) {
            try {
                importJson(initialJson)
            } catch (_: Exception) {
                initDeterministicWeights()
            }
        } else {
            initDeterministicWeights()
        }
    }

    private fun initDeterministicWeights() {
        var seed = 0x51A7F00D
        fun nextRand(): Double {
            seed = seed * 1664525 + 1013904223
            val u = ((seed ushr 8) and 0xFFFFFF) / 16777216.0
            return (u - 0.5) * 0.35
        }
        for (i in 0 until inputSize) {
            for (h in 0 until hiddenSize) {
                w1[i][h] = nextRand()
            }
        }
        for (h in 0 until hiddenSize) {
            b1[h] = 0.02
            for (o in 0 until outputSize) {
                w2[h][o] = nextRand()
            }
        }
        // Subtle structural priors so initial cold-start predictions are sensible before experience takes over
        val priors = mapOf(
            // f[0]=isAiChatApp -> PROMPT_ENHANCE, CLARITY_CHECK
            0 to listOf(ProactiveAction.PROMPT_ENHANCE.ordinal to 0.55, ProactiveAction.RECEIPTS_VERIFY.ordinal to 0.35),
            // f[1]=isCodeApp -> DEV_ASSIST
            1 to listOf(ProactiveAction.DEV_ASSIST.ordinal to 0.70),
            // f[2]=isMessagingApp -> PRISM_REPHRASE, CLARITY_CHECK
            2 to listOf(ProactiveAction.PRISM_REPHRASE.ordinal to 0.50, ProactiveAction.CLARITY_CHECK.ordinal to 0.45),
            // f[5]=hasMathSignal -> MATH_SOLVE
            5 to listOf(ProactiveAction.MATH_SOLVE.ordinal to 0.85),
            // f[6]=hasClaimSignal -> RECEIPTS_VERIFY
            6 to listOf(ProactiveAction.RECEIPTS_VERIFY.ordinal to 0.75),
            // f[7]=hasEtymoSignal -> ETYMO_DECOMPOSE
            7 to listOf(ProactiveAction.ETYMO_DECOMPOSE.ordinal to 0.75),
            // f[8]=hasPatternSignal -> DISCOVER_PATTERN
            8 to listOf(ProactiveAction.DISCOVER_PATTERN.ordinal to 0.75),
            // f[9]=hasCodeSignal -> DEV_ASSIST
            9 to listOf(ProactiveAction.DEV_ASSIST.ordinal to 0.80),
            // f[10]=hasVisualSignal -> DRAW_VISUAL
            10 to listOf(ProactiveAction.DRAW_VISUAL.ordinal to 0.80)
        )
        for ((featIdx, targets) in priors) {
            val hiddenIdx = featIdx % hiddenSize
            w1[featIdx][hiddenIdx] += 0.75
            for ((outIdx, weight) in targets) {
                w2[hiddenIdx][outIdx] += weight
            }
        }
    }

    data class ForwardPass(
        val input: DoubleArray,
        val hidden: DoubleArray,
        val logits: DoubleArray,
        val probs: DoubleArray
    )

    fun forward(features: DoubleArray): ForwardPass {
        val x = DoubleArray(inputSize) { idx -> features.getOrElse(idx) { 0.0 }.coerceIn(-3.0, 3.0) }
        val h = DoubleArray(hiddenSize)
        for (j in 0 until hiddenSize) {
            var sum = b1[j]
            for (i in 0 until inputSize) sum += x[i] * w1[i][j]
            h[j] = tanh(sum)
        }
        val logits = DoubleArray(outputSize)
        var maxLogit = Double.NEGATIVE_INFINITY
        for (k in 0 until outputSize) {
            var sum = b2[k]
            for (j in 0 until hiddenSize) sum += h[j] * w2[j][k]
            logits[k] = sum
            if (sum > maxLogit) maxLogit = sum
        }
        val exps = DoubleArray(outputSize) { k -> exp((logits[k] - maxLogit).coerceIn(-20.0, 20.0)) }
        val sumExp = exps.sum().coerceAtLeast(1e-9)
        val probs = DoubleArray(outputSize) { k -> exps[k] / sumExp }
        return ForwardPass(x, h, logits, probs)
    }

    fun predict(features: DoubleArray): NeuralPrediction {
        val pass = forward(features)
        val actions = ProactiveAction.entries
        var bestIdx = 0
        for (i in 1 until outputSize) {
            if (pass.probs[i] > pass.probs[bestIdx]) bestIdx = i
        }
        val scoreMap = linkedMapOf<ProactiveAction, Double>()
        actions.forEachIndexed { idx, act -> scoreMap[act] = pass.probs[idx] }

        // Normalized entropy confidence = 1 - H(p)/ln(K)
        var entropy = 0.0
        for (p in pass.probs) {
            if (p > 1e-9) entropy -= p * ln(p)
        }
        val confidence = (1.0 - entropy / ln(outputSize.toDouble())).coerceIn(0.0, 1.0)
        return NeuralPrediction(
            action = actions[bestIdx],
            probability = pass.probs[bestIdx],
            confidence = confidence,
            topScores = scoreMap,
            hiddenActivations = pass.hidden.toList()
        )
    }

    /**
     * REINFORCE / advantage-weighted backpropagation from observed experience reward r in [-1, 1].
     * Returns the temporal-difference advantage (reward - baseline).
     */
    fun learnFromExperience(
        features: DoubleArray,
        chosenAction: ProactiveAction,
        reward: Double,
        learningRate: Double = 0.045
    ): Double {
        val clampedReward = reward.coerceIn(-1.0, 1.0)
        val pass = forward(features)
        val advantage = clampedReward - baselineReward
        baselineReward = 0.9 * baselineReward + 0.1 * clampedReward

        val targetIdx = chosenAction.ordinal
        // Policy gradient signal on output logits: dL/dz_k = (I[k==a] - p_k) * advantage
        val gradLogits = DoubleArray(outputSize) { k ->
            val indicator = if (k == targetIdx) 1.0 else 0.0
            ((indicator - pass.probs[k]) * advantage).coerceIn(-1.5, 1.5)
        }

        // Hidden gradients before updating w2
        val gradHidden = DoubleArray(hiddenSize)
        for (j in 0 until hiddenSize) {
            var g = 0.0
            for (k in 0 until outputSize) {
                g += gradLogits[k] * w2[j][k]
            }
            // tanh'(z) = 1 - h^2
            gradHidden[j] = g * (1.0 - pass.hidden[j] * pass.hidden[j])
        }

        val l2Decay = 0.0005
        // Ascent step (maximizing expected reward)
        for (j in 0 until hiddenSize) {
            for (k in 0 until outputSize) {
                w2[j][k] = (w2[j][k] * (1.0 - l2Decay) + learningRate * gradLogits[k] * pass.hidden[j]).coerceIn(-4.0, 4.0)
            }
        }
        for (k in 0 until outputSize) {
            b2[k] = (b2[k] + learningRate * gradLogits[k]).coerceIn(-3.0, 3.0)
        }
        for (i in 0 until inputSize) {
            for (j in 0 until hiddenSize) {
                w1[i][j] = (w1[i][j] * (1.0 - l2Decay) + learningRate * gradHidden[j] * pass.input[i]).coerceIn(-4.0, 4.0)
            }
        }
        for (j in 0 until hiddenSize) {
            b1[j] = (b1[j] + learningRate * gradHidden[j]).coerceIn(-3.0, 3.0)
        }
        updateCount++
        return advantage
    }

    fun exportJson(): String {
        val snap = NeuralWeightsSnapshot(
            w1 = w1.map { it.toList() },
            b1 = b1.toList(),
            w2 = w2.map { it.toList() },
            b2 = b2.toList(),
            baselineReward = baselineReward,
            updateCount = updateCount
        )
        return json.encodeToString(snap)
    }

    fun importJson(raw: String) {
        val snap = json.decodeFromString<NeuralWeightsSnapshot>(raw)
        if (snap.w1.size == inputSize && snap.w2.size == hiddenSize) {
            for (i in 0 until inputSize) w1[i] = snap.w1[i].toDoubleArray()
            b1 = snap.b1.toDoubleArray()
            for (j in 0 until hiddenSize) w2[j] = snap.w2[j].toDoubleArray()
            b2 = snap.b2.toDoubleArray()
            baselineReward = snap.baselineReward
            updateCount = snap.updateCount
        }
    }

    fun reset() {
        baselineReward = 0.0
        updateCount = 0
        initDeterministicWeights()
    }
}
