package com.example.engines.automation

import com.example.data.local.MacroEntity
import com.example.engines.dev.DevModeEngine
import com.example.engines.linguistic.RephraseStyle
import com.example.engines.linguistic.RephrasingEngine
import com.example.engines.math.MathEngine
import com.example.engines.pattern.PatternEngine
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Automation & Custom Macros Engine (AUTOMATA Mode):
 * Supports sequential & conditional workflows combining text insertion,
 * clipboard transformation, mathematical evaluation, rephrasing, pattern scanning,
 * citation formatting, and isolated local JavaScript execution.
 */

@Serializable
enum class MacroStepKind {
    INSERT_TEXT,
    MATH_EVAL,
    REPHRASE_STYLE,
    PATTERN_SCAN,
    RUN_JS,
    UPPERCASE,
    FORMAT_CITATION
}

@Serializable
data class MacroStep(
    val kind: MacroStepKind,
    val param: String = "",
    val conditionContains: String = "" // optional guard
)

data class MacroExecutionOutcome(
    val macroId: String,
    val macroName: String,
    val ok: Boolean,
    val outputText: String,
    val stepLogs: List<String>
)

class AutomationEngine(
    private val mathEngine: MathEngine,
    private val rephrasingEngine: RephrasingEngine,
    private val patternEngine: PatternEngine,
    private val devModeEngine: DevModeEngine
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeSteps(steps: List<MacroStep>): String = json.encodeToString(steps)
    fun decodeSteps(raw: String): List<MacroStep> = runCatching { json.decodeFromString<List<MacroStep>>(raw) }.getOrDefault(emptyList())

    fun defaultMacros(): List<MacroEntity> = listOf(
        MacroEntity(
            id = "macro-solve-insert",
            name = "Solve & Append Result",
            triggerAbbrev = "/solve",
            voiceTrigger = "solve expression",
            stepsJson = encodeSteps(listOf(MacroStep(MacroStepKind.MATH_EVAL)))
        ),
        MacroEntity(
            id = "macro-pro-polish",
            name = "Professional Polish",
            triggerAbbrev = "/pro",
            voiceTrigger = "make professional",
            stepsJson = encodeSteps(listOf(MacroStep(MacroStepKind.REPHRASE_STYLE, "PROFESSIONAL")))
        ),
        MacroEntity(
            id = "macro-pattern-audit",
            name = "Pattern & Sequence Audit",
            triggerAbbrev = "/pat",
            voiceTrigger = "scan pattern",
            stepsJson = encodeSteps(listOf(MacroStep(MacroStepKind.PATTERN_SCAN)))
        ),
        MacroEntity(
            id = "macro-js-eval",
            name = "Execute JS Snippet",
            triggerAbbrev = "/js",
            voiceTrigger = "run javascript",
            stepsJson = encodeSteps(listOf(MacroStep(MacroStepKind.RUN_JS)))
        )
    )

    fun execute(macro: MacroEntity, inputText: String, clipboardText: String = ""): MacroExecutionOutcome {
        val steps = decodeSteps(macro.stepsJson)
        var current = inputText.ifBlank { clipboardText }
        val logs = mutableListOf<String>()

        for ((idx, step) in steps.withIndex()) {
            if (step.conditionContains.isNotBlank() && !current.contains(step.conditionContains, ignoreCase = true)) {
                logs.add("Step ${idx + 1} (${step.kind}): skipped by condition '${step.conditionContains}'")
                continue
            }
            when (step.kind) {
                MacroStepKind.INSERT_TEXT -> {
                    current = step.param.replace("{{input}}", current).replace("{{clipboard}}", clipboardText)
                    logs.add("Step ${idx + 1}: inserted template text")
                }
                MacroStepKind.MATH_EVAL -> {
                    val res = mathEngine.analyze(current)
                    current = "$current = ${res.primaryResult}"
                    logs.add("Step ${idx + 1}: MathEngine -> ${res.primaryResult}")
                }
                MacroStepKind.REPHRASE_STYLE -> {
                    val style = runCatching { RephraseStyle.valueOf(step.param) }.getOrDefault(RephraseStyle.PROFESSIONAL)
                    val alt = rephrasingEngine.rephrase(current, style, 0.75f)
                    current = alt.output
                    logs.add("Step ${idx + 1}: Rephrased (${style.label})")
                }
                MacroStepKind.PATTERN_SCAN -> {
                    val findings = patternEngine.analyzeInput(current)
                    val summary = findings.joinToString("; ") { "${it.title}: ${it.structureSummary}" }
                        .ifEmpty { "No significant sequence or structural pattern detected." }
                    current = "$current\n[Pattern Audit: $summary]"
                    logs.add("Step ${idx + 1}: Scanned ${findings.size} patterns")
                }
                MacroStepKind.RUN_JS -> {
                    val code = step.param.ifBlank { current }
                    val exec = devModeEngine.executeJavaScript(code)
                    if (!exec.ok) {
                        logs.add("Step ${idx + 1} JS ERROR: ${exec.error}")
                        return MacroExecutionOutcome(macro.id, macro.name, false, current, logs)
                    }
                    val outStr = (exec.stdout + exec.returnValue).filter { it != "undefined" && it.isNotBlank() }.joinToString("\n")
                    current = outStr.ifEmpty { "OK" }
                    logs.add("Step ${idx + 1}: JS executed in ${exec.durationMs}ms")
                }
                MacroStepKind.UPPERCASE -> {
                    current = current.uppercase()
                    logs.add("Step ${idx + 1}: Uppercased")
                }
                MacroStepKind.FORMAT_CITATION -> {
                    current = "[1] Retrieved local source — \"$current\""
                    logs.add("Step ${idx + 1}: Formatted citation")
                }
            }
        }
        return MacroExecutionOutcome(macro.id, macro.name, true, current, logs)
    }
}
