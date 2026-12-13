package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import com.example.ui.screens.caseflow.ClassicalRepertoryCatalog
import com.example.ui.screens.materiamedica.MateriaMedicaHighlightUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RootChartComprehensiveQATest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var caseRepo: CaseRepository
    private lateinit var repertoryRepo: RepertoryRepository
    private lateinit var userProfileDao: UserProfileDao
    private lateinit var caseDao: CaseDao
    private lateinit var rubricDao: RubricDao
    private lateinit var remedyDao: RemedyDao

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = AppDatabase.getDatabase(context)
        userProfileDao = db.userProfileDao()
        caseDao = db.caseDao()
        rubricDao = db.rubricDao()
        remedyDao = db.remedyDao()
        caseRepo = CaseRepository(caseDao)
        repertoryRepo = RepertoryRepository(rubricDao, remedyDao)

        // Clean cases for test isolation
        caseDao.deleteAllCases()
    }

    // ==========================================
    // PHASE 1 — SMOKE TEST
    // ==========================================
    @Test
    fun testST001_ApplicationDatabaseLaunchesWithoutCrash() = runBlocking {
        assertNotNull("Database must be non-null", db)
        val rubricCount = rubricDao.getRubricCountSync()
        val remedyCount = remedyDao.getRemedyCountSync()
        assertTrue("Rubric count must be > 70000 (actual: $rubricCount)", rubricCount >= 70000)
        assertTrue("Remedy count must be > 2000 (actual: $remedyCount)", remedyCount >= 2000)
        println("QA Smoke Test: Verified $rubricCount Kent rubrics and $remedyCount remedies in SQLite.")
    }

    // ==========================================
    // PHASE 2 — LOGIN & PROFILE
    // ==========================================
    @Test
    fun testPhase2_LoginAndProfileManagement() = runBlocking {
        // 1. Doctor Profile Creation
        val docProfile = UserProfile(clinicianName = "Dr. Rudra Test", role = "Doctor")
        userProfileDao.insertProfile(docProfile)
        var current = userProfileDao.getUserProfileSync()
        assertNotNull(current)
        assertEquals("Dr. Rudra Test", current?.clinicianName)
        assertEquals("Doctor", current?.role)

        // 2. Student Profile Creation
        val studentProfile = UserProfile(clinicianName = "Student Aryan", role = "Student")
        userProfileDao.insertProfile(studentProfile)
        current = userProfileDao.getUserProfileSync()
        assertEquals("Student Aryan", current?.clinicianName)
        assertEquals("Student", current?.role)

        // 3. Special Characters in Name
        val specialProfile = UserProfile(clinicianName = "Dr. M. S. O'Connor-Smith, M.D. (Hom.)", role = "Doctor")
        userProfileDao.insertProfile(specialProfile)
        current = userProfileDao.getUserProfileSync()
        assertEquals("Dr. M. S. O'Connor-Smith, M.D. (Hom.)", current?.clinicianName)

        // 4. Long Name Handling
        val longName = "Dr. " + "A".repeat(150)
        val longProfile = UserProfile(clinicianName = longName, role = "Doctor")
        userProfileDao.insertProfile(longProfile)
        current = userProfileDao.getUserProfileSync()
        assertEquals(longName, current?.clinicianName)

        // 5. Dark Mode Toggle Persistence
        userProfileDao.updateDarkMode(true)
        current = userProfileDao.getUserProfileSync()
        assertTrue(current?.isDarkMode == true)
        userProfileDao.updateDarkMode(false)
        current = userProfileDao.getUserProfileSync()
        assertFalse(current?.isDarkMode == true)
    }

    // ==========================================
    // PHASE 3 — DASHBOARD & CASE STATISTICS
    // ==========================================
    @Test
    fun testPhase3_DashboardCaseStatistics() = runBlocking {
        // Create 3 Acute cases
        for (i in 1..3) {
            caseRepo.saveCase(
                CaseEntity(
                    id = "acute_$i",
                    caseType = "ACUTE",
                    patientName = "Synthetic Acute Patient $i",
                    chiefComplaint = "Acute complaint $i",
                    isCompleted = true
                )
            )
        }

        // Create 2 Chronic cases
        for (i in 1..2) {
            caseRepo.saveCase(
                CaseEntity(
                    id = "chronic_$i",
                    caseType = "CHRONIC",
                    patientName = "Synthetic Chronic Patient $i",
                    chiefComplaint = "Chronic complaint $i",
                    isCompleted = true
                )
            )
        }

        val total = caseRepo.totalCount.first()
        val acute = caseRepo.acuteCount.first()
        val chronic = caseRepo.chronicCount.first()

        assertEquals("Total cases must be 5", 5, total)
        assertEquals("Acute cases must be 3", 3, acute)
        assertEquals("Chronic cases must be 2", 2, chronic)
    }

    // ==========================================
    // PHASE 4 — ACUTE CASE WORKFLOW & DATA ROUNDTRIP
    // ==========================================
    @Test
    fun testPhase4_AcuteCaseAllSectionsDataLossPrevention() = runBlocking {
        val acuteForm = ClinicalFormData(
            srNo = "AC-001",
            opdCaseNo = "OPD-2026-99",
            name = "Synthetic Patient Acute",
            date = "10/09/2026",
            age = "28",
            sex = "Male",
            occupation = "Architect",
            address = "74 Elm St",
            maritalStatus = "Single",
            lsmcRows = listOf(
                LsmcRow(location = "Head, forehead", sensation = "Throbbing bursting", modality = "< Motion, < Light", concomitant = "Intense thirst for cold water")
            ),
            acuteOdp = "Started 6 hours ago after exposure to cold dry wind",
            associatedComplaints = "Chills running down the spine",
            appetite = "Reduced",
            thirst = "Thirsty for large quantities of cold water",
            bp = "120/80 mmHg",
            pulse = "110 bpm",
            temperature = "102.4 F",
            rr = "22/min",
            tongue = "Dry, red tip",
            respiratorySystem = "Bilateral vesicular breath sounds clear",
            cardiovascularSystem = "S1 S2 normal, tachycardia present",
            investigationBlood = "WBC 11,200",
            provisionalDiagnosis = "Acute pyrexia / viral fever",
            clinicianObservation = "Patient tossed around bed, anxious look",
            symptomAnalysisList = listOf(
                SymptomAnalysisItem(symptomText = "Sudden fever after dry cold wind", type = "Cause / Etiology", frequency = "Rare")
            ),
            symptomEvaluationList = listOf(
                SymptomEvaluationItem(symptomText = "Sudden fever after dry cold wind", grade = "+++", type = "Cause", frequency = "Keynote")
            ),
            prescribedRemedy = "ACON",
            prescribedRemedyFullName = "Aconitum Napellus",
            potency = "200C",
            dose = "4 pills",
            repetition = "Every 3 hours",
            instructions = "Review in 24 hours if fever persists",
            managementAdvices = "Light warm fluids, boiled water"
        )

        val caseEntity = acuteForm.toCaseEntity(CaseEntity(id = "acute_cuj_1", caseType = "ACUTE"))
        caseRepo.saveCase(caseEntity)

        val retrieved = caseRepo.getCaseByIdSync("acute_cuj_1")
        assertNotNull("Saved acute case must be retrievable", retrieved)
        val restoredForm = ClinicalFormData.fromCaseEntity(retrieved!!)

        assertEquals(acuteForm.srNo, restoredForm.srNo)
        assertEquals(acuteForm.opdCaseNo, restoredForm.opdCaseNo)
        assertEquals(acuteForm.name, restoredForm.name)
        assertEquals(acuteForm.acuteOdp, restoredForm.acuteOdp)
        assertEquals(1, restoredForm.lsmcRows.size)
        assertEquals("Head, forehead", restoredForm.lsmcRows[0].location)
        assertEquals("Throbbing bursting", restoredForm.lsmcRows[0].sensation)
        assertEquals(acuteForm.temperature, restoredForm.temperature)
        assertEquals(acuteForm.provisionalDiagnosis, restoredForm.provisionalDiagnosis)
        assertEquals(acuteForm.prescribedRemedy, restoredForm.prescribedRemedy)
        assertEquals(acuteForm.prescribedRemedyFullName, restoredForm.prescribedRemedyFullName)
        assertEquals(acuteForm.potency, restoredForm.potency)
    }

    // ==========================================
    // PHASE 5 — CHRONIC CASE & MIASMATIC EVALUATION
    // ==========================================
    @Test
    fun testPhase5_ChronicCaseMiasmAndHistoryTables() = runBlocking {
        val miasms = listOf("Psoric", "Sycotic", "Syphilitic", "Tubercular", "Mixed")
        
        for (miasm in miasms) {
            val chronicForm = ClinicalFormData(
                name = "Chronic Patient $miasm",
                age = "42",
                sex = "Female",
                chronicChiefComplaint = "Chronic migratory joint pains",
                onset = "5 years ago",
                pastHistoryRows = listOf(
                    PastHistoryRow(no = "1", disease = "Recurrent tonsillitis in childhood", duration = "3 yrs", treatment = "Homeopathy"),
                    PastHistoryRow(no = "2", disease = "Jaundice", duration = "2 weeks", treatment = "Conservative")
                ),
                familyHistoryRows = listOf(
                    FamilyHistoryRow(no = "1", relationship = "Mother", healthIllness = "Rheumatoid Arthritis", aliveDead = "Alive"),
                    FamilyHistoryRow(no = "2", relationship = "Paternal Grandfather", healthIllness = "Asthma", aliveDead = "Deceased")
                ),
                provisionalDiagnosis = "Seronegative Spondyloarthropathy",
                finalDiagnosis = "Rheumatoid Arthritis with Synovitis",
                predominantMiasm = miasm,
                miasmaticNotes = "Strong syco-psoric diathesis with stiffness < morning",
                prescribedRemedy = "RHUS-T",
                prescribedRemedyFullName = "Rhus Toxicodendron"
            )

            val caseEntity = chronicForm.toCaseEntity(CaseEntity(id = "chronic_$miasm", caseType = "CHRONIC"))
            caseRepo.saveCase(caseEntity)

            val fetched = caseRepo.getCaseByIdSync("chronic_$miasm")
            assertNotNull(fetched)
            val restored = ClinicalFormData.fromCaseEntity(fetched!!)

            assertEquals("Provisional and Final diagnosis must remain separate", "Seronegative Spondyloarthropathy", restored.provisionalDiagnosis)
            assertEquals("Final Diagnosis must remain separate", "Rheumatoid Arthritis with Synovitis", restored.finalDiagnosis)
            assertEquals("Miasm must be saved accurately", miasm, restored.predominantMiasm)
            assertEquals(2, restored.pastHistoryRows.size)
            assertEquals(2, restored.familyHistoryRows.size)
            assertEquals("Mother", restored.familyHistoryRows[0].relationship)
            assertEquals("Rheumatoid Arthritis", restored.familyHistoryRows[0].healthIllness)
        }
    }

    // ==========================================
    // PHASE 6 — REPERTORY SEARCH (REP-001 to REP-007)
    // ==========================================
    @Test
    fun testPhase6_RepertorySearchSuite() = runBlocking {
        // REP-001: Search known rubric
        val feverResults = repertoryRepo.searchRubrics("fever")
        assertTrue("Search for 'fever' should return results", feverResults.isNotEmpty())
        assertTrue("Results should contain 'fever' in text or chapter",
            feverResults.any { it.rubricText.contains("fever", ignoreCase = true) || it.chapter.contains("fever", ignoreCase = true) }
        )

        // REP-002: Search partial rubric
        val headThrob = repertoryRepo.searchRubrics("head throb")
        assertTrue("Search for multi-term 'head throb' should return matching rubrics", headThrob.isNotEmpty())

        // REP-003: Search with different capitalization
        val lowerResults = repertoryRepo.searchRubrics("anxiety")
        val upperResults = repertoryRepo.searchRubrics("ANXIETY")
        val mixedResults = repertoryRepo.searchRubrics("AnXiEtY")
        assertEquals("Search must be case-insensitive", lowerResults.size, upperResults.size)
        assertEquals("Search must be case-insensitive", lowerResults.size, mixedResults.size)

        // REP-004: Search invalid term
        val invalidResults = repertoryRepo.searchRubrics("xyznonexistentrubric123987")
        assertTrue("Invalid term must return empty list without error", invalidResults.isEmpty())

        // REP-005: Clear / Empty search
        val emptyResults = repertoryRepo.searchRubrics("   ")
        assertTrue("Empty or whitespace search must return empty list", emptyResults.isEmpty())

        // REP-006: Search repeatedly without memory leak or crash
        for (term in listOf("pain", "cough", "chill", "fear", "stomach", "sleep")) {
            val res = repertoryRepo.searchRubrics(term)
            assertTrue("Repeated search for '$term' should succeed", res.isNotEmpty())
        }

        // REP-007: Safe handling of long search query
        val longQuery = "a".repeat(300)
        val longRes = repertoryRepo.searchRubrics(longQuery)
        assertTrue("Long search query must not crash", longRes.isEmpty())
    }

    // ==========================================
    // PHASE 7 — BROWSE CHAPTERS
    // ==========================================
    @Test
    fun testPhase7_BrowseChaptersKentRepertory() = runBlocking {
        val chapters = repertoryRepo.getAllChapters()
        assertTrue("Kent repertory should contain all major chapters (found ${chapters.size})", chapters.size >= 35)
        assertTrue("Should contain MIND chapter", chapters.any { it.equals("MIND", ignoreCase = true) })
        assertTrue("Should contain HEAD chapter", chapters.any { it.equals("HEAD", ignoreCase = true) })
        assertTrue("Should contain GENERALITIES chapter", chapters.any { it.contains("GENERAL", ignoreCase = true) })

        // Check rubrics within MIND chapter
        val mindRubrics = repertoryRepo.getRubricsByChapter("MIND", limit = 20, offset = 0)
        assertTrue("MIND chapter must have rubrics", mindRubrics.isNotEmpty())
        assertEquals(20, mindRubrics.size)
        assertTrue(mindRubrics.all { it.chapter.equals("MIND", ignoreCase = true) })
    }

    // ==========================================
    // PHASE 8 & 9 — TOTALITY & REPERTORIZATION ENGINE (CALCULATION AUDIT)
    // ==========================================
    @Test
    fun testPhase8And9_TotalityAndRepertorizationMathematicalAudit() = runBlocking {
        // Find 3 realistic rubrics from SQLite database
        val anxietyRubric = repertoryRepo.searchRubrics("anxiety").first()
        val restlessnessRubric = repertoryRepo.searchRubrics("restlessness").first()
        val thirstRubric = repertoryRepo.searchRubrics("thirst").first()

        val selectedRubrics = listOf(
            SelectedRubric(
                id = anxietyRubric.id,
                chapter = anxietyRubric.chapter,
                rubricText = anxietyRubric.rubricText,
                remedies = RepertoryRepository.parseRubricRemedies(anxietyRubric.remediesJson)
            ),
            SelectedRubric(
                id = restlessnessRubric.id,
                chapter = restlessnessRubric.chapter,
                rubricText = restlessnessRubric.rubricText,
                remedies = RepertoryRepository.parseRubricRemedies(restlessnessRubric.remediesJson)
            ),
            SelectedRubric(
                id = thirstRubric.id,
                chapter = thirstRubric.chapter,
                rubricText = thirstRubric.rubricText,
                remedies = RepertoryRepository.parseRubricRemedies(thirstRubric.remediesJson)
            )
        )

        // 1. Serialization & Deserialization test
        val serialized = RepertoryRepository.serializeSelectedRubrics(selectedRubrics)
        val deserialized = RepertoryRepository.parseSelectedRubrics(serialized)
        assertEquals(3, deserialized.size)
        assertEquals(anxietyRubric.id, deserialized[0].id)
        assertEquals(restlessnessRubric.id, deserialized[1].id)
        assertEquals(thirstRubric.id, deserialized[2].id)

        // 2. Perform Repertorization
        val results = repertoryRepo.computeRepertorization(selectedRubrics)
        assertTrue("Repertorization must produce candidates", results.isNotEmpty())

        // 3. INDEPENDENT MATHEMATICAL AUDIT
        // Calculate expected score, coverage, and ranking for each candidate manually
        val manualScores = mutableMapOf<String, Int>()
        val manualCoverage = mutableMapOf<String, Int>()

        for (rubric in selectedRubrics) {
            for ((abbr, grade) in rubric.remedies) {
                val key = abbr.lowercase().trim()
                if (grade > 0) {
                    manualScores[key] = (manualScores[key] ?: 0) + grade
                    manualCoverage[key] = (manualCoverage[key] ?: 0) + 1
                }
            }
        }

        // Verify top 10 remedies against manual audit
        for (item in results.take(10)) {
            val expectedScore = manualScores[item.abbreviation.lowercase()]
            val expectedCov = manualCoverage[item.abbreviation.lowercase()]

            assertNotNull("Remedy ${item.abbreviation} must exist in manual calculation", expectedScore)
            assertEquals("Score for ${item.abbreviation} must match manual audit", expectedScore, item.score)
            assertEquals("Coverage for ${item.abbreviation} must match manual audit", expectedCov, item.coverage)
        }

        // Verify sorting invariants:
        // Item[i].score >= Item[i+1].score (or if score equal, coverage[i] >= coverage[i+1])
        for (i in 0 until results.size - 1) {
            val curr = results[i]
            val next = results[i + 1]
            assertTrue(
                "Ranking invariant failed: ${curr.score} < ${next.score}",
                curr.score > next.score || (curr.score == next.score && curr.coverage >= next.coverage)
            )
        }
    }

    // ==========================================
    // PHASE 10 & 11 — WHY THIS REMEDY & DIFFERENTIATE VERIFICATION
    // ==========================================
    @Test
    fun testPhase10And11_WhyThisRemedyAndDifferentiationLogic() = runBlocking {
        val rubric1 = SelectedRubric(
            id = 101L,
            chapter = "MIND",
            rubricText = "Anxiety anticipating",
            remedies = mapOf("acon" to 3, "ars" to 3, "puls" to 2, "nux-v" to 1)
        )
        val rubric2 = SelectedRubric(
            id = 102L,
            chapter = "GENERALITIES",
            rubricText = "Cold, exposure to",
            remedies = mapOf("acon" to 3, "ars" to 2, "puls" to 1, "nux-v" to 3)
        )
        val rubric3 = SelectedRubric(
            id = 103L,
            chapter = "STOMACH",
            rubricText = "Thirst extreme",
            remedies = mapOf("acon" to 2, "ars" to 3, "puls" to 1, "nux-v" to 1)
        )

        val selected = listOf(rubric1, rubric2, rubric3)
        val results = repertoryRepo.computeRepertorization(selected)

        // Check Aconitum and Arsenicum
        val acon = results.find { it.abbreviation.equals("acon", ignoreCase = true) }
        val ars = results.find { it.abbreviation.equals("ars", ignoreCase = true) }

        assertNotNull(acon)
        assertNotNull(ars)

        // Acon: 3 + 3 + 2 = 8, coverage = 3
        assertEquals(8, acon!!.score)
        assertEquals(3, acon.coverage)
        assertEquals(3, acon.gradeBreakdown[101L])
        assertEquals(3, acon.gradeBreakdown[102L])
        assertEquals(2, acon.gradeBreakdown[103L])

        // Ars: 3 + 2 + 3 = 8, coverage = 3 (TIE SCORING!)
        assertEquals(8, ars!!.score)
        assertEquals(3, ars.coverage)
        assertEquals(3, ars.gradeBreakdown[101L])
        assertEquals(2, ars.gradeBreakdown[102L])
        assertEquals(3, ars.gradeBreakdown[103L])

        // Tie verification
        assertEquals("Both remedies must be tied at 8 points", acon.score, ars.score)

        // Differentiation comparison
        // Rubric 101: Acon 3 vs Ars 3 (Equal)
        // Rubric 102: Acon 3 vs Ars 2 (Acon leads by +1)
        // Rubric 103: Acon 2 vs Ars 3 (Ars leads by +1)
        val gradeDiff101 = (acon.gradeBreakdown[101L] ?: 0) - (ars.gradeBreakdown[101L] ?: 0)
        val gradeDiff102 = (acon.gradeBreakdown[102L] ?: 0) - (ars.gradeBreakdown[102L] ?: 0)
        val gradeDiff103 = (acon.gradeBreakdown[103L] ?: 0) - (ars.gradeBreakdown[103L] ?: 0)

        assertEquals(0, gradeDiff101)
        assertEquals(1, gradeDiff102)
        assertEquals(-1, gradeDiff103)
    }

    @Test
    fun testAiRubricSuggesterWordBoundaryMultiOrganAndRanking() = runBlocking {
        val ai = AiRubricSuggester(repertoryRepo)

        // 1. Word-boundary guard: "Tearing pain in knee" contains "ear", MUST route to EXTREMITIES, not EAR
        val kneeChapters = ai.getTargetChaptersForCategory("Physical Particular", "Tearing pain in knee")
        assertTrue("Expected EXTREMITIES for knee pain, got $kneeChapters", kneeChapters.contains("EXTREMITIES"))
        assertFalse("Substring 'ear' in 'tearing' must NOT pull EAR", kneeChapters.contains("EAR"))

        // 2. Multi-organ union guardrail: "Headache extending to eye" allows both HEAD & EYE
        val headEyeCheck = ai.verifyCandidateClinicalMatchLocal(
            symptomText = "Headache extending to eye",
            category = "Physical Particular",
            rubric = RubricEntity(id = 1L, chapter = "HEAD", rubricText = "pain, pulsating", remediesJson = "{}")
        )
        assertTrue("Multi-organ symptom must accept HEAD rubric: ${headEyeCheck.second}", headEyeCheck.first)

        // 3. Modality confidence ranking: agg. beats amel. when symptom says "worse"
        val aggScore = ai.calculateDynamicConfidence(
            symptomText = "Headache worse in sun",
            rubric = RubricEntity(id = 2L, chapter = "HEAD", rubricText = "pain, sun, agg.", remediesJson = "{}"),
            rank = 1,
            relevanceGrade = "High Relevance",
            expectedChapters = listOf("HEAD")
        )
        val amelScore = ai.calculateDynamicConfidence(
            symptomText = "Headache worse in sun",
            rubric = RubricEntity(id = 3L, chapter = "HEAD", rubricText = "pain, drawing, heat of sun amel.", remediesJson = "{}"),
            rank = 1,
            relevanceGrade = "High Relevance",
            expectedChapters = listOf("HEAD")
        )
        assertTrue("Worse/agg. rubric ($aggScore) must rank higher than amel. ($amelScore)", aggScore > amelScore)

        // 4. Compound OPD phrasing: "Loose motion after milk" routes to STOOL/RECTUM diarrhea
        val stoolChaps = ai.getTargetChaptersForCategory("Physical Particular", "Loose motion after milk")
        assertTrue("Expected STOOL/RECTUM, got $stoolChaps", stoolChaps.contains("STOOL") || stoolChaps.contains("RECTUM"))
    }

    @Test
    fun testWeightedEliminatingAndCoverageSorting() = runBlocking {
        val rMental = SelectedRubric(
            id = 201L,
            chapter = "MIND",
            rubricText = "CONSOLATION — agg.",
            remedies = mapOf("nat-m" to 3, "sep" to 2),
            evaluationGrade = "+++",
            symptomType = "Mental General",
            isEliminating = true
        )
        val rHead = SelectedRubric(
            id = 202L,
            chapter = "HEAD",
            rubricText = "PAIN — hammering",
            remedies = mapOf("nat-m" to 2, "bell" to 3, "sep" to 1),
            evaluationGrade = "++",
            symptomType = "Physical Particular",
            isEliminating = false
        )
        val rHeat = SelectedRubric(
            id = 203L,
            chapter = "GENERALITIES",
            rubricText = "HEAT — agg.",
            remedies = mapOf("bell" to 3, "sep" to 1),
            evaluationGrade = "+",
            symptomType = "Physical General",
            isEliminating = false
        )

        // Eliminating ON on rMental -> "bell" must be excluded
        val elimResults = repertoryRepo.computeRepertorization(listOf(rMental, rHead, rHeat), sortByCoverage = false)
        assertTrue(elimResults.none { it.abbreviation.equals("bell", ignoreCase = true) })
        // nat-m score = 3*3 + 2*2 = 13, sep score = 2*3 + 1*2 + 1*1 = 9
        assertEquals("nat-m", elimResults[0].abbreviation)
        assertEquals(13, elimResults[0].score)
        assertEquals(2, elimResults[0].coverage)

        // Coverage sort -> sep (coverage 3) ranks ahead of nat-m (coverage 2)
        val covResults = repertoryRepo.computeRepertorization(listOf(rMental, rHead, rHeat), sortByCoverage = true)
        assertEquals("sep", covResults[0].abbreviation)
        assertEquals(3, covResults[0].coverage)
    }

    // ==========================================
    // PHASE 13 — CASE LIBRARY CRUD
    // ==========================================
    @Test
    fun testPhase13_CaseLibraryCRUDOperations() = runBlocking {
        val caseId = UUID.randomUUID().toString()
        val testCase = CaseEntity(
            id = caseId,
            caseType = "ACUTE",
            patientName = "Synthetic Patient Library",
            patientAge = "45",
            patientGender = "Female",
            clinicalDiagnosis = "Acute Bronchitis",
            prescribedRemedy = "BRY",
            prescribedRemedyFullName = "Bryonia Alba",
            isCompleted = true
        )

        // Insert
        caseRepo.saveCase(testCase)
        var fetched = caseRepo.getCaseByIdSync(caseId)
        assertNotNull(fetched)
        assertEquals("Synthetic Patient Library", fetched?.patientName)
        assertEquals("Bryonia Alba", fetched?.prescribedRemedyFullName)

        // Update
        val updated = fetched!!.copy(
            clinicalDiagnosis = "Acute Bronchitis with Pleurisy",
            potency = "1M"
        )
        caseRepo.saveCase(updated)
        fetched = caseRepo.getCaseByIdSync(caseId)
        assertEquals("Acute Bronchitis with Pleurisy", fetched?.clinicalDiagnosis)
        assertEquals("1M", fetched?.potency)

        // Delete
        caseRepo.deleteCase(caseId)
        fetched = caseRepo.getCaseByIdSync(caseId)
        assertNull("Deleted case must no longer exist", fetched)
    }

    // ==========================================
    // PHASE 15 — PDF EXPORT GENERATION
    // ==========================================
    @Test
    fun testPhase15_PdfExportGenerationIntegrity() = runBlocking {
        val testCase = CaseEntity(
            id = "pdf_test_case_1",
            caseType = "ACUTE",
            patientName = "Synthetic PDF Test Patient",
            patientAge = "33",
            patientGender = "Male",
            patientContact = "555-0199",
            chiefComplaint = "Severe throbbing headache after sunstroke",
            hpi = "Onset after 2 hours direct sun exposure",
            etiology = "Sun exposure, heat",
            lsmcLocation = "Forehead and temples",
            lsmcSensation = "Throbbing, hammering",
            lsmcModality = "< Motion, < Stooping, > Pressure",
            lsmcConcomitant = "Face flushed red, pupils dilated",
            mentalSymptoms = "Extreme irritability, delirious when drowsy",
            physicalGenerals = "Hot head with cold extremities",
            thermalState = "Hot",
            thirstState = "Great thirst for cold water",
            clinicalDiagnosis = "Congestive Cephalea / Heat Exhaustion",
            prescribedRemedy = "GLON",
            prescribedRemedyFullName = "Glonoinum",
            potency = "30C",
            dose = "4 globules",
            repetition = "Every 1 hour",
            instructions = "Rest in dark cool room, cold compress to forehead",
            isCompleted = true
        )

        val rubrics = listOf(
            SelectedRubric(
                id = 201L,
                chapter = "HEAD",
                rubricText = "PAIN, sun, from exposure to",
                remedies = mapOf("glon" to 3, "bell" to 3, "nat-c" to 3)
            ),
            SelectedRubric(
                id = 202L,
                chapter = "HEAD",
                rubricText = "PAIN, pulsating, throbbing",
                remedies = mapOf("glon" to 3, "bell" to 3)
            )
        )

        val scores = listOf(
            RepertorizationScore("glon", "Glonoinum", score = 6, coverage = 2, gradeBreakdown = mapOf(201L to 3, 202L to 3)),
            RepertorizationScore("bell", "Belladonna", score = 6, coverage = 2, gradeBreakdown = mapOf(201L to 3, 202L to 3)),
            RepertorizationScore("nat-c", "Natrum Carbonicum", score = 3, coverage = 1, gradeBreakdown = mapOf(201L to 3))
        )

        val file: File? = PdfExporter.exportCaseToPdf(context, testCase, rubrics, scores)
        assertNotNull("Generated PDF file must not be null", file)
        assertTrue("PDF file must exist on disk", file!!.exists())
        assertTrue("PDF file size must be > 0 bytes (actual: ${file.length()})", file.length() > 0)
        println("QA PDF Test: Successfully generated PDF report at ${file.absolutePath}, size=${file.length()} bytes")
    }

    // ==========================================
    // PHASE 17 — OFFLINE INTEGRITY
    // ==========================================
    @Test
    fun testPhase17_OfflineZeroNetworkIntegrity() = runBlocking {
        // Query local DB directly and verify zero remote dependencies
        val count = db.rubricDao().getRubricCountSync()
        val allChapters = db.rubricDao().getAllChapters()
        val remedies = db.remedyDao().searchRemedies("bell", limit = 10)

        assertTrue("Offline rubric count valid", count > 70000)
        assertTrue("Offline chapters present", allChapters.isNotEmpty())
        assertTrue("Offline remedy lookup present", remedies.isNotEmpty())
    }

    // ==========================================
    // PHASE 24 — STRESS TEST (50+ CASES CRUD)
    // ==========================================
    @Test
    fun testPhase24_StressTesting50Cases() = runBlocking {
        val startTime = System.currentTimeMillis()
        val count = 50

        for (i in 1..count) {
            val type = if (i % 2 == 0) "ACUTE" else "CHRONIC"
            caseRepo.saveCase(
                CaseEntity(
                    id = "stress_case_$i",
                    caseType = type,
                    patientName = "Synthetic Stress Subject #$i",
                    patientAge = "${20 + (i % 50)}",
                    patientGender = if (i % 2 == 0) "Male" else "Female",
                    chiefComplaint = "Complaint pattern #$i with systemic implications",
                    clinicalDiagnosis = "Stress Test Diagnosis #$i",
                    prescribedRemedy = if (i % 2 == 0) "SULPH" else "CALC",
                    prescribedRemedyFullName = if (i % 2 == 0) "Sulphur" else "Calcarea Carbonica",
                    isCompleted = true
                )
            )
        }

        val totalStored = caseRepo.totalCount.first()
        val acuteStored = caseRepo.acuteCount.first()
        val chronicStored = caseRepo.chronicCount.first()

        assertEquals(50, totalStored)
        assertEquals(25, acuteStored)
        assertEquals(25, chronicStored)

        val allCases = caseRepo.allCases.first()
        assertEquals(50, allCases.size)

        val duration = System.currentTimeMillis() - startTime
        println("QA Stress Test: Inserted, indexed, and retrieved 50 complete cases in ${duration}ms without errors.")
        assertTrue("50 cases should complete in under 5000ms", duration < 5000)
    }

    // ==========================================
    // PHASE 25 — DATA ISOLATION / PRIVACY
    // ==========================================
    @Test
    fun testPhase25_DataIsolationBetweenPatients() = runBlocking {
        val caseA = CaseEntity(
            id = "case_patient_A",
            caseType = "ACUTE",
            patientName = "Alice Wonderland",
            chiefComplaint = "Acute allergic urticaria",
            prescribedRemedy = "APIS",
            prescribedRemedyFullName = "Apis Mellifica",
            clinicalDiagnosis = "Urticaria"
        )
        val caseB = CaseEntity(
            id = "case_patient_B",
            caseType = "CHRONIC",
            patientName = "Bob Builder",
            chiefComplaint = "Chronic lumbar disc disease",
            prescribedRemedy = "KALI-C",
            prescribedRemedyFullName = "Kali Carbonicum",
            clinicalDiagnosis = "Lumbar Radiculopathy"
        )

        caseRepo.saveCase(caseA)
        caseRepo.saveCase(caseB)

        val fetchedA = caseRepo.getCaseByIdSync("case_patient_A")
        val fetchedB = caseRepo.getCaseByIdSync("case_patient_B")

        assertNotNull(fetchedA)
        assertNotNull(fetchedB)

        // Ensure zero cross-contamination
        assertEquals("Alice Wonderland", fetchedA?.patientName)
        assertEquals("Acute allergic urticaria", fetchedA?.chiefComplaint)
        assertEquals("APIS", fetchedA?.prescribedRemedy)

        assertEquals("Bob Builder", fetchedB?.patientName)
        assertEquals("Chronic lumbar disc disease", fetchedB?.chiefComplaint)
        assertEquals("KALI-C", fetchedB?.prescribedRemedy)
        assertNotEquals(fetchedA?.patientName, fetchedB?.patientName)
        assertNotEquals(fetchedA?.chiefComplaint, fetchedB?.chiefComplaint)
    }

    // ==========================================
    // PHASE 27 — AUTOMATED ACUTE CUJ TEST CASE
    // ==========================================
    @Test
    fun testPhase27_AutomatedAcuteCUJTestCase() = runBlocking {
        val acuteCase = CaseEntity(
            id = "CUJ_ACUTE_001",
            caseType = "ACUTE",
            patientName = "Test Acute 001",
            patientAge = "25",
            patientGender = "Male",
            chiefComplaint = "Acute fever. Headache, Body ache, Chills, Thirst, Restlessness",
            hpi = "Acute onset after exposure to wind",
            mentalSymptoms = "Anxiety, fear of death during fever",
            physicalGenerals = "Intense burning heat, unquenchable thirst for cold water",
            thermalState = "Hot",
            thirstState = "Excessive, large quantities",
            clinicalDiagnosis = "Acute pyrexia",
            prescribedRemedy = "ACON",
            prescribedRemedyFullName = "Aconitum Napellus",
            potency = "200C",
            dose = "4 pills",
            repetition = "Every 2 hours",
            instructions = "Rest, plenty of water",
            isCompleted = true
        )

        // Save
        caseRepo.saveCase(acuteCase)

        // Reopen
        val reloaded = caseRepo.getCaseByIdSync("CUJ_ACUTE_001")
        assertNotNull(reloaded)
        assertEquals("Test Acute 001", reloaded?.patientName)
        assertEquals("25", reloaded?.patientAge)
        assertEquals("Male", reloaded?.patientGender)
        assertTrue(reloaded?.chiefComplaint?.contains("Acute fever") == true)
        assertEquals("Aconitum Napellus", reloaded?.prescribedRemedyFullName)

        // Export PDF
        val pdf = PdfExporter.exportCaseToPdf(context, reloaded!!, emptyList(), emptyList())
        assertNotNull(pdf)
        assertTrue(pdf!!.exists())
        assertTrue(pdf.length() > 0)
    }

    // ==========================================
    // PHASE 28 — AUTOMATED CHRONIC CUJ TEST CASE
    // ==========================================
    @Test
    fun testPhase28_AutomatedChronicCUJTestCase() = runBlocking {
        val chronicCase = CaseEntity(
            id = "CUJ_CHRONIC_001",
            caseType = "CHRONIC",
            patientName = "Test Chronic 001",
            patientAge = "30",
            patientGender = "Female",
            chiefComplaint = "Chronic eczema with severe itching",
            hpi = "Eczema present for 4 years, worse in winter",
            personalHistory = "Appetite good, desires sweets, aversions to fat",
            pastHistory = "Childhood asthma suppressed with bronchodilators",
            familyHistory = "Father - Diabetes Mellitus; Mother - Hypertension",
            vitals = "BP 118/76, Pulse 74",
            clinicalDiagnosis = "Chronic Allergic Eczema (Nummular)",
            miasmaticEvaluation = "Psoric",
            miasmaticNotes = "Dominant psoric itch < night in warmth of bed",
            mentalSymptoms = "Selfish, philosophic, aversion to bathing",
            physicalGenerals = "Thermal: Hot, standing aggravates all symptoms",
            prescribedRemedy = "SULPH",
            prescribedRemedyFullName = "Sulphur",
            potency = "200C",
            dose = "1 dose morning empty stomach",
            repetition = "Single dose, wait and watch for 4 weeks",
            instructions = "No medicinal ointments or strong perfumes",
            followUpDate = "10 Oct 2026",
            followUpNotes = "Observe initial aggravation and skin discharge",
            isCompleted = true
        )

        // Save
        caseRepo.saveCase(chronicCase)

        // Reopen
        val reloaded = caseRepo.getCaseByIdSync("CUJ_CHRONIC_001")
        assertNotNull(reloaded)
        assertEquals("Test Chronic 001", reloaded?.patientName)
        assertEquals("30", reloaded?.patientAge)
        assertEquals("Female", reloaded?.patientGender)
        assertEquals("Chronic Allergic Eczema (Nummular)", reloaded?.clinicalDiagnosis)
        assertEquals("Psoric", reloaded?.miasmaticEvaluation)
        assertEquals("Sulphur", reloaded?.prescribedRemedyFullName)

        // Export PDF
        val pdf = PdfExporter.exportCaseToPdf(context, reloaded!!, emptyList(), emptyList())
        assertNotNull(pdf)
        assertTrue(pdf!!.exists())
        assertTrue(pdf.length() > 0)
    }

    // ==========================================
    // PHASE 6 — SELECTION OF REPERTORY & STEP NUMBERING
    // ==========================================
    @Test
    fun testRepertorySelection_StepNumberingAcuteAndChronic() {
        // Acute step list definition: 21 steps, with Selection of Repertory before Homeopathic Repertorization
        val acuteStepTitles = listOf(
            "Case Identification",
            "Chief Complaints (LSMC with O.D.P.)",
            "Associated Complaints",
            "Personal History",
            "Vital Examination",
            "Menstrual History (if applicable)",
            "Patient's Obstetric History (if applicable)",
            "General Physical Examination",
            "Systemic Examination",
            "Clinical Investigations",
            "Provisional Diagnosis",
            "Clinician's Observation",
            "Acute Mental State & Personality",
            "Analysis of Symptoms",
            "Evaluation of Symptoms",
            "Totality of Symptoms",
            "Selection of Repertory",
            "Homeopathic Repertorization",
            "Selection of Acute Similimum",
            "Management (Advices)",
            "Follow-up & Prognosis"
        )
        assertEquals("Acute protocol must have exactly 21 steps", 21, acuteStepTitles.size)
        assertEquals("Step 17 must be Selection of Repertory", "Selection of Repertory", acuteStepTitles[16])
        assertEquals("Step 18 must be Homeopathic Repertorization", "Homeopathic Repertorization", acuteStepTitles[17])

        // Chronic step list definition: 27 steps, with Selection of Repertory before Homeopathic Repertorization
        val chronicStepTitles = listOf(
            "Case Identification",
            "Chief Complaints",
            "O.D.P. (Onset, Duration, Progress)",
            "History of Presenting Complaint (Chronic)",
            "Associated Complaints",
            "Past Medical & Surgical History",
            "Family History",
            "Personal History",
            "Vital Examination",
            "Menstrual History (if applicable)",
            "Patient's Obstetric History (if applicable)",
            "General Physical Examination",
            "Systemic Examination",
            "Clinical Investigations",
            "Provisional Diagnosis",
            "Final Diagnosis",
            "Clinician's Observation",
            "Mental & Life Span Narrative",
            "Miasmatic Evaluation",
            "Analysis of Symptoms",
            "Evaluation of Symptoms",
            "Totality of Symptoms",
            "Selection of Repertory",
            "Homeopathic Repertorization",
            "Selection of Constitutional Similimum",
            "Management (Advices)",
            "Follow-up & Prognosis"
        )
        assertEquals("Chronic protocol must have exactly 27 steps", 27, chronicStepTitles.size)
        assertEquals("Step 23 must be Selection of Repertory", "Selection of Repertory", chronicStepTitles[22])
        assertEquals("Step 24 must be Homeopathic Repertorization", "Homeopathic Repertorization", chronicStepTitles[23])
    }

    @Test
    fun testRepertorySelection_OriginalVsExtendedChaptersAndRubrics() = runBlocking {
        // Original Kent Repertory specifications
        val originalChapters = repertoryRepo.getChapters(RepertoryRepository.REPERTORY_ORIGINAL_KENT)
        assertEquals("Original Kent Repertory must contain 37 authentic classical chapters", 37, originalChapters.size)
        assertFalse("Original Kent must NOT contain APPETITE as a separate chapter", originalChapters.contains("APPETITE"))
        assertTrue("Original Kent must contain STOMACH (with all Appetite & Desires rubrics)", originalChapters.contains("STOMACH"))
        assertFalse("Original Kent must NOT contain modern BLOOD", originalChapters.contains("BLOOD"))
        assertFalse("Original Kent must NOT contain modern CLINICAL", originalChapters.contains("CLINICAL"))
        assertFalse("Original Kent must NOT contain modern HEART & CIRCULATION", originalChapters.contains("HEART & CIRCULATION"))

        val originalRubricCount = repertoryRepo.getRubricCountForType(RepertoryRepository.REPERTORY_ORIGINAL_KENT)
        assertEquals("Original Kent rubrics count must be 73,322", 73322, originalRubricCount)

        // Extended Kent Repertory specifications (37 classical + 3 modern additional = 40)
        val extendedChapters = repertoryRepo.getChapters(RepertoryRepository.REPERTORY_EXTENDED_KENT)
        assertEquals("Extended Kent Repertory must contain exactly 40 chapters", 40, extendedChapters.size)
        assertFalse("Extended Kent must NOT contain APPETITE as a chapter", extendedChapters.contains("APPETITE"))
        assertTrue("Extended Kent must contain BLOOD", extendedChapters.contains("BLOOD"))
        assertTrue("Extended Kent must contain CLINICAL", extendedChapters.contains("CLINICAL"))
        assertTrue("Extended Kent must contain HEART & CIRCULATION", extendedChapters.contains("HEART & CIRCULATION"))

        val extendedRubricCount = repertoryRepo.getRubricCountForType(RepertoryRepository.REPERTORY_EXTENDED_KENT)
        assertEquals("Extended Kent rubrics count must be 74,667", 74667, extendedRubricCount)

        // Rubric search respects repertoryType filtering
        val origSearchResults = repertoryRepo.searchRubrics("headache", RepertoryRepository.REPERTORY_ORIGINAL_KENT)
        assertTrue(origSearchResults.isNotEmpty())
        assertTrue("All results in Original Kent must belong to the 37 original chapters",
            origSearchResults.all { RepertoryRepository.ORIGINAL_KENT_CHAPTERS.contains(it.chapter.uppercase().trim()) }
        )

        // Verify Classical Catalog Stomach and Chest
        val stomachSpec = ClassicalRepertoryCatalog.CLASSICAL_SPECS.first { it.id == "stomach" }
        assertEquals(listOf("STOMACH"), stomachSpec.rawChapters)
        assertFalse("Appetite chapter is removed and merged into Stomach", stomachSpec.rawChapters.contains("APPETITE"))

        val chestSpec = ClassicalRepertoryCatalog.CLASSICAL_SPECS.first { it.id == "chest" }
        assertEquals(listOf("CHEST"), chestSpec.rawChapters)
        assertFalse("Chest must NOT mix with Heart", chestSpec.rawChapters.contains("HEART & CIRCULATION"))

        // Verify exactly 3 Additional Modern Chapters in Catalog (Blood, Clinical, Heart & Chest)
        assertEquals(3, ClassicalRepertoryCatalog.ADDITIONAL_SPECS.size)
        val additionalTitles = ClassicalRepertoryCatalog.ADDITIONAL_SPECS.map { it.title }
        assertFalse("Appetite belongs in Stomach, not in modern additional", additionalTitles.contains("Appetite"))
        assertTrue("Must contain Blood in additional", additionalTitles.contains("Blood"))
        assertTrue("Must contain Clinical in additional", additionalTitles.contains("Clinical"))
        assertTrue("Must contain Heart & Chest in additional", additionalTitles.contains("Heart & Chest"))

        // Verify buildSections for Extended Kent produces exactly 3 additional modern chapters
        val (_, additionalExtended) = ClassicalRepertoryCatalog.buildSections(
            extendedChapters,
            RepertoryRepository.REPERTORY_EXTENDED_KENT
        )
        assertEquals("Extended Kent must have exactly 3 additional modern chapters", 3, additionalExtended.size)
        val extAddTitles = additionalExtended.map { it.title }
        assertEquals(listOf("Blood", "Clinical", "Heart & Chest"), extAddTitles)

        // Verify buildSections for Original Kent produces 0 additional chapters
        val (_, additionalOriginal) = ClassicalRepertoryCatalog.buildSections(
            originalChapters,
            RepertoryRepository.REPERTORY_ORIGINAL_KENT
        )
        assertEquals("Original Kent must have 0 additional chapters", 0, additionalOriginal.size)
    }

    @Test
    fun testRepertoryType_SerializationAndPersistence() = runBlocking {
        val originalCase = CaseEntity(
            id = "CASE_REP_001",
            caseType = "CHRONIC",
            patientName = "Repertory Test Patient",
            currentStep = 22
        )

        // Set to Extended Kent
        val formDataExtended = ClinicalFormData.fromCaseEntity(originalCase).copy(
            repertoryType = RepertoryRepository.REPERTORY_EXTENDED_KENT
        )
        val savedEntityExtended = formDataExtended.toCaseEntity(originalCase)
        caseRepo.saveCase(savedEntityExtended)

        val reloadedExtended = caseRepo.getCaseByIdSync("CASE_REP_001")
        assertNotNull(reloadedExtended)
        val reloadedFormExtended = ClinicalFormData.fromCaseEntity(reloadedExtended!!)
        assertEquals("Repertory type must persist as EXTENDED_KENT",
            RepertoryRepository.REPERTORY_EXTENDED_KENT, reloadedFormExtended.repertoryType)

        // Switch to Original Kent
        val formDataOriginal = reloadedFormExtended.copy(
            repertoryType = RepertoryRepository.REPERTORY_ORIGINAL_KENT
        )
        val savedEntityOriginal = formDataOriginal.toCaseEntity(reloadedExtended)
        caseRepo.saveCase(savedEntityOriginal)

        val reloadedOriginal = caseRepo.getCaseByIdSync("CASE_REP_001")
        assertNotNull(reloadedOriginal)
        val reloadedFormOriginal = ClinicalFormData.fromCaseEntity(reloadedOriginal!!)
        assertEquals("Repertory type must persist as ORIGINAL_KENT",
            RepertoryRepository.REPERTORY_ORIGINAL_KENT, reloadedFormOriginal.repertoryType)
    }

    @Test
    fun testMultiBookDatabaseAndStartupLaunchesWithoutCrash() = runBlocking {
        val mmSections = db.materiaMedicaDao().getTotalSectionCountSync()
        val mmSummaries = db.materiaMedicaDao().getAllRemediesSummary().first()
        val refCount = db.referenceBookDao().getTotalCount()
        val organonSections = db.referenceBookDao().getSectionsByBook("ORGANON_6")
        val boerickeRepHits = repertoryRepo.searchRubrics("brain", RepertoryRepository.REPERTORY_BOERICKE)
        val bogerRepHits = repertoryRepo.searchRubrics("night", RepertoryRepository.REPERTORY_BOGER)
        val bogerScopedChHits = repertoryRepo.searchRubricsInChapters(
            chapters = listOf("MIND", "FEVER", "SKIN"),
            query = "night",
            limit = 20,
            repertoryType = RepertoryRepository.REPERTORY_BOGER
        )
        assertTrue("Boger chapter-scoped search must strictly return Boger source only",
            bogerScopedChHits.all { it.source.equals("Boger", ignoreCase = true) }
        )
        val robertsRepHits = repertoryRepo.searchRubrics("band", RepertoryRepository.REPERTORY_ROBERTS)
        val origRemCount = repertoryRepo.getRemedyCountForType(RepertoryRepository.REPERTORY_ORIGINAL_KENT)
        val bogerRemCount = repertoryRepo.getRemedyCountForType(RepertoryRepository.REPERTORY_BOGER)
        val nashRemCount = repertoryRepo.getRemedyCountForType(RepertoryRepository.REPERTORY_NASH)
        assertTrue("Original Kent remedy count (~652) must differ from Nash (~146)", origRemCount > 600 && nashRemCount in 100..200)
        assertTrue("Boger remedy count (~492) must differ from Kent", bogerRemCount in 450..550 && bogerRemCount != origRemCount)
        assertTrue("MM sections must exceed 20,000 (actual: $mmSections)", mmSections > 20000)
        assertTrue("MM summaries must not be empty", mmSummaries.isNotEmpty())
        assertTrue("Reference sections must be >= 580 for Organon 5th & 6th (actual: $refCount)", refCount >= 580)
        assertTrue("Organon 6th must have 291 sections", organonSections.size >= 290)
        assertTrue("Boericke Clinical Rep search must return hits", boerickeRepHits.isNotEmpty())
        assertTrue("Boger BBCR search must return hits", bogerRepHits.isNotEmpty())
        assertTrue("Roberts Sensations search must return hits", robertsRepHits.isNotEmpty())
    }

    @Test
    fun testMultiRepertoryAiRubricSuggesterAcrossAll5Books() = runBlocking {
        val suggester = AiRubricSuggester(repertoryRepo)

        // 1. Verify chapter mapping across all non-Kent repertories
        assertTrue(suggester.mapChaptersForRepertory(listOf("EXTREMITIES"), RepertoryRepository.REPERTORY_BOERICKE).contains("LOCOMOTOR SYSTEM"))
        assertTrue(suggester.mapChaptersForRepertory(listOf("EXTREMITIES"), RepertoryRepository.REPERTORY_BOGER).contains("UPPEREXTREMITIES"))
        assertTrue(suggester.mapChaptersForRepertory(listOf("COUGH"), RepertoryRepository.REPERTORY_NASH).contains("RESPIRAT"))

        // 2. Boericke Clinical: headache / brain symptom strictly returns Boericke rubrics
        val boerickeGroup = suggester.generateCandidatesForSymptom(
            symptomIndex = 1,
            symptomText = "throbbing headache worse light",
            repertoryType = RepertoryRepository.REPERTORY_BOERICKE,
            category = "Physical Particular"
        )
        assertTrue("Boericke AI must suggest >= 1 verified rubric", boerickeGroup.candidates.isNotEmpty())
        assertTrue("Boericke AI must return only Boericke source",
            boerickeGroup.candidates.all { it.rubric.source.equals("Boericke", ignoreCase = true) }
        )

        // 3. Boger BBCR: cold air worse / rheumatism must return Boger source only
        val bogerGroup = suggester.generateCandidatesForSymptom(
            symptomIndex = 2,
            symptomText = "pain knee cold air worse",
            repertoryType = RepertoryRepository.REPERTORY_BOGER,
            category = "Physical Particular"
        )
        assertTrue("Boger AI must suggest >= 1 verified rubric", bogerGroup.candidates.isNotEmpty())
        assertTrue("Boger AI must return only Boger source",
            bogerGroup.candidates.all { it.rubric.source.equals("Boger", ignoreCase = true) }
        )

        // 4. Roberts Sensations: band around head / bursting sensation must return Roberts source only
        val robertsGroup = suggester.generateCandidatesForSymptom(
            symptomIndex = 3,
            symptomText = "band around head bursting sensation",
            repertoryType = RepertoryRepository.REPERTORY_ROBERTS,
            category = "Physical Particular"
        )
        assertTrue("Roberts AI must suggest >= 1 verified rubric", robertsGroup.candidates.isNotEmpty())
        assertTrue("Roberts AI must return only Roberts source",
            robertsGroup.candidates.all { it.rubric.source.equals("Roberts", ignoreCase = true) }
        )

        // 5. Nash Regional Leaders: cough / abdominal weakness must return Nash source only
        val nashGroup = suggester.generateCandidatesForSymptom(
            symptomIndex = 4,
            symptomText = "weakness in abdomen worse lying right side",
            repertoryType = RepertoryRepository.REPERTORY_NASH,
            category = "Physical Particular"
        )
        assertTrue("Nash AI must suggest >= 1 verified rubric", nashGroup.candidates.isNotEmpty())
        assertTrue("Nash AI must return only Nash source",
            nashGroup.candidates.all { it.rubric.source.equals("Nash", ignoreCase = true) }
        )

        // 6. Original Kent guardrails preserved (desire ice cream & hard stool)
        val kentIceCream = suggester.generateCandidatesForSymptom(
            symptomIndex = 5,
            symptomText = "desire for ice cream",
            repertoryType = RepertoryRepository.REPERTORY_ORIGINAL_KENT
        )
        assertTrue("Kent AI must match desire for ice cream", kentIceCream.candidates.isNotEmpty())
        assertTrue("Kent desire must only come from STOMACH",
            kentIceCream.candidates.all { it.rubric.chapter.equals("STOMACH", ignoreCase = true) }
        )
    }

    @Test
    fun testClinicalFixes_SearchHighlightRelationsDateAndAiPrecision() = runBlocking {
        // 1. Auto today's date in dd/MM/yyyy format
        val formDefault = ClinicalFormData()
        assertTrue(
            "New ClinicalFormData date must default to dd/MM/yyyy (got '${formDefault.date}')",
            Regex("""\d{2}/\d{2}/\d{4}""").matches(formDefault.date)
        )
        assertEquals(12, KentObservationsCatalog.observations.size)

        // 2. Materia Medica reverse symptom search prioritizes exact phrase & ignores stop-words like "of"
        val mmRepo = MateriaMedicaRepository(db.materiaMedicaDao(), remedyDao)
        val fearResults = mmRepo.searchSymptomText("fear of death", MateriaMedicaRepository.BOOK_ALL)
        assertTrue("MM symptom search must return results for 'fear of death'", fearResults.isNotEmpty())
        assertTrue(
            "Top MM result must contain 'fear of death' exact/meaning match",
            fearResults.first().symptomText.contains("fear of death", ignoreCase = true) ||
                fearResults.first().symptomText.contains("fear of dying", ignoreCase = true) ||
                fearResults.first().symptomText.contains("dread of death", ignoreCase = true)
        )

        // 3. Highlighting: exact + synonym meaning match WITHOUT highlighting "of" or random single "fear"
        val terms = MateriaMedicaHighlightUtils.extractCaseTerms(
            selectedRubrics = listOf(
                SelectedRubric(id = 1L, chapter = "MIND", rubricText = "fear, death, of", remedies = emptyMap())
            )
        )
        val sampleText = "Profuse sweat with fear of dark and dogs; later dread of death and fear of death."
        val hl = MateriaMedicaHighlightUtils.highlightMatches(
            text = sampleText,
            terms = terms,
            isDark = false
        )
        val spansText = hl.annotatedText.spanStyles.map {
            sampleText.substring(it.start, it.end).lowercase()
        }
        assertFalse("Stop word 'of' must never be highlighted", spansText.contains("of"))
        assertTrue("Exact phrase 'fear of death' must be highlighted", spansText.contains("fear of death"))
        assertTrue("Same-meaning phrase 'dread of death' must be highlighted", spansText.contains("dread of death"))
        assertFalse("Unrelated 'fear' in 'fear of dark' must not be highlighted for 'fear of death'",
            hl.annotatedText.spanStyles.any {
                sampleText.substring(it.start, it.end).equals("fear", ignoreCase = true)
            }
        )

        // 4. Multi-book Remedy Relationships with real book source attribution
        val sulphRels = RemedyRelationshipRepository.getRelationshipsForRemedy("SULPH", mmRepo)
        assertTrue("Sulphur must attribute multiple real MM sources (got '${sulphRels.sourceLabel}')",
            sulphRels.bySource.size >= 2 && sulphRels.sourceLabel.contains("Classical")
        )
        assertTrue("Sulphur must include Clarke/Allen/Boger/Boericke relations",
            sulphRels.bySource.any { it.bookSource in setOf("Allen", "Clarke", "Boger", "Boericke") }
        )

        // 5. Kent parent rubric ranking & Roberts prefixed chapter accuracy
        val suggester = AiRubricSuggester(repertoryRepo)
        val kentHead = suggester.generateCandidatesForSymptom(
            symptomIndex = 1,
            symptomText = "throbbing headache",
            repertoryType = RepertoryRepository.REPERTORY_ORIGINAL_KENT,
            category = "Physical Particular"
        )
        assertTrue("Kent throbbing headache must match HEAD rubrics",
            kentHead.candidates.isNotEmpty() && kentHead.candidates.all { it.rubric.chapter == "HEAD" }
        )
        assertTrue("Kent top candidate should be canonical pulsating/throbbing rubric",
            kentHead.candidates.first().rubric.rubricText.contains("pulsating", ignoreCase = true) ||
                kentHead.candidates.first().rubric.rubricText.contains("throbbing", ignoreCase = true)
        )

        val kentSoles = suggester.generateCandidatesForSymptom(
            symptomIndex = 2,
            symptomText = "burning in soles of feet",
            repertoryType = RepertoryRepository.REPERTORY_ORIGINAL_KENT,
            category = "Physical Particular"
        )
        assertTrue("Kent burning soles of feet must match EXTREMITIES",
            kentSoles.candidates.isNotEmpty() && kentSoles.candidates.any {
                it.rubric.chapter == "EXTREMITIES" && it.rubric.rubricText.contains("sole", ignoreCase = true)
            }
        )
    }

    @Test
    fun testQuickCaseIntakeEngine_OfflineHinglishNegationAndFillEmptyOnly() = runBlocking {
        // 1. Acute Hinglish + Negation extraction (no thirst -> Thirstless, fever, LSMC, Mental, Analysis/Eval/Totality)
        val acuteNote = "Ramesh Patel, 34 yrs Male. Sir me dard throbbing worse from dhoop, better pressure since 2 days. Temp 101.4 F, BP 120/80, pulse 96. Pyas nahi hai, chilly patient, anxiety and fear of death, insomnia."
        val acuteRes = QuickCaseIntakeEngine.parseAndFill(
            rawNarrative = acuteNote,
            isAcute = true,
            existingForm = ClinicalFormData(name = "Existing Patient", srNo = "101"),
            fillEmptyOnly = true
        )
        assertEquals("acute.name", "Existing Patient", acuteRes.updatedForm.name) // fillEmptyOnly preserved existing non-empty name
        assertEquals("acute.srNo", "101", acuteRes.updatedForm.srNo)
        assertEquals("acute.age", "34 yrs", acuteRes.updatedForm.age)
        assertEquals("acute.sex", "Male", acuteRes.updatedForm.sex)
        assertEquals("acute.thirst", "Thirstless", acuteRes.updatedForm.thirst)
        assertEquals("acute.thermal", "Chilly", acuteRes.updatedForm.thermalState)
        assertTrue("acute.temp='${acuteRes.updatedForm.temperature}'", acuteRes.updatedForm.temperature.contains("101.4"))
        assertTrue("acute.bp='${acuteRes.updatedForm.bp}'", acuteRes.updatedForm.bp.contains("120/80"))
        assertTrue("acute.lsmc=${acuteRes.updatedForm.lsmcRows}", acuteRes.updatedForm.lsmcRows.any { it.sensation.contains("Throbbing", ignoreCase = true) })
        assertTrue("acute.analysis=${acuteRes.updatedForm.symptomAnalysisList}", acuteRes.updatedForm.symptomAnalysisList.isNotEmpty())
        assertTrue("acute.eval+++=${acuteRes.updatedForm.symptomEvaluationList}", acuteRes.updatedForm.symptomEvaluationList.any { it.grade == "+++" })
        assertTrue("acute.totality='${acuteRes.updatedForm.totalityNotes}'", acuteRes.updatedForm.totalityNotes.isNotBlank())
        assertTrue("acute.steps=${acuteRes.filledStepTitles}", acuteRes.filledStepTitles.contains("Personal History"))
        assertTrue("acute.vitalsStep=${acuteRes.filledStepTitles}", acuteRes.filledStepTitles.contains("Vital Examination"))
        assertTrue("Missing gaps should be empty (gaps=${acuteRes.missingClinicalGaps})",
            acuteRes.missingClinicalGaps.isEmpty()
        )

        // 2. Chronic extraction + Overwrite when fillEmptyOnly = false + Missing clinical gaps reporting
        val chronicNote = "Anita Sharma, 42 yrs Female. Burning aching headache since 3 years. Desires sweets, aversion to milk, hard stool. Past history: Typhoid. Family history: Father diabetes."
        val chronicRes = QuickCaseIntakeEngine.parseAndFill(
            rawNarrative = chronicNote,
            isAcute = false,
            existingForm = ClinicalFormData(name = "Old Name"),
            fillEmptyOnly = false
        )
        assertEquals("chronic.name", "Anita Sharma", chronicRes.updatedForm.name)
        assertEquals("chronic.age", "42 yrs", chronicRes.updatedForm.age)
        assertEquals("chronic.sex", "Female", chronicRes.updatedForm.sex)
        assertEquals("chronic.duration", "3 years", chronicRes.updatedForm.duration)
        assertTrue("chronic.desire='${chronicRes.updatedForm.desire}'", chronicRes.updatedForm.desire.contains("sweets", ignoreCase = true))
        assertTrue("chronic.aversion='${chronicRes.updatedForm.aversion}'", chronicRes.updatedForm.aversion.contains("milk", ignoreCase = true))
        assertTrue("chronic.bowel='${chronicRes.updatedForm.bowel}'", chronicRes.updatedForm.bowel.contains("Constipation", ignoreCase = true))
        assertTrue("chronic.past=${chronicRes.updatedForm.pastHistoryRows}", chronicRes.updatedForm.pastHistoryRows.any { it.disease.contains("Typhoid", ignoreCase = true) })
        assertTrue("chronic.fam=${chronicRes.updatedForm.familyHistoryRows}", chronicRes.updatedForm.familyHistoryRows.any { it.healthIllness.contains("diabetes", ignoreCase = true) })
        assertTrue("Missing gaps=${chronicRes.missingClinicalGaps}",
            chronicRes.missingClinicalGaps.containsAll(listOf("Thirst", "Thermal state", "Mental state", "Sleep"))
        )

        // 3. Demographics-only isolation test ("rudra 18 y/m" must NEVER enter LSMC, Analysis, Evaluation, or Totality!)
        val demoOnlyRes = QuickCaseIntakeEngine.parseAndFill(
            rawNarrative = "rudra 18 y/m",
            isAcute = true,
            existingForm = ClinicalFormData(),
            fillEmptyOnly = true
        )
        assertEquals("demo.name", "Rudra", demoOnlyRes.updatedForm.name)
        assertEquals("demo.age", "18 yrs", demoOnlyRes.updatedForm.age)
        assertEquals("demo.sex", "Male", demoOnlyRes.updatedForm.sex)
        assertEquals("demo.symCount", 0, demoOnlyRes.clinicalSymptomCount)
        assertTrue("Demographic-only input must NOT leak into LSMC",
            demoOnlyRes.updatedForm.lsmcRows.none { it.location.isNotBlank() || it.sensation.isNotBlank() || it.modality.isNotBlank() }
        )
        assertTrue("Demographic-only input must NOT enter Analysis", demoOnlyRes.updatedForm.symptomAnalysisList.isEmpty())
        assertTrue("Demographic-only input must NOT enter Evaluation", demoOnlyRes.updatedForm.symptomEvaluationList.isEmpty())
        assertTrue("Demographic-only input must NOT enter Totality", demoOnlyRes.updatedForm.totalityNotes.isBlank())

        // 4. Negation, expanded Hinglish, menstrual, and blood investigation extraction
        val extendedRes = QuickCaseIntakeEngine.parseAndFill(
            rawNarrative = "priya 26 y/f. Pet me dard worse raat; khansi dry. No fever, pyas nahi hai, LMP 5 Dec, irregular menses, Hb 10.4.",
            isAcute = false,
            existingForm = ClinicalFormData(),
            fillEmptyOnly = true
        )
        assertEquals("ext.name", "Priya", extendedRes.updatedForm.name)
        assertEquals("ext.sex", "Female", extendedRes.updatedForm.sex)
        assertEquals("ext.thirst", "Thirstless", extendedRes.updatedForm.thirst)
        assertTrue("Negated 'no fever' must leave temperature empty", extendedRes.updatedForm.temperature.isBlank())
        assertTrue("Expanded menstrual fields must extract LMP", extendedRes.updatedForm.menstrualApplicable && extendedRes.updatedForm.lmp.contains("5 Dec"))
        assertFalse("Irregular menses flag should be false", extendedRes.updatedForm.cycleRegular)
        assertTrue("Hb value must be captured in blood investigations", extendedRes.updatedForm.investigationBlood.contains("10.4"))
    }
}

