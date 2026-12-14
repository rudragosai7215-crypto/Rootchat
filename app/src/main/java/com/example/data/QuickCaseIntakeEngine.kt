package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class QuickCaseParseResult(
    val updatedForm: ClinicalFormData,
    val filledStepTitles: Set<String>,
    val missingClinicalGaps: List<String>,
    val usedCloudAi: Boolean,
    val symptomGrounding: Map<String, String> = emptyMap(),
    val clinicalSymptomCount: Int = 0
)

/**
 * Hybrid online (Gemini 2.5 Flash, temperature = 0.0f) + offline clinical & Hinglish/negation-aware
 * parser with a strict Post-AI Grounding & Demographics Isolation Firewall.
 *
 * Guarantees that demographic-only strings (e.g., "rudra 18 y/m") populate Case Identification
 * cleanly and NEVER leak into Chief Complaints (LSMC), Analysis, Evaluation, or Totality.
 */
object QuickCaseIntakeEngine {

    private val intakeModel by lazy {
        try {
            Firebase.ai.generativeModel(
                modelName = "gemini-2.5-flash",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    temperature = 0.0f
                }
            )
        } catch (e: Throwable) {
            Log.w("QuickCaseEngine", "Firebase AI unavailable: ${e.message}")
            null
        }
    }

    private val NON_NAME_WORDS = setOf(
        "patient", "pt", "chronic", "acute", "chief", "complaint", "complaints",
        "mind", "headache", "fever", "pain", "cough", "cold", "chilly", "hot",
        "history", "past", "family", "thirst", "appetite", "sleep", "stool",
        "urine", "temp", "temperature", "pulse", "bp", "male", "female", "age", "sex"
    )

    private val STOP_WORDS = setOf(
        "a", "an", "the", "and", "or", "with", "of", "in", "on", "at", "by", "from",
        "to", "for", "since", "during", "after", "before", "is", "are", "was", "has",
        "have", "had", "patient", "feels", "feeling", "history", "complaints", "complaint",
        "symptom", "symptoms", "mild", "moderate", "severe", "worse", "better"
    )

    private val CLINICAL_SIGNAL_TERMS = setOf(
        "pain", "ache", "headache", "fever", "cough", "cold", "coryza", "burning",
        "throbbing", "pulsating", "stitching", "cutting", "pressing", "cramping",
        "stiffness", "swelling", "rash", "eruption", "itch", "itching", "discharge",
        "nausea", "vomiting", "vertigo", "dizzy", "dizziness", "diarrhea", "diarrhoea",
        "constipation", "stool", "urine", "urination", "breathless", "wheeze", "asthma",
        "weakness", "fatigue", "sleep", "insomnia", "sleeplessness", "dream", "dreams",
        "thirst", "thirstless", "appetite", "desire", "craving", "aversion", "sweat",
        "perspiration", "chilly", "thermal", "menses", "menstrual", "lmp", "menarche",
        "leucorrhoea", "fear", "anxiety", "anxious", "restless", "weep", "weeping",
        "sad", "irritable", "anger", "grief", "worse", "better", "agg", "amel",
        "head", "throat", "chest", "abdomen", "stomach", "back", "joint", "joints",
        "knee", "soles", "skin", "eye", "ear", "nose", "tongue", "eczema", "migraine"
    )

    suspend fun parseAndFill(
        rawNarrative: String,
        isAcute: Boolean,
        existingForm: ClinicalFormData,
        fillEmptyOnly: Boolean = true
    ): QuickCaseParseResult = withContext(Dispatchers.IO) {
        val trimmed = rawNarrative.trim()
        if (trimmed.isBlank()) {
            return@withContext QuickCaseParseResult(
                updatedForm = existingForm,
                filledStepTitles = emptySet(),
                missingClinicalGaps = emptyList(),
                usedCloudAi = false
            )
        }

        val normalizedForGrounding = normalizeHinglishClinically(trimmed).lowercase()
        val aiJson = callGeminiIntake(trimmed, isAcute)
        if (aiJson != null) {
            mergeJsonIntoForm(
                obj = aiJson,
                isAcute = isAcute,
                base = existingForm,
                fillEmptyOnly = fillEmptyOnly,
                usedCloud = true,
                rawNarrative = trimmed,
                normalizedInputLower = normalizedForGrounding
            )
        } else {
            runOfflineExtraction(trimmed, isAcute, existingForm, fillEmptyOnly)
        }
    }

    private suspend fun callGeminiIntake(narrative: String, isAcute: Boolean): JSONObject? {
        val model = intakeModel ?: return null
        val prompt = """
            You are an ultra-strict classical homeopathic clinical scribe. Zero hallucination is critical.
            Extract structured Proforma fields ONLY from what is explicitly present in the Narrative below.
            The note may be in English, Hinglish/Hindi, or Gujlish; translate clinical terms into concise English ONLY.

            STRICT ANTI-HALLUCINATION RULES:
            1. NEVER invent, guess, or infer unmentioned facts. Leave unmentioned fields as "" or [].
            2. Do NOT generate provisionalDiagnosis, finalDiagnosis, predominantMiasm, miasmaticNotes, or clinicianObservation unless explicitly stated or clearly labeled.
            3. CRITICAL: If the narrative ONLY contains demographics (e.g. "rudra 18 y/m", "Meena 42F"), vitals, or past/family history without active complaints, then "lsmc", "chronicChiefComplaint", and "symptoms" MUST be empty arrays/strings ([] / "").
            4. Handle negations accurately: "no thirst" -> thirst: "Thirstless"; "no fever" -> temperature: ""; "no diabetes" -> do NOT add Diabetes.
            5. Isolate contexts: family members' illnesses go ONLY to familyHistory; past diseases go ONLY to pastHistory.
            6. Every item in "symptoms" MUST include "sourceQuote" copied or directly translated from a real clinical phrase in Narrative.

            Case Type: ${if (isAcute) "ACUTE (LSMC + ODP focus)" else "CHRONIC (Constitutional, Past/Family History, Miasm focus)"}
            Narrative:
            "$narrative"

            Return JSON strictly in this schema:
            {
              "name": "",
              "age": "",
              "sex": "",
              "qualification": "",
              "religion": "",
              "occupation": "",
              "maritalStatus": "",
              "address": "",
              "acuteOdp": "",
              "lsmc": [
                {"location": "", "sensation": "", "modality": "", "concomitant": ""}
              ],
              "chronicChiefComplaint": "",
              "onset": "",
              "duration": "",
              "progress": "",
              "hpcNarrative": "",
              "associatedComplaints": "",
              "pastHistory": [
                {"disease": "", "duration": "", "treatment": ""}
              ],
              "familyHistory": [
                {"relationship": "", "healthIllness": "", "aliveDead": ""}
              ],
              "appetite": "",
              "thirst": "",
              "desire": "",
              "aversion": "",
              "urine": "",
              "bowel": "",
              "perspiration": "",
              "sleep": "",
              "dream": "",
              "thermalState": "",
              "tendencyTo": "",
              "addiction": "",
              "allergy": "",
              "milestones": "",
              "vaccinations": "",
              "temperature": "",
              "pulse": "",
              "rr": "",
              "bp": "",
              "menarche": "",
              "lmp": "",
              "cycleRegular": "",
              "menstrualDuration": "",
              "characterOfMenses": "",
              "flowAndQuantity": "",
              "gpal": "",
              "consciousness": "",
              "built": "",
              "height": "",
              "weight": "",
              "skin": "",
              "conjunctiva": "",
              "nails": "",
              "tongue": "",
              "teeth": "",
              "lymphNodes": "",
              "respiratorySystem": "",
              "cardiovascularSystem": "",
              "gastrointestinalSystem": "",
              "centralNervousSystem": "",
              "investigationBlood": "",
              "investigationUrine": "",
              "investigationRadiology": "",
              "investigationOther": "",
              "provisionalDiagnosis": "",
              "finalDiagnosis": "",
              "clinicianObservation": "",
              "mentalLifeSpan": "",
              "predominantMiasm": "",
              "miasmaticNotes": "",
              "symptoms": [
                {"symptomText": "", "sourceQuote": "", "groundingType": "Verbatim | Translated", "type": "Mental General | Physical General | Mental Particular | Physical Particular", "frequency": "Uncommon | Common", "grade": "+ | ++ | +++"}
              ]
            }
        """.trimIndent()

        return try {
            val response = withTimeout(22_000L) {
                model.generateContent(prompt)
            }
            val text = response.text ?: return null
            JSONObject(text)
        } catch (e: Throwable) {
            Log.w("QuickCaseEngine", "Gemini intake failed, using offline extractor: ${e.message}")
            null
        }
    }

    private fun mergeJsonIntoForm(
        obj: JSONObject,
        isAcute: Boolean,
        base: ClinicalFormData,
        fillEmptyOnly: Boolean,
        usedCloud: Boolean,
        rawNarrative: String,
        normalizedInputLower: String
    ): QuickCaseParseResult {
        fun pick(existing: String, incoming: String, defaultSentinel: String = ""): String {
            val cleanIn = incoming.trim()
            if (cleanIn.isBlank()) return existing
            val existingIsUnset = existing.isBlank() ||
                (defaultSentinel.isNotBlank() && existing.equals(defaultSentinel, ignoreCase = true))
            return if (!fillEmptyOnly || existingIsUnset) cleanIn else existing
        }

        val rawLower = rawNarrative.lowercase()
        val combinedEvidenceLower = "$rawLower $normalizedInputLower"

        fun isTextGrounded(candidate: String, quote: String = ""): Boolean {
            val target = quote.ifBlank { candidate }.trim()
            if (target.isBlank() || isDemographicOnlySegment(target)) return false
            val tokens = extractContentTokens(target) + extractContentTokens(candidate)
            if (tokens.isEmpty()) return false
            return tokens.any { tok ->
                val stem = if (tok.length >= 5) tok.take(5) else tok
                combinedEvidenceLower.contains(tok) || (stem.length >= 4 && combinedEvidenceLower.contains(stem))
            }
        }

        val parsedName = capitalizeProperName(obj.optString("name", ""))
        val parsedAge = normalizeAge(obj.optString("age", ""))
        val parsedSex = normalizeSex(obj.optString("sex", ""))

        val lsmcArr = obj.optJSONArray("lsmc")
        val parsedLsmc = mutableListOf<LsmcRow>()
        if (lsmcArr != null) {
            for (i in 0 until lsmcArr.length()) {
                val r = lsmcArr.optJSONObject(i) ?: continue
                val loc = r.optString("location", "").trim()
                val sens = r.optString("sensation", "").trim()
                val mod = r.optString("modality", "").trim()
                val conc = r.optString("concomitant", "").trim()
                val joined = listOf(loc, sens, mod, conc).filter { it.isNotBlank() }.joinToString(" ")
                if (joined.isNotBlank() && !isDemographicOnlySegment(joined) && isTextGrounded(joined)) {
                    parsedLsmc.add(LsmcRow(location = loc, sensation = sens, modality = mod, concomitant = conc))
                }
            }
        }
        val existingHasLsmc = base.lsmcRows.any {
            it.location.isNotBlank() || it.sensation.isNotBlank() || it.modality.isNotBlank() || it.concomitant.isNotBlank()
        }
        val finalLsmc = if (parsedLsmc.isNotEmpty() && (!fillEmptyOnly || !existingHasLsmc)) parsedLsmc else base.lsmcRows

        val pastArr = obj.optJSONArray("pastHistory")
        val parsedPast = mutableListOf<PastHistoryRow>()
        if (pastArr != null) {
            for (i in 0 until pastArr.length()) {
                val r = pastArr.optJSONObject(i) ?: continue
                val d = r.optString("disease", "").trim()
                val dur = r.optString("duration", "").trim()
                val tr = r.optString("treatment", "").trim()
                if ((d.isNotBlank() || tr.isNotBlank()) && isTextGrounded("$d $tr")) {
                    parsedPast.add(PastHistoryRow(no = "${parsedPast.size + 1}", disease = d, duration = dur, treatment = tr))
                }
            }
        }
        val existingHasPast = base.pastHistoryRows.any { it.disease.isNotBlank() || it.treatment.isNotBlank() }
        val finalPast = if (parsedPast.isNotEmpty() && (!fillEmptyOnly || !existingHasPast)) parsedPast else base.pastHistoryRows

        val famArr = obj.optJSONArray("familyHistory")
        val parsedFam = mutableListOf<FamilyHistoryRow>()
        if (famArr != null) {
            for (i in 0 until famArr.length()) {
                val r = famArr.optJSONObject(i) ?: continue
                val rel = r.optString("relationship", "").trim()
                val ill = r.optString("healthIllness", "").trim()
                val status = r.optString("aliveDead", "").trim()
                if ((rel.isNotBlank() || ill.isNotBlank()) && isTextGrounded("$rel $ill")) {
                    parsedFam.add(FamilyHistoryRow(no = "${parsedFam.size + 1}", relationship = rel, healthIllness = ill, aliveDead = status))
                }
            }
        }
        val existingHasFam = base.familyHistoryRows.any { it.relationship.isNotBlank() || it.healthIllness.isNotBlank() }
        val finalFam = if (parsedFam.isNotEmpty() && (!fillEmptyOnly || !existingHasFam)) parsedFam else base.familyHistoryRows

        val symArr = obj.optJSONArray("symptoms")
        val parsedAnalysis = mutableListOf<SymptomAnalysisItem>()
        val parsedEval = mutableListOf<SymptomEvaluationItem>()
        val groundingMap = LinkedHashMap<String, String>()
        if (symArr != null) {
            for (i in 0 until symArr.length()) {
                val sObj = symArr.optJSONObject(i) ?: continue
                val text = sObj.optString("symptomText", "").trim()
                val quote = sObj.optString("sourceQuote", "").trim()
                val gType = sObj.optString("groundingType", "Grounded").trim().ifBlank { "Grounded" }
                if (text.isBlank() || isDemographicOnlySegment(text) || !isTextGrounded(text, quote)) continue

                val rawType = sObj.optString("type", "Physical Particular").trim()
                val type = when {
                    rawType.contains("Mental", ignoreCase = true) && rawType.contains("General", ignoreCase = true) -> "Mental General"
                    rawType.contains("Mental", ignoreCase = true) -> "Mental Particular"
                    rawType.contains("General", ignoreCase = true) -> "Physical General"
                    else -> "Physical Particular"
                }
                val freq = if (sObj.optString("frequency", "").contains("Uncommon", ignoreCase = true)) {
                    "Uncommon"
                } else {
                    "Common"
                }
                val grade = when (sObj.optString("grade", "+").trim()) {
                    "+++", "3" -> "+++"
                    "++", "2" -> "++"
                    else -> "+"
                }
                parsedAnalysis.add(SymptomAnalysisItem(symptomText = text, type = type, frequency = freq))
                parsedEval.add(SymptomEvaluationItem(symptomText = text, grade = grade, type = type, frequency = freq))
                groundingMap[text.lowercase()] = gType
            }
        }

        val finalAnalysis = if (parsedAnalysis.isNotEmpty() && (!fillEmptyOnly || base.symptomAnalysisList.isEmpty())) {
            parsedAnalysis
        } else {
            base.symptomAnalysisList
        }
        val finalEval = if (parsedEval.isNotEmpty() && (!fillEmptyOnly || base.symptomEvaluationList.isEmpty())) {
            parsedEval
        } else {
            base.symptomEvaluationList
        }
        val generatedTotality = if (finalEval.isNotEmpty()) {
            finalEval.sortedByDescending { it.grade.length }
                .mapIndexed { idx, it -> "${idx + 1}. ${it.symptomText} (${it.grade})" }
                .joinToString("\n")
        } else {
            ""
        }

        val rawMarital = obj.optString("maritalStatus", "").trim()
        val normMarital = listOf("Single", "Married", "Widowed", "Divorced")
            .firstOrNull { it.equals(rawMarital, ignoreCase = true) }.orEmpty()

        val rawThermal = obj.optString("thermalState", "").trim()
        val normThermal = when {
            rawThermal.contains("chilly", ignoreCase = true) && isTextGrounded("chilly cold") -> "Chilly"
            rawThermal.contains("hot", ignoreCase = true) && isTextGrounded("hot heat warm") -> "Hot"
            rawThermal.contains("ambi", ignoreCase = true) && isTextGrounded("ambithermal") -> "Ambithermal"
            else -> ""
        }

        val rawMiasm = obj.optString("predominantMiasm", "").trim()
        val normMiasm = listOf("Psoric", "Sycotic", "Syphilitic", "Tubercular", "Mixed")
            .firstOrNull { rawMiasm.contains(it, ignoreCase = true) && combinedEvidenceLower.contains(it.lowercase().take(5)) }
            .orEmpty()

        val menarcheVal = obj.optString("menarche", "").trim()
        val lmpVal = obj.optString("lmp", "").trim()
        val menstrualDurVal = obj.optString("menstrualDuration", "").trim()
        val mensesChar = obj.optString("characterOfMenses", "").trim()
        val mensesFlow = obj.optString("flowAndQuantity", "").trim()
        val cycleRegRaw = obj.optString("cycleRegular", "").trim()
        val hasMenstrual = listOf(menarcheVal, lmpVal, menstrualDurVal, mensesChar, mensesFlow, cycleRegRaw).any { it.isNotBlank() }

        val gpalVal = obj.optString("gpal", "").trim()
        val hasObstetric = gpalVal.isNotBlank()

        val chronicCcRaw = obj.optString("chronicChiefComplaint", "").trim()
        val groundedChronicCc = if (!isAcute && chronicCcRaw.isNotBlank() && !isDemographicOnlySegment(chronicCcRaw) && isTextGrounded(chronicCcRaw)) {
            chronicCcRaw
        } else ""

        val provisionalRaw = obj.optString("provisionalDiagnosis", "").trim()
        val groundedProvisional = if (provisionalRaw.isNotBlank() && isTextGrounded(provisionalRaw)) provisionalRaw else ""
        val finalDiagRaw = obj.optString("finalDiagnosis", "").trim()
        val groundedFinalDiag = if (finalDiagRaw.isNotBlank() && isTextGrounded(finalDiagRaw)) finalDiagRaw else ""
        val obsRaw = obj.optString("clinicianObservation", "").trim()
        val groundedObs = if (obsRaw.isNotBlank() && isTextGrounded(obsRaw)) obsRaw else ""
        val mindRaw = obj.optString("mentalLifeSpan", "").trim()
        val groundedMind = if (mindRaw.isNotBlank() && !isDemographicOnlySegment(mindRaw) && isTextGrounded(mindRaw)) mindRaw else ""
        val extractedPhoneFromRaw = Regex("(?:\\+?\\d{1,3}[-\\s]?)?(?:0)?[6-9]\\d{9}").find(rawNarrative)?.value?.trim().orEmpty()
        val phoneVal = obj.optString("phone", "").trim().ifBlank { extractedPhoneFromRaw }

        val updated = base.copy(
            date = base.date.ifBlank { KentObservationsCatalog.todayDateFormatted() },
            name = pick(base.name, parsedName),
            age = pick(base.age, parsedAge),
            sex = pick(base.sex, parsedSex),
            qualification = pick(base.qualification, obj.optString("qualification", "")),
            religion = pick(base.religion, obj.optString("religion", "")),
            occupation = pick(base.occupation, obj.optString("occupation", "")),
            maritalStatus = pick(base.maritalStatus, normMarital, defaultSentinel = "Single"),
            phone = pick(base.phone, phoneVal),
            address = pick(base.address, obj.optString("address", "")),
            lsmcRows = finalLsmc,
            acuteOdp = pick(base.acuteOdp, if (isAcute) obj.optString("acuteOdp", "") else ""),
            chronicChiefComplaint = pick(base.chronicChiefComplaint, groundedChronicCc),
            onset = pick(base.onset, if (!isAcute) obj.optString("onset", "") else ""),
            duration = pick(base.duration, if (!isAcute) obj.optString("duration", "") else ""),
            progress = pick(base.progress, if (!isAcute) obj.optString("progress", "") else ""),
            hpcNarrative = pick(base.hpcNarrative, if (!isAcute && (parsedLsmc.isNotEmpty() || groundedChronicCc.isNotBlank())) obj.optString("hpcNarrative", "") else ""),
            associatedComplaints = pick(base.associatedComplaints, obj.optString("associatedComplaints", "")),
            pastHistoryRows = finalPast,
            familyHistoryRows = finalFam,
            appetite = pick(base.appetite, obj.optString("appetite", "")),
            thirst = pick(base.thirst, obj.optString("thirst", "")),
            desire = pick(base.desire, obj.optString("desire", "")),
            aversion = pick(base.aversion, obj.optString("aversion", "")),
            urine = pick(base.urine, obj.optString("urine", "")),
            bowel = pick(base.bowel, obj.optString("bowel", "")),
            perspiration = pick(base.perspiration, obj.optString("perspiration", "")),
            sleep = pick(base.sleep, obj.optString("sleep", "")),
            dream = pick(base.dream, obj.optString("dream", "")),
            thermalState = pick(base.thermalState, normThermal, defaultSentinel = "Ambithermal"),
            tendencyTo = pick(base.tendencyTo, obj.optString("tendencyTo", "")),
            addiction = pick(base.addiction, obj.optString("addiction", "")),
            allergy = pick(base.allergy, obj.optString("allergy", "")),
            milestones = pick(base.milestones, obj.optString("milestones", "")),
            vaccinations = pick(base.vaccinations, obj.optString("vaccinations", "")),
            temperature = pick(base.temperature, obj.optString("temperature", "")),
            pulse = pick(base.pulse, obj.optString("pulse", "")),
            rr = pick(base.rr, obj.optString("rr", "")),
            bp = pick(base.bp, obj.optString("bp", "")),
            menstrualApplicable = if (hasMenstrual) true else base.menstrualApplicable,
            menarche = pick(base.menarche, menarcheVal),
            lmp = pick(base.lmp, lmpVal),
            cycleRegular = when {
                cycleRegRaw.contains("irreg", ignoreCase = true) -> false
                cycleRegRaw.contains("reg", ignoreCase = true) -> true
                else -> base.cycleRegular
            },
            menstrualDuration = pick(base.menstrualDuration, menstrualDurVal),
            characterOfMenses = pick(base.characterOfMenses, mensesChar),
            flowAndQuantity = pick(base.flowAndQuantity, mensesFlow),
            obstetricApplicable = if (hasObstetric) true else base.obstetricApplicable,
            gpal = pick(base.gpal, gpalVal),
            consciousness = pick(base.consciousness, obj.optString("consciousness", "")),
            built = pick(base.built, obj.optString("built", "")),
            height = pick(base.height, obj.optString("height", "")),
            weight = pick(base.weight, obj.optString("weight", "")),
            skin = pick(base.skin, obj.optString("skin", "")),
            conjunctiva = pick(base.conjunctiva, obj.optString("conjunctiva", "")),
            nails = pick(base.nails, obj.optString("nails", "")),
            tongue = pick(base.tongue, obj.optString("tongue", "")),
            teeth = pick(base.teeth, obj.optString("teeth", "")),
            lymphNodes = pick(base.lymphNodes, obj.optString("lymphNodes", "")),
            respiratorySystem = pick(base.respiratorySystem, obj.optString("respiratorySystem", "")),
            cardiovascularSystem = pick(base.cardiovascularSystem, obj.optString("cardiovascularSystem", "")),
            gastrointestinalSystem = pick(base.gastrointestinalSystem, obj.optString("gastrointestinalSystem", "")),
            centralNervousSystem = pick(base.centralNervousSystem, obj.optString("centralNervousSystem", "")),
            investigationBlood = pick(base.investigationBlood, obj.optString("investigationBlood", "")),
            investigationUrine = pick(base.investigationUrine, obj.optString("investigationUrine", "")),
            investigationRadiology = pick(base.investigationRadiology, obj.optString("investigationRadiology", "")),
            investigationOther = pick(base.investigationOther, obj.optString("investigationOther", "")),
            provisionalDiagnosis = pick(base.provisionalDiagnosis, groundedProvisional),
            finalDiagnosis = pick(base.finalDiagnosis, groundedFinalDiag),
            clinicianObservation = pick(base.clinicianObservation, groundedObs),
            mentalLifeSpan = pick(base.mentalLifeSpan, groundedMind),
            predominantMiasm = pick(base.predominantMiasm, normMiasm, defaultSentinel = "Psoric"),
            miasmaticNotes = pick(base.miasmaticNotes, obj.optString("miasmaticNotes", "")),
            symptomAnalysisList = finalAnalysis,
            symptomEvaluationList = finalEval,
            totalityNotes = if (generatedTotality.isNotBlank()) pick(base.totalityNotes, generatedTotality) else base.totalityNotes
        )

        return summarizeResult(
            form = updated,
            isAcute = isAcute,
            thermalExplicit = normThermal.isNotBlank(),
            usedCloud = usedCloud,
            groundingMap = groundingMap
        )
    }

    private fun runOfflineExtraction(
        raw: String,
        isAcute: Boolean,
        base: ClinicalFormData,
        fillEmptyOnly: Boolean
    ): QuickCaseParseResult {
        val normalized = normalizeHinglishClinically(raw)
        val lower = normalized.lowercase()

        fun pick(existing: String, incoming: String, defaultSentinel: String = ""): String {
            val cleanIn = incoming.trim()
            if (cleanIn.isBlank()) return existing
            val existingIsUnset = existing.isBlank() ||
                (defaultSentinel.isNotBlank() && existing.equals(defaultSentinel, ignoreCase = true))
            return if (!fillEmptyOnly || existingIsUnset) cleanIn else existing
        }

        // 1. Demographics (Case-insensitive! Handles "rudra 18 y/m", "Name: ...", "Rahul Verma, 34M")
        val explicitNameMatch = Regex("""\bname\s*[:=]\s*([a-zA-Z]+(?:\s+[a-zA-Z]+){0,2})""", RegexOption.IGNORE_CASE).find(raw)
        val leadingNameMatch = Regex("""^\s*([a-zA-Z]{2,}(?:\s+[a-zA-Z]{2,}){0,2})(?=\s*[,\-:]|\s+\d{1,3}\s*(?:yrs?|years?|yr|y\b|/)|\s+\b(?:male|female)\b)""", RegexOption.IGNORE_CASE).find(raw)
        val rawExtractedName = (explicitNameMatch?.groupValues?.get(1) ?: leadingNameMatch?.groupValues?.get(1)).orEmpty().trim()
        val extractedName = if (rawExtractedName.isNotBlank() &&
            rawExtractedName.lowercase().split(Regex("\\s+")).none { it in NON_NAME_WORDS }
        ) {
            capitalizeProperName(rawExtractedName)
        } else ""

        val ageSexMatch = Regex("""\b(\d{1,3})\s*(?:yrs?|years?|yr|y)?\s*[/,\s\-]*(Male|Female|M|F)\b""", RegexOption.IGNORE_CASE).find(raw)
        val extractedAge = ageSexMatch?.groupValues?.get(1)?.let { "$it yrs" }
            ?: Regex("""\b(?:age\s*[:=]?\s*)?(\d{1,3})\s*(?:yrs?|years?|yr|saal)\b""", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)?.let { "$it yrs" }
            .orEmpty()
        val rawSex = ageSexMatch?.groupValues?.get(2).orEmpty()
            .ifBlank { Regex("""\b(Male|Female)\b""", RegexOption.IGNORE_CASE).find(raw)?.value.orEmpty() }
        val extractedSex = normalizeSex(rawSex)

        val extractedMarital = listOf("Married", "Single", "Widowed", "Divorced")
            .firstOrNull { Regex("""\b$it\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) }.orEmpty()
        val extractedOccupation = Regex("""(?:occupation\s*[:=]\s*|\bworks\s+as\s+(?:a\s+)?|\bhe\s+is\s+a\s+|\bshe\s+is\s+a\s+|\b(student|teacher|engineer|farmer|housewife|homemaker|doctor|nurse|accountant|business|clerk|driver)\b)([^.,;\n]*)""", RegexOption.IGNORE_CASE)
            .find(normalized)?.let { m ->
                (m.groupValues[1].ifBlank { m.groupValues[2] }).trim().replaceFirstChar { it.uppercase() }
            }.orEmpty()
        val extractedAddress = Regex("""\b(?:address|addr|residing at|from)\s*[:\-]\s*([^.;\n]+)""", RegexOption.IGNORE_CASE)
            .find(raw)?.groupValues?.get(1)?.trim().orEmpty()

        // Strip demographic prefix so clinical parsers NEVER confuse "rudra 18 y/m" with a complaint!
        var clinicalSource = normalized
        if (leadingNameMatch != null && extractedName.isNotBlank()) {
            clinicalSource = clinicalSource.removeRange(leadingNameMatch.range.first, (leadingNameMatch.range.last + 1).coerceAtMost(clinicalSource.length))
        }
        clinicalSource = clinicalSource
            .replace(Regex("""\bname\s*[:=]\s*[a-zA-Z]+(?:\s+[a-zA-Z]+){0,2}""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b\d{1,3}\s*(?:yrs?|years?|yr|y)?\s*[/,\s\-]*(?:Male|Female|M|F)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""(?:^|[,\-:]\s*|\bage\s*[:=]?\s*)\d{1,3}\s*(?:yrs?|years?|yr|saal)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b(?:Married|Single|Widowed|Divorced)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""^[,\s\-/;:.]+"""), "")
            .trim()

        // 2. Vitals (Negation-safe)
        val noFever = Regex("""\b(no fever|afebrile|bukhar nahi)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)
        val tempMatch = Regex("""(?:temp(?:erature)?|fever)\s*[:=]?\s*([\d.]+\s*°?\s*[FC]?)""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedTemp = if (noFever) "" else tempMatch?.groupValues?.get(1)?.trim().orEmpty()
        val bpMatch = Regex("""\bBP\s*[:=]?\s*(\d{2,3}\s*/\s*\d{2,3}(?:\s*mmHg)?)""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedBp = bpMatch?.groupValues?.get(1)?.replace("\\s+".toRegex(), "")?.let {
            if (it.contains("mm", ignoreCase = true)) it else "$it mmHg"
        }.orEmpty()
        val pulseMatch = Regex("""\bpulse\s*[:=]?\s*(\d{2,3}(?:\s*/\s*min|\s*bpm)?)""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedPulse = pulseMatch?.groupValues?.get(1)?.trim()?.let {
            if (it.contains("min", true) || it.contains("bpm", true)) it else "$it /min"
        }.orEmpty()
        val rrMatch = Regex("""\bRR\s*[:=]?\s*(\d{1,2})""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedRr = rrMatch?.groupValues?.get(1)?.let { "$it /min" }.orEmpty()

        // 3. Personal History Generals (Non-greedy & negation-safe)
        val extractedThermal = when {
            Regex("""\b(chilly|cold agg|sensitive to cold|feels cold|intolerant to cold)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Chilly"
            Regex("""\b(hot patient|warm room agg|heat agg|burning soles|feels hot|intolerant to heat)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Hot"
            Regex("""\bambithermal\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Ambithermal"
            else -> ""
        }

        val extractedThirst = when {
            Regex("""\b(no thirst|thirstless|without thirst|absence of thirst)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Thirstless"
            Regex("""\b(small sips|little and often|small quantities)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Frequent small sips"
            Regex("""\b(unquenchable|extreme thirst|excessive thirst|large quantities|lots of cold water)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Increased / Large quantities"
            Regex("""\bthirst\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Present"
            else -> ""
        }

        val extractedAppetite = when {
            Regex("""\b(no appetite|loss of appetite|poor appetite|anorexia|decreased appetite)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Decreased / Poor"
            Regex("""\b(ravenous|increased appetite|easy satiety|hungry)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Ravenous / Easy satiety"
            Regex("""\bgood appetite\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Good"
            else -> ""
        }

        val desiresMatch = Regex("""(?:desires?|craving(?:s)?(?:\s+for)?)\s*[:\-]?\s*([a-zA-Z\s,/]+?)(?=\s+(?:and\b|with\b|but\b|aversion|thirst|sleep|stool|urine|temp|bp|pulse|worse|better)|[.,;\n]|$)""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedDesire = desiresMatch?.groupValues?.get(1)?.trim().orEmpty()
        val aversionMatch = Regex("""aversion(?:\s+to)?\s*[:\-]?\s*([a-zA-Z\s,/]+?)(?=\s+(?:and\b|with\b|but\b|desire|thirst|sleep|stool|urine|temp|bp|pulse|worse|better)|[.,;\n]|$)""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedAversion = aversionMatch?.groupValues?.get(1)?.trim().orEmpty()

        val extractedUrine = Regex("""\b(?:urine|urination|micturition)\s*[:\-]?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim()
            ?: when {
                Regex("""\b(burning urination|dysuria|burning urine)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Burning urination"
                Regex("""\b(frequent urination|nocturnal urination)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Increased frequency"
                else -> ""
            }

        val extractedBowel = when {
            Regex("""\b(constipat|hard\s*(?:knotty|dry)?\s*stool|ineffectual urging)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Constipation / Hard stool"
            Regex("""\b(diarrh|loose\s*stools?|loose\s*motions?|watery stool)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Loose / Diarrhoeic stools"
            Regex("""\bregular stool|normal stool\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Regular / Normal"
            else -> ""
        }

        val extractedPerspiration = Regex("""\b(?:perspiration|sweat(?:ing)?)\s*[:\-]?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE)
            .find(normalized)?.groupValues?.get(1)?.trim()
            ?.takeUnless { it.startsWith("no ", true) }
            ?: when {
                Regex("""\bprofuse\s+(?:sweat|perspiration)""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Profuse perspiration"
                Regex("""\boffensive\s+(?:sweat|perspiration)""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Offensive perspiration"
                else -> ""
            }

        val extractedSleep = when {
            Regex("""\b(sleeplessness|insomnia|cannot sleep|wakes?\s*(?:at|around)?\s*\d+\s*a\.?m\.?|disturbed sleep)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) ->
                Regex("""(sleeplessness|insomnia|wakes?[^.,;\n]*|disturbed sleep)""", RegexOption.IGNORE_CASE).find(normalized)?.value?.replaceFirstChar { it.uppercase() } ?: "Disturbed / Sleeplessness"
            Regex("""\b(sound sleep|good sleep)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Sound"
            else -> ""
        }

        val extractedDream = Regex("""\bdreams?(?:\s+of)?\s*[:\-]?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val extractedAddiction = when {
            Regex("""\b(no addiction|non[- ]smoker|never smoked)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "None"
            else -> Regex("""\b(tobacco|smoking|alcohol|gutkha|tea|coffee)\b""", RegexOption.IGNORE_CASE).findAll(lower).map { it.value.replaceFirstChar { c -> c.uppercase() } }.distinct().joinToString(", ")
        }
        val extractedAllergy = Regex("""\b(?:allergic to|allergy to|allergy)\s*[:\-]?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)
            ?.groupValues?.get(1)?.trim()?.takeUnless { it.startsWith("no ", true) || it.equals("none", true) }.orEmpty()

        // 4. Menstrual & Obstetric (Offline)
        val extractedMenarche = Regex("""\bmenarche\s*[:\-]?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val extractedLmp = Regex("""\bL\.?M\.?P\.?\s*[:\-]?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val extractedMensesDur = Regex("""\bmenses\s+(?:lasts?\s*)?(\d+(?:\s*-\s*\d+)?\s*days?)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val extractedMensesChar = Regex("""\b(clotted|scanty|profuse|painful|acrid|dark)\s+(?:menses|periods)""", RegexOption.IGNORE_CASE).find(normalized)?.value?.trim().orEmpty()
        val extractedCycleReg = when {
            Regex("""\birregular\s+(?:menses|cycles?|periods)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> false
            Regex("""\bregular\s+(?:menses|cycles?|periods)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> true
            else -> base.cycleRegular
        }
        val extractedGpal = Regex("""\b(G\d+\s*P\d+(?:\s*A\d+)?(?:\s*L\d+)?)\b""", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)?.uppercase().orEmpty()
        val hasMenstrual = listOf(extractedMenarche, extractedLmp, extractedMensesDur, extractedMensesChar).any { it.isNotBlank() } ||
            Regex("""\birregular\s+(?:menses|cycles?|periods)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)

        // 5. GPE & Investigations (Explicit clinical markers only)
        val extractedHeight = Regex("""\b(?:ht|height)\s*[:=]?\s*(\d{2,3}\s*(?:cm|ft|in)?)\b""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val extractedWeight = Regex("""\b(?:wt|weight)\s*[:=]?\s*(\d{2,3}(?:\.\d)?\s*(?:kg)?)\b""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val extractedBloodInv = Regex("""\b(?:Hb|TLC|ESR|FBS|RBS|TSH|CBC)\s*[:=]?\s*[\d.,/]+\s*(?:gm%|mg/dl|mm/hr)?""", RegexOption.IGNORE_CASE)
            .findAll(raw).map { it.value.trim() }.distinct().joinToString(", ")
        val extractedRadiology = Regex("""\b(?:USG|X-?Ray|MRI|CT)\s*[:\-]?\s*([^.;\n]+)""", RegexOption.IGNORE_CASE).find(raw)?.value?.trim().orEmpty()
        val extractedProvisionalDiag = Regex("""\b(?:dx|diagnosis|provisional\s+diagnosis)\s*[:\-]\s*([^.;\n]+)""", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)?.trim().orEmpty()
        val extractedMiasm = listOf("Psoric", "Sycotic", "Syphilitic", "Tubercular", "Mixed")
            .firstOrNull { Regex("""\b$it\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) }.orEmpty()

        // 6. Mental Symptoms (Negation-safe per comma/sentence clause so "no thirst, anxiety" never masks anxiety!)
        val mentalClauses = clinicalSource.split(Regex("""[.,;\n]"""))
            .map { it.trim() }
            .filter { clause ->
                clause.length >= 4 &&
                    !isDemographicOnlySegment(clause) &&
                    !isNegatedClause(clause) &&
                    listOf("fear", "anxi", "restless", "weep", "sad", "depress", "irritable", "anger", "consolation", "memory", "obstinate", "grief", "alone")
                        .any { clause.lowercase().contains(it) }
            }
        val extractedMind = mentalClauses.distinct().joinToString(". ")

        // 7. Modality & Multi-Complaint LSMC Extraction (ONLY if clinical signal exists!)
        val extractedDuration = Regex("""(?:since|for)\s+(\d+\s+(?:hours?|days?|weeks?|months?|years?|yrs?))""", RegexOption.IGNORE_CASE)
            .find(normalized)?.groupValues?.get(1).orEmpty()
        val extractedOnset = when {
            Regex("""\b(sudden|acute onset|abrupt)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Sudden"
            Regex("""\b(gradual|insidious|slow onset)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Gradual"
            else -> ""
        }

        val complaintClauses = clinicalSource
            .split(Regex("""[.;\n]|,\s*(?:also|and\s+(?:also\s+)?has|plus)\s+""", RegexOption.IGNORE_CASE))
            .map { it.trim().trim(',') }
            .filter { cl ->
                cl.length >= 4 &&
                    !isDemographicOnlySegment(cl) &&
                    !isNegatedClause(cl) &&
                    !Regex("""^(?:temp|temperature|bp|pulse|rr|height|ht|weight|wt|thermal|thirst|desire|aversion|past|family|lmp|menarche|dx|diagnosis|hb|tlc|esr|fbs|rbs)\b""", RegexOption.IGNORE_CASE).containsMatchIn(cl) &&
                    hasClinicalSignal(cl)
            }

        val builtLsmcRows = complaintClauses.mapNotNull { clause ->
            val clauseLower = clause.lowercase()
            val modList = mutableListOf<String>()
            Regex("""(?:worse|agg\.?|aggravated)\s*(?:from|by|in|at|after)?\s*([^,;\n]+)""", RegexOption.IGNORE_CASE)
                .findAll(clause).forEach { modList.add("< ${it.groupValues[1].trim()}") }
            Regex("""(?:better|amel\.?|relieved)\s*(?:from|by|in|with)?\s*([^,;\n]+)""", RegexOption.IGNORE_CASE)
                .findAll(clause).forEach { modList.add("> ${it.groupValues[1].trim()}") }

            val sensations = listOf("throbbing", "pulsating", "burning", "stitching", "cutting", "pressing", "aching", "cramping", "stiffness", "tearing", "bursting", "dry")
                .filter { clauseLower.contains(it) }
            val locations = listOf("forehead", "temples", "occiput", "head", "eye", "ear", "nose", "throat", "stomach", "abdomen", "chest", "back", "lumbar", "knee", "joints", "soles", "skin")
                .filter { clauseLower.contains(it) }

            val coreComplaint = clause
                .replace(Regex("""\s*(?:worse|better|agg\.?|amel\.?|since|for)\b.*$""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { clause.take(45) }

            if (locations.isNotEmpty() || sensations.isNotEmpty() || modList.isNotEmpty() || hasClinicalSignal(coreComplaint)) {
                LsmcRow(
                    location = locations.joinToString(", ").replaceFirstChar { it.uppercase() }.ifBlank { coreComplaint.take(45) },
                    sensation = sensations.joinToString(", ").replaceFirstChar { it.uppercase() },
                    modality = modList.distinct().joinToString(" · "),
                    concomitant = ""
                )
            } else null
        }.take(4)

        val lsmcFinalRows = if (builtLsmcRows.isNotEmpty() && extractedMind.isNotBlank()) {
            builtLsmcRows.mapIndexed { idx, row -> if (idx == 0) row.copy(concomitant = extractedMind.take(80)) else row }
        } else {
            builtLsmcRows
        }

        // 8. Past & Family History (Negation-safe)
        val pastClause = Regex("""(?:past\s*(?:hx|history)|k/c/o|history of)\s*[:\-]?\s*([^.;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val famClause = Regex("""(?:family\s*(?:hx|history))\s*[:\-]?\s*([^.;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()

        val finalPast = if (pastClause.isNotBlank() && !isNegatedClause(pastClause) && (!fillEmptyOnly || base.pastHistoryRows.all { it.disease.isBlank() })) {
            listOf(PastHistoryRow(no = "1", disease = pastClause))
        } else base.pastHistoryRows

        val finalFam = if (famClause.isNotBlank() && !isNegatedClause(famClause) && (!fillEmptyOnly || base.familyHistoryRows.all { it.healthIllness.isBlank() })) {
            listOf(FamilyHistoryRow(no = "1", relationship = famClause.substringBefore(":", "Family").trim(), healthIllness = famClause.substringAfter(":", famClause).trim()))
        } else base.familyHistoryRows

        // 9. Grounded Analysis, Evaluation & Totality (STRICTLY ZERO when no clinical symptoms exist!)
        val analysisItems = mutableListOf<SymptomAnalysisItem>()
        val evalItems = mutableListOf<SymptomEvaluationItem>()
        val groundingMap = LinkedHashMap<String, String>()

        if (extractedMind.isNotBlank()) {
            val cleanMind = extractedMind.take(120)
            analysisItems.add(SymptomAnalysisItem(cleanMind, "Mental General", "Uncommon"))
            evalItems.add(SymptomEvaluationItem(cleanMind, "+++", "Mental General", "Uncommon"))
            groundingMap[cleanMind.lowercase()] = "Grounded"
        }

        val genList = buildList {
            if (extractedThermal.isNotBlank()) add("$extractedThermal thermal state")
            if (extractedThirst.isNotBlank()) add(extractedThirst)
            if (extractedDesire.isNotBlank()) add("Desires $extractedDesire")
            if (extractedAversion.isNotBlank()) add("Aversion to $extractedAversion")
            if (extractedBowel.isNotBlank() && extractedBowel != "Regular / Normal") add(extractedBowel)
            if (extractedPerspiration.isNotBlank()) add(extractedPerspiration)
            if (extractedSleep.isNotBlank() && extractedSleep != "Sound") add(extractedSleep)
        }
        genList.forEach { g ->
            analysisItems.add(SymptomAnalysisItem(g, "Physical General", "Uncommon"))
            evalItems.add(SymptomEvaluationItem(g, "++", "Physical General", "Uncommon"))
            groundingMap[g.lowercase()] = "Grounded"
        }

        complaintClauses.take(3).forEach { cl ->
            val cleanPartic = cl.take(140)
            if (!isDemographicOnlySegment(cleanPartic)) {
                analysisItems.add(SymptomAnalysisItem(cleanPartic, "Physical Particular", "Common"))
                evalItems.add(SymptomEvaluationItem(cleanPartic, "++", "Physical Particular", "Common"))
                groundingMap[cleanPartic.lowercase()] = if (normalized != raw && !raw.lowercase().contains(cleanPartic.lowercase().take(12))) "Translated" else "Verbatim"
            }
        }

        val finalAnalysis = if (analysisItems.isNotEmpty() && (!fillEmptyOnly || base.symptomAnalysisList.isEmpty())) analysisItems else base.symptomAnalysisList
        val finalEval = if (evalItems.isNotEmpty() && (!fillEmptyOnly || base.symptomEvaluationList.isEmpty())) evalItems else base.symptomEvaluationList
        val totality = if (finalEval.isNotEmpty()) {
            finalEval.sortedByDescending { it.grade.length }
                .mapIndexed { idx, it -> "${idx + 1}. ${it.symptomText} (${it.grade})" }
                .joinToString("\n")
        } else ""

        val existingHasLsmc = base.lsmcRows.any { it.location.isNotBlank() || it.sensation.isNotBlank() || it.modality.isNotBlank() }
        val finalLsmc = if (lsmcFinalRows.isNotEmpty() && (!fillEmptyOnly || !existingHasLsmc)) lsmcFinalRows else base.lsmcRows

        val primaryComplaintSummary = complaintClauses.firstOrNull().orEmpty()
        val extractedPhone = Regex("(?:\\+?\\d{1,3}[-\\s]?)?(?:0)?[6-9]\\d{9}").find(raw)?.value?.trim().orEmpty()
        val updated = base.copy(
            date = base.date.ifBlank { KentObservationsCatalog.todayDateFormatted() },
            name = pick(base.name, extractedName),
            age = pick(base.age, extractedAge),
            sex = pick(base.sex, extractedSex),
            occupation = pick(base.occupation, extractedOccupation),
            maritalStatus = pick(base.maritalStatus, extractedMarital, defaultSentinel = "Single"),
            phone = pick(base.phone, extractedPhone),
            address = pick(base.address, extractedAddress),
            lsmcRows = finalLsmc,
            acuteOdp = pick(base.acuteOdp, if (isAcute) extractedDuration else ""),
            chronicChiefComplaint = pick(base.chronicChiefComplaint, if (!isAcute) primaryComplaintSummary else ""),
            onset = pick(base.onset, if (!isAcute) extractedOnset else ""),
            duration = pick(base.duration, if (!isAcute) extractedDuration else ""),
            hpcNarrative = pick(base.hpcNarrative, if (!isAcute && complaintClauses.isNotEmpty()) clinicalSource else ""),
            associatedComplaints = pick(base.associatedComplaints, if (complaintClauses.size > 1) complaintClauses.drop(1).joinToString("; ") else ""),
            pastHistoryRows = finalPast,
            familyHistoryRows = finalFam,
            appetite = pick(base.appetite, extractedAppetite),
            thirst = pick(base.thirst, extractedThirst),
            desire = pick(base.desire, extractedDesire),
            aversion = pick(base.aversion, extractedAversion),
            urine = pick(base.urine, extractedUrine),
            bowel = pick(base.bowel, extractedBowel),
            perspiration = pick(base.perspiration, extractedPerspiration),
            sleep = pick(base.sleep, extractedSleep),
            dream = pick(base.dream, extractedDream),
            thermalState = pick(base.thermalState, extractedThermal, defaultSentinel = "Ambithermal"),
            addiction = pick(base.addiction, extractedAddiction),
            allergy = pick(base.allergy, extractedAllergy),
            temperature = pick(base.temperature, extractedTemp),
            pulse = pick(base.pulse, extractedPulse),
            rr = pick(base.rr, extractedRr),
            bp = pick(base.bp, extractedBp),
            menstrualApplicable = if (hasMenstrual) true else base.menstrualApplicable,
            menarche = pick(base.menarche, extractedMenarche),
            lmp = pick(base.lmp, extractedLmp),
            cycleRegular = extractedCycleReg,
            menstrualDuration = pick(base.menstrualDuration, extractedMensesDur),
            characterOfMenses = pick(base.characterOfMenses, extractedMensesChar),
            obstetricApplicable = if (extractedGpal.isNotBlank()) true else base.obstetricApplicable,
            gpal = pick(base.gpal, extractedGpal),
            height = pick(base.height, extractedHeight),
            weight = pick(base.weight, extractedWeight),
            investigationBlood = pick(base.investigationBlood, extractedBloodInv),
            investigationRadiology = pick(base.investigationRadiology, extractedRadiology),
            provisionalDiagnosis = pick(base.provisionalDiagnosis, extractedProvisionalDiag),
            predominantMiasm = pick(base.predominantMiasm, extractedMiasm, defaultSentinel = "Psoric"),
            mentalLifeSpan = pick(base.mentalLifeSpan, extractedMind),
            symptomAnalysisList = finalAnalysis,
            symptomEvaluationList = finalEval,
            totalityNotes = if (totality.isNotBlank()) pick(base.totalityNotes, totality) else base.totalityNotes
        )

        return summarizeResult(
            form = updated,
            isAcute = isAcute,
            thermalExplicit = extractedThermal.isNotBlank(),
            usedCloud = false,
            groundingMap = groundingMap
        )
    }

    internal fun isDemographicOnlySegment(text: String): Boolean {
        val stripped = text.trim()
            .replace(Regex("""\b\d{1,3}\s*(?:yrs?|years?|yr|y|saal)?\s*[/,\s\-]*\b(?:male|female|m|f)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b(?:age|sex|name|sr|opd)\s*[:=]?""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b(?:yrs?|years?|yr|saal|male|female|married|single|widowed|divorced)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b\d+\b"""), " ")
            .replace(Regex("""[^a-zA-Z\s]"""), " ")
            .trim()
        if (stripped.isBlank()) return true
        val words = stripped.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() && it !in STOP_WORDS }
        if (words.isEmpty()) return true
        // If NO clinical signal word exists and only 1-3 short words remain (like a patient name "rudra" or "ramesh patel"), it is purely demographic!
        return words.size <= 3 && words.none { w -> CLINICAL_SIGNAL_TERMS.any { w.contains(it) || it.contains(w) && w.length >= 4 } }
    }

    private fun isNegatedClause(clause: String): Boolean {
        val lower = clause.trim().lowercase()
        return lower.startsWith("no ") || lower.startsWith("nil") || lower.startsWith("never ") ||
            lower.startsWith("without ") || lower.startsWith("absent ") || lower.contains(" nahi hai")
    }

    private fun hasClinicalSignal(text: String): Boolean {
        val lower = text.lowercase()
        if (Regex("""\b(?:worse|better|agg|amel|since|for\s+\d)\b""").containsMatchIn(lower)) return true
        return CLINICAL_SIGNAL_TERMS.any { term ->
            Regex("""\b${Regex.escape(term)}""").containsMatchIn(lower)
        }
    }

    private fun extractContentTokens(text: String): List<String> =
        text.lowercase()
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()

    private fun capitalizeProperName(raw: String): String =
        raw.trim().split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }

    private fun normalizeSex(raw: String): String = when {
        raw.equals("M", ignoreCase = true) || raw.equals("Male", ignoreCase = true) -> "Male"
        raw.equals("F", ignoreCase = true) || raw.equals("Female", ignoreCase = true) -> "Female"
        else -> ""
    }

    private fun normalizeAge(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val digits = Regex("""\d{1,3}""").find(trimmed)?.value ?: return trimmed
        return if (trimmed.contains("yr", true) || trimmed.contains("month", true)) trimmed else "$digits yrs"
    }

    private fun normalizeHinglishClinically(raw: String): String {
        return raw
            .replace("""\b(?:sar|sir|mathe|mathu)\s+(?:me\s+)?(?:dard|dukhava|dukhav)\b""".toRegex(RegexOption.IGNORE_CASE), "headache")
            .replace("""\b(?:pet)\s+(?:me\s+)?(?:dard|dukhava|dukhav)\b""".toRegex(RegexOption.IGNORE_CASE), "abdomen pain")
            .replace("""\b(?:gale)\s+(?:me\s+)?(?:dard|kharaash)\b""".toRegex(RegexOption.IGNORE_CASE), "throat pain")
            .replace("""\b(?:jodon|ghutne)\s+(?:me\s+)?(?:dard)\b""".toRegex(RegexOption.IGNORE_CASE), "joint pain")
            .replace("""\bkamar\s+(?:me\s+)?dard\b""".toRegex(RegexOption.IGNORE_CASE), "backache pain")
            .replace("""\bchakkar\b""".toRegex(RegexOption.IGNORE_CASE), "vertigo")
            .replace("""\bulti\b""".toRegex(RegexOption.IGNORE_CASE), "vomiting")
            .replace("""\bkhansi\b""".toRegex(RegexOption.IGNORE_CASE), "cough")
            .replace("""\bbukhar\b""".toRegex(RegexOption.IGNORE_CASE), "fever")
            .replace("""\bpasina\b""".toRegex(RegexOption.IGNORE_CASE), "perspiration")
            .replace("""\bjalan\b""".toRegex(RegexOption.IGNORE_CASE), "burning")
            .replace("""\bkhujli\b""".toRegex(RegexOption.IGNORE_CASE), "itching")
            .replace("""\b(?:thakan|kamzori)\b""".toRegex(RegexOption.IGNORE_CASE), "weakness")
            .replace("""\bsujan\b""".toRegex(RegexOption.IGNORE_CASE), "swelling")
            .replace("""\b(?:bhookh\s+nahi|bhookh\s+kam)\b""".toRegex(RegexOption.IGNORE_CASE), "loss of appetite")
            .replace("""\bpyas\s+nahi\b""".toRegex(RegexOption.IGNORE_CASE), "no thirst")
            .replace("""\b(?:neend\s+nahi|neend\s+kam)\b""".toRegex(RegexOption.IGNORE_CASE), "sleeplessness")
            .replace("""\bdhoop\b""".toRegex(RegexOption.IGNORE_CASE), "sunlight")
            .replace("""\braat\b""".toRegex(RegexOption.IGNORE_CASE), "night")
            .replace("""\b(?:savare|subah)\b""".toRegex(RegexOption.IGNORE_CASE), "morning")
            .replace("""\bthand\s+lagti\b""".toRegex(RegexOption.IGNORE_CASE), "chilly")
            .replace("""\bgarmi\s+(?:jyada|lagti)\b""".toRegex(RegexOption.IGNORE_CASE), "hot patient")
            .replace("""\bme\s+badhta\s+hai\b""".toRegex(RegexOption.IGNORE_CASE), "worse")
            .replace("""\baaram\s+milta\b""".toRegex(RegexOption.IGNORE_CASE), "better")
            .replace("""\bchinta\b""".toRegex(RegexOption.IGNORE_CASE), "anxiety")
            .replace("""\b(?:dar|bhay)\b""".toRegex(RegexOption.IGNORE_CASE), "fear")
            .replace("""\bghabrahat\b""".toRegex(RegexOption.IGNORE_CASE), "anxious restlessness")
            .replace("""\b(?:kadak\s+sandas|kabz)\b""".toRegex(RegexOption.IGNORE_CASE), "hard stool")
            .replace("""\bpatle\s+dast\b""".toRegex(RegexOption.IGNORE_CASE), "loose stools")
            .replace("""\bpeshab\b""".toRegex(RegexOption.IGNORE_CASE), "urine")
            .replace("""\bmahavari\b""".toRegex(RegexOption.IGNORE_CASE), "menses")
    }

    private fun summarizeResult(
        form: ClinicalFormData,
        isAcute: Boolean,
        thermalExplicit: Boolean,
        usedCloud: Boolean,
        groundingMap: Map<String, String>
    ): QuickCaseParseResult {
        val filled = linkedSetOf<String>()
        if (form.name.isNotBlank() || form.age.isNotBlank() || form.sex.isNotBlank() || form.occupation.isNotBlank() || form.address.isNotBlank()) {
            filled.add("Case Identification")
        }
        if (isAcute) {
            if (form.lsmcRows.any { it.location.isNotBlank() || it.sensation.isNotBlank() || it.modality.isNotBlank() }) {
                filled.add("Chief Complaints (LSMC with O.D.P.)")
            }
        } else {
            if (form.chronicChiefComplaint.isNotBlank()) filled.add("Chief Complaints")
            if (form.onset.isNotBlank() || form.duration.isNotBlank() || form.progress.isNotBlank()) {
                filled.add("O.D.P. (Onset, Duration, Progress)")
            }
            if (form.hpcNarrative.isNotBlank()) filled.add("History of Presenting Complaint (Chronic)")
            if (form.pastHistoryRows.any { it.disease.isNotBlank() }) filled.add("Past Medical & Surgical History")
            if (form.familyHistoryRows.any { it.healthIllness.isNotBlank() }) filled.add("Family History")
            if (form.miasmaticNotes.isNotBlank()) filled.add("Miasmatic Evaluation")
        }
        if (form.associatedComplaints.isNotBlank()) filled.add("Associated Complaints")
        if (listOf(form.appetite, form.thirst, form.desire, form.aversion, form.urine, form.bowel, form.perspiration, form.sleep, form.dream, form.tendencyTo, form.addiction, form.allergy).any { it.isNotBlank() } || thermalExplicit) {
            filled.add("Personal History")
        }
        if (listOf(form.temperature, form.pulse, form.rr, form.bp).any { it.isNotBlank() }) {
            filled.add("Vital Examination")
        }
        if (form.menstrualApplicable) filled.add("Menstrual History (if applicable)")
        if (form.obstetricApplicable || form.gpal.isNotBlank()) filled.add("Patient's Obstetric History (if applicable)")
        if (listOf(form.consciousness, form.built, form.height, form.weight, form.skin, form.conjunctiva, form.tongue).any { it.isNotBlank() }) {
            filled.add("General Physical Examination")
        }
        if (listOf(form.respiratorySystem, form.cardiovascularSystem, form.gastrointestinalSystem, form.centralNervousSystem).any { it.isNotBlank() }) {
            filled.add("Systemic Examination")
        }
        if (listOf(form.investigationBlood, form.investigationUrine, form.investigationRadiology, form.investigationOther).any { it.isNotBlank() }) {
            filled.add("Clinical Investigations")
        }
        if (form.provisionalDiagnosis.isNotBlank()) filled.add("Provisional Diagnosis")
        if (form.finalDiagnosis.isNotBlank()) filled.add("Final Diagnosis")
        if (form.clinicianObservation.isNotBlank()) filled.add("Clinician's Observation")
        if (form.mentalLifeSpan.isNotBlank()) {
            filled.add(if (isAcute) "Acute Mental State & Personality" else "Mental & Life Span Narrative")
        }
        if (form.symptomAnalysisList.isNotEmpty()) filled.add("Analysis of Symptoms")
        if (form.symptomEvaluationList.isNotEmpty()) filled.add("Evaluation of Symptoms")
        if (form.totalityNotes.isNotBlank()) filled.add("Totality of Symptoms")

        val gaps = buildList {
            if (form.thirst.isBlank()) add("Thirst")
            if (!thermalExplicit && form.thermalState.equals("Ambithermal", ignoreCase = true)) add("Thermal state")
            if (form.mentalLifeSpan.isBlank()) add("Mental state")
            if (form.sleep.isBlank()) add("Sleep")
        }

        return QuickCaseParseResult(
            updatedForm = form,
            filledStepTitles = filled,
            missingClinicalGaps = gaps,
            usedCloudAi = usedCloud,
            symptomGrounding = groundingMap,
            clinicalSymptomCount = form.symptomAnalysisList.size
        )
    }
}
