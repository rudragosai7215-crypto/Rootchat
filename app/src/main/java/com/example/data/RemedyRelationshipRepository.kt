package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ResolvedRemedyInput(
    val canonicalAbbr: String,
    val potency: String,
    val isSacLac: Boolean,
    val isLmScale: Boolean
)

data class CrossCaseRemedyLink(
    val caseId: String,
    val dateStr: String,
    val caseType: String,
    val remedyAbbr: String,
    val potency: String
)

data class RemedyDurationInfo(
    val abbreviation: String,
    val approxWeeks: Int, // 0 = Acute / Short-acting (< 7 days)
    val durationLabel: String,
    val actionCategory: String // "Acute / Short (<1 wk)", "Moderate (1-3 wks)", "Deep Constitutional (4-6+ wks)"
)

data class RemedyBookRelations(
    val bookSource: String,
    val complementary: List<String> = emptyList(),
    val followsWell: List<String> = emptyList(),
    val antidotes: List<String> = emptyList(),
    val inimical: List<String> = emptyList(),
    val compare: List<String> = emptyList()
) {
    val isEmpty: Boolean
        get() = complementary.isEmpty() && followsWell.isEmpty() && antidotes.isEmpty() && inimical.isEmpty() && compare.isEmpty()
}

data class RemedyRelationshipSet(
    val remedyAbbreviation: String,
    val complementary: List<String> = emptyList(),
    val followsWell: List<String> = emptyList(),
    val antidotes: List<String> = emptyList(),
    val inimical: List<String> = emptyList(),
    val compare: List<String> = emptyList(),
    val durationInfo: RemedyDurationInfo? = null,
    val sourceLabel: String = "",
    val bySource: List<RemedyBookRelations> = emptyList()
) {
    val isEmpty: Boolean
        get() = complementary.isEmpty() && followsWell.isEmpty() && antidotes.isEmpty() && inimical.isEmpty() && compare.isEmpty() && durationInfo == null
}

/**
 * Provides clinical Remedy Relationships (Complementary, Follows Well, Antidotes, Inimical, Compare)
 * by extracting verified relationships across all Materia Medica books (Boericke, Allen's Keynotes,
 * Clarke's Dictionary, Boger's Synoptic Key, Kent Lectures when stated) with exact source attribution,
 * merged with classical Gibson-Miller / Kent polycrest relationship tables.
 */
object RemedyRelationshipRepository {

