package com.example.data

import android.content.Context

data class AtlasHotspotPin(
    val id: Int,
    val xPercent: Float,
    val yPercent: Float,
    val startMs: Long,
    val chipLabel: String,
    val title: String,
    val description: String
)

data class AtlasMetadataRow(
    val label: String,
    val value: String
)

data class AtlasTag(
    val text: String,
    val style: AtlasTagStyle = AtlasTagStyle.NEUTRAL
)

enum class AtlasTagStyle {
    NEUTRAL,
    ACCENT,
    SAGE
}

data class AtlasKeynoteItem(
    val label: String,
    val detail: String
)

data class AtlasModalityRow(
    val factor: String,
    val worse: String,
    val better: String
)

data class AtlasDifferentialRow(
    val feature: String,
    val primaryValue: String,
    val otherValue: String
)

data class AtlasDifferentialOption(
    val key: String,
    val chipLabel: String,
    val otherName: String,
    val otherAbbrev: String = "",
    val rows: List<AtlasDifferentialRow>
)

data class AtlasPosologyItem(
    val title: String,
    val detail: String
)

data class AtlasRelationGroup(
    val label: String,
    val remedies: List<String>,
    val tone: AtlasTagStyle = AtlasTagStyle.NEUTRAL
)

data class AtlasMcqItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class VisualRemedyEntry(
    val key: String,
    val abbreviation: String,
    val name: String,
    val durationMs: Long,
    val metadataRows: List<AtlasMetadataRow>,
    val tags: List<AtlasTag>,
    val memoryHook: String,
    val opdChairCue: String,
    val examTraps: List<AtlasKeynoteItem>,
    val keyKentRubrics: List<String>,
    val examMcqs: List<AtlasMcqItem>,
    val pins: List<AtlasHotspotPin>,
    val opdQuestions: List<String>,
    val ruleOutTrap: String,
    val pathogenesisSummary: String,
    val guidingKeynotes: List<AtlasKeynoteItem>,
    val particularsByRegion: Map<String, List<AtlasKeynoteItem>>,
    val modalityRows: List<AtlasModalityRow>,
    val differentials: List<AtlasDifferentialOption>,
    val posology: List<AtlasPosologyItem>,
    val relationGroups: List<AtlasRelationGroup>,
    val opdStory: String,
    val shareSummary: String
)

data class VisualSymptomSearchHit(
    val entry: VisualRemedyEntry,
    val section: String,
    val snippet: String
)

object VisualMateriaMedicaCatalog {

