package com.example.engines.upstream

import kotlin.math.min

/**
 * Exact Kotlin port of:
 * - Generative-address-system/.../tool-14-autoling.js (AutolingEngine, Klein 1968 UWCS TR #43)
 * - SynthAi/.../UPGRADES/adapters/EnhancedAutoLing.js (EnhancedAutoLing)
 * - SynthAi/.../substrate/mesh072/core/klein_autoling_learner.mjs (KleinAutoLingLearner)
 */

data class MorphemeAnalysis(
    val segment: String,
    val gloss: String,
    val features: Map<String, Boolean>,
    val isAllomorph: Boolean,
    val primaryGloss: Boolean,
    val secondaryGloss: Boolean
)

data class MorphologyResult(
    val morphemes: List<MorphemeAnalysis>,
    val segmentationAlgorithm: String,
    val confidence: Double
)

data class GrammarRule(
    val lhs: String,
    val rhs: List<String>,
    val isSentenceRule: Boolean,
    val isContextSensitive: Boolean,
    val testHistory: MutableList<RuleTestRecord> = mutableListOf(),
    var confidence: Double = 0.5
)

data class RuleTestRecord(
    val accepted: Boolean,
    val frame: Int
)

data class RuleTestPrompt(
    val prompt: String,
    val rule: String,
    val accepted: Boolean
)

data class PhraseLearningResult(
    val grammar: List<GrammarRule>,
    val newRules: List<GrammarRule>,
    val tests: List<RuleTestPrompt>
)

data class SemanticNode(
    val id: String,
    val surface: String,
    val lemma: String,
    val pos: String,
    val features: MutableMap<String, Boolean>,
    val gloss: String,
    val confidence: Double,
    var depth: Int,
    val children: MutableList<String>,
    var parent: String?
)

data class SemanticEdge(
    val from: String,
    val to: String,
    val label: String
)

data class SemanticTree(
    val root: String,
    val nodes: MutableMap<String, SemanticNode>,
    val edges: List<SemanticEdge>,
    val frame: Int
)

data class AutolingPipelineResult(
    val morphology: MorphologyResult,
    val phraseStructure: PhraseLearningResult,
    val parseTree: SemanticTree,
    val confidence: Double
)

class AutolingEngine {
    val grammar = mutableListOf<GrammarRule>()
    val transformations = mutableListOf<Pair<String, String>>()
    var frame: Int = 0
        private set
    val illegalSet = mutableListOf<String>()
    val heuristicCounters = mutableMapOf("h1" to 0, "h2" to 0, "h3" to 0, "h4" to 0, "h5" to 0)

    companion object {
        private val RE_1ST = Regex("^(I|me|my|we|us|our)$", RegexOption.IGNORE_CASE)
        private val RE_2ND = Regex("^(you|your|yours)$", RegexOption.IGNORE_CASE)
        private val RE_3RD = Regex("^(he|she|it|they|him|her|them|his|its|their)$", RegexOption.IGNORE_CASE)
        private val RE_SING = Regex("^(I|you|he|she|it|me|him|her)$", RegexOption.IGNORE_CASE)
        private val RE_PLUR = Regex("^(we|they|us|them)$", RegexOption.IGNORE_CASE)
        private val RE_PRES = Regex("^(eat|run|walk|talk|is|are|am)$", RegexOption.IGNORE_CASE)
        private val RE_PAST = Regex("^(ate|ran|walked|talked|was|were)$", RegexOption.IGNORE_CASE)
        private val RE_ANIM = Regex("^(I|you|he|she|we|they|man|woman|dog|cat)$", RegexOption.IGNORE_CASE)
        private val RE_HUMAN = Regex("^(I|you|he|she|we|they|man|woman|person)$", RegexOption.IGNORE_CASE)
        private val RE_NOUN = Regex("^(man|woman|dog|cat|fish|book|table|car|house|tree)$", RegexOption.IGNORE_CASE)
        private val RE_VERB = Regex("^(eat|run|walk|talk|read|write|sleep|think|love|hate|is|are|am|was|were)$", RegexOption.IGNORE_CASE)
        private val RE_DET = Regex("^(the|a|an|this|that|these|those)$", RegexOption.IGNORE_CASE)
        private val RE_ADJ = Regex("^(big|small|red|blue|happy|sad|good|bad|old|new)$", RegexOption.IGNORE_CASE)
        private val RE_ADV = Regex("^(quickly|slowly|happily|sadly|very|quite|rather)$", RegexOption.IGNORE_CASE)
        private val RE_PREP = Regex("^(in|on|at|by|with|from|to|for|of|about)$", RegexOption.IGNORE_CASE)

        fun extractFeatures(segment: String): MutableMap<String, Boolean> = linkedMapOf(
            "1st_person" to RE_1ST.matches(segment),
            "2nd_person" to RE_2ND.matches(segment),
            "3rd_person" to RE_3RD.matches(segment),
            "singular" to RE_SING.matches(segment),
            "plural" to RE_PLUR.matches(segment),
            "present" to RE_PRES.matches(segment),
            "past" to RE_PAST.matches(segment),
            "animate" to RE_ANIM.matches(segment),
            "human" to RE_HUMAN.matches(segment),
            "noun" to RE_NOUN.matches(segment),
            "verb" to RE_VERB.matches(segment),
            "determiner" to RE_DET.matches(segment),
            "adjective" to RE_ADJ.matches(segment),
            "adverb" to RE_ADV.matches(segment),
            "preposition" to RE_PREP.matches(segment)
        )
    }

