package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RemedyDurationInfo(
    val abbreviation: String,
    val approxWeeks: Int, // 0 = Acute / Short-acting (< 7 days)
    val durationLabel: String,
    val actionCategory: String // "Acute / Short (<1 wk)", "Moderate (1-3 wks)", "Deep Constitutional (4-6+ wks)"
)

data class RemedyRelationshipSet(
    val remedyAbbreviation: String,
    val complementary: List<String> = emptyList(),
    val followsWell: List<String> = emptyList(),
    val antidotes: List<String> = emptyList(),
    val inimical: List<String> = emptyList(),
    val compare: List<String> = emptyList(),
    val durationInfo: RemedyDurationInfo? = null,
    val sourceLabel: String = "Classical & Boericke"
) {
    val isEmpty: Boolean
        get() = complementary.isEmpty() && followsWell.isEmpty() && antidotes.isEmpty() && inimical.isEmpty() && compare.isEmpty() && durationInfo == null
}

/**
 * Provides clinical Remedy Relationships (Complementary, Follows Well, Antidotes, Inimical, Compare)
 * by combining Boericke's offline Relationship/Antidotes database sections with classical
 * Gibson-Miller / Kent polycrest relationship tables.
 */
object RemedyRelationshipRepository {

    private val aliasMap = mapOf(
        "aconite" to "ACON", "acon" to "ACON",
        "alumina" to "ALUM", "alum" to "ALUM",
        "apis" to "APIS",
        "arnica" to "ARN", "arn" to "ARN",
        "ars" to "ARS", "arsenicum" to "ARS", "arsen" to "ARS",
        "bapt" to "BAPT",
        "bell" to "BELL", "belladonna" to "BELL",
        "bry" to "BRY", "bryonia" to "BRY",
        "calc" to "CALC", "calc-c" to "CALC", "calcarea" to "CALC",
        "calc-p" to "CALC-P", "calc phos" to "CALC-P",
        "camph" to "CAMPH", "camphor" to "CAMPH",
        "carb-v" to "CARB-V", "carbo veg" to "CARB-V",
        "caust" to "CAUST", "causticum" to "CAUST",
        "cham" to "CHAM", "chamomilla" to "CHAM",
        "chin" to "CHIN", "china" to "CHIN",
        "coff" to "COFF", "coffea" to "COFF",
        "con" to "CON",
        "dulc" to "DULC",
        "ferr" to "FERR", "ferrum" to "FERR",
        "gels" to "GELS",
        "graph" to "GRAPH",
        "hep" to "HEP", "hepar" to "HEP",
        "hyos" to "HYOS",
        "ign" to "IGN", "ignatia" to "IGN", "ignat" to "IGN",
        "ip" to "IP", "ipec" to "IP",
        "kali-bi" to "KALI-BI",
        "kali-c" to "KALI-C", "kali carb" to "KALI-C",
        "kali-m" to "KALI-M", "kali mur" to "KALI-M",
        "kali-p" to "KALI-P",
        "kali-s" to "KALI-S",
        "lach" to "LACH", "lachesis" to "LACH",
        "lyc" to "LYC", "lycop" to "LYC", "lycopodium" to "LYC",
        "mag-c" to "MAG-C",
        "mag-p" to "MAG-P",
        "merc" to "MERC", "mercur" to "MERC", "mercurius" to "MERC",
        "nat-m" to "NAT-M", "nat mur" to "NAT-M",
        "nat-s" to "NAT-S",
        "nit-ac" to "NIT-AC", "nitric acid" to "NIT-AC",
        "nux-v" to "NUX-V", "nux" to "NUX-V", "nux vomica" to "NUX-V",
        "op" to "OP",
        "ph-ac" to "PH-AC", "phos ac" to "PH-AC",
        "phos" to "PHOS", "phosphorus" to "PHOS",
        "plat" to "PLAT",
        "psor" to "PSOR", "psorin" to "PSOR",
        "puls" to "PULS", "pulsatilla" to "PULS",
        "rhus-t" to "RHUS-T", "rhus" to "RHUS-T", "rhus tox" to "RHUS-T",
        "ruta" to "RUTA",
        "sep" to "SEP", "sepia" to "SEP",
        "sil" to "SIL", "silicea" to "SIL",
        "spong" to "SPONG",
        "staph" to "STAPH",
        "stram" to "STRAM",
        "sulph" to "SULPH", "sulphur" to "SULPH", "sulf" to "SULPH",
        "thuj" to "THUJ", "thuja" to "THUJ",
        "tub" to "TUB",
        "verat" to "VERAT",
        "zinc" to "ZINC", "zincum" to "ZINC"
    )

