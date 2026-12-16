package com.example.data

import org.json.JSONArray
import org.json.JSONObject

// -------------------------------------------------------------------------------------------------
// Nested Sub-Models for Rich Clinical Case Taking
// -------------------------------------------------------------------------------------------------

data class LsmcRow(
    val location: String = "",
    val sensation: String = "",
    val modality: String = "",
    val concomitant: String = ""
)

data class PastHistoryRow(
    val no: String = "1",
    val disease: String = "",
    val duration: String = "",
    val treatment: String = ""
)

data class FamilyHistoryRow(
    val no: String = "1",
    val relationship: String = "",
    val healthIllness: String = "",
    val aliveDead: String = ""
)

data class SymptomAnalysisItem(
    val symptomText: String = "",
    val type: String = "Physical General", // Mental General, Mental Particular, Physical General, Physical Particular
    val frequency: String = "Common" // Common, Uncommon
)

data class SymptomEvaluationItem(
    val symptomText: String = "",
    val grade: String = "+", // +, ++, +++
    val type: String = "Physical General",
    val frequency: String = "Common"
) {
    fun displayLabel(): String {
        return "$symptomText $grade ($type, $frequency)"
    }
}

data class FollowUpVisitItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val date: String = "",
    val symptoms: String = "",
    val kentObservationId: Int = 0, // 0 = unset, 1..12 = Kent's 12 Observations
    val improvementStatus: String = "",
    val secondPrescriptionAction: String = "",
    val remedy: String = "",
    val potency: String = "",
    val notes: String = "",
    val heringDirection: String = "" // "CURATIVE", "WARN", "DANGER", "NEUTRAL"
)

data class KentObservationInfo(
    val id: Int,
    val title: String,
    val prognosis: String,
    val secondPrescriptionAction: String,
    val clinicalGuidance: String
)

enum class CompassAggDuration(val label: String) {
    NONE("None"),
    SHORT_SHARP("Short & Sharp"),
    LONG_SLOW("Long & Slow"),
    LONG_DECLINING("Long & Declining")
}

enum class CompassResponsePattern(val label: String) {
    RAPID_BETTER("Rapid / Steady Better"),
    GENERALS_BETTER_CHIEF_SAME("Generals Better, Chief Same"),
    BETTER_THEN_LATE_DECLINE("Better First → Late Decline"),
    BETTER_THEN_SHORT_RELAPSE("Better First → Short Relapse"),
    UNCHANGED_WORSE("Unchanged / Worse"),
    OVERSENSITIVE("Oversensitive (Reacts to every dose)")
}

enum class CompassHeringDirection(val label: String) {
    NORMAL("Normal"),
    OUTWARD_OLD_SYMPTOMS("Old Symptoms Back / Outward"),
    INWARD_VITAL_ORGANS("Shifted Inward (Vital Organs)")
}

enum class CompassSeverity {
    CURATIVE,
    NEUTRAL,
    WARN,
    DANGER
}

data class KentCompassResult(
    val observationId: Int,
    val title: String,
    val prognosis: String,
    val actionText: String,
    val guidance: String,
    val severity: CompassSeverity,
    val heringBadge: String
)

object KentReactionCompass {
    fun resolve(
        agg: CompassAggDuration,
        resp: CompassResponsePattern,
        dir: CompassHeringDirection,
        hasNewSymptoms: Boolean
    ): KentCompassResult {
        val obsId = when {
            dir == CompassHeringDirection.INWARD_VITAL_ORGANS -> 12
            resp == CompassResponsePattern.OVERSENSITIVE -> 8
            dir == CompassHeringDirection.OUTWARD_OLD_SYMPTOMS &&
                resp != CompassResponsePattern.UNCHANGED_WORSE -> 11
            hasNewSymptoms && (resp == CompassResponsePattern.UNCHANGED_WORSE ||
                resp == CompassResponsePattern.BETTER_THEN_LATE_DECLINE) -> 10
            hasNewSymptoms -> 9
            agg == CompassAggDuration.LONG_DECLINING -> 1
            agg == CompassAggDuration.LONG_SLOW -> 2
            agg == CompassAggDuration.SHORT_SHARP &&
                (resp == CompassResponsePattern.RAPID_BETTER ||
                    resp == CompassResponsePattern.GENERALS_BETTER_CHIEF_SAME) -> 3
            resp == CompassResponsePattern.BETTER_THEN_SHORT_RELAPSE -> 6
            resp == CompassResponsePattern.BETTER_THEN_LATE_DECLINE -> 5
            agg == CompassAggDuration.NONE &&
                (resp == CompassResponsePattern.RAPID_BETTER ||
                    resp == CompassResponsePattern.GENERALS_BETTER_CHIEF_SAME) -> 4
            resp == CompassResponsePattern.UNCHANGED_WORSE -> 0
            else -> 7
        }
        return fromObservationId(obsId)
    }

    fun fromObservationId(obsId: Int): KentCompassResult {
        if (obsId <= 0) {
            return KentCompassResult(
                observationId = 0,
                title = "No response yet / Insufficient remedy",
                prognosis = "Re-evaluate",
                actionText = "Re-check totality & obstacles",
                guidance = "No amelioration and no aggravation: check maintaining cause or re-take totality.",
                severity = CompassSeverity.WARN,
                heringBadge = "Review"
            )
        }
        val info = KentObservationsCatalog.getById(obsId)
            ?: return fromObservationId(0)
        val severity = when (obsId) {
            1, 10, 12 -> CompassSeverity.DANGER
            2, 3, 4, 11 -> CompassSeverity.CURATIVE
            5, 6, 8, 9 -> CompassSeverity.WARN
            else -> CompassSeverity.NEUTRAL
        }
        val badge = when (severity) {
            CompassSeverity.CURATIVE -> "Curative ✓"
            CompassSeverity.DANGER -> "Danger !"
            CompassSeverity.WARN -> "Caution"
            CompassSeverity.NEUTRAL -> "Stable"
        }
        return KentCompassResult(
            observationId = info.id,
            title = info.title,
            prognosis = info.prognosis,
            actionText = info.secondPrescriptionAction,
            guidance = info.clinicalGuidance,
            severity = severity,
            heringBadge = badge
        )
    }
}