    fun analyzeMorphology(input: String): MorphologyResult {
        val segments = input.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val morphemes = mutableListOf<MorphemeAnalysis>()
        for (segment in segments) {
            val features = extractFeatures(segment)
            val isPrimary = listOf("1st_person", "2nd_person", "3rd_person").any { features[it] == true }
            morphemes.add(
                MorphemeAnalysis(
                    segment = segment,
                    gloss = generateGloss(features),
                    features = features,
                    isAllomorph = detectAllomorph(features, morphemes),
                    primaryGloss = isPrimary,
                    secondaryGloss = !isPrimary
                )
            )
        }
        val totalFeatures = morphemes.sumOf { m -> m.features.values.count { it } }
        val confidence = if (morphemes.isNotEmpty()) min(totalFeatures.toDouble() / (morphemes.size * 5.0), 1.0) else 0.0
        return MorphologyResult(
            morphemes = morphemes,
            segmentationAlgorithm = "distributional-cut(${segments.size}-segments)",
            confidence = confidence
        )
    }

    fun generateGloss(features: Map<String, Boolean>): String =
        features.entries.filter { it.value }.joinToString(", ") { it.key }

    fun detectAllomorph(features: Map<String, Boolean>, existing: List<MorphemeAnalysis>): Boolean =
        existing.any { m ->
            val overlap = features.keys.count { k -> features[k] == true && m.features[k] == true }
            overlap > 2
        }

    fun learnPhraseStructure(sentence: String): PhraseLearningResult {
        frame++
        val tokens = sentence.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val complete = attemptParse(tokens)
        if (complete) return PhraseLearningResult(grammar.toList(), emptyList(), emptyList())
        val newRules = applyHeuristics(tokens)
        val tests = newRules.map { testRule(it) }
        return PhraseLearningResult(grammar.toList(), newRules, tests)
    }

    private fun attemptParse(tokens: List<String>): Boolean {
        val target = tokens.joinToString(" ")
        return grammar.any { it.isSentenceRule && it.rhs.joinToString(" ") == target }
    }

    private fun applyHeuristics(tokens: List<String>): List<GrammarRule> {
        if (tokens.isEmpty()) return emptyList()
        if (grammar.none { it.isSentenceRule }) {
            heuristicCounters["h1"] = (heuristicCounters["h1"] ?: 0) + 1
            val rule = GrammarRule(
                lhs = "S",
                rhs = tokens.toList(),
                isSentenceRule = true,
                isContextSensitive = false,
                confidence = 0.5
            )
            grammar.add(rule)
            return listOf(rule)
        }
        val rules = mutableListOf<GrammarRule>()
        for (i in 0 until tokens.size - 1) {
            for (j in i + 1 until tokens.size) {
                val env1 = tokens.subList(0, i) + tokens.subList(i + 1, tokens.size)
                val env2 = tokens.subList(0, j) + tokens.subList(j + 1, tokens.size)
                if (env1 == env2) {
                    val count = (heuristicCounters["h2"] ?: 0) + 1
                    heuristicCounters["h2"] = count
                    val rule = GrammarRule(
                        lhs = "Class_$count",
                        rhs = listOf(tokens[i], tokens[j]),
                        isSentenceRule = false,
                        isContextSensitive = false,
                        confidence = 0.6
                    )
                    grammar.add(rule)
                    rules.add(rule)
                }
            }
        }
        return rules
    }

