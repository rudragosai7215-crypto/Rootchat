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
    val usedCloudAi: Boolean
)

/**
 * Hybrid online (Gemini 2.5 Flash) + offline clinical & Hinglish/negation-aware
 * parser that populates all Acute (21 steps) and Chronic (27 steps) Proforma fields
 * from a single free-text narrative while preserving existing non-empty entries when requested.
 */
object QuickCaseIntakeEngine {

    private val intakeModel by lazy {
        try {
            Firebase.ai.generativeModel(
                modelName = "gemini-2.5-flash",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                }
            )
        } catch (e: Throwable) {
            Log.w("QuickCaseEngine", "Firebase AI unavailable: ${e.message}")
            null
        }
    }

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

        val aiJson = callGeminiIntake(trimmed, isAcute)
        val result = if (aiJson != null) {
            mergeJsonIntoForm(aiJson, isAcute, existingForm, fillEmptyOnly, usedCloud = true)
        } else {
            runOfflineExtraction(trimmed, isAcute, existingForm, fillEmptyOnly)
        }
        result
    }

    private suspend fun callGeminiIntake(narrative: String, isAcute: Boolean): JSONObject? {
        val model = intakeModel ?: return null
        val prompt = """
            You are an expert classical homeopathic clinical scribe.
            Extract structured Proforma fields from the doctor's clinical summary below.
            The note may be in English, Hindi/Hinglish, or Gujarati/Gujlish; output clean clinical English values ONLY.
            Handle negations carefully (e.g., "no thirst" -> "Thirstless"; "no diabetes" -> do NOT add Diabetes).
            Leave any unmentioned field as an empty string "" or empty array [].

            Case Type: ${if (isAcute) "ACUTE (LSMC + ODP focus)" else "CHRONIC (Constitutional, Past/Family History, Miasm focus)"}
            Narrative:
            "$narrative"

            Return JSON strictly in this schema:
            {
              "name": "",
              "age": "",
              "sex": "",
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
              "temperature": "",
              "pulse": "",
              "rr": "",
              "bp": "",
              "menarche": "",
              "lmp": "",
              "characterOfMenses": "",
              "provisionalDiagnosis": "",
              "clinicianObservation": "",
              "mentalLifeSpan": "",
              "predominantMiasm": "",
              "miasmaticNotes": "",
              "symptoms": [
                {"symptomText": "", "type": "Mental General | Physical General | Mental Particular | Physical Particular", "frequency": "Uncommon | Common", "grade": "+ | ++ | +++"}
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
        usedCloud: Boolean
    ): QuickCaseParseResult {
        fun pick(existing: String, incoming: String, defaultSentinel: String = ""): String {
            val cleanIn = incoming.trim()
            if (cleanIn.isBlank()) return existing
            val existingIsUnset = existing.isBlank() ||
                (defaultSentinel.isNotBlank() && existing.equals(defaultSentinel, ignoreCase = true))
            return if (!fillEmptyOnly || existingIsUnset) cleanIn else existing
        }

        val lsmcArr = obj.optJSONArray("lsmc")
        val parsedLsmc = mutableListOf<LsmcRow>()
        if (lsmcArr != null) {
            for (i in 0 until lsmcArr.length()) {
                val r = lsmcArr.optJSONObject(i) ?: continue
                val loc = r.optString("location", "").trim()
                val sens = r.optString("sensation", "").trim()
                val mod = r.optString("modality", "").trim()
                val conc = r.optString("concomitant", "").trim()
                if (loc.isNotBlank() || sens.isNotBlank() || mod.isNotBlank() || conc.isNotBlank()) {
                    parsedLsmc.add(LsmcRow(location = loc, sensation = sens, modality = mod, concomitant = conc))
                }
            }
        }
        val existingHasLsmc = base.lsmcRows.any {
            it.location.isNotBlank() || it.sensation.isNotBlank() || it.modality.isNotBlank() || it.concomitant.isNotBlank()
        }
        val finalLsmc = if (parsedLsmc.isNotEmpty() && (!fillEmptyOnly || !existingHasLsmc)) {
            parsedLsmc
        } else {
            base.lsmcRows
        }

        val pastArr = obj.optJSONArray("pastHistory")
        val parsedPast = mutableListOf<PastHistoryRow>()
        if (pastArr != null) {
            for (i in 0 until pastArr.length()) {
                val r = pastArr.optJSONObject(i) ?: continue
                val d = r.optString("disease", "").trim()
                val dur = r.optString("duration", "").trim()
                val tr = r.optString("treatment", "").trim()
                if (d.isNotBlank() || dur.isNotBlank() || tr.isNotBlank()) {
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
                if (rel.isNotBlank() || ill.isNotBlank()) {
                    parsedFam.add(FamilyHistoryRow(no = "${parsedFam.size + 1}", relationship = rel, healthIllness = ill, aliveDead = status))
                }
            }
        }
        val existingHasFam = base.familyHistoryRows.any { it.relationship.isNotBlank() || it.healthIllness.isNotBlank() }
        val finalFam = if (parsedFam.isNotEmpty() && (!fillEmptyOnly || !existingHasFam)) parsedFam else base.familyHistoryRows

        val symArr = obj.optJSONArray("symptoms")
        val parsedAnalysis = mutableListOf<SymptomAnalysisItem>()
        val parsedEval = mutableListOf<SymptomEvaluationItem>()
        if (symArr != null) {
            for (i in 0 until symArr.length()) {
                val sObj = symArr.optJSONObject(i) ?: continue
                val text = sObj.optString("symptomText", "").trim()
                if (text.isBlank()) continue
                val rawType = sObj.optString("type", "Physical Particular").trim()
                val type = when {
                    rawType.contains("Mental", ignoreCase = true) && rawType.contains("General", ignoreCase = true) -> KentHierarchyHelper.MENTAL_GENERAL
                    rawType.contains("Mental", ignoreCase = true) -> KentHierarchyHelper.MENTAL_PARTICULAR
                    rawType.contains("General", ignoreCase = true) -> KentHierarchyHelper.PHYSICAL_GENERAL
                    else -> KentHierarchyHelper.PHYSICAL_PARTICULAR
                }
                val freq = if (sObj.optString("frequency", "").contains("Uncommon", ignoreCase = true)) {
                    KentHierarchyHelper.FREQ_UNCOMMON
                } else {
                    KentHierarchyHelper.FREQ_COMMON
                }
                val grade = when (sObj.optString("grade", "+").trim()) {
                    "+++", "3" -> "+++"
                    "++", "2" -> "++"
                    else -> "+"
                }
                parsedAnalysis.add(SymptomAnalysisItem(symptomText = text, type = type, frequency = freq))
                parsedEval.add(SymptomEvaluationItem(symptomText = text, grade = grade, type = type, frequency = freq))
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
        val normMarital = listOf("Single", "Married", "Widowed", "Divorced", "Child")
            .firstOrNull { it.equals(rawMarital, ignoreCase = true) }.orEmpty()

        val rawThermal = obj.optString("thermalState", "").trim()
        val normThermal = when {
            rawThermal.contains("chilly", ignoreCase = true) -> "Chilly"
            rawThermal.contains("hot", ignoreCase = true) -> "Hot"
            rawThermal.contains("ambi", ignoreCase = true) -> "Ambithermal"
            else -> ""
        }

        val rawMiasm = obj.optString("predominantMiasm", "").trim()
        val normMiasm = listOf("Psoric", "Sycotic", "Syphilitic", "Tubercular", "Mixed")
            .firstOrNull { rawMiasm.contains(it, ignoreCase = true) }.orEmpty()

        val menarcheVal = obj.optString("menarche", "").trim()
        val lmpVal = obj.optString("lmp", "").trim()
        val mensesChar = obj.optString("characterOfMenses", "").trim()
        val hasMenstrual = menarcheVal.isNotBlank() || lmpVal.isNotBlank() || mensesChar.isNotBlank()

        val updated = base.copy(
            date = base.date.ifBlank { KentObservationsCatalog.todayDateFormatted() },
            name = pick(base.name, obj.optString("name", "")),
            age = pick(base.age, obj.optString("age", "")),
            sex = pick(base.sex, obj.optString("sex", "")),
            occupation = pick(base.occupation, obj.optString("occupation", "")),
            maritalStatus = pick(base.maritalStatus, normMarital, defaultSentinel = "Single"),
            address = pick(base.address, obj.optString("address", "")),
            lsmcRows = finalLsmc,
            acuteOdp = pick(base.acuteOdp, obj.optString("acuteOdp", "")),
            chronicChiefComplaint = pick(base.chronicChiefComplaint, obj.optString("chronicChiefComplaint", "")),
            onset = pick(base.onset, obj.optString("onset", "")),
            duration = pick(base.duration, obj.optString("duration", "")),
            progress = pick(base.progress, obj.optString("progress", "")),
            hpcNarrative = pick(base.hpcNarrative, obj.optString("hpcNarrative", "")),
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
            temperature = pick(base.temperature, obj.optString("temperature", "")),
            pulse = pick(base.pulse, obj.optString("pulse", "")),
            rr = pick(base.rr, obj.optString("rr", "")),
            bp = pick(base.bp, obj.optString("bp", "")),
            menstrualApplicable = if (hasMenstrual) true else base.menstrualApplicable,
            menarche = pick(base.menarche, menarcheVal),
            lmp = pick(base.lmp, lmpVal),
            characterOfMenses = pick(base.characterOfMenses, mensesChar),
            provisionalDiagnosis = pick(base.provisionalDiagnosis, obj.optString("provisionalDiagnosis", "")),
            clinicianObservation = pick(base.clinicianObservation, obj.optString("clinicianObservation", "")),
            mentalLifeSpan = pick(base.mentalLifeSpan, obj.optString("mentalLifeSpan", "")),
            predominantMiasm = pick(base.predominantMiasm, normMiasm, defaultSentinel = "Psoric"),
            miasmaticNotes = pick(base.miasmaticNotes, obj.optString("miasmaticNotes", "")),
            symptomAnalysisList = finalAnalysis,
            symptomEvaluationList = finalEval,
            totalityNotes = pick(base.totalityNotes, generatedTotality)
        )

        return summarizeResult(updated, isAcute, normThermal.isNotBlank(), usedCloud)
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

        // 1. Identification (Name, Age, Sex)
        val nameRegex = Regex("""^([A-Z][a-zA-Z]+(?:\s+[A-Z][a-zA-Z]+){0,2})\s*(?:,|-|\d)""")
        val extractedName = nameRegex.find(raw.trim())?.groupValues?.get(1)?.trim()
            ?.takeIf { it.lowercase() !in setOf("patient", "chronic", "acute", "chief", "mind", "headache", "fever") }
            .orEmpty()

        val ageSexMatch = Regex("""(\d{1,3})\s*(?:yrs?|years?|y)?\s*[/,\s]*(Male|Female|M|F)\b""", RegexOption.IGNORE_CASE).find(raw)
        val extractedAge = ageSexMatch?.groupValues?.get(1)?.let { "$it yrs" }
            ?: Regex("""\b(\d{1,3})\s*(?:yrs?|years?|saal)\b""", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)?.let { "$it yrs" }
            .orEmpty()
        val rawSex = ageSexMatch?.groupValues?.get(2).orEmpty()
        val extractedSex = when {
            rawSex.equals("M", ignoreCase = true) || rawSex.equals("Male", ignoreCase = true) -> "Male"
            rawSex.equals("F", ignoreCase = true) || rawSex.equals("Female", ignoreCase = true) -> "Female"
            else -> ""
        }

        // 2. Vitals
        val tempMatch = Regex("""(?:temp(?:erature)?|fever)\s*[:=]?\s*([\d.]+\s*°?\s*[FC]?)""", RegexOption.IGNORE_CASE).find(raw)
        val extractedTemp = if (lower.contains("no fever") || lower.contains("afebrile")) "" else tempMatch?.groupValues?.get(1)?.trim().orEmpty()
        val bpMatch = Regex("""\bBP\s*[:=]?\s*(\d{2,3}\s*/\s*\d{2,3}(?:\s*mmHg)?)""", RegexOption.IGNORE_CASE).find(raw)
        val extractedBp = bpMatch?.groupValues?.get(1)?.replace("\\s+".toRegex(), "")?.let {
            if (it.contains("mm", ignoreCase = true)) it else "$it mmHg"
        }.orEmpty()
        val pulseMatch = Regex("""\bpulse\s*[:=]?\s*(\d{2,3})""", RegexOption.IGNORE_CASE).find(raw)
        val extractedPulse = pulseMatch?.groupValues?.get(1)?.let { "$it /min" }.orEmpty()
        val rrMatch = Regex("""\bRR\s*[:=]?\s*(\d{1,2})""", RegexOption.IGNORE_CASE).find(raw)
        val extractedRr = rrMatch?.groupValues?.get(1)?.let { "$it /min" }.orEmpty()

        // 3. Thermal (negation-safe)
        val extractedThermal = when {
            Regex("""\b(chilly|cold agg|sensitive to cold|feels cold|thand lagti)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Chilly"
            Regex("""\b(hot patient|warm room agg|heat agg|burning soles|garmi jyada)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Hot"
            Regex("""\bambithermal\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Ambithermal"
            else -> ""
        }

        // 4. Thirst, Appetite, Desires, Aversion (with negation protection)
        val extractedThirst = when {
            Regex("""\b(no thirst|thirstless|without thirst|absence of thirst|pyas nahi)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Thirstless"
            Regex("""\b(small sips|little and often|small quantities)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Frequent small sips"
            Regex("""\b(unquenchable|extreme thirst|excessive thirst|large quantities|lots of cold water)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Increased / Large quantities"
            Regex("""\bthirst\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) && !lower.contains("no thirst") -> "Present"
            else -> ""
        }

        val extractedAppetite = when {
            Regex("""\b(no appetite|loss of appetite|poor appetite|anorexia)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Decreased / Poor"
            Regex("""\b(ravenous|increased appetite|easy satiety)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Ravenous / Easy satiety"
            else -> ""
        }

        val desiresMatch = Regex("""(?:desires?|craving(?:s)?(?:\s+for)?)\s+([^.,;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedDesire = desiresMatch?.groupValues?.get(1)?.trim().orEmpty()
        val aversionMatch = Regex("""aversion(?:\s+to)?\s+([^.,;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedAversion = aversionMatch?.groupValues?.get(1)?.trim().orEmpty()

        val extractedBowel = when {
            Regex("""\b(constipat|hard\s*(?:knotty|dry)?\s*stool|ineffectual urging)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Constipation / Hard stool"
            Regex("""\b(diarrh|loose\s*stools?|loose\s*motions?|watery stool)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "Loose / Diarrhoeic stools"
            else -> ""
        }

        val extractedSleep = when {
            Regex("""\b(sleeplessness|insomnia|cannot sleep|wakes?\s*(?:at|around)?\s*\d+\s*a\.?m\.?|disturbed sleep)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) ->
                Regex("""(sleeplessness|insomnia|waking[^.,;\n]*)""", RegexOption.IGNORE_CASE).find(normalized)?.value ?: "Disturbed / Sleeplessness"
            else -> ""
        }

        // 5. Mental Symptoms
        val mentalClauses = normalized.split(".", ";", "\n")
            .map { it.trim() }
            .filter { clause ->
                clause.length >= 4 && listOf("fear", "anxi", "restless", "weep", "sad", "depress", "irritable", "anger", "consolation", "memory", "obstinate", "grief", "alone")
                    .any { clause.lowercase().contains(it) }
            }
        val extractedMind = mentalClauses.distinct().joinToString(". ")

        // 6. Modality & Location / Sensation extraction
        val modalities = mutableListOf<String>()
        Regex("""(?:worse|agg\.?|aggravated)\s*(?:from|by|in|at|after)?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE)
            .findAll(normalized)
            .forEach { m -> modalities.add("< ${m.groupValues[1].trim()}") }
        Regex("""(?:better|amel\.?|relieved)\s*(?:from|by|in|with)?\s*([^.,;\n]+)""", RegexOption.IGNORE_CASE)
            .findAll(normalized)
            .forEach { m -> modalities.add("> ${m.groupValues[1].trim()}") }
        val modalitySummary = modalities.distinct().joinToString(" · ")

        val sensations = listOf("throbbing", "pulsating", "burning", "stitching", "cutting", "pressing", "aching", "cramping", "stiffness", "tearing", "bursting")
            .filter { lower.contains(it) }
        val locations = listOf("forehead", "temples", "occiput", "head", "eye", "ear", "nose", "throat", "stomach", "abdomen", "chest", "back", "lumbar", "knee", "joints", "soles", "skin")
            .filter { lower.contains(it) }

        val firstComplaintClause = normalized.split(".", ";", "\n")
            .map { it.trim() }
            .firstOrNull { cl ->
                cl.length >= 5 && cl != extractedName &&
                    !Regex("""^(temp|bp|pulse|rr|thermal|thirst|desire|aversion|past|family)\b""", RegexOption.IGNORE_CASE).containsMatchIn(cl)
            }.orEmpty()

        val lsmcBuilt = if (locations.isNotEmpty() || sensations.isNotEmpty() || modalitySummary.isNotBlank() || firstComplaintClause.isNotBlank()) {
            LsmcRow(
                location = locations.joinToString(", ").replaceFirstChar { it.uppercase() }.ifBlank { firstComplaintClause.take(40) },
                sensation = sensations.joinToString(", ").replaceFirstChar { it.uppercase() },
                modality = modalitySummary,
                concomitant = extractedMind.takeIf { it.isNotBlank() } ?: ""
            )
        } else null

        val durationMatch = Regex("""(?:since|for)\s+(\d+\s+(?:hours?|days?|weeks?|months?|years?))""", RegexOption.IGNORE_CASE).find(normalized)
        val extractedDuration = durationMatch?.groupValues?.get(1).orEmpty()

        // 7. Past & Family History (Negation safe)
        val pastClause = Regex("""(?:past\s*(?:hx|history)|history of)\s*[:\-]?\s*([^.;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()
        val famClause = Regex("""(?:family\s*(?:hx|history))\s*[:\-]?\s*([^.;\n]+)""", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)?.trim().orEmpty()

        val finalPast = if (pastClause.isNotBlank() && !pastClause.startsWith("no ", true) && !pastClause.startsWith("nil", true) && (!fillEmptyOnly || base.pastHistoryRows.all { it.disease.isBlank() })) {
            listOf(PastHistoryRow(no = "1", disease = pastClause))
        } else base.pastHistoryRows

        val finalFam = if (famClause.isNotBlank() && !famClause.startsWith("no ", true) && !famClause.startsWith("nil", true) && (!fillEmptyOnly || base.familyHistoryRows.all { it.healthIllness.isBlank() })) {
            listOf(FamilyHistoryRow(no = "1", relationship = famClause.substringBefore(":", "Family").trim(), healthIllness = famClause.substringAfter(":", famClause).trim()))
        } else base.familyHistoryRows

        // 8. Analysis & Evaluation auto-population
        val analysisItems = mutableListOf<SymptomAnalysisItem>()
        val evalItems = mutableListOf<SymptomEvaluationItem>()
        if (extractedMind.isNotBlank()) {
            val cleanMind = extractedMind.take(120)
            analysisItems.add(SymptomAnalysisItem(cleanMind, KentHierarchyHelper.MENTAL_GENERAL, KentHierarchyHelper.FREQ_UNCOMMON))
            evalItems.add(SymptomEvaluationItem(cleanMind, "+++", KentHierarchyHelper.MENTAL_GENERAL, KentHierarchyHelper.FREQ_UNCOMMON))
        }
        val genList = buildList {
            if (extractedThermal.isNotBlank()) add("$extractedThermal thermal state")
            if (extractedThirst.isNotBlank()) add(extractedThirst)
            if (extractedDesire.isNotBlank()) add("Desires $extractedDesire")
            if (extractedAversion.isNotBlank()) add("Aversion to $extractedAversion")
            if (extractedBowel.isNotBlank()) add(extractedBowel)
        }
        genList.forEach { g ->
            analysisItems.add(SymptomAnalysisItem(g, KentHierarchyHelper.PHYSICAL_GENERAL, KentHierarchyHelper.FREQ_UNCOMMON))
            evalItems.add(SymptomEvaluationItem(g, "++", KentHierarchyHelper.PHYSICAL_GENERAL, KentHierarchyHelper.FREQ_UNCOMMON))
        }
        if (firstComplaintClause.isNotBlank()) {
            val particText = if (modalitySummary.isNotBlank() && !firstComplaintClause.contains(modalitySummary)) {
                "$firstComplaintClause ($modalitySummary)".take(140)
            } else {
                firstComplaintClause.take(140)
            }
            analysisItems.add(SymptomAnalysisItem(particText, KentHierarchyHelper.PHYSICAL_PARTICULAR, KentHierarchyHelper.FREQ_COMMON))
            evalItems.add(SymptomEvaluationItem(particText, "++", KentHierarchyHelper.PHYSICAL_PARTICULAR, KentHierarchyHelper.FREQ_COMMON))
        }

        val finalAnalysis = if (analysisItems.isNotEmpty() && (!fillEmptyOnly || base.symptomAnalysisList.isEmpty())) analysisItems else base.symptomAnalysisList
        val finalEval = if (evalItems.isNotEmpty() && (!fillEmptyOnly || base.symptomEvaluationList.isEmpty())) evalItems else base.symptomEvaluationList
        val totality = finalEval.mapIndexed { idx, it -> "${idx + 1}. ${it.symptomText} (${it.grade})" }.joinToString("\n")

        val existingHasLsmc = base.lsmcRows.any { it.location.isNotBlank() || it.sensation.isNotBlank() || it.modality.isNotBlank() }
        val finalLsmc = if (lsmcBuilt != null && (!fillEmptyOnly || !existingHasLsmc)) listOf(lsmcBuilt) else base.lsmcRows

        val updated = base.copy(
            date = base.date.ifBlank { KentObservationsCatalog.todayDateFormatted() },
            name = pick(base.name, extractedName),
            age = pick(base.age, extractedAge),
            sex = pick(base.sex, extractedSex),
            lsmcRows = finalLsmc,
            acuteOdp = pick(base.acuteOdp, if (isAcute) extractedDuration else ""),
            chronicChiefComplaint = pick(base.chronicChiefComplaint, if (!isAcute) firstComplaintClause else ""),
            duration = pick(base.duration, if (!isAcute) extractedDuration else ""),
            hpcNarrative = pick(base.hpcNarrative, if (!isAcute) normalized else ""),
            pastHistoryRows = finalPast,
            familyHistoryRows = finalFam,
            appetite = pick(base.appetite, extractedAppetite),
            thirst = pick(base.thirst, extractedThirst),
            desire = pick(base.desire, extractedDesire),
            aversion = pick(base.aversion, extractedAversion),
            bowel = pick(base.bowel, extractedBowel),
            sleep = pick(base.sleep, extractedSleep),
            thermalState = pick(base.thermalState, extractedThermal, defaultSentinel = "Ambithermal"),
            temperature = pick(base.temperature, extractedTemp),
            pulse = pick(base.pulse, extractedPulse),
            rr = pick(base.rr, extractedRr),
            bp = pick(base.bp, extractedBp),
            mentalLifeSpan = pick(base.mentalLifeSpan, extractedMind),
            symptomAnalysisList = finalAnalysis,
            symptomEvaluationList = finalEval,
            totalityNotes = pick(base.totalityNotes, totality)
        )

        return summarizeResult(updated, isAcute, extractedThermal.isNotBlank(), usedCloud = false)
    }

    private fun normalizeHinglishClinically(raw: String): String {
        return raw
            .replace("\\b(sar|sir|mathe|mathu)\\s+(me\\s+)?(dard|dukhava|dukhav)\\b".toRegex(RegexOption.IGNORE_CASE), "headache")
            .replace("\\bdhoop\\b".toRegex(RegexOption.IGNORE_CASE), "sunlight")
            .replace("\\braat\\b".toRegex(RegexOption.IGNORE_CASE), "night")
            .replace("\\bsavare|subah\\b".toRegex(RegexOption.IGNORE_CASE), "morning")
            .replace("\\bthand\\s+lagti\\b".toRegex(RegexOption.IGNORE_CASE), "chilly")
            .replace("\\bme\\s+badhta\\s+hai\\b".toRegex(RegexOption.IGNORE_CASE), "worse")
            .replace("\\baaram\\s+milta\\b".toRegex(RegexOption.IGNORE_CASE), "better")
            .replace("\\bchinta\\b".toRegex(RegexOption.IGNORE_CASE), "anxiety")
            .replace("\\b(dar|bhay)\\b".toRegex(RegexOption.IGNORE_CASE), "fear")
            .replace("\\bghabrahat\\b".toRegex(RegexOption.IGNORE_CASE), "anxious restlessness")
            .replace("\\bkadak\\s+sandas\\b".toRegex(RegexOption.IGNORE_CASE), "hard stool")
    }

    private fun summarizeResult(
        form: ClinicalFormData,
        isAcute: Boolean,
        thermalExplicit: Boolean,
        usedCloud: Boolean
    ): QuickCaseParseResult {
        val filled = linkedSetOf<String>()
        if (form.name.isNotBlank() || form.age.isNotBlank() || form.sex.isNotBlank()) filled.add("Case Identification")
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
        if (listOf(form.appetite, form.thirst, form.desire, form.aversion, form.bowel, form.sleep).any { it.isNotBlank() } || thermalExplicit) {
            filled.add("Personal History")
        }
        if (listOf(form.temperature, form.pulse, form.rr, form.bp).any { it.isNotBlank() }) {
            filled.add("Vital Examination")
        }
        if (form.menstrualApplicable) filled.add("Menstrual History (if applicable)")
        if (form.provisionalDiagnosis.isNotBlank()) filled.add("Provisional Diagnosis")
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
            usedCloudAi = usedCloud
        )
    }
}