object KentObservationsCatalog {
    fun todayDateFormatted(): String =
        java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date())

    val observations: List<KentObservationInfo> = listOf(
        KentObservationInfo(1, "Prolonged aggravation, then steady decline", "Grave / Unfavorable", "Antidote immediately", "Vitality is depleted or potency is too high for structural pathology. Antidote and step down to a low or LM potency."),
        KentObservationInfo(2, "Long aggravation with slow improvement", "Guarded / Slow recovery", "Wait & watch", "Vitality is sluggish but reacting positively. Do not repeat or disturb the curative response."),
        KentObservationInfo(3, "Quick, short, sharp aggravation then rapid improvement", "Ideal / Excellent", "Wait & watch (Sac Lac)", "Classic sign of an exact constitutional similimum with strong vitality. Let the remedy act undisturbed."),
        KentObservationInfo(4, "Amelioration without any aggravation", "Favorable (Exact match)", "Wait & watch", "Potency matched patient susceptibility cleanly, typical in acute or functional states. Hold repetition while improving."),
        KentObservationInfo(5, "Amelioration first, followed by late aggravation", "Unfavorable / Partial", "Re-evaluate / New similimum", "Indicates a superficial similimum or advanced incurable pathology with palliative response only."),
        KentObservationInfo(6, "Too short relief of symptoms", "Partial similimum or antidote interference", "Check obstacles or change remedy", "Check for antidoting habits (coffee, camphor, mint) or maintaining cause; if absent, re-take totality."),
        KentObservationInfo(7, "Full symptom relief without structural cure", "Palliative (End-organ limits)", "Supportive care / Wait & watch", "Patient has reached structural ceiling; gently maintain comfort without over-prescribing."),
        KentObservationInfo(8, "Proves every remedy (oversensitive)", "Idiosyncratic hypersensitivity", "Step down potency / Sac Lac", "Extreme nervous susceptibility causes provings to every dose. Use single olfactory doses or LM potencies."),
        KentObservationInfo(9, "Action of medicine upon provers", "Medicinal proving reaction", "Stop repetition & observe", "New remedy symptoms appear without clinical benefit; allow medicinal action to subside."),
        KentObservationInfo(10, "New symptoms appear after remedy", "Wrong direction (Unfavorable)", "Re-case-take & antidote", "Remedy was not truly similar (unless old forgotten symptoms are returning under Hering's Law)."),
        KentObservationInfo(11, "Old symptoms reappear in reverse order", "Curative (Hering's Law)", "Wait & watch (Sac Lac)", "True healing from within outward and most recent to oldest. Never interrupt or repeat the remedy."),
        KentObservationInfo(12, "Symptoms shift inward toward vital organs", "Dangerous / Metastasis", "Antidote immediately", "Superficial complaints cleared while heart, lungs, or mind worsened; antidote immediately.")
    )

    fun getById(id: Int): KentObservationInfo? = observations.firstOrNull { it.id == id }
}

// -------------------------------------------------------------------------------------------------
// Complete High-Level Clinical State for Acute & Chronic
// -------------------------------------------------------------------------------------------------

