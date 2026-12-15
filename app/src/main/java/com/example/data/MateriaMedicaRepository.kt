package com.example.data

import com.example.ui.screens.materiamedica.MateriaMedicaHighlightUtils
import kotlinx.coroutines.flow.Flow

class MateriaMedicaRepository(
    private val materiaMedicaDao: MateriaMedicaDao,
    private val remedyDao: RemedyDao
) {
    companion object {
        const val BOOK_ALL = "ALL"
        const val BOOK_ROOTCHART = "RootChart"
        const val BOOK_BOERICKE = "Boericke"
        const val BOOK_ALLEN = "Allen"
        const val BOOK_CLARKE = "Clarke"
        const val BOOK_BOGER = "Boger"
        const val BOOK_KENT = "Kent"

        val ALL_BOOKS = listOf(BOOK_BOERICKE, BOOK_ALLEN, BOOK_CLARKE, BOOK_BOGER, BOOK_KENT)

        fun bookDisplayTitle(bookSource: String): String = when (bookSource.trim().lowercase()) {
            "rootchart" -> "RootChart Visual Materia Medica"
            "allen" -> "H.C. Allen's Keynotes & Characteristics (1916, Public Domain)"
            "clarke" -> "John Henry Clarke's Dictionary of Practical Materia Medica (1900, Public Domain)"
            "boger" -> "C.M. Boger's Synoptic Key of the Materia Medica (Public Domain)"
            "kent" -> "J.T. Kent's Lectures on Homoeopathic Materia Medica (1905, Public Domain)"
            else -> "Boericke's Pocket Manual of Homoeopathic Materia Medica (1906, Public Domain)"
        }
    }

    fun getSectionsForRemedy(abbrev: String): Flow<List<MateriaMedicaEntity>> {
        return materiaMedicaDao.getSectionsForRemedy(abbrev)
    }

    suspend fun getSectionsForRemedySync(abbrev: String, bookSource: String? = null): List<MateriaMedicaEntity> {
        val direct = if (bookSource.isNullOrBlank() || bookSource == BOOK_ALL) {
            materiaMedicaDao.getSectionsForRemedySync(abbrev)
        } else {
            materiaMedicaDao.getSectionsForRemedyByBookSync(abbrev, bookSource)
        }
        if (direct.isNotEmpty()) return direct

        // Try searching by remedy full name from remedyDao
        val remedy = remedyDao.getRemedyByAbbreviation(abbrev)
        if (remedy != null) {
            val byName = materiaMedicaDao.getSectionsForRemedyByName(remedy.fullName)
            if (byName.isNotEmpty()) {
                return if (bookSource.isNullOrBlank() || bookSource == BOOK_ALL) byName
                else byName.filter { it.bookSource.equals(bookSource, ignoreCase = true) }
            }
        }
        return emptyList()
    }

    suspend fun getAvailableBooksForRemedy(abbrev: String): List<String> {
        val found = materiaMedicaDao.getAvailableBooksForRemedy(abbrev).toSet()
        return ALL_BOOKS.filter { book -> found.any { it.equals(book, ignoreCase = true) } }
    }

    fun getAllRemediesSummary(bookSource: String = BOOK_ALL): Flow<List<MateriaMedicaRemedySummary>> {
        return if (bookSource == BOOK_ALL) {
            materiaMedicaDao.getAllRemediesSummary()
        } else {
            materiaMedicaDao.getRemediesSummaryByBook(bookSource)
        }
    }

    suspend fun searchRemedies(query: String): List<MateriaMedicaRemedySummary> {
        return materiaMedicaDao.searchRemediesSummary(query.trim())
    }

    suspend fun searchSymptomText(query: String, bookSource: String = BOOK_ALL): List<MateriaMedicaEntity> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()

        val cleanedExact = trimmed.lowercase()
            .replace("[-:,;./()'\"]+".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
        val meaningfulTokens = MateriaMedicaHighlightUtils.extractMeaningfulTokens(trimmed)
        val meaningPhrases = MateriaMedicaHighlightUtils.findMeaningPhrasesForQuery(trimmed)
            .filter { it.length >= 4 }

        val candidatePool = LinkedHashMap<Long, MateriaMedicaEntity>()
        suspend fun queryPhrase(phrase: String, limit: Int) {
            val hits = if (bookSource == BOOK_ALL) {
                materiaMedicaDao.searchSymptomText(phrase, limit)
            } else {
                materiaMedicaDao.searchSymptomTextInBook(bookSource, phrase, limit)
            }
            hits.forEach { candidatePool[it.id] = it }
        }

        // 1. Exact phrase SQL query FIRST (captures S/P/L remedies without alphabetical truncation)
        if (trimmed.length >= 3) {
            queryPhrase(trimmed, limit = 140)
        }
        if (cleanedExact.length >= 3 && cleanedExact != trimmed.lowercase()) {
            queryPhrase(cleanedExact, limit = 120)
        }

        // 2. Same-meaning clinical synonym phrases
        for (synPhrase in meaningPhrases.take(5)) {
            queryPhrase(synPhrase, limit = 60)
        }

        // 3. Meaningful tokens AND query (ignoring stop words like "of", "in", "a", "the")
        val tokenHits = if (bookSource == BOOK_ALL) {
            when {
                meaningfulTokens.size >= 3 ->
                    materiaMedicaDao.searchSymptomTextThree(meaningfulTokens[0], meaningfulTokens[1], meaningfulTokens[2], limit = 160)
                meaningfulTokens.size == 2 ->
                    materiaMedicaDao.searchSymptomTextTwo(meaningfulTokens[0], meaningfulTokens[1], limit = 160)
                meaningfulTokens.size == 1 ->
                    materiaMedicaDao.searchSymptomText(meaningfulTokens[0], limit = 140)
                else ->
                    materiaMedicaDao.searchSymptomText(trimmed, limit = 120)
            }
        } else {
            when {
                meaningfulTokens.size >= 3 ->
                    materiaMedicaDao.searchSymptomTextThreeInBook(bookSource, meaningfulTokens[0], meaningfulTokens[1], meaningfulTokens[2], limit = 160)
                meaningfulTokens.size == 2 ->
                    materiaMedicaDao.searchSymptomTextTwoInBook(bookSource, meaningfulTokens[0], meaningfulTokens[1], limit = 160)
                meaningfulTokens.size == 1 ->
                    materiaMedicaDao.searchSymptomTextInBook(bookSource, meaningfulTokens[0], limit = 140)
                else ->
                    materiaMedicaDao.searchSymptomTextInBook(bookSource, trimmed, limit = 120)
            }
        }
        tokenHits.forEach { candidatePool[it.id] = it }

        // 4. For multi-word queries, if combined matches are still sparse, supplement with primary clinical token
        if (candidatePool.size < 25 && meaningfulTokens.size >= 2) {
            val primaryToken = meaningfulTokens.maxByOrNull { it.length } ?: meaningfulTokens[0]
            if (primaryToken.length >= 4) {
                val fallback = if (bookSource == BOOK_ALL) {
                    materiaMedicaDao.searchSymptomText(primaryToken, limit = 80)
                } else {
                    materiaMedicaDao.searchSymptomTextInBook(bookSource, primaryToken, limit = 80)
                }
                fallback.forEach { candidatePool[it.id] = it }
            }
        }

        if (candidatePool.isEmpty()) return emptyList()

        fun countWholePhraseHits(lowerText: String, phrase: String): Int {
            if (phrase.length < 3) return 0
            var count = 0
            var idx = 0
            while (idx < lowerText.length) {
                val found = lowerText.indexOf(phrase, idx)
                if (found < 0) break
                val prev = if (found > 0) lowerText[found - 1] else ' '
                val next = if (found + phrase.length < lowerText.length) lowerText[found + phrase.length] else ' '
                if (!prev.isLetterOrDigit() && !next.isLetterOrDigit()) count++
                idx = found + 1
            }
            return count
        }

        fun bookRankBonus(book: String): Int = when (book) {
            BOOK_BOERICKE -> 500
            BOOK_ALLEN -> 400
            BOOK_BOGER -> 300
            BOOK_CLARKE -> 200
            else -> 100
        }

        val exactVariants = listOf(trimmed.lowercase(), cleanedExact).distinct()
        val scored = candidatePool.values.mapNotNull { entity ->
            val lowerText = entity.symptomText.lowercase()
            val exactHits = exactVariants.sumOf { countWholePhraseHits(lowerText, it) }
            val meaningHits = meaningPhrases.sumOf { countWholePhraseHits(lowerText, it) }

            val tokenPositions = meaningfulTokens.associateWith { tok ->
                val positions = mutableListOf<Int>()
                var idx = 0
                while (idx < lowerText.length) {
                    val f = lowerText.indexOf(tok, idx)
                    if (f < 0) break
                    val prev = if (f > 0) lowerText[f - 1] else ' '
                    val next = if (f + tok.length < lowerText.length) lowerText[f + tok.length] else ' '
                    if (!prev.isLetterOrDigit() && !next.isLetterOrDigit()) {
                        positions.add(f)
                        if (positions.size >= 8) break
                    }
                    idx = f + 1
                }
                positions
            }
            val matchedTokenCount = tokenPositions.values.count { it.isNotEmpty() }

            // Compute tight proximity bonus when >=2 meaningful words appear close together
            var minGap = Int.MAX_VALUE
            if (meaningfulTokens.size >= 2 && matchedTokenCount == meaningfulTokens.size) {
                val firstPositions = tokenPositions[meaningfulTokens[0]].orEmpty()
                val secondPositions = tokenPositions[meaningfulTokens[1]].orEmpty()
                for (p1 in firstPositions) {
                    for (p2 in secondPositions) {
                        val gap = kotlin.math.abs(p2 - p1)
                        if (gap < minGap) minGap = gap
                    }
                }
            }

            if (exactHits == 0 && meaningHits == 0 && matchedTokenCount == 0) {
                return@mapNotNull null
            }

            var score = bookRankBonus(entity.bookSource)
            score += when {
                exactHits > 0 -> 100_000 + minOf(exactHits, 5) * 4_000
                meaningHits > 0 -> 50_000 + minOf(meaningHits, 4) * 3_000
                meaningfulTokens.size >= 2 && matchedTokenCount == meaningfulTokens.size && minGap <= 40 -> 25_000 - minGap * 100
                meaningfulTokens.size >= 2 && matchedTokenCount == meaningfulTokens.size -> 12_000
                matchedTokenCount >= 2 -> 4_000 + matchedTokenCount * 800
                else -> 1_000 + (tokenPositions.values.flatten().size.coerceAtMost(5) * 100)
            }
            entity to score
        }

        return scored
            .sortedWith(compareByDescending<Pair<MateriaMedicaEntity, Int>> { it.second }.thenBy { it.first.remedyFullName })
            .map { it.first }
            .take(100)
    }

    val totalRemediesCount: Flow<Int> get() = materiaMedicaDao.getDistinctRemedyCount()
    val totalSectionsCount: Flow<Int> get() = materiaMedicaDao.getTotalSectionCount()

    fun getTotalSectionCount(): Flow<Int> {
        return materiaMedicaDao.getTotalSectionCount()
    }

    fun getDistinctRemedyCount(): Flow<Int> {
        return materiaMedicaDao.getDistinctRemedyCount()
    }

    suspend fun getRemedyDetails(abbrev: String): RemedyNameEntity? {
        return remedyDao.getRemedyByAbbreviation(abbrev)
    }

    suspend fun getAllRemedyNamesSync(): List<RemedyNameEntity> {
        return remedyDao.getAllRemediesSync()
    }
}
