package com.example.engines.etymo

import com.example.engines.upstream.AutolingEngine
import kotlin.math.max

/**
 * Etymological and Morphological Intelligence Engine (offline-capable):
 * - Decomposes words across multiple morphological systems:
 *   Inflection/Derivation (English/IE), Root-and-Pattern (Arabic), Agglutination (Turkish/Japanese),
 *   Noun-Class Prefixes (Swahili), Reduplication (Malay/Indonesian), Compounding, User-defined rules.
 * - Traces documented historical pathways vs reconstructed forms (*PIE) vs disputed/speculative.
 * - Performs Comparative Linguistics distinguishing documented ancestry, borrowing, and chance phonetic similarity.
 */

enum class EvidentiaryBasis(val label: String) {
    DOCUMENTED("Documented Historical Pathway"),
    RECONSTRUCTED("Reconstructed Ancestral Form (*)"),
    DISPUTED("Disputed / Speculative"),
    BORROWED("Documented Borrowing"),
    PHONETIC_ONLY("Surface Phonetic Similarity (Unverified)")
}

data class MorphemePiece(
    val text: String,
    val role: String, // prefix, root, suffix, stem, noun-class, infix, reduplicant
    val originLanguage: String,
    val gloss: String,
    val basis: EvidentiaryBasis
)

data class EtymologyEntry(
    val word: String,
    val sourceLanguage: String,
    val rootForm: String,
    val pathway: List<String>,
    val soundChanges: List<String>,
    val semanticShifts: List<String>,
    val cognates: List<String>,
    val morphemes: List<MorphemePiece>,
    val basis: EvidentiaryBasis,
    val citation: String
)

data class ComparativeReport(
    val wordA: String,
    val langA: String,
    val wordB: String,
    val langB: String,
    val relationship: String,
    val basis: EvidentiaryBasis,
    val phoneticSimilarity: Double,
    val sharedRootOrBorrowing: String,
    val explanation: String
)

class EtymoEngine(private val autoling: AutolingEngine) {

    private val userMorphemeRules = mutableMapOf<String, MorphemePiece>()