data class ClinicalFormData(
    // 1. Identification
    val srNo: String = "",
    val opdCaseNo: String = "",
    val name: String = "",
    val date: String = KentObservationsCatalog.todayDateFormatted(),
    val age: String = "",
    val sex: String = "",
    val qualification: String = "",
    val religion: String = "",
    val occupation: String = "",
    val phone: String = "",
    val address: String = "",
    val maritalStatus: String = "Single",

    // 2. Chief Complaints
    // Acute: LSMC 4-column table with O.D.P.
    val lsmcRows: List<LsmcRow> = listOf(LsmcRow()),
    val acuteOdp: String = "",
    // Chronic: Single chief complaint + separate ODP + HPC narrative
    val chronicChiefComplaint: String = "",
    val onset: String = "",
    val duration: String = "",
    val progress: String = "",
    val hpcNarrative: String = "",

    // 3. Associated Complaints
    val associatedComplaints: String = "",

    // Chronic History Tables
    val pastHistoryRows: List<PastHistoryRow> = listOf(PastHistoryRow(no = "1")),
    val familyHistoryRows: List<FamilyHistoryRow> = listOf(FamilyHistoryRow(no = "1")),

    // 4 / 8. Personal History (15 individual fields)
    val appetite: String = "",
    val thirst: String = "",
    val desire: String = "",
    val aversion: String = "",
    val urine: String = "",
    val bowel: String = "",
    val perspiration: String = "",
    val sleep: String = "",
    val dream: String = "",
    val thermalState: String = "Ambithermal", // Chilly, Hot, Ambithermal
    val tendencyTo: String = "",
    val addiction: String = "",
    val allergy: String = "",
    val milestones: String = "",
    val vaccinations: String = "",

    // Vital Examination
    val temperature: String = "",
    val pulse: String = "",
    val rr: String = "",
    val bp: String = "",

    // Menstrual History (if applicable)
    val menstrualApplicable: Boolean = false,
    val menarche: String = "",
    val lmp: String = "",
    val cycleRegular: Boolean = true, // Regular / Irregular toggle
    val menstrualDuration: String = "",
    val characterOfMenses: String = "",
    val flowAndQuantity: String = "",
    val menstrualColour: String = "",
    val menstrualOdour: String = "",
    val concomitantBefore: String = "",
    val concomitantBeginning: String = "",
    val concomitantDuring: String = "",
    val concomitantAfter: String = "",
    val leucorrhoeaCharacter: String = "",
    val leucorrhoeaOccurrence: String = "",
    val leucorrhoeaPain: String = "",

    // Obstetric History (if applicable)
    val obstetricApplicable: Boolean = false,
    val gpal: String = "",

    // General Physical Examination (10 fields)
    val consciousness: String = "",
    val height: String = "",
    val weight: String = "",
    val built: String = "",
    val skin: String = "",
    val conjunctiva: String = "",
    val nails: String = "",
    val tongue: String = "",
    val teeth: String = "",
    val lymphNodes: String = "",

    // Systemic Examination (4 systems)
    val respiratorySystem: String = "",
    val cardiovascularSystem: String = "",
    val gastrointestinalSystem: String = "",
    val centralNervousSystem: String = "",

    // Investigation (4 labeled free-text sections)
    val investigationBlood: String = "",
    val investigationUrine: String = "",
    val investigationRadiology: String = "",
    val investigationOther: String = "",

    // Diagnosis
    val provisionalDiagnosis: String = "",
    val finalDiagnosis: String = "",

    // Observation (clinician's observation)
    val clinicianObservation: String = "",

    // Mental & Life Span (patient's account)
    val mentalLifeSpan: String = "",

    // Miasmatic Evaluation (Chronic)
    val predominantMiasm: String = "Psoric", // Psoric, Sycotic, Syphilitic, Tubercular, Mixed
    val miasmaticNotes: String = "",

    // Analysis & Evaluation of Symptoms
    val symptomAnalysisList: List<SymptomAnalysisItem> = emptyList(),
    val symptomEvaluationList: List<SymptomEvaluationItem> = emptyList(),

    // Totality of Symptoms & Repertory Selection
    val totalityNotes: String = "",
    val repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT,

    // Prescription
    val prescribedRemedy: String = "",
    val prescribedRemedyFullName: String = "",
    val potency: String = "",
    val dose: String = "",
    val repetition: String = "",
    val instructions: String = "",

    // Examination Attachments (Skin, Tongue, Eye, Lab Reports)
    val attachments: List<CaseAttachment> = emptyList(),

    // Management & Follow up
    val managementAdvices: String = "",
    val followUpApplicable: Boolean = false,
    val followUpCompleted: Boolean = false,
    val followUpDate: String = "",
    val followUpCurrentSymptoms: String = "",
    val followUpImprovementStatus: String = "",
    val followUpNextPrescription: String = "",
    val followUpVisits: List<FollowUpVisitItem> = emptyList()
) {
    fun toCaseEntity(base: CaseEntity): CaseEntity {
        // Build JSON representation for extended / table structures
        val identJson = JSONObject().apply {
            put("srNo", srNo)
            put("opdCaseNo", opdCaseNo)
            put("qualification", qualification)
            put("religion", religion)
            put("occupation", occupation)
            put("maritalStatus", maritalStatus)
            put("phone", phone)
            put("address", address)
        }

        val lsmcArray = JSONArray()
        for (r in lsmcRows) {
            lsmcArray.put(JSONObject().apply {
                put("l", r.location)
                put("s", r.sensation)
                put("m", r.modality)
                put("c", r.concomitant)
            })
        }

        val pastArray = JSONArray()
        for (p in pastHistoryRows) {
            pastArray.put(JSONObject().apply {
                put("no", p.no)
                put("d", p.disease)
                put("dur", p.duration)
                put("t", p.treatment)
            })
        }

        val famArray = JSONArray()
        for (f in familyHistoryRows) {
            famArray.put(JSONObject().apply {
                put("no", f.no)
                put("rel", f.relationship)
                put("hi", f.healthIllness)
                put("ad", f.aliveDead)
            })
        }

        val personalJson = JSONObject().apply {
            put("appetite", appetite)
            put("thirst", thirst)
            put("desire", desire)
            put("aversion", aversion)
            put("urine", urine)
            put("bowel", bowel)
            put("perspiration", perspiration)
            put("sleep", sleep)
            put("dream", dream)
            put("thermal", thermalState)
            put("tendencyTo", tendencyTo)
            put("addiction", addiction)
            put("allergy", allergy)
            put("milestones", milestones)
            put("vaccinations", vaccinations)
        }

        val vitalsJson = JSONObject().apply {
            put("temp", temperature)
            put("pulse", pulse)
            put("rr", rr)
            put("bp", bp)
        }

        val femaleJson = JSONObject().apply {
            put("mApp", menstrualApplicable)
            put("menarche", menarche)
            put("lmp", lmp)
            put("cycleReg", cycleRegular)
            put("dur", menstrualDuration)
            put("char", characterOfMenses)
            put("flow", flowAndQuantity)
            put("colour", menstrualColour)
            put("odour", menstrualOdour)
            put("concomBefore", concomitantBefore)
            put("concomBegin", concomitantBeginning)
            put("concomDuring", concomitantDuring)
            put("concomAfter", concomitantAfter)
            put("leucoChar", leucorrhoeaCharacter)
            put("leucoOcc", leucorrhoeaOccurrence)
            put("leucoPain", leucorrhoeaPain)
            put("obsApp", obstetricApplicable)
            put("gpal", gpal)
        }

        val clinicalExamJson = JSONObject().apply {
            put("conscious", consciousness)
            put("height", height)
            put("weight", weight)
            put("built", built)
            put("skin", skin)
            put("conjunctiva", conjunctiva)
            put("nails", nails)
            put("tongue", tongue)
            put("teeth", teeth)
            put("lymph", lymphNodes)
            put("resp", respiratorySystem)
            put("cvs", cardiovascularSystem)
            put("gis", gastrointestinalSystem)
            put("cns", centralNervousSystem)
            put("invBlood", investigationBlood)
            put("invUrine", investigationUrine)
            put("invRad", investigationRadiology)
            put("invOther", investigationOther)
            put("obs", clinicianObservation)
            put("attachments", CaseAttachment.toJsonArray(attachments))
        }

        val analysisArray = JSONArray()
        for (a in symptomAnalysisList) {
            analysisArray.put(JSONObject().apply {
                put("s", a.symptomText)
                put("t", a.type)
                put("f", a.frequency)
            })
        }

        val evaluationArray = JSONArray()
        for (e in symptomEvaluationList) {
            evaluationArray.put(JSONObject().apply {
                put("s", e.symptomText)
                put("g", e.grade)
                put("t", e.type)
                put("f", e.frequency)
            })
        }

        val totalityJson = JSONObject().apply {
            put("analysis", analysisArray)
            put("evaluation", evaluationArray)
            put("notes", totalityNotes)
            put("repertoryType", repertoryType)
        }

        val visitsArray = JSONArray()
        for (v in followUpVisits) {
            visitsArray.put(JSONObject().apply {
                put("id", v.id)
                put("date", v.date)
                put("symptoms", v.symptoms)
                put("obsId", v.kentObservationId)
                put("status", v.improvementStatus)
                put("action", v.secondPrescriptionAction)
                put("remedy", v.remedy)
                put("potency", v.potency)
                put("notes", v.notes)
            })
        }

        val followUpJson = JSONObject().apply {
            put("fuApp", followUpApplicable)
            put("fuDone", followUpCompleted)
            put("date", followUpDate)
            put("symptoms", followUpCurrentSymptoms)
            put("status", followUpImprovementStatus)
            put("nextRx", followUpNextPrescription)
            put("advice", managementAdvices)
            put("visits", visitsArray)
        }

        val hpiCombined = if (base.caseType == "ACUTE") {
            acuteOdp
        } else {
            JSONObject().apply {
                put("onset", onset)
                put("duration", duration)
                put("progress", progress)
                put("narrative", hpcNarrative)
            }.toString()
        }

        val diagnosisCombined = if (finalDiagnosis.isNotBlank()) {
            "Provisional: $provisionalDiagnosis | Final: $finalDiagnosis"
        } else {
            provisionalDiagnosis
        }

        val chiefComplaintData = if (base.caseType == "ACUTE") {
            if (lsmcRows.isNotEmpty()) {
                lsmcArray.toString()
            } else ""
        } else {
            chronicChiefComplaint
        }

        val combinedContact = when {
            phone.isNotBlank() && address.isNotBlank() -> "$phone · $address"
            phone.isNotBlank() -> phone
            else -> address
        }

        return base.copy(
            patientName = name,
            patientAge = age,
            patientGender = sex,
            patientContact = combinedContact,
            patientOccupation = identJson.toString(),
            caseDate = date,
            chiefComplaint = chiefComplaintData,
            hpi = hpiCombined,
            etiology = associatedComplaints,
            lsmcLocation = lsmcRows.firstOrNull()?.location ?: "",
            lsmcSensation = lsmcRows.firstOrNull()?.sensation ?: "",
            lsmcModality = lsmcRows.firstOrNull()?.modality ?: "",
            lsmcConcomitant = lsmcRows.firstOrNull()?.concomitant ?: "",
            mentalSymptoms = mentalLifeSpan,
            physicalGenerals = "Thermal: $thermalState | Appetite: $appetite | Thirst: $thirst",
            thermalState = thermalState,
            thirstState = thirst,
            cravingsAversions = "Desire: $desire | Aversion: $aversion",
            pastHistory = pastArray.toString(),
            familyHistory = famArray.toString(),
            personalHistory = personalJson.toString(),
            femaleHistory = femaleJson.toString(),
            miasmaticEvaluation = predominantMiasm,
            miasmaticNotes = miasmaticNotes,
            clinicalExamination = clinicalExamJson.toString(),
            vitals = vitalsJson.toString(),
            clinicalDiagnosis = diagnosisCombined,
            totalitySymptomNotes = totalityJson.toString(),
            prescribedRemedy = prescribedRemedy,
            prescribedRemedyFullName = prescribedRemedyFullName,
            potency = potency,
            dose = dose,
            repetition = repetition,
            instructions = instructions,
            followUpDate = followUpDate,
            followUpNotes = followUpJson.toString()
        )
    }

    companion object {
        fun fromCaseEntity(caseEntity: CaseEntity): ClinicalFormData {
            var srNo = ""
            var opdCaseNo = ""
            var qualification = ""
            var religion = ""
            var occupation = if (caseEntity.patientOccupation.startsWith("{")) "" else caseEntity.patientOccupation
            var maritalStatus = "Single"
            var phone = ""
            var address = caseEntity.patientContact

            if (caseEntity.patientOccupation.startsWith("{")) {
                try {
                    val obj = JSONObject(caseEntity.patientOccupation)
                    srNo = obj.optString("srNo", "")
                    opdCaseNo = obj.optString("opdCaseNo", "")
                    qualification = obj.optString("qualification", "")
                    religion = obj.optString("religion", "")
                    occupation = obj.optString("occupation", "")
                    maritalStatus = obj.optString("maritalStatus", "Single")
                    phone = obj.optString("phone", "")
                    val addr = obj.optString("address", "")
                    if (addr.isNotBlank() || phone.isNotBlank()) {
                        address = addr
                    }
                } catch (_: Exception) {}
            }
            if (phone.isBlank()) {
                val pMatch = Regex("(?:\\+?\\d{1,3}[-\\s]?)?(?:0)?[6-9]\\d{9}").find(caseEntity.patientContact)
                if (pMatch != null) phone = pMatch.value.trim()
            }

            // Chief complaint & LSMC rows
            val lsmcList = mutableListOf<LsmcRow>()
            var chronicChiefComplaint = ""
            if (caseEntity.caseType == "ACUTE") {
                if (caseEntity.chiefComplaint.startsWith("[")) {
                    try {
                        val arr = JSONArray(caseEntity.chiefComplaint)
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            lsmcList.add(
                                LsmcRow(
                                    location = o.optString("l", ""),
                                    sensation = o.optString("s", ""),
                                    modality = o.optString("m", ""),
                                    concomitant = o.optString("c", "")
                                )
                            )
                        }
                    } catch (_: Exception) {}
                }
                if (lsmcList.isEmpty()) {
                    lsmcList.add(
                        LsmcRow(
                            location = caseEntity.lsmcLocation,
                            sensation = caseEntity.lsmcSensation,
                            modality = caseEntity.lsmcModality,
                            concomitant = caseEntity.lsmcConcomitant
                        )
                    )
                }
            } else {
                chronicChiefComplaint = caseEntity.chiefComplaint
            }

            // ODP / HPC
            var acuteOdp = ""
            var onset = ""
            var duration = ""
            var progress = ""
            var hpcNarrative = ""
            if (caseEntity.caseType == "ACUTE") {
                acuteOdp = caseEntity.hpi
            } else {
                if (caseEntity.hpi.startsWith("{")) {
                    try {
                        val obj = JSONObject(caseEntity.hpi)
                        onset = obj.optString("onset", "")
                        duration = obj.optString("duration", "")
                        progress = obj.optString("progress", "")
                        hpcNarrative = obj.optString("narrative", "")
                    } catch (_: Exception) {
                        hpcNarrative = caseEntity.hpi
                    }
                } else {
                    hpcNarrative = caseEntity.hpi
                }
            }

            // Past History Rows
            val pastList = mutableListOf<PastHistoryRow>()
            if (caseEntity.pastHistory.startsWith("[")) {
                try {
                    val arr = JSONArray(caseEntity.pastHistory)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        pastList.add(
                            PastHistoryRow(
                                no = o.optString("no", "${i + 1}"),
                                disease = o.optString("d", ""),
                                duration = o.optString("dur", ""),
                                treatment = o.optString("t", "")
                            )
                        )
                    }
                } catch (_: Exception) {}
            }
            if (pastList.isEmpty()) {
                pastList.add(PastHistoryRow(no = "1", disease = caseEntity.pastHistory))
            }

            // Family History Rows
            val famList = mutableListOf<FamilyHistoryRow>()
            if (caseEntity.familyHistory.startsWith("[")) {
                try {
                    val arr = JSONArray(caseEntity.familyHistory)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        famList.add(
                            FamilyHistoryRow(
                                no = o.optString("no", "${i + 1}"),
                                relationship = o.optString("rel", ""),
                                healthIllness = o.optString("hi", ""),
                                aliveDead = o.optString("ad", "")
                            )
                        )
                    }
                } catch (_: Exception) {}
            }
            if (famList.isEmpty()) {
                famList.add(FamilyHistoryRow(no = "1", healthIllness = caseEntity.familyHistory))
            }

            // Personal History
            var appetite = ""
            var thirst = caseEntity.thirstState
            var desire = ""
            var aversion = ""
            var urine = ""
            var bowel = ""
            var perspiration = ""
            var sleep = ""
            var dream = ""
            var thermalState = if (caseEntity.thermalState.isNotBlank()) caseEntity.thermalState else "Ambithermal"
            var tendencyTo = ""
            var addiction = ""
            var allergy = ""
            var milestones = ""
            var vaccinations = ""

            if (caseEntity.personalHistory.startsWith("{")) {
                try {
                    val obj = JSONObject(caseEntity.personalHistory)
                    appetite = obj.optString("appetite", "")
                    thirst = obj.optString("thirst", thirst)
                    desire = obj.optString("desire", "")
                    aversion = obj.optString("aversion", "")
                    urine = obj.optString("urine", "")
                    bowel = obj.optString("bowel", "")
                    perspiration = obj.optString("perspiration", "")
                    sleep = obj.optString("sleep", "")
                    dream = obj.optString("dream", "")
                    thermalState = obj.optString("thermal", thermalState)
                    tendencyTo = obj.optString("tendencyTo", "")
                    addiction = obj.optString("addiction", "")
                    allergy = obj.optString("allergy", "")
                    milestones = obj.optString("milestones", "")
                    vaccinations = obj.optString("vaccinations", "")
                } catch (_: Exception) {}
            }

            // Vitals
            var temp = ""
            var pulse = ""
            var rr = ""
            var bp = ""
            if (caseEntity.vitals.startsWith("{")) {
                try {
                    val obj = JSONObject(caseEntity.vitals)
                    temp = obj.optString("temp", "")
                    pulse = obj.optString("pulse", "")
                    rr = obj.optString("rr", "")
                    bp = obj.optString("bp", "")
                } catch (_: Exception) {}
            } else if (caseEntity.vitals.isNotBlank()) {
                bp = caseEntity.vitals
            }

            // Menstrual / Obstetric
            var menstrualApplicable = false
            var menarche = ""
            var lmp = ""
            var cycleRegular = true
            var menstrualDuration = ""
            var characterOfMenses = ""
            var flowAndQuantity = ""
            var menstrualColour = ""
            var menstrualOdour = ""
            var concomBefore = ""
            var concomBegin = ""
            var concomDuring = ""
            var concomAfter = ""
            var leucoChar = ""
            var leucoOcc = ""
            var leucoPain = ""
            var obstetricApplicable = false
            var gpal = ""

            if (caseEntity.femaleHistory.startsWith("{")) {
                try {
                    val obj = JSONObject(caseEntity.femaleHistory)
                    menstrualApplicable = obj.optBoolean("mApp", false)
                    menarche = obj.optString("menarche", "")
                    lmp = obj.optString("lmp", "")
                    cycleRegular = obj.optBoolean("cycleReg", true)
                    menstrualDuration = obj.optString("dur", "")
                    characterOfMenses = obj.optString("char", "")
                    flowAndQuantity = obj.optString("flow", "")
                    menstrualColour = obj.optString("colour", "")
                    menstrualOdour = obj.optString("odour", "")
                    concomBefore = obj.optString("concomBefore", "")
                    concomBegin = obj.optString("concomBegin", "")
                    concomDuring = obj.optString("concomDuring", "")
                    concomAfter = obj.optString("concomAfter", "")
                    leucoChar = obj.optString("leucoChar", "")
                    leucoOcc = obj.optString("leucoOcc", "")
                    leucoPain = obj.optString("leucoPain", "")
                    obstetricApplicable = obj.optBoolean("obsApp", false)
                    gpal = obj.optString("gpal", "")
                } catch (_: Exception) {}
            }

            // Physical / Systemic Examination / Observation
            var consciousness = ""
            var height = ""
            var weight = ""
            var built = ""
            var skin = ""
            var conjunctiva = ""
            var nails = ""
            var tongue = ""
            var teeth = ""
            var lymphNodes = ""
            var respiratorySystem = ""
            var cardiovascularSystem = ""
            var gastrointestinalSystem = ""
            var centralNervousSystem = ""
            var investigationBlood = ""
            var investigationUrine = ""
            var investigationRadiology = ""
            var investigationOther = ""
            var clinicianObservation = ""
            var attachments = emptyList<CaseAttachment>()

            if (caseEntity.clinicalExamination.startsWith("{")) {
                try {
                    val obj = JSONObject(caseEntity.clinicalExamination)
                    consciousness = obj.optString("conscious", "")
                    height = obj.optString("height", "")
                    weight = obj.optString("weight", "")
                    built = obj.optString("built", "")
                    skin = obj.optString("skin", "")
                    conjunctiva = obj.optString("conjunctiva", "")
                    nails = obj.optString("nails", "")
                    tongue = obj.optString("tongue", "")
                    teeth = obj.optString("teeth", "")
                    lymphNodes = obj.optString("lymph", "")
                    respiratorySystem = obj.optString("resp", "")
                    cardiovascularSystem = obj.optString("cvs", "")
                    gastrointestinalSystem = obj.optString("gis", "")
                    centralNervousSystem = obj.optString("cns", "")
                    investigationBlood = obj.optString("invBlood", "")
                    investigationUrine = obj.optString("invUrine", "")
                    investigationRadiology = obj.optString("invRad", "")
                    investigationOther = obj.optString("invOther", "")
                    clinicianObservation = obj.optString("obs", "")
                    attachments = CaseAttachment.fromJsonArray(obj.optJSONArray("attachments"))
                } catch (_: Exception) {}
            } else if (caseEntity.clinicalExamination.isNotBlank()) {
                clinicianObservation = caseEntity.clinicalExamination
            }

            // Diagnosis
            var provisionalDiagnosis = caseEntity.clinicalDiagnosis
            var finalDiagnosis = ""
            if (caseEntity.clinicalDiagnosis.contains("Provisional:")) {
                val parts = caseEntity.clinicalDiagnosis.split("|")
                provisionalDiagnosis = parts.getOrNull(0)?.replace("Provisional:", "")?.trim() ?: ""
                finalDiagnosis = parts.getOrNull(1)?.replace("Final:", "")?.trim() ?: ""
            }

            // Analysis / Evaluation / Totality
            val analysisList = mutableListOf<SymptomAnalysisItem>()
            val evaluationList = mutableListOf<SymptomEvaluationItem>()
            var totalityNotes = ""
            var repertoryType = RepertoryRepository.REPERTORY_ORIGINAL_KENT

            if (caseEntity.totalitySymptomNotes.startsWith("{")) {
                try {
                    val obj = JSONObject(caseEntity.totalitySymptomNotes)
                    val aArr = obj.optJSONArray("analysis")
                    if (aArr != null) {
                        for (i in 0 until aArr.length()) {
                            val o = aArr.getJSONObject(i)
                            analysisList.add(
                                SymptomAnalysisItem(
                                    symptomText = o.optString("s", ""),
                                    type = o.optString("t", "Physical General"),
                                    frequency = o.optString("f", "Common")
                                )
                            )
                        }
                    }
                    val eArr = obj.optJSONArray("evaluation")
                    if (eArr != null) {
                        for (i in 0 until eArr.length()) {
                            val o = eArr.getJSONObject(i)
                            evaluationList.add(
                                SymptomEvaluationItem(
                                    symptomText = o.optString("s", ""),
                                    grade = o.optString("g", "+"),
                                    type = o.optString("t", "Physical General"),
                                    frequency = o.optString("f", "Common")
                                )
                            )
                        }
                    }
                    totalityNotes = obj.optString("notes", "")
                    repertoryType = obj.optString("repertoryType", RepertoryRepository.REPERTORY_ORIGINAL_KENT)
                } catch (_: Exception) {}
            } else {
                totalityNotes = caseEntity.totalitySymptomNotes
            }

            // Follow-up
            var followUpApplicableExplicit = false
            var followUpCompleted = false
            var followUpCurrentSymptoms = ""
            var followUpImprovementStatus = ""
            var followUpNextPrescription = ""
            var managementAdvices = ""
            val followUpVisits = mutableListOf<FollowUpVisitItem>()
            if (caseEntity.followUpNotes.startsWith("{")) {
                try {
                    val obj = JSONObject(caseEntity.followUpNotes)
                    followUpApplicableExplicit = obj.optBoolean("fuApp", false)
                    followUpCompleted = obj.optBoolean("fuDone", false)
                    followUpCurrentSymptoms = obj.optString("symptoms", "")
                    followUpImprovementStatus = obj.optString("status", "")
                    followUpNextPrescription = obj.optString("nextRx", "")
                    managementAdvices = obj.optString("advice", "")
                    val vArr = obj.optJSONArray("visits")
                    if (vArr != null) {
                        for (i in 0 until vArr.length()) {
                            val vo = vArr.getJSONObject(i)
                            followUpVisits.add(
                                FollowUpVisitItem(
                                    id = vo.optString("id", java.util.UUID.randomUUID().toString()),
                                    date = vo.optString("date", ""),
                                    symptoms = vo.optString("symptoms", ""),
                                    kentObservationId = vo.optInt("obsId", 0),
                                    improvementStatus = vo.optString("status", ""),
                                    secondPrescriptionAction = vo.optString("action", ""),
                                    remedy = vo.optString("remedy", ""),
                                    potency = vo.optString("potency", ""),
                                    notes = vo.optString("notes", "")
                                )
                            )
                        }
                    }
                } catch (_: Exception) {}
            } else {
                followUpCurrentSymptoms = caseEntity.followUpNotes
            }

            return ClinicalFormData(
                srNo = srNo,
                opdCaseNo = opdCaseNo,
                name = caseEntity.patientName,
                date = caseEntity.caseDate.ifBlank { KentObservationsCatalog.todayDateFormatted() },
                age = caseEntity.patientAge,
                sex = caseEntity.patientGender,
                qualification = qualification,
                religion = religion,
                occupation = occupation,
                phone = phone,
                address = address,
                maritalStatus = maritalStatus,
                lsmcRows = if (lsmcList.isEmpty()) listOf(LsmcRow()) else lsmcList,
                acuteOdp = acuteOdp,
                chronicChiefComplaint = chronicChiefComplaint,
                onset = onset,
                duration = duration,
                progress = progress,
                hpcNarrative = hpcNarrative,
                associatedComplaints = caseEntity.etiology,
                pastHistoryRows = if (pastList.isEmpty()) listOf(PastHistoryRow(no = "1")) else pastList,
                familyHistoryRows = if (famList.isEmpty()) listOf(FamilyHistoryRow(no = "1")) else famList,
                appetite = appetite,
                thirst = thirst,
                desire = desire,
                aversion = aversion,
                urine = urine,
                bowel = bowel,
                perspiration = perspiration,
                sleep = sleep,
                dream = dream,
                thermalState = thermalState,
                tendencyTo = tendencyTo,
                addiction = addiction,
                allergy = allergy,
                milestones = milestones,
                vaccinations = vaccinations,
                temperature = temp,
                pulse = pulse,
                rr = rr,
                bp = bp,
                menstrualApplicable = menstrualApplicable,
                menarche = menarche,
                lmp = lmp,
                cycleRegular = cycleRegular,
                menstrualDuration = menstrualDuration,
                characterOfMenses = characterOfMenses,
                flowAndQuantity = flowAndQuantity,
                menstrualColour = menstrualColour,
                menstrualOdour = menstrualOdour,
                concomitantBefore = concomBefore,
                concomitantBeginning = concomBegin,
                concomitantDuring = concomDuring,
                concomitantAfter = concomAfter,
                leucorrhoeaCharacter = leucoChar,
                leucorrhoeaOccurrence = leucoOcc,
                leucorrhoeaPain = leucoPain,
                obstetricApplicable = obstetricApplicable,
                gpal = gpal,
                consciousness = consciousness,
                height = height,
                weight = weight,
                built = built,
                skin = skin,
                conjunctiva = conjunctiva,
                nails = nails,
                tongue = tongue,
                teeth = teeth,
                lymphNodes = lymphNodes,
                respiratorySystem = respiratorySystem,
                cardiovascularSystem = cardiovascularSystem,
                gastrointestinalSystem = gastrointestinalSystem,
                centralNervousSystem = centralNervousSystem,
                investigationBlood = investigationBlood,
                investigationUrine = investigationUrine,
                investigationRadiology = investigationRadiology,
                investigationOther = investigationOther,
                provisionalDiagnosis = provisionalDiagnosis,
                finalDiagnosis = finalDiagnosis,
                clinicianObservation = clinicianObservation,
                mentalLifeSpan = caseEntity.mentalSymptoms,
                predominantMiasm = if (caseEntity.miasmaticEvaluation.isNotBlank()) caseEntity.miasmaticEvaluation else "Psoric",
                miasmaticNotes = caseEntity.miasmaticNotes,
                symptomAnalysisList = analysisList,
                symptomEvaluationList = evaluationList,
                totalityNotes = totalityNotes,
                repertoryType = repertoryType,
                prescribedRemedy = caseEntity.prescribedRemedy,
                prescribedRemedyFullName = caseEntity.prescribedRemedyFullName,
                potency = caseEntity.potency,
                dose = caseEntity.dose,
                repetition = caseEntity.repetition,
                instructions = caseEntity.instructions,
                attachments = attachments,
                managementAdvices = managementAdvices,
                followUpApplicable = followUpApplicableExplicit || followUpVisits.isNotEmpty() || caseEntity.followUpDate.isNotBlank() || followUpCurrentSymptoms.isNotBlank() || followUpNextPrescription.isNotBlank(),
                followUpCompleted = followUpCompleted,
                followUpDate = caseEntity.followUpDate,
                followUpCurrentSymptoms = followUpCurrentSymptoms,
                followUpImprovementStatus = followUpImprovementStatus,
                followUpNextPrescription = followUpNextPrescription,
                followUpVisits = followUpVisits
            )
        }

        fun formatChiefComplaintSummary(caseEntity: CaseEntity): String {
            val raw = caseEntity.chiefComplaint.trim()
            if (raw.isBlank()) return ""
            if (!raw.startsWith("[")) return raw
            return try {
                val arr = JSONArray(raw)
                val parts = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val loc = o.optString("l", "").trim()
                    val sens = o.optString("s", "").trim()
                    val mod = o.optString("m", "").trim()
                    val conc = o.optString("c", "").trim()
                    val item = buildString {
                        if (loc.isNotBlank()) append(loc)
                        if (sens.isNotBlank()) {
                            if (isNotEmpty()) append(" — ")
                            append(sens)
                        }
                        if (mod.isNotBlank()) {
                            if (isNotEmpty()) append(" ")
                            append("($mod)")
                        }
                        if (conc.isNotBlank() && isEmpty()) {
                            append(conc)
                        }
                    }.trim()
                    if (item.isNotBlank()) parts.add(item)
                }
                parts.joinToString("; ")
            } catch (_: Exception) {
                ""
            }
        }
    }
}

