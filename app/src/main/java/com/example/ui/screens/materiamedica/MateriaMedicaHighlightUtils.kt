package com.example.ui.screens.materiamedica

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.data.CaseEntity
import com.example.data.SelectedRubric

data class HighlightTerms(
    val exactPhrases: List<String> = emptyList(),
    val meaningPhrases: List<String> = emptyList(),
    val relatedWords: Set<String> = emptySet()
)

data class HighlightResult(
    val annotatedText: AnnotatedString,
    val exactMatchCount: Int,
    val wordMatchCount: Int
) {
    val totalCount: Int get() = exactMatchCount + wordMatchCount
}

object MateriaMedicaHighlightUtils {

    val STOP_WORDS = setOf(
        "of", "a", "an", "the", "in", "on", "at", "by", "to", "for", "as", "or", "and",
        "is", "it", "be", "so", "up", "if", "my", "we", "he", "his", "her", "its", "who",
        "whom", "but", "not", "no", "nor", "too", "yet", "can", "did", "do", "does",
        "with", "from", "after", "before", "during", "when", "then", "than", "that", "this",
        "these", "those", "have", "has", "had", "will", "would", "should", "could", "been",
        "being", "very", "much", "more", "most", "also", "into", "over", "under", "about",
        "upon", "such", "some", "only", "other", "their", "there", "where", "which", "while",
        "what", "pain", "pains", "feel", "feels", "feeling", "like", "without", "every",
        "part", "parts", "both", "side", "sides", "well", "patient", "worse", "better",
        "agg", "amel", "mild", "severe", "great", "little", "many", "often", "same"
    )

    // Short 2-letter / high-frequency stop words strictly excluded from token search & highlight
    val FUNCTION_STOP_WORDS = setOf(
        "of", "a", "an", "the", "in", "on", "at", "by", "to", "for", "as", "or", "and",
        "is", "it", "be", "so", "up", "if", "my", "we", "he", "his", "her", "its", "who",
        "but", "not", "no", "nor", "too", "yet", "from", "with", "into", "over", "under",
        "than", "then", "that", "this", "have", "has", "had", "will", "was", "were", "are",
        "been", "being", "very", "much", "more", "most", "also", "when", "where", "which",
        "while", "what", "some", "only", "such", "same"
    )

