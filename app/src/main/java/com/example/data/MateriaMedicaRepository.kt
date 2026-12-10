package com.example.data

import kotlinx.coroutines.flow.Flow

class MateriaMedicaRepository(
    private val materiaMedicaDao: MateriaMedicaDao,
    private val remedyDao: RemedyDao
) {
    companion object {
        const val BOOK_ALL = "ALL"
        const val BOOK_BOERICKE = "Boericke"
        const val BOOK_ALLEN = "Allen"
        const val BOOK_CLARKE = "Clarke"
        const val BOOK_BOGER = "Boger"
        const val BOOK_KENT = "Kent"

        val ALL_BOOKS = listOf(BOOK_BOERICKE, BOOK_ALLEN, BOOK_CLARKE, BOOK_BOGER, BOOK_KENT)

        fun bookDisplayTitle(bookSource: String): String = when (bookSource.trim().lowercase()) {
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
        val tokens = trimmed.split("\\s+".toRegex()).filter { it.length >= 2 }
        return if (bookSource == BOOK_ALL) {
            when {
                tokens.size >= 3 -> materiaMedicaDao.searchSymptomTextThree(tokens[0], tokens[1], tokens[2])
                tokens.size == 2 -> materiaMedicaDao.searchSymptomTextTwo(tokens[0], tokens[1])
                else -> materiaMedicaDao.searchSymptomText(trimmed)
            }
        } else {
            when {
                tokens.size >= 3 -> materiaMedicaDao.searchSymptomTextThreeInBook(bookSource, tokens[0], tokens[1], tokens[2])
                tokens.size == 2 -> materiaMedicaDao.searchSymptomTextTwoInBook(bookSource, tokens[0], tokens[1])
                else -> materiaMedicaDao.searchSymptomTextInBook(bookSource, trimmed)
            }
        }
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
}
