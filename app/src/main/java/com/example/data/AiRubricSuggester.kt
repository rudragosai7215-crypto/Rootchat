package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

enum class AiSourceMode(val label: String) {
    CLOUD_GEMINI("Cloud AI"),
    OFFLINE_ENGINE("Offline Matcher")
}

/**
 * Data model for a database-verified rubric candidate suggested for a specific totality symptom.
 */
data class CandidateRubricSuggestion(
    val rank: Int, // 1, 2, or 3
    val rankLabel: String, // "1st Most Suitable Rubric", "2nd Suitable Rubric", "3rd Suitable Rubric"
    val rubric: RubricEntity,
    val relevanceGrade: String, // "High Relevance", "Moderate Relevance", "Complementary Rubric"
    val confidencePercent: Int = 92, // e.g. 96%, 86%, 76%
    val explanation: String
)

data class TotalitySymptomItem(
    val symptomText: String,
    val category: String = "", // e.g. "Mental General", "Mental Particular", "Physical General", "Physical Particular"
    val grade: String = "+",
    val frequency: String = "Common"
)

data class ClarificationOption(
    val label: String,
    val clarificationText: String,
    val targetChapter: String = ""
)

/**
 * Group of database-verified rubric suggestions corresponding to a single symptom from the Totality of Symptoms.
 */
data class SymptomRubricGroup(
    val symptomIndex: Int,
    val symptomText: String,
    val candidates: List<CandidateRubricSuggestion>,
    val note: String? = null,
    val isAmbiguous: Boolean = false,
    val clarificationUsed: String? = null,
    val category: String = "",
    val normalizedEnglish: String = "",
    val clarifyingQuestion: String? = null,
    val clarificationOptions: List<ClarificationOption> = emptyList(),
    val aiSourceMode: AiSourceMode = AiSourceMode.OFFLINE_ENGINE,
    val activeChapters: List<String> = emptyList()
)

/**
 * Service for generating AI-interpreted and Room-database-verified rubric candidates
 * across ALL supported repertories (Original Kent, Kent Extended, Boericke Clinical,
 * Boger BBCR, Roberts Sensations As If, and Nash Regional Leaders).
 * Uses a single batched Gemini 2.5 Flash request for whole-case totality context, with a
 * comprehensive book-aware offline clinical matcher as seamless fallback.
 */
