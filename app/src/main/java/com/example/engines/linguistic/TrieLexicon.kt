package com.example.engines.linguistic

import com.example.data.local.PersonalWordEntity
import kotlin.math.min

/**
 * Offline Linguistic Intelligence:
 * - Prefix Trie + frequency-ranked dictionary (general, scientific, technical, coding, multilingual, slang)
 * - Damerau-Levenshtein edit-distance + phonetic Soundex/metaphone-style correction
 * - Bigram statistical next-word prediction
 * - Personal typing profile that respects intentional expressions & slang
 */

data class WordSuggestion(
    val word: String,
    val score: Double,
    val source: String, // personal, exact, correction, phonetic, bigram, technical, multilingual
    val isAutocorrectCandidate: Boolean = false
)

class TrieNode {
    val children = hashMapOf<Char, TrieNode>()
    var frequency: Int = 0
    var word: String? = null
    var category: String = "general"
}

class TrieLexicon {
    private val root = TrieNode()
    private val wordFreq = hashMapOf<String, Int>()
    private val wordCategory = hashMapOf<String, String>()
    private val phoneticIndex = hashMapOf<String, MutableList<String>>()
    private val bigrams = hashMapOf<String, MutableMap<String, Int>>()
    private val personalWords = linkedMapOf<String, PersonalWordEntity>()
    private val rejectedCorrections = hashSetOf<Pair<String, String>>() // typed -> rejected replacement

    init {
        seedCoreVocabulary()
    }

    private fun seedCoreVocabulary() {
        val core = listOf(
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on", "with", "he",
            "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we", "say", "her", "she", "or",
            "an", "will", "my", "one", "all", "would", "there", "their", "what", "so", "up", "out", "if", "about",
            "who", "get", "which", "go", "me", "when", "make", "can", "like", "time", "no", "just", "him", "know",
            "take", "people", "into", "year", "your", "good", "some", "could", "them", "see", "other", "than",
            "then", "now", "look", "only", "come", "its", "over", "think", "also", "back", "after", "use", "two",
            "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any", "these", "give",
            "day", "most", "us", "is", "are", "was", "were", "been", "being", "has", "had", "did", "does", "hello",
            "thanks", "please", "sorry", "great", "awesome", "interesting", "question", "answer", "message", "send",
            "tomorrow", "today", "tonight", "morning", "evening", "meeting", "project", "update", "status", "check",
            "need", "help", "explain", "summary", "context", "clarity", "verify", "source", "evidence", "citation",
            "keyboard", "system", "android", "local", "offline", "privacy", "profile", "learning", "pattern",
            "structure", "relation", "discovery", "graph", "node", "edge", "concept", "compare", "analyze", "test"
        )
        core.forEachIndexed { idx, w -> insertWord(w, 1000 - idx * 5, "general") }

        val technicalAndMath = listOf(
            "algorithm", "asymptotic", "automorphism", "bayesian", "bijection", "boolean", "calculus", "cardinality",
            "coherence", "combinatorics", "computational", "conjecture", "constraint", "correlation", "covariance",
            "cryptography", "cybernetics", "deduction", "derivative", "determinant", "diarization", "differential",
            "dimensional", "diachronic", "distributional", "eigenvalue", "eigenvector", "entropy", "epistemology",
            "equivalence", "etymology", "euclidean", "exponential", "fibonacci", "finite", "fractal", "function",
            "geometry", "gradient", "grammar", "graph", "heuristic", "hierarchical", "homomorphism", "hypothesis",
            "identity", "induction", "inference", "integral", "interpolation", "invariant", "isomorphism", "jaccard",
            "kotlin", "lambda", "laplacian", "lattice", "lexical", "linear", "linguistic", "logarithm", "manifold",
            "matrix", "metacognition", "modular", "monte", "morpheme", "morphology", "multimodal", "neural",
            "nonparametric", "normalization", "ontology", "optimization", "orthogonal", "paradigm", "parametric",
            "parser", "periodic", "permutation", "phoneme", "phonetics", "polynomial", "pragmatics", "probability",
            "procedural", "provenance", "quantifier", "quaternion", "recursive", "regression", "regularization",
            "reinforcement", "resonance", "semantics", "sequence", "simplex", "stochastic", "syntactic", "syntax",
            "tensor", "tessellation", "theorem", "topological", "topology", "transducer", "transformation",
            "trigonometry", "vector", "voronoi", "wavelength"
        )
        technicalAndMath.forEach { insertWord(it, 650, "scientific") }

        val slangAndCasual = listOf(
            "bruh", "lowkey", "highkey", "ngl", "tbh", "imo", "imho", "fyi", "brb", "afk", "vibe", "vibes",
            "slay", "bet", "sus", "goat", "fr", "idk", "ikr", "lmao", "smh", "oof", "yeet", "chill", "wild", "legit"
        )
        slangAndCasual.forEach { insertWord(it, 480, "slang") }

        val multilingual = mapOf(
            "hola" to "es", "gracias" to "es", "buenos" to "es", "porque" to "es", "entonces" to "es", "tiempo" to "es",
            "bonjour" to "fr", "merci" to "fr", "toujours" to "fr", "pourquoi" to "fr", "maison" to "fr", "lumiere" to "fr",
            "hallo" to "de", "danke" to "de", "warum" to "de", "zeit" to "de", "sprache" to "de", "wissen" to "de",
            "logos" to "el", "morph" to "el", "techne" to "el", "physis" to "el", "cosmos" to "el", "sophia" to "el"
        )
        multilingual.forEach { (w, lang) -> insertWord(w, 420, "lang:$lang") }

        val defaultBigrams = listOf(
            "i" to "am", "i" to "think", "i" to "need", "i" to "want",
            "thank" to "you", "thanks" to "for", "how" to "are", "what" to "is",
            "according" to "to", "for" to "example", "in" to "order", "on" to "the",
            "of" to "the", "to" to "be", "can" to "you", "let" to "me", "please" to "verify",
            "solve" to "for", "derivative" to "of", "integral" to "of", "etymology" to "of"
        )
        defaultBigrams.forEach { (a, b) -> recordBigram(a, b, 20) }
    }

