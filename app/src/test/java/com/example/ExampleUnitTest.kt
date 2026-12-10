package com.example

import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.data.FamilyHistoryRow
import com.example.data.FollowUpVisitItem
import com.example.data.KentHierarchyHelper
import com.example.data.KentObservationsCatalog
import com.example.data.LsmcRow
import com.example.data.MateriaMedicaEntity
import com.example.data.MateriaMedicaRepository
import com.example.data.PastHistoryRow
import com.example.data.RemedyRelationshipRepository
import com.example.data.RepertoryRepository
import com.example.data.SelectedRubric
import com.example.data.SymptomAnalysisItem
import com.example.data.SymptomEvaluationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleUnitTest {

    @Test
    fun testClinicalFormDataRoundTrip() {
        val form = ClinicalFormData(
            srNo = "101",
            opdCaseNo = "OPD-2026/045",
            name = "John Doe",
            date = "2026-09-10",
            age = "34",
            sex = "Male",
            qualification = "B.Tech",
            religion = "Universal",
            occupation = "Engineer",
            address = "123 Clinic Road",
            maritalStatus = "Married",
            acuteOdp = "Sudden onset after cold exposure",
            lsmcRows = listOf(
                LsmcRow(location = "Throat right", sensation = "Stitching", modality = "< Cold drinks", concomitant = "Chilly sweat")
            ),
            pastHistoryRows = listOf(
                PastHistoryRow(no = "1", disease = "Typhoid", duration = "3 weeks", treatment = "Allopathic")
            ),
            familyHistoryRows = listOf(
                FamilyHistoryRow(no = "1", relationship = "Father", healthIllness = "Hypertension", aliveDead = "Alive")
            ),
            symptomAnalysisList = listOf(
                SymptomAnalysisItem(symptomText = "Thirst for cold water", type = "Physical General", frequency = "Common")
            ),
            symptomEvaluationList = listOf(
                SymptomEvaluationItem(symptomText = "Thirst for cold water", grade = "+++", type = "Physical General", frequency = "Common")
            ),
            menstrualApplicable = false,
            obstetricApplicable = false,
            predominantMiasm = "Psoric",
            prescribedRemedy = "ACON",
            prescribedRemedyFullName = "Aconitum Napellus"
        )

        val caseEntity = form.toCaseEntity(CaseEntity(caseType = "ACUTE"))
        val restored = ClinicalFormData.fromCaseEntity(caseEntity)

        assertEquals("101", restored.srNo)
        assertEquals("OPD-2026/045", restored.opdCaseNo)
        assertEquals("John Doe", restored.name)
        assertEquals("Engineer", restored.occupation)
        assertEquals("Throat right — Stitching (< Cold drinks)", ClinicalFormData.formatChiefComplaintSummary(caseEntity))
        assertEquals(1, restored.lsmcRows.size)
        assertEquals("Throat right", restored.lsmcRows[0].location)
        assertEquals("Stitching", restored.lsmcRows[0].sensation)
        assertEquals(1, restored.pastHistoryRows.size)
        assertEquals("Typhoid", restored.pastHistoryRows[0].disease)
        assertEquals(1, restored.familyHistoryRows.size)
        assertEquals("Father", restored.familyHistoryRows[0].relationship)
        assertEquals(1, restored.symptomAnalysisList.size)
        assertEquals(1, restored.symptomEvaluationList.size)
        assertEquals("+++", restored.symptomEvaluationList[0].grade)
        assertFalse(restored.menstrualApplicable)
        assertFalse(restored.obstetricApplicable)
        assertEquals("ACON", restored.prescribedRemedy)
        assertEquals("Aconitum Napellus", restored.prescribedRemedyFullName)
    }

    @Test
    fun testKentHierarchyAndSelectedRubricSerialization() {
        assertEquals("+++", KentHierarchyHelper.suggestedEvaluationGrade("Physical Particular", "Uncommon"))
        assertEquals("++", KentHierarchyHelper.suggestedEvaluationGrade("Mental General", "Common"))
        assertEquals("++", KentHierarchyHelper.suggestedEvaluationGrade("Physical General", "Common"))
        assertEquals("+", KentHierarchyHelper.suggestedEvaluationGrade("Physical Particular", "Common"))

        val form = ClinicalFormData(
            mentalLifeSpan = "Consolation agg. during sadness",
            thermalState = "Chilly",
            desire = "Salt",
            lsmcRows = listOf(LsmcRow(location = "Head", sensation = "Hammering", modality = "< Sun"))
        )
        val extracted = KentHierarchyHelper.extractSymptomsFromForm(form)
        assertTrue(extracted.any { it.type == "Mental General" })
        assertTrue(extracted.any { it.type == "Physical General" && it.symptomText.contains("Chilly") })
        assertTrue(extracted.any { it.type == "Physical Particular" && it.frequency == "Uncommon" })

        val quick = KentHierarchyHelper.extractQuickNoteSymptoms("dhoop me sir dard, namak pasand, gussa")
        assertEquals(3, quick.size)
        assertEquals("Mental General", quick[2].type)

        val rub = SelectedRubric(
            id = 99L,
            chapter = "MIND",
            rubricText = "CONSOLATION — agg.",
            remedies = mapOf("nat-m" to 3, "sep" to 2),
            evaluationGrade = "+++",
            symptomType = "Mental General",
            isEliminating = true
        )
        assertEquals(3, rub.weight)
        assertEquals("MG", rub.shortType)

        val roundTrip = RepertoryRepository.parseSelectedRubrics(
            RepertoryRepository.serializeSelectedRubrics(listOf(rub))
        )
        assertEquals(1, roundTrip.size)
        assertEquals("+++", roundTrip[0].evaluationGrade)
        assertEquals("Mental General", roundTrip[0].symptomType)
        assertTrue(roundTrip[0].isEliminating)
    }

    @Test
    fun testRemedyRelationshipsAndFollowUpTimeline() {
        val bellRels = RemedyRelationshipRepository.getStaticRelationships("Bell.")
        assertTrue(bellRels.complementary.contains("CALC"))
        assertTrue(bellRels.antidotes.contains("CAMPH"))

        val (apisRhusConflict, msg) = RemedyRelationshipRepository.checkInimicalConflict("Apis", "Rhus-t")
        assertTrue(apisRhusConflict)
        assertTrue(msg != null && msg.contains("inimical", ignoreCase = true))

        val (bellCalcConflict, _) = RemedyRelationshipRepository.checkInimicalConflict("Bell", "Calc")
        assertFalse(bellCalcConflict)

        val parsed = RemedyRelationshipRepository.parseBoerickeRelationships(
            listOf(
                MateriaMedicaEntity(
                    id = 1L,
                    remedyAbbreviation = "nux-v",
                    remedyFullName = "Nux Vomica",
                    section = "Relationship",
                    symptomText = "Complementary: Sulphur; Sepia.\nInimical: Zinc.\nAntidotes: Coff; Ignat."
                )
            )
        )
        assertTrue(parsed.complementary.contains("SULPH"))
        assertTrue(parsed.inimical.contains("ZINC"))
        assertTrue(parsed.antidotes.contains("COFF"))

        assertEquals(12, KentObservationsCatalog.observations.size)
        val obs11 = KentObservationsCatalog.getById(11)
        assertTrue(obs11 != null && obs11.title.contains("Old symptoms", ignoreCase = true))

        val visit = FollowUpVisitItem(
            date = "10 Dec 2026",
            symptoms = "Old skin eruption briefly returned; joint pain 80% better",
            kentObservationId = 11,
            improvementStatus = "Hering's Law of Cure",
            secondPrescriptionAction = "Wait & Watch (Sac Lac)",
            remedy = "SAC-L",
            potency = "30C"
        )
        val form = ClinicalFormData(followUpVisits = listOf(visit))
        val saved = form.toCaseEntity(CaseEntity(caseType = "CHRONIC"))
        val restored = ClinicalFormData.fromCaseEntity(saved)
        assertEquals(1, restored.followUpVisits.size)
        assertEquals(11, restored.followUpVisits[0].kentObservationId)
        assertEquals("Wait & Watch (Sac Lac)", restored.followUpVisits[0].secondPrescriptionAction)
    }

    @Test
    fun testMultiBookRepertoryMateriaAndDurationOfAction() {
        assertEquals(6, RepertoryRepository.ALL_REPERTORY_OPTIONS.size)
        assertFalse(RepertoryRepository.ALL_REPERTORY_OPTIONS.any { it.key == RepertoryRepository.REPERTORY_ALL_BOOKS })
        assertTrue(RepertoryRepository.repertoryDisplayTitle(RepertoryRepository.REPERTORY_ORIGINAL_KENT).contains("Original Kent", ignoreCase = true))
        assertFalse(RepertoryRepository.repertoryDisplayTitle(RepertoryRepository.REPERTORY_ORIGINAL_KENT).contains("Publicum", ignoreCase = true))
        assertEquals("Boericke", RepertoryRepository.sourceForRepertoryType(RepertoryRepository.REPERTORY_BOERICKE))
        assertEquals("Boger", RepertoryRepository.sourceForRepertoryType(RepertoryRepository.REPERTORY_BOGER))
        assertEquals("Roberts", RepertoryRepository.sourceForRepertoryType(RepertoryRepository.REPERTORY_ROBERTS))
        assertEquals("Nash", RepertoryRepository.sourceForRepertoryType(RepertoryRepository.REPERTORY_NASH))
        assertEquals(null, RepertoryRepository.sourceForRepertoryType(RepertoryRepository.REPERTORY_ALL_BOOKS))
        assertTrue(RepertoryRepository.repertoryDisplayTitle(RepertoryRepository.REPERTORY_BOGER).contains("Boger"))

        assertEquals(5, MateriaMedicaRepository.ALL_BOOKS.size)
        assertTrue(MateriaMedicaRepository.bookDisplayTitle(MateriaMedicaRepository.BOOK_ALLEN).contains("Allen"))
        assertTrue(MateriaMedicaRepository.bookDisplayTitle(MateriaMedicaRepository.BOOK_CLARKE).contains("Clarke"))
        assertTrue(MateriaMedicaRepository.bookDisplayTitle(MateriaMedicaRepository.BOOK_KENT).contains("Kent"))

        val aconDur = RemedyRelationshipRepository.getDurationForRemedy("Aconite")
        val sulphDur = RemedyRelationshipRepository.getDurationForRemedy("Sulphur")
        assertTrue(aconDur != null && aconDur.approxWeeks == 0)
        assertTrue(sulphDur != null && sulphDur.approxWeeks == 5)
        assertTrue(RemedyRelationshipRepository.getAllDurationProfiles().size >= 120)

        val todayFmt = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
        val caution = RemedyRelationshipRepository.checkRepetitionTimingCaution("Sulphur", todayFmt)
        assertTrue(caution != null && caution.contains("SULPH"))

        assertTrue(RemedyRelationshipRepository.matchesPolarityFilter("Ars", "CHILLY"))
        assertFalse(RemedyRelationshipRepository.matchesPolarityFilter("Puls", "CHILLY"))
        assertTrue(RemedyRelationshipRepository.matchesPolarityFilter("Puls", "HOT"))
        assertTrue(RemedyRelationshipRepository.matchesPolarityFilter("Puls", "THIRSTLESS"))
        assertTrue(RemedyRelationshipRepository.matchesPolarityFilter("Lach", "LEFT"))
        assertTrue(RemedyRelationshipRepository.matchesPolarityFilter("Lyc", "RIGHT"))
    }
}