    // Homeopathic clinical meaning equivalence clusters for semantic highlighting & search
    val CLINICAL_MEANING_GROUPS: List<List<String>> = listOf(
        listOf("fear of death", "fear of dying", "dread of death", "fears death", "fear to die", "fear he will die", "fear she will die", "afraid of dying", "afraid of death", "predicts the time of death", "predicts death", "agonizing fear of death"),
        listOf("fear of dark", "fear of darkness", "dread of darkness", "fear of ghosts"),
        listOf("fear of being alone", "fear alone", "dread of being alone", "dread of solitude", "aversion to solitude", "desires company"),
        listOf("fear of falling", "dread of falling", "dread of downward motion"),
        listOf("fear of crowds", "fear of public places", "dread of a crowd", "agoraphobia"),
        listOf("anxiety about health", "anxiety of health", "fear of incurable disease", "fear of disease"),
        listOf("ailments from grief", "grief", "silent grief", "disappointed love", "mortification"),
        listOf("ailments from anger", "bad effects of anger", "fit of anger", "violent anger", "indignation"),
        listOf("ailments from fright", "bad effects of fright", "effects of fright", "frightened easily"),
        listOf("weeping easily", "weeps easily", "tearful mood", "disposition to weep", "cries easily", "involuntary weeping"),
        listOf("worse from consolation", "consolation agg", "aggravated by consolation", "consolation aggravates"),
        listOf("great restlessness", "anxious restlessness", "tossing about", "tosses about in bed", "cannot keep still"),
        listOf("weakness of memory", "loss of memory", "forgetfulness", "forgetful", "defective memory"),
        listOf("throbbing headache", "pulsating headache", "pulsating pain in head", "beating headache", "hammering headache", "bursting headache"),
        listOf("headache from sun", "pain in head from sun", "exposure to sun", "sunstroke", "heat of sun"),
        listOf("vertigo", "dizziness", "giddiness", "swimming in head", "reeling sensation"),
        listOf("photophobia", "intolerance of light", "sensitive to light", "dread of light"),
        listOf("ringing in ears", "roaring in ears", "buzzing in ears", "tinnitus", "noises in ears"),
        listOf("epistaxis", "nosebleed", "bleeding from nose", "bleeding of nose"),
        listOf("runny nose", "fluent coryza", "watery coryza", "watery discharge from nose"),
        listOf("plug sensation in throat", "lump in throat", "globus hystericus", "ball in throat"),
        listOf("craving sweets", "desires sweets", "desire for sweets", "longing for sweets", "desires sugar"),
        listOf("craving salt", "desires salt", "desire for salt", "longing for salt"),
        listOf("desire for cold water", "craving cold drinks", "thirst for cold water", "longing for cold water"),
        listOf("thirstless", "absence of thirst", "no thirst", "without thirst", "never thirsty"),
        listOf("extreme thirst", "unquenchable thirst", "burning thirst", "violent thirst", "insatiable thirst", "great thirst"),
        listOf("thirst for small quantities", "drinks little and often", "small quantities often", "sips often", "little at a time"),
        listOf("heartburn", "acidity", "waterbrash", "acid eructations", "sour eructations"),
        listOf("flatulence", "distension of abdomen", "abdomen distended", "bloated abdomen", "wind in abdomen", "tympanites"),
        listOf("hard stool", "hard knotty stool", "dry hard stool", "constipation", "ineffectual urging for stool", "no desire for stool"),
        listOf("diarrhea", "diarrhoea", "loose stools", "watery stool", "loose motions"),
        listOf("piles", "hemorrhoids", "haemorrhoids", "bleeding piles"),
        listOf("dry cough", "hard dry cough", "teasing dry cough", "hacking cough"),
        listOf("shortness of breath", "difficult respiration", "dyspnea", "dyspnoea", "want of breath", "oppressed breathing"),
        listOf("palpitation", "palpitations", "violent beating of heart", "tumultuous beating of heart"),
        listOf("burning in soles", "burning soles of feet", "heat of soles", "hot feet", "uncovers feet"),
        listOf("itching at night", "itching worse at night", "pruritus at night", "itching warm in bed"),
        listOf("sleeplessness", "insomnia", "cannot sleep", "wakefulness", "loss of sleep"),
        listOf("chilly", "lack of vital heat", "want of vital heat", "sensitive to cold", "takes cold easily"),
        listOf("worse at night", "aggravation at night", "night aggravation", "nocturnal aggravation"),
        listOf("worse after midnight", "aggravation after midnight", "1 to 2 a.m.", "after midnight"),
        listOf("worse 4 to 8 p.m.", "4 to 8 p.m.", "4 p.m. to 8 p.m.", "afternoon 4 to 8"),
        listOf("better in open air", "amelioration in open air", "relieved in open air", "desires open air"),
        listOf("worse in warm room", "aggravated in a warm room", "intolerant of warm room", "warm room agg"),
        listOf("worse in wet weather", "cold wet weather", "damp weather", "rainy weather"),
        listOf("worse from motion", "aggravated by motion", "least motion", "worse on moving"),
        listOf("better from pressure", "ameliorated by hard pressure", "relieved by pressure", "lying on painful side"),
        listOf("painful menses", "dysmenorrhea", "dysmenorrhoea", "menstrual colic", "painful menstruation"),
        listOf("burning urination", "burning during urination", "scalding urine", "burning in urethra")
    )