    val SABINA_DEMO = VisualRemedyEntry(
        key = "sabina",
        abbreviation = "SABIN",
        name = "Sabina",
        durationMs = 15_040L,
        metadataRows = listOf(
            AtlasMetadataRow("Botanical Name", "Juniperus sabina"),
            AtlasMetadataRow("Common Name", "Savin"),
            AtlasMetadataRow("Family", "Coniferae"),
            AtlasMetadataRow("Prover", "Stapf & Hahnemann")
        ),
        tags = listOf(
            AtlasTag("Thermal: Hot", AtlasTagStyle.ACCENT),
            AtlasTag("Miasm: Sycosis", AtlasTagStyle.NEUTRAL),
            AtlasTag("Relief: Open Air", AtlasTagStyle.SAGE),
            AtlasTag("Craves: Lemonade", AtlasTagStyle.NEUTRAL),
            AtlasTag("Side: Right Big Toe", AtlasTagStyle.NEUTRAL)
        ),
        memoryHook = "3rd-mo bright red + dark clotted bleeding · drawing pain sacrum → pubes · music goes through bone & marrow · hot patient > open air.",
        opdChairCue = "Woman clutching lower back & pelvis; fans herself in warm room, begs to open window or stop waiting-room music.",
        examTraps = listOf(
            AtlasKeynoteItem("Music Trap", "Music goes through bone and marrow = Sabina (causes weeping = Thuja, Graphites, Nat-c)."),
            AtlasKeynoteItem("3rd Month Miscarriage", "Pain pierces sacrum to pubes straight through (Viburnum wraps around loins)."),
            AtlasKeynoteItem("Potency & Local Trap", "Locally for warts: Mother Tincture (Q); internally 3rd to 30th potency.")
        ),
        keyKentRubrics = listOf(
            "Mind; Music agg",
            "Female; Abortion, third month",
            "Back; Pain, sacrum to pubes",
            "Genitalia; Condylomata"
        ),
        examMcqs = listOf(
            AtlasMcqItem(
                question = "In Sabina, uterine pain characteristically travels:",
                options = listOf(
                    "Around the loins to front & thighs",
                    "Straight from sacrum to pubes (bone to bone)",
                    "Shooting in every direction with sudden jar agg"
                ),
                correctIndex = 1,
                explanation = "Drawing pain straight from sacrum to pubes (bone to bone) is Sabina's hallmark (loins-wrapping = Viburnum; all directions = Belladonna)."
            ),
            AtlasMcqItem(
                question = "Complementary remedy that follows Sabina well in sycotic condylomata:",
                options = listOf(
                    "Thuja occidentalis",
                    "Secale cornutum",
                    "Phosphorus"
                ),
                correctIndex = 0,
                explanation = "Thuja is complementary and follows Sabina well in fig-warts and sycotic states."
            )
        ),
        pins = listOf(
            AtlasHotspotPin(
                id = 1,
                xPercent = 0.41f,
                yPercent = 0.13f,
                startMs = 0L,
                chipLabel = "1 · Mind / Music (0s)",
                title = "1 · Mind & Sound Hypersensitivity",
                description = "Music is completely intolerable — triggers deep nervousness through bone and marrow. Irritable mood with tears and sadness."
            ),
            AtlasHotspotPin(
                id = 2,
                xPercent = 0.75f,
                yPercent = 0.24f,
                startMs = 2_840L,
                chipLabel = "2 · Open Air (3s)",
                title = "2 · Hot Patient & Open-Air Relief",
                description = "Intense circulatory heat with violent pulsations; suffocates in warm rooms and begs for open windows and cool air."
            ),
            AtlasHotspotPin(
                id = 3,
                xPercent = 0.50f,
                yPercent = 0.47f,
                startMs = 5_680L,
                chipLabel = "3 · Uterus (6s)",
                title = "3 · Uterus & 3rd Month Haemorrhage",
                description = "Bright red liquid blood mixed with dark clots (< least motion). Threatened abortion at 3rd month and retained placenta."
            ),
            AtlasHotspotPin(
                id = 4,
                xPercent = 0.33f,
                yPercent = 0.46f,
                startMs = 8_360L,
                chipLabel = "4 · Sacrum → Pubes (8s)",
                title = "4 · Sacrum → Pubes Bone Axis",
                description = "Drawing labor-like pain felt right from sacrum to pubes (bone to bone) in menses, miscarriage, and bleeding piles."
            ),
            AtlasHotspotPin(
                id = 5,
                xPercent = 0.69f,
                yPercent = 0.90f,
                startMs = 12_520L,
                chipLabel = "5 · Joints & Skin (13s)",
                title = "5 · Gouty Small Joints & Fig-Warts",
                description = "Red, shining gouty nodosities (especially right big toe & heels; uncovers hot feet); alternates with uterine bleeding. Fig-warts."
            )
        ),
        opdQuestions = listOf(
            "Does pain shoot straight from your lower back through to the pubic bone?",
            "Is bleeding bright red liquid mixed with dark clots in gushes?",
            "Do warm rooms suffocate you and make you want windows open?",
            "Does music or sound irritate your nerves right now?"
        ),
        ruleOutTrap = "Skip Sabina if blood is dark, foul & thin with icy skin refusing covers (→ Secale), dark stringy clots with alive abdomen feel (→ Crocus), pain shoots everywhere < jar (→ Belladonna), nausea starts from drop 1 (→ Ipecac), or patient craves warmth.",
        pathogenesisSummary = "Irritation (Pelvis & Serous/Fibrous) → Venous Congestion → Bright Red Clotted Bleed & Gouty Nodes",
        guidingKeynotes = listOf(
            AtlasKeynoteItem("Music Intolerable", "Causes nervousness; goes right through bone and marrow."),
            AtlasKeynoteItem("Early First Menses & Atony", "Profuse menses in women who menstruated very early in life; expels retained placenta & moles."),
            AtlasKeynoteItem("Gout in Right Big Toe & Alternation", "Red, shining gouty nodosities (uncovers hot feet) alternating with uterine bleeding."),
            AtlasKeynoteItem("Sycotic Warts & Black Pores", "Moist fig-warts & condylomata with intolerable itching/burning; black pores on skin.")
        ),
        particularsByRegion = linkedMapOf(
            "Female" to listOf(
                AtlasKeynoteItem("Menses", "Too early, profuse & protracted; in women who menstruated very early in life; paroxysmal clots."),
                AtlasKeynoteItem("Inter-menstrual", "Blood between periods with sexual excitement; yellow offensive acrid leucorrhoea."),
                AtlasKeynoteItem("Post-Abortion", "Inflammation of uterus & ovaries after miscarriage; promotes expulsion of moles.")
            ),
            "Male & Skin" to listOf(
                AtlasKeynoteItem("Male", "Inflammatory gonorrhoea with pus-like discharge; burning glans; painful prepuce difficult to retract."),
                AtlasKeynoteItem("Condylomata", "Moist fig-warts on genitals & anus with intolerable itching and burning; exuberant granulations."),
                AtlasKeynoteItem("Skin Pores", "Black pores in skin of face; skin itching worse in warm bed or room.")
            ),
            "Back & Joints" to listOf(
                AtlasKeynoteItem("Back Axis", "Paralytic weakness in small of back; drawing pain sacrum → pubes extending into thighs."),
                AtlasKeynoteItem("Gout & Heels", "Gouty pain in right big toe, wrists & heels; red, shining swelling alternating with bleeding."),
                AtlasKeynoteItem("Warm Bed", "Joints burn at night so she must put feet & hands outside covers.")
            ),
            "Head & GI" to listOf(
                AtlasKeynoteItem("Head & Teeth", "Bursting headache coming suddenly, going slowly; toothache worse chewing & warm bed."),
                AtlasKeynoteItem("Rectum & Urine", "Copious bright red bleeding piles radiating to pubes; bladder throbbing & bloody urine."),
                AtlasKeynoteItem("Stomach", "Heartburn, bitter taste, marked craving for lemonade.")
            )
        ),
        modalityRows = listOf(
            AtlasModalityRow("Thermal", "Warm room, heated bed, excess covers", "Cool, fresh open air; opening windows"),
            AtlasModalityRow("Motion", "Least motion (triggers gushes)", "Slow walking (flow often ceases)"),
            AtlasModalityRow("Sensory", "Music; touch; deep inspiration", "While exhaling / breathing out"),
            AtlasModalityRow("Timing", "3rd month pregnancy, climacteric, nightly", "Between haemorrhagic paroxysms")
        ),
        differentials = listOf(
            AtlasDifferentialOption(
                key = "sec",
                chipLabel = "vs Secale",
                otherName = "SECALE COR",
                otherAbbrev = "SEC",
                rows = listOf(
                    AtlasDifferentialRow("Blood", "Bright red fluid + dark clots", "Dark, thin, watery, offensive, tarry"),
                    AtlasDifferentialRow("Flow Pattern", "Paroxysmal gushes < motion", "Passive continuous oozing (atony)"),
                    AtlasDifferentialRow("Thermal", "Hot; wants open windows", "Icy cold skin, yet wants uncovering"),
                    AtlasDifferentialRow("Constitution", "Plethoric, full-blooded, gouty", "Lean, shrivelled, cachectic")
                )
            ),
            AtlasDifferentialOption(
                key = "bell",
                chipLabel = "vs Belladonna",
                otherName = "BELLADONNA",
                otherAbbrev = "BELL",
                rows = listOf(
                    AtlasDifferentialRow("Pain Path", "Fixed Sacrum → Pubes axis", "Shoots every direction; lightning-like"),
                    AtlasDifferentialRow("Blood Feel", "Fluid + dark clots", "Hot, bright red, fast clotting"),
                    AtlasDifferentialRow("Trigger", "Music intolerable", "Light, noise, slightest jar of bed"),
                    AtlasDifferentialRow("Onset", "Paroxysmal, slower taper", "Sudden violent onset & exit")
                )
            ),
            AtlasDifferentialOption(
                key = "croc",
                chipLabel = "vs Crocus",
                otherName = "CROCUS SAT",
                otherAbbrev = "CROC",
                rows = listOf(
                    AtlasDifferentialRow("Blood", "Bright red fluid + dark clots", "Dark black, viscid, long stringy clots"),
                    AtlasDifferentialRow("Sensation", "Drawing sacrum → pubes", "Something alive moving/jumping in abdomen"),
                    AtlasDifferentialRow("Mood & Bleed", "Music <; gout alternation", "Rapidly changeable mood; stringy epistaxis")
                )
            ),
            AtlasDifferentialOption(
                key = "ip",
                chipLabel = "vs Ipecac",
                otherName = "IPECAC",
                otherAbbrev = "IP",
                rows = listOf(
                    AtlasDifferentialRow("Gastric", "Heartburn, desires lemonade", "Constant distressing nausea & vomiting"),
                    AtlasDifferentialRow("Tongue", "Unremarkable / may be coated", "Persistently clean tongue"),
                    AtlasDifferentialRow("Systemic", "Vascular throbbing & heat", "Sudden pallor/fainting disproportionate to loss"),
                    AtlasDifferentialRow("Pain Axis", "Sacrum → Pubes + up vagina", "Cutting pain around umbilicus")
                )
            ),
            AtlasDifferentialOption(
                key = "vib",
                chipLabel = "vs Viburnum",
                otherName = "VIBURNUM OP",
                otherAbbrev = "VIB",
                rows = listOf(
                    AtlasDifferentialRow("Pain Path", "Straight: Sacrum → Pubes", "Wraps around loins → front → thighs"),
                    AtlasDifferentialRow("Bleeding", "Profuse bright red + clots", "Scanty or membranous; sudden cramp"),
                    AtlasDifferentialRow("Timing", "Classic 3rd-month abortion", "False labor / spasmodic dysmenorrhoea"),
                    AtlasDifferentialRow("Signs", "Gouty joints, music <", "Empty gone feeling, pelvic heaviness")
                )
            )
        ),
        posology = listOf(
            AtlasPosologyItem("Acute Bleed", "30C / 12C in gushes"),
            AtlasPosologyItem("Gout / Chronic", "200C single dose"),
            AtlasPosologyItem("Local Use", "Q for fig-warts")
        ),
        relationGroups = listOf(
            AtlasRelationGroup("Complementary", listOf("THUJ"), AtlasTagStyle.SAGE),
            AtlasRelationGroup("Follows Well", listOf("THUJ", "CAUL", "PULS"), AtlasTagStyle.NEUTRAL),
            AtlasRelationGroup("Antidotes", listOf("PULS"), AtlasTagStyle.ACCENT),
            AtlasRelationGroup("Compare", listOf("SEC", "CROC", "MILL", "TRILL", "CALC"), AtlasTagStyle.NEUTRAL)
        ),
        opdStory = "28-yr woman, 11 weeks pregnant, arrives clutching lower back & pelvis, begging to open warm waiting-room window. Soft music irritates her; bright red blood with dark clots gushes on slight movement → Sabina.",
        shareSummary = "SABINA · Hot · Sycosis\n• Key Axis: Drawing pain sacrum → pubes; shoots up vagina\n• Bleeding: Bright red liquid + dark clots; 3rd-mo abortion\n• Mind & Thermal: Music intolerable; suffocates in heat, > open air\n• Relations: Comp THUJ · Antidote PULS · Comp vs Secale / Bell"
    )

