package com.example.engines.dev

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import org.mozilla.javascript.ClassShutter
import org.mozilla.javascript.Context
import org.mozilla.javascript.ContextFactory
import org.mozilla.javascript.ScriptableObject
import org.json.JSONArray
import org.json.JSONObject

/**
 * Developer Mode Engine:
 * - Real isolated local JavaScript runtime powered by Mozilla Rhino (sandboxed ClassShutter + instruction timeout)
 * - Programming language detection, syntax highlighting, bracket completion, static validation,
 *   JSON formatter, Regex tester, Git command helpers, and Math-to-Code converter
 */

data class CodeExecutionResult(
    val ok: Boolean,
    val stdout: List<String>,
    val returnValue: String,
    val error: String? = null,
    val durationMs: Long = 0L
)

data class StaticAnalysisReport(
    val language: String,
    val valid: Boolean,
    val issues: List<String>,
    val detectedAlgorithms: List<String>,
    val formattedOutput: String? = null
)

class SandboxedContextFactory(private val maxInstructions: Int = 250_000) : ContextFactory() {
    class TimeoutException : RuntimeException("Execution exceeded $250k VM instruction budget")

    private class TimedContext(factory: ContextFactory) : Context(factory) {
        var instructions = 0
    }

    override fun makeContext(): Context {
        val cx = TimedContext(this)
        cx.optimizationLevel = -1 // Interpreted mode required on Android Dalvik/ART & enables instruction observer
        cx.instructionObserverThreshold = 5_000
        cx.setClassShutter(ClassShutter { false }) // Isolate: block arbitrary Java reflection
        return cx
    }

    override fun observeInstructionCount(cx: Context, instructionCount: Int) {
        val tcx = cx as TimedContext
        tcx.instructions += instructionCount
        if (tcx.instructions > maxInstructions) throw TimeoutException()
    }
}

class DevModeEngine {
    private val contextFactory = SandboxedContextFactory()