    private val classicalTable: Map<String, RemedyRelationshipSet> = mapOf(
        "ACON" to RemedyRelationshipSet("ACON", complementary = listOf("COFF", "SULPH"), followsWell = listOf("ARN", "BELL", "BRY", "PULS", "SPONG", "SULPH"), antidotes = listOf("ACET-AC", "BELL", "CHAM", "NUX-V"), compare = listOf("BELL", "FERR-P", "GELS")),
        "APIS" to RemedyRelationshipSet("APIS", complementary = listOf("NAT-M"), followsWell = listOf("ARS", "GRAPH", "IOD", "PULS", "SULPH"), antidotes = listOf("CANTH", "IP", "LACH"), inimical = listOf("RHUS-T"), compare = listOf("BELL", "ARS", "VESPA")),
        "ARN" to RemedyRelationshipSet("ARN", complementary = listOf("ACON", "RHUS-T", "CALC"), followsWell = listOf("ACON", "ARS", "BRY", "CALC", "RHUS-T", "SULPH"), antidotes = listOf("CAMPH", "CHIN", "IP"), compare = listOf("BELL-P", "CALEND", "RUTA", "RHUS-T")),
        "ARS" to RemedyRelationshipSet("ARS", complementary = listOf("ALL-S", "CARB-V", "PHOS", "THUJ"), followsWell = listOf("ACON", "CALC", "CHIN", "LYC", "NUX-V", "PHOS", "PULS", "SULPH"), antidotes = listOf("CAMPH", "CHIN", "FERR", "HEP", "NUX-V"), compare = listOf("CHIN", "PHOS", "VERAT", "KALI-ARS")),
        "BELL" to RemedyRelationshipSet("BELL", complementary = listOf("CALC"), followsWell = listOf("CALC", "CHAM", "HEP", "LACH", "MERC", "PULS", "SULPH"), antidotes = listOf("CAMPH", "COFF", "HYOS", "OP"), compare = listOf("ACON", "GLON", "HYOS", "STRAM")),
        "BRY" to RemedyRelationshipSet("BRY", complementary = listOf("ALUM", "RHUS-T"), followsWell = listOf("ALUM", "ARS", "CALC", "KALI-C", "LYC", "NUX-V", "PHOS", "RHUS-T", "SULPH"), antidotes = listOf("ACON", "CHAM", "NUX-V", "PULS"), compare = listOf("KALI-C", "PHOS", "RHUS-T", "STELL")),
        "CALC" to RemedyRelationshipSet("CALC", complementary = listOf("BELL", "RHUS-T"), followsWell = listOf("BELL", "LYC", "NIT-AC", "PHOS", "SIL", "SULPH"), antidotes = listOf("CAMPH", "CHIN", "NIT-AC", "SULPH"), inimical = listOf("KALI-BI"), compare = listOf("BAR-C", "GRAPH", "LYC", "SIL")),
        "CARB-V" to RemedyRelationshipSet("CARB-V", complementary = listOf("KALI-C"), followsWell = listOf("ARS", "CHIN", "DROS", "KALI-C", "LACH"), antidotes = listOf("ARS", "CAMPH", "COFF", "LACH"), compare = listOf("ARS", "CHIN", "LYC", "VERAT")),
        "CAUST" to RemedyRelationshipSet("CAUST", complementary = listOf("CARB-V", "PETR"), followsWell = listOf("CALC", "KALI-I", "LYC", "PULS", "RHUS-T", "SEP", "SULPH"), antidotes = listOf("ASAF", "COFF", "NUX-V"), inimical = listOf("PHOS"), compare = listOf("PHOS", "RHUS-T", "SEP")),
        "CHAM" to RemedyRelationshipSet("CHAM", complementary = listOf("BELL", "MAG-C"), followsWell = listOf("BELL", "CALC", "PULS"), antidotes = listOf("ACON", "CAMPH", "COFF", "IGN", "NUX-V", "PULS"), compare = listOf("BELL", "CINA", "COFF", "IGN")),
        "CHIN" to RemedyRelationshipSet("CHIN", complementary = listOf("FERR"), followsWell = listOf("ARS", "CALC", "CARB-V", "FERR", "LACH", "PULS", "SULPH"), antidotes = listOf("ARN", "ARS", "CARB-V", "FERR", "IP", "NAT-M"), compare = listOf("ARS", "CARB-V", "FERR", "PH-AC")),
        "GELS" to RemedyRelationshipSet("GELS", complementary = listOf("SEP"), followsWell = listOf("BAPT", "BRY", "IP"), antidotes = listOf("CHIN", "COFF", "DIG"), compare = listOf("BAPT", "BELL", "BRY", "FERR-P")),
        "GRAPH" to RemedyRelationshipSet("GRAPH", complementary = listOf("ARS", "CAUST", "FERR", "HEP", "LYC"), followsWell = listOf("CALC", "LYC", "PULS", "SEP", "SULPH"), antidotes = listOf("ACON", "ARS", "NUX-V"), compare = listOf("CALC", "PETR", "PSOR", "SULPH")),
        "HEP" to RemedyRelationshipSet("HEP", complementary = listOf("SIL"), followsWell = listOf("BELL", "MERC", "NIT-AC", "SIL", "SPONG", "SULPH"), antidotes = listOf("BELL", "CHAM", "SIL"), compare = listOf("KALI-S", "MERC", "PSOR", "SIL")),
        "IGN" to RemedyRelationshipSet("IGN", complementary = listOf("NAT-M"), followsWell = listOf("ARS", "BELL", "CALC", "NAT-M", "NUX-V", "PHOS", "PULS", "SEP", "SULPH"), antidotes = listOf("ARN", "CHAM", "COFF", "PULS"), inimical = listOf("COFF", "NUX-V", "TAB"), compare = listOf("CIMIC", "GELS", "NAT-M", "PULS")),
        "KALI-C" to RemedyRelationshipSet("KALI-C", complementary = listOf("CARB-V"), followsWell = listOf("ARS", "LYC", "NIT-AC", "PHOS", "PULS", "SEP", "SULPH"), antidotes = listOf("CAMPH", "COFF"), compare = listOf("BRY", "CALC", "LYC", "STANN")),
        "LACH" to RemedyRelationshipSet("LACH", complementary = listOf("HEPATICA", "LYC", "NIT-AC"), followsWell = listOf("ARS", "BELL", "CARB-V", "CAUST", "CON", "MERC", "SULPH"), antidotes = listOf("ARS", "BELL", "MERC", "NUX-V"), inimical = listOf("ACET-AC", "AM-C", "PSOR"), compare = listOf("NAJA", "CROT-H", "ELAPS", "SULPH")),
        "LYC" to RemedyRelationshipSet("LYC", complementary = listOf("CHEL", "GRAPH", "IOD", "PULS"), followsWell = listOf("CALC", "GRAPH", "LACH", "PHOS", "PULS", "SULPH"), antidotes = listOf("ACON", "CAMPH", "CAUST", "CHAM", "GRAPH", "PULS"), compare = listOf("CARB-V", "CHEL", "NUX-V", "SULPH")),
        "MERC" to RemedyRelationshipSet("MERC", complementary = listOf("BAD", "BELL", "HEP"), followsWell = listOf("BELL", "CHIN", "HEP", "LACH", "NIT-AC", "PULS", "SULPH"), antidotes = listOf("AUR", "CARB-V", "CHIN", "HEP", "KALI-I", "NIT-AC", "SULPH"), inimical = listOf("SIL"), compare = listOf("HEP", "KALI-BI", "NIT-AC")),
        "NAT-M" to RemedyRelationshipSet("NAT-M", complementary = listOf("APIS", "IGN", "SEP"), followsWell = listOf("APIS", "BRY", "CALC", "IGN", "PULS", "SEP", "SULPH"), antidotes = listOf("ARS", "CAMPH", "NIT-SP-D", "NUX-V", "PHOS"), compare = listOf("IGN", "PULS", "SEP", "SULPH")),
        "NUX-V" to RemedyRelationshipSet("NUX-V", complementary = listOf("SEP", "SULPH"), followsWell = listOf("BRY", "CALC", "KALI-C", "LYC", "PHOS", "PULS", "SEP", "SULPH"), antidotes = listOf("ACON", "CAMPH", "COFF", "IGN", "PULS"), inimical = listOf("IGN", "ZINC"), compare = listOf("BRY", "IGN", "LYC", "SULPH")),
        "PH-AC" to RemedyRelationshipSet("PH-AC", complementary = listOf("CHIN"), followsWell = listOf("ARS", "BELL", "CALC", "CHIN", "NUX-V", "PULS", "RHUS-T", "SULPH"), antidotes = listOf("CAMPH", "COFF"), compare = listOf("CHIN", "GELS", "IGN", "PHOS")),
        "PHOS" to RemedyRelationshipSet("PHOS", complementary = listOf("ARS", "ALL-C", "CALC", "SANG"), followsWell = listOf("ARS", "BELL", "BRY", "CALC", "CARB-V", "CHIN", "LYC", "NUX-V", "PULS", "SIL", "SULPH"), antidotes = listOf("CAMPH", "COFF", "NUX-V"), inimical = listOf("CAUST"), compare = listOf("ARS", "CALC", "CAUST", "PULS", "TUB")),
        "PSOR" to RemedyRelationshipSet("PSOR", complementary = listOf("SULPH", "TUB"), followsWell = listOf("ALUM", "CALC", "GRAPH", "SEP", "SULPH"), antidotes = listOf("COFF"), inimical = listOf("LACH"), compare = listOf("GRAPH", "PETR", "SULPH", "TUB")),
        "PULS" to RemedyRelationshipSet("PULS", complementary = listOf("KALI-M", "KALI-S", "LYC", "SIL", "SUL-AC"), followsWell = listOf("ARS", "BELL", "BRY", "GRAPH", "KALI-BI", "LYC", "NUX-V", "PHOS", "SEP", "SIL", "SULPH"), antidotes = listOf("CHAM", "COFF", "IGN", "NUX-V"), compare = listOf("CYCL", "IGN", "KALI-S", "SEP")),
        "RHUS-T" to RemedyRelationshipSet("RHUS-T", complementary = listOf("BRY", "CALC", "PHYT"), followsWell = listOf("ARS", "BRY", "CALC", "NUX-V", "PH-AC", "PULS", "SULPH"), antidotes = listOf("BELL", "BRY", "CAMPH", "COFF", "SULPH"), inimical = listOf("APIS"), compare = listOf("ARN", "BRY", "DULC", "RUTA")),
        "SEP" to RemedyRelationshipSet("SEP", complementary = listOf("NAT-M", "NUX-V", "SABAD"), followsWell = listOf("CALC", "LYC", "NAT-M", "PULS", "SIL", "SULPH"), antidotes = listOf("ACON", "ANT-C", "ANT-T", "NIT-SP-D"), inimical = listOf("BRY", "LACH"), compare = listOf("LIL-T", "NAT-M", "PULS", "SULPH")),
        "SIL" to RemedyRelationshipSet("SIL", complementary = listOf("FLUOR-AC", "HEP", "PULS", "SANIC", "THUJ"), followsWell = listOf("CALC", "FLUOR-AC", "GRAPH", "HEP", "LYC", "PULS", "SEP", "SULPH"), antidotes = listOf("CAMPH", "FLUOR-AC", "HEP"), inimical = listOf("MERC"), compare = listOf("CALC", "HEP", "KALI-P", "THUJ")),
        "SULPH" to RemedyRelationshipSet("SULPH", complementary = listOf("ACON", "ALOE", "NUX-V", "PSOR"), followsWell = listOf("ACON", "BELL", "BRY", "CALC", "LYC", "MERC", "NUX-V", "PULS", "RHUS-T", "SEP", "SIL"), antidotes = listOf("ACON", "CAMPH", "CHAM", "CHIN", "MERC", "PULS", "SEP"), compare = listOf("CALC", "GRAPH", "LYC", "PSOR")),
        "THUJ" to RemedyRelationshipSet("THUJ", complementary = listOf("MED", "NAT-S", "SABIN", "SIL"), followsWell = listOf("CALC", "MERC", "NIT-AC", "PULS", "SIL", "SULPH"), antidotes = listOf("CHAM", "MERC", "PULS", "SULPH"), compare = listOf("MED", "NIT-AC", "SABIN", "STAPH")),
        "TUB" to RemedyRelationshipSet("TUB", complementary = listOf("CALC", "CALC-P", "PSOR"), followsWell = listOf("CALC", "HYDR", "KALI-S", "PHOS", "PULS", "SEP", "SIL", "SULPH"), antidotes = listOf("BELL", "SULPH"), compare = listOf("BAC", "CALC-P", "PHOS", "PSOR"))
    )