    val ALL_REMEDIES: List<VisualRemedyEntry> by lazy {
        listOf(SABINA_DEMO)
    }

    fun findRemedy(abbrevOrName: String?): VisualRemedyEntry? {
        val needle = abbrevOrName?.trim().orEmpty()
        if (needle.isEmpty()) return null
        return ALL_REMEDIES.firstOrNull { entry ->
            entry.key.equals(needle, ignoreCase = true) ||
                entry.abbreviation.equals(needle, ignoreCase = true) ||
                entry.name.equals(needle, ignoreCase = true)
        }
    }

    fun searchSymptoms(query: String): List<VisualSymptomSearchHit> {
        val trimmed = query.trim()
        if (trimmed.length < 3) return emptyList()
        val tokens = trimmed.lowercase()
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyList()

        fun matches(text: String): Boolean {
            if (text.contains(trimmed, ignoreCase = true)) return true
            return tokens.all { token -> text.contains(token, ignoreCase = true) }
        }

        val hits = mutableListOf<VisualSymptomSearchHit>()
        ALL_REMEDIES.forEach { entry ->
            val sections = buildList {
                add("OPD Cue" to entry.opdChairCue)
                add("Rule-Out" to entry.ruleOutTrap)
                entry.pins.forEach { add("Visual Pin ${it.id}" to "${it.title}: ${it.description}") }
                entry.guidingKeynotes.forEach { add("Keynotes" to "${it.label}: ${it.detail}") }
                entry.particularsByRegion.forEach { (region, items) ->
                    items.forEach { add(region to "${it.label}: ${it.detail}") }
                }
                entry.modalityRows.forEach { row ->
                    add("Modalities" to "${row.factor} — Worse: ${row.worse} | Better: ${row.better}")
                }
                add("OPD Story" to entry.opdStory)
            }
            sections.forEach { (sec, text) ->
                if (matches(text)) {
                    hits.add(VisualSymptomSearchHit(entry = entry, section = sec, snippet = text))
                }
            }
        }
        return hits
    }
}

object VisualAtlasStore {
    private const val PREFS = "rootchart_visual_atlas_prefs"

    fun isBookmarked(context: Context, key: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("bm_$key", false)

    fun setBookmarked(context: Context, key: String, bookmarked: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("bm_$key", bookmarked).apply()
    }

    fun getCheckedQuestionIndices(context: Context, key: String): Set<Int> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet("q_$key", emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun setCheckedQuestionIndices(context: Context, key: String, indices: Set<Int>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet("q_$key", indices.map { it.toString() }.toSet()).apply()
    }

    fun getMarginNote(context: Context, key: String): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("note_$key", "") ?: ""

    fun saveMarginNote(context: Context, key: String, note: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("note_$key", note).apply()
    }
}