object KentHierarchyHelper {
    val ALL_TYPES = listOf(
        "Mental General",
        "Mental Particular",
        "Physical General",
        "Physical Particular"
    )

    fun suggestedEvaluationGrade(type: String, frequency: String): String {
        if (frequency.equals("Uncommon", ignoreCase = true)) return "+++"
        if (type.equals("Mental General", ignoreCase = true) ||
            type.equals("Physical General", ignoreCase = true)
        ) {
            return "++"
        }
        return "+"
    }

    fun gradeWeight(grade: String): Int = when (grade.trim()) {
        "+++" -> 3
        "++" -> 2
        else -> 1
    }

    fun typePriority(type: String): Int = when (type) {
        "Mental General" -> 4
        "Physical General" -> 3
        "Mental Particular" -> 2
        "Physical Particular" -> 1
        else -> 0
    }

    fun shortTypeTag(type: String): String = when (type) {
        "Mental General" -> "MG"
        "Mental Particular" -> "MP"
        "Physical General" -> "PG"
        else -> "PP"
    }

    fun sortEvaluationsByHierarchy(items: List<SymptomEvaluationItem>): List<SymptomEvaluationItem> {
        return items.sortedWith(
            compareByDescending<SymptomEvaluationItem> { gradeWeight(it.grade) }
                .thenByDescending { typePriority(it.type) }
        )
    }