    // Classical Gibson-Miller & C.M. Boger (Synoptic Key) approximate minimum duration of action (weeks; 0 = acute < 1 week)
    private val durationWeeksMap: Map<String, Int> = mapOf(
        "ACON" to 0, "AGAR" to 3, "AGN" to 1, "ALUM" to 4, "AMBR" to 4, "AM-C" to 4, "AM-M" to 2,
        "ANAC" to 3, "ANG" to 2, "ANT-C" to 5, "ANT-T" to 2, "ARG-M" to 2, "ARN" to 2, "ARS" to 4,
        "ASAF" to 4, "ASAR" to 1, "AUR" to 4, "BAR-C" to 5, "BELL" to 3, "BISM" to 3, "BOR" to 2,
        "BOV" to 4, "BROM" to 2, "BRY" to 2, "CALAD" to 4, "CALC" to 5, "CAMPH" to 1, "CANN-S" to 1,
        "CANTH" to 2, "CAPS" to 2, "CARB-AN" to 4, "CARB-V" to 4, "CAUST" to 5, "CHAM" to 1, "CHEL" to 1,
        "CHIN" to 3, "CHIN-S" to 2, "CIC" to 4, "CINA" to 2, "CLEM" to 4, "COCC" to 2, "COFF" to 0,
        "COLCH" to 3, "COLOC" to 4, "CON" to 3, "CROC" to 1, "CROT-H" to 3, "CUPR" to 3, "CYCL" to 2,
        "DIG" to 3, "DROS" to 2, "DULC" to 4, "EUPHR" to 2, "EUPH" to 4, "FERR" to 5, "FL-AC" to 3,
        "GRAPH" to 5, "GUAI" to 3, "HELL" to 3, "HEP" to 6, "HYOS" to 1, "IGN" to 1, "IOD" to 4,
        "IP" to 0, "KALI-C" to 6, "KALI-N" to 4, "KREOS" to 1, "LACH" to 3, "LAUR" to 0, "LED" to 4,
        "LYC" to 5, "MAG-C" to 5, "MAG-M" to 4, "MANG" to 4, "TEUCR" to 2, "MENY" to 2, "MERC" to 2,
        "MEZ" to 4, "MOSCH" to 0, "MUR-AC" to 3, "NAT-C" to 4, "NAT-M" to 4, "NIT-AC" to 4,
        "NUX-M" to 1, "NUX-V" to 2, "OLND" to 3, "OP" to 0, "PAR" to 0, "PETR" to 5, "PHOS" to 5,
        "PH-AC" to 4, "PLAT" to 4, "PLB" to 3, "PRUN" to 3, "PULS" to 1, "RAN-B" to 3, "RAN-S" to 4,
        "RHEUM" to 0, "RHOD" to 4, "RHUS-T" to 4, "RUTA" to 1, "SABAD" to 3, "SABIN" to 4, "SAMB" to 0,
        "SARS" to 3, "SEC" to 2, "SEL" to 4, "SENEG" to 3, "SEP" to 6, "SIL" to 6, "SPIG" to 2,
        "SPONG" to 3, "SQUIL" to 2, "STANN" to 4, "STAPH" to 3, "STRAM" to 0, "STRONT-C" to 4,
        "SULPH" to 5, "SUL-AC" to 3, "TARAX" to 0, "THUJ" to 3, "VALER" to 1, "VERAT" to 2,
        "VERB" to 1, "VIOL-O" to 1, "VIOL-T" to 1, "ZINC" to 4, "PSOR" to 6, "TUB" to 6
    )