class AiRubricSuggester(
    private val repertoryRepository: RepertoryRepository
) {
    private val semanticModel by lazy {
        try {
            Firebase.ai.generativeModel(
                modelName = "gemini-2.5-flash",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                }
            )
        } catch (e: Throwable) {
            Log.w("AiRubricSuggester", "Firebase AI Logic not initialized: ${e.message}")
            null
        }
    }

    /**
     * Checks whole-word / prefix-stem presence cleanly so substrings like "ear"
     * never falsely trigger on unrelated words like "fear", "tearing", "heart", or "early".
     */
    private fun containsWord(textLower: String, keywordLower: String): Boolean {
        if (keywordLower.isBlank()) return false
        return if (keywordLower.contains(" ")) {
            Regex("\\b${Regex.escape(keywordLower)}\\b").containsMatchIn(textLower)
        } else {
            Regex("\\b${Regex.escape(keywordLower)}(?:s|es|ed|ing)?\\b").containsMatchIn(textLower)
        }
    }

    /**
     * Cleans symptom text by removing trailing clinical ratings (+, ++, +++)
     * and category tags like "(Physical General, Common)" to ensure clean presentation.
     */
    fun cleanSymptomText(text: String): String {
        return text
            .replace("\\s*\\+{1,3}\\s*".toRegex(), " ")
            .replace("\\s*\\((Mental|Physical)[^)]*\\)".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("\\s*\\((Common|Uncommon)[^)]*\\)".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    /**
     * Extracts individual discrete symptoms from the totality records without duplicates.
     */
    fun extractTotalitySymptomItems(formData: ClinicalFormData): List<TotalitySymptomItem> {
        val items = mutableListOf<TotalitySymptomItem>()
        val seen = mutableSetOf<String>()

        fun addIfUnique(rawText: String, category: String, grade: String, freq: String) {
            val clean = cleanSymptomText(rawText)
            if (clean.length >= 3 && seen.add(clean.lowercase())) {
                items.add(
                    TotalitySymptomItem(
                        symptomText = clean,
                        category = category,
                        grade = grade,
                        frequency = freq
                    )
                )
            }
        }

        // 1. From Symptom Evaluation List (highest clinical priority)
        if (formData.symptomEvaluationList.isNotEmpty()) {
            for (item in formData.symptomEvaluationList) {
                addIfUnique(item.symptomText, item.type, item.grade, item.frequency)
            }
        }

        // 2. From Symptom Analysis List ONLY if evaluation list is empty
        if (items.isEmpty() && formData.symptomAnalysisList.isNotEmpty()) {
            for (item in formData.symptomAnalysisList) {
                addIfUnique(item.symptomText, item.type, "+", item.frequency)
            }
        }

        // 3. From totalityNotes ONLY if BOTH evaluation & analysis lists are empty
        if (items.isEmpty() && formData.totalityNotes.isNotBlank()) {
            formData.totalityNotes.lines().forEach { rawLine ->
                val stripped = rawLine
                    .replace("^\\s*(\\d+[.)\\-\\s]+|[-*•]\\s*)".toRegex(), "")
                    .trim()
                if (stripped.length >= 3 && !stripped.startsWith("//")) {
                    val catMatch = "\\((Mental General|Mental Particular|Physical General|Physical Particular)[^)]*\\)".toRegex(RegexOption.IGNORE_CASE).find(stripped)
                    val cat = catMatch?.groupValues?.get(1)?.trim() ?: ""
                    addIfUnique(stripped, cat, "+", "Common")
                }
            }
        }

        return items.take(10)
    }

    fun extractTotalitySymptoms(formData: ClinicalFormData): List<String> {
        return extractTotalitySymptomItems(formData).map { it.symptomText }
    }

    /**
     * Identifies whether a symptom expression is a mental/emotional trait or disposition
     * using word-boundary safe matching.
     */
    fun isMentalSymptom(text: String): Boolean {
        val mentalWords = listOf(
            "mind", "anxiety", "anxious", "fear", "fears", "restless", "restlessness", "delusion",
            "irritable", "irritability", "anger", "angry", "weeping", "weep", "crying", "consolation",
            "sad", "sadness", "depressed", "depression", "obstinate", "headstrong", "stubborn",
            "memory", "confusion", "jealous", "jealousy", "suspicious", "timid", "shy", "fright",
            "grief", "despair", "indifference", "apathy", "mania", "hysteria", "rage", "loquacity",
            "talkative", "hurry", "impatient", "suicidal", "cheerful", "laugh", "laughing",
            "company", "alone", "mood", "nervousness"
        )
        val lower = text.lowercase()
        return mentalWords.any { containsWord(lower, it) }
    }

    private val organChapterRules: List<Pair<List<String>, List<String>>> = listOf(
        listOf("head", "forehead", "temple", "temples", "occiput", "vertex", "brain", "migraine", "headache", "headaches") to listOf("HEAD", "VERTIGO"),
        listOf("vertigo", "dizzy", "dizziness", "giddiness", "giddy") to listOf("VERTIGO", "HEAD"),
        listOf("eye", "eyes", "vision", "pupil", "eyelid", "eyelids", "sight", "lachrymation", "photophobia") to listOf("EYE", "VISION"),
        listOf("ear", "ears", "hearing", "deafness", "tinnitus", "otorrhoea") to listOf("EAR", "HEARING"),
        listOf("nose", "coryza", "smell", "epistaxis", "sneezing", "snuffles", "nasal", "sinus") to listOf("NOSE"),
        listOf("face", "cheek", "cheeks", "jaw", "chin", "lip", "lips") to listOf("FACE"),
        listOf("mouth", "tongue", "taste", "saliva", "aphthae", "ulcer mouth") to listOf("MOUTH"),
        listOf("tooth", "teeth", "gum", "gums", "toothache") to listOf("TEETH", "MOUTH"),
        listOf("throat", "tonsil", "tonsils", "swallow", "swallowing", "pharynx") to listOf("THROAT", "EXTERNAL THROAT"),
        listOf("stomach", "vomit", "vomiting", "nausea", "eructation", "eructations", "heartburn", "indigestion", "gastric", "acidity", "epigastrium") to listOf("STOMACH"),
        listOf("abdomen", "belly", "navel", "liver", "spleen", "groin", "flatulence", "colic", "umbilicus", "bloating", "distension", "flatus") to listOf("ABDOMEN", "STOMACH"),
        listOf("stool", "stools", "loose motion", "loose motions", "loose stool", "loose stools", "constipation", "diarrhea", "diarrhoea", "rectum", "anus", "piles", "hemorrhoids", "haemorrhoids", "defecation") to listOf("STOOL", "RECTUM"),
        listOf("urinary", "urine", "bladder", "kidney", "kidneys", "prostate", "urethra", "micturition") to listOf("BLADDER", "KIDNEYS", "URINE", "URETHRA", "PROSTATE GLAND"),
        listOf("menses", "menstrual", "menstruation", "dysmenorrhea", "dysmenorrhoea", "amenorrhea", "leucorrhea", "leucorrhoea", "ovary", "uterus") to listOf("GENITALIA FEMALE"),
        listOf("cough", "coughing", "expectoration", "sputum", "sputa", "hoarseness", "larynx") to listOf("COUGH", "EXPECTORATION", "RESPIRATION", "LARYNX AND TRACHEA"),
        listOf("chest", "lung", "lungs", "breath", "breathing", "respiration", "asthma", "rib", "ribs", "dyspnea", "dyspnoea") to listOf("CHEST", "RESPIRATION", "LARYNX AND TRACHEA"),
        listOf("heart", "cardiac", "palpitation", "palpitations", "pulse") to listOf("HEART & CIRCULATION", "CHEST", "GENERALITIES"),
        listOf("blood", "anemia", "anaemia", "hemorrhage", "haemorrhage") to listOf("BLOOD", "GENERALITIES"),
        listOf("back", "spine", "lumbar", "sacrum", "scapula", "neck", "cervical", "lumbago") to listOf("BACK"),
        listOf("knee", "knees", "leg", "legs", "arm", "arms", "hand", "hands", "foot", "feet", "extremities", "joint", "joints", "shoulder", "hip", "ankle", "wrist", "finger", "sciatica") to listOf("EXTREMITIES"),
        listOf("skin", "eruption", "eruptions", "itching", "ulcer", "ulcers", "wart", "warts", "rash", "eczema", "boil", "boils", "corn", "urticaria", "ringworm", "psoriasis") to listOf("SKIN"),
        listOf("sleep", "insomnia", "sleeplessness", "dream", "dreams", "waking") to listOf("SLEEP"),
        listOf("chill", "chilliness", "shivering") to listOf("CHILL", "GENERALITIES"),
        listOf("fever", "pyrexia") to listOf("FEVER", "CHILL"),
        listOf("perspiration", "sweat", "sweating") to listOf("PERSPIRATION")
    )

    private fun isKentFamily(repertoryType: String): Boolean =
        repertoryType == RepertoryRepository.REPERTORY_ORIGINAL_KENT ||
            repertoryType == RepertoryRepository.REPERTORY_EXTENDED_KENT

    /**
     * Translates canonical Kent chapter names into the exact chapter names present in
     * the chosen repertory (Boericke 25, Boger 61, Nash 24, Roberts, or Kent 37/40).
     */
    fun mapChaptersForRepertory(kentChapters: List<String>, repertoryType: String): List<String> {
        if (kentChapters.isEmpty()) return emptyList()
        val upper = kentChapters.map { it.uppercase().trim() }.distinct()
        return when (repertoryType) {
            RepertoryRepository.REPERTORY_ORIGINAL_KENT ->
                upper.filter { RepertoryRepository.ORIGINAL_KENT_CHAPTERS.contains(it) }
            RepertoryRepository.REPERTORY_EXTENDED_KENT -> upper
            RepertoryRepository.REPERTORY_BOERICKE -> {
                val out = mutableListOf<String>()
                for (ch in upper) {
                    when (ch) {
                        "MIND" -> out.addAll(listOf("MIND", "NERVOUS SYSTEM"))
                        "VERTIGO" -> out.addAll(listOf("HEAD", "NERVOUS SYSTEM", "GENERALITIES"))
                        "HEAD" -> out.add("HEAD")
                        "EYE", "VISION" -> out.add("EYES")
                        "EAR", "HEARING" -> out.add("EARS")
                        "NOSE" -> out.add("NOSE")
                        "FACE" -> out.add("FACE")
                        "MOUTH" -> out.addAll(listOf("MOUTH", "TONGUE", "TASTE"))
                        "TEETH" -> out.addAll(listOf("TEETH", "GUMS"))
                        "THROAT", "EXTERNAL THROAT" -> out.add("THROAT")
                        "STOMACH" -> out.addAll(listOf("STOMACH", "TASTE"))
                        "ABDOMEN", "RECTUM", "STOOL" -> out.add("ABDOMEN")
                        "BLADDER", "KIDNEYS", "URINE", "URETHRA" -> out.add("URINARY SYSTEM")
                        "PROSTATE GLAND", "GENITALIA MALE" -> out.add("MALE SEXUAL SYSTEM")
                        "GENITALIA FEMALE" -> out.add("FEMALE SEXUAL SYSTEM")
                        "LARYNX AND TRACHEA", "RESPIRATION", "COUGH", "EXPECTORATION", "CHEST" ->
                            out.add("RESPIRATORY SYSTEM")
                        "BACK", "EXTREMITIES" -> out.add("LOCOMOTOR SYSTEM")
                        "BLOOD", "HEART & CIRCULATION" -> out.add("CIRCULATORY SYSTEM")
                        "SKIN" -> out.add("SKIN")
                        "FEVER" -> out.addAll(listOf("FEVER", "GENERALITIES"))
                        "SLEEP", "CHILL", "PERSPIRATION" -> out.addAll(listOf("GENERALITIES", "MODALITIES"))
                        "CLINICAL", "GENERALITIES" -> out.addAll(listOf("GENERALITIES", "MODALITIES"))
                        else -> out.add(ch)
                    }
                }
                out.distinct()
            }
            RepertoryRepository.REPERTORY_BOGER -> {
                val out = mutableListOf<String>()
                for (ch in upper) {
                    when (ch) {
                        "MIND" -> out.add("MIND")
                        "VERTIGO" -> out.addAll(listOf("VERTIGO", "SENSORIUM"))
                        "HEAD" -> out.addAll(listOf("HEADINTERNAL", "HEADEXTERNAL", "SENSORIUM"))
                        "EYE" -> out.add("EYES")
                        "VISION" -> out.add("VISION")
                        "EAR", "HEARING" -> out.add("EARS")
                        "NOSE" -> out.addAll(listOf("NOSE", "CORYZA"))
                        "FACE" -> out.add("FACE")
                        "MOUTH" -> out.addAll(listOf("MOUTH", "TASTE"))
                        "TEETH" -> out.add("TEETH")
                        "THROAT" -> out.add("THROAT")
                        "EXTERNAL THROAT" -> out.addAll(listOf("NECK", "GLANDS"))
                        "STOMACH" -> out.addAll(listOf("STOMACH", "APPETITE", "THIRST", "NAUSEA", "ERUCTATION", "HICCOUGH", "WATERBRASH"))
                        "ABDOMEN" -> out.addAll(listOf("ABDOMEN", "ABDOMENEXTERNAL", "FLATULENCE", "HYPOCHONDRIA", "INGUINAL"))
                        "RECTUM" -> out.addAll(listOf("ANUS", "STOOL", "PERINEUM"))
                        "STOOL" -> out.addAll(listOf("STOOL", "ANUS"))
                        "BLADDER", "KIDNEYS", "URETHRA", "URINE" -> out.addAll(listOf("URINARY", "URINE"))
                        "PROSTATE GLAND" -> out.addAll(listOf("PROSTATE", "URINARY"))
                        "GENITALIA MALE" -> out.addAll(listOf("MALE", "SEXUAL", "GENITALIA"))
                        "GENITALIA FEMALE" -> out.addAll(listOf("FEMALE", "MENSTRUATION", "SEXUAL", "GENITALIA"))
                        "LARYNX AND TRACHEA" -> out.addAll(listOf("LARYNX", "VOICE"))
                        "RESPIRATION" -> out.add("RESPIRATION")
                        "COUGH", "EXPECTORATION" -> out.add("COUGH")
                        "CHEST" -> out.add("CHEST")
                        "BACK" -> out.addAll(listOf("BACK", "NECK"))
                        "EXTREMITIES" -> out.addAll(listOf("UPPEREXTREMITIES", "LOWEREXTREMITIES", "BONES"))
                        "SLEEP" -> out.addAll(listOf("SLEEP", "DREAMS"))
                        "CHILL" -> out.addAll(listOf("FEVERCHILL", "FEVER", "COMPOUNDFEVER"))
                        "FEVER" -> out.addAll(listOf("FEVER", "HEAT", "COMPOUNDFEVER", "FEVERCHILL"))
                        "PERSPIRATION" -> out.add("SWEAT")
                        "SKIN" -> out.add("SKIN")
                        "BLOOD", "HEART & CIRCULATION" -> out.addAll(listOf("CIRCULATION", "BLOOD"))
                        "GENERALITIES", "CLINICAL" ->
                            out.addAll(listOf("AGGRAVATION & AMELIORATION", "TIME", "SENSATIONS & COMPLAINTS", "GLANDS"))
                        else -> out.add(ch)
                    }
                }
                out.distinct()
            }
            RepertoryRepository.REPERTORY_NASH -> {
                val out = mutableListOf<String>()
                for (ch in upper) {
                    when (ch) {
                        "MIND" -> out.add("MIND")
                        "VERTIGO", "HEAD" -> out.add("HEAD")
                        "EYE", "VISION" -> out.add("EYES")
                        "EAR", "HEARING" -> out.add("EARS")
                        "NOSE" -> out.add("NOSE")
                        "FACE" -> out.add("FACE")
                        "MOUTH", "TEETH" -> out.add("MOUTH")
                        "THROAT", "EXTERNAL THROAT" -> out.addAll(listOf("MOUTH", "NECKBACK"))
                        "STOMACH" -> out.add("STOMACH")
                        "ABDOMEN" -> out.add("ABDOMEN")
                        "RECTUM", "STOOL" -> out.addAll(listOf("ANUS", "ABDOMEN"))
                        "BLADDER", "KIDNEYS", "URINE", "URETHRA", "PROSTATE GLAND" -> out.add("URINARY")
                        "GENITALIA MALE" -> out.add("MALE")
                        "GENITALIA FEMALE" -> out.add("FEMALE")
                        "LARYNX AND TRACHEA", "RESPIRATION", "COUGH", "EXPECTORATION", "CHEST" -> out.add("RESPIRAT")
                        "BACK" -> out.add("NECKBACK")
                        "EXTREMITIES" -> out.addAll(listOf("EXTREMIT", "BONES"))
                        "SLEEP" -> out.add("SLEEP")
                        "CHILL", "FEVER" -> out.addAll(listOf("CHILL", "GENERAL"))
                        "PERSPIRATION", "CLINICAL", "GENERALITIES" -> out.addAll(listOf("GENERAL", "CONSTITU", "CAUSES"))
                        "BLOOD", "HEART & CIRCULATION" -> out.addAll(listOf("HEART", "GENERAL"))
                        "SKIN" -> out.add("SKIN")
                        else -> out.add(ch)
                    }
                }
                out.distinct()
            }
            RepertoryRepository.REPERTORY_ROBERTS -> {
                val out = mutableListOf<String>()
                for (ch in upper) {
                    when (ch) {
                        "MIND" -> out.add("MIND")
                        "VERTIGO", "HEAD" -> out.add("HEAD")
                        "EYE", "VISION" -> out.add("EYES")
                        "EAR", "HEARING" -> out.add("EARS")
                        "NOSE" -> out.add("NOSE")
                        "FACE" -> out.add("FACE")
                        "MOUTH", "TEETH" -> out.add("MOUTH")
                        "THROAT", "EXTERNAL THROAT" -> out.addAll(listOf("THROAT", "NECK"))
                        "STOMACH" -> out.add("STOMACH")
                        "ABDOMEN" -> out.addAll(listOf("ABDOMEN", "HYPOCHONDRIUM"))
                        "RECTUM", "STOOL" -> out.add("RECTUM")
                        "GENERALITIES", "CLINICAL", "CHILL", "FEVER", "PERSPIRATION" -> out.add("GENERALS")
                        "HEART & CIRCULATION", "BLOOD" -> out.addAll(listOf("HEART", "GENERALS"))
                        "BLADDER", "KIDNEYS", "URINE", "URETHRA", "PROSTATE GLAND" -> out.add("URINARY")
                        "GENITALIA FEMALE" -> out.add("FEMALE")
                        "GENITALIA MALE" -> out.add("MALE")
                        "LARYNX AND TRACHEA" -> out.addAll(listOf("THROAT", "RESPIRATORY"))
                        "RESPIRATION", "COUGH", "EXPECTORATION" -> out.addAll(listOf("RESPIRATORY", "INTERNALCHEST"))
                        "CHEST" -> out.addAll(listOf("INTERNALCHEST", "EXTERNALCHEST", "RESPIRATORY"))
                        "BACK" -> out.add("NECK")
                        "EXTREMITIES" -> out.addAll(listOf("UPPEREXTREMITIES", "LOWEREXTREMITIES"))
                        "SLEEP" -> out.addAll(listOf("SLEEP", "GENERALS"))
                        "SKIN" -> out.add("SKIN")
                        else -> out.add(ch)
                    }
                }
                out.distinct()
            }
            else -> upper
        }
    }

    /**
     * Stage 1 Category Filtering with strict word boundaries, mapped to the selected repertory.
     */
    fun getTargetChaptersForCategory(
        category: String,
        symptomText: String,
        repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT
    ): List<String> {
        val cat = category.trim().lowercase()
        val text = symptomText.lowercase()

        // 1. Mental domain
        if (cat.contains("mental") || isMentalSymptom(text)) {
            return mapChaptersForRepertory(listOf("MIND"), repertoryType)
        }

        // 2. Desires, cravings, aversions, thirst, appetite -> STOMACH (+ Boger/Nash equivalents)
        val cravingWords = listOf("craving", "cravings", "desire", "desires", "aversion", "aversions", "thirst", "thirstless", "appetite", "sweet", "sweets", "salt", "ice cream", "mithai", "iccha")
        if (cravingWords.any { containsWord(text, it) }) {
            val base = if (repertoryType == RepertoryRepository.REPERTORY_NASH) {
                listOf("STOMACH", "GENERAL")
            } else {
                listOf("STOMACH", "MOUTH")
            }
            return mapChaptersForRepertory(base, repertoryType)
        }

        // 3. Thermal generals (when not tied to local acute inflammation)
        val thermalWords = listOf("chilly", "vital heat", "open air", "warm room", "warmth", "draft", "change of weather", "weather")
        if (thermalWords.any { containsWord(text, it) } && cat.contains("general")) {
            return mapChaptersForRepertory(listOf("GENERALITIES", "CHILL"), repertoryType)
        }

        // 4. Anatomical particular mapping with word boundaries
        val matched = mutableListOf<String>()
        for ((keywords, chapters) in organChapterRules) {
            if (keywords.any { containsWord(text, it) }) {
                matched.addAll(chapters)
            }
        }
        if (matched.isNotEmpty()) {
            return mapChaptersForRepertory(matched.distinct(), repertoryType)
        }

        val canonicalDefaults = when {
            cat.contains("general") -> {
                listOf("GENERALITIES", "SLEEP", "STOMACH", "CHILL", "FEVER", "PERSPIRATION")
            }
            cat.contains("particular") -> {
                listOf(
                    "HEAD", "EYE", "EAR", "NOSE", "FACE", "MOUTH", "TEETH", "THROAT",
                    "STOMACH", "ABDOMEN", "STOOL", "RECTUM", "BLADDER", "KIDNEYS", "CHEST",
                    "BACK", "EXTREMITIES", "SKIN", "LARYNX AND TRACHEA", "RESPIRATION", "COUGH",
                    "GENITALIA FEMALE", "VERTIGO"
                )
            }
            else -> emptyList()
        }
        return mapChaptersForRepertory(canonicalDefaults, repertoryType)
    }

    private fun extractRobertsEffectiveChapter(rubric: RubricEntity): String {
        val rawText = rubric.rubricText
        val colonIdx = rawText.indexOf(" : ")
        if (colonIdx > 0 && colonIdx < 48) {
            return when (val prefix = rawText.substring(0, colonIdx).trim().uppercase()) {
                "EYES AND VISION" -> "EYES"
                "EARS AND HEARING" -> "EARS"
                "MIND AND SENSORIUM" -> "MIND"
                "MOUTH, TONGUE, TASTE, TEETH, GUMS" -> "MOUTH"
                "LOWER EXTREMITIES" -> "LOWEREXTREMITIES"
                "UPPER EXTREMITIES" -> "UPPEREXTREMITIES"
                "NECK AND BACK" -> "NECK"
                "RECTUM, ANUS AND STOOL" -> "RECTUM"
                "RESPIRATORY ORGANS" -> "RESPIRATORY"
                "HEART AND CIRCULATION" -> "HEART"
                "INTERNAL CHEST" -> "INTERNALCHEST"
                "EXTERNAL CHEST" -> "EXTERNALCHEST"
                "FACE AND JAW" -> "FACE"
                "FEMALE SEXUAL ORGANS" -> "FEMALE"
                "MALE SEXUAL ORGANS" -> "MALE"
                "URINARY ORGANS" -> "URINARY"
                "SLEEP AND DREAMS" -> "SLEEP"
                else -> prefix
            }
        }
        return rubric.chapter.uppercase().trim()
    }

    private fun robertsPrefixPrefixesForChapter(chapter: String): List<String> = when (chapter.uppercase()) {
        "EYES" -> listOf("EYES AND VISION")
        "EARS" -> listOf("EARS AND HEARING")
        "MIND" -> listOf("MIND AND SENSORIUM")
        "MOUTH" -> listOf("MOUTH, TONGUE, TASTE, TEETH, GUMS")
        "LOWEREXTREMITIES" -> listOf("LOWER EXTREMITIES")
        "UPPEREXTREMITIES" -> listOf("UPPER EXTREMITIES")
        "NECK" -> listOf("NECK AND BACK")
        "RECTUM" -> listOf("RECTUM, ANUS AND STOOL")
        "RESPIRATORY" -> listOf("RESPIRATORY ORGANS")
        "HEART" -> listOf("HEART AND CIRCULATION")
        "INTERNALCHEST" -> listOf("INTERNAL CHEST")
        "EXTERNALCHEST" -> listOf("EXTERNAL CHEST")
        "FACE" -> listOf("FACE AND JAW")
        "FEMALE" -> listOf("FEMALE SEXUAL ORGANS")
        "MALE" -> listOf("MALE SEXUAL ORGANS")
        "URINARY" -> listOf("URINARY ORGANS")
        "SLEEP" -> listOf("SLEEP AND DREAMS")
        else -> listOf(chapter.uppercase())
    }

    private suspend fun searchRubricsConstrained(
        query: String,
        targetChapters: List<String>,
        repertoryType: String
    ): List<RubricEntity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        val mappedChapters = mapChaptersForRepertory(targetChapters, repertoryType)
        val effectiveChapters = if (mappedChapters.isNotEmpty()) mappedChapters else targetChapters

        val combinedHits = LinkedHashMap<Long, RubricEntity>()

        if (effectiveChapters.isNotEmpty()) {
            val inChapters = repertoryRepository.searchRubricsInChapters(
                effectiveChapters,
                q,
                limit = 60,
                repertoryType = repertoryType
            )
            inChapters.forEach { combinedHits[it.id] = it }

            // In Roberts, 62% of rubrics live under remedy abbreviations with "CHAPTER : sensation"
            if (repertoryType == RepertoryRepository.REPERTORY_ROBERTS && combinedHits.size < 18) {
                val queryTerm = q.split("\\s+".toRegex()).firstOrNull { it.length >= 3 } ?: q
                val prefixes = effectiveChapters.flatMap { robertsPrefixPrefixesForChapter(it) }.distinct().take(3)
                for (prefix in prefixes) {
                    val remHits = repertoryRepository.rubricDao.searchRubricsMultiBySource(
                        source = "Roberts",
                        term1 = "$prefix :",
                        term2 = queryTerm,
                        limit = 25
                    )
                    remHits.forEach { combinedHits[it.id] = it }
                }
            }

            if (combinedHits.isNotEmpty()) {
                return combinedHits.values.toList()
            }

            // Strip chapter name tokens and retry inside target chapters
            val strippedQ = q.split(" ")
                .filter { token -> !effectiveChapters.any { it.equals(token, ignoreCase = true) } }
                .joinToString(" ")
                .trim()

            if (strippedQ.isNotBlank() && strippedQ != q) {
                val inChaptersStripped = repertoryRepository.searchRubricsInChapters(
                    effectiveChapters,
                    strippedQ,
                    limit = 60,
                    repertoryType = repertoryType
                )
                if (inChaptersStripped.isNotEmpty()) {
                    return inChaptersStripped
                }
            }
        }

        val fullResults = repertoryRepository.searchRubrics(q, repertoryType)
        if (effectiveChapters.isNotEmpty()) {
            val chapterFiltered = fullResults.filter { rubric ->
                val ch = if (repertoryType == RepertoryRepository.REPERTORY_ROBERTS) {
                    extractRobertsEffectiveChapter(rubric)
                } else {
                    rubric.chapter.uppercase().trim()
                }
                effectiveChapters.contains(ch)
            }
            if (chapterFiltered.isNotEmpty() || isKentFamily(repertoryType) || repertoryType == RepertoryRepository.REPERTORY_ROBERTS) {
                return chapterFiltered
            }
        }
        return fullResults
    }

    /**
     * Deterministic clinical guardrail verifying symptom and rubric share the same
     * plane and anatomical organ union, adapted cleanly to the selected repertory's chapter layout.
     */
    fun verifyCandidateClinicalMatchLocal(
        symptomText: String,
        category: String,
        rubric: RubricEntity,
        repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT
    ): Pair<Boolean, String> {
        val sLower = symptomText.lowercase().trim()
        val rubricChap = if (repertoryType == RepertoryRepository.REPERTORY_ROBERTS) {
            extractRobertsEffectiveChapter(rubric)
        } else {
            rubric.chapter.uppercase().trim()
        }
        val rTextLower = rubric.rubricText.lowercase().trim()
        val isMental = category.contains("mental", ignoreCase = true) || isMentalSymptom(sLower)
        val isKent = isKentFamily(repertoryType)

        // Reject broken 1-word preposition fragments (present in raw Boger imports like "Of", "In", "To")
        if (rTextLower.length <= 3 && rTextLower in setOf("of", "in", "to", "at", "by", "on", "or", "an", "as", "from")) {
            return Pair(false, "Incomplete preposition fragment")
        }

        val mentalChapters = mapChaptersForRepertory(listOf("MIND"), repertoryType).toSet() + "MIND"
        val cravingChapters = (mapChaptersForRepertory(listOf("STOMACH", "GENERALITIES"), repertoryType) +
            listOf("STOMACH", "GENERALITIES", "APPETITE", "THIRST", "GENERAL", "GENERALS")).toSet()
        val stoolChapters = (mapChaptersForRepertory(listOf("STOOL", "RECTUM"), repertoryType) +
            listOf("STOOL", "RECTUM", "ANUS", "ABDOMEN")).toSet()
        val gasChapters = (mapChaptersForRepertory(listOf("ABDOMEN", "STOMACH"), repertoryType) +
            listOf("ABDOMEN", "STOMACH", "FLATULENCE")).toSet()

        // 1. Mental Domain Isolation
        if (isMental) {
            if (rubricChap !in mentalChapters) {
                return Pair(false, "Mental symptom belongs under MIND rather than $rubricChap")
            }
        } else if (category.contains("particular", ignoreCase = true) || category.contains("general", ignoreCase = true)) {
            if (rubricChap == "MIND") {
                return Pair(false, "Physical symptom cannot match MIND chapter")
            }
        }

        // Mental obstinacy trait guardrail
        if ((containsWord(sLower, "obstinate") || containsWord(sLower, "headstrong") || containsWord(sLower, "stubborn")) &&
            !containsWord(sLower, "constipation") && !containsWord(sLower, "coryza") && rubricChap !in mentalChapters
        ) {
            return Pair(false, "Mental obstinacy trait belongs under MIND, not $rubricChap")
        }

        // 2. Food / Drink Desires & Cravings Guardrail
        val isCravingSymptom = listOf("craving", "cravings", "desire", "desires", "wants", "likes", "iccha", "tamanna")
            .any { containsWord(sLower, it) }

        if (isCravingSymptom) {
            if (rubricChap !in cravingChapters) {
                return Pair(false, "Cravings belong in ${cravingChapters.joinToString("/")}, not $rubricChap")
            }
            val isDesireRubric = if (isKent) {
                rTextLower.contains("desire") || rTextLower.startsWith("desires")
            } else {
                rTextLower.contains("desire") || rTextLower.contains("crav") || rTextLower.contains("long") ||
                    rTextLower.contains("appetite") || rTextLower.contains("sweet") ||
                    rubricChap in setOf("APPETITE", "THIRST")
            }
            if (!isDesireRubric) {
                return Pair(false, "Symptom expresses a desire/craving, but rubric '$rTextLower' is not a desire rubric")
            }
            val isAilmentOrAgg = rTextLower.contains(", after") || rTextLower.contains(" after") ||
                    rTextLower.contains("agg.") || rTextLower.contains("amel.") ||
                    rTextLower.startsWith("nausea") || rTextLower.startsWith("vomiting") ||
                    rTextLower.startsWith("pain") || rTextLower.startsWith("coldness") ||
                    rTextLower.startsWith("diarrhea") || rTextLower.startsWith("disordered")
            if (isAilmentOrAgg) {
                return Pair(false, "Craving cannot match aggravation/pathology after food ($rTextLower)")
            }
            if (sLower.contains("ice cream") && !rTextLower.contains("ice")) {
                return Pair(false, "Rubric does not match requested craving 'ice cream'")
            }
            return Pair(true, "Clinical desire match verified.")
        }

        // 3. Food / Drink Aversions Guardrail
        val isAversionSymptom = listOf("aversion", "aversions", "dislike", "hate").any { containsWord(sLower, it) }
        if (isAversionSymptom) {
            if (rubricChap !in cravingChapters) {
                return Pair(false, "Aversion must be in STOMACH/GENERAL, not $rubricChap")
            }
            if (!rTextLower.contains("aversion") && !rTextLower.contains("dislike") && !rTextLower.contains("loathes")) {
                return Pair(false, "Symptom expresses an aversion, but rubric is not an aversion rubric")
            }
            if (rTextLower.contains("desire") || rTextLower.contains(", after")) {
                return Pair(false, "Aversion symptom cannot match desire or aggravation rubric")
            }
            return Pair(true, "Clinical aversion match verified.")
        }

        // 4. Stool / Bowel Guardrail
        val isStoolSymptom = listOf("stool", "stools", "constipation", "diarrhea", "diarrhoea").any { containsWord(sLower, it) }
        if (isStoolSymptom) {
            if (rubricChap !in stoolChapters) {
                return Pair(false, "Stool symptom belongs in ${stoolChapters.joinToString("/")}, not $rubricChap")
            }
            if (containsWord(sLower, "hard") && !rTextLower.contains("hard") && !rTextLower.contains("constipat")) {
                return Pair(false, "Hard stool symptom requires hard/constipation rubric")
            }
            return Pair(true, "Stool clinical match verified.")
        }

        // 5. Gas / Flatulence Guardrail
        val isGasSymptom = listOf("gas", "flatulence", "flatus", "bloating", "bloated", "distension").any { containsWord(sLower, it) }
        if (isGasSymptom) {
            if (rubricChap !in gasChapters) {
                return Pair(false, "Gas/flatulence belongs in ${gasChapters.joinToString("/")}, not $rubricChap")
            }
            val isGasRubric = rTextLower.contains("flatulence") || rTextLower.contains("flatus") ||
                    rTextLower.contains("distension") || rTextLower.contains("distended") ||
                    rTextLower.contains("wind") || rTextLower.contains("rumbling") ||
                    rTextLower.contains("fermentation") || containsWord(rTextLower, "gas")
            if (!isGasRubric) {
                return Pair(false, "Rubric '$rTextLower' does not represent flatulence/distension")
            }
            return Pair(true, "Gas/flatulence clinical match verified.")
        }

        // 6. Multi-Organ Union Guardrail (using book-mapped chapters)
        if (!isMental) {
            val specificOrganRules = listOf(
                listOf("head", "headache", "headaches", "migraine", "forehead", "temple", "occiput", "vertex") to listOf("HEAD", "VERTIGO"),
                listOf("eye", "eyes", "vision") to listOf("EYE", "VISION"),
                listOf("ear", "ears", "hearing") to listOf("EAR", "HEARING"),
                listOf("nose", "coryza", "sneezing", "epistaxis") to listOf("NOSE"),
                listOf("throat", "tonsil", "tonsils") to listOf("THROAT", "EXTERNAL THROAT"),
                listOf("cough", "coughing", "expectoration") to listOf("COUGH", "EXPECTORATION", "RESPIRATION", "CHEST", "LARYNX AND TRACHEA"),
                listOf("chest", "lung", "lungs", "breathing", "asthma") to listOf("CHEST", "RESPIRATION", "LARYNX AND TRACHEA"),
                listOf("skin", "eruption", "eruptions", "itching", "rash", "eczema", "urticaria", "boil") to listOf("SKIN"),
                listOf("back", "spine", "lumbar", "neck", "lumbago") to listOf("BACK"),
                listOf("bladder", "urine", "urinary", "kidney", "kidneys") to listOf("BLADDER", "KIDNEYS", "URINE", "URETHRA"),
                listOf("menses", "menstrual", "menstruation", "leucorrhea", "leucorrhoea") to listOf("GENITALIA FEMALE")
            )
            val validUnion = mutableSetOf<String>()
            for ((organWords, chapters) in specificOrganRules) {
                if (organWords.any { containsWord(sLower, it) }) {
                    validUnion.addAll(mapChaptersForRepertory(chapters, repertoryType))
                }
            }
            if (validUnion.isNotEmpty()) {
                // Allow general/modality chapters when modality terms accompany an organ complaint
                if (sLower.contains("cold") || sLower.contains("warm") || sLower.contains("weather") ||
                    sLower.contains("motion") || sLower.contains("worse") || sLower.contains("agg")
                ) {
                    validUnion.addAll(mapChaptersForRepertory(listOf("GENERALITIES"), repertoryType))
                    validUnion.add("MODALITIES")
                    validUnion.add("CAUSES")
                }
                if (rubricChap !in validUnion) {
                    return Pair(false, "Organ-specific symptom belongs in ${validUnion.joinToString("/")}, not $rubricChap")
                }
            }
        }

        // 7. Chill, Fever, Sweat, Sleep Noise Guardrails
        val chillChaps = (mapChaptersForRepertory(listOf("CHILL"), repertoryType) + "CHILL").toSet()
        val feverChaps = (mapChaptersForRepertory(listOf("FEVER"), repertoryType) + "FEVER").toSet()
        val sweatChaps = (mapChaptersForRepertory(listOf("PERSPIRATION"), repertoryType) + "PERSPIRATION").toSet()
        val sleepChaps = (mapChaptersForRepertory(listOf("SLEEP"), repertoryType) + "SLEEP").toSet()

        if (rubricChap in chillChaps && rubricChap !in setOf("GENERAL", "GENERALS", "GENERALITIES", "MODALITIES", "CHILLS") &&
            !listOf("chill", "chilliness", "cold", "shivering", "ague").any { containsWord(sLower, it) }
        ) {
            return Pair(false, "$rubricChap chapter requires chill/coldness context")
        }
        if (rubricChap in feverChaps && rubricChap !in setOf("GENERAL", "GENERALS", "GENERALITIES", "MODALITIES") &&
            !listOf("fever", "heat", "pyrexia", "burning", "hot").any { containsWord(sLower, it) }
        ) {
            return Pair(false, "$rubricChap chapter requires fever/heat context")
        }
        if (rubricChap in sweatChaps && rubricChap !in setOf("GENERAL", "GENERALS", "GENERALITIES", "MODALITIES") &&
            !listOf("perspiration", "sweat", "sweating").any { containsWord(sLower, it) }
        ) {
            return Pair(false, "$rubricChap chapter requires sweat context")
        }
        if (rubricChap in sleepChaps && rubricChap !in setOf("GENERAL", "GENERALS", "GENERALITIES", "MODALITIES") &&
            !listOf("sleep", "sleeplessness", "insomnia", "dream", "dreams", "waking").any { containsWord(sLower, it) }
        ) {
            return Pair(false, "$rubricChap chapter requires sleep context")
        }

        // 8. Bed sensation noise guardrail
        if (rTextLower.contains("bed") && rTextLower.contains("hard") && !containsWord(sLower, "bed")) {
            return Pair(false, "Bed sensation rubric requires bed context")
        }

        return Pair(true, "Clinical planes match.")
    }

    /**
     * Generates database-verified rubric suggestions for all totality symptoms.
     * Step 1: Runs a single batched Gemini 2.5 Flash prompt with full clinical case context
     *         (eliminating N redundant API roundtrips).
     * Step 2: Seamlessly falls back to offline Kent-grammar extractor when offline or unconfigured.
     * Step 3: Queries FTS4/Room, filters via guardrails, SORTS ALL candidates by clinical score,
     *         and then picks top 3 per symptom.
     */
    suspend fun generateSuggestionsForTotality(
        formData: ClinicalFormData,
        repertoryType: String = formData.repertoryType
    ): List<SymptomRubricGroup> = withContext(Dispatchers.IO) {
        val symptomItems = extractTotalitySymptomItems(formData)
        if (symptomItems.isEmpty()) return@withContext emptyList()

        val caseContextSummary = buildString {
            if (formData.thermalState.isNotBlank()) append("Thermal: ${formData.thermalState}; ")
            if (formData.thirst.isNotBlank()) append("Thirst: ${formData.thirst}; ")
            if (formData.desire.isNotBlank()) append("Desires: ${formData.desire}; ")
            if (formData.aversion.isNotBlank()) append("Aversion: ${formData.aversion}; ")
            if (formData.predominantMiasm.isNotBlank()) append("Miasm: ${formData.predominantMiasm}")
        }.trim()

        val batchInterpretations = callGeminiBatchForTotality(
            symptomItems = symptomItems,
            caseContextSummary = caseContextSummary,
            repertoryType = repertoryType
        )
        val usedCloudAi = batchInterpretations.isNotEmpty()

        coroutineScope {
            symptomItems.mapIndexed { index, item ->
                async {
                    val idx = index + 1
                    val offlineInterp = localClinicalExtraction(
                        symptomText = item.symptomText,
                        clarification = "",
                        category = item.category,
                        repertoryType = repertoryType,
                        caseContextHint = caseContextSummary
                    )
                    val batchInterp = batchInterpretations[idx]
                    val interp = if (batchInterp != null) {
                        batchInterp.copy(
                            searchPhrases = (batchInterp.searchPhrases + offlineInterp.searchPhrases).distinct(),
                            keywords = (batchInterp.keywords + offlineInterp.keywords).distinct(),
                            targetChapters = batchInterp.targetChapters.ifEmpty { offlineInterp.targetChapters }
                        )
                    } else {
                        offlineInterp
                    }
                    buildSymptomGroupFromInterpretation(
                        symptomIndex = idx,
                        symptomText = item.symptomText,
                        category = item.category,
                        clarification = "",
                        repertoryType = repertoryType,
                        interpretation = interp,
                        sourceMode = if (batchInterp != null) AiSourceMode.CLOUD_GEMINI else AiSourceMode.OFFLINE_ENGINE,
                        broadenSearch = false
                    )
                }
            }.awaitAll()
        }
    }

    suspend fun generateCandidatesForSymptom(
        symptomIndex: Int,
        symptomText: String,
        repertoryType: String,
        clarification: String = "",
        category: String = "",
        forcedChapterOverride: List<String>? = null,
        broadenSearch: Boolean = false
    ): SymptomRubricGroup {
        val interpretation = interpretSymptomSemanticConcepts(
            symptomText = symptomText,
            clarification = clarification,
            category = category,
            repertoryType = repertoryType
        )
        val effectiveInterp = if (!forcedChapterOverride.isNullOrEmpty()) {
            interpretation.copy(targetChapters = forcedChapterOverride, isAmbiguous = false)
        } else {
            interpretation
        }
        return buildSymptomGroupFromInterpretation(
            symptomIndex = symptomIndex,
            symptomText = symptomText,
            category = category,
            clarification = clarification,
            repertoryType = repertoryType,
            interpretation = effectiveInterp,
            sourceMode = effectiveInterp.sourceMode,
            broadenSearch = broadenSearch
        )
    }

    private suspend fun buildSymptomGroupFromInterpretation(
        symptomIndex: Int,
        symptomText: String,
        category: String,
        clarification: String,
        repertoryType: String,
        interpretation: SemanticInterpretation,
        sourceMode: AiSourceMode,
        broadenSearch: Boolean
    ): SymptomRubricGroup {
        if (interpretation.isAmbiguous && !broadenSearch) {
            return SymptomRubricGroup(
                symptomIndex = symptomIndex,
                symptomText = symptomText,
                candidates = emptyList(),
                note = "Needs slightly more detail (location, sensation or modality).",
                isAmbiguous = true,
                clarificationUsed = clarification.ifBlank { null },
                category = category,
                normalizedEnglish = interpretation.normalizedClinicalEnglish,
                clarifyingQuestion = interpretation.clarifyingQuestion
                    ?: "Please clarify the location, sensation, or aggravation/amelioration modality for this symptom.",
                clarificationOptions = interpretation.clarificationOptions,
                aiSourceMode = sourceMode
            )
        }

        val targetChapters = when {
            broadenSearch -> emptyList()
            interpretation.targetChapters.isNotEmpty() -> {
                val mapped = mapChaptersForRepertory(interpretation.targetChapters, repertoryType)
                mapped.ifEmpty {
                    getTargetChaptersForCategory(category, interpretation.normalizedClinicalEnglish.ifBlank { symptomText }, repertoryType)
                }
            }
            else -> getTargetChaptersForCategory(category, interpretation.normalizedClinicalEnglish.ifBlank { symptomText }, repertoryType)
        }

        val candidatePool = LinkedHashMap<Long, RubricEntity>()
        val candidateExplanations = mutableMapOf<Long, Pair<String, String>>()

        fun addCandidate(rubric: RubricEntity, grade: String, explanation: String) {
            if (!candidatePool.containsKey(rubric.id)) {
                candidatePool[rubric.id] = rubric
                candidateExplanations[rubric.id] = Pair(grade, explanation)
            }
        }

        // Stage 2a: Query all structured Kent searchPhrases (pool up to 24 instead of stopping at 8!)
        for (phrase in interpretation.searchPhrases.take(8)) {
            val matches = searchRubricsConstrained(phrase, targetChapters, repertoryType)
            for (match in matches.take(8)) {
                addCandidate(
                    match,
                    "High Relevance",
                    interpretation.clinicalRationale.ifBlank { "Matches key sensation and modality in ${match.chapter.lowercase()}." }
                )
                if (candidatePool.size >= 28) break
            }
            if (candidatePool.size >= 28) break
        }

        // Stage 2b: Multi-token intersection inside target chapters across ALL books (source-scoped!)
        if (candidatePool.size < 14 && interpretation.keywords.size >= 2) {
            val kws = interpretation.keywords.filter { it.length >= 3 }
            if (kws.size >= 2) {
                val src = RepertoryRepository.sourceForRepertoryType(repertoryType)
                val multiMatches = when {
                    src != null && repertoryType != RepertoryRepository.REPERTORY_ROBERTS && targetChapters.isNotEmpty() ->
                        repertoryRepository.rubricDao.searchRubricsMultiInChaptersAndSource(
                            chapters = targetChapters,
                            source = src,
                            term1 = kws[0],
                            term2 = kws[1],
                            limit = 35
                        )
                    src != null ->
                        repertoryRepository.rubricDao.searchRubricsMultiBySource(
                            source = src,
                            term1 = kws[0],
                            term2 = kws[1],
                            limit = 35
                        )
                    targetChapters.isNotEmpty() ->
                        repertoryRepository.rubricDao.searchRubricsMultiInChapters(
                            chapters = targetChapters,
                            term1 = kws[0],
                            term2 = kws[1],
                            limit = 35
                        )
                    else ->
                        repertoryRepository.rubricDao.searchRubricsMulti(kws[0], kws[1], limit = 35)
                }
                for (match in multiMatches) {
                    addCandidate(
                        match,
                        "High Relevance",
                        "Matches '${kws[0]}' and '${kws[1]}' in ${match.chapter.lowercase()}."
                    )
                    if (candidatePool.size >= 36) break
                }
            }
        }

        // Stage 2c: Individual clinical keyword supplement
        if (candidatePool.size < 6) {
            for (keyword in interpretation.keywords.take(5)) {
                val matches = searchRubricsConstrained(keyword, targetChapters, repertoryType)
                for (match in matches.take(6)) {
                    addCandidate(
                        match,
                        "Moderate Relevance",
                        "Corresponding rubric for '$keyword' in ${match.chapter.lowercase()}."
                    )
                    if (candidatePool.size >= 28) break
                }
            }
        }

        // Stage 2d: Direct normalized phrase fallback
        if (candidatePool.isEmpty() || broadenSearch) {
            val directQuery = when {
                clarification.isNotBlank() -> "$symptomText $clarification"
                interpretation.normalizedClinicalEnglish.isNotBlank() -> interpretation.normalizedClinicalEnglish
                else -> symptomText
            }
            val directMatches = searchRubricsConstrained(directQuery, targetChapters, repertoryType)
            for (match in directMatches.take(10)) {
                addCandidate(
                    match,
                    "Direct Match",
                    "Direct correspondence in ${match.chapter.lowercase()}."
                )
            }
        }

        // Stage 3: Strict Dataset Isolation Check (Kent 37 chapters vs Extended 40)
        val isolatedCandidates = if (repertoryType == RepertoryRepository.REPERTORY_ORIGINAL_KENT) {
            candidatePool.values.filter {
                RepertoryRepository.ORIGINAL_KENT_CHAPTERS.contains(it.chapter.uppercase().trim())
            }
        } else {
            candidatePool.values.toList()
        }

        // Stage 4: Deterministic Clinical Guardrails
        val evalText = interpretation.normalizedClinicalEnglish.ifBlank { symptomText }
        val verifiedCandidates = if (broadenSearch) {
            isolatedCandidates
        } else {
            isolatedCandidates.filter { candidate ->
                val (passes, _) = verifyCandidateClinicalMatchLocal(
                    symptomText = evalText,
                    category = category,
                    rubric = candidate,
                    repertoryType = repertoryType
                )
                passes
            }
        }

        // Stage 5: Score ALL verified candidates FIRST, then rank & pick True Top 3!
        val combinedText = if (clarification.isNotBlank()) "$evalText $clarification" else evalText
        val scoredList = verifiedCandidates.map { rubric ->
            val meta = candidateExplanations[rubric.id]
            val relevanceGrade = meta?.first ?: "Moderate Relevance"
            val confidence = calculateDynamicConfidence(
                symptomText = combinedText,
                rubric = rubric,
                rank = 1,
                relevanceGrade = relevanceGrade,
                category = category,
                expectedChapters = targetChapters,
                repertoryType = repertoryType
            )
            val remedyCount = RepertoryRepository.parseRubricRemedies(rubric.remediesJson).size
            // Composite rank: confidence primary, clinical remedy density tie-breaker (prefer non-empty useful rubrics)
            val compositeScore = (confidence * 100) + minOf(remedyCount, 80)
            Triple(rubric, confidence, compositeScore)
        }.sortedByDescending { it.third }

        val rankedSuggestions = scoredList.take(3).mapIndexed { index, (rubric, confidence, _) ->
            val rank = index + 1
            val meta = candidateExplanations[rubric.id]
            val relevanceGrade = when {
                confidence >= 88 -> "High Relevance"
                confidence >= 74 -> meta?.first ?: "Moderate Relevance"
                else -> "Broad Match"
            }
            val rawExplanation = meta?.second ?: "Repertory rubric matching clinical totality."
            val explanation = rawExplanation
                .replace("(?i)verified against local database schema based on key symptom terminology\\.?".toRegex(), "Matches clinical symptom terminology.")
                .replace("(?i)found in database".toRegex(), "")
                .trim()

            CandidateRubricSuggestion(
                rank = rank,
                rankLabel = when (rank) {
                    1 -> "Best Match"
                    2 -> "Strong Alternative"
                    3 -> "Related Rubric"
                    else -> "Option $rank"
                },
                rubric = rubric,
                relevanceGrade = relevanceGrade,
                confidencePercent = confidence,
                explanation = explanation
            )
        }

        val note = if (rankedSuggestions.isEmpty()) {
            "No exact matching rubric found in ${targetChapters.joinToString(", ").ifBlank { "selected chapters" }}."
        } else null

        return SymptomRubricGroup(
            symptomIndex = symptomIndex,
            symptomText = symptomText,
            candidates = rankedSuggestions,
            note = note,
            isAmbiguous = false,
            clarificationUsed = clarification.ifBlank { null },
            category = category,
            normalizedEnglish = interpretation.normalizedClinicalEnglish,
            clarifyingQuestion = null,
            clarificationOptions = emptyList(),
            aiSourceMode = sourceMode,
            activeChapters = targetChapters
        )
    }

    data class SemanticInterpretation(
        val normalizedClinicalEnglish: String = "",
        val primaryDomain: String = "",
        val targetChapters: List<String> = emptyList(),
        val searchPhrases: List<String> = emptyList(),
        val keywords: List<String> = emptyList(),
        val clinicalRationale: String = "",
        val isAmbiguous: Boolean = false,
        val clarifyingQuestion: String? = null,
        val clarificationOptions: List<ClarificationOption> = emptyList(),
        val sourceMode: AiSourceMode = AiSourceMode.OFFLINE_ENGINE
    )

    suspend fun interpretSymptomSemanticConcepts(
        symptomText: String,
        clarification: String = "",
        category: String = "",
        repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT
    ): SemanticInterpretation = withContext(Dispatchers.IO) {
        val offlineFallback = localClinicalExtraction(symptomText, clarification, category, repertoryType)
        val model = semanticModel
        if (model != null) {
            try {
                val aiResult = callGeminiForRepertoryConcepts(symptomText, clarification, category, repertoryType)
                if (aiResult != null && (aiResult.searchPhrases.isNotEmpty() || aiResult.keywords.isNotEmpty() || aiResult.isAmbiguous)) {
                    return@withContext aiResult.copy(
                        targetChapters = aiResult.targetChapters.ifEmpty { offlineFallback.targetChapters },
                        searchPhrases = (aiResult.searchPhrases + offlineFallback.searchPhrases).distinct(),
                        keywords = (aiResult.keywords + offlineFallback.keywords).distinct(),
                        sourceMode = AiSourceMode.CLOUD_GEMINI
                    )
                }
            } catch (e: Exception) {
                Log.w("AiRubricSuggester", "Firebase AI Logic call failed, falling back to offline matcher: ${e.message}")
            }
        }
        offlineFallback.copy(sourceMode = AiSourceMode.OFFLINE_ENGINE)
    }

    private data class RepertoryPromptProfile(
        val bookName: String,
        val allowedChaptersNote: String,
        val syntaxRules: String,
        val exampleChapters: String,
        val examplePhrases: String
    )

    private fun buildRepertoryPromptProfile(repertoryType: String): RepertoryPromptProfile = when (repertoryType) {
        RepertoryRepository.REPERTORY_BOERICKE -> RepertoryPromptProfile(
            bookName = "Boericke's Clinical Repertory",
            allowedChaptersNote = "Use ONLY Boericke's exact chapters: MIND, HEAD, EYES, EARS, NOSE, FACE, MOUTH, TASTE, TEETH, GUMS, TONGUE, THROAT, STOMACH, ABDOMEN, RESPIRATORY SYSTEM, CIRCULATORY SYSTEM, LOCOMOTOR SYSTEM, NERVOUS SYSTEM, URINARY SYSTEM, MALE SEXUAL SYSTEM, FEMALE SEXUAL SYSTEM, FEVER, SKIN, MODALITIES, GENERALITIES.",
            syntaxRules = """
                - Boericke uses clinical disease names, organ headings, and '<' (aggravation) / '>' (amelioration) or 'Modalities'.
                - Cravings/stomach go in STOMACH; constipation/stool/diarrhea go in ABDOMEN; cough/lungs/chest go in RESPIRATORY SYSTEM; joints/extremities/back go in LOCOMOTOR SYSTEM.
                - Use clinical English disease & symptom terms (e.g. "Headache", "Colic", "Burning", "Cold air", "Night").
            """.trimIndent(),
            exampleChapters = "\"HEAD\"",
            examplePhrases = "\"sunlight\", \"pulsating\", \"forehead\""
        )
        RepertoryRepository.REPERTORY_BOGER -> RepertoryPromptProfile(
            bookName = "Boger Boenninghausen's Characteristics & Repertory (BBCR)",
            allowedChaptersNote = "Use Boger BBCR exact chapters such as: MIND, SENSORIUM, VERTIGO, HEADINTERNAL, HEADEXTERNAL, EYES, VISION, EARS, NOSE, CORYZA, FACE, MOUTH, TASTE, TEETH, THROAT, STOMACH, APPETITE, THIRST, NAUSEA, ERUCTATION, ABDOMEN, ABDOMENEXTERNAL, FLATULENCE, HYPOCHONDRIA, STOOL, ANUS, URINARY, URINE, MALE, FEMALE, MENSTRUATION, LARYNX, COUGH, RESPIRATION, CHEST, CIRCULATION, BLOOD, BACK, NECK, UPPEREXTREMITIES, LOWEREXTREMITIES, BONES, GLANDS, SKIN, SLEEP, DREAMS, FEVER, FEVERCHILL, HEAT, SWEAT, AGGRAVATION & AMELIORATION, TIME, SENSATIONS & COMPLAINTS.",
            syntaxRules = """
                - Boger splits location, sensation, and modality into separate concise rubrics.
                - General modalities/worse/better go in AGGRAVATION & AMELIORATION or TIME; cravings/desires go in APPETITE or THIRST; head symptoms go in HEADINTERNAL or HEADEXTERNAL.
                - Output short 1-3 word rubric terms (e.g. "Cold air", "Motion", "Pulsating", "Throbbing", "Midnight after").
            """.trimIndent(),
            exampleChapters = "\"HEADINTERNAL\", \"AGGRAVATION & AMELIORATION\"",
            examplePhrases = "\"pulsating\", \"sun\", \"cold air\""
        )
        RepertoryRepository.REPERTORY_ROBERTS -> RepertoryPromptProfile(
            bookName = "Roberts' Sensations As If Repertory",
            allowedChaptersNote = "Use Roberts standard chapters: MIND, HEAD, EYES, EARS, NOSE, FACE, MOUTH, THROAT, STOMACH, ABDOMEN, HYPOCHONDRIUM, RECTUM, RESPIRATORY, INTERNALCHEST, HEART, NECK, UPPEREXTREMITIES, LOWEREXTREMITIES, URINARY, FEMALE, MALE, SKIN, SLEEP, GENERALS.",
            syntaxRules = """
                - Roberts collects subjective 'as if' sensations and vivid similes (e.g. "band around head", "abscess were forming", "stone in stomach", "floating", "bursting", "plug").
                - Output descriptive simile & sensation roots (e.g. "band", "burst", "as if", "plug", "heavy") rather than Kent 'agg./amel.'.
            """.trimIndent(),
            exampleChapters = "\"HEAD\", \"GENERALS\"",
            examplePhrases = "\"burst\", \"band\", \"throbbing\""
        )
        RepertoryRepository.REPERTORY_NASH -> RepertoryPromptProfile(
            bookName = "Nash's Regional Leaders",
            allowedChaptersNote = "Use ONLY Nash's exact chapters: MIND, HEAD, EYES, EARS, NOSE, FACE, MOUTH, STOMACH, ABDOMEN, ANUS, URINARY, MALE, FEMALE, RESPIRAT, HEART, NECKBACK, EXTREMIT, BONES, SKIN, SLEEP, CHILL, GENERAL, CONSTITU, CAUSES.",
            syntaxRules = """
                - Nash contains concise natural-English clinical keynote sentences (always uses "worse" / "better", NEVER "agg." or "amel.").
                - Keep search phrases as 1-3 simple natural keywords (e.g. "worse lying right", "weakness abdomen", "worse night", "cold air").
            """.trimIndent(),
            exampleChapters = "\"HEAD\", \"GENERAL\"",
            examplePhrases = "\"worse sun\", \"throbbing headache\", \"worse night\""
        )
        RepertoryRepository.REPERTORY_EXTENDED_KENT -> RepertoryPromptProfile(
            bookName = "Kent Extended Repertory (40 Chapters)",
            allowedChaptersNote = "Use Kent's 37 classical chapters plus CLINICAL, BLOOD, HEART & CIRCULATION when relevant.",
            syntaxRules = """
                - Rubrics use comma-separated Kent hierarchy, "agg." (never "worse"), and "amel." (never "better").
                - Cravings/aversions go in STOMACH starting with "desires, ..." or "aversion, ...".
                - Time modalities: 1-2 AM -> "midnight, after"; 4-8 PM -> "evening" / "afternoon".
                - Thermal lack of vital heat / chilly -> GENERALITIES ("heat, lack of vital heat", "cold, agg.").
            """.trimIndent(),
            exampleChapters = "\"HEAD\"",
            examplePhrases = "\"pain, forehead, sunlight\", \"pain, pulsating\""
        )
        else -> RepertoryPromptProfile(
            bookName = "Original Kent Repertory (37 Chapters)",
            allowedChaptersNote = "Use ONLY Kent's 37 classical chapters: MIND, VERTIGO, HEAD, EYE, VISION, EAR, HEARING, NOSE, FACE, MOUTH, TEETH, THROAT, EXTERNAL THROAT, STOMACH, ABDOMEN, RECTUM, STOOL, BLADDER, KIDNEYS, PROSTATE GLAND, URETHRA, URINE, GENITALIA MALE, GENITALIA FEMALE, LARYNX AND TRACHEA, RESPIRATION, COUGH, EXPECTORATION, CHEST, BACK, EXTREMITIES, SLEEP, CHILL, FEVER, PERSPIRATION, SKIN, GENERALITIES.",
            syntaxRules = """
                - Rubrics use comma-separated Kent hierarchy, "agg." (never "worse"), and "amel." (never "better").
                - Cravings/aversions go in STOMACH starting with "desires, ..." or "aversion, ...".
                - Time modalities: 1-2 AM -> "midnight, after"; 4-8 PM -> "evening" / "afternoon".
                - Thermal lack of vital heat / chilly -> GENERALITIES ("heat, lack of vital heat", "cold, agg.").
            """.trimIndent(),
            exampleChapters = "\"HEAD\"",
            examplePhrases = "\"pain, forehead, sunlight\", \"pain, pulsating\""
        )
    }

    /**
     * Single batched Gemini 2.5 Flash request analyzing ALL totality symptoms together
     * so cross-symptom clinical context is preserved cleanly with minimal latency.
     */
    private suspend fun callGeminiBatchForTotality(
        symptomItems: List<TotalitySymptomItem>,
        caseContextSummary: String,
        repertoryType: String
    ): Map<Int, SemanticInterpretation> = withContext(Dispatchers.IO) {
        val model = semanticModel ?: return@withContext emptyMap()
        val profile = buildRepertoryPromptProfile(repertoryType)

        val symptomArray = JSONArray()
        symptomItems.forEachIndexed { idx, item ->
            symptomArray.put(JSONObject().apply {
                put("symptomIndex", idx + 1)
                put("symptom", item.symptomText)
                put("category", item.category)
                put("grade", item.grade)
            })
        }

        val prompt = """
            You are an expert clinical homeopathic repertorization director for ${profile.bookName}.
            Case Context: ${caseContextSummary.ifBlank { "None provided" }}
            ${profile.allowedChaptersNote}

            Important Repertory Syntax Rules (${profile.bookName}):
            ${profile.syntaxRules}
            - Use earlier symptoms in the list as context for modalities (e.g. "worse after eating" right after stomach pain belongs in STOMACH).
            - Respond strictly in clinical English.

            Symptoms to map:
            $symptomArray

            Return JSON only:
            {
              "results": [
                {
                  "symptomIndex": 1,
                  "normalizedClinicalEnglish": "...",
                  "primaryDomain": "MIND | GENERALITIES | STOMACH | PARTICULAR",
                  "targetChapters": [${profile.exampleChapters}],
                  "searchPhrases": [${profile.examplePhrases}],
                  "keywords": ["pain", "forehead", "sunlight"],
                  "rationale": "Concise 1-sentence reason matching ${profile.bookName}.",
                  "isAmbiguous": false
                }
              ]
            }
        """.trimIndent()

        try {
            val response = withTimeout(22_000L) {
                model.generateContent(prompt)
            }
            val bodyString = response.text ?: return@withContext emptyMap()
            val parsed = JSONObject(bodyString)
            val arr = parsed.optJSONArray("results") ?: return@withContext emptyMap()
            val out = mutableMapOf<Int, SemanticInterpretation>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val idx = obj.optInt("symptomIndex", i + 1)
                val chapters = mutableListOf<String>()
                obj.optJSONArray("targetChapters")?.let { chArr ->
                    for (j in 0 until chArr.length()) {
                        val c = chArr.optString(j).trim().uppercase()
                        if (c.isNotBlank()) chapters.add(c)
                    }
                }
                val phrases = mutableListOf<String>()
                obj.optJSONArray("searchPhrases")?.let { pArr ->
                    for (j in 0 until pArr.length()) {
                        val p = pArr.optString(j).trim()
                        if (p.isNotBlank()) phrases.add(p)
                    }
                }
                val kws = mutableListOf<String>()
                obj.optJSONArray("keywords")?.let { kArr ->
                    for (j in 0 until kArr.length()) {
                        val k = kArr.optString(j).trim()
                        if (k.isNotBlank()) kws.add(k)
                    }
                }
                out[idx] = SemanticInterpretation(
                    normalizedClinicalEnglish = obj.optString("normalizedClinicalEnglish", ""),
                    primaryDomain = obj.optString("primaryDomain", ""),
                    targetChapters = chapters.distinct(),
                    searchPhrases = phrases.distinct(),
                    keywords = kws.distinct(),
                    clinicalRationale = obj.optString("rationale", ""),
                    isAmbiguous = obj.optBoolean("isAmbiguous", false),
                    sourceMode = AiSourceMode.CLOUD_GEMINI
                )
            }
            out
        } catch (e: Exception) {
            Log.w("AiRubricSuggester", "Batched Gemini totality call failed, using offline clinical matcher: ${e.message}")
            emptyMap()
        }
    }

    suspend fun callGeminiForRepertoryConcepts(
        symptomText: String,
        clarification: String = "",
        category: String = "",
        repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT
    ): SemanticInterpretation? = withContext(Dispatchers.IO) {
        val model = semanticModel ?: return@withContext null
        val profile = buildRepertoryPromptProfile(repertoryType)

        val prompt = """
            You are an expert clinical homeopathic repertorization director. Analyze this symptom for ${profile.bookName}:
            Symptom: "$symptomText"
            ${if (category.isNotBlank()) "Clinical Category: \"$category\"" else ""}
            ${if (clarification.isNotBlank()) "Clinician Clarification: \"$clarification\"" else ""}
            Selected Repertory: ${profile.bookName}. ${profile.allowedChaptersNote}

            Rules:
            - Translate non-English symptoms into canonical clinical English.
            ${profile.syntaxRules}
            - Set isAmbiguous=true ONLY when anatomical/domain meaning is truly unclear (e.g. bare "obstinate").

            Respond with JSON only:
            {
              "normalizedClinicalEnglish": "Standard clinical English description",
              "primaryDomain": "MIND | HEAD | STOMACH | GENERALITIES | PARTICULAR",
              "targetChapters": [${profile.exampleChapters}],
              "isAmbiguous": false,
              "clarifyingQuestion": null,
              "clarificationOptions": [],
              "searchPhrases": [${profile.examplePhrases}],
              "keywords": ["pain", "right", "pulsating"],
              "rationale": "Exact ${profile.bookName} rubric match."
            }
        """.trimIndent()

        try {
            val response = withTimeout(20_000L) {
                model.generateContent(prompt)
            }
            val bodyString = response.text ?: return@withContext null
            val parsedJson = JSONObject(bodyString)
            val isAmbiguous = parsedJson.optBoolean("isAmbiguous", false)
            val normalizedClinicalEnglish = parsedJson.optString("normalizedClinicalEnglish", symptomText)
            val primaryDomain = parsedJson.optString("primaryDomain", "")
            val clarifyingQuestion = if (parsedJson.has("clarifyingQuestion") && !parsedJson.isNull("clarifyingQuestion")) {
                parsedJson.optString("clarifyingQuestion")
            } else null

            val targetChapters = mutableListOf<String>()
            parsedJson.optJSONArray("targetChapters")?.let { parsedChapters ->
                for (i in 0 until parsedChapters.length()) {
                    val c = parsedChapters.getString(i).trim().uppercase()
                    if (c.isNotBlank()) targetChapters.add(c)
                }
            }

            val clarificationOptions = mutableListOf<ClarificationOption>()
            parsedJson.optJSONArray("clarificationOptions")?.let { parsedOptions ->
                for (i in 0 until parsedOptions.length()) {
                    val opt = parsedOptions.getJSONObject(i)
                    clarificationOptions.add(
                        ClarificationOption(
                            label = opt.optString("label", ""),
                            clarificationText = opt.optString("clarificationText", ""),
                            targetChapter = opt.optString("targetChapter", "").uppercase()
                        )
                    )
                }
            }

            val phrases = mutableListOf<String>()
            parsedJson.optJSONArray("searchPhrases")?.let { parsedPhrases ->
                for (i in 0 until parsedPhrases.length()) {
                    val p = parsedPhrases.getString(i).trim()
                    if (p.isNotBlank()) phrases.add(p)
                }
            }

            val kws = mutableListOf<String>()
            parsedJson.optJSONArray("keywords")?.let { parsedKws ->
                for (i in 0 until parsedKws.length()) {
                    val k = parsedKws.getString(i).trim()
                    if (k.isNotBlank()) kws.add(k)
                }
            }

            SemanticInterpretation(
                normalizedClinicalEnglish = normalizedClinicalEnglish,
                primaryDomain = primaryDomain,
                targetChapters = targetChapters.distinct(),
                searchPhrases = phrases.distinct(),
                keywords = kws.distinct(),
                clinicalRationale = parsedJson.optString("rationale", ""),
                isAmbiguous = isAmbiguous,
                clarifyingQuestion = clarifyingQuestion,
                clarificationOptions = clarificationOptions,
                sourceMode = AiSourceMode.CLOUD_GEMINI
            )
        } catch (e: Exception) {
            Log.w("AiRubricSuggester", "callGeminiForRepertoryConcepts error: ${e.message}")
            null
        }
    }

    /**
     * Determines whether a symptom is clinically incomplete or ambiguous.
     */
    fun isSymptomAmbiguous(symptomText: String, clarification: String = ""): Boolean {
        val combined = if (clarification.isNotBlank()) "$symptomText $clarification" else symptomText
        val clean = combined.lowercase()
            .replace("[^a-z0-9\\s]".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
        val tokens = clean.split(" ").filter { it.length >= 2 }
        if (tokens.isEmpty()) return true

        val clinicalSignifiers = setOf(
            "head", "forehead", "temple", "vertex", "occiput", "brain", "scalp",
            "eye", "vision", "ear", "nose", "coryza", "face", "mouth", "tongue", "tooth", "teeth", "gums",
            "throat", "stomach", "abdomen", "hypochondria", "rectum", "stool", "bladder", "urine",
            "kidney", "chest", "cough", "heart", "pulse", "back", "lumbar", "spine", "extremities",
            "arm", "hand", "finger", "leg", "knee", "foot", "joint", "skin", "eruption", "sleep",
            "chill", "fever", "perspiration", "sweat", "mind", "memory", "fear", "anxiety", "anger",
            "vertigo", "nausea", "vomiting", "diarrhoea", "diarrhea", "constipation", "appetite", "thirst", "thirstless",
            "pulsating", "throbbing", "burning", "stitching", "cramping", "cutting", "shooting",
            "walking", "night", "morning", "midnight", "cold", "warm", "warmth", "chilly", "hot",
            "motion", "rest", "eating", "drinking", "light", "noise", "pressure", "touch", "menses", "bleeding",
            "sir", "sar", "mathu", "mathe", "mastak", "aankh", "aankho", "kaan", "naak", "gala",
            "pet", "pota", "chhati", "chhathi", "kamar", "peeth", "haath", "pair", "pag",
            "ghutna", "guthno", "sandha", "chamdi", "khansi", "udhras", "chakkar", "chakar",
            "ulti", "chardi", "tav", "bukhar", "thandi", "sardi", "gussa", "gusso", "dar",
            "bhay", "chinta", "khava", "peeva", "dhoop", "tadvu", "chalva"
        )

        val hasClinicalSignifier = tokens.any { token ->
            clinicalSignifiers.contains(token) || clinicalSignifiers.any { sig ->
                token.startsWith(sig) || (sig.startsWith(token) && token.length >= 4)
            }
        }

        val genericVagueWords = setOf(
            "pain", "problem", "issue", "trouble", "sick", "ill", "bad", "feeling", "feel",
            "hurts", "hurt", "something", "disease", "discomfort", "uneasy", "symptom", "condition",
            "severe", "mild", "moderate", "very", "little", "much", "too", "having", "got", "has",
            "dard", "dukhava", "takleef", "bimari", "kharab", "kahi", "kuch", "bahut", "man", "kar"
        )

        if (!hasClinicalSignifier) {
            val nonGeneric = tokens.filter { !genericVagueWords.contains(it) && it.length >= 3 }
            if (nonGeneric.isEmpty()) return true
        }

        return false
    }

    /**
     * Expanded Offline Kent Clinical Extractor supporting 150+ clinical expressions,
     * proper Kent "agg."/"amel." translation, Thermal/Thirst/Sleep/Skin/Cough/Menses/Fever,
     * and zero Hinglish in user-facing clarification prompts.
     */
    private fun localClinicalExtraction(
        symptomText: String,
        clarification: String = "",
        category: String = "",
        repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT,
        caseContextHint: String = ""
    ): SemanticInterpretation {
        val combined = if (clarification.isNotBlank()) "$symptomText $clarification" else symptomText
        val cleanLower = combined.lowercase()
            .replace("<", " worse ")
            .replace(">", " better ")
            .replace("\\bloose\\s+(motion|motions|stool|stools)\\b".toRegex(), " diarrhea ")
            .replace("\\b4\\s*[-–to]+\\s*8\\s*p\\.?m\\.?\\b".toRegex(), " afternoon 4 p.m. to 8 p.m. ")
            .replace("\\b4\\s*p\\.?m\\.?\\b".toRegex(), " afternoon 4 p.m. ")
            .replace("\\b[12]\\s*a\\.?m\\.?\\b".toRegex(), " midnight after 2 a.m. ")
            .replace("\\b3\\s*a\\.?m\\.?\\b".toRegex(), " morning after 3 a.m. ")
            .replace("\\b11\\s*a\\.?m\\.?\\b".toRegex(), " forenoon 11 a.m. ")
            .replace("\\b(cold\\s+wet|wet\\s+weather)\\b".toRegex(), " cold wet weather agg. ")
            .replace("[-:,;./()+]".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()

        val terminologyMap = mapOf(
            "headache" to "head pain", "headaches" to "head pain",
            "toothache" to "teeth pain", "stomachache" to "stomach pain",
            "backache" to "back pain", "earache" to "ear pain",
            "feet" to "foot", "soles" to "sole", "palms" to "palm", "knees" to "knee", "shoulders" to "shoulder",
            "nosebleed" to "epistaxis", "giddiness" to "vertigo", "dizziness" to "vertigo",
            "acidity" to "heartburn", "insomnia" to "sleeplessness",
            "piles" to "hemorrhoids", "forgetful" to "memory weakness", "forgetfulness" to "memory weakness",
            "dyspnea" to "difficult respiration", "dyspnoea" to "difficult respiration",
            "worse" to "agg.", "aggravated" to "agg.", "aggravates" to "agg.", "aggravation" to "agg.",
            "better" to "amel.", "relieved" to "amel.", "ameliorated" to "amel.", "amelioration" to "amel.",
            "throbbing" to "pulsating", "pounding" to "pulsating",
            "sips" to "small quantities", "chilly" to "cold agg.",
            "mathe" to "head", "mathu" to "head", "sir" to "head", "sar" to "head", "mastak" to "head", "kapad" to "forehead",
            "dukhava" to "pain", "dard" to "pain", "dukhav" to "pain", "pida" to "pain", "dukhe" to "pain", "dukh" to "pain", "peeda" to "pain",
            "chakkar" to "vertigo", "chakar" to "vertigo",
            "gussa" to "anger", "gusso" to "anger", "dar" to "fear", "bhay" to "fear", "chinta" to "anxiety",
            "jiddi" to "obstinate headstrong", "jidd" to "obstinate headstrong", "hathi" to "obstinate", "hath" to "obstinate",
            "radvu" to "weeping", "rona" to "weeping", "udaas" to "sadness", "udasi" to "sadness",
            "aankh" to "eye", "aankho" to "eye", "kaan" to "ear", "naak" to "nose",
            "dant" to "teeth", "daant" to "teeth", "gala" to "throat", "galo" to "throat",
            "pet" to "abdomen", "pota" to "abdomen", "abdominal" to "abdomen",
            "gas" to "flatulence", "gassy" to "flatulence", "bloating" to "distension flatulence",
            "bloated" to "distension", "afra" to "distension flatulence", "aaphra" to "distension flatulence", "aafro" to "distension flatulence",
            "vayu" to "flatulence", "vaat" to "flatulence", "aadhman" to "flatulence",
            "ulti" to "vomiting nausea", "chardi" to "vomiting nausea", "ubka" to "nausea",
            "sandas" to "stool", "tatti" to "stool", "jhada" to "stool diarrhea", "dast" to "stool diarrhea",
            "kadak" to "hard", "kathin" to "hard", "mal" to "stool", "malavarodh" to "constipation", "kabjiat" to "constipation", "kabj" to "constipation", "kabziyat" to "constipation",
            "khansi" to "cough", "udhras" to "cough", "dhans" to "cough", "chhati" to "chest", "chhathi" to "chest", "saans" to "respiration", "swas" to "respiration",
            "guthno" to "knee", "ghutna" to "knee", "pag" to "extremities leg", "pair" to "extremities leg",
            "haath" to "extremities hand", "kamar" to "back", "peeth" to "back", "sandha" to "joints", "sandhi" to "joints",
            "dhoop" to "sun", "tadvu" to "sun", "suraj" to "sun", "garmi" to "warmth heat", "thand" to "cold", "thandi" to "cold",
            "raat" to "night", "ratri" to "night", "savare" to "morning", "subah" to "morning", "bapore" to "noon", "dopahar" to "noon",
            "chalva" to "walking motion", "halvachalva" to "motion", "chalna" to "walking motion", "aaram" to "rest",
            "mithai" to "sweets desire", "iccha" to "desire", "tamanna" to "desire", "ichha" to "desire",
            "khava" to "eating", "peeva" to "drinking", "peena" to "drinking",
            "pyas" to "thirst", "pyaas" to "thirst", "taras" to "thirst",
            "chamdi" to "skin", "khajli" to "itching", "kharas" to "itching", "chhale" to "eruptions", "fodi" to "eruptions",
            "bukhar" to "fever", "tav" to "fever", "kapkapi" to "chill shivering", "dhrujari" to "shivering"
        )

        val rawWords = cleanLower.split(" ").filter { it.isNotBlank() }
        val mappedWords = mutableListOf<String>()
        for (w in rawWords) {
            val mapped = terminologyMap[w]
            if (mapped != null) {
                mappedWords.addAll(mapped.split(" "))
            } else {
                mappedWords.add(w)
            }
        }
        val normalizedEnglish = mappedWords.joinToString(" ").replace("\\s+".toRegex(), " ").trim()

        // Ambiguity check for bare generic words
        val isBareObstinate = cleanLower.matches("(?i)^(obstinate|headstrong)$".toRegex())
        val hasExplicitMentalCategory = category.contains("mental", ignoreCase = true)
        val hasMentalContext = listOf("child", "mind", "disposition", "temper", "mood", "stubborn", "jiddi", "jidd")
            .any { containsWord(cleanLower, it) }

        if (isBareObstinate && !hasExplicitMentalCategory && !hasMentalContext && clarification.isBlank()) {
            return SemanticInterpretation(
                normalizedClinicalEnglish = "Obstinate / headstrong",
                primaryDomain = "Ambiguous",
                targetChapters = emptyList(),
                searchPhrases = emptyList(),
                keywords = emptyList(),
                clinicalRationale = "Multi-sense symptom: can indicate mental stubbornness or a physical obstinate condition.",
                isAmbiguous = true,
                clarifyingQuestion = "Does 'obstinate' refer to mental stubbornness or a stubborn physical complaint (e.g. constipation)?",
                clarificationOptions = listOf(
                    ClarificationOption(
                        label = "Mental stubbornness / headstrong",
                        clarificationText = "mental stubbornness headstrong obstinate",
                        targetChapter = "MIND"
                    ),
                    ClarificationOption(
                        label = "Physical symptom (e.g. constipation)",
                        clarificationText = "obstinate physical symptom constipation",
                        targetChapter = "RECTUM"
                    )
                )
            )
        }

        if (isSymptomAmbiguous(normalizedEnglish.ifBlank { symptomText }, clarification)) {
            return SemanticInterpretation(
                normalizedClinicalEnglish = normalizedEnglish.ifBlank { symptomText },
                primaryDomain = "Unknown",
                targetChapters = emptyList(),
                searchPhrases = emptyList(),
                keywords = emptyList(),
                clinicalRationale = "Symptom needs more clinical detail.",
                isAmbiguous = true,
                clarifyingQuestion = "Please describe the location, sensation, or worse/better modality clearly.",
                clarificationOptions = emptyList()
            )
        }

        val isMental = hasExplicitMentalCategory || hasMentalContext || isMentalSymptom(cleanLower)
        val normLower = normalizedEnglish.lowercase()

        // NOTE: "agg" and "amel" MUST NOT be in stopWords!
        val stopWords = setOf(
            "the", "and", "with", "from", "for", "due", "into", "over", "than", "that", "this",
            "a", "an", "of", "to", "in", "at", "by", "on", "or", "is", "are", "was", "were",
            "be", "been", "having", "has", "had", "got", "very", "patient", "feels", "feeling",
            "about", "much", "more", "most", "some", "also",
            "ni", "ki", "ka", "ke", "ko", "se", "me", "ma", "par", "pe", "che", "chhe", "hai", "hain",
            "tha", "thi", "hota", "hoti", "hote", "ane", "ne", "pan", "bahut", "kuch", "no", "na", "nu"
        )

        val isCravings = listOf("craving", "cravings", "desire", "desires", "wants", "likes", "sweet", "sweets", "thirst", "thirstless")
            .any { containsWord(normLower, it) }
        val isAversion = listOf("aversion", "aversions", "dislike", "hate").any { containsWord(normLower, it) }
        val isStool = listOf("stool", "stools", "constipation", "diarrhea", "diarrhoea").any { containsWord(normLower, it) }
        val isGasOrFlatulence = listOf("flatulence", "flatus", "distension").any { containsWord(normLower, it) }
        val isCough = listOf("cough", "expectoration").any { containsWord(normLower, it) }
        val isSkin = listOf("skin", "itching", "eruptions", "urticaria", "boils", "eczema", "rash").any { containsWord(normLower, it) }
        val isSleep = listOf("sleep", "sleeplessness", "insomnia", "dreams", "waking").any { containsWord(normLower, it) }
        val isThermal = listOf("vital heat", "open air", "warm room", "coldness", "chilliness").any { normLower.contains(it) } ||
                (containsWord(cleanLower, "chilly") || containsWord(cleanLower, "hot") && category.contains("general", ignoreCase = true))

        val targetChapters = mutableListOf<String>()
        when {
            isCravings || isAversion -> {
                targetChapters.add("STOMACH")
                if (!isKentFamily(repertoryType)) targetChapters.add("GENERALITIES")
            }
            isStool -> targetChapters.addAll(listOf("STOOL", "RECTUM"))
            isGasOrFlatulence -> targetChapters.add("ABDOMEN")
            isMental -> targetChapters.add("MIND")
            isThermal -> targetChapters.addAll(listOf("GENERALITIES", "CHILL"))
            else -> targetChapters.addAll(getTargetChaptersForCategory(category, normalizedEnglish, repertoryType))
        }
        if (targetChapters.isEmpty() && caseContextHint.contains("stomach", ignoreCase = true) && normLower.contains("eating")) {
            targetChapters.add("STOMACH")
        }
        val bookTargetChapters = mapChaptersForRepertory(targetChapters, repertoryType).ifEmpty { targetChapters }

        val meaningfulTokens = mappedWords
            .filter { it.length >= 2 && !stopWords.contains(it) }
            .distinct()

        val locationTerms = setOf(
            "head", "forehead", "temple", "vertex", "occiput", "eye", "vision", "ear", "hearing",
            "nose", "face", "mouth", "teeth", "throat", "stomach", "abdomen", "chest", "cough",
            "back", "lumbar", "knee", "extremities", "skin", "mind", "vertigo", "rectum", "stool",
            "bladder", "urine", "kidney", "sleep", "chill", "fever", "perspiration"
        )
        val locations = if (isMental) emptyList() else meaningfulTokens.filter { locationTerms.contains(it) }
        val nonLocations = meaningfulTokens.filter { !locations.contains(it) }

        val searchPhrases = mutableListOf<String>()
        val keywords = mutableListOf<String>()

        when {
            containsWord(normLower, "thirstless") -> {
                searchPhrases.addAll(listOf("thirstless", "thirstless, heat", "thirstless, chill"))
                keywords.addAll(listOf("thirstless", "thirst"))
            }
            containsWord(normLower, "thirst") -> {
                when {
                    normLower.contains("small") || containsWord(cleanLower, "sips") -> {
                        searchPhrases.addAll(listOf("thirst, small quantities", "thirst, sips", "thirst, burning"))
                    }
                    normLower.contains("large") || normLower.contains("unquenchable") || normLower.contains("extreme") -> {
                        searchPhrases.addAll(listOf("thirst, extreme", "thirst, large quantities", "thirst, unquenchable"))
                    }
                    normLower.contains("cold") -> {
                        searchPhrases.addAll(listOf("desires, cold water", "desires, cold drinks", "thirst, cold"))
                    }
                    else -> searchPhrases.addAll(listOf("thirst", "thirst, evening", "thirst, night"))
                }
                keywords.add("thirst")
            }
            isCravings -> {
                val cravingDropWords = setOf("craving", "cravings", "desire", "desires", "wants", "likes", "eat", "eating", "drink", "drinking")
                val itemTokens = meaningfulTokens.filter { !cravingDropWords.contains(it) }
                val itemString = itemTokens.joinToString(" ")
                if (normLower.contains("ice cream")) {
                    searchPhrases.addAll(listOf("desires, ice cream", "desires, ice", "desires"))
                    keywords.addAll(listOf("desires", "ice cream", "ice"))
                } else if (itemString.isNotBlank()) {
                    searchPhrases.addAll(listOf("desires, $itemString", "desires $itemString"))
                    if (itemTokens.isNotEmpty()) searchPhrases.add("desires, ${itemTokens[0]}")
                    searchPhrases.add(itemString)
                    keywords.addAll(listOf("desires") + itemTokens)
                } else {
                    searchPhrases.add("desires")
                    keywords.add("desires")
                }
            }
            isAversion -> {
                val aversionDropWords = setOf("aversion", "aversions", "dislike", "hate")
                val itemTokens = meaningfulTokens.filter { !aversionDropWords.contains(it) }
                val itemString = itemTokens.joinToString(" ")
                if (itemString.isNotBlank()) {
                    searchPhrases.addAll(listOf("aversion, $itemString", "aversion $itemString", itemString))
                    keywords.addAll(listOf("aversion") + itemTokens)
                } else {
                    searchPhrases.add("aversion")
                    keywords.add("aversion")
                }
            }
            isStool -> {
                if (containsWord(normLower, "hard") || containsWord(normLower, "knotty")) {
                    searchPhrases.addAll(listOf("hard, knotty", "hard", "knotty", "constipation"))
                    keywords.addAll(listOf("hard", "knotty", "constipation"))
                } else if (containsWord(normLower, "constipation")) {
                    searchPhrases.addAll(listOf("constipation", "constipation, ineffectual", "hard"))
                    keywords.addAll(listOf("constipation", "hard"))
                } else if (containsWord(normLower, "diarrhea") || containsWord(normLower, "diarrhoea")) {
                    val extras = meaningfulTokens.filter { it != "diarrhea" && it != "diarrhoea" && it != "after" }
                    extras.forEach { ex -> searchPhrases.add("diarrhea, $ex") }
                    searchPhrases.addAll(listOf("diarrhea", "diarrhea, morning"))
                    keywords.addAll(listOf("diarrhea") + extras)
                } else {
                    meaningfulTokens.forEach { tok ->
                        searchPhrases.add(tok)
                        keywords.add(tok)
                    }
                }
            }
            isGasOrFlatulence -> {
                searchPhrases.addAll(listOf("flatulence", "distension", "flatus"))
                keywords.addAll(listOf("flatulence", "distension", "flatus"))
            }
            isThermal -> {
                if (containsWord(cleanLower, "chilly") || normLower.contains("cold agg")) {
                    searchPhrases.addAll(listOf("heat, vital, lack of", "cold, agg.", "chilliness"))
                    keywords.addAll(listOf("heat", "vital", "cold", "agg."))
                } else if (normLower.contains("open air")) {
                    searchPhrases.addAll(listOf("air, open, amel.", "air, open, agg.", "air, open"))
                    keywords.addAll(listOf("air", "open"))
                } else {
                    searchPhrases.addAll(listOf("warm, agg.", "warm, room, agg.", "heat, sensation of"))
                    keywords.addAll(listOf("warm", "heat", "agg."))
                }
            }
            isCough -> {
                if (normLower.contains("dry") && normLower.contains("night")) {
                    searchPhrases.addAll(listOf("dry, night", "night", "dry"))
                } else if (normLower.contains("dry")) {
                    searchPhrases.addAll(listOf("dry", "dry, evening", "dry, morning"))
                } else if (normLower.contains("night")) {
                    searchPhrases.addAll(listOf("night", "midnight, after", "lying, agg."))
                } else {
                    nonLocations.forEach { searchPhrases.add(it) }
                    searchPhrases.add("cough")
                }
                keywords.addAll(listOf("cough") + nonLocations)
            }
            isSkin -> {
                if (normLower.contains("itching") && normLower.contains("night")) {
                    searchPhrases.addAll(listOf("itching, night", "itching, warmth, agg.", "itching"))
                } else if (normLower.contains("itching")) {
                    searchPhrases.addAll(listOf("itching", "itching, burning", "itching, scratching"))
                } else {
                    nonLocations.forEach { searchPhrases.add(it) }
                }
                keywords.addAll(nonLocations)
            }
            isSleep -> {
                if (normLower.contains("waking") || normLower.contains("2 am") || normLower.contains("3 am")) {
                    searchPhrases.addAll(listOf("waking, midnight, after", "sleeplessness, midnight, after", "waking"))
                } else {
                    searchPhrases.addAll(listOf("sleeplessness", "sleeplessness, thoughts", "dreams"))
                }
                keywords.addAll(nonLocations + listOf("sleep", "sleeplessness"))
            }
            isMental -> {
                if (normLower.contains("fear") && normLower.contains("death")) {
                    searchPhrases.addAll(listOf("fear, death, of", "fear, death", "death, fear of"))
                    keywords.addAll(listOf("fear", "death"))
                }
                if (normLower.contains("fear") && normLower.contains("dark")) {
                    searchPhrases.addAll(listOf("fear, dark", "fear, ghosts"))
                    keywords.addAll(listOf("fear", "dark"))
                }
                if (normLower.contains("fear") && normLower.contains("alone")) {
                    searchPhrases.addAll(listOf("fear, alone, of being", "company, desire for"))
                    keywords.addAll(listOf("fear", "alone"))
                }
                if (normLower.contains("anxiety") && normLower.contains("health")) {
                    searchPhrases.addAll(listOf("anxiety, health, about", "anxiety, health"))
                    keywords.addAll(listOf("anxiety", "health"))
                }
                if (normLower.contains("memory") && (normLower.contains("weak") || normLower.contains("loss"))) {
                    searchPhrases.addAll(listOf("memory, weakness of", "memory, loss of", "forgetful"))
                    keywords.addAll(listOf("memory", "weakness"))
                }
                if (normLower.contains("weep") || normLower.contains("crying")) {
                    searchPhrases.addAll(listOf("weeping, tearful mood", "weeping, easily", "weeping"))
                    keywords.add("weeping")
                }
                if (normLower.contains("sad") || normLower.contains("depress")) {
                    searchPhrases.addAll(listOf("sadness, despondency", "sadness"))
                    keywords.add("sadness")
                }
                if (normLower.contains("irritab") || normLower.contains("anger")) {
                    searchPhrases.addAll(listOf("irritability", "anger, irascibility", "anger"))
                    keywords.addAll(listOf("irritability", "anger"))
                }
                if (normLower.contains("obstinate") || normLower.contains("headstrong")) {
                    searchPhrases.addAll(listOf("obstinate", "obstinate, children", "headstrong"))
                }
                if (normLower.contains("2 am") || normLower.contains("midnight")) {
                    searchPhrases.addAll(listOf("anxiety, midnight, after", "fear, night", "restlessness, night"))
                }
                if (normLower.contains("consolation")) {
                    searchPhrases.addAll(listOf("consolation, agg.", "consolation, amel.", "weeping, consolation"))
                }
                meaningfulTokens.forEach { tok ->
                    searchPhrases.add(tok)
                    keywords.add(tok)
                }
                if (meaningfulTokens.size >= 2) {
                    searchPhrases.add("${meaningfulTokens[0]}, ${meaningfulTokens[1]}")
                    searchPhrases.add("${meaningfulTokens[1]}, ${meaningfulTokens[0]}")
                }
            }
            else -> {
                val isHeadache = normLower.contains("head pain") || locations.contains("head")
                if (isHeadache) {
                    if (normLower.contains("right")) searchPhrases.add("pain, sides, right")
                    if (normLower.contains("left")) searchPhrases.add("pain, sides, left")
                    if (normLower.contains("sun")) searchPhrases.addAll(listOf("pain, sun", "pain, forehead, sunlight", "sun, from exposure to"))
                    if (normLower.contains("forehead")) searchPhrases.add("pain, forehead")
                    if (normLower.contains("temple")) searchPhrases.add("pain, temples")
                    if (normLower.contains("occiput")) searchPhrases.add("pain, occiput")
                    if (normLower.contains("vertex")) searchPhrases.add("pain, vertex")
                    if (normLower.contains("pulsating")) searchPhrases.addAll(listOf("pain, pulsating", "pulsating, beating, throbbing"))
                    if (normLower.contains("burst")) searchPhrases.add("pain, bursting")
                    if (normLower.contains("light") && normLower.contains("agg.")) searchPhrases.add("pain, light, agg.")
                    if (normLower.contains("pressure") && normLower.contains("amel.")) searchPhrases.add("pain, pressure, amel.")
                    if (normLower.contains("motion") && normLower.contains("agg.")) searchPhrases.add("pain, motion, agg.")
                    nonLocations.filter { it != "pain" && it != "agg." && it != "amel." }.forEach { mod ->
                        searchPhrases.add("pain, $mod")
                    }
                    searchPhrases.add("pain")
                    keywords.add("pain")
                }
                if ((normLower.contains("burning") || normLower.contains("hot") || normLower.contains("heat")) && normLower.contains("sole")) {
                    searchPhrases.addAll(listOf("pain, burning, foot, sole", "heat, foot, sole", "burning, sole"))
                    keywords.addAll(listOf("burning", "foot", "sole"))
                }
                if (normLower.contains("menses") && (normLower.contains("painful") || normLower.contains("pain") || normLower.contains("dysmenorrhea"))) {
                    searchPhrases.addAll(listOf("menses, painful, dysmenorrhea", "menses, painful"))
                    keywords.addAll(listOf("menses", "painful"))
                }
                if (normLower.contains("urination") && normLower.contains("burning")) {
                    searchPhrases.addAll(listOf("pain, burning, urination, during", "burning, urination"))
                    keywords.addAll(listOf("burning", "urination"))
                }
                if (normLower.contains("heartburn")) {
                    searchPhrases.addAll(listOf("heartburn", "eructations, sour"))
                    keywords.add("heartburn")
                }
                if (normLower.contains("palpitation")) {
                    searchPhrases.addAll(listOf("palpitation heart", "palpitation"))
                    keywords.add("palpitation")
                }

                // Modality-aware combos
                val hasAgg = nonLocations.contains("agg.")
                val hasAmel = nonLocations.contains("amel.")
                if (normLower.contains("4 p m") || normLower.contains("4 pm") || (normLower.contains("afternoon") && cleanLower.contains("4"))) {
                    searchPhrases.addAll(listOf("afternoon, 4 p.m.", "afternoon, 4 p.m. to 8 p.m.", "afternoon"))
                }
                if (normLower.contains("midnight") && normLower.contains("2")) {
                    searchPhrases.addAll(listOf("midnight, after", "night, after 2 a.m."))
                }
                for (mod in nonLocations.filter { it != "agg." && it != "amel." }.take(4)) {
                    if (hasAgg) searchPhrases.add("$mod, agg.")
                    if (hasAmel) searchPhrases.add("$mod, amel.")
                }

                for (loc in locations) {
                    for (mod in nonLocations.take(3)) {
                        searchPhrases.add("$loc $mod")
                    }
                }
                if (meaningfulTokens.size >= 2) {
                    searchPhrases.add("${meaningfulTokens[0]} ${meaningfulTokens[1]}")
                    if (meaningfulTokens.size >= 3) {
                        searchPhrases.add("${meaningfulTokens[0]} ${meaningfulTokens[2]}")
                    }
                } else if (meaningfulTokens.isNotEmpty()) {
                    searchPhrases.add(meaningfulTokens[0])
                }
                locations.forEach { keywords.add(it) }
                meaningfulTokens.forEach { w -> if (!keywords.contains(w) && keywords.size < 6) keywords.add(w) }
            }
        }

        val primaryDomain = when {
            isCravings || isAversion -> "STOMACH"
            isMental -> "MIND"
            isThermal || targetChapters.contains("GENERALITIES") -> "GENERALITIES"
            else -> "PARTICULAR"
        }

        // Adapt search phrases for non-Kent repertories (Nash natural prose, Roberts similes, Boger concise, Boericke headings)
        val rawCombinedTokens = cleanLower.split(" ").filter { it.length >= 3 && !stopWords.contains(it) }.distinct()
        val adaptedPhrases = when (repertoryType) {
            RepertoryRepository.REPERTORY_NASH -> {
                val naturalList = searchPhrases.map {
                    it.replace("agg.", "worse").replace("amel.", "better").replace(", ", " ").trim()
                }
                val directRaw = if (rawCombinedTokens.size >= 2) listOf(rawCombinedTokens.take(2).joinToString(" ")) else emptyList()
                val extra = (rawCombinedTokens + nonLocations).distinct().map { w ->
                    when (w) {
                        "agg." -> "worse"
                        "amel." -> "better"
                        "pulsating" -> "throbbing"
                        else -> w
                    }
                }
                (directRaw + naturalList + extra).distinct()
            }
            RepertoryRepository.REPERTORY_ROBERTS -> {
                val cleanRoots = (rawCombinedTokens + meaningfulTokens).filter { it != "agg." && it != "amel." }.distinct()
                val simileHints = cleanRoots.map { "$it as if" } + cleanRoots
                (simileHints + searchPhrases.map { it.replace("agg.", "").replace("amel.", "").replace(", ", " ").trim() })
                    .filter { it.isNotBlank() }
                    .distinct()
            }
            RepertoryRepository.REPERTORY_BOGER -> {
                val bogerExtras = buildList {
                    if (normLower.contains("fear")) add("Fearsome")
                    if (normLower.contains("pulsating") || cleanLower.contains("throbbing")) {
                        add("Throbbing")
                        add("Pulsating")
                    }
                    if (normLower.contains("sweet")) add("Sweets")
                    addAll(rawCombinedTokens.filter { it != "agg." && it != "amel." })
                }
                val bogerModTokens = nonLocations.map { it.replace("agg.", "worse").replace("amel.", "better") }
                (bogerExtras + searchPhrases + bogerModTokens + meaningfulTokens.filter { it != "agg." && it != "amel." }).distinct()
            }
            RepertoryRepository.REPERTORY_BOERICKE -> {
                val boerickeExtras = buildList {
                    if (normLower.contains("fear") && normLower.contains("death")) add("Fears, Dread, Death")
                    if (normLower.contains("fear")) add("Fears, Dread")
                    if (cleanLower.contains("throbbing") || normLower.contains("pulsating")) {
                        add("Throbbing")
                        add("Pulsating")
                    }
                    if (cleanLower.contains("headache")) add("Headache")
                    if (normLower.contains("sweet")) add("Sweets")
                    addAll(rawCombinedTokens.filter { it != "agg." && it != "amel." })
                }
                val boerickeClean = searchPhrases.map { it.replace(", agg.", "").replace(", amel.", "").trim() }
                (boerickeExtras + boerickeClean + searchPhrases + meaningfulTokens.filter { it != "agg." && it != "amel." }).distinct()
            }
            else -> searchPhrases.distinct()
        }

        val finalKeywords = if (!isKentFamily(repertoryType)) {
            (rawCombinedTokens + keywords).map {
                it.replace("agg.", "worse").replace("amel.", "better")
            }.distinct()
        } else {
            keywords.distinct()
        }

        val bookTitle = RepertoryRepository.repertoryDisplayTitle(repertoryType)
        return SemanticInterpretation(
            normalizedClinicalEnglish = normalizedEnglish.ifBlank { symptomText },
            primaryDomain = primaryDomain,
            targetChapters = bookTargetChapters.distinct(),
            searchPhrases = adaptedPhrases.filter { it.isNotBlank() }.distinct(),
            keywords = finalKeywords,
            clinicalRationale = "Matched using $bookTitle syntax and clinical domain alignment.",
            isAmbiguous = false,
            sourceMode = AiSourceMode.OFFLINE_ENGINE
        )
    }

    /**
     * Clinically grounded confidence scorer evaluating concept match, modality alignment
     * (agg./amel.), token overlap, and chapter exactness.
     */
    fun calculateDynamicConfidence(
        symptomText: String,
        rubric: RubricEntity,
        rank: Int,
        relevanceGrade: String,
        category: String = "",
        expectedChapters: List<String> = emptyList(),
        repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT
    ): Int {
        val stopWords = setOf(
            "the", "and", "with", "from", "for", "due", "into", "over", "than", "that", "this",
            "a", "an", "of", "to", "in", "at", "by", "on", "or", "is", "are", "was", "were",
            "be", "been", "having", "has", "had", "got", "about", "as", "if"
        )
        val sClean = symptomText.lowercase()
            .replace("<", " agg ")
            .replace(">", " amel ")
            .replace("worse", "agg")
            .replace("better", "amel")
            .replace("throbbing", "pulsating")
            .replace("\\bfeet\\b".toRegex(), "foot")
            .replace("\\bsoles\\b".toRegex(), "sole")
            .replace("\\bteeth\\b".toRegex(), "tooth")
            .replace("\\bacidity\\b".toRegex(), "heartburn")
            .replace("\\bnosebleed\\b".toRegex(), "epistaxis")
            .replace("\\binsomnia\\b".toRegex(), "sleeplessness")
            .replace("\\b(dizziness|giddiness)\\b".toRegex(), "vertigo")
            .replace("[-:,;./()]+".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
        val effectiveChap = if (repertoryType == RepertoryRepository.REPERTORY_ROBERTS) {
            extractRobertsEffectiveChapter(rubric)
        } else {
            rubric.chapter.uppercase().trim()
        }
        val rClean = rubric.rubricText.lowercase()
            .replace("<", " agg ")
            .replace(">", " amel ")
            .replace("worse", "agg")
            .replace("better", "amel")
            .replace("throbbing", "pulsating")
            .replace("\\bfearsome\\b".toRegex(), "fear")
            .replace("\\bfears\\b".toRegex(), "fear")
            .replace("[-:,;./()]+".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()

        val sTokens = sClean.split(" ")
            .filter { it.length >= 3 && !stopWords.contains(it) }
            .distinct()

        val rTextTokens = rClean.split(" ")
            .filter { it.length >= 3 && !stopWords.contains(it) }
        val rTokens = (rTextTokens + effectiveChap.lowercase().split(" "))
            .filter { it.isNotBlank() && !stopWords.contains(it) }
            .toSet()

        fun tokensMatchConcept(sTok: String, rTok: String): Boolean {
            if (rTok == sTok) return true
            if (rTok.length >= 3 && sTok.length >= 3 && (rTok.startsWith(sTok) || sTok.startsWith(rTok))) return true
            return when (sTok) {
                "desire", "desires", "craving", "cravings" -> rTok in setOf("desire", "desires", "craving", "appetite", "sweet", "sweets")
                "headache" -> rTok in setOf("head", "headache", "pain")
                "sips" -> rTok in setOf("small", "sips", "little")
                "burning" -> rTok in setOf("burning", "heat")
                "sweat", "perspiration" -> rTok in setOf("sweat", "perspiration")
                "dread", "fear" -> rTok in setOf("fear", "dread", "fearsome")
                "sleeping", "sleep" -> rTok in setOf("sleep", "sleeplessness", "sleepiness")
                else -> false
            }
        }

        val isExactConceptMatch = when {
            sClean.contains("desire") && rClean.contains("desires") && sClean.contains("ice cream") && rClean.contains("ice cream") -> true
            sClean.contains("hard") && sClean.contains("stool") && effectiveChap == "STOOL" && rClean == "hard" -> true
            sClean.contains("pulsating") && sClean.contains("head") && effectiveChap == "HEAD" && (rClean == "pain pulsating" || rClean.contains("pulsating beating")) -> true
            sClean.contains("fear") && sClean.contains("death") && effectiveChap == "MIND" && (rClean == "fear death of" || rClean.contains("fear of death")) -> true
            sClean.contains("fear") && sClean.contains("dark") && effectiveChap == "MIND" && rClean.contains("fear") && rClean.contains("dark") -> true
            rClean == sClean -> true
            else -> false
        }

        if (isExactConceptMatch) return 96

        val matchedTokens = sTokens.count { sTok -> rTokens.any { rTok -> tokensMatchConcept(sTok, rTok) } }
        val coverageRatio = if (sTokens.isNotEmpty()) matchedTokens.toFloat() / sTokens.size.toFloat() else 0.5f

        var score = when {
            coverageRatio >= 1.0f -> 90
            coverageRatio >= 0.75f -> 85
            coverageRatio >= 0.50f -> 77
            coverageRatio >= 0.33f -> 67
            else -> 54
        }

        // Modality alignment bonus / penalty
        if (sTokens.contains("agg") && rTokens.contains("agg")) score += 4
        if (sTokens.contains("amel") && rTokens.contains("amel")) score += 4
        if (sTokens.contains("agg") && rTokens.contains("amel")) score -= 12
        if (sTokens.contains("amel") && rTokens.contains("agg")) score -= 12

        // Chapter alignment bonus
        if (expectedChapters.isNotEmpty() && expectedChapters.any { it.equals(effectiveChap, ignoreCase = true) }) {
            score += 4
        }

        // Prioritize concise canonical parent rubrics and penalize unmentioned extra sub-qualifiers in Kent
        if (repertoryType == RepertoryRepository.REPERTORY_ORIGINAL_KENT || repertoryType == RepertoryRepository.REPERTORY_EXTENDED_KENT) {
            val extraUnmentioned = rTextTokens.count { rTok ->
                rTok != "agg" && rTok != "amel" && sTokens.none { sTok -> tokensMatchConcept(sTok, rTok) }
            }
            if (extraUnmentioned == 0 && matchedTokens >= 2) {
                score += 4
            } else if (extraUnmentioned >= 2) {
                score -= ((extraUnmentioned - 1) * 3).coerceAtMost(16)
            }
        }

        // Down-rank rubrics with 0 mapped remedies (e.g. cross-reference placeholders in Boger/Boericke)
        if (rubric.remediesJson.isBlank() || rubric.remediesJson == "{}") {
            score -= 25
        }

        return score.coerceIn(38, 97)
    }
}