    fun extractSymptomsFromForm(form: ClinicalFormData): List<SymptomAnalysisItem> {
        val out = mutableListOf<SymptomAnalysisItem>()
        val seen = mutableSetOf<String>()

        fun addItem(text: String, type: String, freq: String) {
            val clean = text.trim()
            val key = clean.lowercase()
            if (clean.length >= 3 && seen.add(key)) {
                out.add(SymptomAnalysisItem(symptomText = clean, type = type, frequency = freq))
            }
        }

        // 1. Mental state & personality
        if (form.mentalLifeSpan.isNotBlank()) {
            form.mentalLifeSpan.split('\n', ';').map { it.trim() }.filter { it.length >= 4 }.take(3).forEach { line ->
                val isUncommon = line.contains("<") || line.contains(">") ||
                    line.contains("consol", ignoreCase = true) || line.contains("alone", ignoreCase = true)
                addItem(line, "Mental General", if (isUncommon) "Uncommon" else "Common")
            }
        }

        // 2. Physical Generals (Thermal, Thirst, Desires, Aversions, Sleep, Sweat)
        if (form.thermalState.equals("Chilly", ignoreCase = true) || form.thermalState.equals("Hot", ignoreCase = true)) {
            addItem("Thermal state: ${form.thermalState}", "Physical General", "Common")
        }
        if (form.thirst.isNotBlank()) {
            val isUncommon = form.thirst.contains("thirstless", ignoreCase = true) || form.thirst.contains("small", ignoreCase = true)
            addItem("Thirst: ${form.thirst.trim()}", "Physical General", if (isUncommon) "Uncommon" else "Common")
        }
        if (form.desire.isNotBlank()) {
            addItem("Desires: ${form.desire.trim()}", "Physical General", "Uncommon")
        }
        if (form.aversion.isNotBlank()) {
            addItem("Aversion: ${form.aversion.trim()}", "Physical General", "Uncommon")
        }
        if (form.perspiration.isNotBlank()) {
            addItem("Perspiration: ${form.perspiration.trim()}", "Physical General", "Common")
        }
        if (form.sleep.isNotBlank()) {
            addItem("Sleep: ${form.sleep.trim()}", "Physical General", "Common")
        }

        // 3. Acute LSMC rows
        form.lsmcRows.forEach { row ->
            val summary = buildString {
                if (row.location.isNotBlank()) append(row.location.trim())
                if (row.sensation.isNotBlank()) {
                    if (isNotEmpty()) append(" — ")
                    append(row.sensation.trim())
                }
                if (row.modality.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append("(${row.modality.trim()})")
                }
            }.trim()
            if (summary.isNotBlank()) {
                val hasModality = row.modality.isNotBlank() || row.concomitant.isNotBlank()
                addItem(summary, "Physical Particular", if (hasModality) "Uncommon" else "Common")
            }
            if (row.concomitant.isNotBlank()) {
                addItem("Concomitant: ${row.concomitant.trim()}", "Physical General", "Uncommon")
            }
        }

        // 4. Chronic chief complaint & associated
        if (form.chronicChiefComplaint.isNotBlank()) {
            form.chronicChiefComplaint.split('\n', ';').map { it.trim() }.filter { it.length >= 4 }.take(3).forEach { line ->
                val isUncommon = line.contains("<") || line.contains(">")
                addItem(line, "Physical Particular", if (isUncommon) "Uncommon" else "Common")
            }
        }
        if (form.associatedComplaints.isNotBlank()) {
            addItem(form.associatedComplaints.trim(), "Physical Particular", "Common")
        }

        return out
    }

