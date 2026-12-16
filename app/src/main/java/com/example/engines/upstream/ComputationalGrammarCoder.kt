package com.example.engines.upstream

/**
 * Exact Kotlin port of Klein & Simmons (1963) Computational Grammar Coder
 * from Simlish/you-n-i-verse/vendor/klein/computational-grammar-coder.mjs
 * and Generative-address-system/.../tool-13-computational-grammar-coder.js.
 */

data class CodedWord(
    val word: String,
    val tests: List<List<String>>,
    var codes: List<String>,
    val ambiguous: Boolean
)

data class GrammarCodedSentence(
    val sentence: String,
    val words: List<CodedWord>,
    val ambiguous: List<String>
)

class ComputationalGrammarCoder(
    customDictionary: Map<String, List<String>> = emptyMap(),
    contextFrames: List<List<String>> = emptyList()
) {
    private val dictionary: Map<String, List<String>>
    val contextFrames: MutableList<List<String>> = contextFrames.map { it.toList() }.toMutableList()

    companion object {
        val ALL = listOf("ADJ", "ADV", "NOUN", "VERB")
        val FUNCTION_WORDS: Map<String, List<String>> = mapOf(
            "a" to listOf("ART"), "an" to listOf("ART"), "the" to listOf("ART"),
            "and" to listOf("CONJC"), "or" to listOf("CONJC"), "nor" to listOf("CONJC"),
            "but" to listOf("CONJR"),
            "is" to listOf("VERB_IS"), "was" to listOf("VERB_IS"), "be" to listOf("VERB_IS"),
            "are" to listOf("VERB_IS"), "am" to listOf("VERB_IS"),
            "to" to listOf("PREP_1"), "of" to listOf("PREP_OF"),
            "i" to listOf("PN_S"), "we" to listOf("PN_S"), "he" to listOf("PN_S"),
            "she" to listOf("PN_S"), "they" to listOf("PN_S"),
            "me" to listOf("PN_O"), "us" to listOf("PN_O"), "him" to listOf("PN_O"), "them" to listOf("PN_O"),
            "my" to listOf("PN_POS"), "our" to listOf("PN_POS"), "his" to listOf("PN_POS"), "their" to listOf("PN_POS"),
            "this" to listOf("PN_DEM"), "those" to listOf("PN_DEM"), "that" to listOf("PN_REL"),
            "who" to listOf("PN_RCN"), "which" to listOf("PN_RCN"),
            "where" to listOf("PN_IND"), "anywhere" to listOf("PN_IND"), "somewhere" to listOf("PN_IND")
        )
        val SUFFIX_RULES = listOf(
            "ing" to listOf("/ING/"),
            "ed" to listOf("/ED/"),
            "ity" to listOf("NOUN"),
            "ness" to listOf("NOUN"),
            "ment" to listOf("NOUN"),
            "tion" to listOf("NOUN"),
            "ous" to listOf("ADJ"),
            "ful" to listOf("ADJ"),
            "ly" to listOf("ADV"),
            "ize" to listOf("VERB"),
            "ise" to listOf("VERB"),
            "s" to listOf("NOUN", "VERB")
        )
        private val TOKEN_REGEX = Regex("[A-Za-z0-9'-]+|[.,;:!?]")
        private val PUNCT_REGEX = Regex("^[.,;:!?]$")
        private val DIGITS_REGEX = Regex("^\\d+$")
        private val CAP_REGEX = Regex("^[A-Z]")
    }

    init {
        val merged = linkedMapOf<String, List<String>>()
        FUNCTION_WORDS.forEach { (k, v) -> merged[k.lowercase()] = v }
        customDictionary.forEach { (k, v) -> merged[k.lowercase()] = v.toList() }
        dictionary = merged
    }

    fun candidates(word: String, sentenceInitial: Boolean = false): CodedWord {
        val lower = word.lowercase()
        val tests = mutableListOf<List<String>>()
        if (PUNCT_REGEX.matches(word)) tests.add(listOf(if (word == ".") ".TYPE" else ",TYPE"))
        if (DIGITS_REGEX.matches(word)) tests.add(listOf("ADJ"))
        if (!sentenceInitial && CAP_REGEX.containsMatchIn(word)) tests.add(listOf("NOUN", "ADJ"))
        dictionary[lower]?.let { tests.add(it.toList()) }
        SUFFIX_RULES.firstOrNull { lower.endsWith(it.first) }?.let { tests.add(it.second.toList()) }
        if (tests.isEmpty()) tests.add(ALL)

        val common = tests.reduce { a, b -> a.filter { it in b } }
        val resolved = common.ifEmpty { tests.flatten().distinct() }
        return CodedWord(
            word = word,
            tests = tests,
            codes = resolved,
            ambiguous = resolved.size > 1
        )
    }

    fun code(sentence: String): GrammarCodedSentence {
        val words = TOKEN_REGEX.findAll(sentence).map { it.value }.toList()
        val items = words.mapIndexed { idx, w -> candidates(w, sentenceInitial = idx == 0) }.toMutableList()
        applyFrames(items)
        val finalized = items.map { it.copy(ambiguous = it.codes.size > 1) }
        return GrammarCodedSentence(
            sentence = sentence,
            words = finalized,
            ambiguous = finalized.filter { it.codes.size > 1 }.map { it.word }
        )
    }

    private fun applyFrames(items: List<CodedWord>) {
        for (left in items.indices) {
            if (items[left].codes.size != 1) continue
            for (right in (left + 1) until items.size) {
                if (items[right].codes.size != 1) continue
                val middle = items.subList(left + 1, right)
                if (middle.isEmpty() || middle.size > 3 || middle.all { it.codes.size == 1 }) continue
                val matchingFrames = contextFrames.filter { frame ->
                    if (frame.size == items.size) true
                    else frame.size == middle.size + 2 &&
                        frame.firstOrNull() == items[left].codes[0] &&
                        frame.lastOrNull() == items[right].codes[0]
                }
                for (i in middle.indices) {
                    val allowed = matchingFrames.mapNotNull { it.getOrNull(i + 1) }.distinct()
                    if (allowed.isNotEmpty()) {
                        val reduced = middle[i].codes.filter { it in allowed }
                        if (reduced.isNotEmpty()) middle[i].codes = reduced
                    }
                }
                break
            }
        }
    }
}
