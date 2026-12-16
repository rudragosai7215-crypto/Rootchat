package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface MateriaMedicaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MateriaMedicaEntity>)

    @Query("""
        SELECT * FROM materia_medica 
        WHERE remedyAbbreviation = :abbrev COLLATE NOCASE 
        ORDER BY id ASC
    """)
    fun getSectionsForRemedy(abbrev: String): Flow<List<MateriaMedicaEntity>>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE remedyAbbreviation = :abbrev COLLATE NOCASE 
        ORDER BY id ASC
    """)
    suspend fun getSectionsForRemedySync(abbrev: String): List<MateriaMedicaEntity>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE remedyAbbreviation = :abbrev COLLATE NOCASE
        AND bookSource = :bookSource COLLATE NOCASE
        ORDER BY id ASC
    """)
    suspend fun getSectionsForRemedyByBookSync(abbrev: String, bookSource: String): List<MateriaMedicaEntity>

    @Query("""
        SELECT DISTINCT bookSource FROM materia_medica
        WHERE remedyAbbreviation = :abbrev COLLATE NOCASE
    """)
    suspend fun getAvailableBooksForRemedy(abbrev: String): List<String>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE remedyFullName = :name COLLATE NOCASE 
        OR remedyFullName LIKE :name || '%' 
        ORDER BY id ASC
    """)
    suspend fun getSectionsForRemedyByName(name: String): List<MateriaMedicaEntity>

    @Query("""
        SELECT MIN(remedyAbbreviation) as remedyAbbreviation, remedyFullName, COUNT(*) as sectionCount 
        FROM materia_medica 
        GROUP BY LOWER(remedyAbbreviation)
        ORDER BY remedyFullName ASC
    """)
    fun getAllRemediesSummary(): Flow<List<MateriaMedicaRemedySummary>>

    @Query("""
        SELECT MIN(remedyAbbreviation) as remedyAbbreviation, MIN(remedyFullName) as remedyFullName, COUNT(*) as sectionCount 
        FROM materia_medica 
        WHERE bookSource = :bookSource COLLATE NOCASE
        GROUP BY LOWER(remedyAbbreviation)
        ORDER BY remedyFullName ASC
    """)
    fun getRemediesSummaryByBook(bookSource: String): Flow<List<MateriaMedicaRemedySummary>>

    @Query("""
        SELECT MIN(remedyAbbreviation) as remedyAbbreviation, MIN(remedyFullName) as remedyFullName, COUNT(*) as sectionCount 
        FROM materia_medica 
        WHERE (remedyAbbreviation LIKE '%' || :query || '%' OR remedyFullName LIKE '%' || :query || '%')
        GROUP BY LOWER(remedyAbbreviation)
        ORDER BY remedyFullName ASC
        LIMIT :limit
    """)
    suspend fun searchRemediesSummary(query: String, limit: Int = 50): List<MateriaMedicaRemedySummary>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE symptomText LIKE '%' || :query || '%' 
        ORDER BY CASE bookSource WHEN 'Boericke' THEN 1 WHEN 'Allen' THEN 2 WHEN 'Boger' THEN 3 WHEN 'Clarke' THEN 4 ELSE 5 END ASC, remedyFullName ASC 
        LIMIT :limit
    """)
    suspend fun searchSymptomText(query: String, limit: Int = 120): List<MateriaMedicaEntity>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE symptomText LIKE '%' || :term1 || '%' 
        AND symptomText LIKE '%' || :term2 || '%' 
        ORDER BY CASE bookSource WHEN 'Boericke' THEN 1 WHEN 'Allen' THEN 2 WHEN 'Boger' THEN 3 WHEN 'Clarke' THEN 4 ELSE 5 END ASC, remedyFullName ASC 
        LIMIT :limit
    """)
    suspend fun searchSymptomTextTwo(term1: String, term2: String, limit: Int = 120): List<MateriaMedicaEntity>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE symptomText LIKE '%' || :term1 || '%' 
        AND symptomText LIKE '%' || :term2 || '%' 
        AND symptomText LIKE '%' || :term3 || '%' 
        ORDER BY CASE bookSource WHEN 'Boericke' THEN 1 WHEN 'Allen' THEN 2 WHEN 'Boger' THEN 3 WHEN 'Clarke' THEN 4 ELSE 5 END ASC, remedyFullName ASC 
        LIMIT :limit
    """)
    suspend fun searchSymptomTextThree(term1: String, term2: String, term3: String, limit: Int = 120): List<MateriaMedicaEntity>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE bookSource = :bookSource COLLATE NOCASE
        AND symptomText LIKE '%' || :query || '%' 
        ORDER BY remedyFullName ASC 
        LIMIT :limit
    """)
    suspend fun searchSymptomTextInBook(bookSource: String, query: String, limit: Int = 120): List<MateriaMedicaEntity>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE bookSource = :bookSource COLLATE NOCASE
        AND symptomText LIKE '%' || :term1 || '%' 
        AND symptomText LIKE '%' || :term2 || '%' 
        ORDER BY remedyFullName ASC 
        LIMIT :limit
    """)
    suspend fun searchSymptomTextTwoInBook(bookSource: String, term1: String, term2: String, limit: Int = 120): List<MateriaMedicaEntity>

    @Query("""
        SELECT * FROM materia_medica 
        WHERE bookSource = :bookSource COLLATE NOCASE
        AND symptomText LIKE '%' || :term1 || '%' 
        AND symptomText LIKE '%' || :term2 || '%' 
        AND symptomText LIKE '%' || :term3 || '%' 
        ORDER BY remedyFullName ASC 
        LIMIT :limit
    """)
    suspend fun searchSymptomTextThreeInBook(bookSource: String, term1: String, term2: String, term3: String, limit: Int = 120): List<MateriaMedicaEntity>

    @RawQuery
    suspend fun searchSymptomFtsRaw(query: SupportSQLiteQuery): List<MateriaMedicaEntity>

    @Query("SELECT COUNT(*) FROM materia_medica")
    fun getTotalSectionCount(): Flow<Int>

    @RawQuery
    suspend fun searchSymptomFtsRaw(query: SupportSQLiteQuery): List<MateriaMedicaEntity>

    @Query("SELECT COUNT(*) FROM materia_medica")
    suspend fun getTotalSectionCountSync(): Int

    @Query("SELECT COUNT(DISTINCT remedyAbbreviation) FROM materia_medica")
    fun getDistinctRemedyCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT remedyAbbreviation) FROM materia_medica")
    suspend fun getDistinctRemedyCountSync(): Int

    @Query("DELETE FROM materia_medica")
    suspend fun deleteAll()
}
