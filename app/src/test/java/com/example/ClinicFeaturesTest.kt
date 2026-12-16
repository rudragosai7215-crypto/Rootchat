package com.example

import com.example.data.CaseAttachment
import com.example.data.CaseEntity
import com.example.data.ClinicProfileDetails
import com.example.data.ClinicalFormData
import com.example.data.CompassAggDuration
import com.example.data.CompassHeringDirection
import com.example.data.CompassResponsePattern
import com.example.data.CompassSeverity
import com.example.data.FollowUpBucket
import com.example.data.FollowUpQueueHelper
import com.example.data.KentReactionCompass
import com.example.data.MateriaMedicaRepository
import com.example.data.PatientHistoryHelper
import com.example.data.RemedyRelationshipRepository
import com.example.data.VisualMateriaMedicaCatalog
import com.example.data.WhatsAppShareHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClinicFeaturesTest {

    @Test
    fun whatsappPhoneNormalizationHandlesIndianAndInternational() {
        assertEquals("919876543210", WhatsAppShareHelper.normalizePhoneForWhatsApp("9876543210"))
        assertEquals("919876543210", WhatsAppShareHelper.normalizePhoneForWhatsApp("09876543210"))
        assertEquals("919876543210", WhatsAppShareHelper.normalizePhoneForWhatsApp("+91 98765-43210"))
        assertEquals("15552345678", WhatsAppShareHelper.normalizePhoneForWhatsApp("+1 (555) 234-5678"))
        assertEquals("", WhatsAppShareHelper.normalizePhoneForWhatsApp("123"))
    }

    @Test
    fun clinicalFormDataRoundTripsPhoneAttachmentsAndFollowUpFlag() {
        val form = ClinicalFormData(
            name = "Aarav Patel",
            phone = "9876543210",
            address = "Ahmedabad",
            attachments = listOf(
                CaseAttachment(
                    id = "att1",
                    filePath = "/data/user/0/test/img1.jpg",
                    category = "Skin / Lesion",
                    stage = "Before",
                    note = "Forearm patch",
                    capturedDate = "14/12/2026"
                )
            ),
            followUpDate = "21/12/2026",
            followUpCompleted = true
        )
        val base = CaseEntity(id = "c1", caseType = "ACUTE")
        val saved = form.toCaseEntity(base)
        val restored = ClinicalFormData.fromCaseEntity(saved)

        assertEquals("9876543210", restored.phone)
        assertEquals("Ahmedabad", restored.address)
        assertEquals(1, restored.attachments.size)
        assertEquals("Before", restored.attachments.first().stage)
        assertEquals("Forearm patch", restored.attachments.first().note)
        assertTrue(restored.followUpCompleted)
    }

    @Test
    fun patientHistoryMatchesByNormalizedPhoneFirst() {
        val c1 = ClinicalFormData(name = "Aarav", phone = "+91 98765 43210")
            .toCaseEntity(CaseEntity(id = "c1", caseType = "ACUTE", dateModified = 100L))
        val c2 = ClinicalFormData(name = "Aarav Patel", phone = "9876543210")
            .toCaseEntity(CaseEntity(id = "c2", caseType = "CHRONIC", dateModified = 200L))
        val cOther = ClinicalFormData(name = "Aarav", phone = "9123456780")
            .toCaseEntity(CaseEntity(id = "c3", caseType = "ACUTE", dateModified = 300L))

        val matches = PatientHistoryHelper.findMatchingPatientCases(
            targetPhone = "09876543210",
            targetName = "Aarav",
            excludeCaseId = "c2",
            allCases = listOf(c1, c2, cOther)
        )
        assertEquals(1, matches.size)
        assertEquals("c1", matches.first().id)

        val groups = PatientHistoryHelper.buildPatientGroups(listOf(c1, c2, cOther))
        assertEquals(2, groups.size)
    }

    @Test
    fun followUpQueueCategorizesBucketsAndSkipsDone() {
        val todayStr = FollowUpQueueHelper.addDaysFormatted(0)
        val pastStr = FollowUpQueueHelper.addDaysFormatted(-2)
        val futureStr = FollowUpQueueHelper.addDaysFormatted(5)

        val dueToday = ClinicalFormData(name = "Today Patient", followUpDate = todayStr, followUpCompleted = false)
            .toCaseEntity(CaseEntity(id = "t1", caseType = "ACUTE", prescribedRemedy = "ACON"))
        val overdue = ClinicalFormData(name = "Past Patient", followUpDate = pastStr, followUpCompleted = false)
            .toCaseEntity(CaseEntity(id = "o1", caseType = "CHRONIC", prescribedRemedy = "SULPH"))
        val upcoming = ClinicalFormData(name = "Future Patient", followUpDate = futureStr, followUpCompleted = false)
            .toCaseEntity(CaseEntity(id = "u1", caseType = "ACUTE", prescribedRemedy = "BELL"))
        val completed = ClinicalFormData(name = "Done Patient", followUpDate = todayStr, followUpCompleted = true)
            .toCaseEntity(CaseEntity(id = "d1", caseType = "ACUTE", prescribedRemedy = "PULS"))

        val queue = FollowUpQueueHelper.buildFollowUpQueue(listOf(dueToday, overdue, upcoming, completed))
        assertEquals(3, queue.size)
        assertEquals(FollowUpBucket.OVERDUE, queue[0].bucket)
        assertEquals(FollowUpBucket.TODAY, queue[1].bucket)
        assertEquals(FollowUpBucket.UPCOMING, queue[2].bucket)
        assertFalse(queue.any { it.caseEntity.id == "d1" })
    }

    @Test
    fun whatsappRxMessageContainsRxAndClinicDetails() {
        val form = ClinicalFormData(
            name = "Meera Shah",
            age = "29",
            sex = "Female",
            phone = "9876543210",
            prescribedRemedyFullName = "Pulsatilla Nigricans",
            potency = "200C",
            dose = "4 pills",
            repetition = "BD x 5 days",
            followUpDate = "21/12/2026"
        )
        val entity = form.toCaseEntity(CaseEntity(id = "m1", caseType = "ACUTE", clinicianName = "Rudra"))
        val msg = WhatsAppShareHelper.buildPatientRxWhatsAppText(
            caseEntity = entity,
            form = form,
            clinicDetails = ClinicProfileDetails(clinicName = "Aarogya Clinic", qualification = "BHMS", regNo = "12345"),
            clinicianName = "Rudra"
        )
        assertTrue(msg.contains("Aarogya Clinic"))
        assertTrue(msg.contains("Pulsatilla Nigricans 200C"))
        assertTrue(msg.contains("21/12/2026"))
    }

    @Test
    fun visualAtlasSabinaDemoInvariants() {
        val entry = VisualMateriaMedicaCatalog.SABINA_DEMO
        assertEquals("Sabina", entry.name)
        assertEquals("SABIN", entry.abbreviation)
        assertEquals(4, entry.metadataRows.size)
        assertEquals(listOf("Botanical Name", "Common Name", "Family", "Prover"), entry.metadataRows.map { it.label })
        assertEquals(5, entry.pins.size)
        assertEquals(listOf(0L, 2_840L, 5_680L, 8_360L, 12_520L), entry.pins.map { it.startMs })
        assertTrue(entry.pins.all { it.startMs < entry.durationMs && it.xPercent in 0f..1f && it.yPercent in 0f..1f })
        assertEquals(4, entry.opdQuestions.size)
        assertEquals(4, entry.modalityRows.size)
        assertEquals(5, entry.differentials.size)
        assertTrue(entry.memoryHook.isNotBlank())
        assertEquals(4, entry.keyKentRubrics.size)
        assertEquals(2, entry.examMcqs.size)
        assertTrue(entry.particularsByRegion.containsKey("Male & Skin"))
        assertEquals(4, entry.relationGroups.size)

        assertEquals(entry, VisualMateriaMedicaCatalog.findRemedy("SABIN"))
        assertEquals(entry, VisualMateriaMedicaCatalog.findRemedy("Sabina"))
        assertTrue(VisualMateriaMedicaCatalog.ALL_REMEDIES.contains(entry))
        assertTrue(VisualMateriaMedicaCatalog.searchSymptoms("sacrum pubes").isNotEmpty())
        assertEquals("RootChart", MateriaMedicaRepository.BOOK_ROOTCHART)

        val serialized = listOf(
            entry.name,
            entry.abbreviation,
            entry.opdChairCue,
            entry.ruleOutTrap,
            entry.pathogenesisSummary,
            entry.opdStory,
            entry.shareSummary
        ).joinToString(" ")
        listOf("Boericke", "Allen", "Kent", "Clarke", "Boger", "rubric", "demo").forEach { forbidden ->
            assertFalse("Unexpected external label $forbidden", serialized.contains(forbidden, ignoreCase = true))
        }
    }

    @Test
    fun followUpCompassSequenceAndPotencyGuardsWorkAccurately() {
        // 1. Reaction Compass correctness (NEVER misclassify Unchanged/No-Agg as Kent #5)
        val noResp = KentReactionCompass.resolve(
            CompassAggDuration.NONE,
            CompassResponsePattern.UNCHANGED_WORSE,
            CompassHeringDirection.NORMAL,
            hasNewSymptoms = false
        )
        assertEquals(0, noResp.observationId)

        val obs8 = KentReactionCompass.resolve(
            CompassAggDuration.NONE,
            CompassResponsePattern.OVERSENSITIVE,
            CompassHeringDirection.NORMAL,
            hasNewSymptoms = false
        )
        assertEquals(8, obs8.observationId)

        val obs11 = KentReactionCompass.resolve(
            CompassAggDuration.SHORT_SHARP,
            CompassResponsePattern.RAPID_BETTER,
            CompassHeringDirection.OUTWARD_OLD_SYMPTOMS,
            hasNewSymptoms = false
        )
        assertEquals(11, obs11.observationId)
        assertEquals(CompassSeverity.CURATIVE, obs11.severity)

        val obs12 = KentReactionCompass.resolve(
            CompassAggDuration.NONE,
            CompassResponsePattern.RAPID_BETTER,
            CompassHeringDirection.INWARD_VITAL_ORGANS,
            hasNewSymptoms = false
        )
        assertEquals(12, obs12.observationId)
        assertEquals(CompassSeverity.DANGER, obs12.severity)

        // 2. Smart Remedy + Potency Resolver & Inimical Check
        val rhus = RemedyRelationshipRepository.resolveInputRemedyAndPotency("Rhus Tox 200C")
        assertEquals("RHUS-T", rhus.canonicalAbbr)
        assertEquals("200C", rhus.potency)
        assertFalse(rhus.isSacLac)

        val sl = RemedyRelationshipRepository.resolveInputRemedyAndPotency("Sac Lac")
        assertTrue(sl.isSacLac)

        val lm = RemedyRelationshipRepository.resolveInputRemedyAndPotency("Sulphur LM1")
        assertEquals("SULPH", lm.canonicalAbbr)
        assertTrue(lm.isLmScale)

        val (inimicalFound, _) = RemedyRelationshipRepository.checkInimicalConflict("Apis Mel 200C", "Rhus Tox 1M")
        assertTrue(inimicalFound)

        // 3. Duration caution respects Acute & LM potencies, warns on early chronic centesimal repeat
        val todayStr = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date())
        assertNull(RemedyRelationshipRepository.checkRepetitionTimingCaution("Sulphur", todayStr, potency = "LM1", isAcute = false))
        assertNull(RemedyRelationshipRepository.checkRepetitionTimingCaution("Sulphur", todayStr, potency = "30C", isAcute = true))
        assertNotNull(RemedyRelationshipRepository.checkRepetitionTimingCaution("Sulphur", todayStr, potency = "200C", isAcute = false))

        // 4. Cross-Case Patient Linking finds previous patient remedy by phone
        val priorCase = CaseEntity(
            id = "c-old",
            caseType = "CHRONIC",
            patientName = "Meera Shah",
            patientContact = "9876543210",
            caseDate = "04/12/2026",
            prescribedRemedy = "APIS",
            dateModified = 1000L
        )
        val currentForm = ClinicalFormData(name = "Meera Shah", phone = "+91 9876543210")
        val linked = RemedyRelationshipRepository.findPreviousPatientRemedy("c-new", currentForm, listOf(priorCase))
        assertNotNull(linked)
        assertEquals("APIS", linked?.remedyAbbr)
    }
}