    fun extractMeaningfulTokens(rawQuery: String): List<String> {
        return rawQuery.lowercase()
            .replace("->", " ")
            .replace("[-:,;./()'\"<>]+".toRegex(), " ")
            .split("\\s+".toRegex())
            .map { it.trim() }
            .filter { it.length >= 2 && it !in FUNCTION_STOP_WORDS }
            .distinct()
    }

    /**
     * Converts structured Kent / clinical rubric strings into natural equivalent phrases too
     * (e.g. "fear, death, of" -> ["fear, death, of", "fear of death", "death of fear"]).
     */
    private fun expandPhraseVariants(rawPhrase: String): List<String> {
        val clean = rawPhrase
            .replace("->", " ")
            .replace("[-:,;./]+".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
            .lowercase()
        if (clean.length < 3) return emptyList()
        val out = linkedSetOf(clean)

        // Convert Kent comma order like "fear death of" -> "fear of death", "anxiety health about" -> "anxiety about health"
        val words = clean.split(" ").filter { it.isNotBlank() }
        if (words.size == 3 && words[2] in setOf("of", "about", "from", "with", "during", "after", "before", "in", "on", "to")) {
            out.add("${words[0]} ${words[2]} ${words[1]}")
        }
        if (words.size == 4 && words[2] in setOf("of", "about") && words[3] == "during") {
            out.add("${words[0]} ${words[2]} ${words[1]}")
        }
        if (words.contains("headache")) {
            out.add(clean.replace("headache", "pain in head"))
            out.add(clean.replace("headache", "head pain"))
        }
        if (words.contains("throbbing")) {
            out.add(clean.replace("throbbing", "pulsating"))
        }
        if (words.contains("pulsating")) {
            out.add(clean.replace("pulsating", "throbbing"))
        }
        return out.toList()
    }

    /**
     * Finds clinical synonym phrases sharing the exact same meaning as the given symptom/query.
     */
    fun findMeaningPhrasesForQuery(rawPhrase: String): List<String> {
        val variants = expandPhraseVariants(rawPhrase)
        if (variants.isEmpty()) return emptyList()
        val rawTokens = extractMeaningfulTokens(rawPhrase).toSet()
        val matched = linkedSetOf<String>()

        for (group in CLINICAL_MEANING_GROUPS) {
            val hitsGroup = group.any { entry ->
                variants.any { v -> v == entry || v.contains(entry) || (v.length >= 6 && entry.contains(v)) } ||
                    (rawTokens.size >= 2 && group.any { entry ->
                        val eTokens = extractMeaningfulTokens(entry).toSet()
                        eTokens.isNotEmpty() && rawTokens.containsAll(eTokens) && eTokens.size >= 2
                    })
            }
            if (hitsGroup) {
                group.forEach { entry ->
                    if (!variants.contains(entry)) {
                        matched.add(entry)
                    }
                }
            }
        }
        variants.drop(1).forEach { matched.add(it) }
        return matched.toList()
    }

    /**
     * Extracts salient clinical search terms from a case to auto-highlight in Materia Medica:
     * 1. Exact symptom phrases (e.g. "fear of death" — never fractured into isolated common words)
     * 2. Clinical meaning equivalents (e.g. "dread of death", "fear of dying")
     * 3. Standalone single-word symptoms only when the source symptom itself is a single term.
     */
    fun extractCaseTerms(
        selectedRubrics: List<SelectedRubric> = emptyList(),
        caseEntity: CaseEntity? = null
    ): HighlightTerms {
        val exactPhrases = linkedSetOf<String>()
        val meaningPhrases = linkedSetOf<String>()
        val singleWordSymptoms = linkedSetOf<String>()

        fun processSymptomExpression(rawExpr: String) {
            val cleaned = rawExpr
                .replace("^\\s*(\\d+[.)\\-\\s]+|[-*•]\\s*)".toRegex(), "")
                .replace("\\s*\\+{1,3}\\s*".toRegex(), " ")
                .replace("\\s*\\((Mental|Physical|Common|Uncommon)[^)]*\\)".toRegex(RegexOption.IGNORE_CASE), "")
                .trim()
            if (cleaned.length < 3) return

            val variants = expandPhraseVariants(cleaned)
            val meaningfulTokens = extractMeaningfulTokens(cleaned)
            val meanings = findMeaningPhrasesForQuery(cleaned)
            meaningPhrases.addAll(meanings)

            if (meaningfulTokens.size >= 2) {
                exactPhrases.addAll(variants)
            } else if (meaningfulTokens.size == 1) {
                val tok = meaningfulTokens[0]
                if (tok.length >= 4 && tok !in STOP_WORDS) {
                    singleWordSymptoms.add(tok)
                }
                exactPhrases.addAll(variants)
            }
        }

        // 1. From Selected Rubrics
        for (rub in selectedRubrics) {
            processSymptomExpression(rub.rubricText)
            val subParts = rub.rubricText.split("->", "-").map { it.trim() }
            for (part in subParts) {
                if (extractMeaningfulTokens(part).size >= 2) {
                    exactPhrases.addAll(expandPhraseVariants(part))
                    meaningPhrases.addAll(findMeaningPhrasesForQuery(part))
                }
            }
        }

        // 2. From Totality Notes & Chief Complaint & Mental/Generals
        val textBlocks = listOfNotNull(
            caseEntity?.totalitySymptomNotes,
            caseEntity?.chiefComplaint,
            caseEntity?.mentalSymptoms,
            caseEntity?.physicalGenerals,
            caseEntity?.lsmcSensation,
            caseEntity?.lsmcModality,
            caseEntity?.cravingsAversions
        )

        for (block in textBlocks) {
            if (block.isNotBlank()) {
                val lines = block.split("\n", ";", ".")
                for (line in lines) {
                    processSymptomExpression(line)
                }
            }
        }

        val sortedExact = exactPhrases.filter { it.length >= 4 }.sortedByDescending { it.length }
        val sortedMeaning = meaningPhrases.filter { it.length >= 4 && it !in exactPhrases }.sortedByDescending { it.length }
        return HighlightTerms(
            exactPhrases = sortedExact,
            meaningPhrases = sortedMeaning,
            relatedWords = singleWordSymptoms
        )
    }

    /**
     * Backward-compatible keyword extractor
     */
    fun extractCaseKeywords(
        selectedRubrics: List<SelectedRubric> = emptyList(),
        caseEntity: CaseEntity? = null
    ): Set<String> {
        val t = extractCaseTerms(selectedRubrics, caseEntity)
        return (t.exactPhrases + t.relatedWords).toSet()
    }

    /**
     * Highlights matching terms in symptomText prioritizing:
     * 1. Exact phrase match (strongest)
     * 2. Clinical meaning / synonym phrase match (secondary distinct highlight)
     * 3. Individual single-term clinical words ONLY when meaningful and outside phrases (never stop-words).
     */
    fun highlightMatches(
        text: String,
        terms: HighlightTerms,
        isDark: Boolean,
        userQuery: String = "",
        allowWordFallbackForMultiWordQuery: Boolean = false
    ): HighlightResult {
        if (text.isBlank()) {
            return HighlightResult(AnnotatedString(""), 0, 0)
        }

        val exactHighlightBg = if (isDark) Color(0x66FF8F00) else Color(0x4DFF6F00)
        val exactHighlightColor = if (isDark) Color(0xFFFFE082) else Color(0xFFBF360C)

        val meaningHighlightBg = if (isDark) Color(0x4D2E7D32) else Color(0x2E2E7D32)
        val meaningHighlightColor = if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)

        val wordHighlightBg = if (isDark) Color(0x3DFFA000) else Color(0x2BFFB74D)
        val wordHighlightColor = if (isDark) Color(0xFFFFD54F) else Color(0xFF8A4700)

        val lowerText = text.lowercase()

        fun findWholePhraseRanges(phrases: List<String>, existing: List<IntRange> = emptyList()): List<IntRange> {
            val foundRanges = mutableListOf<IntRange>()
            for (phrase in phrases.distinct()) {
                if (phrase.length < 3) continue
                var startIndex = 0
                while (startIndex < lowerText.length) {
                    val found = lowerText.indexOf(phrase, startIndex)
                    if (found == -1) break

                    val prevChar = if (found > 0) lowerText[found - 1] else ' '
                    val nextCharIdx = found + phrase.length
                    val nextChar = if (nextCharIdx < lowerText.length) lowerText[nextCharIdx] else ' '

                    val isWordStart = !prevChar.isLetterOrDigit()
                    val isWordEnd = !nextChar.isLetterOrDigit()

                    if (isWordStart && isWordEnd) {
                        val range = found until (found + phrase.length)
                        val overlapsExisting = existing.any { ex ->
                            maxOf(ex.first, range.first) <= minOf(ex.last, range.last)
                        }
                        if (!overlapsExisting && foundRanges.none { it.first <= range.first && it.last >= range.last }) {
                            foundRanges.add(range)
                        }
                    }
                    startIndex = found + 1
                }
            }
            return mergeIntervals(foundRanges)
        }

        // 1. Collect exact phrases + semantic meaning phrases (clinician query first)
        val candidateExactPhrases = linkedSetOf<String>()
        val candidateMeaningPhrases = linkedSetOf<String>()
        val trimmedQuery = userQuery.trim().lowercase()
        val queryTokens = if (trimmedQuery.isNotBlank()) extractMeaningfulTokens(trimmedQuery) else emptyList()

        if (trimmedQuery.length >= 2) {
            candidateExactPhrases.add(trimmedQuery)
            val cleanedUserQuery = trimmedQuery.replace("[-:,;./]+".toRegex(), " ").replace("\\s+".toRegex(), " ").trim()
            if (cleanedUserQuery.length >= 2) {
                candidateExactPhrases.add(cleanedUserQuery)
            }
            candidateMeaningPhrases.addAll(findMeaningPhrasesForQuery(trimmedQuery))
        }
        candidateExactPhrases.addAll(terms.exactPhrases)
        candidateMeaningPhrases.addAll(terms.meaningPhrases)

        val mergedExactRanges = findWholePhraseRanges(candidateExactPhrases.toList())
        val mergedMeaningRanges = findWholePhraseRanges(candidateMeaningPhrases.toList(), mergedExactRanges)

        // 2. Single-word matches ONLY for standalone single-word terms/queries (never stop words or splitting multi-word case phrases)
        val candidateWords = linkedSetOf<String>()
        if (trimmedQuery.isNotBlank()) {
            if (queryTokens.size == 1) {
                val single = queryTokens[0]
                if (single.length >= 3 && single !in FUNCTION_STOP_WORDS) candidateWords.add(single)
            } else if (allowWordFallbackForMultiWordQuery && mergedExactRanges.isEmpty() && mergedMeaningRanges.isEmpty()) {
                queryTokens.filter { it.length >= 3 && it !in FUNCTION_STOP_WORDS }.forEach { candidateWords.add(it) }
            }
        }
        terms.relatedWords.filter { it.length >= 3 && it !in FUNCTION_STOP_WORDS }.forEach { candidateWords.add(it) }

        val occupiedRanges = mergedExactRanges + mergedMeaningRanges
        val wordRanges = mutableListOf<IntRange>()
        for (word in candidateWords) {
            var startIndex = 0
            while (startIndex < lowerText.length) {
                val found = lowerText.indexOf(word, startIndex)
                if (found == -1) break

                val prevChar = if (found > 0) lowerText[found - 1] else ' '
                val nextCharIdx = found + word.length
                val nextChar = if (nextCharIdx < lowerText.length) lowerText[nextCharIdx] else ' '

                val isWordStart = !prevChar.isLetterOrDigit()
                val isWordEnd = !nextChar.isLetterOrDigit()

                if (isWordStart && isWordEnd) {
                    val range = found until (found + word.length)
                    val overlapsHigher = occupiedRanges.any { ex ->
                        maxOf(ex.first, range.first) <= minOf(ex.last, range.last)
                    }
                    if (!overlapsHigher) {
                        wordRanges.add(range)
                    }
                }
                startIndex = found + 1
            }
        }

        val mergedWordRanges = mergeIntervals(wordRanges)

        val annotated = buildAnnotatedString {
            append(text)

            for (range in mergedExactRanges) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.ExtraBold,
                        background = exactHighlightBg,
                        color = exactHighlightColor
                    ),
                    start = range.first,
                    end = minOf(range.last + 1, text.length)
                )
            }

            for (range in mergedMeaningRanges) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        background = meaningHighlightBg,
                        color = meaningHighlightColor
                    ),
                    start = range.first,
                    end = minOf(range.last + 1, text.length)
                )
            }

            for (range in mergedWordRanges) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        background = wordHighlightBg,
                        color = wordHighlightColor
                    ),
                    start = range.first,
                    end = minOf(range.last + 1, text.length)
                )
            }
        }

        return HighlightResult(
            annotatedText = annotated,
            exactMatchCount = mergedExactRanges.size + mergedMeaningRanges.size,
            wordMatchCount = mergedWordRanges.size
        )
    }

    /**
     * Finds the character offset of the best clinical match inside [text] for snippet previewing
     * (Exact phrase > Meaning phrase > Meaningful content word; never stop-words like "of").
     */
    fun findBestMatchStartIndex(text: String, query: String): Int {
        val lowerText = text.lowercase()
        val trimmed = query.trim().lowercase()
        if (trimmed.isBlank()) return 0

        val cleaned = trimmed.replace("[-:,;./]+".toRegex(), " ").replace("\\s+".toRegex(), " ").trim()
        val candidates = (listOf(trimmed, cleaned) + findMeaningPhrasesForQuery(trimmed)).distinct()
        for (phrase in candidates) {
            if (phrase.length < 3) continue
            var startIdx = 0
            while (startIdx < lowerText.length) {
                val found = lowerText.indexOf(phrase, startIdx)
                if (found == -1) break
                val prev = if (found > 0) lowerText[found - 1] else ' '
                val next = if (found + phrase.length < lowerText.length) lowerText[found + phrase.length] else ' '
                if (!prev.isLetterOrDigit() && !next.isLetterOrDigit()) return found
                startIdx = found + 1
            }
        }
        val tokens = extractMeaningfulTokens(trimmed)
        for (tok in tokens) {
            var startIdx = 0
            while (startIdx < lowerText.length) {
                val found = lowerText.indexOf(tok, startIdx)
                if (found == -1) break
                val prev = if (found > 0) lowerText[found - 1] else ' '
                val next = if (found + tok.length < lowerText.length) lowerText[found + tok.length] else ' '
                if (!prev.isLetterOrDigit() && !next.isLetterOrDigit()) return found
                startIdx = found + 1
            }
        }
        return 0
    }

    /**
     * Backward-compatible highlight helper
     */
    fun highlightMatches(
        text: String,
        keywords: Set<String>,
        isDark: Boolean
    ): Pair<AnnotatedString, Int> {
        val result = highlightMatches(
            text = text,
            terms = HighlightTerms(relatedWords = keywords),
            isDark = isDark
        )
        return Pair(result.annotatedText, result.totalCount)
    }

    private fun mergeIntervals(intervals: List<IntRange>): List<IntRange> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals.sortedBy { it.first }
        val merged = mutableListOf<IntRange>()
        var current = sorted[0]
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.first <= current.last + 1) {
                current = current.first..maxOf(current.last, next.last)
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }
}