    fun testRule(rule: GrammarRule): RuleTestPrompt {
        val sentenceRules = grammar.filter { it.isSentenceRule }
        val testSentence = (sentenceRules.firstOrNull() ?: rule).rhs.joinToString(" ")
        val accepted = validateTestSentence(testSentence)
        rule.testHistory.add(RuleTestRecord(accepted, frame))
        if (!accepted) illegalSet.add(testSentence)
        rule.confidence = rule.testHistory.count { it.accepted }.toDouble() / rule.testHistory.size.coerceAtLeast(1)
        return RuleTestPrompt("CAN YOU SAY: $testSentence", rule.lhs, accepted)
    }

    fun validateTestSentence(sentence: String): Boolean {
        val tokens = sentence.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val features = tokens.map { extractFeatures(it) }
        for (i in 0 until features.size - 1) {
            if (features[i]["singular"] == true &&
                features[i + 1]["plural"] == true &&
                features[i + 1]["verb"] == true
            ) return false
        }
        return true
    }

    fun inferPOS(token: String): String {
        val f = extractFeatures(token)
        return when {
            f["noun"] == true -> "NOUN"
            f["verb"] == true -> "VERB"
            f["determiner"] == true -> "DET"
            f["adjective"] == true -> "ADJ"
            f["adverb"] == true -> "ADV"
            f["preposition"] == true -> "PREP"
            else -> "UNKNOWN"
        }
    }

    fun parseSemantic(input: String, morphology: MorphologyResult = analyzeMorphology(input)): SemanticTree {
        val tokens = input.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val nodes = linkedMapOf<String, SemanticNode>()
        val edges = mutableListOf<SemanticEdge>()
        for (i in tokens.indices) {
            val node = SemanticNode(
                id = "t_$i",
                surface = tokens[i],
                lemma = tokens[i].lowercase(),
                pos = inferPOS(tokens[i]),
                features = extractFeatures(tokens[i]),
                gloss = morphology.morphemes.getOrNull(i)?.gloss ?: "",
                confidence = if (morphology.morphemes.getOrNull(i) != null) 0.8 else 0.5,
                depth = 0,
                children = mutableListOf(),
                parent = null
            )
            nodes[node.id] = node
            if (i > 0) edges.add(SemanticEdge("t_${i - 1}", "t_$i", "next"))
        }
        buildHierarchy(nodes)
        return SemanticTree("SENT", nodes, edges, frame)
    }

    private fun buildHierarchy(nodes: MutableMap<String, SemanticNode>) {
        val tokens = nodes.values.filter { it.id.startsWith("t_") }
        var i = 0
        while (i < tokens.size) {
            if (tokens[i].pos == "DET") {
                val npStart = i
                i++
                while (i < tokens.size && (tokens[i].pos == "ADJ" || tokens[i].pos == "NOUN")) i++
                if (i > npStart + 1) {
                    val npId = "NP_$npStart"
                    val slice = tokens.subList(npStart, i)
                    nodes[npId] = SemanticNode(
                        id = npId,
                        surface = slice.joinToString(" ") { it.surface },
                        lemma = "NP",
                        pos = "NP",
                        features = linkedMapOf(),
                        gloss = "noun phrase",
                        confidence = 0.7,
                        depth = 1,
                        children = slice.map { it.id }.toMutableList(),
                        parent = null
                    )
                    for (t in slice) {
                        t.parent = npId
                        t.depth = 2
                    }
                }
            } else {
                i++
            }
        }
    }

    fun propagateFeatures(tree: SemanticTree) {
        val nodes = tree.nodes.values.toList()
        for (node in nodes) {
            for (childId in node.children) {
                val child = tree.nodes[childId] ?: continue
                for ((k, v) in child.features) {
                    if (v && node.features[k] != true) node.features[k] = true
                }
            }
        }
        for (node in nodes) {
            val parentId = node.parent ?: continue
            val parent = tree.nodes[parentId] ?: continue
            for ((k, v) in parent.features) {
                if (v && node.features[k] != true) node.features[k] = true
            }
        }
    }

    fun overallConfidence(tree: SemanticTree): Double {
        val nodes = tree.nodes.values
        if (nodes.isEmpty()) return 0.0
        return nodes.sumOf { it.confidence } / nodes.size
    }

    fun runPipeline(input: String): AutolingPipelineResult {
        val morphology = analyzeMorphology(input)
        val phraseStructure = learnPhraseStructure(input)
        val parseTree = parseSemantic(input, morphology)
        propagateFeatures(parseTree)
        return AutolingPipelineResult(
            morphology = morphology,
            phraseStructure = phraseStructure,
            parseTree = parseTree,
            confidence = overallConfidence(parseTree)
        )
    }