    private fun buildDurationInfo(canonAbbr: String, weeks: Int): RemedyDurationInfo {
        val label = when (weeks) {
            0 -> "Short / Acute (hours–3 days)"
            1 -> "Approx. 1 week (5–10 days)"
            2 -> "Approx. 2 weeks (10–21 days)"
            3 -> "Approx. 3 weeks (21–30 days)"
            4 -> "Approx. 4 weeks (30–40 days)"
            5 -> "Approx. 5 weeks (35–50 days)"
            else -> "Approx. $weeks+ weeks (40–60 days)"
        }
        val cat = when {
            weeks == 0 -> "Acute / Short (<1 wk)"
            weeks <= 3 -> "Moderate (1–3 wks)"
            else -> "Deep Constitutional (4–6+ wks)"
        }
        return RemedyDurationInfo(
            abbreviation = canonAbbr,
            approxWeeks = weeks,
            durationLabel = label,
            actionCategory = cat
        )
    }

    fun getDurationForRemedy(remedyAbbrOrName: String): RemedyDurationInfo? {
        val canon = normalizeAbbr(remedyAbbrOrName)
        if (canon.isBlank()) return null
        val wks = durationWeeksMap[canon] ?: return null
        return buildDurationInfo(canon, wks)
    }

    fun getAllDurationProfiles(): List<Pair<RemedyDurationInfo, RemedyRelationshipSet>> {
        return durationWeeksMap.entries
            .sortedBy { it.key }
            .map { (abbr, wks) ->
                val dur = buildDurationInfo(abbr, wks)
                val rel = (classicalTable[abbr] ?: RemedyRelationshipSet(abbr)).copy(durationInfo = dur)
                dur to rel
            }
    }

