package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engines.upstream.AutolingEngine
import com.example.engines.upstream.ComputationalGrammarCoder
import com.example.engines.upstream.DiseminerEngine
import com.example.engines.upstream.DistributionalLexicon
import com.example.engines.upstream.EnhancedAutoLing
import com.example.engines.upstream.EnhancedDiseminer
import com.example.engines.upstream.FoundryParser
import com.example.engines.upstream.HistoricalMonteCarloEngine
import com.example.engines.upstream.InductionExample
import com.example.engines.upstream.KleinContextRuntime
import com.example.engines.upstream.KleinToolInvocation
import com.example.engines.upstream.MorphEvolutionEngine
import com.example.engines.upstream.MorphicExpressionEngine
import com.example.engines.upstream.PatternTuple
import com.example.engines.upstream.ProvenanceRegistry
import com.example.engines.upstream.PublicLanguageContactModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mozilla.javascript.Context as RhinoContext
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpstreamEquivalenceTest {

    @Test
    fun `all 30 preserved upstream sources match PROVENANCE_MANIFEST sha256 checksums`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val results = ProvenanceRegistry.verifyAllPreservedFiles(context)
        assertEquals(30, results.size)
        results.forEach { res ->
            assertTrue("SHA-256 mismatch for ${res.entry.assetPath}", res.verified)
            assertFalse("Commit SHA blank for ${res.entry.assetPath}", res.entry.commitSha.isBlank())
        }
    }

    @Test
    fun `computational grammar coder matches upstream Simlish JS suffix and frame rules`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawMjs = ProvenanceRegistry.readPreservedSource(context, "upstream/Simlish/computational-grammar-coder.mjs")
        val stripped = rawMjs.replace(
            Regex("^import .*?;\r?\n?", RegexOption.MULTILINE),
            "class Automaton { constructor(cfg) { this.cfg = cfg; } }\n"
        )
        val tmpMjs = java.io.File.createTempFile("cgc_equiv", ".mjs")
        tmpMjs.writeText(stripped)

        val sentence = "the cat quickly walks toward bright stars"
        val coder = ComputationalGrammarCoder()
        val kotlinCoded = coder.code(sentence)

        val jsOutput = try {
            val script = """
                import { ComputationalGrammarCoder } from '${tmpMjs.toURI()}';
                const c = new ComputationalGrammarCoder();
                console.log(JSON.stringify(c.code('$sentence')));
            """.trimIndent()
            val proc = ProcessBuilder("node", "--input-type=module", "-e", script)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText()
            val exit = proc.waitFor()
            if (exit == 0) out else ""
        } finally {
            tmpMjs.delete()
        }

        assertTrue("Node.js equivalence run of computational-grammar-coder.mjs should produce JSON", jsOutput.contains("words"))
        kotlinCoded.words.forEach { cw ->
            assertTrue("JS output should include word ${cw.word}", jsOutput.contains(cw.word))
            assertTrue("JS output should include codes ${cw.codes}", cw.codes.any { jsOutput.contains(it) })
        }
    }

    @Test
    fun `autoling and enhanced autoling preserve morphology, syntax induction and hypothesis queries`() {
        val autoling = AutolingEngine()
        val enhanced = EnhancedAutoLing(autoling)

        val morph = autoling.analyzeMorphology("unhappiness running walked")
        assertTrue(morph.morphemes.isNotEmpty())

        val rule = enhanced.induceRule(
            listOf(
                InductionExample(PatternTuple(listOf("stem_1"), listOf("past")), PatternTuple(listOf("stem_1_ed"), listOf("ed"))),
                InductionExample(PatternTuple(listOf("stem_2"), listOf("past")), PatternTuple(listOf("stem_2_ed"), listOf("ed")))
            )
        )
        assertNotNull(rule)

        val validation = enhanced.validateRule(rule!!.id, PatternTuple(listOf("stem_3"), listOf("past")))
        assertTrue(validation.valid)

        val query = enhanced.generateHypothesisQuery(rule.id, "sprint")
        assertNotNull(query)
        assertTrue(query!!.hypothesis.isNotEmpty())
    }

    @Test
    fun `diseminer, enhanced diseminer and distributional lexicon preserve claims, senses and Monte Carlo`() {
        val diseminer = DiseminerEngine()
        val enhanced = EnhancedDiseminer(diseminer)

        val obs = diseminer.observe("Entropy measures information uncertainty across communication channels.")
        assertTrue(obs.words >= 6)

        val claims = diseminer.extractClaims("Claude Shannon proved channel capacity theorem in 1948.")
        assertTrue(claims.isNotEmpty())

        val sense = enhanced.observe("algorithm computes optimal path quickly")
        assertTrue(sense.wordCount >= 4)

        val mc = diseminer.runMonteCarlo("entropy information", iterations = 250, seed = 42L)
        assertTrue(mc.iterations > 0)
        assertTrue(mc.bestProbability in 0.0..1.0)

        val lex = DistributionalLexicon()
        lex.observe("sym-1", "signal entropy channel noise")
        val (left, right) = lex.infer("entropy")
        assertTrue(left.isNotEmpty() || right.isNotEmpty())
    }

    @Test
    fun `language contact model, klein runtime, foundry parser and morphic engines preserve contracts`() {
        val contact = PublicLanguageContactModel()
        val res = contact.run(
            partyAAddress = "addr-a",
            partyBAddress = "addr-b",
            grammarA = mapOf("R1" to "A", "R2" to "B"),
            grammarB = mapOf("R1" to "X", "R3" to "C"),
            contactRate = 0.65,
            generations = 10,
            seed = 1L
        )
        assertEquals("Base", res.privacyBoundary)
        assertTrue(res.finalGrammar.isNotEmpty())

        val mc = HistoricalMonteCarloEngine().run(
            variants = mapOf("v1" to 0.6, "v2" to 0.4),
            seed = 7L,
            generations = 20
        )
        assertNotNull(mc.dominantVariant)

        val klein = KleinContextRuntime()
        val inv1 = KleinToolInvocation("autoling", "morph", 3, 10, listOf("ignition", "stem_split"), accepted = true)
        val inv2 = KleinToolInvocation("diseminer", "claims", 4, 10, listOf("claim_extract", "verify"), accepted = true)
        val eval = klein.evaluate("prism-keys", "test", listOf(inv1))
        assertTrue(eval.result.intensity > 0.0)

        val invReport = klein.checkInvariants("autoling", inv1, inv2, "diseminer", inv2)
        assertTrue(invReport.deterministic)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val dimensionsJson = ProvenanceRegistry.readPreservedSource(context, "upstream/GenerativeAddress/dimensions.json")
        assertTrue(dimensionsJson.length > 20)

        val foundryMeta = FoundryParser.parseGlyphMetadata("// @foundry-glyph: HEX_PRISM\n// @foundry-quality: production\n// @foundry-tags: prism,math")
        assertNotNull(foundryMeta)
        assertEquals("HEX_PRISM", foundryMeta!!.glyph)

        val morphSpec = MorphicExpressionEngine().resolve(coherence = 0.8, activeCount = 7, pressure = 0.3, hasInquiry = true)
        assertEquals("body", morphSpec.mode)

        val proposals = MorphEvolutionEngine().evaluateEvolutionProposals(
            totalNodes = 10,
            verifiedNodes = 2,
            averageResonance = 0.9
        )
        assertTrue(proposals.isNotEmpty())
        assertTrue(proposals.first().approved)
    }
}