    fun getStats(): Map<String, Int> = mapOf(
        "grammarRules" to grammar.size,
        "transformations" to transformations.size,
        "frames" to frame,
        "illegalSentences" to illegalSet.size
    )
}

data class PatternTuple(
    val relations: List<String>,
    val constraints: List<String>
)

data class InductionExample(
    val input: PatternTuple,
    val output: PatternTuple
)

data class InducedRule(
    val id: String,
    val anchorConstraint: String?,
    val inputPattern: PatternTuple,
    val addedTemplates: List<String>,
    val supportExampleIds: List<String>,
    val counterexampleIds: List<String>,
    val confidence: Double,
    val status: String
)

data class ValidationResult(
    val valid: Boolean,
    val score: Double,
    val constraintsSatisfied: Boolean? = null
)

data class HypothesisQuery(
    val ruleId: String,
    val hypothesis: List<String>,
    val underConstraint: String?
)

class EnhancedAutoLing(val parser: AutolingEngine = AutolingEngine()) {
    private var ruleSequence = 0
    private val rules = mutableListOf<InducedRule>()

    private fun templatize(relation: String): String = relation.replace(Regex("\\d+"), "N")

    private fun jaccard(a: List<String>, b: List<String>): Double {
        val setA = a.toSet()
        val setB = b.toSet()
        val union = setA + setB
        if (union.isEmpty()) return 1.0
        val inter = setA.count { it in setB }
        return inter.toDouble() / union.size
    }

    fun induceRule(examples: List<InductionExample>): InducedRule? {
        if (examples.size < 2) return null
        val counts = mutableMapOf<String, Int>()
        for (ex in examples) {
            for (c in ex.input.constraints) {
                counts[c] = (counts[c] ?: 0) + 1
            }
        }
        val sorted = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        val anchor = sorted.firstOrNull()?.key
        val supportIdx = mutableListOf<Int>()
        val counterexampleIds = mutableListOf<String>()
        examples.forEachIndexed { i, ex ->
            if (anchor != null && anchor in ex.input.constraints) supportIdx.add(i)
            else counterexampleIds.add("ex-$i")
        }
        if (supportIdx.isEmpty()) return null
        val supporting = supportIdx.map { examples[it] }
        val inTpl = supporting.map { it.input.relations.map(::templatize) }
        val outTpl = supporting.map { it.output.relations.map(::templatize) }
        val commonIn = inTpl[0].filter { t -> inTpl.all { t in it } }
        val commonOut = outTpl[0].filter { t -> outTpl.all { t in it } }
        val added = commonOut.filter { it !in commonIn }
        val confidence = supportIdx.size.toDouble() / examples.size
        val status = when {
            confidence >= 0.8 -> "validated"
            confidence >= 0.5 -> "provisional"
            else -> "candidate"
        }
        val rule = InducedRule(
            id = "rule-${++ruleSequence}",
            anchorConstraint = anchor,
            inputPattern = PatternTuple(commonIn, if (anchor != null) listOf(anchor) else emptyList()),
            addedTemplates = added,
            supportExampleIds = supportIdx.map { "ex-$it" },
            counterexampleIds = counterexampleIds,
            confidence = confidence,
            status = status
        )
        rules.add(rule)
        return rule
    }

    fun validateRule(ruleId: String, testInput: PatternTuple): ValidationResult {
        val rule = rules.find { it.id == ruleId } ?: return ValidationResult(false, 0.0)
        val constraintsSatisfied = rule.inputPattern.constraints.all { it in testInput.constraints }
        if (!constraintsSatisfied) return ValidationResult(false, 0.0, false)
        val score = jaccard(rule.inputPattern.relations, testInput.relations.map(::templatize))
        return ValidationResult(score >= 0.6, score, true)
    }

    fun generateHypothesisQuery(ruleId: String, novelSeed: String): HypothesisQuery? {
        val rule = rules.find { it.id == ruleId } ?: return null
        val hypothesis = rule.inputPattern.relations.map { it.replace("N", novelSeed) } +
            rule.addedTemplates.map { it.replace("N", novelSeed) }
        return HypothesisQuery(ruleId, hypothesis, rule.anchorConstraint)
    }

    fun getRules(): List<InducedRule> = rules.toList()

    fun analyzeMorphology(input: String) = parser.analyzeMorphology(input)
    fun learnPhraseStructure(sentence: String) = parser.learnPhraseStructure(sentence)
    fun parseSemantic(input: String) = parser.parseSemantic(input)
    fun runPipeline(input: String) = parser.runPipeline(input)
}