    fun insertWord(word: String, freq: Int = 100, category: String = "general") {
        val clean = word.lowercase().trim()
        if (clean.isEmpty()) return
        var cur = root
        for (ch in clean) {
            cur = cur.children.getOrPut(ch) { TrieNode() }
        }
        cur.word = clean
        cur.frequency = maxOf(cur.frequency, freq)
        cur.category = category
        wordFreq[clean] = maxOf(wordFreq[clean] ?: 0, freq)
        wordCategory[clean] = category
        val code = soundex(clean)
        phoneticIndex.getOrPut(code) { mutableListOf() }.let { list ->
            if (clean !in list) list.add(clean)
        }
    }

    fun syncPersonalProfile(entities: List<PersonalWordEntity>) {
        personalWords.clear()
        for (e in entities) {
            personalWords[e.word.lowercase()] = e
            insertWord(e.word, 900 + e.frequency * 25, "personal")
        }
    }

    fun recordBigram(prev: String, next: String, boost: Int = 1) {
        val p = prev.lowercase().trim()
        val n = next.lowercase().trim()
        if (p.isEmpty() || n.isEmpty()) return
        val map = bigrams.getOrPut(p) { hashMapOf() }
        map[n] = (map[n] ?: 0) + boost
    }

    fun markRejectedCorrection(typed: String, rejectedCandidate: String) {
        rejectedCorrections.add(typed.lowercase() to rejectedCandidate.lowercase())
    }

    fun predictNextWords(previousWord: String, limit: Int = 5): List<WordSuggestion> {
        val prev = previousWord.lowercase().trim()
        val candidates = mutableListOf<WordSuggestion>()
        bigrams[prev]?.entries
            ?.sortedByDescending { it.value }
            ?.take(limit)
            ?.forEach { (w, count) ->
                candidates.add(WordSuggestion(w, 0.8 + min(0.19, count / 100.0), "bigram"))
            }
        if (candidates.size < limit) {
            personalWords.values
                .sortedByDescending { it.frequency }
                .take(limit)
                .forEach { pw ->
                    if (candidates.none { it.word == pw.word }) {
                        candidates.add(WordSuggestion(pw.word, 0.65 + min(0.2, pw.frequency / 50.0), "personal"))
                    }
                }
        }
        if (candidates.size < limit) {
            listOf("the", "and", "is", "to", "of", "that", "for").forEach { w ->
                if (candidates.none { it.word == w }) {
                    candidates.add(WordSuggestion(w, 0.4, "general"))
                }
            }
        }
        return candidates.take(limit)
    }