    fun checkRepetitionTimingCaution(remedyAbbrOrName: String, lastDateStr: String?): String? {
        val dur = getDurationForRemedy(remedyAbbrOrName) ?: return null
        if (dur.approxWeeks < 4 || lastDateStr.isNullOrBlank()) return null
        return try {
            val fmt = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
            val last = fmt.parse(lastDateStr.trim()) ?: return null
            val daysElapsed = ((System.currentTimeMillis() - last.time) / 86_400_000L).toInt()
            val expectedDays = dur.approxWeeks * 7
            if (daysElapsed in 0 until expectedDays) {
                "${dur.abbreviation} has a classical duration of ${dur.durationLabel} (only $daysElapsed day(s) elapsed since $lastDateStr). Avoid premature repetition while improvement continues."
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeAbbr(raw: String): String {
        val cleaned = raw.trim()
            .replace(".", "")
            .replace("*", "")
            .lowercase()
        if (cleaned.isBlank()) return ""
        return aliasMap[cleaned] ?: cleaned.uppercase()
    }

    fun getStaticRelationships(remedyAbbr: String): RemedyRelationshipSet {
        val canon = normalizeAbbr(remedyAbbr)
        if (canon.isBlank()) return RemedyRelationshipSet("")
        return classicalTable[canon] ?: RemedyRelationshipSet(canon)
    }

    suspend fun getRelationshipsForRemedy(
        remedyAbbr: String,
        materiaMedicaRepository: MateriaMedicaRepository?
    ): RemedyRelationshipSet = withContext(Dispatchers.IO) {
        val canon = normalizeAbbr(remedyAbbr)
        if (canon.isBlank()) return@withContext RemedyRelationshipSet("")

        val staticSet = getStaticRelationships(canon)
        val mmSections = if (materiaMedicaRepository != null) {
            try {
                materiaMedicaRepository.getSectionsForRemedySync(remedyAbbr)
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val parsed = parseBoerickeRelationships(mmSections)
        val mergedComp = (staticSet.complementary + parsed.complementary).map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedFollows = (staticSet.followsWell + parsed.followsWell).map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedAntidotes = (staticSet.antidotes + parsed.antidotes).map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedInimical = (staticSet.inimical + parsed.inimical).map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedCompare = (staticSet.compare + parsed.compare).map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()

        RemedyRelationshipSet(
            remedyAbbreviation = canon,
            complementary = mergedComp.take(8),
            followsWell = mergedFollows.take(10),
            antidotes = mergedAntidotes.take(8),
            inimical = mergedInimical.take(6),
            compare = mergedCompare.take(8),
            durationInfo = getDurationForRemedy(canon),
            sourceLabel = if (parsed.isEmpty) "Classical & Boger" else "Boericke, Clarke & Classical"
        )
    }

    fun checkInimicalConflict(remedyA: String, remedyB: String): Pair<Boolean, String?> {
        val a = normalizeAbbr(remedyA)
        val b = normalizeAbbr(remedyB)
        if (a.isBlank() || b.isBlank() || a == b) return Pair(false, null)

        val relA = getStaticRelationships(a)
        val relB = getStaticRelationships(b)
        val aInimicalToB = relA.inimical.any { normalizeAbbr(it) == b }
        val bInimicalToA = relB.inimical.any { normalizeAbbr(it) == a }

        return if (aInimicalToB || bInimicalToA) {
            Pair(true, "$a and $b are classically inimical (incompatible in sequence without an intercurrent).")
        } else {
            Pair(false, null)
        }
    }

    fun parseBoerickeRelationships(sections: List<MateriaMedicaEntity>): RemedyRelationshipSet {
        val relTexts = sections.filter {
            it.section.equals("Relationship", ignoreCase = true) ||
                it.section.equals("Relations", ignoreCase = true) ||
                it.section.equals("Antidotes", ignoreCase = true)
        }
        if (relTexts.isEmpty()) return RemedyRelationshipSet("")

        val complementary = mutableListOf<String>()
        val followsWell = mutableListOf<String>()
        val antidotes = mutableListOf<String>()
        val inimical = mutableListOf<String>()
        val compare = mutableListOf<String>()

        fun extractTokens(segment: String): List<String> {
            return segment
                .replace("\\([^)]*\\)".toRegex(), " ")
                .replace("*", "")
                .split(';', ',', '.')
                .map { it.trim() }
                .filter { it.length in 2..22 && !it.contains("when ", ignoreCase = true) && !it.contains("after ", ignoreCase = true) }
                .mapNotNull { token ->
                    val firstTwo = token.split(" ").take(2).joinToString(" ").trim()
                    val firstOne = token.split(" ").firstOrNull()?.trim().orEmpty()
                    val cand = aliasMap[firstTwo.lowercase()] ?: aliasMap[firstOne.lowercase()]
                    cand ?: firstOne.takeIf { it.length in 3..12 && it.first().isUpperCase() }?.uppercase()
                }
        }

        for (sec in relTexts) {
            if (sec.section.equals("Antidotes", ignoreCase = true)) {
                antidotes.addAll(extractTokens(sec.symptomText))
                continue
            }
            val lines = sec.symptomText.split('\n')
            for (line in lines) {
                val lower = line.lowercase()
                val afterColon = line.substringAfter(':', line.substringAfter(';', "")).trim()
                when {
                    lower.contains("complementary") -> complementary.addAll(extractTokens(afterColon))
                    lower.contains("inimical") || lower.contains("incompatible") -> inimical.addAll(extractTokens(afterColon))
                    lower.contains("antidote") -> antidotes.addAll(extractTokens(afterColon))
                    lower.contains("follows well") -> followsWell.addAll(extractTokens(afterColon))
                    lower.contains("compare") -> compare.addAll(extractTokens(afterColon))
                }
            }
        }

        return RemedyRelationshipSet(
            remedyAbbreviation = sections.firstOrNull()?.remedyAbbreviation.orEmpty().uppercase(),
            complementary = complementary.distinct(),
            followsWell = followsWell.distinct(),
            antidotes = antidotes.distinct(),
            inimical = inimical.distinct(),
            compare = compare.distinct()
        )
    }

    // Classical Thermal, Thirst & Laterality Reference Sets for Quick Results Filtering
    val chillyRemedies = setOf(
        "ACON", "AGAR", "ALUM", "AM-C", "ARS", "ASAR", "AUR", "BAR-C", "BELL", "BORX", "BOV", "CALC",
        "CALC-P", "CAMPH", "CAPS", "CARB-AN", "CARB-V", "CAUST", "CHAM", "CHIN", "CIC", "CINA", "COCC",
        "CON", "CYCL", "DULC", "FERR", "GRAPH", "HEL", "HELL", "HEP", "HYOS", "IGN", "KALI-AR", "KALI-BI",
        "KALI-C", "KALI-P", "MAG-C", "MAG-M", "MAG-P", "MERC", "MEZ", "MOSCH", "MUR-AC", "NAT-AR", "NAT-C",
        "NIT-AC", "NUX-M", "NUX-V", "PETR", "PHOS", "PLB", "POD", "PSOR", "PYROG", "RAN-B", "RHEUM",
        "RHOD", "RHUS-T", "RUMX", "RUTA", "SABAD", "SARS", "SEP", "SIL", "SPIG", "STAPH", "STRAM", "STRONT-C",
        "THER", "THUJ", "VERAT", "ZINC"
    )

    val hotRemedies = setOf(
        "AESC", "ALL-C", "ALOE", "AMBR", "APIS", "ARG-M", "ARG-N", "ARN", "AUR", "BRY", "CACT", "CALC-S",
        "CHAM", "CROC", "FL-AC", "GLON", "HAM", "IOD", "KALI-I", "KALI-S", "LACH", "LED", "LIL-T", "LYC",
        "MED", "MERC", "NAT-M", "NAT-S", "OP", "PH-AC", "PLAT", "PULS", "SABIN", "SEC", "SPONG", "SULPH",
        "TUB", "UST", "VERAT-V"
    )

    val thirstyRemedies = setOf(
        "ACON", "ARS", "BELL", "BRY", "CHAM", "CHIN", "CROC", "EUP-PER", "HELL", "HYOS", "MERC",
        "NAT-M", "PHOS", "RHUS-T", "SEC", "STRAM", "SULPH", "VERAT"
    )

    val thirstlessRemedies = setOf(
        "APIS", "ANT-T", "BRY", "CHIN-S", "GELS", "HELL", "IP", "MENY", "NUX-M", "PH-AC",
        "PULS", "SABAD", "SEP"
    )

    val leftSidedRemedies = setOf(
        "ASAF", "BROM", "CALC-F", "CAPS", "CIMIC", "CLEM", "COLOC", "CROC", "EUP-PUR", "GRAPH",
        "KALI-BI", "LACH", "LIL-T", "MEZ", "NAJA", "PHOS", "RHUS-T", "SEP", "SPIG", "STANN",
        "SULPH", "THER", "THUJ"
    )

    val rightSidedRemedies = setOf(
        "APIS", "ARS", "AUR", "BELL", "BRY", "CALC", "CARB-AN", "CAUST", "CHEL", "COLCH",
        "CON", "CROT-H", "GRAPH", "HEP", "KALI-C", "LYC", "MAG-P", "MERC", "NUX-V", "PALL",
        "PHYT", "PODO", "PULS", "RHUS-T", "SANG", "SARS", "SIL", "TUB"
    )

    fun matchesPolarityFilter(remedyAbbr: String, filterKey: String): Boolean {
        val canon = normalizeAbbr(remedyAbbr)
        if (canon.isBlank()) return false
        return when (filterKey.uppercase()) {
            "CHILLY" -> canon in chillyRemedies
            "HOT" -> canon in hotRemedies
            "THIRSTY" -> canon in thirstyRemedies
            "THIRSTLESS" -> canon in thirstlessRemedies
            "LEFT" -> canon in leftSidedRemedies
            "RIGHT" -> canon in rightSidedRemedies
            else -> true
        }
    }
}