    private val aliasMap = mapOf(
        "aconite" to "ACON", "acon" to "ACON", "aco" to "ACON", "ac" to "ACON",
        "aconitum" to "ACON", "aconitinum" to "ACON",
        "acet ac" to "ACET-AC", "acetic ac" to "ACET-AC", "acetic acid" to "ACET-AC",
        "act" to "CIMIC", "act r" to "CIMIC", "actaea" to "CIMIC", "actaea rac" to "CIMIC", "cimic" to "CIMIC", "cimicif" to "CIMIC",
        "actaea spic" to "ACT-SP", "act sp" to "ACT-SP",
        "agaric" to "AGAR", "agar" to "AGAR",
        "ail" to "AIL", "ailanthus" to "AIL",
        "allium c" to "ALL-C", "allium cepa" to "ALL-C", "cepa" to "ALL-C",
        "allium s" to "ALL-S", "allium sat" to "ALL-S", "all s" to "ALL-S",
        "alm" to "ALUM", "alumina" to "ALUM", "alum" to "ALUM",
        "alo" to "ALOE", "aloe" to "ALOE",
        "am c" to "AM-C", "am-c" to "AM-C", "amm c" to "AM-C", "ammon carb" to "AM-C",
        "amyl" to "AMYL-NS", "amyl nit" to "AMYL-NS",
        "anacard" to "ANAC", "anac" to "ANAC",
        "ant c" to "ANT-C", "ant-c" to "ANT-C",
        "ant t" to "ANT-T", "ant-t" to "ANT-T", "tart em" to "ANT-T",
        "ap" to "APIS", "apis" to "APIS",
        "arg n" to "ARG-N", "arg nit" to "ARG-N", "arg-n" to "ARG-N",
        "arnica" to "ARN", "arn" to "ARN", "arnic" to "ARN",
        "ars" to "ARS", "arsenic" to "ARS", "arsenicum" to "ARS", "arsen" to "ARS", "ars alb" to "ARS",
        "ars iod" to "ARS-I", "ars jod" to "ARS-I",
        "arum t" to "ARUM-T", "arum" to "ARUM-T",
        "aur" to "AUR",
        "bap" to "BAPT", "bapt" to "BAPT",
        "bar c" to "BAR-C", "bar-c" to "BAR-C",
        "bell" to "BELL", "bellad" to "BELL", "belladonna" to "BELL",
        "berb" to "BERB",
        "bry" to "BRY", "bryon" to "BRY", "bryonia" to "BRY",
        "cact" to "CACT", "cactus" to "CACT",
        "cal" to "CALC", "calc" to "CALC", "calc-c" to "CALC", "calc c" to "CALC", "calcarea" to "CALC",
        "calc-p" to "CALC-P", "calc ph" to "CALC-P", "calc phos" to "CALC-P", "calc p" to "CALC-P",
        "calad" to "CALAD",
        "calend" to "CALEND",
        "camph" to "CAMPH", "camphor" to "CAMPH",
        "can ind" to "CANN-I", "cann i" to "CANN-I", "cannab i" to "CANN-I",
        "canth" to "CANTH",
        "carb an" to "CARB-AN", "carb-an" to "CARB-AN",
        "carb v" to "CARB-V", "carb-v" to "CARB-V", "carbo-v" to "CARB-V", "carbo v" to "CARB-V", "carbo veg" to "CARB-V",
        "caul" to "CAUL", "cauloph" to "CAUL",
        "caust" to "CAUST", "caustic" to "CAUST", "causticum" to "CAUST",
        "cham" to "CHAM", "chamom" to "CHAM", "chamomilla" to "CHAM",
        "chel" to "CHEL", "chelid" to "CHEL", "chelidon" to "CHEL",
        "chi" to "CHIN", "chin" to "CHIN", "china" to "CHIN", "cinchona" to "CHIN",
        "chi sul" to "CHIN-S", "chin sul" to "CHIN-S", "chinin" to "CHIN-S",
        "cic" to "CIC",
        "cin" to "CINA", "cina" to "CINA",
        "coccul" to "COCC", "cocc" to "COCC",
        "cof" to "COFF", "coff" to "COFF", "coffea" to "COFF",
        "colch" to "COLCH",
        "coll" to "COLL", "collin" to "COLL",
        "colo" to "COLOC", "coloc" to "COLOC", "colocy" to "COLOC",
        "con" to "CON",
        "crotal" to "CROT-H", "crotalus" to "CROT-H",
        "cup" to "CUPR", "cupr" to "CUPR",
        "curare" to "CUR",
        "cyclam" to "CYCL", "cycl" to "CYCL",
        "dig" to "DIG", "digit" to "DIG", "digitalis" to "DIG",
        "dulc" to "DULC",
        "echinac" to "ECHI", "echinacea" to "ECHI",
        "fer" to "FERR", "ferr" to "FERR", "ferrum" to "FERR",
        "ferr phos" to "FERR-P",
        "fl ac" to "FL-AC", "fluor ac" to "FL-AC",
        "formic acid" to "FORM-AC",
        "gel" to "GELS", "gels" to "GELS",
        "glo" to "GLON", "glon" to "GLON",
        "graph" to "GRAPH",
        "grind" to "GRIND", "grindelia" to "GRIND",
        "hamam" to "HAM", "ham" to "HAM",
        "helon" to "HELON",
        "hep" to "HEP", "hepar" to "HEP",
        "hippozoen" to "HIPPOZ",
        "hydrast" to "HYDR", "hydr" to "HYDR",
        "hyo" to "HYOS", "hyos" to "HYOS", "hyoscy" to "HYOS",
        "ign" to "IGN", "ignat" to "IGN", "ignatia" to "IGN",
        "iod" to "IOD",
        "ip" to "IP", "ipec" to "IP", "ipecac" to "IP",
        "k bi" to "KALI-BI", "kali-bi" to "KALI-BI", "kali bi" to "KALI-BI", "kali bich" to "KALI-BI",
        "k ca" to "KALI-C", "kali-c" to "KALI-C", "kali c" to "KALI-C", "kali carb" to "KALI-C",
        "kali-i" to "KALI-I", "kali i" to "KALI-I", "kali hyd" to "KALI-I",
        "kali-m" to "KALI-M", "kali m" to "KALI-M", "kali mur" to "KALI-M",
        "kali nit" to "KALI-N", "kali n" to "KALI-N",
        "kali-p" to "KALI-P", "kali p" to "KALI-P",
        "kali-s" to "KALI-S", "kali s" to "KALI-S", "kali sulph" to "KALI-S",
        "kalm" to "KALM", "kalmia" to "KALM",
        "kre" to "KREOS", "kreos" to "KREOS", "kreosot" to "KREOS",
        "lach" to "LACH", "laches" to "LACH", "lachesis" to "LACH",
        "lathyr" to "LATH",
        "lil" to "LIL-T", "lil t" to "LIL-T",
        "lyc" to "LYC", "lycop" to "LYC", "lycopod" to "LYC", "lycopodium" to "LYC",
        "mag-c" to "MAG-C", "mag c" to "MAG-C", "mag carb" to "MAG-C",
        "mag-p" to "MAG-P", "mag p" to "MAG-P",
        "med" to "MED", "medor" to "MED",
        "mer" to "MERC", "merc" to "MERC", "mercur" to "MERC", "mercurius" to "MERC",
        "merc cor" to "MERC-C", "merc-c" to "MERC-C",
        "mezer" to "MEZ", "mez" to "MEZ",
        "mosch" to "MOSCH", "moschus" to "MOSCH",
        "mur ac" to "MUR-AC", "mur-ac" to "MUR-AC",
        "nat c" to "NAT-C", "nat-c" to "NAT-C",
        "nat m" to "NAT-M", "nat-m" to "NAT-M", "nat mur" to "NAT-M",
        "nat s" to "NAT-S", "nat-s" to "NAT-S", "nat sulph" to "NAT-S",
        "nit-ac" to "NIT-AC", "nit ac" to "NIT-AC", "nitric acid" to "NIT-AC",
        "nux" to "NUX-V", "nux-v" to "NUX-V", "nux v" to "NUX-V", "nux vom" to "NUX-V", "nux vomica" to "NUX-V",
        "olean" to "OLND", "olnd" to "OLND",
        "op" to "OP", "opium" to "OP",
        "paeon" to "PAEON",
        "paris" to "PAR", "par" to "PAR",
        "petr" to "PETR", "petrol" to "PETR",
        "ph-ac" to "PH-AC", "ph ac" to "PH-AC", "phos ac" to "PH-AC",
        "pho" to "PHOS", "phos" to "PHOS", "phosph" to "PHOS", "phosphor" to "PHOS", "phosphorus" to "PHOS",
        "pic ac" to "PIC-AC",
        "piper meth" to "PIP-M",
        "plat" to "PLAT", "platina" to "PLAT",
        "pod" to "PODO", "podoph" to "PODO", "podo" to "PODO",
        "pso" to "PSOR", "psor" to "PSOR", "psorin" to "PSOR", "psorinum" to "PSOR",
        "pul" to "PULS", "puls" to "PULS", "pulsat" to "PULS", "pulsatilla" to "PULS",
        "pyr" to "PYROG", "pyrog" to "PYROG", "pyrogen" to "PYROG",
        "ranun" to "RAN-B", "ranunculus" to "RAN-B",
        "rhus" to "RHUS-T", "rhus-t" to "RHUS-T", "rhus t" to "RHUS-T", "rhus tox" to "RHUS-T",
        "ruta" to "RUTA",
        "sabad" to "SABAD", "sabadilla" to "SABAD",
        "sabi" to "SABIN", "sabin" to "SABIN", "sabina" to "SABIN",
        "sang" to "SANG", "sanguin" to "SANG",
        "sanic" to "SANIC",
        "sars" to "SARS",
        "sec" to "SEC", "secale" to "SEC",
        "sel" to "SEL", "selen" to "SEL",
        "sep" to "SEP", "sepia" to "SEP",
        "sil" to "SIL", "silica" to "SIL", "silic" to "SIL", "silicea" to "SIL",
        "spi" to "SPIG", "spig" to "SPIG",
        "spo" to "SPONG", "spong" to "SPONG",
        "stan" to "STANN", "stann" to "STANN",
        "staph" to "STAPH",
        "stic" to "STICT", "stict" to "STICT",
        "stram" to "STRAM", "stramoni" to "STRAM", "stramonium" to "STRAM",
        "strychn" to "STRY", "strych" to "STRY",
        "sul" to "SULPH", "sulph" to "SULPH", "sulphur" to "SULPH", "sulf" to "SULPH",
        "sul ac" to "SUL-AC", "sul-ac" to "SUL-AC", "sulph ac" to "SUL-AC",
        "syph" to "SYPH",
        "tabac" to "TAB", "tab" to "TAB",
        "tereb" to "TER", "ter" to "TER",
        "thu" to "THUJ", "thuj" to "THUJ", "thuja" to "THUJ",
        "tub" to "TUB", "tuberc" to "TUB",
        "val" to "VALER", "valer" to "VALER",
        "ver" to "VERAT", "ver a" to "VERAT", "ver-a" to "VERAT", "verat" to "VERAT",
        "viol" to "VIOL-O",
        "wyethia" to "WYE", "wye" to "WYE",
        "zinc" to "ZINC", "zincum" to "ZINC"
    )