    fun suggestForPrefix(prefix: String, previousWord: String = "", limit: Int = 5): List<WordSuggestion> {
        val clean = prefix.lowercase().trim()
        if (clean.isEmpty()) return predictNextWords(previousWord, limit)

        // Respect intentional personal/slang words — never force-correct them away
        val personal = personalWords[clean]
        if (personal != null && (personal.intentionalExpression || personal.rejectedCount > personal.acceptedCount)) {
            return listOf(WordSuggestion(clean, 1.0, "personal", isAutocorrectCandidate = false)) +
                prefixMatches(clean, limit - 1).filter { it.word != clean }
        }

        val results = linkedMapOf<String, WordSuggestion>()
        if (wordFreq.containsKey(clean)) {
            results[clean] = WordSuggestion(clean, 1.0, wordCategory[clean] ?: "exact", false)
        }

        val bigramBoosts = bigrams[previousWord.lowercase()] ?: emptyMap()
        for (match in prefixMatches(clean, limit * 2)) {
            val boost = (bigramBoosts[match.word] ?: 0) * 0.02
            val existing = results[match.word]
            if (existing == null || match.score + boost > existing.score) {
                results[match.word] = match.copy(score = match.score + boost)
            }
        }

        // Edit-distance & phonetic spelling correction if prefix isn't an exact high-frequency word
        if (!wordFreq.containsKey(clean) && clean.length >= 2) {
            val fuzzy = fuzzyCorrect(clean, maxDistance = if (clean.length <= 4) 1 else 2)
            for (c in fuzzy) {
                if ((clean to c.word) in rejectedCorrections) continue
                if (!results.containsKey(c.word)) {
                    results[c.word] = c
                }
            }
        }

        return results.values.sortedByDescending { it.score }.take(limit)
    }

    private fun prefixMatches(prefix: String, limit: Int): List<WordSuggestion> {
        var cur = root
        for (ch in prefix) {
            cur = cur.children[ch] ?: return emptyList()
        }
        val collected = mutableListOf<WordSuggestion>()
        fun dfs(node: TrieNode) {
            val w = node.word
            if (w != null) {
                val baseScore = 0.55 + min(0.4, node.frequency / 2500.0)
                collected.add(WordSuggestion(w, baseScore, node.category, false))
            }
            for (child in node.children.values) {
                dfs(child)
            }
        }
        dfs(cur)
        return collected.sortedByDescending { it.score }.take(limit)
    }

    fun fuzzyCorrect(typo: String, maxDistance: Int = 2): List<WordSuggestion> {
        val clean = typo.lowercase()
        val phonetic = soundex(clean)
        val pool = linkedSetOf<String>()
        phoneticIndex[phonetic]?.let { pool.addAll(it) }
        // Also scan length-compatible high-frequency words
        for ((w, freq) in wordFreq) {
            if (kotlin.math.abs(w.length - clean.length) <= maxDistance && freq >= 400) {
                pool.add(w)
            }
        }
        return pool.mapNotNull { candidate ->
            if ((clean to candidate) in rejectedCorrections) return@mapNotNull null
            val dist = damerauLevenshtein(clean, candidate)
            if (dist in 1..maxDistance) {
                val freqScore = min(0.35, (wordFreq[candidate] ?: 100) / 3000.0)
                val distScore = 1.0 - dist * 0.28
                val isPhonetic = candidate in (phoneticIndex[phonetic] ?: emptyList())
                WordSuggestion(
                    word = candidate,
                    score = (distScore + freqScore + if (isPhonetic) 0.1 else 0.0).coerceIn(0.0, 0.99),
                    source = if (isPhonetic) "phonetic" else "correction",
                    isAutocorrectCandidate = dist == 1 && (wordFreq[candidate] ?: 0) > 600
                )
            } else null
        }.sortedByDescending { it.score }.take(5)
    }

    fun detectLanguage(text: String): String {
        val tokens = text.lowercase().split(Regex("\\W+")).filter { it.isNotEmpty() }
        val langCounts = mutableMapOf<String, Int>()
        for (t in tokens) {
            val cat = wordCategory[t] ?: continue
            if (cat.startsWith("lang:")) {
                val lang = cat.removePrefix("lang:")
                langCounts[lang] = (langCounts[lang] ?: 0) + 1
            } else if (cat == "general") {
                langCounts["en"] = (langCounts["en"] ?: 0) + 1
            }
        }
        return langCounts.maxByOrNull { it.value }?.key ?: "en"
    }

    fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var d = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    d = min(d, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = d
            }
        }
        return dp[m][n]
    }

    fun soundex(word: String): String {
        val clean = word.uppercase().filter { it in 'A'..'Z' }
        if (clean.isEmpty()) return "0000"
        fun code(c: Char): Char = when (c) {
            'B', 'F', 'P', 'V' -> '1'
            'C', 'G', 'J', 'K', 'Q', 'S', 'X', 'Z' -> '2'
            'D', 'T' -> '3'
            'L' -> '4'
            'M', 'N' -> '5'
            'R' -> '6'
            else -> '0'
        }
        val sb = StringBuilder().append(clean[0])
        var prev = code(clean[0])
        for (i in 1 until clean.length) {
            val c = code(clean[i])
            if (c != '0' && c != prev) {
                sb.append(c)
                if (sb.length == 4) break
            }
            if (clean[i] !in setOf('H', 'W')) prev = c
        }
        while (sb.length < 4) sb.append('0')
        return sb.toString()
    }
}