    fun extractQuickNoteSymptoms(rawNote: String): List<SymptomAnalysisItem> {
        if (rawNote.isBlank()) return emptyList()
        val mentalRegex = Regex("gussa|anger|sad|udaas|fear|dar|ro|weep|grief|tension|anxiety|consol|irritab|alone|company|jealous|mood", RegexOption.IGNORE_CASE)
        val generalRegex = Regex("namak|salt|sweet|meetha|garmi|heat|cold|thandi|thirst|pyas|neend|sleep|sweat|pasina|appetite|bhook|chilly|hot", RegexOption.IGNORE_CASE)
        val uncommonRegex = Regex("dhoop|sun|namak|thirstless|consol|11 ?am|4-8 ?pm|<|>|worse|better|hammer|pulsat|peculiar", RegexOption.IGNORE_CASE)

        return rawNote.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.length >= 3 }
            .map { part ->
                val type = when {
                    mentalRegex.containsMatchIn(part) -> "Mental General"
                    generalRegex.containsMatchIn(part) -> "Physical General"
                    else -> "Physical Particular"
                }
                val freq = if (uncommonRegex.containsMatchIn(part)) "Uncommon" else "Common"
                SymptomAnalysisItem(symptomText = part, type = type, frequency = freq)
            }
    }

    fun matchEvaluationForRubric(
        chapter: String,
        rubricText: String,
        evaluationList: List<SymptomEvaluationItem>,
        analysisList: List<SymptomAnalysisItem> = emptyList()
    ): Pair<String, String> {
        val chapUpper = chapter.uppercase().trim()
        val targetTokens = "$chapter $rubricText"
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
            .toSet()

        if (evaluationList.isNotEmpty() && targetTokens.isNotEmpty()) {
            var bestScore = 0
            var bestEval: SymptomEvaluationItem? = null
            for (ev in evaluationList) {
                val evTokens = ev.symptomText.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
                val overlap = targetTokens.intersect(evTokens).size
                if (overlap > bestScore) {
                    bestScore = overlap
                    bestEval = ev
                }
            }
            if (bestEval != null && bestScore >= 1) {
                return Pair(bestEval.grade.ifBlank { "+" }, bestEval.type.ifBlank { "Physical General" })
            }
        }

        if (analysisList.isNotEmpty() && targetTokens.isNotEmpty()) {
            var bestScore = 0
            var bestAn: SymptomAnalysisItem? = null
            for (an in analysisList) {
                val anTokens = an.symptomText.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
                val overlap = targetTokens.intersect(anTokens).size
                if (overlap > bestScore) {
                    bestScore = overlap
                    bestAn = an
                }
            }
            if (bestAn != null && bestScore >= 1) {
                return Pair(suggestedEvaluationGrade(bestAn.type, bestAn.frequency), bestAn.type)
            }
        }

        // Chapter heuristic fallback
        return when {
            chapUpper == "MIND" -> Pair("++", "Mental General")
            chapUpper in setOf("GENERALITIES", "SLEEP", "PERSPIRATION", "STOMACH", "CHILL", "FEVER") ->
                Pair("+", "Physical General")
            else -> Pair("+", "Physical Particular")
        }
    }
}