    private val nonRemedyNoiseWords = setOf(
        "TO", "THE", "AND", "OR", "OF", "IN", "ON", "AT", "BY", "FOR", "FROM", "WITH", "WITHOUT",
        "AS", "IS", "ARE", "WAS", "WERE", "BE", "IT", "ITS", "THIS", "THAT", "THESE", "THOSE",
        "ALL", "ANY", "SOME", "MANY", "MOST", "MORE", "LESS", "ONLY", "OFTEN", "AFTER", "BEFORE",
        "WHEN", "WHILE", "WHERE", "IF", "BUT", "NOT", "NO", "WELL", "ALSO", "WELLS", "BEST",
        "ACUTE", "CHRONIC", "CASES", "CASE", "FEVER", "PAIN", "PAINS", "HEAD", "HEADACHE",
        "PILES", "DROPSY", "COUGH", "DIARRHOEA", "DIARRHEA", "CONSTIPATION", "ULCER", "ULCERS",
        "SKIN", "HEART", "LUNGS", "STOMACH", "ABDOMEN", "SLEEP", "MIND", "FEARS", "EFFECTS",
        "SYMPTOMS", "CONDITIONS", "COMPLAINTS", "AFFECTIONS", "DISEASES", "PATIENTS", "PATIENT",
        "OTHER", "OTHERS", "SIMILAR", "COMPARE", "COMPLEMENTARY", "FOLLOWS", "FOLLOWED", "ANTIDOTE",
        "ANTIDOTES", "ANTIDOTED", "INIMICAL", "INCOMPATIBLE", "RELATED", "RELATIONS", "RELATIONSHIP",
        "COMPATIBLE", "AGGRAVATES", "AGGRAVATION", "AMELIORATION", "CURED", "CURES", "USEFUL",
        "FAILS", "FAILED", "IMPROVED", "ABUSE", "METALS", "GENERALLY", "ANESTHETIC",
        "ANAESTHETIC", "VAPORS", "FUMES", "GAS", "CHARCOAL", "ACIDS", "PORK", "MILK", "COFFEE",
        "TEA", "WINE", "ALCOHOL", "CHILBLAINS", "CHOREA", "PLEURISY", "FURUNCLE", "BOILS", "TEETH", "GUMS",
        "CONIFERS", "COMPOSITAE", "NOSODES", "CANCER", "VACCINATION", "WHOOPING", "RHEUMATISM",
        "TRAUMATISM", "SLEEPLESSNESS", "HAEMORRHAGE", "HEMORRHAGE", "HAEMORRHOIDS", "HEMORRHOIDS",
        "PARTICULARLY", "ESPECIALLY", "FREQUENTLY", "CONSIDERED", "OFTENTIMES", "BESIDES",
        "LIKE", "SIMILARLY", "ACTING", "FOLLOWING", "PRECEDING", "BETWEEN", "AGAINST", "DURING",
        "VARIOUS", "CHLOROSIS", "NEURALGIA", "DYSPNOEA", "CATARRH", "ECZEMA", "ASTHMA", "GOUT",
        "DIABETES", "ALBUMINURIA", "HAY", "FEVER", "INTOXICATION", "EFFECT", "GROUP", "PLACES"
    )

    @Volatile
    private var dbAbbrSet: Set<String> = emptySet()

    @Volatile
    private var dbFullNameMap: Map<String, String> = emptyMap()

    @Volatile
    private var dbFirstWordMap: Map<String, String> = emptyMap()

    @Volatile
    private var dbWordPairs: List<Pair<String, String>> = emptyList()

    private suspend fun ensureDbRemediesLoaded(materiaMedicaRepository: MateriaMedicaRepository?) {
        if (dbAbbrSet.isNotEmpty() || materiaMedicaRepository == null) return
        val all = try {
            materiaMedicaRepository.getAllRemedyNamesSync()
        } catch (_: Exception) {
            emptyList()
        }
        if (all.isEmpty()) return

        val abbrs = HashSet<String>(all.size)
        val fullMap = HashMap<String, String>(all.size * 2)
        val firstCounts = HashMap<String, MutableList<String>>()
        val prefixes = ArrayList<Pair<String, String>>(all.size)

        for (r in all) {
            val ab = r.abbreviation.trim().uppercase()
            if (ab.isBlank()) continue
            abbrs.add(ab)
            val fn = r.fullName.trim().lowercase().replace(".", "")
            if (fn.isNotBlank()) {
                fullMap[fn] = ab
                val words = fn.split(Regex("\\s+")).filter { it.isNotBlank() }
                if (words.isNotEmpty()) {
                    val w0 = words[0]
                    if (w0.length >= 4) {
                        firstCounts.getOrPut(w0) { mutableListOf() }.add(ab)
                        prefixes.add(w0 to ab)
                    }
                    if (words.size >= 2) {
                        fullMap["${words[0]} ${words[1]}"] = ab
                    }
                }
            }
        }
        val firstUnique = HashMap<String, String>()
        for ((w, list) in firstCounts) {
            if (list.size == 1) {
                firstUnique[w] = list[0]
            } else {
                // Prefer shortest canonical polychrest abbr when multiple salts share first word
                firstUnique[w] = list.minByOrNull { it.length } ?: list[0]
            }
        }
        dbAbbrSet = abbrs
        dbFullNameMap = fullMap
        dbFirstWordMap = firstUnique
        dbWordPairs = prefixes.sortedBy { it.first.length }
    }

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
        "TUB" to RemedyRelationshipSet("TUB", complementary = listOf("CALC", "CALC-P", "PSOR"), followsWell = listOf("CALC", "HYDR", "KALI-S", "PHOS", "PULS", "SEP", "SIL", "SULPH"), antidotes = listOf("BELL", "SULPH"), compare = listOf("BAC", "CALC-P", "PHOS", "PSOR")),
        "ACET-AC" to RemedyRelationshipSet("ACET-AC", followsWell = listOf("CHIN", "DIG"), antidotes = listOf("ACON", "NAT-M", "SEP"), inimical = listOf("LACH"), compare = listOf("APIS", "ARS", "PH-AC")),
        "AM-C" to RemedyRelationshipSet("AM-C", complementary = listOf("ARN"), followsWell = listOf("ARS", "BRY", "PHOS", "RHUS-T"), antidotes = listOf("ARN", "CAMPH", "HEP"), inimical = listOf("LACH"), compare = listOf("ANT-T", "CARB-V", "LACH")),
        "COFF" to RemedyRelationshipSet("COFF", complementary = listOf("ACON"), followsWell = listOf("ACON", "CHAM", "NUX-V"), antidotes = listOf("CHAM", "IGN", "NUX-V", "PULS"), inimical = listOf("CANTH", "CAUST", "IGN"), compare = listOf("ACON", "CHAM", "IGN")),
        "ZINC" to RemedyRelationshipSet("ZINC", followsWell = listOf("IGN", "PULS", "SEP"), antidotes = listOf("CAMPH", "HEP", "IGN"), inimical = listOf("CHAM", "NUX-V"), compare = listOf("AGAR", "IGN", "LACH", "PLB")),
        "SABIN" to RemedyRelationshipSet("SABIN", complementary = listOf("THUJ"), followsWell = listOf("THUJ", "CAUL", "PULS"), antidotes = listOf("PULS", "CAMPH"), compare = listOf("SEC", "CROC", "MILL", "TRILL", "CALC"))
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

