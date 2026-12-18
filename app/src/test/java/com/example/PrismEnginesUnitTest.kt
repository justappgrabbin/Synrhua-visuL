package com.example

import com.example.data.local.KnowledgeDocEntity
import com.example.data.local.MacroEntity
import com.example.engines.automation.AutomationEngine
import com.example.engines.automation.MacroStep
import com.example.engines.automation.MacroStepKind
import com.example.engines.dev.DevModeEngine
import com.example.engines.etymo.EtymoEngine
import com.example.engines.etymo.EvidentiaryBasis
import com.example.engines.linguistic.ClarityEngine
import com.example.engines.linguistic.RephraseStyle
import com.example.engines.linguistic.RephrasingEngine
import com.example.engines.linguistic.TrieLexicon
import com.example.engines.math.MathEngine
import com.example.engines.neural.AppContextCategory
import com.example.engines.neural.ContextAwareWatcher
import com.example.engines.neural.ExperientialNeuralNet
import com.example.engines.neural.ProactiveAction
import com.example.engines.pattern.PatternEngine
import com.example.engines.receipts.KnowledgeEngine
import com.example.engines.upstream.AutolingEngine
import com.example.engines.upstream.ComputationalGrammarCoder
import com.example.engines.upstream.DiseminerEngine
import com.example.engines.upstream.EnhancedAutoLing
import com.example.engines.upstream.EnhancedDiseminer
import com.example.engines.upstream.KleinContextRuntime
import com.example.engines.visual.ProceduralVisualRenderer
import com.example.engines.visual.VisualNLParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrismEnginesUnitTest {

    @Test
    fun `experiential neural net and context watcher detect ChatGPT and learn from rewards`() {
        val nn = ExperientialNeuralNet()
        val watcher = ContextAwareWatcher(nn, EnhancedDiseminer(DiseminerEngine()), ComputationalGrammarCoder())

        assertEquals(AppContextCategory.AI_ASSISTANT, watcher.classifyPackage("com.openai.chatgpt"))

        val feat = watcher.extractFeatures(
            "com.openai.chatgpt",
            "Verify this mathematical claim about Shannon entropy",
            ""
        )
        val beforeProb = nn.forward(feat).probs[ProactiveAction.RECEIPTS_VERIFY.ordinal]

        repeat(6) {
            nn.learnFromExperience(feat, ProactiveAction.RECEIPTS_VERIFY, reward = 1.0, learningRate = 0.08)
        }
        val afterProb = nn.forward(feat).probs[ProactiveAction.RECEIPTS_VERIFY.ordinal]
        assertTrue("Expected REINFORCE reward updates to raise target action probability", afterProb > beforeProb)

        val goodOutcome = watcher.evaluateCopiedAiResponse(
            "com.openai.chatgpt",
            "Explain Shannon entropy",
            "1. Shannon entropy measures average information content. 2. For example, H = -sum p log2 p in bits [1]."
        )
        assertTrue("Well-structured AI reply should earn positive auto-reward", goodOutcome.reward > 0.0)

        val refusalOutcome = watcher.evaluateCopiedAiResponse(
            "com.openai.chatgpt",
            "Explain Shannon entropy",
            "As an AI language model, I cannot answer that."
        )
        assertTrue("Refusal boilerplate should earn negative auto-reward", refusalOutcome.reward < 0.0)
    }

    @Test
    fun `trie lexicon predicts, fuzzy-repairs, and respects rejected corrections`() {
        val lexicon = TrieLexicon()
        lexicon.insertWord("algorithm", 400, "tech")
        val prefix = lexicon.suggestForPrefix("algo")
        assertTrue(prefix.any { it.word == "algorithm" })

        val fuzzy = lexicon.fuzzyCorrect("algoritm", maxDistance = 2)
        assertTrue(fuzzy.any { it.word == "algorithm" })

        lexicon.markRejectedCorrection("teh", "the")
        val afterReject = lexicon.fuzzyCorrect("teh")
        assertFalse(afterReject.any { it.word == "the" })
    }

    @Test
    fun `rephrasing covers all 13 styles and clarity detects passive voice`() {
        val rephraser = RephrasingEngine()
        val text = "I basically think this thing was written very quickly by the team."
        val alts = RephraseStyle.entries.map { st -> rephraser.rephrase(text, st) }
        assertEquals(13, alts.size)

        val clarity = ClarityEngine(ComputationalGrammarCoder(), DiseminerEngine())
            .analyze("The report was written by the engineer and it is literally crazy fast.")
        assertTrue(clarity.issues.isNotEmpty())
        assertTrue(clarity.score in 0.0..100.0)
    }

    @Test
    fun `math engine parses, differentiates, solves quadratics, converts units and verifies identities`() {
        val math = MathEngine()
        val deriv = math.analyze("d/dx(x^3 + 2*x)")
        assertTrue(deriv.primaryResult.contains("3") && deriv.primaryResult.contains("x"))

        val quad = math.solveQuadraticOrLinear("x^2 - 5*x + 6 = 0")
        assertTrue(quad.primaryResult.contains("2") && quad.primaryResult.contains("3"))

        val integral = math.numericalIntegral("x^2", 0.0, 3.0)
        assertTrue(kotlin.math.abs(integral - 9.0) < 0.05)

        val unit = math.convertUnit(100.0, "km", "miles")
        assertNotNull(unit)
        assertTrue(unit!!.first in 61.0..63.0)

        val idCheck = math.verifyIdentity("(x+1)^2", "x^2 + 2*x + 1")
        org.junit.Assert.assertNull(idCheck.counterexample)
        val falseId = math.verifyIdentity("(x+1)^2", "x^2 + 1")
        assertEquals(false, falseId.verifiedIdentity)
        assertNotNull(falseId.counterexample)
        val exactId = math.verifyIdentity("x + 0", "1 * x")
        assertEquals(true, exactId.verifiedIdentity)
    }

    @Test
    fun `etymo, pattern, and knowledge engines operate accurately offline`() {
        val etymo = EtymoEngine(AutolingEngine())
        val phil = etymo.analyzeWord("philosophy")
        assertTrue(phil.morphemes.isNotEmpty())
        val falseCog = etymo.compareWords("embarrassed", "en", "embarazada", "es")
        assertEquals(EvidentiaryBasis.PHONETIC_ONLY, falseCog.basis)

        val pattern = PatternEngine(EnhancedAutoLing(), DiseminerEngine(), KleinContextRuntime())
        val fib = pattern.analyzeSequence(listOf(1.0, 1.0, 2.0, 3.0, 5.0, 8.0, 13.0))
        assertTrue(fib.any { it.title.contains("Fibonacci", ignoreCase = true) })

        val cross = pattern.compareCrossDomain(
            "Fibonacci", "Math", listOf("recursive", "ratio", "spiral"),
            "Phyllotaxis", "Botany", listOf("recursive", "ratio", "spiral")
        )
        assertTrue(cross.similarities.isNotEmpty())

        val ke = KnowledgeEngine(DiseminerEngine())
        val claims = ke.detectAndClassifyClaims("Claude Shannon proved channel coding bounds in 1948.")
        assertTrue(claims.isNotEmpty())
        val receipts = ke.investigateLocal("Shannon information entropy bits", emptyList<KnowledgeDocEntity>())
        assertTrue(receipts.isNotEmpty() && receipts.first().id != "rcpt-none")
    }

    @Test
    fun `procedural visual engine generates and exports PNG, GIF89a, SVG, OBJ, and JSON`() {
        val math = MathEngine()
        val etymo = EtymoEngine(AutolingEngine())
        val parser = VisualNLParser(math, etymo)
        val renderer = ProceduralVisualRenderer(math)

        val doc = parser.generateFromPrompt("fractal tree #8B5CF6 animated")
        val svg = renderer.exportSvg(doc)
        assertTrue(svg.contains("<svg") && svg.contains("</svg>"))

        val png = renderer.exportPngBytes(doc)
        assertTrue(png.size > 100)

        val gif = renderer.exportAnimatedGifBytes(doc, frames = 4, delayCs = 10)
        assertTrue(gif.size > 50)
        val header = String(gif.take(6).toByteArray())
        assertEquals("GIF89a", header)

        val obj = renderer.exportObj3D(parser.generateFromPrompt("3d cube"))
        assertTrue(obj.contains("v ") && obj.contains("f "))

        val jsonStr = renderer.encodeRecipeJson(doc)
        val decoded = renderer.decodeRecipeJson(jsonStr)
        assertEquals(doc.id, decoded.id)
    }

    @Test
    fun `dev rhino sandbox and automation engine execute safely`() {
        val dev = DevModeEngine()
        val okRes = dev.executeJavaScript("const xs = [1, 2, 3]; console.log('hi'); xs.length * 10;")
        assertTrue(okRes.ok)
        assertTrue(okRes.returnValue.contains("30"))
        assertTrue(okRes.stdout.any { it.contains("hi") })

        val blockedRes = dev.executeJavaScript("java.lang.System.exit(1);")
        assertFalse("Rhino ClassShutter must block arbitrary Java class access", blockedRes.ok)

        val auto = AutomationEngine(MathEngine(), RephrasingEngine(), PatternEngine(EnhancedAutoLing(), DiseminerEngine(), KleinContextRuntime()), dev)
        val macro = MacroEntity("m1", "Solve", "/solve", "solve", auto.encodeSteps(listOf(MacroStep(MacroStepKind.MATH_EVAL))))
        val out = auto.execute(macro, "2 + 2 * 5")
        assertTrue(out.ok)
        assertTrue(out.outputText.contains("12"))
    }
    @org.junit.Test
    fun automaticPromptRules() {
        fun edit(s: String) = com.example.ui.ime.sharpenPrompt(s)
        org.junit.Assert.assertEquals("Explain this to help me", edit("could you please explain this in order to help me"))
        for (original in listOf("I just want the keyboard", "https://example.com/in order to", "/write in order to", "fix this\nin order to", "could you please explain this".repeat(70))) {
            org.junit.Assert.assertEquals(original, edit(original))
        }
    }
}
