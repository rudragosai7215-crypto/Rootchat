package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RemedyRelationshipSet(
    val remedyAbbreviation: String,
    val complementary: List<String> = emptyList(),
    val followsWell: List<String> = emptyList(),
    val antidotes: List<String> = emptyList(),
    val inimical: List<String> = emptyList(),
    val compare: List<String> = emptyList(),
    val sourceLabel: String = "Classical & Boericke"
) {
    val isEmpty: Boolean
        get() = complementary.isEmpty() && followsWell.isEmpty() && antidotes.isEmpty() && inimical.isEmpty() && compare.isEmpty()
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
            sourceLabel = if (parsed.isEmpty) "Classical Table" else "Boericke & Classical"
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
        val relTexts = sections
            .filter { it.section.equals("Relationship", ignoreCase = true) || it.section.equals("Antidotes", ignoreCase = true) }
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
}