    fun parseDaysElapsed(lastDateStr: String?): Int? {
        if (lastDateStr.isNullOrBlank()) return null
        val trimmed = lastDateStr.trim()
        val parsedDate = listOf("dd/MM/yyyy", "dd-MM-yyyy", "dd MMM yyyy", "yyyy-MM-dd")
            .firstNotNullOfOrNull { pattern ->
                try {
                    java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).apply {
                        isLenient = false
                    }.parse(trimmed)
                } catch (_: Exception) {
                    null
                }
            } ?: return null
        val days = ((System.currentTimeMillis() - parsedDate.time) / 86_400_000L).toInt()
        return if (days >= 0) days else null
    }

    fun resolveInputRemedyAndPotency(rawRemedy: String, rawPotency: String = ""): ResolvedRemedyInput {
        val trimmed = rawRemedy.trim()
        val upper = trimmed.uppercase()
        val potRegex = Regex("""\b(10M|50M|CM|200C?|30C?|12C|6C|1M|LM\s*\d+|0/\d+|6X|12X|Q|SL)\b""")
        val potMatch = potRegex.find(upper)
        val finalPotency = rawPotency.trim().ifBlank { potMatch?.value?.trim().orEmpty() }
        val withoutPot = upper.replace(potRegex, " ").replace(Regex("\\s+"), " ").trim()
        val compact = withoutPot.replace(Regex("[^A-Z]"), "")
        val isSacLac = compact in setOf("SACLAC", "SACCHARUMLACTIS", "SL", "PLACEBO", "RUBRUM", "PHYTON") ||
            withoutPot == "SAC-L"
        val isLmScale = Regex("""(?i)\b(LM\s*\d*|0/\d+)\b""").containsMatchIn(finalPotency) ||
            Regex("""(?i)\b(LM\s*\d*|0/\d+)\b""").containsMatchIn(upper)
        if (isSacLac) {
            return ResolvedRemedyInput("SAC LAC", finalPotency.ifBlank { "SL" }, isSacLac = true, isLmScale = false)
        }
        val cleanKey = withoutPot.replace(".", "").lowercase()
        val canon = aliasMap[cleanKey]
            ?: dbFullNameMap[cleanKey]
            ?: dbFirstWordMap[cleanKey]
            ?: normalizeAbbr(withoutPot)
        return ResolvedRemedyInput(canon, finalPotency, isSacLac = false, isLmScale = isLmScale)
    }

    fun nextStepUpPotency(currentPotency: String): String {
        val p = currentPotency.trim().uppercase()
        return when {
            p.startsWith("LM") -> {
                val n = p.removePrefix("LM").trim().toIntOrNull() ?: 1
                "LM ${n + 1}"
            }
            p.startsWith("0/") -> {
                val n = p.removePrefix("0/").trim().toIntOrNull() ?: 1
                "0/${n + 1}"
            }
            p == "6C" || p == "12C" || p == "6" || p == "12" -> "30C"
            p == "30C" || p == "30" -> "200C"
            p == "200C" || p == "200" -> "1M"
            p == "1M" -> "10M"
            else -> "200C"
        }
    }

    fun suggestIntercurrentForMiasm(miasmText: String, prevCanon: String): String {
        val m = miasmText.lowercase()
        return when {
            m.contains("syc") -> if (prevCanon == "THUJ") "Medorrhinum" else "Thuja / Medorrhinum"
            m.contains("syph") -> "Syphilinum"
            m.contains("tub") -> "Tuberculinum"
            else -> if (prevCanon == "SULPH") "Psorinum" else "Psorinum / Sulphur"
        }
    }

    fun checkRepetitionTimingCaution(
        remedyAbbrOrName: String,
        lastDateStr: String?,
        potency: String = "",
        isAcute: Boolean = false
    ): String? {
        if (isAcute) return null
        val resolved = resolveInputRemedyAndPotency(remedyAbbrOrName, potency)
        if (resolved.isSacLac || resolved.isLmScale || resolved.canonicalAbbr.isBlank()) return null
        val dur = getDurationForRemedy(resolved.canonicalAbbr) ?: return null
        if (dur.approxWeeks < 4 || lastDateStr.isNullOrBlank()) return null
        val daysElapsed = parseDaysElapsed(lastDateStr) ?: return null
        val expectedDays = dur.approxWeeks * 7
        return if (daysElapsed in 0 until expectedDays) {
            "${dur.abbreviation} has a classical duration of ${dur.durationLabel} (only $daysElapsed day(s) elapsed since $lastDateStr). Avoid premature repetition while improvement continues."
        } else {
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
        return classicalTable[canon]?.copy(
            sourceLabel = "Classical Table (Gibson-Miller / Kent)"
        ) ?: RemedyRelationshipSet(canon, sourceLabel = "")
    }

    suspend fun getRelationshipsForRemedy(
        remedyAbbr: String,
        materiaMedicaRepository: MateriaMedicaRepository?
    ): RemedyRelationshipSet = withContext(Dispatchers.IO) {
        ensureDbRemediesLoaded(materiaMedicaRepository)
        val canon = normalizeAbbr(remedyAbbr)
        if (canon.isBlank()) return@withContext RemedyRelationshipSet("")

        val staticSet = classicalTable[canon]
        val mmSections = if (materiaMedicaRepository != null) {
            try {
                materiaMedicaRepository.getSectionsForRemedySync(remedyAbbr)
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val perBookList = mutableListOf<RemedyBookRelations>()
        val boerickeRel = parseBoerickeSections(canon, mmSections.filter { it.bookSource.equals("Boericke", ignoreCase = true) })
        if (!boerickeRel.isEmpty) perBookList.add(boerickeRel)

        val allenRel = parseAllenSections(canon, mmSections.filter { it.bookSource.equals("Allen", ignoreCase = true) })
        if (!allenRel.isEmpty) perBookList.add(allenRel)

        val clarkeRel = parseClarkeSections(canon, mmSections.filter { it.bookSource.equals("Clarke", ignoreCase = true) })
        if (!clarkeRel.isEmpty) perBookList.add(clarkeRel)

        val bogerRel = parseBogerSections(canon, mmSections.filter { it.bookSource.equals("Boger", ignoreCase = true) })
        if (!bogerRel.isEmpty) perBookList.add(bogerRel)

        val kentRel = parseKentSections(canon, mmSections.filter { it.bookSource.equals("Kent", ignoreCase = true) })
        if (!kentRel.isEmpty) perBookList.add(kentRel)

        if (staticSet != null) {
            perBookList.add(
                RemedyBookRelations(
                    bookSource = "Classical",
                    complementary = staticSet.complementary,
                    followsWell = staticSet.followsWell,
                    antidotes = staticSet.antidotes,
                    inimical = staticSet.inimical,
                    compare = staticSet.compare
                )
            )
        }

        val mergedComp = perBookList.flatMap { it.complementary }.map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedFollows = perBookList.flatMap { it.followsWell }.map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedAntidotes = perBookList.flatMap { it.antidotes }.map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedInimical = perBookList.flatMap { it.inimical }.map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()
        val mergedCompare = perBookList.flatMap { it.compare }.map { normalizeAbbr(it) }.filter { it.isNotBlank() && it != canon }.distinct()

        val contributingNames = perBookList.map {
            when (it.bookSource) {
                "Boericke" -> "Boericke"
                "Allen" -> "Allen's Keynotes"
                "Clarke" -> "Clarke Dictionary"
                "Boger" -> "Boger Synoptic"
                "Kent" -> "Kent Lectures"
                else -> "Classical Table"
            }
        }.distinct()

        RemedyRelationshipSet(
            remedyAbbreviation = canon,
            complementary = mergedComp,
            followsWell = mergedFollows,
            antidotes = mergedAntidotes,
            inimical = mergedInimical,
            compare = mergedCompare,
            durationInfo = getDurationForRemedy(canon),
            sourceLabel = contributingNames.joinToString(" · "),
            bySource = perBookList
        )
    }

    fun checkInimicalConflict(remedyA: String, remedyB: String): Pair<Boolean, String?> {
        val aRes = resolveInputRemedyAndPotency(remedyA)
        val bRes = resolveInputRemedyAndPotency(remedyB)
        if (aRes.isSacLac || bRes.isSacLac) return Pair(false, null)
        val a = aRes.canonicalAbbr
        val b = bRes.canonicalAbbr
        if (a.isBlank() || b.isBlank() || a == b) return Pair(false, null)

        val relA = getStaticRelationships(a)
        val relB = getStaticRelationships(b)
        val aInimicalToB = relA.inimical.any { normalizeAbbr(it) == b }
        val bInimicalToA = relB.inimical.any { normalizeAbbr(it) == a }

        return if (aInimicalToB || bInimicalToA) {
            Pair(true, "$a and $b are classically inimical (Gibson-Miller / Allen: incompatible in sequence without an intercurrent).")
        } else {
            Pair(false, null)
        }
    }

    /**
     * Zero-latency check merging preloaded full-DB RelationshipSet (Boericke/Allen/Clarke/Boger/Classical)
     * with static fallback. Returns (hasConflict, messageWithSource, safeBridgeRemedy).
     */
    fun checkInimicalWithPreloaded(
        prevSet: RemedyRelationshipSet?,
        prevRemedyRaw: String,
        nextRemedyRaw: String
    ): Triple<Boolean, String?, String?> {
        val prevRes = resolveInputRemedyAndPotency(prevRemedyRaw)
        val nextRes = resolveInputRemedyAndPotency(nextRemedyRaw)
        if (prevRes.isSacLac || nextRes.isSacLac) return Triple(false, null, null)
        val a = prevRes.canonicalAbbr
        val b = nextRes.canonicalAbbr
        if (a.isBlank() || b.isBlank() || a == b) return Triple(false, null, null)

        val staticA = getStaticRelationships(a)
        val staticB = getStaticRelationships(b)
        val matchingBookSources = buildList {
            prevSet?.bySource?.forEach { bk ->
                if (bk.inimical.any { normalizeAbbr(it) == b }) add(bk.bookSource)
            }
            if (staticA.inimical.any { normalizeAbbr(it) == b } ||
                staticB.inimical.any { normalizeAbbr(it) == a }
            ) {
                add("Gibson-Miller")
            }
        }.distinct()

        if (matchingBookSources.isEmpty()) return Triple(false, null, null)

        val bridge = prevSet?.complementary?.firstOrNull { normalizeAbbr(it) != b }
            ?: staticA.complementary.firstOrNull { normalizeAbbr(it) != b }
        val srcText = matchingBookSources.joinToString(" · ")
        val msg = "$a ↔ $b are inimical ($srcText). Avoid direct sequence without an intercurrent."
        return Triple(true, msg, bridge)
    }

    fun findPreviousPatientRemedy(
        currentCaseId: String,
        currentForm: ClinicalFormData,
        allCases: List<CaseEntity>
    ): CrossCaseRemedyLink? {
        if (allCases.isEmpty()) return null
        val curPhoneDigits = currentForm.phone.filter { it.isDigit() }.takeLast(10)
        val curName = currentForm.name.trim().lowercase()
        val matching = allCases
            .asSequence()
            .filter { it.id != currentCaseId }
            .filter { c ->
                val pDigits = c.patientContact.filter { ch -> ch.isDigit() }.takeLast(10)
                val phoneMatch = curPhoneDigits.length >= 7 && pDigits == curPhoneDigits
                val nameMatch = curName.length >= 3 && c.patientName.trim().lowercase() == curName
                phoneMatch || nameMatch
            }
            .sortedByDescending { it.dateModified }
            .toList()

        for (prior in matching) {
            val f = ClinicalFormData.fromCaseEntity(prior)
            val lastVisit = f.followUpVisits.lastOrNull { it.remedy.isNotBlank() && !resolveInputRemedyAndPotency(it.remedy).isSacLac }
            if (lastVisit != null) {
                val res = resolveInputRemedyAndPotency(lastVisit.remedy, lastVisit.potency)
                return CrossCaseRemedyLink(prior.id, lastVisit.date.ifBlank { prior.caseDate }, prior.caseType, res.canonicalAbbr, res.potency)
            }
            val rx = f.prescribedRemedy.ifBlank { prior.prescribedRemedy }
            if (rx.isNotBlank()) {
                val res = resolveInputRemedyAndPotency(rx, f.potency)
                if (!res.isSacLac && res.canonicalAbbr.isNotBlank()) {
                    return CrossCaseRemedyLink(prior.id, f.date.ifBlank { prior.caseDate }, prior.caseType, res.canonicalAbbr, res.potency)
                }
            }
        }
        return null
    }

    private val validKnownRemedies: Set<String> by lazy {
        buildSet {
            addAll(aliasMap.values)
            addAll(classicalTable.keys)
            classicalTable.values.forEach { s ->
                addAll(s.complementary)
                addAll(s.followsWell)
                addAll(s.antidotes)
                addAll(s.inimical)
                addAll(s.compare)
            }
            addAll(chillyRemedies)
            addAll(hotRemedies)
            addAll(thirstyRemedies)
            addAll(thirstlessRemedies)
            addAll(leftSidedRemedies)
            addAll(rightSidedRemedies)
            addAll(
                listOf(
                    "ABIES-N", "ACET-AC", "ACT-SP", "AESC", "ALL-C", "ALL-S", "AM-M", "AMYL-NS",
                    "ANT-C", "ANT-T", "ARG-M", "ARG-N", "BAPT", "BELL-P", "BERB", "BISM", "BOR",
                    "BORX", "BROM", "BUFO", "CACT", "CALAD", "CALC-F", "CALC-S", "CALEND",
                    "CANN-I", "CANN-S", "CANTH", "CARD-M", "CENCH", "CHEL", "CHIM", "CHIN-A",
                    "CHIN-S", "CIMIC", "CINA", "CLEM", "COC-C", "COCC", "COLCH", "COLL", "COLOC",
                    "CON", "COP", "COR-R", "CRAT-OX", "CROC", "CROT-H", "CROT-T", "CUPR", "CUR",
                    "CYCL", "DIG", "DIOS", "DROS", "ELAPS", "EQUI", "EUP-PER", "EUP-PUR", "EUPHR",
                    "FERR-P", "FLUOR-AC", "GAMB", "GLON", "GUAI", "HAM", "HEPATICA", "HYDR",
                    "HYPER", "IRIS", "KALI-ARS", "KALI-BR", "KALI-CH", "KALI-P", "KALI-S", "KALM",
                    "KREOS", "LAC-C", "LAC-D", "LAUR", "LED", "LIL-T", "LITH", "LOB", "LYSS",
                    "MAG-M", "MANC", "MED", "MELI", "MEZ", "MILL", "MOSCH", "MUR-AC", "NAJA",
                    "NAT-AR", "NAT-C", "NAT-P", "NAT-S", "NIT-AC", "NIT-SP-D", "NUX-M", "OLND",
                    "OX-AC", "PALL", "PAREIR", "PARI", "PETR", "PHYT", "PIC-AC", "PLAT", "PLB",
                    "PODO", "PRUN", "PTEL", "RAN-B", "RAN-S", "RAT", "RHEUM", "RHOD", "ROB",
                    "RUMX", "RUTA", "SABAD", "SABAL", "SABIN", "SAMB", "SANG", "SANIC", "SARR",
                    "SARS", "SCUT", "SEC", "SENEC", "SENEG", "SPIG", "SPONG", "SQUILL", "STANN",
                    "STAPH", "STELL", "STICT", "STRONT-C", "STROPH", "SUL-AC", "SYMP", "SYPH",
                    "TAB", "TARAX", "TARENT", "TELL", "TER", "THER", "THLASPI", "THUJ", "TRIL",
                    "URAN", "URT-U", "UST", "VALER", "VERAT-A", "VERAT-V", "VESPA", "VIB",
                    "VIOL-O", "VIOL-T", "XANTH", "YUC", "ZIZ"
                )
            )
        }
    }

    private val dottedTwoWordNorm = listOf(
        Regex("""(?i)\b(Acet|Nit|Sulph?|Sul|Phos?|Ph|Pic|Mur|Fl|Ox|Benz|Sal|Succin?)\.\s*ac\.?""") to "$1 ac",
        Regex("""(?i)\bFerr,\s*phos\.?""") to "Ferr phos",
        Regex("""(?i)\b(Nat|Calc|Kali|Mag|Bar|Am|Merc|Carb|Ant|Arg|Ars|Chi|Allium|Ver|Arum|Lil|Act)\.\s*([a-z]{1,6})\.?""") to "$1 $2",
        Regex("""(?i)\bK\.\s*(bi|ca|m|i|s|p|n)\.?""") to "K $1"
    )

    private fun resolveTokenCandidate(rawFirstTwo: String, rawFirstOne: String): String? {
        if (rawFirstTwo.isNotBlank()) {
            aliasMap[rawFirstTwo]?.let { return it }
            dbFullNameMap[rawFirstTwo]?.let { return it }
        }
        val firstLower = rawFirstOne.lowercase()
        val firstUpper = rawFirstOne.uppercase()
        if (firstUpper in nonRemedyNoiseWords || firstLower.length < 2) return null

        aliasMap[firstLower]?.let { return it }
        if (firstUpper in dbAbbrSet || firstUpper in validKnownRemedies) return firstUpper
        dbFullNameMap[firstLower]?.let { return it }
        dbFirstWordMap[firstLower]?.let { return it }

        if (firstLower.length >= 5) {
            val matches = dbWordPairs.filter { it.first.startsWith(firstLower) }
            if (matches.isNotEmpty()) {
                return matches.minByOrNull { it.first.length }?.second
            }
        }
        return null
    }

    private fun extractRemedyTokens(segment: String, selfCanon: String): List<String> {
        if (segment.isBlank()) return emptyList()
        var cleaned = segment
            .replace(Regex("""\([^)]*\)""", RegexOption.DOT_MATCHES_ALL), " ")
            .replace("*", " ")
            .replace("--", ", ")
            .replace("—", ", ")
            .replace("&", ";")
            .replace(" and ", "; ", ignoreCase = true)
            .replace(" also ", "; ", ignoreCase = true)

        for ((rx, rep) in dottedTwoWordNorm) {
            cleaned = cleaned.replace(rx, rep)
        }
        // Split period-separated abbreviations ("Bell. Cham. Cof.") while keeping hyphenated keys ("Sul-ac. Ver-a.") intact
        cleaned = cleaned.replace(Regex("""\.(\s+|\n|$)"""), "; ")

        val parts = cleaned.split(';', ',', '\n')
        val out = mutableListOf<String>()
        for (rawPart in parts) {
            val trimmed = rawPart.trim(' ', '.', ':', '-')
            if (trimmed.isBlank()) continue
            val words = trimmed.split("\\s+".toRegex())
                .filter { it.isNotBlank() }
                .dropWhile { it.replace("[^a-zA-Z-]".toRegex(), "").uppercase() in nonRemedyNoiseWords }
            if (words.isEmpty()) continue

            val firstTwo = words.take(2).joinToString(" ").replace("[^a-zA-Z-]".toRegex(), " ").trim().lowercase()
            val firstOneRaw = words[0].replace("[^a-zA-Z-]".toRegex(), "").trim()
            if (firstOneRaw.isBlank()) continue

            val resolved = resolveTokenCandidate(firstTwo, firstOneRaw)
            if (resolved != null && resolved != selfCanon && resolved !in nonRemedyNoiseWords) {
                out.add(resolved)
            }
        }
        return out.distinct()
    }

    private fun splitInlineRelationshipClauses(rawBlock: String): String {
        val cleaned = rawBlock
            .replace(Regex("""\([^)]*\)""", RegexOption.DOT_MATCHES_ALL), " ")
            .replace("Complemenatary", "Complementary", ignoreCase = true)
            .replace("Follows, and is followed by,", "\nFollows well:", ignoreCase = true)
            .replace("Similar to,", "\nCompare:", ignoreCase = true)
            .replace(Regex("""(?i)\*?(Compare|Complementary|Antidotes?|Antidoted by|Antidote to|It is antidoted by|It antidotes|Follows well|Followed well by|Followed by|Compatible|Incompatible|Inimical|Similar|Related)(?:\s+(?:in|to|with)\s+[^:;\n]{2,28})?\s*[:;]""")) { m ->
                "\n" + m.value.trimStart('*').trimEnd(';', ':') + ":"
            }
            .replace(Regex("""(?i)\bCompare\s+\*([^*]+)\*""")) { m ->
                "\nCompare: " + m.groupValues[1]
            }
            .replace(Regex("""(?i)\*(\w+)\*\s+often follows(?:\s+it)?""")) { m ->
                "\nFollows well: " + m.groupValues[1]
            }
        return cleaned
    }

    private fun parseTaggedLines(
        bookSource: String,
        selfCanon: String,
        textBlock: String
    ): RemedyBookRelations {
        if (textBlock.isBlank()) return RemedyBookRelations(bookSource)
        val complementary = mutableListOf<String>()
        val followsWell = mutableListOf<String>()
        val antidotes = mutableListOf<String>()
        val inimical = mutableListOf<String>()
        val compare = mutableListOf<String>()

        var currentBucket: MutableList<String>? = null
        val lines = splitInlineRelationshipClauses(textBlock).split('\n')
        for (rawLine in lines) {
            val line = rawLine.trim().trimStart('*')
            if (line.isBlank()) continue
            if (line.equals("SYMPTOMS.", ignoreCase = true) || line.startsWith("Aggravation", ignoreCase = true) || line.startsWith("Amelioration", ignoreCase = true)) {
                currentBucket = null
                break
            }
            val lower = line.lowercase()
            val hasLabel = when {
                lower.startsWith("complementary") -> {
                    currentBucket = complementary; true
                }
                lower.startsWith("inimical") || lower.startsWith("incompatible") -> {
                    currentBucket = inimical; true
                }
                lower.startsWith("antidote") || lower.startsWith("it is antidoted") || lower.startsWith("it antidotes") -> {
                    currentBucket = antidotes; true
                }
                lower.startsWith("follows") || lower.startsWith("followed") || lower.startsWith("compatible") -> {
                    currentBucket = followsWell; true
                }
                lower.startsWith("compare") || lower.startsWith("similar") || lower.startsWith("related") -> {
                    currentBucket = compare; true
                }
                else -> false
            }

            val payload = if (hasLabel && line.contains(':')) {
                line.substringAfter(':').trim()
            } else if (hasLabel && line.contains(';')) {
                line.substringAfter(';').trim()
            } else if (hasLabel) {
                line.replace(Regex("""^(?i)(Compare|Complementary|Antidotes?|Follows well|Inimical|Incompatible|Similar|Related)\b"""), "").trim()
            } else {
                line
            }
            if (payload.isNotBlank() && currentBucket != null) {
                currentBucket.addAll(extractRemedyTokens(payload, selfCanon))
            }
        }

        return RemedyBookRelations(
            bookSource = bookSource,
            complementary = complementary.distinct(),
            followsWell = followsWell.distinct(),
            antidotes = antidotes.distinct(),
            inimical = inimical.distinct(),
            compare = compare.distinct()
        )
    }

    fun parseBoerickeRelationships(sections: List<MateriaMedicaEntity>): RemedyRelationshipSet {
        val canon = sections.firstOrNull()?.remedyAbbreviation?.let { normalizeAbbr(it) }.orEmpty()
        val b = parseBoerickeSections(canon, sections)
        return RemedyRelationshipSet(
            remedyAbbreviation = canon,
            complementary = b.complementary,
            followsWell = b.followsWell,
            antidotes = b.antidotes,
            inimical = b.inimical,
            compare = b.compare
        )
    }

    private fun parseBoerickeSections(selfCanon: String, sections: List<MateriaMedicaEntity>): RemedyBookRelations {
        val relTexts = sections.filter {
            it.section.equals("Relationship", ignoreCase = true) ||
                it.section.equals("Relations", ignoreCase = true) ||
                it.section.equals("Antidotes", ignoreCase = true)
        }
        if (relTexts.isEmpty()) return RemedyBookRelations("Boericke")

        val complementary = mutableListOf<String>()
        val followsWell = mutableListOf<String>()
        val antidotes = mutableListOf<String>()
        val inimical = mutableListOf<String>()
        val compare = mutableListOf<String>()

        for (sec in relTexts) {
            if (sec.section.equals("Antidotes", ignoreCase = true)) {
                antidotes.addAll(extractRemedyTokens(sec.symptomText, selfCanon))
                continue
            }
            val parsed = parseTaggedLines("Boericke", selfCanon, sec.symptomText)
            complementary.addAll(parsed.complementary)
            followsWell.addAll(parsed.followsWell)
            antidotes.addAll(parsed.antidotes)
            inimical.addAll(parsed.inimical)
            compare.addAll(parsed.compare)
        }
        return RemedyBookRelations(
            "Boericke",
            complementary.distinct(),
            followsWell.distinct(),
            antidotes.distinct(),
            inimical.distinct(),
            compare.distinct()
        )
    }

    private fun parseClarkeSections(selfCanon: String, sections: List<MateriaMedicaEntity>): RemedyBookRelations {
        val relTexts = sections.filter {
            it.section.equals("Relations", ignoreCase = true) ||
                it.section.equals("Relationships", ignoreCase = true) ||
                it.section.equals("Relationship", ignoreCase = true)
        }
        if (relTexts.isEmpty()) return RemedyBookRelations("Clarke")

        val combined = relTexts.joinToString("\n") { it.symptomText }
            .replace("Follows well :", "\nFollows well:", ignoreCase = true)
            .replace("Followed well by :", "\nFollowed well by:", ignoreCase = true)
            .replace("Followed by :", "\nFollowed by:", ignoreCase = true)
            .replace("Antidoted by :", "\nAntidoted by:", ignoreCase = true)
            .replace("Antidotes :", "\nAntidotes:", ignoreCase = true)
            .replace("Complementary :", "\nComplementary:", ignoreCase = true)
            .replace("Compatible :", "\nCompatible:", ignoreCase = true)
            .replace("Incompatible :", "\nIncompatible:", ignoreCase = true)
            .replace("Inimical :", "\nInimical:", ignoreCase = true)
            .replace("Compare :", "\nCompare:", ignoreCase = true)
        return parseTaggedLines("Clarke", selfCanon, combined)
    }

    private fun parseAllenSections(selfCanon: String, sections: List<MateriaMedicaEntity>): RemedyBookRelations {
        if (sections.isEmpty()) return RemedyBookRelations("Allen")
        val complementary = mutableListOf<String>()
        val followsWell = mutableListOf<String>()
        val antidotes = mutableListOf<String>()
        val inimical = mutableListOf<String>()
        val compare = mutableListOf<String>()

        for (sec in sections) {
            val txt = sec.symptomText
            val relIdx = txt.indexOf("Relationship", ignoreCase = true)
            if (relIdx < 0 && !sec.section.contains("Relat", ignoreCase = true)) continue
            val slice = if (relIdx >= 0) txt.substring(relIdx) else txt
            val cutoff = listOf("Aggravation", "Amelioration")
                .mapNotNull { marker -> slice.indexOf(marker, ignoreCase = true).takeIf { it > 0 } }
                .minOrNull() ?: slice.length
            val block = slice.substring(0, cutoff)
                .replace("Relationship", "", ignoreCase = true)
                .replace("Complementary :", "\nComplementary:", ignoreCase = true)
                .replace("Complementary:", "\nComplementary:", ignoreCase = true)
                .replace("Compatible:", "\nCompatible:", ignoreCase = true)
                .replace("Follows well;", "\nFollows well:", ignoreCase = true)
                .replace("Follows well:", "\nFollows well:", ignoreCase = true)
                .replace("Similar:", "\nSimilar:", ignoreCase = true)
                .replace("Similar;", "\nSimilar:", ignoreCase = true)
                .replace("Incompatible:", "\nIncompatible:", ignoreCase = true)
                .replace("Inimical:", "\nInimical:", ignoreCase = true)
                .replace("Antidotes:", "\nAntidotes:", ignoreCase = true)
                .replace("It antidotes", "\nAntidotes:", ignoreCase = true)

            val parsed = parseTaggedLines("Allen", selfCanon, block)
            complementary.addAll(parsed.complementary)
            followsWell.addAll(parsed.followsWell)
            antidotes.addAll(parsed.antidotes)
            inimical.addAll(parsed.inimical)
            compare.addAll(parsed.compare)
        }
        return RemedyBookRelations(
            "Allen",
            complementary.distinct(),
            followsWell.distinct(),
            antidotes.distinct(),
            inimical.distinct(),
            compare.distinct()
        )
    }

    private fun parseBogerSections(selfCanon: String, sections: List<MateriaMedicaEntity>): RemedyBookRelations {
        if (sections.isEmpty()) return RemedyBookRelations("Boger")
        val full = sections.joinToString("\n") { it.symptomText }
        val normalized = full
            .replace("Complementary:", "\nComplementary:", ignoreCase = true)
            .replace("Related:", "\nRelated:", ignoreCase = true)
            .replace("Antidotes:", "\nAntidotes:", ignoreCase = true)
            .replace("Inimical:", "\nInimical:", ignoreCase = true)
            .replace("Follows:", "\nFollows:", ignoreCase = true)
        val lines = normalized.lines().filter { l ->
            val low = l.trim().lowercase()
            low.startsWith("complementary:") ||
                low.startsWith("related:") ||
                low.startsWith("antidotes:") ||
                low.startsWith("inimical:") ||
                low.startsWith("follows:")
        }
        if (lines.isEmpty()) return RemedyBookRelations("Boger")

        val parsed = parseTaggedLines("Boger", selfCanon, lines.joinToString("\n"))
        return parsed
    }

    private fun parseKentSections(selfCanon: String, sections: List<MateriaMedicaEntity>): RemedyBookRelations {
        // Kent's Lectures are prose lectures; only attribute Kent when explicit structured relation headings exist
        val explicitSections = sections.filter {
            it.section.equals("Relationship", ignoreCase = true) ||
                it.section.equals("Relations", ignoreCase = true)
        }
        if (explicitSections.isEmpty()) return RemedyBookRelations("Kent")
        return parseTaggedLines("Kent", selfCanon, explicitSections.joinToString("\n") { it.symptomText })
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
