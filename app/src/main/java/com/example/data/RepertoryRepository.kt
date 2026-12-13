package com.example.data

import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject

class RepertoryRepository(
    val rubricDao: RubricDao,
    val remedyDao: RemedyDao
) {
    val rubricCount: Flow<Int> = rubricDao.getRubricCount()
    val remedyCount: Flow<Int> = remedyDao.getRemedyCount()

    private val remedyCountCache = java.util.concurrent.ConcurrentHashMap<String, Int>()

    suspend fun getChapters(repertoryType: String = REPERTORY_ORIGINAL_KENT): List<String> = withContext(Dispatchers.IO) {
        val src = sourceForRepertoryType(repertoryType)
        when {
            repertoryType == REPERTORY_ORIGINAL_KENT ->
                rubricDao.getChaptersBySource("Kent").filter { ORIGINAL_KENT_CHAPTERS.contains(it.uppercase().trim()) }
            src != null -> rubricDao.getChaptersBySource(src)
            else -> rubricDao.getAllChapters()
        }
    }

    suspend fun getRubricCountForType(repertoryType: String = REPERTORY_ORIGINAL_KENT): Int = withContext(Dispatchers.IO) {
        val src = sourceForRepertoryType(repertoryType)
        when {
            repertoryType == REPERTORY_ORIGINAL_KENT -> rubricDao.getRubricCountInChaptersAndSource(ORIGINAL_KENT_CHAPTERS, "Kent")
            src != null -> rubricDao.getRubricCountBySource(src)
            else -> rubricDao.getRubricCountSync()
        }
    }

    suspend fun getRemedyCountForType(repertoryType: String = REPERTORY_ORIGINAL_KENT): Int = withContext(Dispatchers.IO) {
        remedyCountCache[repertoryType]?.let { return@withContext it }
        val jsonList = when (repertoryType) {
            REPERTORY_ORIGINAL_KENT -> rubricDao.getRemediesJsonBySourceAndChapters("Kent", ORIGINAL_KENT_CHAPTERS)
            else -> {
                val src = sourceForRepertoryType(repertoryType)
                if (src != null) rubricDao.getRemediesJsonBySource(src) else emptyList()
            }
        }
        val count = if (jsonList.isNotEmpty()) {
            val unique = HashSet<String>(800)
            for (json in jsonList) {
                var idx = 0
                val len = json.length
                while (idx < len) {
                    val q1 = json.indexOf('"', idx)
                    if (q1 < 0) break
                    val q2 = json.indexOf('"', q1 + 1)
                    if (q2 < 0) break
                    val raw = json.substring(q1 + 1, q2).trim().trimEnd('.').lowercase()
                    if (raw.isNotEmpty()) unique.add(raw)
                    idx = q2 + 1
                }
            }
            unique.size
        } else {
            remedyDao.getRemedyCountSync()
        }
        if (count > 0) remedyCountCache[repertoryType] = count
        count
    }

    suspend fun searchRubrics(query: String, repertoryType: String = REPERTORY_ORIGINAL_KENT): List<RubricEntity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        return withContext(Dispatchers.IO) {
            val src = sourceForRepertoryType(repertoryType)
            val rawResults = searchRubricsRaw(q, src)
            if (repertoryType == REPERTORY_ORIGINAL_KENT) {
                rawResults.filter { ORIGINAL_KENT_CHAPTERS.contains(it.chapter.uppercase().trim()) }
            } else {
                rawResults
            }
        }
    }

    private suspend fun searchRubricsRaw(query: String, sourceFilter: String? = null): List<RubricEntity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        return withContext(Dispatchers.IO) {
            val cleanedQuery = q.lowercase()
                .replace("->", " ")
                .replace("[-:,;./]".toRegex(), " ")
                .replace("\\s+".toRegex(), " ")
                .trim()
            val tokens = cleanedQuery.split(" ").filter { it.length >= 2 }
            if (tokens.isEmpty()) return@withContext emptyList()

            val candidates = LinkedHashMap<Long, RubricEntity>()

            fun addFiltered(list: List<RubricEntity>) {
                for (item in list) {
                    if (sourceFilter == null || (item.source ?: "Kent").equals(sourceFilter, ignoreCase = true)) {
                        candidates[item.id] = item
                    }
                }
            }

            // 0. Instant FTS4 Full-Text Index Search (< 3ms across 149k+ rubrics)
            addFiltered(queryFtsRubrics(tokens, limit = 150, sourceFilter = sourceFilter))

            // 1. Direct exact/prefix fast supplements + LIKE fallback when FTS hits are sparse
            if (candidates.size < 12) {
                addFiltered(rubricDao.searchRubrics(q, limit = 140))
                addFiltered(rubricDao.searchRubricsPrefix(q, limit = 140))
                if (cleanedQuery != q.lowercase()) {
                    addFiltered(rubricDao.searchRubrics(cleanedQuery, limit = 140))
                    addFiltered(rubricDao.searchRubricsPrefix(cleanedQuery, limit = 140))
                }

                if (tokens.size >= 3) {
                    addFiltered(rubricDao.searchRubricsTriple(tokens[0], tokens[1], tokens[2], limit = 80))
                }
                if (tokens.size >= 2) {
                    addFiltered(rubricDao.searchRubricsMulti(tokens[0], tokens[1], limit = 80))
                }

                // 2. Individual token searches (OR FTS for multi-word clinical phrases)
                for (tok in tokens.take(4)) {
                    if (tok.length >= 3) {
                        addFiltered(queryFtsRubrics(listOf(tok), limit = 80, sourceFilter = sourceFilter))
                        if (candidates.size < 12) {
                            addFiltered(rubricDao.searchRubrics(tok, limit = 80))
                        }
                    }
                }
            }

            // 3. Symptom-based plain-language synonym mapping via FTS4 (fallback to LIKE)
            val expandedSynonyms = mutableListOf<String>()
            for ((symptomKey, synonyms) in symptomSynonyms) {
                if (cleanedQuery.contains(symptomKey) || tokens.any { it == symptomKey }) {
                    expandedSynonyms.addAll(synonyms)
                }
            }
            if (expandedSynonyms.isNotEmpty() && candidates.size < 25) {
                val cleanSyns = expandedSynonyms.distinct().take(4)
                addFiltered(queryFtsRubrics(cleanSyns.take(2), limit = 60, sourceFilter = sourceFilter))
                for (syn in cleanSyns) {
                    addFiltered(queryFtsRubrics(listOf(syn), limit = 40, sourceFilter = sourceFilter))
                }
            }

            // 4. Typo tolerance ONLY when FTS + synonyms still found very few matches
            if (candidates.size < 6) {
                for (tok in tokens) {
                    if (tok.length >= 4) {
                        val prefix = tok.take(4)
                        addFiltered(rubricDao.searchRubricsByPattern("%$prefix%", limit = 40))
                        if (tok.length >= 6) {
                            val prefix5 = tok.take(5)
                            addFiltered(rubricDao.searchRubricsByPattern("%$prefix5%", limit = 40))
                        }
                    }
                }
            }

            if (candidates.isEmpty()) return@withContext emptyList()

            // 5. Score and rank all candidates across the repertory:
            // Priority 1: Exact phrase matches rank first (score >= 1,000,000)
            // Priority 2: Lower priority related word matches rank below (score < 100,000)
            val scored = candidates.values.map { candidate ->
                val fullPath = "${candidate.chapter} - ${candidate.rubricText}".lowercase()
                val fullClean = fullPath.replace("[-:,;./>]".toRegex(), " ").replace("\\s+".toRegex(), " ").trim()
                val rubricClean = candidate.rubricText.lowercase().replace("[-:,;./>]".toRegex(), " ").replace("\\s+".toRegex(), " ").trim()
                val chapterClean = candidate.chapter.lowercase().trim()
                val targetWords = fullClean.split(" ")

                // Check for Exact Phrase Match (Highest priority):
                // Clinician's typed text matches as a complete, exact phrase
                val isExactPhrase = fullClean == cleanedQuery ||
                        rubricClean == cleanedQuery ||
                        fullClean.startsWith(cleanedQuery) ||
                        rubricClean.startsWith(cleanedQuery) ||
                        fullClean.contains(cleanedQuery) ||
                        rubricClean.contains(cleanedQuery) ||
                        candidate.rubricText.contains(q, ignoreCase = true) ||
                        fullPath.contains(q, ignoreCase = true)

                var score = 0

                if (isExactPhrase) {
                    // Highest priority tier base: 1,000,000 (strictly ranks above all word-level matches)
                    score = 1_000_000
                    if (fullClean == cleanedQuery) {
                        score += 500_000
                    } else if (rubricClean == cleanedQuery) {
                        score += 450_000
                    } else if (rubricClean.startsWith(cleanedQuery)) {
                        score += 350_000 - candidate.rubricText.length
                    } else if (fullClean.startsWith(cleanedQuery)) {
                        score += 300_000 - candidate.rubricText.length
                    } else if (rubricClean.contains(cleanedQuery)) {
                        score += 200_000 - candidate.rubricText.length
                    } else {
                        score += 100_000 - candidate.rubricText.length
                    }
                }

                // Lower priority: Related word matches evaluation
                var wordScore = 0
                var exactMatches = 0
                var substrMatches = 0
                var typoMatches = 0

                for (qTok in tokens) {
                    when {
                        targetWords.contains(qTok) -> exactMatches++
                        targetWords.any { it.contains(qTok) || qTok.contains(it) } -> substrMatches++
                        targetWords.any { tw ->
                            val maxLen = maxOf(qTok.length, tw.length)
                            if (maxLen >= 7) damerauLevenshtein(qTok, tw) <= 2
                            else if (maxLen >= 4) damerauLevenshtein(qTok, tw) <= 1
                            else false
                        } -> typoMatches++
                    }
                }

                val totalQueryTokens = tokens.size
                if (exactMatches == totalQueryTokens) {
                    wordScore += 30000 + (totalQueryTokens * 1500) - (candidate.rubricText.length / 4)
                    // Check word order preservation bonus
                    var lastIndex = -1
                    var inOrder = true
                    for (tok in tokens) {
                        val idx = fullClean.indexOf(tok)
                        if (idx == -1 || idx < lastIndex) { inOrder = false; break }
                        lastIndex = idx
                    }
                    if (inOrder) wordScore += 8000
                } else if (exactMatches + substrMatches == totalQueryTokens) {
                    wordScore += 20000 + (exactMatches * 1000) - (candidate.rubricText.length / 4)
                } else if (exactMatches + substrMatches + typoMatches == totalQueryTokens) {
                    wordScore += 15000 + (exactMatches * 1000 + typoMatches * 500) - (candidate.rubricText.length / 4)
                } else {
                    wordScore += (exactMatches * 2000 + substrMatches * 1000 + typoMatches * 600) - (candidate.rubricText.length / 6)
                }

                // Chapter match bonus
                if (tokens.isNotEmpty() && chapterClean.contains(tokens[0])) {
                    wordScore += 4000
                }

                // Symptom synonym bonus
                if (expandedSynonyms.isNotEmpty()) {
                    var synMatchCount = 0
                    for (syn in expandedSynonyms) {
                        if (targetWords.contains(syn) || targetWords.any { it.contains(syn) }) {
                            synMatchCount++
                        }
                    }
                    if (synMatchCount > 0) {
                        wordScore += 12000 + (synMatchCount * 2000)
                    }
                }

                // Cap wordScore to 99,999 so it cannot reach Tier 1 base of 1,000,000
                val cappedWordScore = wordScore.coerceIn(0, 99_999)

                val finalScore = if (isExactPhrase) {
                    // For exact phrase matches, word bonuses act as fine-grained tie breakers within Tier 1
                    score + (cappedWordScore / 10)
                } else {
                    // Lower priority: word-level matches only
                    cappedWordScore
                }

                Pair(candidate, finalScore)
            }

            scored.filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
                .take(60)
        }
    }

    private suspend fun queryFtsRubrics(tokens: List<String>, limit: Int, sourceFilter: String? = null): List<RubricEntity> {
        val baseExpr = buildFtsMatchExpression(tokens) ?: return emptyList()
        val ftsExpr = if (sourceFilter != null) "$baseExpr source:$sourceFilter" else baseExpr
        return try {
            if (sourceFilter != null) {
                val sql = """
                    SELECT r.* FROM kent_rubrics r
                    JOIN kent_rubrics_fts f ON r.id = f.docid
                    WHERE kent_rubrics_fts MATCH ?
                    AND +r.source = ? COLLATE NOCASE
                    ORDER BY LENGTH(r.rubricText) ASC
                    LIMIT ?
                """.trimIndent()
                rubricDao.searchRubricsFtsRaw(SimpleSQLiteQuery(sql, arrayOf(ftsExpr, sourceFilter, limit)))
            } else {
                val sql = """
                    SELECT r.* FROM kent_rubrics r
                    JOIN kent_rubrics_fts f ON r.id = f.docid
                    WHERE kent_rubrics_fts MATCH ?
                    ORDER BY LENGTH(r.rubricText) ASC
                    LIMIT ?
                """.trimIndent()
                rubricDao.searchRubricsFtsRaw(SimpleSQLiteQuery(sql, arrayOf(ftsExpr, limit)))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun queryFtsRubricsInChapters(
        chapters: List<String>,
        tokens: List<String>,
        limit: Int,
        sourceFilter: String? = null
    ): List<RubricEntity> {
        val baseExpr = buildFtsMatchExpression(tokens) ?: return emptyList()
        if (chapters.isEmpty()) return emptyList()
        val ftsExpr = if (sourceFilter != null) "$baseExpr source:$sourceFilter" else baseExpr
        return try {
            val placeholders = chapters.joinToString(",") { "?" }
            val sql = if (sourceFilter != null) {
                """
                    SELECT r.* FROM kent_rubrics r
                    JOIN kent_rubrics_fts f ON r.id = f.docid
                    WHERE kent_rubrics_fts MATCH ?
                    AND +r.source = ? COLLATE NOCASE
                    AND +r.chapter IN ($placeholders)
                    ORDER BY LENGTH(r.rubricText) ASC
                    LIMIT ?
                """.trimIndent()
            } else {
                """
                    SELECT r.* FROM kent_rubrics r
                    JOIN kent_rubrics_fts f ON r.id = f.docid
                    WHERE kent_rubrics_fts MATCH ?
                    AND +r.chapter IN ($placeholders)
                    ORDER BY LENGTH(r.rubricText) ASC
                    LIMIT ?
                """.trimIndent()
            }
            val args = ArrayList<Any>(chapters.size + 3).apply {
                add(ftsExpr)
                if (sourceFilter != null) add(sourceFilter)
                addAll(chapters)
                add(limit)
            }
            rubricDao.searchRubricsFtsRaw(SimpleSQLiteQuery(sql, args.toTypedArray()))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun buildFtsMatchExpression(tokens: List<String>): String? {
        val reserved = setOf("and", "or", "not", "near")
        val safe = tokens
            .map { it.replace("[^a-zA-Z0-9]".toRegex(), "").trim() }
            .filter { it.length >= 2 && it.lowercase() !in reserved }
            .distinct()
            .take(6)
        if (safe.isEmpty()) return null
        return safe.joinToString(" ") { "$it*" }
    }

    private fun damerauLevenshtein(s1: String, s2: String): Int {
        val len1 = s1.length
        val len2 = s2.length
        if (len1 == 0) return len2
        if (len2 == 0) return len1
        if (s1 == s2) return 0
        val dp = Array(len1 + 1) { IntArray(len2 + 1) }
        for (i in 0..len1) dp[i][0] = i
        for (j in 0..len2) dp[0][j] = j
        for (i in 1..len1) {
            for (j in 1..len2) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,       // deletion
                    dp[i][j - 1] + 1,       // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
                if (i > 1 && j > 1 && s1[i - 1] == s2[j - 2] && s1[i - 2] == s2[j - 1]) {
                    dp[i][j] = minOf(dp[i][j], dp[i - 2][j - 2] + cost) // transposition
                }
            }
        }
        return dp[len1][len2]
    }

    private val symptomSynonyms: Map<String, List<String>> = mapOf(
        "headache" to listOf("head", "pain"),
        "headaches" to listOf("head", "pain"),
        "sore throat" to listOf("throat", "pain"),
        "throat ache" to listOf("throat", "pain"),
        "earache" to listOf("ear", "pain"),
        "toothache" to listOf("teeth", "pain"),
        "stomach ache" to listOf("stomach", "pain"),
        "stomachache" to listOf("stomach", "pain"),
        "belly ache" to listOf("abdomen", "pain"),
        "abdominal pain" to listOf("abdomen", "pain"),
        "loose motion" to listOf("diarrhea", "stool"),
        "loose motions" to listOf("diarrhea", "stool"),
        "loose stools" to listOf("diarrhea", "stool"),
        "diarrhea" to listOf("diarrhea", "stool"),
        "diarrhoea" to listOf("diarrhea", "stool"),
        "constipation" to listOf("rectum", "constipation"),
        "sleeplessness" to listOf("sleep", "sleeplessness"),
        "insomnia" to listOf("sleep", "sleeplessness"),
        "cold sores" to listOf("herpes", "eruptions"),
        "fever blister" to listOf("herpes", "eruptions"),
        "hives" to listOf("urticaria", "eruptions"),
        "nettle rash" to listOf("urticaria", "eruptions"),
        "ringworm" to listOf("ringworm", "eruptions"),
        "tinea" to listOf("ringworm", "eruptions"),
        "itching" to listOf("itching", "skin"),
        "itchy" to listOf("itching", "skin"),
        "dizziness" to listOf("vertigo"),
        "giddiness" to listOf("vertigo"),
        "vomiting" to listOf("stomach", "vomiting"),
        "throwing up" to listOf("stomach", "vomiting"),
        "nausea" to listOf("stomach", "nausea"),
        "piles" to listOf("rectum", "hemorrhoids"),
        "hemorrhoids" to listOf("rectum", "hemorrhoids"),
        "haemorrhoids" to listOf("rectum", "hemorrhoids"),
        "hair fall" to listOf("head", "hair", "falling"),
        "hair loss" to listOf("head", "hair", "falling"),
        "baldness" to listOf("head", "hair", "falling"),
        "alopecia" to listOf("head", "hair", "falling"),
        "sweating" to listOf("perspiration"),
        "sweat" to listOf("perspiration"),
        "night sweats" to listOf("perspiration", "night"),
        "panic" to listOf("anxiety", "fear"),
        "anxiety" to listOf("anxiety", "fear"),
        "sadness" to listOf("sadness", "melancholy"),
        "depression" to listOf("sadness", "melancholy"),
        "weakness" to listOf("weakness", "prostration"),
        "fatigue" to listOf("weakness", "prostration"),
        "exhaustion" to listOf("weakness", "prostration"),
        "tiredness" to listOf("weakness", "prostration"),
        "joint pain" to listOf("extremities", "pain"),
        "arthritis" to listOf("extremities", "pain"),
        "pimples" to listOf("face", "eruptions", "pimples"),
        "acne" to listOf("face", "eruptions", "pimples"),
        "boils" to listOf("skin", "eruptions", "boils"),
        "warts" to listOf("skin", "warts"),
        "corns" to listOf("skin", "corns"),
        "runny nose" to listOf("nose", "coryza"),
        "coryza" to listOf("nose", "coryza"),
        "chills" to listOf("chill"),
        "acidity" to listOf("stomach", "heartburn", "eructations"),
        "heartburn" to listOf("stomach", "heartburn"),
        "gas" to listOf("abdomen", "flatulence"),
        "bloating" to listOf("abdomen", "flatulence"),
        "fever" to listOf("fever", "chill", "heat"),
        "high temperature" to listOf("fever", "heat"),
        "pyrexia" to listOf("fever", "heat"),
        "cough" to listOf("cough", "chest"),
        "coughing" to listOf("cough", "chest"),
        "dry cough" to listOf("cough", "dry"),
        "breathlessness" to listOf("respiration", "difficult", "asthmatic"),
        "shortness of breath" to listOf("respiration", "difficult"),
        "asthma" to listOf("respiration", "asthmatic"),
        "back pain" to listOf("back", "pain"),
        "backache" to listOf("back", "pain"),
        "lumbago" to listOf("back", "pain"),
        "sciatica" to listOf("extremities", "pain"),
        "neck pain" to listOf("neck", "pain"),
        "restlessness" to listOf("mind", "restlessness"),
        "anger" to listOf("mind", "anger", "irritability"),
        "irritability" to listOf("mind", "irritability"),
        "temper" to listOf("mind", "anger"),
        "fear" to listOf("mind", "fear"),
        "scared" to listOf("mind", "fear"),
        "fright" to listOf("mind", "fear"),
        "grief" to listOf("mind", "grief", "sadness"),
        "sorrow" to listOf("mind", "grief"),
        "eczema" to listOf("skin", "eruptions"),
        "dermatitis" to listOf("skin", "eruptions"),
        "psoriasis" to listOf("skin", "eruptions"),
        "bleeding" to listOf("generalities", "hemorrhage"),
        "hemorrhage" to listOf("generalities", "hemorrhage"),
        "numbness" to listOf("extremities", "numbness"),
        "trembling" to listOf("generalities", "trembling"),
        "shivering" to listOf("chill", "shivering"),
        "vertigo" to listOf("vertigo")
    )

    suspend fun getRemedyFullName(abbreviation: String): String {
        val entity = withContext(Dispatchers.IO) {
            remedyDao.getRemedyByAbbreviation(abbreviation)
        }
        return entity?.fullName ?: abbreviation.uppercase()
    }

    suspend fun getAllChapters(): List<String> = withContext(Dispatchers.IO) {
        rubricDao.getAllChapters()
    }

    suspend fun getRubricsByChapter(chapter: String, limit: Int = 100, offset: Int = 0, repertoryType: String = REPERTORY_ALL_BOOKS): List<RubricEntity> = withContext(Dispatchers.IO) {
        val src = sourceForRepertoryType(repertoryType)
        if (src != null) {
            rubricDao.getRubricsByChapterAndSource(chapter, src, limit, offset)
        } else {
            rubricDao.getRubricsByChapter(chapter, limit, offset)
        }
    }

    suspend fun getRubricsInChaptersPaged(
        chapters: List<String>,
        query: String,
        limit: Int = 100,
        offset: Int = 0,
        repertoryType: String = REPERTORY_ALL_BOOKS
    ): Pair<List<RubricEntity>, Int> = withContext(Dispatchers.IO) {
        if (chapters.isEmpty()) return@withContext Pair(emptyList(), 0)
        val q = query.trim()
        val src = sourceForRepertoryType(repertoryType)
        if (src != null) {
            if (q.isBlank()) {
                val total = rubricDao.getRubricCountInChaptersAndSource(chapters, src)
                val list = rubricDao.getRubricsByChaptersAndSource(chapters, src, limit, offset)
                Pair(list, total)
            } else {
                val total = rubricDao.getSearchRubricCountInChaptersAndSource(chapters, src, q)
                val list = rubricDao.searchRubricsInChaptersAndSource(chapters, src, q, limit, offset)
                Pair(list, total)
            }
        } else {
            if (q.isBlank()) {
                val total = rubricDao.getRubricCountInChapters(chapters)
                val list = rubricDao.getRubricsByChapters(chapters, limit, offset)
                Pair(list, total)
            } else {
                val total = rubricDao.getSearchRubricCountInChapters(chapters, q)
                val list = rubricDao.searchRubricsInChapters(chapters, q, limit, offset)
                Pair(list, total)
            }
        }
    }

    suspend fun searchRubricsInChapter(chapter: String, query: String, limit: Int = 100): List<RubricEntity> = withContext(Dispatchers.IO) {
        if (query.isBlank()) {
            rubricDao.getRubricsByChapter(chapter, limit, 0)
        } else {
            searchRubricsInChapters(listOf(chapter), query, limit)
        }
    }

    suspend fun searchRubricsInChapters(
        chapters: List<String>,
        query: String,
        limit: Int = 180,
        repertoryType: String = REPERTORY_ALL_BOOKS
    ): List<RubricEntity> = withContext(Dispatchers.IO) {
        if (chapters.isEmpty()) return@withContext emptyList()
        val src = sourceForRepertoryType(repertoryType)
        val effectiveChapters = if (repertoryType == REPERTORY_ORIGINAL_KENT) {
            chapters.filter { ORIGINAL_KENT_CHAPTERS.contains(it.uppercase().trim()) }
        } else {
            chapters
        }
        if (effectiveChapters.isEmpty()) return@withContext emptyList()
        if (query.isBlank()) {
            return@withContext if (src != null) {
                rubricDao.getRubricsByChaptersAndSource(effectiveChapters, src, limit, 0)
            } else {
                rubricDao.getRubricsByChapters(effectiveChapters, limit, 0)
            }
        }

        val q = query.trim()
        val cleanedQuery = q.lowercase()
            .replace("->", " ")
            .replace("[-:,;./]".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
        val tokens = cleanedQuery.split(" ").filter { it.length >= 2 }
        if (tokens.isEmpty()) {
            return@withContext if (src != null) {
                rubricDao.getRubricsByChaptersAndSource(effectiveChapters, src, limit, 0)
            } else {
                rubricDao.getRubricsByChapters(effectiveChapters, limit, 0)
            }
        }

        val candidates = LinkedHashMap<Long, RubricEntity>()

        // 0. Instant FTS4 lookup scoped to selected chapters & source
        queryFtsRubricsInChapters(effectiveChapters, tokens, limit = limit, sourceFilter = src).forEach { candidates[it.id] = it }

        if (candidates.size < 12) {
            // 1. Fetch exact phrase candidates from chapters & source
            if (src != null) {
                rubricDao.searchRubricsInChaptersAndSource(effectiveChapters, src, q, limit, 0).forEach { candidates[it.id] = it }
                if (cleanedQuery != q.lowercase()) {
                    rubricDao.searchRubricsInChaptersAndSource(effectiveChapters, src, cleanedQuery, limit, 0).forEach { candidates[it.id] = it }
                }
            } else {
                rubricDao.searchRubricsInChapters(effectiveChapters, q, limit).forEach { candidates[it.id] = it }
                if (cleanedQuery != q.lowercase()) {
                    rubricDao.searchRubricsInChapters(effectiveChapters, cleanedQuery, limit).forEach { candidates[it.id] = it }
                }
            }

            // 2. Fetch multi-token candidates from chapters & source
            if (tokens.size >= 3) {
                val triple = if (src != null) {
                    rubricDao.searchRubricsTripleInChaptersAndSource(effectiveChapters, src, tokens[0], tokens[1], tokens[2], limit = 80)
                } else {
                    rubricDao.searchRubricsTripleInChapters(effectiveChapters, tokens[0], tokens[1], tokens[2], limit = 80)
                }
                triple.forEach { candidates[it.id] = it }
            }
            if (tokens.size >= 2) {
                val multi1 = if (src != null) {
                    rubricDao.searchRubricsMultiInChaptersAndSource(effectiveChapters, src, tokens[0], tokens[1], limit = 80)
                } else {
                    rubricDao.searchRubricsMultiInChapters(effectiveChapters, tokens[0], tokens[1], limit = 80)
                }
                multi1.forEach { candidates[it.id] = it }
                if (tokens.size >= 3) {
                    val multi2 = if (src != null) {
                        rubricDao.searchRubricsMultiInChaptersAndSource(effectiveChapters, src, tokens[0], tokens[2], limit = 60)
                    } else {
                        rubricDao.searchRubricsMultiInChapters(effectiveChapters, tokens[0], tokens[2], limit = 60)
                    }
                    multi2.forEach { candidates[it.id] = it }
                }
            }

            // 3. Individual words + synonyms via FTS4 first
            for (tok in tokens.take(4)) {
                if (tok.length >= 3) {
                    queryFtsRubricsInChapters(effectiveChapters, listOf(tok), limit = 60, sourceFilter = src).forEach { candidates[it.id] = it }
                    if (candidates.size < 12) {
                        if (src != null) {
                            rubricDao.searchRubricsInChaptersAndSource(effectiveChapters, src, tok, limit = 60, offset = 0).forEach { candidates[it.id] = it }
                        } else {
                            rubricDao.searchRubricsInChapters(effectiveChapters, tok, limit = 60).forEach { candidates[it.id] = it }
                        }
                    }
                }
                val syns = symptomSynonyms[tok]
                if (syns != null) {
                    for (syn in syns) {
                        if (syn.length >= 3 && !tokens.contains(syn)) {
                            queryFtsRubricsInChapters(effectiveChapters, listOf(syn), limit = 40, sourceFilter = src).forEach { candidates[it.id] = it }
                        }
                    }
                }
            }
        }

        if (candidates.isEmpty()) return@withContext emptyList()

        // 4. Prioritize: Exact phrase matches (Highest Priority) first, then related word matches
        val exactMatches = mutableListOf<Pair<RubricEntity, Int>>()
        val wordMatches = mutableListOf<Pair<RubricEntity, Int>>()

        for (cand in candidates.values) {
            val rubricClean = cand.rubricText.lowercase()
                .replace("[-:,;./>]".toRegex(), " ")
                .replace("\\s+".toRegex(), " ")
                .trim()
            val rawContains = cand.rubricText.contains(q, ignoreCase = true)
            val cleanContains = rubricClean.contains(cleanedQuery)

            if (rawContains || cleanContains) {
                // Tier 1: Exact phrase match
                var score = 1_000_000
                if (cand.rubricText.equals(q, ignoreCase = true) || rubricClean == cleanedQuery) {
                    score += 500_000
                } else if (cand.rubricText.startsWith(q, ignoreCase = true) || rubricClean.startsWith(cleanedQuery)) {
                    score += 250_000 - cand.rubricText.length
                } else {
                    score += 100_000 - cand.rubricText.length
                }
                exactMatches.add(Pair(cand, score))
            } else {
                // Tier 2: Word-level match
                var matchedTokens = 0
                val targetWords = rubricClean.split(" ")
                for (tok in tokens) {
                    if (tok == "gas") {
                        // Prevent matching substring inside "hypogastrium" or "epigastrium"
                        if (targetWords.contains("gas") || targetWords.contains("flatulence") || targetWords.contains("flatus")) {
                            matchedTokens += 2
                        }
                    } else if (targetWords.contains(tok)) {
                        matchedTokens += 2
                    } else if (targetWords.any { it.contains(tok) || tok.contains(it) }) {
                        matchedTokens += 1
                    }
                }
                if (matchedTokens > 0) {
                    var score = (matchedTokens * 1000) - (cand.rubricText.length / 4)
                    if (cand.rubricText.startsWith(tokens[0], ignoreCase = true) || rubricClean.startsWith(tokens[0])) {
                        score += 50_000 // Boost primary sensation match (pain, fear, desires, etc.)
                    }
                    wordMatches.add(Pair(cand, score))
                }
            }
        }

        val sortedExact = exactMatches.sortedByDescending { it.second }.map { it.first }
        val sortedWord = wordMatches.sortedByDescending { it.second }.map { it.first }

        (sortedExact + sortedWord).take(limit)
    }

    suspend fun getRubricById(id: Long): RubricEntity? = withContext(Dispatchers.IO) {
        rubricDao.getRubricById(id)
    }

    @Volatile
    private var remedyNameCache: Map<String, String>? = null

    private suspend fun getRemedyMap(): Map<String, String> {
        remedyNameCache?.let { return it }
        return withContext(Dispatchers.IO) {
            val list = remedyDao.getAllRemediesSync()
            val map = list.associate { it.abbreviation.lowercase().trim() to it.fullName }
            remedyNameCache = map
            map
        }
    }

    suspend fun computeRepertorization(
        selectedRubrics: List<SelectedRubric>,
        sortByCoverage: Boolean = false
    ): List<RepertorizationScore> {
        if (selectedRubrics.isEmpty()) return emptyList()

        val remedyMap = getRemedyMap()

        return withContext(Dispatchers.Default) {
            val eliminatingRubrics = selectedRubrics.filter { it.isEliminating }
            val allowedByElimination: Set<String>? = if (eliminatingRubrics.isEmpty()) {
                null
            } else {
                eliminatingRubrics
                    .map { rub ->
                        rub.remedies.entries
                            .filter { it.value > 0 }
                            .map { it.key.lowercase().trim() }
                            .toSet()
                    }
                    .reduceOrNull { acc, set -> acc.intersect(set) }
                    ?: emptySet()
            }

            // remedyAbbr -> mutable accumulator (weighted score, coverage, breakdown)
            val scoreMap = mutableMapOf<String, Int>()
            val coverageMap = mutableMapOf<String, Int>()
            val breakdownMap = mutableMapOf<String, MutableMap<Long, Int>>()

            for (rubric in selectedRubrics) {
                val rubricWeight = rubric.weight
                for ((abbr, grade) in rubric.remedies) {
                    val normalizedAbbr = abbr.lowercase().trim()
                    if (grade > 0 && (allowedByElimination == null || normalizedAbbr in allowedByElimination)) {
                        scoreMap[normalizedAbbr] = (scoreMap[normalizedAbbr] ?: 0) + (grade * rubricWeight)
                        coverageMap[normalizedAbbr] = (coverageMap[normalizedAbbr] ?: 0) + 1
                        val map = breakdownMap.getOrPut(normalizedAbbr) { mutableMapOf() }
                        map[rubric.id] = grade
                    }
                }
            }

            // Map and resolve full names from cache instantaneously
            val comparator = if (sortByCoverage) {
                compareByDescending<RepertorizationScore> { it.coverage }
                    .thenByDescending { it.score }
            } else {
                compareByDescending<RepertorizationScore> { it.score }
                    .thenByDescending { it.coverage }
            }

            scoreMap.map { (abbr, score) ->
                val coverage = coverageMap[abbr] ?: 0
                val breakdown = breakdownMap[abbr] ?: emptyMap()
                val resolvedName = remedyMap[abbr] ?: abbr.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString()
                }
                RepertorizationScore(
                    abbreviation = abbr,
                    fullName = resolvedName,
                    score = score,
                    coverage = coverage,
                    gradeBreakdown = breakdown
                )
            }.sortedWith(comparator)
        }
    }

    companion object {
        const val REPERTORY_ORIGINAL_KENT = "ORIGINAL_KENT"
        const val REPERTORY_EXTENDED_KENT = "EXTENDED_KENT"
        const val REPERTORY_BOERICKE = "BOERICKE_CLINICAL"
        const val REPERTORY_BOGER = "BOGER_BBCR"
        const val REPERTORY_ROBERTS = "ROBERTS_SENSATIONS"
        const val REPERTORY_NASH = "NASH_REGIONAL"
        const val REPERTORY_ALL_BOOKS = "ALL_REPERTORIES"

        const val ORIGINAL_KENT_RUBRIC_COUNT = 73322
        const val EXTENDED_KENT_RUBRIC_COUNT = 74667

        data class RepertoryOption(
            val key: String,
            val shortLabel: String,
            val title: String,
            val subtitle: String
        )

        val ALL_REPERTORY_OPTIONS = listOf(
            RepertoryOption(REPERTORY_ORIGINAL_KENT, "Original Kent", "Original Kent Repertory (1897)", "37 classical Kent chapters · 73,322 rubrics · 652 remedies"),
            RepertoryOption(REPERTORY_EXTENDED_KENT, "Kent Extended", "Kent Extended Repertory", "40 chapters incl. Clinical, Blood & Heart · 74,667 rubrics"),
            RepertoryOption(REPERTORY_BOERICKE, "Boericke", "Boericke's Clinical Repertory", "Pocket Manual clinical & disease headings · 585 remedies"),
            RepertoryOption(REPERTORY_BOGER, "Boger BBCR", "Boger Boenninghausen (BBCR)", "True 4-grade (1–4) modalities & generals · 492 remedies"),
            RepertoryOption(REPERTORY_ROBERTS, "Roberts", "Roberts' Sensations As If", "44,063 subjective 'as if' sensations · 554 remedies"),
            RepertoryOption(REPERTORY_NASH, "Nash", "Nash's Regional Leaders", "Concise region-wise keynote comparisons · 146 remedies")
        )

        fun sourceForRepertoryType(repertoryType: String): String? = when (repertoryType) {
            REPERTORY_ORIGINAL_KENT, REPERTORY_EXTENDED_KENT -> "Kent"
            REPERTORY_BOERICKE -> "Boericke"
            REPERTORY_BOGER -> "Boger"
            REPERTORY_ROBERTS -> "Roberts"
            REPERTORY_NASH -> "Nash"
            else -> null
        }

        fun repertoryDisplayTitle(repertoryType: String): String =
            ALL_REPERTORY_OPTIONS.firstOrNull { it.key == repertoryType }?.title
                ?: "Homoeopathic Repertory"

        val ORIGINAL_KENT_CHAPTERS: List<String> = listOf(
            "MIND", "VERTIGO", "HEAD", "EYE", "VISION", "EAR", "HEARING", "NOSE",
            "FACE", "MOUTH", "TEETH", "THROAT", "EXTERNAL THROAT", "STOMACH",
            "ABDOMEN", "RECTUM", "STOOL", "BLADDER", "KIDNEYS", "PROSTATE GLAND",
            "URETHRA", "URINE", "GENITALIA MALE", "GENITALIA FEMALE",
            "LARYNX AND TRACHEA", "RESPIRATION", "COUGH", "EXPECTORATION",
            "CHEST", "BACK", "EXTREMITIES", "SLEEP", "CHILL", "FEVER",
            "PERSPIRATION", "SKIN", "GENERALITIES"
        )

        fun parseSelectedRubrics(jsonString: String): List<SelectedRubric> {
            if (jsonString.isBlank() || jsonString == "[]") return emptyList()
            return try {
                val array = org.json.JSONArray(jsonString)
                val list = mutableListOf<SelectedRubric>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val id = obj.optLong("id", 0L)
                    val chapter = obj.optString("chapter", "")
                    val text = obj.optString("rubricText", "")
                    val remediesObj = obj.optJSONObject("remedies")
                    val remediesMap = mutableMapOf<String, Int>()
                    if (remediesObj != null) {
                        val keys = remediesObj.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            remediesMap[key] = remediesObj.getInt(key)
                        }
                    }
                    val evalGrade = obj.optString("evalGrade", "+").ifBlank { "+" }
                    val symptomType = obj.optString("symptomType", "Physical General").ifBlank { "Physical General" }
                    val isEliminating = obj.optBoolean("isEliminating", false)
                    list.add(
                        SelectedRubric(
                            id = id,
                            chapter = chapter,
                            rubricText = text,
                            remedies = remediesMap,
                            evaluationGrade = evalGrade,
                            symptomType = symptomType,
                            isEliminating = isEliminating
                        )
                    )
                }
                list
            } catch (e: Exception) {
                emptyList()
            }
        }

        fun serializeSelectedRubrics(list: List<SelectedRubric>): String {
            val array = org.json.JSONArray()
            for (item in list) {
                val obj = JSONObject()
                obj.put("id", item.id)
                obj.put("chapter", item.chapter)
                obj.put("rubricText", item.rubricText)
                val remediesObj = JSONObject()
                for ((k, v) in item.remedies) {
                    remediesObj.put(k, v)
                }
                obj.put("remedies", remediesObj)
                obj.put("evalGrade", item.evaluationGrade)
                obj.put("symptomType", item.symptomType)
                obj.put("isEliminating", item.isEliminating)
                array.put(obj)
            }
            return array.toString()
        }

        fun parseRubricRemedies(remediesJson: String): Map<String, Int> {
            if (remediesJson.isBlank() || remediesJson == "{}") return emptyMap()
            return try {
                val obj = JSONObject(remediesJson)
                val map = mutableMapOf<String, Int>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = obj.getInt(key)
                }
                map
            } catch (e: Exception) {
                emptyMap()
            }
        }
    }
}
