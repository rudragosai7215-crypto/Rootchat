package com.example.ui.screens.caseflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.screens.materiamedica.MateriaMedicaHighlightUtils
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiRubricSuggester
import com.example.data.AiSourceMode
import com.example.data.CandidateRubricSuggestion
import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.data.FollowUpVisitItem
import com.example.data.KentHierarchyHelper
import com.example.data.KentObservationsCatalog
import com.example.data.MateriaMedicaRepository
import com.example.data.RemedyRelationshipRepository
import com.example.data.RemedyRelationshipSet
import com.example.data.RepertorizationScore
import com.example.data.RepertoryRepository
import com.example.data.RubricEntity
import com.example.data.SelectedRubric
import com.example.data.SymptomRubricGroup
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.ui.screens.materiamedica.MateriaMedicaViewerDialog
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBgBase
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightBgBase
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TABULAR_NUMS
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// -------------------------------------------------------------------------------------------------
// Totality of Symptoms Step
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TotalityOfSymptomsStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    selectedRubrics: List<SelectedRubric>,
    onAddRubric: (SelectedRubric) -> Unit,
    onRemoveRubric: (Long) -> Unit,
    repertoryRepository: RepertoryRepository,
    isDark: Boolean
) {
    val coroutineScope = rememberCoroutineScope()
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted

    // Auto-generate numbered totality synthesis sorted by Kent Hierarchy
    LaunchedEffect(formData.symptomEvaluationList, formData.symptomAnalysisList) {
        if (formData.totalityNotes.isBlank()) {
            val sb = StringBuilder()
            val list = if (formData.symptomEvaluationList.isNotEmpty()) {
                KentHierarchyHelper.sortEvaluationsByHierarchy(formData.symptomEvaluationList)
                    .map { it.displayLabel() }
            } else {
                formData.symptomAnalysisList.map { "${it.symptomText} (${it.type}, ${it.frequency})" }
            }
            list.forEachIndexed { index, item ->
                sb.append("${index + 1}. $item\n")
            }
            if (sb.isNotBlank()) {
                onUpdateForm(formData.copy(totalityNotes = sb.toString().trim()))
            }
        }
    }

    // Live Rubric Suggestions validated with clinical guardrails
    val liveAiSuggester = remember(repertoryRepository) { AiRubricSuggester(repertoryRepository) }
    var liveSuggestions by remember { mutableStateOf<List<RubricEntity>>(emptyList()) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(formData.totalityNotes, formData.symptomEvaluationList, formData.symptomAnalysisList, formData.repertoryType) {
        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            delay(350)

            val candidateItems = mutableListOf<Pair<String, String>>() // phrase -> category
            formData.symptomEvaluationList.forEach { item ->
                val clean = liveAiSuggester.cleanSymptomText(item.symptomText)
                if (clean.length >= 3) candidateItems.add(clean to item.type)
            }
            if (candidateItems.isEmpty()) {
                formData.symptomAnalysisList.forEach { item ->
                    val clean = liveAiSuggester.cleanSymptomText(item.symptomText)
                    if (clean.length >= 3) candidateItems.add(clean to item.type)
                }
            }
            if (candidateItems.isEmpty() && formData.totalityNotes.isNotBlank()) {
                formData.totalityNotes.lines().forEach { line ->
                    val stripped = line.replace("^\\s*(\\d+[.)\\-\\s]+|[-*•]\\s*)".toRegex(), "").trim()
                    val clean = liveAiSuggester.cleanSymptomText(stripped)
                    if (clean.length >= 3 && !clean.startsWith("//")) {
                        candidateItems.add(clean to "")
                    }
                }
            }

            val collected = LinkedHashMap<Long, RubricEntity>()
            for ((phrase, cat) in candidateItems.distinctBy { it.first.lowercase() }.take(5)) {
                val targetChaps = liveAiSuggester.getTargetChaptersForCategory(cat, phrase, formData.repertoryType)
                val results = if (targetChaps.isNotEmpty()) {
                    repertoryRepository.searchRubricsInChapters(
                        chapters = targetChaps,
                        query = phrase,
                        limit = 15,
                        repertoryType = formData.repertoryType
                    ).ifEmpty {
                        repertoryRepository.searchRubrics(phrase, formData.repertoryType)
                    }
                } else {
                    repertoryRepository.searchRubrics(phrase, formData.repertoryType)
                }
                for (rub in results) {
                    val (passes, _) = liveAiSuggester.verifyCandidateClinicalMatchLocal(phrase, cat, rub, formData.repertoryType)
                    if (passes && !collected.containsKey(rub.id)) {
                        collected[rub.id] = rub
                        if (collected.size >= 12) break
                    }
                }
                if (collected.size >= 12) break
            }

            liveSuggestions = collected.values.take(10).toList()
        }
    }

    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val muted = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosSectionHeader(title = "Totality of Symptoms", isDark = isDark)
            IosInfoIconButton(
                title = "Totality Guide",
                guidance = "Auto-synthesized from analyzed and evaluated symptoms into a characteristic totality. Edit, re-order, or add characteristic notes manually.",
                isDark = isDark
            )
        }
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "NUMBERED TOTALITY",
                value = formData.totalityNotes,
                onValueChange = { onUpdateForm(formData.copy(totalityNotes = it)) },
                placeholder = "1. Mental generals · 2. Physical generals · 3. Particulars",
                minLines = 8,
                isRequired = true,
                testTag = "input_totality_notes",
                isDark = isDark
            )
        }

        // Live Rubric Suggestions Card
        if (liveSuggestions.isNotEmpty()) {
            IosSectionHeader(title = "Suggested Rubrics", isDark = isDark)
            IosGroupedBox(isDark = isDark) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = "Tap rubric to include",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        color = muted
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        liveSuggestions.forEach { rub ->
                            val existingSelected = selectedRubrics.firstOrNull { it.id == rub.id }
                            val isSelected = existingSelected != null
                            val (matchedGrade, matchedType) = remember(rub.id, formData.symptomEvaluationList, formData.symptomAnalysisList) {
                                KentHierarchyHelper.matchEvaluationForRubric(
                                    rub.chapter,
                                    rub.rubricText,
                                    formData.symptomEvaluationList,
                                    formData.symptomAnalysisList
                                )
                            }
                            val displayGrade = existingSelected?.evaluationGrade ?: matchedGrade
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) TerracottaPrimary else (if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant))
                                    .clickable {
                                        if (isSelected) {
                                            onRemoveRubric(rub.id)
                                        } else {
                                            val remMap = RepertoryRepository.parseRubricRemedies(rub.remediesJson)
                                            onAddRubric(
                                                SelectedRubric(
                                                    id = rub.id,
                                                    chapter = rub.chapter,
                                                    rubricText = rub.rubricText,
                                                    remedies = remMap,
                                                    evaluationGrade = matchedGrade,
                                                    symptomType = matchedType
                                                )
                                            )
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                color = Color.Transparent
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "[${rub.chapter}] ${rub.rubricText} ($displayGrade)",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else textColor
                                    )
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.Close else Icons.Default.Add,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Section A: AI-Suggested Rubrics (According to Totality of Symptoms)
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSuggestedRubricsSectionA(
    formData: ClinicalFormData?,
    repertoryType: String,
    repertoryRepository: RepertoryRepository,
    selectedRubrics: List<SelectedRubric>,
    onAddRubric: (SelectedRubric) -> Unit,
    onRemoveRubric: (Long) -> Unit,
    onPreviewRubric: (RubricEntity) -> Unit,
    isDark: Boolean,
    isAcute: Boolean = true
) {
    val aiSuggester = remember(repertoryRepository) { AiRubricSuggester(repertoryRepository) }

    var isSectionExpanded by remember { mutableStateOf(true) }
    var symptomGroups by remember { mutableStateOf<List<SymptomRubricGroup>?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var suggestedSearchQuery by remember { mutableStateOf("") }
    var suggestedDbResults by remember { mutableStateOf<List<RubricEntity>>(emptyList()) }
    var clarificationInputs by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var reanalysingIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(suggestedSearchQuery, repertoryType) {
        val q = suggestedSearchQuery.trim()
        if (q.length < 2) {
            suggestedDbResults = emptyList()
        } else {
            delay(200)
            suggestedDbResults = repertoryRepository.searchRubrics(q, repertoryType = repertoryType).take(10)
        }
    }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val tableBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val accentColor = if (isDark) TerracottaLight else TerracottaPrimary

    LaunchedEffect(formData, repertoryType, refreshTrigger) {
        if (formData == null) {
            symptomGroups = emptyList()
            return@LaunchedEffect
        }
        delay(450) // Debounce keystrokes in Quick Repertorization note
        isLoading = true
        try {
            symptomGroups = aiSuggester.generateSuggestionsForTotality(formData, repertoryType)
        } catch (e: Exception) {
            symptomGroups = emptyList()
        } finally {
            isLoading = false
        }
    }

    val topUnselectedPairs = remember(symptomGroups, selectedRubrics, formData) {
        symptomGroups.orEmpty().mapNotNull { g ->
            val first = g.candidates.firstOrNull() ?: return@mapNotNull null
            if (selectedRubrics.any { it.id == first.rubric.id }) return@mapNotNull null
            first to g
        }
    }
    val detectedSourceMode = remember(symptomGroups) {
        if (symptomGroups.orEmpty().any { it.aiSourceMode == AiSourceMode.CLOUD_GEMINI }) {
            AiSourceMode.CLOUD_GEMINI
        } else {
            AiSourceMode.OFFLINE_ENGINE
        }
    }

    val iosText = if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1917)
    val iosMuted = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)
    val iosChipBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val iosHeaderBg = if (isDark) Color(0xFF242426) else Color(0xFFF7F7FA)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Clean iOS Section Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { isSectionExpanded = !isSectionExpanded }
            ) {
                Text(
                    text = "SUGGESTED RUBRICS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.45.sp,
                    color = iosMuted,
                    fontFamily = InterFontFamily
                )
                IosInfoIconButton(
                    title = "Suggested Rubrics",
                    guidance = "Candidate rubrics matched to your Totality of Symptoms in ${RepertoryRepository.repertoryDisplayTitle(repertoryType)} (${detectedSourceMode.label}). Tap a rubric row to preview remedies or '+ Add' to include it.",
                    isDark = isDark
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (topUnselectedPairs.isNotEmpty() && !isLoading) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentColor)
                            .clickable {
                                topUnselectedPairs.forEach { (cand, _) ->
                                    val remMap = RepertoryRepository.parseRubricRemedies(cand.rubric.remediesJson)
                                    val (mGrade, mType) = KentHierarchyHelper.matchEvaluationForRubric(
                                        cand.rubric.chapter,
                                        cand.rubric.rubricText,
                                        formData?.symptomEvaluationList.orEmpty(),
                                        formData?.symptomAnalysisList.orEmpty()
                                    )
                                    onAddRubric(
                                        SelectedRubric(
                                            id = cand.rubric.id,
                                            chapter = cand.rubric.chapter,
                                            rubricText = cand.rubric.rubricText,
                                            remedies = remMap,
                                            evaluationGrade = mGrade,
                                            symptomType = mType
                                        )
                                    )
                                }
                            }
                            .testTag("btn_add_all_top1_ai")
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Add #1 (${topUnselectedPairs.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = { refreshTrigger++ },
                    modifier = Modifier.size(26.dp).testTag("btn_refresh_ai_rubrics")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Icon(
                    imageVector = if (isSectionExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isSectionExpanded) "Collapse" else "Expand",
                    tint = iosMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { isSectionExpanded = !isSectionExpanded }
                )
            }
        }

        AnimatedVisibility(visible = isSectionExpanded) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSearchBar(
                    query = suggestedSearchQuery,
                    onQueryChange = { suggestedSearchQuery = it },
                    placeholder = "Search suggested rubrics",
                    isDark = isDark,
                    testTag = "input_search_ai_suggested"
                )

                val sq = suggestedSearchQuery.trim().lowercase()
                val visibleGroups = remember(symptomGroups, sq) {
                    val base = symptomGroups.orEmpty()
                    if (sq.isBlank()) base
                    else base.mapNotNull { g ->
                        val symptomMatches = g.symptomText.lowercase().contains(sq)
                        if (symptomMatches) {
                            g
                        } else {
                            val matchingCands = g.candidates.filter {
                                it.rubric.rubricText.lowercase().contains(sq) ||
                                    it.rubric.chapter.lowercase().contains(sq)
                            }
                            if (matchingCands.isNotEmpty()) g.copy(candidates = matchingCands) else null
                        }
                    }
                }

                if (sq.isNotBlank() && suggestedDbResults.isNotEmpty()) {
                    IosGroupedBox(isDark = isDark) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(iosHeaderBg)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Repertory Matches",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = iosMuted
                            )
                            Text(
                                text = "${suggestedDbResults.size}",
                                fontSize = 11.sp,
                                color = iosMuted
                            )
                        }
                        IosHairlineDivider(isDark)
                        suggestedDbResults.forEachIndexed { dIdx, rub ->
                            val isSel = selectedRubrics.any { it.id == rub.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSel) accentColor.copy(alpha = 0.06f) else Color.Transparent)
                                    .clickable { onPreviewRubric(rub) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = rub.chapter.uppercase(),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                    HighlightedRubricText(
                                        text = rub.rubricText,
                                        query = suggestedSearchQuery,
                                        baseColor = iosText,
                                        highlightColor = accentColor,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (isSel) accentColor else iosChipBg)
                                        .border(
                                            0.7.dp,
                                            if (isSel) accentColor else iosGroupedBorderColor(isDark),
                                            RoundedCornerShape(999.dp)
                                        )
                                        .clickable {
                                            if (isSel) {
                                                onRemoveRubric(rub.id)
                                            } else {
                                                val remMap = RepertoryRepository.parseRubricRemedies(rub.remediesJson)
                                                val (mGrade, mType) = KentHierarchyHelper.matchEvaluationForRubric(
                                                    rub.chapter,
                                                    rub.rubricText,
                                                    formData?.symptomEvaluationList.orEmpty(),
                                                    formData?.symptomAnalysisList.orEmpty()
                                                )
                                                onAddRubric(
                                                    SelectedRubric(
                                                        id = rub.id,
                                                        chapter = rub.chapter,
                                                        rubricText = rub.rubricText,
                                                        remedies = remMap,
                                                        evaluationGrade = mGrade,
                                                        symptomType = mType
                                                    )
                                                )
                                            }
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isSel) "Added" else "+ Add",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSel) Color.White else iosText
                                    )
                                }
                            }
                            if (dIdx < suggestedDbResults.lastIndex) {
                                IosHairlineDivider(isDark)
                            }
                        }
                    }
                }

                if (isLoading) {
                    IosGroupedBox(isDark = isDark) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = accentColor
                            )
                            Text(
                                text = "Finding matching rubrics...",
                                fontSize = 12.5.sp,
                                color = iosMuted
                            )
                        }
                    }
                } else if (symptomGroups == null || symptomGroups!!.isEmpty()) {
                    if (sq.isBlank()) {
                        IosGroupedBox(isDark = isDark) {
                            Text(
                                text = "Add symptoms in Totality (${if (isAcute) "Step 16" else "Step 22"}) to see rubric matches.",
                                fontSize = 12.5.sp,
                                color = iosMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        }
                    }
                } else if (visibleGroups.isEmpty() && suggestedDbResults.isEmpty()) {
                    IosGroupedBox(isDark = isDark) {
                        Text(
                            text = "No matching suggested rubrics",
                            fontSize = 12.5.sp,
                            color = iosMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                } else {
                    visibleGroups.forEach { group ->
                        IosGroupedBox(isDark = isDark) {
                            // Symptom header strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(iosHeaderBg)
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.symptomText,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = iosText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = if (group.isAmbiguous) "Needs detail" else "Symptom ${group.symptomIndex}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (group.isAmbiguous) Color(0xFFD97706) else iosMuted
                                )
                            }
                            IosHairlineDivider(isDark)

                            if (group.isAmbiguous || group.candidates.isEmpty()) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (group.isAmbiguous) {
                                            group.clarifyingQuestion ?: "Clarify this symptom for better rubric matches."
                                        } else {
                                            group.note ?: "No matching rubric found."
                                        },
                                        fontSize = 12.sp,
                                        color = iosMuted
                                    )

                                    if (group.isAmbiguous && group.clarificationOptions.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            group.clarificationOptions.forEach { opt ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(accentColor.copy(alpha = 0.12f))
                                                        .border(0.8.dp, accentColor, RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            clarificationInputs = clarificationInputs + (group.symptomIndex to opt.clarificationText)
                                                            coroutineScope.launch {
                                                                reanalysingIndices = reanalysingIndices + group.symptomIndex
                                                                try {
                                                                    val updatedGroup = aiSuggester.generateCandidatesForSymptom(
                                                                        symptomIndex = group.symptomIndex,
                                                                        symptomText = group.symptomText,
                                                                        repertoryType = repertoryType,
                                                                        clarification = opt.clarificationText,
                                                                        category = if (opt.targetChapter == "MIND") "Mental General" else group.category
                                                                    )
                                                                    symptomGroups = symptomGroups?.map {
                                                                        if (it.symptomIndex == group.symptomIndex) updatedGroup else it
                                                                    }
                                                                } finally {
                                                                    reanalysingIndices = reanalysingIndices - group.symptomIndex
                                                                }
                                                            }
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = opt.label,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val currentClarification = clarificationInputs[group.symptomIndex] ?: ""
                                    val isReanalysing = reanalysingIndices.contains(group.symptomIndex)

                                    IosSearchBar(
                                        query = currentClarification,
                                        onQueryChange = { newVal ->
                                            clarificationInputs = clarificationInputs + (group.symptomIndex to newVal)
                                        },
                                        placeholder = "Clarify in clinical English...",
                                        isDark = isDark,
                                        testTag = "input_clarify_symptom_${group.symptomIndex}"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!group.isAmbiguous && group.candidates.isEmpty()) {
                                            TextButton(
                                                onClick = {
                                                    coroutineScope.launch {
                                                        reanalysingIndices = reanalysingIndices + group.symptomIndex
                                                        try {
                                                            val updatedGroup = aiSuggester.generateCandidatesForSymptom(
                                                                symptomIndex = group.symptomIndex,
                                                                symptomText = group.symptomText,
                                                                repertoryType = repertoryType,
                                                                clarification = currentClarification,
                                                                category = group.category,
                                                                broadenSearch = true
                                                            )
                                                            symptomGroups = symptomGroups?.map {
                                                                if (it.symptomIndex == group.symptomIndex) updatedGroup else it
                                                            }
                                                        } finally {
                                                            reanalysingIndices = reanalysingIndices - group.symptomIndex
                                                        }
                                                    }
                                                }
                                            ) {
                                                Text("Broaden Search", fontSize = 12.sp, color = accentColor)
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }

                                        Button(
                                            onClick = {
                                                val trimmed = currentClarification.trim()
                                                if (trimmed.isNotBlank() && !isReanalysing) {
                                                    coroutineScope.launch {
                                                        reanalysingIndices = reanalysingIndices + group.symptomIndex
                                                        try {
                                                            val updatedGroup = aiSuggester.generateCandidatesForSymptom(
                                                                symptomIndex = group.symptomIndex,
                                                                symptomText = group.symptomText,
                                                                repertoryType = repertoryType,
                                                                clarification = trimmed,
                                                                category = group.category
                                                            )
                                                            symptomGroups = symptomGroups?.map {
                                                                if (it.symptomIndex == group.symptomIndex) updatedGroup else it
                                                            }
                                                        } finally {
                                                            reanalysingIndices = reanalysingIndices - group.symptomIndex
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = currentClarification.isNotBlank() && !isReanalysing,
                                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 34.dp)
                                                .testTag("btn_reanalyse_symptom_${group.symptomIndex}")
                                        ) {
                                            if (isReanalysing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(11.dp),
                                                    strokeWidth = 1.5.dp,
                                                    color = Color.White
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Updating...", fontSize = 11.5.sp, color = Color.White)
                                            } else {
                                                Text("Update", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            } else {
                                group.candidates.forEachIndexed { cIdx, candidate ->
                                    val isSelected = selectedRubrics.any { it.id == candidate.rubric.id }
                                    val meterColor = when {
                                        candidate.confidencePercent >= 90 -> if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                                        candidate.confidencePercent >= 80 -> if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
                                        else -> if (isDark) Color(0xFFEF5350) else Color(0xFFC62828)
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isSelected) accentColor.copy(alpha = 0.06f) else Color.Transparent)
                                            .clickable { onPreviewRubric(candidate.rubric) }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = candidate.rubric.chapter.uppercase(),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.3.sp,
                                                    color = accentColor
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(meterColor.copy(alpha = 0.14f))
                                                        .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                                ) {
                                                    Text(
                                                        text = "${candidate.confidencePercent}%",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = meterColor
                                                    )
                                                }
                                            }
                                            Text(
                                                text = candidate.rubric.rubricText,
                                                fontSize = 13.5.sp,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = iosText,
                                                lineHeight = 18.sp
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (isSelected) accentColor else iosChipBg)
                                                .border(
                                                    0.7.dp,
                                                    if (isSelected) accentColor else iosGroupedBorderColor(isDark),
                                                    RoundedCornerShape(999.dp)
                                                )
                                                .clickable {
                                                    if (isSelected) {
                                                        onRemoveRubric(candidate.rubric.id)
                                                    } else {
                                                        val remMap = RepertoryRepository.parseRubricRemedies(candidate.rubric.remediesJson)
                                                        val (mGrade, mType) = KentHierarchyHelper.matchEvaluationForRubric(
                                                            candidate.rubric.chapter,
                                                            candidate.rubric.rubricText,
                                                            formData?.symptomEvaluationList.orEmpty(),
                                                            formData?.symptomAnalysisList.orEmpty()
                                                        )
                                                        onAddRubric(
                                                            SelectedRubric(
                                                                id = candidate.rubric.id,
                                                                chapter = candidate.rubric.chapter,
                                                                rubricText = candidate.rubric.rubricText,
                                                                remedies = remMap,
                                                                evaluationGrade = mGrade,
                                                                symptomType = mType
                                                            )
                                                        )
                                                    }
                                                }
                                                .testTag(if (isSelected) "btn_deselect_rubric_${candidate.rubric.id}" else "btn_select_rubric_${candidate.rubric.id}")
                                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                    tint = if (isSelected) Color.White else iosText
                                                )
                                                Text(
                                                    text = if (isSelected) "Added" else "Add",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) Color.White else iosText,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    if (cIdx < group.candidates.lastIndex) {
                                        IosHairlineDivider(isDark)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Repertorization Step
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepertorizationStep(
    selectedRubrics: List<SelectedRubric>,
    onAddRubric: (SelectedRubric) -> Unit,
    onRemoveRubric: (Long) -> Unit,
    repertoryRepository: RepertoryRepository,
    repertorizationResults: List<RepertorizationScore>,
    rubricCount: Int,
    remedyCount: Int,
    isDark: Boolean,
    materiaMedicaRepository: MateriaMedicaRepository? = null,
    caseEntity: CaseEntity? = null,
    repertoryType: String = RepertoryRepository.REPERTORY_ORIGINAL_KENT,
    formData: ClinicalFormData? = null,
    onUpdateRubric: (SelectedRubric) -> Unit = {},
    sortByCoverage: Boolean = false,
    onToggleSortByCoverage: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<RubricEntity>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    // Dialogs state
    var showBrowseDialog by remember { mutableStateOf(false) }
    var rubricForPreview by remember { mutableStateOf<RubricEntity?>(null) }
    var expandedRemedies by remember { mutableStateOf(setOf<String>()) }
    var differentiationPair by remember { mutableStateOf<Pair<RepertorizationScore, RepertorizationScore>?>(null) }
    var viewingMateriaMedicaRemedy by remember { mutableStateOf<String?>(null) }
    var viewingMateriaMedicaFullName by remember { mutableStateOf<String?>(null) }
    var viewingTiedGroupDialog by remember { mutableStateOf<List<RepertorizationScore>?>(null) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var resultViewMode by remember { mutableIntStateOf(0) } // 0 = Kent Grid, 1 = Ranked Cards
    var inspectedRemedyAbbr by remember { mutableStateOf<String?>(null) }
    var selectedPolarityFilter by remember { mutableStateOf("ALL") }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val tableBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder

    var dynamicRubricCount by remember(repertoryType) { mutableIntStateOf(rubricCount) }
    var dynamicChapterCount by remember(repertoryType) { mutableIntStateOf(37) }
    var dynamicRemedyCount by remember(repertoryType) { mutableIntStateOf(remedyCount) }

    LaunchedEffect(repertoryType, rubricCount, remedyCount) {
        dynamicRubricCount = repertoryRepository.getRubricCountForType(repertoryType)
        dynamicChapterCount = repertoryRepository.getChapters(repertoryType).size
        dynamicRemedyCount = repertoryRepository.getRemedyCountForType(repertoryType)
    }

    val effectiveRubricCount = if (dynamicRubricCount > 0) dynamicRubricCount else rubricCount
    val effectiveRemedyCount = if (dynamicRemedyCount > 0) dynamicRemedyCount else remedyCount

    // Perform live search when query changes
    LaunchedEffect(searchQuery, repertoryType) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            searchResults = emptyList()
            isSearching = false
        } else {
            isSearching = true
            delay(250)
            searchResults = repertoryRepository.searchRubrics(q, repertoryType = repertoryType)
            isSearching = false
        }
    }

    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val muted = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)
    val iosText = if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1917)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // iOS Segmented Tab Switcher: Rubrics | Results
        IosSegmentedControl(
            options = listOf(
                "Rubrics (${selectedRubrics.size})",
                "Results (${repertorizationResults.size})"
            ),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            isDark = isDark,
            testTags = listOf("tab_select_rubrics", "tab_results"),
            modifier = Modifier.fillMaxWidth()
        )

        if (selectedTab == 0) {
            // ==================== TAB 0: SELECT RUBRICS ====================
            // Active Repertory & Browse Pill Card
            IosGroupedBox(isDark = isDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = RepertoryRepository.repertoryDisplayTitle(repertoryType),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = iosText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$effectiveRubricCount rubrics · $dynamicChapterCount chapters · $effectiveRemedyCount remedies",
                            fontSize = 11.5.sp,
                            color = muted
                        )
                    }

                    Button(
                        onClick = { showBrowseDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("btn_browse_repertory")
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Browse", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Clean iOS Search Pill
            IosSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search rubrics",
                isDark = isDark,
                testTag = "input_search_rubrics"
            )

            // Search Results Grouped List
            if (isSearching) {
                Text("Searching...", fontSize = 12.sp, color = muted, modifier = Modifier.padding(horizontal = 4.dp))
            } else if (searchResults.isNotEmpty()) {
                IosGroupedBox(isDark = isDark) {
                    searchResults.forEachIndexed { rIdx, rub ->
                        val isSelected = selectedRubrics.any { it.id == rub.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) accent.copy(alpha = 0.06f) else Color.Transparent)
                                .clickable { rubricForPreview = rub }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                HighlightedRubricText(
                                    text = rub.chapter.uppercase(),
                                    query = searchQuery,
                                    baseColor = accent,
                                    highlightColor = accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                HighlightedRubricText(
                                    text = rub.rubricText,
                                    query = searchQuery,
                                    baseColor = iosText,
                                    highlightColor = accent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (isSelected) {
                                        onRemoveRubric(rub.id)
                                    } else {
                                        val remMap = RepertoryRepository.parseRubricRemedies(rub.remediesJson)
                                        val (mGrade, mType) = KentHierarchyHelper.matchEvaluationForRubric(
                                            rub.chapter,
                                            rub.rubricText,
                                            formData?.symptomEvaluationList.orEmpty(),
                                            formData?.symptomAnalysisList.orEmpty()
                                        )
                                        onAddRubric(
                                            SelectedRubric(
                                                id = rub.id,
                                                chapter = rub.chapter,
                                                rubricText = rub.rubricText,
                                                remedies = remMap,
                                                evaluationGrade = mGrade,
                                                symptomType = mType
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = null,
                                    tint = accent
                                )
                            }
                        }
                        if (rIdx < searchResults.lastIndex) {
                            IosHairlineDivider(isDark)
                        }
                    }
                }
            } else if (searchQuery.isNotBlank() && !isSearching) {
                Text("No matching rubrics", fontSize = 12.sp, color = muted, modifier = Modifier.padding(horizontal = 4.dp))
            }

            // Totality Rubrics Accordion
            var isTotalityExpanded by remember { mutableStateOf(true) }
            IosGroupedBox(isDark = isDark) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isTotalityExpanded = !isTotalityExpanded }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Totality Rubrics",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = iosText,
                                fontFamily = InterFontFamily
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${selectedRubrics.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }

                        Icon(
                            imageVector = if (isTotalityExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isTotalityExpanded) "Collapse" else "Expand",
                            tint = muted,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    AnimatedVisibility(visible = isTotalityExpanded) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            IosHairlineDivider(isDark)
                            if (selectedRubrics.isEmpty()) {
                                Text(
                                    text = "No rubrics selected",
                                    fontSize = 12.5.sp,
                                    color = muted,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedRubrics.forEach { rubric ->
                                        SelectedRubricControlRow(
                                            rubric = rubric,
                                            onUpdateRubric = onUpdateRubric,
                                            onRemove = { onRemoveRubric(rubric.id) },
                                            onPreviewClick = {
                                                coroutineScope.launch {
                                                    val rubEntity = repertoryRepository.getRubricById(rubric.id)
                                                    if (rubEntity != null) {
                                                        rubricForPreview = rubEntity
                                                    }
                                                }
                                            },
                                            isDark = isDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section A: Suggested Rubrics (Clean iPhone Card)
            AiSuggestedRubricsSectionA(
                formData = formData,
                repertoryType = repertoryType,
                repertoryRepository = repertoryRepository,
                selectedRubrics = selectedRubrics,
                onAddRubric = onAddRubric,
                onRemoveRubric = onRemoveRubric,
                onPreviewRubric = { rubricForPreview = it },
                isDark = isDark,
                isAcute = caseEntity?.caseType?.equals("ACUTE", ignoreCase = true) != false
            )

            // Quick Switch to Tab 1 (Results)
            if (selectedRubrics.isNotEmpty()) {
                Button(
                    onClick = { selectedTab = 1 },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("btn_switch_to_results")
                ) {
                    Text(
                        text = "View Results (${repertorizationResults.size} Remedies)",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            // ==================== TAB 1: RESULTS ====================
            if (selectedRubrics.isEmpty()) {
                IosGroupedBox(isDark = isDark) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "No rubrics selected",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = iosText
                        )
                        Button(
                            onClick = { selectedTab = 0 },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Select Rubrics", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                val filteredResults = remember(repertorizationResults, selectedPolarityFilter) {
                    if (selectedPolarityFilter == "ALL") {
                        repertorizationResults
                    } else {
                        repertorizationResults.filter {
                            RemedyRelationshipRepository.matchesPolarityFilter(it.abbreviation, selectedPolarityFilter)
                        }
                    }
                }

                // Compute Tied Groups
                val tiedGroups = remember(filteredResults) {
                    filteredResults.groupBy { it.score }.filter { it.value.size > 1 }
                }
                val activeElimCount = remember(selectedRubrics) {
                    selectedRubrics.count { it.isEliminating }
                }
                val accentTerracotta = accent
                val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
                val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
                val subtleText = if (isDark) CreamIvorySubtle else DarkBrownSubtle

                // 1. 3-Metric iOS Summary Strip (Rubrics | Remedies | Leading Rx)
                IosGroupedBox(isDark = isDark) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GridMetricCell(
                            value = "${selectedRubrics.size}",
                            label = "Rubrics",
                            valueColor = iosText,
                            labelColor = muted,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.width(0.6.dp).height(22.dp).background(iosHairlineColor(isDark)))
                        GridMetricCell(
                            value = "${filteredResults.size}",
                            label = if (selectedPolarityFilter == "ALL") "Remedies" else "Filtered",
                            valueColor = iosText,
                            labelColor = muted,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.width(0.6.dp).height(22.dp).background(iosHairlineColor(isDark)))
                        GridMetricCell(
                            value = filteredResults.firstOrNull()?.abbreviation?.uppercase() ?: "—",
                            label = "Leading Rx",
                            valueColor = accentTerracotta,
                            labelColor = muted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 2. Dual iOS Segmented Controls: (Kent Grid | Cards) + (Score | Coverage)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosSegmentedControl(
                        options = listOf("Kent Grid", "Cards"),
                        selectedIndex = resultViewMode,
                        onSelect = { resultViewMode = it },
                        isDark = isDark,
                        testTags = listOf("btn_view_kent_grid", "btn_view_ranked_cards"),
                        modifier = Modifier.weight(1f)
                    )
                    IosSegmentedControl(
                        options = listOf("Score", "Coverage"),
                        selectedIndex = if (sortByCoverage) 1 else 0,
                        onSelect = { onToggleSortByCoverage(it == 1) },
                        isDark = isDark,
                        accentSelectedText = true,
                        testTags = listOf("btn_sort_score", "btn_sort_coverage"),
                        modifier = Modifier.weight(1f)
                    )
                }

                    // 2b. Quick Thermal, Thirst & Laterality Filter Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "All Polarities",
                            "CHILLY" to "Chilly",
                            "HOT" to "Hot",
                            "THIRSTY" to "Thirsty",
                            "THIRSTLESS" to "Thirstless",
                            "LEFT" to "Left-Sided",
                            "RIGHT" to "Right-Sided"
                        ).forEach { (key, label) ->
                            val active = selectedPolarityFilter == key
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        0.8.dp,
                                        if (active) accentTerracotta else tableBorderColor,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedPolarityFilter = key },
                                color = if (active) accentTerracotta.copy(alpha = 0.14f) else pillBg
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) accentTerracotta else subtextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // 3. Active Eliminating Banner
                    if (activeElimCount > 0) {
                        val elimColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.8.dp, elimColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                            color = elimColor.copy(alpha = 0.11f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Eliminating ON ($activeElimCount) · ${filteredResults.size} matching remedies",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = elimColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(elimColor.copy(alpha = 0.16f))
                                        .clickable {
                                            selectedRubrics
                                                .filter { it.isEliminating }
                                                .forEach { onUpdateRubric(it.copy(isEliminating = false)) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Reset E", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = elimColor)
                                }
                            }
                        }
                    }

                    // Zero matches due to eliminating / polarity filters
                    if (filteredResults.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.8.dp, tableBorderColor, RoundedCornerShape(12.dp))
                                .padding(18.dp),
                            color = Color.Transparent
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        selectedPolarityFilter != "ALL" -> "No candidate remedies match the '$selectedPolarityFilter' filter."
                                        activeElimCount > 0 -> "No single remedy covers all selected Eliminating (E) rubrics."
                                        else -> "No remedies mapped for selected rubrics."
                                    },
                                    fontSize = 12.sp,
                                    color = subtextColor,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                if (selectedPolarityFilter != "ALL" || activeElimCount > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedPolarityFilter = "ALL"
                                            selectedRubrics
                                                .filter { it.isEliminating }
                                                .forEach { onUpdateRubric(it.copy(isEliminating = false)) }
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Reset Filters", fontSize = 11.5.sp, color = accentTerracotta)
                                    }
                                }
                            }
                        }
                    } else if (resultViewMode == 0) {
                        // ==================== VIEW A: CLASSICAL KENT GRID MATRIX ====================
                        val topGridRemedies = remember(filteredResults) { filteredResults.take(15) }
                        val activeInspect = topGridRemedies.firstOrNull {
                            it.abbreviation.equals(inspectedRemedyAbbr, ignoreCase = true)
                        } ?: topGridRemedies.first()

                        KentGridMatrixCard(
                            selectedRubrics = selectedRubrics,
                            topRemedies = topGridRemedies,
                            inspectedAbbr = activeInspect.abbreviation,
                            onSelectRemedy = { rem -> inspectedRemedyAbbr = rem.abbreviation },
                            isDark = isDark
                        )

                        // Top-2 Differential + Coverage Gap Indicator
                        val missingRubrics = remember(activeInspect, selectedRubrics) {
                            selectedRubrics.filter { (activeInspect.gradeBreakdown[it.id] ?: 0) == 0 }
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.8.dp, tableBorderColor, RoundedCornerShape(12.dp)),
                            color = pillBg
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (topGridRemedies.size >= 2) {
                                    val r1 = topGridRemedies[0]
                                    val r2 = topGridRemedies[1]
                                    val leadDiff = r1.score - r2.score
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Differential: #1 ${r1.abbreviation.uppercase()} vs #2 ${r2.abbreviation.uppercase()}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        Text(
                                            text = if (leadDiff > 0) "+$leadDiff pts lead" else "Tied at ${r1.score}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentSage
                                        )
                                    }
                                }

                                if (missingRubrics.isEmpty()) {
                                    Text(
                                        text = "✓ ${activeInspect.abbreviation.uppercase()} covers all ${selectedRubrics.size} selected rubrics",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentSage
                                    )
                                } else {
                                    Text(
                                        text = "Missing in ${activeInspect.abbreviation.uppercase()}: ${missingRubrics.take(2).joinToString("; ") { "${it.chapter}: ${it.rubricText.take(26)}" }}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFD97724),
                                        maxLines = 2
                                    )
                                }
                            }
                        }

                        // Quick Remedy Inspect & Boericke MM Card
                        val inspectRank = topGridRemedies.indexOfFirst { it.abbreviation == activeInspect.abbreviation } + 1
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, accentTerracotta.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                            color = cardBg
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#$inspectRank ${activeInspect.fullName.ifBlank { activeInspect.abbreviation.uppercase() }}",
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${activeInspect.abbreviation.uppercase()} · Score ${activeInspect.score} · Coverage ${activeInspect.coverage}/${selectedRubrics.size}",
                                            fontSize = 11.5.sp,
                                            color = subtextColor
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            viewingMateriaMedicaRemedy = activeInspect.abbreviation
                                            viewingMateriaMedicaFullName = activeInspect.fullName
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(14.dp), tint = accentTerracotta)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Materia Medica", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = accentTerracotta, maxLines = 1, softWrap = false)
                                    }

                                    if (topGridRemedies.size >= 2) {
                                        val other = topGridRemedies.firstOrNull { it.abbreviation != activeInspect.abbreviation }
                                        if (other != null) {
                                            Button(
                                                onClick = { differentiationPair = Pair(activeInspect, other) },
                                                colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Differentiate", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // ==================== VIEW B: RANKED CARDS (Preserved + Upgraded) ====================
                    // TIE GROUP Clean Summary Card (Matching Reference Design)
                    if (tiedGroups.isNotEmpty() && filteredResults.isNotEmpty()) {
                        val highestTiedScore = tiedGroups.keys.maxOrNull() ?: 0
                        val highestTiedGroup = tiedGroups[highestTiedScore] ?: emptyList()
                        if (highestTiedGroup.size >= 2) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        1.dp,
                                        if (isDark) Color(0x1FFFFFFF) else Color(0x14000000),
                                        RoundedCornerShape(16.dp)
                                    ),
                                color = if (isDark) Color(0x2A401E17) else Color(0x14B5502F),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isDark) TerracottaLight.copy(alpha = 0.2f) else TerracottaPrimary.copy(alpha = 0.15f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "TIE GROUP",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.2.sp,
                                                color = if (isDark) TerracottaLight else TerracottaPrimary
                                            )
                                        }

                                        Text(
                                            text = "Grade ${highestTiedGroup.firstOrNull()?.gradeBreakdown?.values?.maxOrNull() ?: 3}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) TerracottaLight else TerracottaPrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "${highestTiedGroup.size} remedies at $highestTiedScore pts",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = textColor
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "— View all ${highestTiedGroup.size} remedies →",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) TerracottaLight else TerracottaPrimary,
                                            modifier = Modifier
                                                .clickable { viewingTiedGroupDialog = highestTiedGroup }
                                                .padding(vertical = 4.dp)
                                        )

                                        Button(
                                            onClick = {
                                                differentiationPair = Pair(highestTiedGroup[0], highestTiedGroup[1])
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Differentiate",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section Title
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REMEDY RANKINGS (${if (sortByCoverage) "BY COVERAGE" else "BY SCORE"})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                            color = if (isDark) TerracottaLight else TerracottaPrimary,
                            fontFamily = InterFontFamily
                        )
                        Text(
                            text = "${filteredResults.size} candidates",
                            fontSize = 11.5.sp,
                            color = subtextColor
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            filteredResults.take(15).forEachIndexed { index, rem ->
                                val isTop3 = index < 3
                                val isTied = tiedGroups.containsKey(rem.score)
                                val isExpanded = expandedRemedies.contains(rem.abbreviation)
                                val otherTiedRemedy = if (isTied) {
                                    tiedGroups[rem.score]?.firstOrNull { it.abbreviation != rem.abbreviation }
                                } else {
                                    val targetIdx = if (index == 0 && filteredResults.size > 1) 1 else 0
                                    filteredResults.getOrNull(targetIdx)
                                }
                                val maxGrade = rem.gradeBreakdown.values.maxOrNull() ?: 1

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(
                                            1.dp,
                                            if (isTop3) (if (isDark) TerracottaLight.copy(alpha = 0.45f) else TerracottaPrimary.copy(alpha = 0.35f))
                                            else tableBorderColor,
                                            RoundedCornerShape(16.dp)
                                        ),
                                    color = if (isDark) DarkGlassSurface else LightGlassSurface,
                                    shape = RoundedCornerShape(16.dp),
                                    shadowElevation = 0.dp
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        // Row 1: Rank, Remedy Abbreviation, Grade Badge
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "#${index + 1}",
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = if (isDark) TerracottaLight else TerracottaPrimary
                                                )
                                                Text(
                                                    text = rem.abbreviation.uppercase(),
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 18.sp,
                                                    color = textColor
                                                )
                                            }

                                            // Grade Pill (supports 1..4 for Boger BBCR as well as 1..3 Kent)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(
                                                        when {
                                                            maxGrade >= 4 -> if (isDark) Color(0x3AD4AF37) else Color(0x28D4AF37)
                                                            maxGrade == 3 -> if (isDark) Color(0x33B5502F) else Color(0x20B5502F)
                                                            maxGrade == 2 -> if (isDark) Color(0x334A6B56) else Color(0x204A6B56)
                                                            else -> if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                                                        }
                                                    )
                                                    .border(
                                                        1.dp,
                                                        when {
                                                            maxGrade >= 4 -> Color(0xFFD4AF37)
                                                            maxGrade == 3 -> if (isDark) TerracottaLight else TerracottaPrimary
                                                            maxGrade == 2 -> if (isDark) SageGreenLight else SageGreenPrimary
                                                            else -> tableBorderColor
                                                        },
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
                                            ) {
                                                Text(
                                                    text = "Grade $maxGrade",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        maxGrade >= 4 -> if (isDark) Color(0xFFFFD54F) else Color(0xFF8C6200)
                                                        maxGrade == 3 -> if (isDark) TerracottaLight else TerracottaPrimary
                                                        maxGrade == 2 -> if (isDark) SageGreenLight else SageGreenPrimary
                                                        else -> subtextColor
                                                    }
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(3.dp))

                                        // Row 2: Full Latin Remedy Name
                                        Text(
                                            text = rem.fullName.ifBlank { rem.abbreviation.uppercase() },
                                            fontSize = 13.sp,
                                            color = subtextColor
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        // Row 3: Score & Coverage with proper hierarchy
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "SCORE",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.2.sp,
                                                    color = subtextColor
                                                )
                                                Text(
                                                    text = "${rem.score}",
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 21.sp,
                                                    color = if (isTop3) (if (isDark) TerracottaLight else TerracottaPrimary) else textColor
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(36.dp))

                                            Column {
                                                Text(
                                                    text = "COVERAGE",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.2.sp,
                                                    color = subtextColor
                                                )
                                                Text(
                                                    text = "${rem.coverage}/${selectedRubrics.size}",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = textColor
                                                )
                                            }

                                            Spacer(modifier = Modifier.weight(1f))

                                            IconButton(
                                                onClick = {
                                                    viewingMateriaMedicaRemedy = rem.abbreviation
                                                    viewingMateriaMedicaFullName = rem.fullName
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowForward,
                                                    contentDescription = "View Materia Medica",
                                                    tint = subtextColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        // Row 4: Action Buttons (FlowRow preventing narrow vertical wraps)
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Why this remedy? Toggle
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(1.dp, if (isExpanded) TerracottaPrimary else tableBorderColor, RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        expandedRemedies = if (isExpanded) {
                                                            expandedRemedies - rem.abbreviation
                                                        } else {
                                                            expandedRemedies + rem.abbreviation
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                color = if (isExpanded) (if (isDark) Color(0x33B5502F) else Color(0x18B5502F)) else Color.Transparent
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "Why this remedy?",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isExpanded) (if (isDark) TerracottaLight else TerracottaPrimary) else textColor,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                        contentDescription = null,
                                                        tint = if (isExpanded) (if (isDark) TerracottaLight else TerracottaPrimary) else subtextColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }

                                            // Materia Medica Action Button
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(1.dp, if (isDark) Color(0x66D4AF37) else Color(0x44B8860B), RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        viewingMateriaMedicaRemedy = rem.abbreviation
                                                        viewingMateriaMedicaFullName = rem.fullName
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                color = if (isDark) Color(0x22D4AF37) else Color(0x12D4AF37)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.AutoStories,
                                                        contentDescription = null,
                                                        tint = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Materia Medica",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }

                                            // Differentiate Button — Single-line guaranteed, never wraps vertically!
                                            if (otherTiedRemedy != null) {
                                                Surface(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .border(
                                                            1.dp,
                                                            if (isTied) (if (isDark) TerracottaLight else TerracottaPrimary) else tableBorderColor,
                                                            RoundedCornerShape(8.dp)
                                                        )
                                                        .clickable {
                                                            differentiationPair = Pair(rem, otherTiedRemedy)
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    color = if (isTied) (if (isDark) Color(0x2A401E17) else Color(0x18B5502F)) else Color.Transparent
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CompareArrows,
                                                            contentDescription = null,
                                                            tint = if (isTied) (if (isDark) TerracottaLight else TerracottaPrimary) else subtextColor,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = "Differentiate",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isTied) (if (isDark) TerracottaLight else TerracottaPrimary) else textColor,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Expandable "Why this remedy?" section
                                        AnimatedVisibility(
                                            visible = isExpanded,
                                            enter = expandVertically() + fadeIn(),
                                            exit = shrinkVertically() + fadeOut()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 12.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                val matchedRubrics = selectedRubrics.filter { (rem.gradeBreakdown[it.id] ?: 0) > 0 }
                                                val unmatchedRubrics = selectedRubrics.filter { (rem.gradeBreakdown[it.id] ?: 0) == 0 }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "MATCHED RUBRICS (${matchedRubrics.size})",
                                                        fontFamily = InterFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        letterSpacing = 0.2.sp,
                                                        color = if (isDark) TerracottaLight else TerracottaPrimary
                                                    )
                                                    Text(
                                                        text = "${rem.score} pts total",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = subtextColor
                                                    )
                                                }

                                                if (matchedRubrics.isEmpty()) {
                                                    Text(
                                                        text = "No rubrics in this case contain this remedy.",
                                                        fontSize = 11.sp,
                                                        color = subtextColor
                                                    )
                                                } else {
                                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        matchedRubrics.forEach { rubric ->
                                                            val grade = rem.gradeBreakdown[rubric.id] ?: 1
                                                            val weightedPts = grade * rubric.weight
                                                            val gradeBadgeColor = when {
                                                                grade >= 4 -> Color(0xFFB8860B)
                                                                grade == 3 -> Color(0xFFD32F2F)
                                                                grade == 2 -> if (isDark) TerracottaLight else TerracottaPrimary
                                                                else -> if (isDark) Color(0xFFAAAAAA) else Color(0xFF666666)
                                                            }
                                                            val gradeLabel = if (rubric.weight > 1) {
                                                                "Gr $grade × ${rubric.weight} = $weightedPts pts"
                                                            } else {
                                                                when {
                                                                    grade >= 4 -> "Grade 4 (4 pts) · Capital"
                                                                    grade == 3 -> "Grade 3 (3 pts) · Keynote"
                                                                    grade == 2 -> "Grade 2 (2 pts) · Moderate"
                                                                    else -> "Grade 1 (1 pt) · Plain"
                                                                }
                                                            }

                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(if (isDark) Color(0x14FFFFFF) else Color(0x08000000))
                                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = "${rubric.chapter.uppercase()} › ${rubric.rubricText}",
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = if (grade == 3) FontWeight.Bold else FontWeight.Medium,
                                                                        color = textColor
                                                                    )
                                                                }
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                                Box(
                                                                    modifier = Modifier
                                                                        .clip(RoundedCornerShape(4.dp))
                                                                        .background(gradeBadgeColor.copy(alpha = 0.16f))
                                                                        .border(1.dp, gradeBadgeColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                                ) {
                                                                    Text(
                                                                        text = gradeLabel,
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = gradeBadgeColor
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                if (unmatchedRubrics.isNotEmpty()) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Info,
                                                            contentDescription = null,
                                                            tint = subtextColor,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Unmatched: ${unmatchedRubrics.joinToString("; ") { it.rubricText.take(30) }}",
                                                            fontSize = 11.sp,
                                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                                            color = subtextColor,
                                                            maxLines = 2
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    // Repertory Browse Dialog
    if (showBrowseDialog) {
        RepertoryBrowseDialog(
            onDismiss = { showBrowseDialog = false },
            selectedRubrics = selectedRubrics,
            onAddRubric = { added ->
                val (mGrade, mType) = KentHierarchyHelper.matchEvaluationForRubric(
                    added.chapter,
                    added.rubricText,
                    formData?.symptomEvaluationList.orEmpty(),
                    formData?.symptomAnalysisList.orEmpty()
                )
                onAddRubric(added.copy(evaluationGrade = mGrade, symptomType = mType))
            },
            onRemoveRubric = onRemoveRubric,
            repertoryRepository = repertoryRepository,
            materiaMedicaRepository = materiaMedicaRepository,
            isDark = isDark,
            repertoryType = repertoryType
        )
    }

    // Rubric Remedies Preview Dialog
    rubricForPreview?.let { rub ->
        val isSelected = selectedRubrics.any { it.id == rub.id }
        RubricDetailDialog(
            rubricText = rub.rubricText,
            chapter = rub.chapter,
            remediesJson = rub.remediesJson,
            isSelected = isSelected,
            onToggleSelect = {
                if (isSelected) {
                    onRemoveRubric(rub.id)
                } else {
                    val remMap = RepertoryRepository.parseRubricRemedies(rub.remediesJson)
                    val (mGrade, mType) = KentHierarchyHelper.matchEvaluationForRubric(
                        rub.chapter,
                        rub.rubricText,
                        formData?.symptomEvaluationList.orEmpty(),
                        formData?.symptomAnalysisList.orEmpty()
                    )
                    onAddRubric(
                        SelectedRubric(
                            id = rub.id,
                            chapter = rub.chapter,
                            rubricText = rub.rubricText,
                            remedies = remMap,
                            evaluationGrade = mGrade,
                            symptomType = mType
                        )
                    )
                }
            },
            onDismiss = { rubricForPreview = null },
            repertoryRepository = repertoryRepository,
            onOpenMateriaMedica = { abbr ->
                viewingMateriaMedicaRemedy = abbr
            },
            isDark = isDark
        )
    }

    // Remedy Differentiation Dialog (Tie-Breaking & Comparative Matrix)
    differentiationPair?.let { (rem1, rem2) ->
        RemedyDifferentiationDialog(
            initialRemedy1 = rem1,
            initialRemedy2 = rem2,
            allCandidates = repertorizationResults.take(15),
            selectedRubrics = selectedRubrics,
            onDismiss = { differentiationPair = null },
            materiaMedicaRepository = materiaMedicaRepository,
            caseEntity = caseEntity,
            isDark = isDark
        )
    }

    // Direct Materia Medica Viewer Dialog from active repertorization
    if (viewingMateriaMedicaRemedy != null && materiaMedicaRepository != null) {
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingMateriaMedicaRemedy!!,
            initialFullName = viewingMateriaMedicaFullName,
            selectedRubrics = selectedRubrics,
            caseEntity = caseEntity,
            materiaMedicaRepository = materiaMedicaRepository,
            onDismiss = {
                viewingMateriaMedicaRemedy = null
                viewingMateriaMedicaFullName = null
            },
            isDark = isDark
        )
    }

    // Tied Group Remedies Dialog
    viewingTiedGroupDialog?.let { tiedList ->
        TiedGroupListDialog(
            remedies = tiedList,
            score = tiedList.firstOrNull()?.score ?: 0,
            onDismiss = { viewingTiedGroupDialog = null },
            onSelectRemedy = { rem ->
                viewingTiedGroupDialog = null
                val other = tiedList.firstOrNull { it.abbreviation != rem.abbreviation }
                if (other != null) {
                    differentiationPair = Pair(rem, other)
                }
            },
            onOpenMateriaMedica = { abbr, full ->
                viewingTiedGroupDialog = null
                viewingMateriaMedicaRemedy = abbr
                viewingMateriaMedicaFullName = full
            },
            isDark = isDark
        )
    }
}

@Composable
private fun GridMetricCell(
    value: String,
    label: String,
    valueColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = valueColor,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = TABULAR_NUMS)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SelectedRubricControlRow(
    rubric: SelectedRubric,
    onUpdateRubric: (SelectedRubric) -> Unit,
    onRemove: () -> Unit,
    onPreviewClick: () -> Unit,
    isDark: Boolean
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val elimColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onPreviewClick() },
        color = cardBg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rubric.chapter.uppercase(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentTerracotta
                    )
                    Text(
                        text = rubric.rubricText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(pillBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = rubric.shortType,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = subtextColor
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove rubric",
                        tint = subtextColor,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onRemove() }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // + / ++ / +++ Weight Toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pillBg)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("+", "++", "+++").forEach { g ->
                        val isSel = rubric.evaluationGrade == g
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) accentTerracotta else Color.Transparent)
                                .clickable { onUpdateRubric(rubric.copy(evaluationGrade = g)) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = g,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color.White else subtextColor
                            )
                        }
                    }
                }

                // Eliminating ("E") Toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (rubric.isEliminating) elimColor.copy(alpha = 0.14f) else pillBg)
                        .border(
                            0.8.dp,
                            if (rubric.isEliminating) elimColor else borderColor,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onUpdateRubric(rubric.copy(isEliminating = !rubric.isEliminating)) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (rubric.isEliminating) "E · ON" else "E",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (rubric.isEliminating) elimColor else subtextColor
                    )
                }
            }
        }
    }
}