    fun detectLanguage(code: String): String {
        val s = code.trim()
        return when {
            s.startsWith("{") || s.startsWith("[") -> "JSON"
            Regex("\\b(fun |val |var |data class|sealed class)\\b").containsMatchIn(s) -> "Kotlin"
            Regex("\\b(def |import |elif |print\\()\\b").containsMatchIn(s) -> "Python"
            Regex("\\b(SELECT|INSERT|UPDATE|CREATE TABLE)\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) -> "SQL"
            Regex("^git\\s+(status|commit|push|pull|branch|checkout|log|diff)").containsMatchIn(s) -> "Git / Shell"
            Regex("\\b(function|const|let|console\\.log|=>)\\b").containsMatchIn(s) -> "JavaScript"
            else -> "JavaScript"
        }
    }

    fun highlightSyntax(code: String): AnnotatedString = buildAnnotatedString {
        append(code)
        val kwRegex = Regex("\\b(fun|val|var|const|let|function|return|if|else|for|while|class|data|sealed|def|import|true|false|null|SELECT|FROM|WHERE)\\b")
        val strRegex = Regex("\"[^\"]*\"|'[^']*'")
        val numRegex = Regex("\\b\\d+(?:\\.\\d+)?\\b")
        val commentRegex = Regex("//.*|#.*")

        for (m in kwRegex.findAll(code)) {
            addStyle(SpanStyle(color = Color(0xFFC084FC), fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
        }
        for (m in strRegex.findAll(code)) {
            addStyle(SpanStyle(color = Color(0xFF10B981)), m.range.first, m.range.last + 1)
        }
        for (m in numRegex.findAll(code)) {
            addStyle(SpanStyle(color = Color(0xFF38BDF8)), m.range.first, m.range.last + 1)
        }
        for (m in commentRegex.findAll(code)) {
            addStyle(SpanStyle(color = Color(0xFF8E729E)), m.range.first, m.range.last + 1)
        }
    }

    fun executeJavaScript(code: String): CodeExecutionResult {
        val start = System.currentTimeMillis()
        val logs = mutableListOf<String>()
        val cx = contextFactory.enterContext()
        return try {
            val scope = cx.initSafeStandardObjects()
            // Attach sandboxed console object implemented purely in JS calling a simple bridge
            val consoleObj = cx.newObject(scope)
            val logFn = object : org.mozilla.javascript.BaseFunction() {
                override fun call(cx: Context?, scope: org.mozilla.javascript.Scriptable?, thisObj: org.mozilla.javascript.Scriptable?, args: Array<out Any?>?): Any? {
                    val line = args?.joinToString(" ") { Context.toString(it) } ?: ""
                    logs.add(line)
                    return Context.getUndefinedValue()
                }
            }
            ScriptableObject.putProperty(consoleObj, "log", logFn)
            ScriptableObject.putProperty(consoleObj, "warn", logFn)
            ScriptableObject.putProperty(consoleObj, "error", logFn)
            ScriptableObject.putProperty(scope, "console", consoleObj)

            val result = cx.evaluateString(scope, code, "prism_dev.js", 1, null)
            val valStr = if (result == null || result === Context.getUndefinedValue()) "undefined" else Context.toString(result)
            CodeExecutionResult(
                ok = true,
                stdout = logs,
                returnValue = valStr,
                durationMs = System.currentTimeMillis() - start
            )
        } catch (t: Throwable) {
            CodeExecutionResult(
                ok = false,
                stdout = logs,
                returnValue = "",
                error = t.message ?: t::class.simpleName,
                durationMs = System.currentTimeMillis() - start
            )
        } finally {
            Context.exit()
        }
    }

    fun analyzeStatic(code: String): StaticAnalysisReport {
        val lang = detectLanguage(code)
        val issues = mutableListOf<String>()
        var formatted: String? = null

        if (lang == "JSON") {
            runCatching {
                formatted = if (code.trim().startsWith("{")) JSONObject(code).toString(2)
                else JSONArray(code).toString(2)
            }.onFailure { issues.add("Invalid JSON: ${it.message}") }
        }

        // Balanced brackets check
        val stack = ArrayDeque<Char>()
        val pairs = mapOf(')' to '(', ']' to '[', '}' to '{')
        for (ch in code) {
            when (ch) {
                '(', '[', '{' -> stack.addLast(ch)
                ')', ']', '}' -> if (stack.isEmpty() || stack.removeLast() != pairs[ch]) {
                    issues.add("Unmatched closing '$ch'")
                }
            }
        }
        if (stack.isNotEmpty()) issues.add("Unclosed delimiter(s): ${stack.joinToString("")}")

        val algos = mutableListOf<String>()
        if (Regex("for\\s*\\([^)]*\\)\\s*\\{?[^}]*for\\s*\\(").containsMatchIn(code)) algos.add("Nested Loop O(n²)")
        if (Regex("\\bfunction\\s+(\\w+)[\\s\\S]*\\b\\1\\(").containsMatchIn(code)) algos.add("Recursion")
        if ("Math." in code) algos.add("Numeric Computation")
        if ("JSON." in code) algos.add("Serialization")

        return StaticAnalysisReport(
            language = lang,
            valid = issues.isEmpty(),
            issues = issues,
            detectedAlgorithms = algos,
            formattedOutput = formatted
        )
    }

    fun testRegex(pattern: String, target: String): List<String> {
        return runCatching {
            Regex(pattern).findAll(target).map { "Match [${it.range.first}..${it.range.last}]: '${it.value}'" }.toList()
        }.getOrElse { listOf("Regex error: ${it.message}") }
    }

    fun mathToCode(expr: String, targetLang: String): String {
        val clean = expr.trim()
        return when (targetLang.lowercase()) {
            "python" -> "def f(x):\n    return ${clean.replace("^", "**")}"
            "kotlin" -> "fun f(x: Double): Double = ${clean.replace(Regex("(\\w+)\\^(\\w+)"), "Math.pow($1.toDouble(), $2.toDouble())")}"
            else -> "function f(x) { return ${clean.replace("^", "**").replace(Regex("\\b(sin|cos|tan|sqrt|abs|exp|log)\\("), "Math.$1(")}; }"
        }
    }
}