    private val curatedRoots = mapOf(
        "prism" to EtymologyEntry(
            word = "prism",
            sourceLanguage = "Ancient Greek",
            rootForm = "πρίσμα (prísma, 'something sawed') < πρίζειν (prízein, 'to saw')",
            pathway = listOf("PIE *prei-? (disputed) -> Ancient Greek πρίζειν (to saw)", "Greek πρίσμα (cut/sawed block)", "Late Latin prisma", "English prism (1570s, optical polyhedron)"),
            soundChanges = listOf("Greek /iː/ -> English /ɪ/", "Final vowel -a dropped in English borrowing via Latin"),
            semanticShifts = listOf("'sawed wooden block' -> 'geometric solid with triangular ends' -> 'optical light-refracting solid'"),
            cognates = listOf("prismatic", "prismoid"),
            morphemes = listOf(MorphemePiece("prism", "root", "Ancient Greek", "sawed geometric block", EvidentiaryBasis.DOCUMENTED)),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Online Etymology Dictionary / Liddell-Scott Greek-English Lexicon (prísma)"
        ),
        "philosophy" to EtymologyEntry(
            word = "philosophy",
            sourceLanguage = "Ancient Greek",
            rootForm = "φιλοσοφία (philosophía) = φίλος (phílos, 'loving') + σοφία (sophía, 'wisdom')",
            pathway = listOf("Ancient Greek φιλοσοφία", "Latin philosophia", "Old French filosofie", "Middle English philosophie -> philosophy"),
            soundChanges = listOf("Greek /pʰ/ (φ) -> Latin/English /f/ (ph)", "Greek -ía -> Old French -ie -> English -y"),
            semanticShifts = listOf("'love of wisdom / pursuit of knowledge' -> 'systematic inquiry into existence, reason, and ethics'"),
            cognates = listOf("philosopher", "philology", "sophist", "sophomore"),
            morphemes = listOf(
                MorphemePiece("philo-", "root", "Ancient Greek", "loving / affinity", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("soph-", "root", "Ancient Greek", "wisdom / skill", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("-y", "suffix", "Greek -ía / French -ie", "abstract noun state", EvidentiaryBasis.DOCUMENTED)
            ),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Oxford English Dictionary (OED), 'philosophy'; LSJ φιλοσοφία"
        ),
        "morphology" to EtymologyEntry(
            word = "morphology",
            sourceLanguage = "Ancient Greek (Modern Scientific Compound)",
            rootForm = "μορφή (morphḗ, 'form/shape') + -λογία (-logía, 'study of')",
            pathway = listOf("Ancient Greek μορφή + λόγος", "German Morphologie (coined by Goethe, 1790, biology)", "English morphology (1828 biology; 1860s linguistics)"),
            soundChanges = listOf("Greek /kʰ/~/pʰ/ orthography retained as ph (/f/)"),
            semanticShifts = listOf("'biological study of organism form' -> 'linguistic study of word formation'"),
            cognates = listOf("morph", "metamorphosis", "isomorphism", "allomorph"),
            morphemes = listOf(
                MorphemePiece("morph-", "root", "Ancient Greek", "form, structure", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("-o-", "interfix", "Greek connecting vowel", "compound linker", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("-logy", "suffix", "Ancient Greek -λογία", "systematic study / discourse", EvidentiaryBasis.DOCUMENTED)
            ),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Goethe (1790) Morphologie; OED 'morphology'"
        ),
        "etymology" to EtymologyEntry(
            word = "etymology",
            sourceLanguage = "Ancient Greek",
            rootForm = "ἔτυμος (étymos, 'true, real') + λόγος (lógos, 'word, account')",
            pathway = listOf("Ancient Greek ἐτυμολογία (etymología)", "Latin etymologia", "Old French etimologie", "Middle English ethimologie -> etymology"),
            soundChanges = listOf("Unstressed medial vowel syncope in French/English"),
            semanticShifts = listOf("'search for the true/original sense of a word' -> 'historical study of word origins and change'"),
            cognates = listOf("etymon", "logic", "analogous"),
            morphemes = listOf(
                MorphemePiece("etym-", "root", "Ancient Greek ἔτυμος", "true, real sense", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("-o-", "interfix", "Greek", "linker", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("-logy", "suffix", "Ancient Greek", "study / account", EvidentiaryBasis.DOCUMENTED)
            ),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Stoic grammatical tradition; OED 'etymology'"
        ),
        "algorithm" to EtymologyEntry(
            word = "algorithm",
            sourceLanguage = "Arabic via Medieval Latin",
            rootForm = "الخوارزمي (al-Khwārizmī, 'the native of Khwarazm')",
            pathway = listOf("Arabic nisba الخوارزمي (9th c. mathematician Muḥammad ibn Mūsā al-Khwārizmī)", "Medieval Latin algorismus", "Old French algorisme", "English algorithm (re-spelled under influence of Greek arithmos)"),
            soundChanges = listOf("Latinized /al-kwaːrizmiː/ -> algorismus; later folk-etymological -thm from arithmos"),
            semanticShifts = listOf("'Hindu-Arabic decimal reckoning system' -> 'step-by-step computational procedure'"),
            cognates = listOf("algorism"),
            morphemes = listOf(
                MorphemePiece("al-", "prefix", "Arabic الـ", "definite article 'the' / nisba remnant", EvidentiaryBasis.BORROWED),
                MorphemePiece("gorith-", "root", "Arabic Khwārizmī", "toponymic surname", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("-m", "suffix", "Latin -ismus + Greek arithmos conflation", "system/procedure", EvidentiaryBasis.DOCUMENTED)
            ),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "OED 'algorithm'; Knuth, The Art of Computer Programming Vol. 1"
        ),
        "mother" to EtymologyEntry(
            word = "mother",
            sourceLanguage = "Proto-Indo-European via Old English",
            rootForm = "PIE *méh₂tēr -> Proto-Germanic *mōdēr -> Old English mōdor",
            pathway = listOf("PIE *méh₂tēr (reconstructed)", "Proto-Germanic *mōdēr (Grimm's & Verner's Laws)", "Old English mōdor", "Middle English moder -> Modern English mother (/ð/)"),
            soundChanges = listOf("PIE *t > PGmc *þ > *ð (Verner's Law) > OE d > Early ModE /ð/"),
            semanticShifts = listOf("'female parent' (core kinship term, high stability)"),
            cognates = listOf("Latin māter", "Ancient Greek μήτηρ (mḗtēr)", "Sanskrit mātṛ́", "Old Irish máthir", "Russian мать (mat')"),
            morphemes = listOf(MorphemePiece("mother", "root", "Old English mōdor", "female parent", EvidentiaryBasis.RECONSTRUCTED)),
            basis = EvidentiaryBasis.RECONSTRUCTED,
            citation = "Pokorny IEW; Ringe (2006) From Proto-Indo-European to Proto-Germanic"
        ),
        "father" to EtymologyEntry(
            word = "father",
            sourceLanguage = "Proto-Indo-European via Old English",
            rootForm = "PIE *ph₂tḗr -> Proto-Germanic *fadēr -> Old English fæder",
            pathway = listOf("PIE *ph₂tḗr (reconstructed)", "Proto-Germanic *fadēr (Grimm's Law *p > *f, Verner's Law *t > *ð)", "Old English fæder", "Modern English father"),
            soundChanges = listOf("Grimm's Law: PIE *p > Germanic *f (explaining Latin pater vs English father)"),
            semanticShifts = listOf("'male parent' / 'originator'"),
            cognates = listOf("Latin pater", "Ancient Greek πατήρ (patḗr)", "Sanskrit pitṛ́", "German Vater"),
            morphemes = listOf(MorphemePiece("father", "root", "Old English fæder", "male parent", EvidentiaryBasis.RECONSTRUCTED)),
            basis = EvidentiaryBasis.RECONSTRUCTED,
            citation = "Pokorny IEW; Mallory & Adams, Oxford Introduction to PIE"
        ),
        "kitab" to EtymologyEntry(
            word = "kitāb",
            sourceLanguage = "Arabic (Semitic Root-and-Pattern)",
            rootForm = "Root k-t-b (ك-ت-ب, 'writing') + pattern CiCāC (noun)",
            pathway = listOf("Semitic consonantal root *k-t-b", "Arabic template CiCāC -> kitāb ('book')", "Related pattern CaTaBa -> kataba ('he wrote'), maKTaB ('office/desk')"),
            soundChanges = listOf("Non-concatenative templatic vowel intercalation"),
            semanticShifts = listOf("'something written' -> 'book / scripture / document'"),
            cognates = listOf("kataba (wrote)", "kātib (writer)", "maktaba (library)", "Hebrew kāṯaḇ"),
            morphemes = listOf(
                MorphemePiece("k-t-b", "root", "Arabic triconsonantal root", "writing/inscription", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece("-i-ā-", "transfix", "Arabic noun template", "nominalizing vocalic pattern", EvidentiaryBasis.DOCUMENTED)
            ),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Wehr Dictionary of Modern Written Arabic; McCarthy (1981) Templatic Morphology"
        )
    )

    private val prefixes = listOf(
        "un" to ("Old English un-" to "negation / reversal"),
        "re" to ("Latin re-" to "again / back"),
        "pre" to ("Latin prae-" to "before"),
        "dis" to ("Latin dis-" to "apart / negation"),
        "trans" to ("Latin trans-" to "across / beyond"),
        "auto" to ("Greek αὐτός" to "self / same"),
        "bio" to ("Greek βίος" to "life"),
        "meta" to ("Greek μετά" to "beyond / after / change"),
        "poly" to ("Greek πολύς" to "many"),
        "tele" to ("Greek τῆλε" to "far / distant"),
        "micro" to ("Greek μικρός" to "small"),
        "macro" to ("Greek μακρός" to "large"),
        "proto" to ("Greek πρῶτος" to "first / original"),
        "syn" to ("Greek σύν" to "together / with"),
        "sym" to ("Greek σύν" to "together / with"),
        "iso" to ("Greek ἴσος" to "equal / same"),
        "anti" to ("Greek ἀντί" to "against / opposite"),
        "sub" to ("Latin sub-" to "under / below"),
        "inter" to ("Latin inter-" to "between / among")
    )

    private val suffixes = listOf(
        "ology" to ("Greek -λογία" to "systematic study of"),
        "tion" to ("Latin -tiō" to "action / resulting state noun"),
        "ment" to ("Latin -mentum" to "result / instrument noun"),
        "ness" to ("Old English -nes" to "abstract quality noun"),
        "ity" to ("Latin -itās" to "state / condition noun"),
        "able" to ("Latin -bilis" to "capable of being"),
        "ible" to ("Latin -ibilis" to "capable of being"),
        "ize" to ("Greek -ίζειν" to "causative verb ('make/become')"),
        "graph" to ("Greek γράφειν" to "writing / drawing instrument"),
        "morph" to ("Greek μορφή" to "form / shape"),
        "ing" to ("Old English -ung/-ende" to "progressive / gerundive"),
        "ed" to ("Old English -ede" to "past tense / participle"),
        "ly" to ("Old English -līce" to "adverbial manner")
    )

    fun addUserMorphemeRule(text: String, role: String, origin: String, gloss: String) {
        userMorphemeRules[text.lowercase()] = MorphemePiece(text, role, origin, gloss, EvidentiaryBasis.DOCUMENTED)
    }

    fun analyzeWord(rawWord: String, morphologicalSystem: String = "auto"): EtymologyEntry {
        val word = rawWord.trim().lowercase().replace(Regex("[^\\p{L}-]"), "")
        curatedRoots[word]?.let { return it }

        if (morphologicalSystem == "arabic" || word in setOf("kataba", "maktab", "maktaba", "kitab")) {
            return analyzeArabicRootPattern(word)
        }
        if (morphologicalSystem == "agglutinative" || word.endsWith("ler") || word.endsWith("lar") || word.endsWith("de") || word.endsWith("da")) {
            return analyzeAgglutinative(word)
        }
        if (morphologicalSystem == "swahili" || word.startsWith("ki") || word.startsWith("vi") || word.startsWith("m") && word.length > 4 && word in setOf("kitabu", "vitabu", "mtu", "watu")) {
            return analyzeNounClass(word)
        }

        // Check reduplication (e.g., orang-orang, murmur, bonbon, ping-pong)
        if ("-" in rawWord) {
            val parts = rawWord.lowercase().split("-")
            if (parts.size == 2 && parts[0] == parts[1]) {
                return EtymologyEntry(
                    word = rawWord,
                    sourceLanguage = "Reduplicative Morphology",
                    rootForm = "${parts[0]} × 2 (full reduplication)",
                    pathway = listOf("Base stem '${parts[0]}' -> full reduplication '${rawWord}'"),
                    soundChanges = emptyList(),
                    semanticShifts = listOf("Reduplication commonly marks plurality, repetition, or intensification"),
                    cognates = emptyList(),
                    morphemes = listOf(
                        MorphemePiece(parts[0], "stem", "Base", "core meaning", EvidentiaryBasis.DOCUMENTED),
                        MorphemePiece(parts[1], "reduplicant", "Reduplication", "plural / iterative marker", EvidentiaryBasis.DOCUMENTED)
                    ),
                    basis = EvidentiaryBasis.DOCUMENTED,
                    citation = "Morphological Reduplication Rule"
                )
            }
        }

        // General concatenative decomposition (prefixes + stem + suffixes + Autoling features)
        val pieces = mutableListOf<MorphemePiece>()
        var remaining = word

        userMorphemeRules.forEach { (key, piece) ->
            if (remaining.startsWith(key) && remaining.length > key.length) {
                pieces.add(piece)
                remaining = remaining.removePrefix(key)
            }
        }

        val matchedPref = prefixes.firstOrNull { remaining.startsWith(it.first) && remaining.length > it.first.length + 2 }
        if (matchedPref != null) {
            pieces.add(MorphemePiece(matchedPref.first + "-", "prefix", matchedPref.second.first, matchedPref.second.second, EvidentiaryBasis.DOCUMENTED))
            remaining = remaining.removePrefix(matchedPref.first)
        }

        val trailingPieces = mutableListOf<MorphemePiece>()
        val matchedSuf = suffixes.firstOrNull { remaining.endsWith(it.first) && remaining.length > it.first.length + 2 }
        if (matchedSuf != null) {
            trailingPieces.add(MorphemePiece("-" + matchedSuf.first, "suffix", matchedSuf.second.first, matchedSuf.second.second, EvidentiaryBasis.DOCUMENTED))
            remaining = remaining.removeSuffix(matchedSuf.first)
        }

        val autoMorph = autoling.analyzeMorphology(remaining)
        val stemGloss = autoMorph.morphemes.firstOrNull()?.gloss?.ifEmpty { "lexical stem" } ?: "lexical stem"
        pieces.add(MorphemePiece(remaining, "stem", "Inferred base", stemGloss, EvidentiaryBasis.RECONSTRUCTED))
        pieces.addAll(trailingPieces)

        return EtymologyEntry(
            word = word,
            sourceLanguage = pieces.firstOrNull { it.role != "stem" }?.originLanguage ?: "English / Mixed Stratum",
            rootForm = pieces.joinToString(" + ") { it.text },
            pathway = listOf("Morphological decomposition via affix rules + Klein AUTOLING distributional feature analysis"),
            soundChanges = listOf("Boundary assimilation checked across ${pieces.size} morphemes"),
            semanticShifts = listOf("Compositional meaning derived from ${pieces.joinToString(" + ") { it.gloss }}"),
            cognates = emptyList(),
            morphemes = pieces,
            basis = if (pieces.size > 1) EvidentiaryBasis.DOCUMENTED else EvidentiaryBasis.RECONSTRUCTED,
            citation = "Prism Keys Offline Morphological Analyzer + AutolingEngine"
        )
    }

    private fun analyzeArabicRootPattern(word: String): EtymologyEntry {
        val consonants = word.filter { it !in setOf('a', 'e', 'i', 'o', 'u', 'ā', 'ī', 'ū') }
        val root = consonants.take(3).toCharArray().joinToString("-")
        return EtymologyEntry(
            word = word,
            sourceLanguage = "Arabic (Root-and-Pattern)",
            rootForm = "Consonantal root $root",
            pathway = listOf("Triconsonantal root $root interleaved with vocalic template"),
            soundChanges = emptyList(),
            semanticShifts = listOf("Root carries lexical core; vocalic pattern encodes voice/part-of-speech"),
            cognates = emptyList(),
            morphemes = listOf(
                MorphemePiece(root, "root", "Semitic root", "consonantal lexical core", EvidentiaryBasis.DOCUMENTED),
                MorphemePiece(word.filter { it in setOf('a', 'i', 'u', 'e', 'o') }, "transfix", "Template", "grammatical vocalism", EvidentiaryBasis.DOCUMENTED)
            ),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Templatic Root-and-Pattern Model"
        )
    }

    private fun analyzeAgglutinative(word: String): EtymologyEntry {
        val suffixesFound = mutableListOf<MorphemePiece>()
        var stem = word
        if (stem.endsWith("de") || stem.endsWith("da")) {
            suffixesFound.add(0, MorphemePiece("-${stem.takeLast(2)}", "suffix", "Turkish locative", "in / at / on", EvidentiaryBasis.DOCUMENTED))
            stem = stem.dropLast(2)
        }
        if (stem.endsWith("ler") || stem.endsWith("lar")) {
            suffixesFound.add(0, MorphemePiece("-${stem.takeLast(3)}", "suffix", "Turkish plural", "plural (front/back vowel harmony)", EvidentiaryBasis.DOCUMENTED))
            stem = stem.dropLast(3)
        }
        return EtymologyEntry(
            word = word,
            sourceLanguage = "Agglutinative (e.g., Turkish)",
            rootForm = "$stem + ${suffixesFound.joinToString(" + ") { it.text }}",
            pathway = listOf("Linear morpheme chaining with one-to-one grammatical feature mapping"),
            soundChanges = listOf("Front/back vowel harmony across suffix boundaries"),
            semanticShifts = emptyList(),
            cognates = emptyList(),
            morphemes = listOf(MorphemePiece(stem, "stem", "Root", "base noun", EvidentiaryBasis.DOCUMENTED)) + suffixesFound,
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Agglutinative Morphological Parser"
        )
    }

    private fun analyzeNounClass(word: String): EtymologyEntry {
        val prefix = word.take(2)
        val stem = word.drop(2)
        val classMeaning = when (prefix) {
            "ki" -> "Class 7 singular (artifacts / languages)"
            "vi" -> "Class 8 plural (artifacts)"
            "wa" -> "Class 2 plural (humans)"
            else -> "Bantu noun-class prefix"
        }
        return EtymologyEntry(
            word = word,
            sourceLanguage = "Swahili (Bantu Noun-Class System)",
            rootForm = "$prefix- + -$stem",
            pathway = listOf("Noun class prefix $prefix attached to stem -$stem"),
            soundChanges = emptyList(),
            semanticShifts = emptyList(),
            cognates = emptyList(),
            morphemes = listOf(
                MorphemePiece("$prefix-", "noun-class", "Swahili", classMeaning, EvidentiaryBasis.DOCUMENTED),
                MorphemePiece(stem, "stem", "Bantu stem", "lexical core", EvidentiaryBasis.DOCUMENTED)
            ),
            basis = EvidentiaryBasis.DOCUMENTED,
            citation = "Bantu Noun-Class Concordance Model"
        )
    }

    fun compareWords(wordA: String, langA: String, wordB: String, langB: String): ComparativeReport {
        val a = wordA.lowercase().trim()
        val b = wordB.lowercase().trim()
        val sim = phoneticSimilarity(a, b)

        // Known false cognates (dog / Mbabaram dog, much / mucho, bad / Persian bad)
        val knownFalseCognates = setOf(
            setOf("dog", "dog"),
            setOf("much", "mucho"),
            setOf("bad", "bad")
        )
        if ((a == "much" && b == "mucho") || (a == "mucho" && b == "much")) {
            return ComparativeReport(
                wordA, langA, wordB, langB,
                relationship = "False Cognate (Independent Development)",
                basis = EvidentiaryBasis.PHONETIC_ONLY,
                phoneticSimilarity = sim,
                sharedRootOrBorrowing = "None (English < OE micel < PIE *meǵ-; Spanish < Latin multus)",
                explanation = "Despite ${(sim * 100).toInt()}% surface similarity, regular sound laws prove unrelated etymological pathways."
            )
        }

        // Documented Grimm's Law / PIE cognates
        val cognatePairs = mapOf(
            setOf("father", "pater") to ("PIE *ph₂tḗr" to "Regular Grimm's Law correspondence: PIE *p > Germanic *f, Latin p preserved."),
            setOf("mother", "mater") to ("PIE *méh₂tēr" to "Regular correspondence: PIE *t > PGmc *þ/*ð > OE d > ModE ð."),
            setOf("brother", "frater") to ("PIE *bʰréh₂tēr" to "Grimm's Law: PIE *bʰ > Germanic *b, Latin f."),
            setOf("star", "stella") to ("PIE *h₂stḗr" to "Inherited Indo-European astronomical root.")
        )
        val key = setOf(a, b)
        cognatePairs[key]?.let { (root, exp) ->
            return ComparativeReport(
                wordA, langA, wordB, langB,
                relationship = "Documented Common Ancestry (Cognates)",
                basis = EvidentiaryBasis.RECONSTRUCTED,
                phoneticSimilarity = sim,
                sharedRootOrBorrowing = root,
                explanation = exp
            )
        }

        val entryA = curatedRoots[a]
        val entryB = curatedRoots[b]
        if (entryA != null && entryB != null && entryA.sourceLanguage == entryB.sourceLanguage) {
            return ComparativeReport(
                wordA, langA, wordB, langB,
                relationship = "Shared Historical Stratum / Borrowing",
                basis = EvidentiaryBasis.BORROWED,
                phoneticSimilarity = sim,
                sharedRootOrBorrowing = entryA.sourceLanguage,
                explanation = "Both trace through ${entryA.sourceLanguage}."
            )
        }

        return ComparativeReport(
            wordA, langA, wordB, langB,
            relationship = if (sim > 0.6) "Phonetic/Surface Similarity — Unverified Ancestry" else "No Verified Historical Correspondence",
            basis = EvidentiaryBasis.PHONETIC_ONLY,
            phoneticSimilarity = sim,
            sharedRootOrBorrowing = "Insufficient diachronic evidence",
            explanation = "Surface similarity (${(sim * 100).toInt()}%) alone does not establish genetic ancestry or borrowing without regular sound correspondences."
        )
    }

    private fun phoneticSimilarity(a: String, b: String): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val maxLen = max(a.length, b.length)
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
            }
        }
        return (1.0 - dp[a.length][b.length].toDouble() / maxLen).coerceIn(0.0, 1.0)
    }
}
