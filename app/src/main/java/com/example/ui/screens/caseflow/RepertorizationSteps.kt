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
                val targetChaps = liveAiSuggester.getTargetChaptersForCategory(cat, phrase)
                val results = if (targetChaps.isNotEmpty()) {
                    repertoryRepository.searchRubricsInChapters(targetChaps, phrase, limit = 15)
                } else {
                    repertoryRepository.searchRubrics(phrase, formData.repertoryType)
                }
                for (rub in results) {
                    val (passes, _) = liveAiSuggester.verifyCandidateClinicalMatchLocal(phrase, cat, rub)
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

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Totality of symptoms",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isDark) TerracottaLight else TerracottaPrimary
            )
            Text(
                text = "Auto-synthesized from analyzed and evaluated symptoms into a characteristic totality. You can edit, re-order, or add characteristic notes manually.",
                fontSize = 12.sp,
                color = subtextColor
            )

            ClinicalTextField(
                label = "Numbered totality synthesis *",
                value = formData.totalityNotes,
                onValueChange = { onUpdateForm(formData.copy(totalityNotes = it)) },
                placeholder = "1. Characteristic mental generals...\n2. Physical generals & modalities...\n3. Characteristic particular symptoms...",
                minLines = 8,
                testTag = "input_totality_notes",
                isDark = isDark
            )

            // Live Rubric Suggestions Card
            if (liveSuggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0x33B5502F) else Color(0x18B5502F))
                        .border(1.dp, if (isDark) TerracottaLight.copy(alpha = 0.4f) else TerracottaPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    color = Color.Transparent
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = if (isDark) TerracottaLight else TerracottaPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Suggested rubrics from totality (tap to add)",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = if (isDark) TerracottaLight else TerracottaPrimary
                            )
                        }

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
                                            tint = if (isSelected) Color.White else (if (isDark) TerracottaLight else TerracottaPrimary),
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
    var clarificationInputs by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var reanalysingIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val coroutineScope = rememberCoroutineScope()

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

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                1.dp,
                if (isDark) accentColor.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.35f),
                RoundedCornerShape(14.dp)
            ),
        color = if (isDark) Color(0x1CB5502F) else Color(0x0EB5502F)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isSectionExpanded = !isSectionExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "AI Suggested Rubrics",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                                fontFamily = InterFontFamily
                            )
                            if (symptomGroups != null && symptomGroups!!.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accentColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = detectedSourceMode.label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Mapped to totality & ranked by Kent confidence",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = subtextColor
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (topUnselectedPairs.isNotEmpty() && !isLoading) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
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
                                .testTag("btn_add_all_top1_ai"),
                            color = accentColor,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Add #1 (${topUnselectedPairs.size})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(
                        onClick = { refreshTrigger++ },
                        modifier = Modifier.size(28.dp).testTag("btn_refresh_ai_rubrics")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-analyze totality",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isSectionExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isSectionExpanded) "Collapse" else "Expand",
                        tint = subtextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isSectionExpanded) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isLoading) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = accentColor
                            )
                            Text(
                                text = "Interpreting totality symptoms & querying candidate rubrics...",
                                fontSize = 11.sp,
                                color = subtextColor,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    } else if (symptomGroups == null || symptomGroups!!.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, tableBorderColor, RoundedCornerShape(8.dp)),
                            color = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "No totality symptoms recorded yet.",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor
                                )
                                Text(
                                    text = "Record evaluated symptoms in the Totality of Symptoms step (${if (isAcute) "Step 16" else "Step 22"}) to generate Section A rubric suggestions here.",
                                    fontSize = 11.5.sp,
                                    color = subtextColor
                                )
                            }
                        }
                    } else {
                        // Render each symptom as a separate group
                        symptomGroups!!.forEach { group ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, tableBorderColor, RoundedCornerShape(8.dp)),
                                color = if (isDark) Color(0x1E000000) else Color(0x14FFFFFF)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    // Symptom Group Header
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                color = accentColor.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "Symptom ${group.symptomIndex}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = group.symptomText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (group.clarificationUsed != null) {
                                                Surface(
                                                    color = accentColor.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(3.dp)
                                                ) {
                                                    Text(
                                                        text = "Clarified",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentColor,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = if (group.isAmbiguous) "Needs detail" else "${group.candidates.size}/3",
                                            fontSize = 11.sp,
                                            fontWeight = if (group.isAmbiguous) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (group.isAmbiguous) (if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)) else subtextColor,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }

                                    if (group.isAmbiguous || group.candidates.isEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (group.isAmbiguous) {
                                                Surface(
                                                    color = if (isDark) Color(0x2BFFB74D) else Color(0x18F57F17),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(0.8.dp, if (isDark) Color(0x88FFB74D) else Color(0x66F57F17)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.HelpOutline,
                                                                contentDescription = null,
                                                                tint = if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706),
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Text(
                                                                text = "Clarification Needed",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
                                                            )
                                                            if (group.normalizedEnglish.isNotBlank() && !group.normalizedEnglish.equals(group.symptomText, ignoreCase = true)) {
                                                                Surface(
                                                                    color = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant,
                                                                    shape = RoundedCornerShape(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "Clinical: ${group.normalizedEnglish}",
                                                                        fontSize = 11.sp,
                                                                        color = textColor,
                                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        Text(
                                                            text = group.clarifyingQuestion ?: "I couldn’t understand this symptom clearly. Please explain it in more detail.",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = textColor,
                                                            lineHeight = 14.sp
                                                        )

                                                        if (group.clarificationOptions.isNotEmpty()) {
                                                            Text(
                                                                text = "Tap to choose interpretation:",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = subtextColor
                                                            )
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                modifier = Modifier.fillMaxWidth()
                                                            ) {
                                                                group.clarificationOptions.forEach { opt ->
                                                                    Surface(
                                                                        color = if (isDark) Color(0x33B5502F) else Color(0x18B5502F),
                                                                        shape = RoundedCornerShape(12.dp),
                                                                        border = BorderStroke(0.7.dp, accentColor),
                                                                        modifier = Modifier.clickable {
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
                                                                                } catch (e: Exception) {
                                                                                    android.util.Log.e("RepertorizationSteps", "Option select failed: ${e.message}")
                                                                                } finally {
                                                                                    reanalysingIndices = reanalysingIndices - group.symptomIndex
                                                                                }
                                                                            }
                                                                        }
                                                                    ) {
                                                                        Text(
                                                                            text = opt.label,
                                                                            fontSize = 11.5.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = accentColor,
                                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                Surface(
                                                    color = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant,
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(0.6.dp, tableBorderColor),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Info,
                                                            contentDescription = null,
                                                            tint = subtextColor,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = group.note ?: "No suitable matching rubric found.",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = subtextColor,
                                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                                        )
                                                    }
                                                }
                                            }

                                            // Text input box for user clarification in English, Hindi, Gujarati, or Hinglish
                                            val currentClarification = clarificationInputs[group.symptomIndex] ?: ""
                                            val isReanalysing = reanalysingIndices.contains(group.symptomIndex)

                                            OutlinedTextField(
                                                value = currentClarification,
                                                onValueChange = { newVal ->
                                                    clarificationInputs = clarificationInputs + (group.symptomIndex to newVal)
                                                },
                                                placeholder = {
                                                    Text(
                                                        text = "Clarify the symptom in plain clinical English (e.g. throbbing headache worse in sun, nausea after cold drinks)...",
                                                        fontSize = 11.sp,
                                                        color = subtextColor
                                                    )
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("input_clarify_symptom_${group.symptomIndex}"),
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = textColor),
                                                singleLine = false,
                                                maxLines = 2,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = accentColor,
                                                    unfocusedBorderColor = tableBorderColor,
                                                    focusedTextColor = textColor,
                                                    unfocusedTextColor = textColor,
                                                    cursorColor = accentColor
                                                )
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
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
                                                                } catch (e: Exception) {
                                                                    android.util.Log.e("RepertorizationSteps", "Re-analyse symptom failed: ${e.message}")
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
                                                        Text("Re-analysing...", fontSize = 11.sp, color = Color.White)
                                                    } else {
                                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(11.dp), tint = Color.White)
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text("Re-analyse Symptom", fontSize = 11.sp, color = Color.White)
                                                    }
                                                }
                                            }

                                            // Interactive recovery options when no candidates were found
                                            if (!group.isAmbiguous && group.candidates.isEmpty()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .border(0.8.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                            .clickable {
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
                                                            },
                                                        color = accentColor.copy(alpha = 0.1f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "Broaden Search",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = accentColor,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                    Surface(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .border(0.8.dp, tableBorderColor, RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                coroutineScope.launch {
                                                                    reanalysingIndices = reanalysingIndices + group.symptomIndex
                                                                    try {
                                                                        val updatedGroup = aiSuggester.generateCandidatesForSymptom(
                                                                            symptomIndex = group.symptomIndex,
                                                                            symptomText = group.symptomText,
                                                                            repertoryType = repertoryType,
                                                                            clarification = currentClarification,
                                                                            category = group.category,
                                                                            forcedChapterOverride = listOf("GENERALITIES")
                                                                        )
                                                                        symptomGroups = symptomGroups?.map {
                                                                            if (it.symptomIndex == group.symptomIndex) updatedGroup else it
                                                                        }
                                                                    } finally {
                                                                        reanalysingIndices = reanalysingIndices - group.symptomIndex
                                                                    }
                                                                }
                                                            },
                                                        color = Color.Transparent,
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "Try Generalities",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = textColor,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            group.candidates.forEach { candidate ->
                                                val isSelected = selectedRubrics.any { it.id == candidate.rubric.id }
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .border(
                                                            width = if (isSelected) 1.5.dp else 0.8.dp,
                                                            color = if (isSelected) accentColor else tableBorderColor,
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                        .background(
                                                            if (isSelected) accentColor.copy(alpha = 0.15f)
                                                            else if (isDark) Color(0x18FFFFFF)
                                                            else Color(0x0C000000)
                                                        )
                                                        .clickable { onPreviewRubric(candidate.rubric) }
                                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                                    color = Color.Transparent
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        // Candidate rank label + visual AI confidence meter + percentage
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                modifier = Modifier.weight(1f, fill = false)
                                                            ) {
                                                                val rankBadgeColor = when (candidate.rank) {
                                                                    1 -> if (isDark) Color(0xFFFFD54F) else Color(0xFFD97706)
                                                                    2 -> if (isDark) Color(0xFFCFD8DC) else Color(0xFF546E7A)
                                                                    else -> if (isDark) Color(0xFFEF5350) else Color(0xFFC62828) // 3rd candidate is Red
                                                                }
                                                                val rankPrefix = "#${candidate.rank}"
                                                                Text(
                                                                    text = "$rankPrefix · ${candidate.rankLabel}",
                                                                    fontSize = 11.5.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = rankBadgeColor,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }

                                                            // Visual AI Confidence Meter Bar & Percentage (compact & self-contained pill)
                                                            val meterColor = when {
                                                                candidate.rank == 3 || candidate.confidencePercent < 75 -> if (isDark) Color(0xFFEF5350) else Color(0xFFC62828) // 3rd candidate / <75% is Red
                                                                candidate.confidencePercent >= 90 -> if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                                                                candidate.confidencePercent >= 80 -> if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
                                                                else -> if (isDark) Color(0xFFEF5350) else Color(0xFFC62828)
                                                            }

                                                            Surface(
                                                                color = meterColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                                                shape = RoundedCornerShape(10.dp),
                                                                border = BorderStroke(0.6.dp, meterColor.copy(alpha = 0.45f))
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                ) {
                                                                    // Mini visual progress meter bar
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .width(26.dp)
                                                                            .height(4.dp)
                                                                            .clip(RoundedCornerShape(2.dp))
                                                                            .background(if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                                                                    ) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .fillMaxHeight()
                                                                                .fillMaxWidth(fraction = (candidate.confidencePercent / 100f).coerceIn(0f, 1f))
                                                                                .background(meterColor)
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = "${candidate.confidencePercent}%",
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = meterColor
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        // Rubric Text (Canonical Chapter + Exact Rubric Text)
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = candidate.rubric.chapter.uppercase(),
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = accentColor
                                                                )
                                                                Text(
                                                                    text = candidate.rubric.rubricText,
                                                                    fontSize = 11.5.sp,
                                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                    color = textColor,
                                                                    lineHeight = 14.sp
                                                                )
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                    modifier = Modifier.padding(top = 2.dp)
                                                                ) {
                                                                    Surface(
                                                                        color = if (isDark) Color(0x2B401E17) else Color(0x14B5502F),
                                                                        shape = RoundedCornerShape(3.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = candidate.relevanceGrade,
                                                                            fontSize = 11.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = accentColor,
                                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                                        )
                                                                    }
                                                                    val cleanExp = candidate.explanation
                                                                        .replace("(?i)verified against local database schema based on key symptom terminology\\.?".toRegex(), "")
                                                                        .replace("(?i)verified against local database.*".toRegex(), "")
                                                                        .replace("(?i)found in database".toRegex(), "")
                                                                        .trim()
                                                                    if (cleanExp.isNotBlank()) {
                                                                        Text(
                                                                            text = cleanExp,
                                                                            fontSize = 11.sp,
                                                                            lineHeight = 14.sp,
                                                                            color = subtextColor,
                                                                            maxLines = 2,
                                                                            overflow = TextOverflow.Ellipsis,
                                                                            modifier = Modifier.weight(1f, fill = false)
                                                                        )
                                                                    }
                                                                }
                                                            }

                                                            Spacer(modifier = Modifier.width(6.dp))

                                                            // Toggle Selection Pill (Comfortable padding, never clipped)
                                                            if (isSelected) {
                                                                Surface(
                                                                    modifier = Modifier
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                        .clickable { onRemoveRubric(candidate.rubric.id) }
                                                                        .testTag("btn_deselect_rubric_${candidate.rubric.id}"),
                                                                    color = accentColor,
                                                                    shape = RoundedCornerShape(8.dp)
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                    ) {
                                                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color.White)
                                                                        Text("Selected", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                                                                    }
                                                                }
                                                            } else {
                                                                Surface(
                                                                    modifier = Modifier
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                        .border(0.8.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                                                        .clickable {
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
                                                                        .testTag("btn_select_rubric_${candidate.rubric.id}"),
                                                                    color = Color.Transparent,
                                                                    shape = RoundedCornerShape(8.dp)
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                    ) {
                                                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp), tint = accentColor)
                                                                        Text("Select", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1)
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

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Tab Selector: Tab 0 = Select Rubrics, Tab 1 = Results
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = if (isDark) TerracottaLight else TerracottaPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = if (isDark) TerracottaLight else TerracottaPrimary,
                        height = 2.dp
                    )
                },
                divider = {
                    HorizontalDivider(
                        color = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant,
                        thickness = 0.8.dp
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Rubrics (${selectedRubrics.size})",
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    },
                    selectedContentColor = if (isDark) TerracottaLight else TerracottaPrimary,
                    unselectedContentColor = subtextColor,
                    modifier = Modifier.testTag("tab_select_rubrics")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Results (${repertorizationResults.size})",
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    },
                    selectedContentColor = if (isDark) TerracottaLight else TerracottaPrimary,
                    unselectedContentColor = subtextColor,
                    modifier = Modifier.testTag("tab_results")
                )
            }

            if (selectedTab == 0) {
                // ==================== TAB 0: SELECT RUBRICS ====================
                // Header Row with Repertory Stats and Browse Repertory button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = RepertoryRepository.repertoryDisplayTitle(repertoryType),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (isDark) TerracottaLight else TerracottaPrimary
                        )
                        Text(
                            text = "$effectiveRubricCount rubrics · $dynamicChapterCount chapters · $effectiveRemedyCount remedies",
                            fontSize = 11.sp,
                            color = subtextColor
                        )
                    }

                    Button(
                        onClick = { showBrowseDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("btn_browse_repertory")
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Browse Chapters", fontSize = 12.sp)
                    }
                }

                // Totality Accordion (Part 9)
                var isTotalityExpanded by remember { mutableStateOf(true) }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, if (isDark) Color(0x1FFFFFFF) else Color(0x14000000), RoundedCornerShape(12.dp)),
                    color = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isTotalityExpanded = !isTotalityExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Totality rubrics",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) TerracottaLight else TerracottaPrimary,
                                    fontFamily = InterFontFamily
                                )
                                Surface(
                                    color = if (isDark) Color(0x2B401E17) else Color(0x14B5502F),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${selectedRubrics.size} rubrics",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) TerracottaLight else TerracottaPrimary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Immediate recalculation active",
                                    fontSize = 11.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = subtextColor
                                )
                                Icon(
                                    imageVector = if (isTotalityExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isTotalityExpanded) "Collapse" else "Expand",
                                    tint = subtextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = isTotalityExpanded) {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                if (selectedRubrics.isEmpty()) {
                                    Text(
                                        text = "No rubrics selected yet. Search below or tap 'Browse Chapters' to add rubrics from Kent's Repertory.",
                                        fontSize = 11.5.sp,
                                        color = subtextColor,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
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

                Spacer(modifier = Modifier.height(6.dp))

                // Search Bar for Full Repertory Database
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by keywords or symptoms (e.g. 'fear dark', 'ringworm', 'bursting')...", fontSize = 12.5.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subtextColor) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = subtextColor)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerracottaPrimary,
                        unfocusedBorderColor = tableBorderColor,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_search_rubrics")
                )

                // Search Results Dropdown / List with Highlighting
                if (isSearching) {
                    Text("Searching entire repertory...", fontSize = 11.5.sp, color = subtextColor)
                } else if (searchResults.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, tableBorderColor, RoundedCornerShape(12.dp))
                            .background(if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                            .padding(8.dp),
                        color = Color.Transparent
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            searchResults.forEach { rub ->
                                val isSelected = selectedRubrics.any { it.id == rub.id }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) TerracottaPrimary.copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable { rubricForPreview = rub }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    color = Color.Transparent
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            HighlightedRubricText(
                                                text = rub.chapter.uppercase(),
                                                query = searchQuery,
                                                baseColor = if (isDark) TerracottaLight else TerracottaPrimary,
                                                highlightColor = if (isDark) Color(0xFFFFCC80) else Color(0xFFBF360C),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            HighlightedRubricText(
                                                text = rub.rubricText,
                                                query = searchQuery,
                                                baseColor = textColor,
                                                highlightColor = if (isDark) TerracottaLight else TerracottaPrimary,
                                                fontSize = 12.5.sp,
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
                                                imageVector = if (isSelected) Icons.Default.Close else Icons.Default.Add,
                                                contentDescription = null,
                                                tint = if (isSelected) Color(0xFFE53935) else (if (isDark) TerracottaLight else TerracottaPrimary)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (searchQuery.isNotBlank() && !isSearching) {
                    Text("No rubrics found matching '$searchQuery'. Try a broader keyword or browse chapters.", fontSize = 11.5.sp, color = subtextColor)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Section A: AI-Suggested Rubrics (According to Totality of Symptoms)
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { selectedTab = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_switch_to_results")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("View Repertorization Results (${repertorizationResults.size} Remedies)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                // ==================== TAB 1: RESULTS ====================
                if (selectedRubrics.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, tableBorderColor, RoundedCornerShape(12.dp))
                            .padding(24.dp),
                        color = Color.Transparent
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ListAlt,
                                contentDescription = null,
                                tint = if (isDark) TerracottaLight else TerracottaPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "NO RUBRICS SELECTED YET",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.2.sp,
                                color = if (isDark) TerracottaLight else TerracottaPrimary
                            )
                            Text(
                                text = "Select symptoms and rubrics in the 'Select Rubrics' tab to compute repertorization results and remedy hierarchy.",
                                fontSize = 12.sp,
                                color = subtextColor,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Button(
                                onClick = { selectedTab = 0 },
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Go to Select Rubrics", fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                } else {
                    // Compute Tied Groups
                    val tiedGroups = remember(repertorizationResults) {
                        repertorizationResults.groupBy { it.score }.filter { it.value.size > 1 }
                    }
                    val activeElimCount = remember(selectedRubrics) {
                        selectedRubrics.count { it.isEliminating }
                    }
                    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
                    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
                    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
                    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
                    val subtleText = if (isDark) CreamIvorySubtle else DarkBrownSubtle

                    // 1. 3-Metric Editorial Summary Strip (Rubrics | Remedies | Leading Rx)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.8.dp, tableBorderColor, RoundedCornerShape(12.dp)),
                        color = pillBg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GridMetricCell(
                                value = "${selectedRubrics.size}",
                                label = "Rubrics",
                                valueColor = textColor,
                                labelColor = subtextColor,
                                modifier = Modifier.weight(1f)
                            )
                            Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                            GridMetricCell(
                                value = "${repertorizationResults.size}",
                                label = "Remedies",
                                valueColor = textColor,
                                labelColor = subtextColor,
                                modifier = Modifier.weight(1f)
                            )
                            Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                            GridMetricCell(
                                value = repertorizationResults.firstOrNull()?.abbreviation?.uppercase() ?: "—",
                                label = "Leading Rx",
                                valueColor = accentTerracotta,
                                labelColor = subtextColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 2. Dual Controls: View Switcher (Kent Grid | Ranked Cards) + Sort (Score | Coverage)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pillBg)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("Kent Grid" to 0, "Cards" to 1).forEach { (lbl, mode) ->
                                val isSel = resultViewMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) cardBg else Color.Transparent)
                                        .clickable { resultViewMode = mode }
                                        .padding(vertical = 7.dp)
                                        .testTag(if (mode == 0) "btn_view_kent_grid" else "btn_view_ranked_cards"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) textColor else subtextColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pillBg)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("Score" to false, "Coverage" to true).forEach { (lbl, covFlag) ->
                                val isSel = sortByCoverage == covFlag
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) cardBg else Color.Transparent)
                                        .clickable { onToggleSortByCoverage(covFlag) }
                                        .padding(vertical = 7.dp)
                                        .testTag(if (covFlag) "btn_sort_coverage" else "btn_sort_score"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) accentTerracotta else subtextColor,
                                        maxLines = 1
                                    )
                                }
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
                                    text = "Eliminating ON ($activeElimCount) · ${repertorizationResults.size} matching remedies",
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

                    // Zero matches due to eliminating filters
                    if (repertorizationResults.isEmpty()) {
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
                                    text = if (activeElimCount > 0) {
                                        "No single remedy covers all selected Eliminating (E) rubrics."
                                    } else {
                                        "No remedies mapped for selected rubrics."
                                    },
                                    fontSize = 12.sp,
                                    color = subtextColor,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                if (activeElimCount > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedRubrics
                                                .filter { it.isEliminating }
                                                .forEach { onUpdateRubric(it.copy(isEliminating = false)) }
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Reset Eliminating Filters", fontSize = 11.5.sp, color = accentTerracotta)
                                    }
                                }
                            }
                        }
                    } else if (resultViewMode == 0) {
                        // ==================== VIEW A: CLASSICAL KENT GRID MATRIX ====================
                        val topGridRemedies = remember(repertorizationResults) { repertorizationResults.take(15) }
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
                                        Text("Boericke MM", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = accentTerracotta)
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
                    if (tiedGroups.isNotEmpty() && repertorizationResults.isNotEmpty()) {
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
                            text = "${repertorizationResults.size} candidates",
                            fontSize = 11.sp,
                            color = subtextColor
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            repertorizationResults.take(15).forEachIndexed { index, rem ->
                                val isTop3 = index < 3
                                val isTied = tiedGroups.containsKey(rem.score)
                                val isExpanded = expandedRemedies.contains(rem.abbreviation)
                                val otherTiedRemedy = if (isTied) {
                                    tiedGroups[rem.score]?.firstOrNull { it.abbreviation != rem.abbreviation }
                                } else {
                                    val targetIdx = if (index == 0 && repertorizationResults.size > 1) 1 else 0
                                    repertorizationResults.getOrNull(targetIdx)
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
    if (viewingMateriaMedicaRemedy != null) {
        val repo = materiaMedicaRepository ?: remember {
            val appDb = com.example.data.AppDatabase.getDatabase(context)
            MateriaMedicaRepository(appDb.materiaMedicaDao(), appDb.remedyDao())
        }
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingMateriaMedicaRemedy!!,
            initialFullName = viewingMateriaMedicaFullName,
            selectedRubrics = selectedRubrics,
            caseEntity = caseEntity,
            materiaMedicaRepository = repo,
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
                        fontSize = 10.5.sp,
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
                            fontSize = 10.5.sp,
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

@Composable
private fun KentGridMatrixCard(
    selectedRubrics: List<SelectedRubric>,
    topRemedies: List<RepertorizationScore>,
    inspectedAbbr: String,
    onSelectRemedy: (RepertorizationScore) -> Unit,
    isDark: Boolean
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val headerBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val amberColor = if (isDark) Color(0xFFF09B50) else Color(0xFFC46819)
    val elimColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)

    val rowHeight = 68.dp
    val headerHeight = 68.dp
    val colWidth = 74.dp
    val horizScroll = rememberScrollState()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(14.dp)),
        color = cardBg
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Fixed Left Pinned Rubric Column
            Column(
                modifier = Modifier
                    .width(146.dp)
                    .border(0.8.dp, dividerColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight)
                        .background(headerBg)
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = "RUBRICS (${selectedRubrics.size})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = subtextColor
                        )
                        Text(
                            text = "Type · +/++/+++ · Grade",
                            fontSize = 9.5.sp,
                            color = subtleColor
                        )
                    }
                }
                HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

                selectedRubrics.forEachIndexed { idx, rub ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${rub.chapter}: ${rub.rubricText}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 13.sp,
                            color = textColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(headerBg)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(rub.shortType, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = subtextColor)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accentTerracotta.copy(alpha = 0.14f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(rub.evaluationGrade, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = accentTerracotta)
                            }
                            if (rub.isEliminating) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(elimColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text("ELIM", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = elimColor)
                                }
                            }
                        }
                    }
                    if (idx < selectedRubrics.lastIndex) {
                        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
                    }
                }
            }

            // Vertically Locked, Horizontally Scrollable Remedy Columns
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizScroll)
            ) {
                topRemedies.forEachIndexed { colIdx, rem ->
                    val isTop1 = colIdx == 0
                    val isInspected = rem.abbreviation.equals(inspectedAbbr, ignoreCase = true)
                    val colTint = if (isTop1) accentTerracotta.copy(alpha = 0.05f) else Color.Transparent

                    Column(
                        modifier = Modifier
                            .width(colWidth)
                            .background(colTint)
                    ) {
                        // Remedy Column Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(headerHeight)
                                .background(
                                    when {
                                        isInspected -> accentTerracotta.copy(alpha = 0.16f)
                                        isTop1 -> accentTerracotta.copy(alpha = 0.08f)
                                        else -> headerBg
                                    }
                                )
                                .clickable { onSelectRemedy(rem) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "#${colIdx + 1}",
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = subtextColor
                                )
                                Text(
                                    text = rem.abbreviation.uppercase(),
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isInspected || isTop1) accentTerracotta else textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rem.score}p · ${rem.coverage}/${selectedRubrics.size}",
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = TABULAR_NUMS)
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

                        // Grade Cells per Rubric Row
                        selectedRubrics.forEachIndexed { rowIdx, rub ->
                            val bookGrade = rem.gradeBreakdown[rub.id] ?: 0
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight)
                                    .clickable { onSelectRemedy(rem) },
                                contentAlignment = Alignment.Center
                            ) {
                                when (bookGrade) {
                                    4 -> Box(
                                        modifier = Modifier
                                            .size(25.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color(0xFFB8860B)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("4", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                    }
                                    3 -> Box(
                                        modifier = Modifier
                                            .size(25.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(accentTerracotta),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("3", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                    }
                                    2 -> Box(
                                        modifier = Modifier
                                            .size(25.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(amberColor.copy(alpha = 0.14f))
                                            .border(1.dp, amberColor, RoundedCornerShape(7.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("2", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amberColor)
                                    }
                                    1 -> Box(
                                        modifier = Modifier
                                            .size(25.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(accentSage.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("1", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accentSage)
                                    }
                                    else -> Text("·", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = subtleColor)
                                }
                            }
                            if (rowIdx < selectedRubrics.lastIndex) {
                                HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
                            }
                        }
                    }

                    if (colIdx < topRemedies.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(headerHeight + (rowHeight * selectedRubrics.size) + (0.8.dp * selectedRubrics.size))
                                .background(dividerColor)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Tied Group Remedies Dialog
// -------------------------------------------------------------------------------------------------
@Composable
fun TiedGroupListDialog(
    remedies: List<RepertorizationScore>,
    score: Int,
    onDismiss: () -> Unit,
    onSelectRemedy: (RepertorizationScore) -> Unit,
    onOpenMateriaMedica: (String, String) -> Unit,
    isDark: Boolean
) {
    var filterQuery by remember { mutableStateOf("") }
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val tableBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder

    val filtered = remember(filterQuery, remedies) {
        if (filterQuery.isBlank()) remedies
        else {
            val q = filterQuery.trim().lowercase()
            remedies.filter {
                it.abbreviation.lowercase().contains(q) ||
                it.fullName.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(20.dp)),
            color = if (isDark) DarkBgBase else LightBgBase,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Tied Remedies Group",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = textColor
                        )
                        Text(
                            text = "${remedies.size} remedies tied with score of $score pts",
                            fontSize = 12.sp,
                            color = if (isDark) TerracottaLight else TerracottaPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = textColor)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Filter ${remedies.size} remedies...", fontSize = 13.sp) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subtextColor) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerracottaPrimary,
                        unfocusedBorderColor = tableBorderColor,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.abbreviation }) { rem ->
                        val maxGrade = rem.gradeBreakdown.values.maxOrNull() ?: 1
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant,
                            border = BorderStroke(1.dp, tableBorderColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = rem.abbreviation.uppercase(),
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = textColor
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (isDark) Color(0x2AFFFFFF) else Color(0x14000000))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "Grade $maxGrade",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = subtextColor
                                            )
                                        }
                                    }
                                    Text(
                                        text = rem.fullName.ifBlank { rem.abbreviation.uppercase() },
                                        fontSize = 11.5.sp,
                                        color = subtextColor,
                                        maxLines = 1
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onOpenMateriaMedica(rem.abbreviation, rem.fullName) }
                                            .border(1.dp, if (isDark) Color(0x66D4AF37) else Color(0x44B8860B), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        color = if (isDark) Color(0x22D4AF37) else Color(0x12D4AF37)
                                    ) {
                                        Text(
                                            text = "MM",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B)
                                        )
                                    }

                                    Button(
                                        onClick = { onSelectRemedy(rem) },
                                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Diff",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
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

// -------------------------------------------------------------------------------------------------
// Remedy Differentiation Dialog (Tie-Breaking & Grade Hierarchy Comparison)
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemedyDifferentiationDialog(
    initialRemedy1: RepertorizationScore,
    initialRemedy2: RepertorizationScore,
    allCandidates: List<RepertorizationScore>,
    selectedRubrics: List<SelectedRubric>,
    onDismiss: () -> Unit,
    materiaMedicaRepository: MateriaMedicaRepository? = null,
    caseEntity: CaseEntity? = null,
    isDark: Boolean
) {
    val context = LocalContext.current
    var rem1 by remember { mutableStateOf(initialRemedy1) }
    var rem2 by remember { mutableStateOf(initialRemedy2) }
    var viewingMateriaMedicaRemedy by remember { mutableStateOf<String?>(null) }
    var viewingMateriaMedicaFullName by remember { mutableStateOf<String?>(null) }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val tableBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val surfaceBg = if (isDark) DarkBgBase else LightBgBase

    val scrollState = rememberScrollState()

    // Comparative calculations
    val rem1LeadsCount = remember(rem1, rem2, selectedRubrics) {
        selectedRubrics.count { rub ->
            val g1 = rem1.gradeBreakdown[rub.id] ?: 0
            val g2 = rem2.gradeBreakdown[rub.id] ?: 0
            g1 > g2
        }
    }
    val rem2LeadsCount = remember(rem1, rem2, selectedRubrics) {
        selectedRubrics.count { rub ->
            val g1 = rem1.gradeBreakdown[rub.id] ?: 0
            val g2 = rem2.gradeBreakdown[rub.id] ?: 0
            g2 > g1
        }
    }
    val tiedCount = remember(rem1, rem2, selectedRubrics) {
        selectedRubrics.count { rub ->
            val g1 = rem1.gradeBreakdown[rub.id] ?: 0
            val g2 = rem2.gradeBreakdown[rub.id] ?: 0
            g1 == g2 && g1 > 0
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, tableBorderColor, RoundedCornerShape(20.dp)),
            color = surfaceBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Default.CompareArrows,
                            contentDescription = null,
                            tint = if (isDark) TerracottaLight else TerracottaPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Remedy differentiation & tie-breaking",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (isDark) TerracottaLight else TerracottaPrimary
                            )
                            Text(
                                text = "Side-by-side rubric coverage and grade hierarchy comparison",
                                fontSize = 11.sp,
                                color = subtextColor
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = subtextColor)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Side-by-side remedy selector cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Remedy 1 Card
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, if (isDark) Color(0x55B5502F) else Color(0x33B5502F), RoundedCornerShape(14.dp)),
                            color = if (isDark) Color(0x22B5502F) else Color(0x12B5502F)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "REMEDY A",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                    color = if (isDark) TerracottaLight else TerracottaPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = rem1.abbreviation.uppercase(),
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = textColor
                                )
                                Text(
                                    text = rem1.fullName,
                                    fontSize = 11.sp,
                                    color = subtextColor,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${rem1.score} PTS",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isDark) TerracottaLight else TerracottaPrimary
                                    )
                                    Text(
                                        text = "• ${rem1.coverage}/${selectedRubrics.size} cov",
                                        fontSize = 11.5.sp,
                                        color = subtextColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, if (isDark) Color(0x66D4AF37) else Color(0x44B8860B), RoundedCornerShape(6.dp))
                                        .clickable {
                                            viewingMateriaMedicaRemedy = rem1.abbreviation
                                            viewingMateriaMedicaFullName = rem1.fullName
                                        }
                                        .padding(vertical = 4.dp, horizontal = 6.dp),
                                    color = if (isDark) Color(0x22D4AF37) else Color(0x12D4AF37)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoStories,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "View MM",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B)
                                        )
                                    }
                                }
                            }
                        }

                        // Remedy 2 Card
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, if (isDark) Color(0x555B7E68) else Color(0x335B7E68), RoundedCornerShape(14.dp)),
                            color = if (isDark) Color(0x225B7E68) else Color(0x125B7E68)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "REMEDY B",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                    color = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = rem2.abbreviation.uppercase(),
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = textColor
                                )
                                Text(
                                    text = rem2.fullName,
                                    fontSize = 11.sp,
                                    color = subtextColor,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${rem2.score} PTS",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                                    )
                                    Text(
                                        text = "• ${rem2.coverage}/${selectedRubrics.size} cov",
                                        fontSize = 11.5.sp,
                                        color = subtextColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, if (isDark) Color(0x66D4AF37) else Color(0x44B8860B), RoundedCornerShape(6.dp))
                                        .clickable {
                                            viewingMateriaMedicaRemedy = rem2.abbreviation
                                            viewingMateriaMedicaFullName = rem2.fullName
                                        }
                                        .padding(vertical = 4.dp, horizontal = 6.dp),
                                    color = if (isDark) Color(0x22D4AF37) else Color(0x12D4AF37)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoStories,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "View MM",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Candidate switch chips (if user wants to compare with another tied/top remedy)
                    if (allCandidates.size > 2) {
                        Column {
                            Text(
                                text = "SWITCH COMPARISON CANDIDATES:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp,
                                color = subtextColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allCandidates.forEach { cand ->
                                    val isA = cand.abbreviation == rem1.abbreviation
                                    val isB = cand.abbreviation == rem2.abbreviation
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(
                                                1.dp,
                                                if (isA) TerracottaPrimary else if (isB) Color(0xFF2E7D32) else tableBorderColor,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                if (!isA && !isB) {
                                                    rem2 = cand
                                                }
                                            }
                                            .padding(horizontal = 7.dp, vertical = 3.dp),
                                        color = if (isA) (if (isDark) Color(0x33B5502F) else Color(0x18B5502F))
                                        else if (isB) (if (isDark) Color(0x335B7E68) else Color(0x185B7E68))
                                        else Color.Transparent
                                    ) {
                                        Text(
                                            text = "${cand.abbreviation.uppercase()} (${cand.score}p)",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isA || isB) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isA) (if (isDark) TerracottaLight else TerracottaPrimary)
                                            else if (isB) (if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32))
                                            else textColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Comparison Metrics Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                            .padding(10.dp),
                        color = Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$rem1LeadsCount",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) TerracottaLight else TerracottaPrimary
                                )
                                Text(
                                    text = "${rem1.abbreviation.uppercase()} Leads",
                                    fontSize = 11.sp,
                                    color = subtextColor
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$tiedCount",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Text(
                                    text = "Equal Grade",
                                    fontSize = 11.sp,
                                    color = subtextColor
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$rem2LeadsCount",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                                )
                                Text(
                                    text = "${rem2.abbreviation.uppercase()} Leads",
                                    fontSize = 11.sp,
                                    color = subtextColor
                                )
                            }
                        }
                    }

                    // Side-by-Side Rubric Coverage Table
                    Text(
                        text = "Rubric coverage & grade hierarchy",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (isDark) TerracottaLight else TerracottaPrimary
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.8.dp, tableBorderColor, RoundedCornerShape(12.dp)),
                        color = Color.Transparent
                    ) {
                        Column {
                            // Table Header (Weighted Columns — never overflows)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isDark) Color(0x33B5502F) else Color(0x20B5502F))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rubric",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.6f)
                                )
                                Text(
                                    text = rem1.abbreviation.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) TerracottaLight else TerracottaPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.55f)
                                )
                                Text(
                                    text = rem2.abbreviation.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.55f)
                                )
                                Text(
                                    text = "Lead",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.85f)
                                )
                            }

                            // Table Rows
                            selectedRubrics.forEachIndexed { idx, rubric ->
                                val g1 = rem1.gradeBreakdown[rubric.id] ?: 0
                                val g2 = rem2.gradeBreakdown[rubric.id] ?: 0

                                val isRem1Leading = g1 > g2
                                val isRem2Leading = g2 > g1

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (idx % 2 == 1) (if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                                            else Color.Transparent
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Rubric Name & Chapter
                                    Column(modifier = Modifier.weight(1.6f)) {
                                        Text(
                                            text = rubric.rubricText,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = rubric.chapter.lowercase().replaceFirstChar { it.uppercase() },
                                            fontSize = 10.5.sp,
                                            color = subtextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Remedy 1 Grade Column
                                    Box(
                                        modifier = Modifier
                                            .weight(0.55f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isRem1Leading) (if (isDark) Color(0x33B5502F) else Color(0x22B5502F))
                                                else Color.Transparent
                                            )
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (g1 > 0) "Gr $g1" else "—",
                                            fontSize = 11.sp,
                                            fontWeight = if (isRem1Leading) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isRem1Leading) (if (isDark) TerracottaLight else TerracottaPrimary)
                                            else if (g1 > 0) textColor else subtextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Remedy 2 Grade Column
                                    Box(
                                        modifier = Modifier
                                            .weight(0.55f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isRem2Leading) (if (isDark) Color(0x335B7E68) else Color(0x225B7E68))
                                                else Color.Transparent
                                            )
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (g2 > 0) "Gr $g2" else "—",
                                            fontSize = 11.sp,
                                            fontWeight = if (isRem2Leading) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isRem2Leading) (if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32))
                                            else if (g2 > 0) textColor else subtextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Outcome Badge
                                    Box(
                                        modifier = Modifier
                                            .weight(0.85f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when {
                                                    g1 > 0 && g2 == 0 -> if (isDark) Color(0x33B5502F) else Color(0x20B5502F)
                                                    g2 > 0 && g1 == 0 -> if (isDark) Color(0x335B7E68) else Color(0x205B7E68)
                                                    g1 > g2 -> if (isDark) Color(0x22B5502F) else Color(0x14B5502F)
                                                    g2 > g1 -> if (isDark) Color(0x225B7E68) else Color(0x145B7E68)
                                                    g1 > 0 && g1 == g2 -> if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .padding(horizontal = 5.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when {
                                                g1 > 0 && g2 == 0 -> "Only ${rem1.abbreviation.uppercase()}"
                                                g2 > 0 && g1 == 0 -> "Only ${rem2.abbreviation.uppercase()}"
                                                g1 > g2 -> "${rem1.abbreviation.uppercase()} +${g1-g2}"
                                                g2 > g1 -> "${rem2.abbreviation.uppercase()} +${g2-g1}"
                                                g1 > 0 && g1 == g2 -> "Tie ($g1)"
                                                else -> "—"
                                            },
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = when {
                                                g1 > 0 && g2 == 0 || g1 > g2 -> if (isDark) TerracottaLight else TerracottaPrimary
                                                g2 > 0 && g1 == 0 || g2 > g1 -> if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                                                else -> subtextColor
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Kentian & Hahnemannian Tie-Breaking Guideline
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, if (isDark) Color(0x33D4AF37) else Color(0x33B8860B), RoundedCornerShape(12.dp)),
                        color = if (isDark) Color(0x15D4AF37) else Color(0x0DD4AF37)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "KENTIAN PRINCIPLE FOR TIE-BREAKING",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.2.sp,
                                    color = if (isDark) Color(0xFFD4AF37) else Color(0xFFB8860B)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "When total mathematical scores are tied, Dr. J.T. Kent advises breaking the tie by examining symptom hierarchy: give precedence to the remedy covering Generals (thermal reaction, modalities, desires/aversions) and Mentals with higher grades over common or particular physical symptoms.",
                                fontSize = 11.sp,
                                color = textColor,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (viewingMateriaMedicaRemedy != null) {
        val repo = materiaMedicaRepository ?: remember {
            val appDb = com.example.data.AppDatabase.getDatabase(context)
            MateriaMedicaRepository(appDb.materiaMedicaDao(), appDb.remedyDao())
        }
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingMateriaMedicaRemedy!!,
            initialFullName = viewingMateriaMedicaFullName,
            selectedRubrics = selectedRubrics,
            caseEntity = caseEntity,
            materiaMedicaRepository = repo,
            onDismiss = {
                viewingMateriaMedicaRemedy = null
                viewingMateriaMedicaFullName = null
            },
            isDark = isDark
        )
    }
}

// -------------------------------------------------------------------------------------------------
// Prescription Step
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrescriptionStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    repertorizationResults: List<RepertorizationScore>,
    isDark: Boolean,
    isAcute: Boolean,
    materiaMedicaRepository: MateriaMedicaRepository? = null
) {
    val top3 = remember(repertorizationResults) { repertorizationResults.take(3) }
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val potencies = listOf("30C", "200C", "1M", "10M", "LM 1", "6X", "Q")

    val focusRemedyAbbr = remember(formData.prescribedRemedy, top3) {
        formData.prescribedRemedy.ifBlank { top3.firstOrNull()?.abbreviation.orEmpty() }
    }
    var relSet by remember { mutableStateOf<RemedyRelationshipSet?>(null) }
    var viewingRelationshipRemedy by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(focusRemedyAbbr) {
        relSet = if (focusRemedyAbbr.isNotBlank()) {
            RemedyRelationshipRepository.getRelationshipsForRemedy(focusRemedyAbbr, materiaMedicaRepository)
        } else null
    }

    // Check Inimical conflict against previous follow-up visits or other top candidates
    val inimicalWarning = remember(formData.prescribedRemedy, formData.followUpVisits) {
        val current = formData.prescribedRemedy
        if (current.isBlank()) {
            null
        } else {
            val prevRemedies = formData.followUpVisits.map { it.remedy }.filter { it.isNotBlank() }
            prevRemedies.firstNotNullOfOrNull { prev ->
                val (hasConflict, msg) = RemedyRelationshipRepository.checkInimicalConflict(current, prev)
                if (hasConflict) msg else null
            }
        }
    }

    if (viewingRelationshipRemedy != null && materiaMedicaRepository != null) {
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingRelationshipRemedy!!,
            materiaMedicaRepository = materiaMedicaRepository,
            onDismiss = { viewingRelationshipRemedy = null },
            isDark = isDark
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (inimicalWarning != null) {
            val warnColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, warnColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                color = warnColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = warnColor, modifier = Modifier.size(18.dp))
                    Text(
                        text = inimicalWarning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = warnColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (isAcute) "Selection of acute similimum" else "Selection of constitutional similimum",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = accentTerracotta
                )

                // Top-3 quick-select chips
                if (top3.isNotEmpty()) {
                    Text(
                        text = "Top repertorized candidates (tap to select)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtextColor,
                        fontFamily = InterFontFamily
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        top3.forEachIndexed { idx, rem ->
                            val isSelected = formData.prescribedRemedy.equals(rem.abbreviation, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.8.dp, if (isSelected) accentTerracotta else borderColor, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onUpdateForm(
                                            formData.copy(
                                                prescribedRemedy = rem.abbreviation.uppercase(),
                                                prescribedRemedyFullName = rem.fullName
                                            )
                                        )
                                    }
                                    .testTag("chip_top_${idx + 1}_remedy"),
                                color = if (isSelected) accentTerracotta.copy(alpha = 0.16f) else pillBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1} ${rem.abbreviation.uppercase()}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (isSelected) accentTerracotta else textColor
                                    )
                                    Text(
                                        text = "(${rem.score} pts)",
                                        fontSize = 11.5.sp,
                                        color = subtextColor
                                    )
                                }
                            }
                        }
                    }
                }

                ClinicalTextField(
                    label = "Prescribed remedy (Abbreviation) *",
                    value = formData.prescribedRemedy,
                    onValueChange = { onUpdateForm(formData.copy(prescribedRemedy = it)) },
                    placeholder = "e.g. Acon, Bell, Ars, Puls, Nux-v",
                    testTag = "input_prescribed_remedy",
                    isDark = isDark
                )

                ClinicalTextField(
                    label = "Remedy full scientific name",
                    value = formData.prescribedRemedyFullName,
                    onValueChange = { onUpdateForm(formData.copy(prescribedRemedyFullName = it)) },
                    placeholder = "e.g. Aconitum Napellus",
                    testTag = "input_prescribed_remedy_fullname",
                    isDark = isDark
                )

                // Potency Quick Chips
                Text(
                    text = "Potency quick select",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtextColor,
                    fontFamily = InterFontFamily
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    potencies.forEach { p ->
                        val isPotencySelected = formData.potency.equals(p, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isPotencySelected) accentTerracotta else pillBg)
                                .clickable { onUpdateForm(formData.copy(potency = p)) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = p,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPotencySelected) Color.White else textColor
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClinicalTextField(
                        label = "Potency",
                        value = formData.potency,
                        onValueChange = { onUpdateForm(formData.copy(potency = it)) },
                        placeholder = "e.g. 200C / 1M / LM 1",
                        testTag = "input_potency",
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                    ClinicalTextField(
                        label = "Dose",
                        value = formData.dose,
                        onValueChange = { onUpdateForm(formData.copy(dose = it)) },
                        placeholder = "e.g. 4 pills / 2 drops in water",
                        testTag = "input_dose",
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                }

                ClinicalTextField(
                    label = "Repetition",
                    value = formData.repetition,
                    onValueChange = { onUpdateForm(formData.copy(repetition = it)) },
                    placeholder = "e.g. Stat single dose / Every 4 hours / Weekly once",
                    testTag = "input_repetition",
                    isDark = isDark
                )

                ClinicalTextField(
                    label = "Clinical instructions & dietary regimen",
                    value = formData.instructions,
                    onValueChange = { onUpdateForm(formData.copy(instructions = it)) },
                    placeholder = "Avoid strong coffee, camphor, raw onion; clean mouth before dose; report any aggravation.",
                    minLines = 3,
                    testTag = "input_instructions",
                    isDark = isDark
                )
            }
        }

        // Clinical Remedy Relationships Card (Complementary, Follows Well, Antidotes, Inimical)
        val activeRels = relSet
        if (activeRels != null && !activeRels.isEmpty) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Remedy relationships (${activeRels.remedyAbbreviation})",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = accentTerracotta,
                            modifier = Modifier.weight(1f)
                        )
                        if (materiaMedicaRepository != null) {
                            Text(
                                text = "Tap to read MM",
                                fontSize = 11.sp,
                                color = subtextColor
                            )
                        }
                    }

                    val durInfo = activeRels.durationInfo
                    if (durInfo != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, accentSage.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                            color = accentSage.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = "Duration of Action (Gibson-Miller): ${durInfo.durationLabel} · ${durInfo.actionCategory}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    val onChipClick: (String) -> Unit = { abbr ->
                        if (materiaMedicaRepository != null) {
                            viewingRelationshipRemedy = abbr
                        } else {
                            onUpdateForm(formData.copy(prescribedRemedy = abbr, prescribedRemedyFullName = ""))
                        }
                    }

                    if (activeRels.complementary.isNotEmpty()) {
                        PrescriptionRelRow("Complementary (Acute → Chronic)", activeRels.complementary, accentSage, onChipClick)
                    }
                    if (activeRels.followsWell.isNotEmpty()) {
                        PrescriptionRelRow("Follows well", activeRels.followsWell, accentTerracotta, onChipClick)
                    }
                    if (activeRels.antidotes.isNotEmpty()) {
                        PrescriptionRelRow("Antidotes", activeRels.antidotes, if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00), onChipClick)
                    }
                    if (activeRels.inimical.isNotEmpty()) {
                        PrescriptionRelRow("Inimical (Do not follow)", activeRels.inimical, if (isDark) Color(0xFFF07171) else Color(0xFFC62828), onChipClick)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrescriptionRelRow(
    title: String,
    items: List<String>,
    tint: Color,
    onTap: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text = title, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = tint)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { abbr ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.8.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .clickable { onTap(abbr) },
                    color = tint.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = abbr.uppercase(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tint,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Management Step (Advices)
// -------------------------------------------------------------------------------------------------
@Composable
fun ManagementStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ClinicalTextField(
                label = "Management (Advices, diet & auxiliary measures) *",
                value = formData.managementAdvices,
                onValueChange = { onUpdateForm(formData.copy(managementAdvices = it)) },
                placeholder = "Dietary guidelines, posture, rest, hydration, avoidance of allergens/cold drafts, exercise regimen, and auxiliary supportive care...",
                minLines = 7,
                testTag = "input_management_advices",
                isDark = isDark
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Follow Up Step (Kent's 12 Observations + Second Prescription Guide + Visit Timeline)
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FollowUpStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var draftVisitDate by remember { mutableStateOf(fmt.format(Date())) }
    var draftVisitSymptoms by remember { mutableStateOf("") }
    var draftObservationId by remember { mutableIntStateOf(0) }
    var draftAction by remember { mutableStateOf("") }
    var draftRemedy by remember { mutableStateOf("") }
    var draftPotency by remember { mutableStateOf("") }
    var showKentPicker by remember { mutableStateOf(false) }

    val previousRemedy = remember(formData.followUpVisits, formData.prescribedRemedy) {
        formData.followUpVisits.lastOrNull { it.remedy.isNotBlank() }?.remedy
            ?: formData.prescribedRemedy
    }
    val previousVisitDate = remember(formData.followUpVisits) {
        formData.followUpVisits.lastOrNull { it.date.isNotBlank() }?.date
    }
    val repetitionTimingCaution = remember(previousRemedy, previousVisitDate, draftRemedy) {
        val target = draftRemedy.ifBlank { previousRemedy }
        if (target.isNotBlank() && target.equals(previousRemedy, ignoreCase = true)) {
            RemedyRelationshipRepository.checkRepetitionTimingCaution(previousRemedy, previousVisitDate)
        } else null
    }
    val draftInimicalAlert = remember(draftRemedy, previousRemedy) {
        if (draftRemedy.isNotBlank() && previousRemedy.isNotBlank()) {
            RemedyRelationshipRepository.checkInimicalConflict(previousRemedy, draftRemedy).second
        } else null
    }
    val selectedObs = remember(draftObservationId) {
        KentObservationsCatalog.getById(draftObservationId)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Add Follow-Up Visit + Kent's 12 Observations Card
        GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Follow-up visit & Kent's 12 observations",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = accentTerracotta,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${formData.followUpVisits.size} visit(s)",
                        fontSize = 11.5.sp,
                        color = subtextColor
                    )
                }

                // Quick date chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Today" to 0, "+7 days" to 7, "+14 days" to 14, "+1 month" to 30).forEach { (lbl, days) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
                                    draftVisitDate = fmt.format(cal.time)
                                },
                            color = pillBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                ClinicalTextField(
                    label = "Visit date",
                    value = draftVisitDate,
                    onValueChange = { draftVisitDate = it },
                    placeholder = "e.g. 12 Dec 2026",
                    testTag = "input_followup_visit_date",
                    isDark = isDark
                )

                ClinicalTextField(
                    label = "Symptom reaction since last prescription",
                    value = draftVisitSymptoms,
                    onValueChange = { draftVisitSymptoms = it },
                    placeholder = "e.g. Joint pain worsened briefly on day 1, now 70% better and sleeping deeply.",
                    minLines = 2,
                    testTag = "input_followup_visit_symptoms",
                    isDark = isDark
                )

                // Kent's 12 Observations Picker Toggle
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.8.dp, if (draftObservationId > 0) accentSage else borderColor, RoundedCornerShape(10.dp))
                        .clickable { showKentPicker = !showKentPicker },
                    color = if (draftObservationId > 0) accentSage.copy(alpha = 0.1f) else pillBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedObs != null) {
                                    "Kent #${selectedObs.id}: ${selectedObs.title}"
                                } else {
                                    "Select Kent's observation (1–12)"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedObs != null) accentSage else textColor
                            )
                            Text(
                                text = selectedObs?.let { "${it.prognosis} · ${it.secondPrescriptionAction}" }
                                    ?: "Evaluates reaction to guide 2nd prescription",
                                fontSize = 11.5.sp,
                                color = subtextColor
                            )
                        }
                        Icon(
                            imageVector = if (showKentPicker) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = subtextColor
                        )
                    }
                }

                if (repetitionTimingCaution != null) {
                    val amberColor = if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(0.8.dp, amberColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                        color = amberColor.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = "Duration Caution: $repetitionTimingCaution",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = amberColor,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showKentPicker) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KentObservationsCatalog.observations.forEach { obs ->
                            val isChosen = draftObservationId == obs.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, if (isChosen) accentSage else borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        draftObservationId = obs.id
                                        draftAction = obs.secondPrescriptionAction
                                        showKentPicker = false
                                    },
                                color = if (isChosen) accentSage.copy(alpha = 0.14f) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${obs.id}. ${obs.title}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isChosen) accentSage else textColor
                                    )
                                    Text(
                                        text = "${obs.prognosis} -> ${obs.secondPrescriptionAction}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = accentTerracotta
                                    )
                                    Text(
                                        text = obs.clinicalGuidance,
                                        fontSize = 11.sp,
                                        color = subtextColor
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedObs != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, accentSage.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        color = accentSage.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "Guidance: ${selectedObs.clinicalGuidance}",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = textColor,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClinicalTextField(
                        label = "Second Rx / Action",
                        value = draftAction,
                        onValueChange = { draftAction = it },
                        placeholder = "Sac Lac / Repeat / Remedy",
                        testTag = "input_followup_visit_action",
                        isDark = isDark,
                        modifier = Modifier.weight(1.3f)
                    )
                    ClinicalTextField(
                        label = "Remedy (if changed)",
                        value = draftRemedy,
                        onValueChange = { draftRemedy = it },
                        placeholder = "e.g. Calc / Sac Lac",
                        testTag = "input_followup_visit_remedy",
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (draftInimicalAlert != null) {
                    val warnColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(0.8.dp, warnColor, RoundedCornerShape(8.dp)),
                        color = warnColor.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = warnColor, modifier = Modifier.size(16.dp))
                            Text(text = draftInimicalAlert, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = warnColor)
                        }
                    }
                }

                Button(
                    onClick = {
                        val newVisit = FollowUpVisitItem(
                            date = draftVisitDate.trim().ifBlank { fmt.format(Date()) },
                            symptoms = draftVisitSymptoms.trim(),
                            kentObservationId = draftObservationId,
                            improvementStatus = selectedObs?.prognosis.orEmpty(),
                            secondPrescriptionAction = draftAction.trim(),
                            remedy = draftRemedy.trim().uppercase(),
                            potency = draftPotency.trim()
                        )
                        val updatedVisits = formData.followUpVisits + newVisit
                        onUpdateForm(
                            formData.copy(
                                followUpVisits = updatedVisits,
                                followUpDate = newVisit.date,
                                followUpCurrentSymptoms = newVisit.symptoms.ifBlank { formData.followUpCurrentSymptoms },
                                followUpImprovementStatus = selectedObs?.let { "Kent #${it.id}: ${it.title} (${it.prognosis})" }
                                    ?: formData.followUpImprovementStatus,
                                followUpNextPrescription = buildString {
                                    if (newVisit.secondPrescriptionAction.isNotBlank()) append(newVisit.secondPrescriptionAction)
                                    if (newVisit.remedy.isNotBlank()) {
                                        if (isNotEmpty()) append(" — ")
                                        append(newVisit.remedy)
                                    }
                                }.ifBlank { formData.followUpNextPrescription }
                            )
                        )
                        draftVisitSymptoms = ""
                        draftObservationId = 0
                        draftAction = ""
                        draftRemedy = ""
                        draftPotency = ""
                    },
                    enabled = draftVisitSymptoms.isNotBlank() || draftObservationId > 0 || draftAction.isNotBlank() || draftRemedy.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("btn_add_followup_visit")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Visit to Timeline", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }

        // 2. Chronological Visit Timeline
        if (formData.followUpVisits.isNotEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Follow-up visit timeline",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = accentSage
                    )

                    formData.followUpVisits.forEachIndexed { idx, visit ->
                        val obs = KentObservationsCatalog.getById(visit.kentObservationId)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.8.dp, borderColor, RoundedCornerShape(10.dp)),
                            color = pillBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Visit #${idx + 1} · ${visit.date.ifBlank { "Scheduled" }}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val remaining = formData.followUpVisits.filterNot { it.id == visit.id }
                                            onUpdateForm(formData.copy(followUpVisits = remaining))
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove visit", tint = subtextColor, modifier = Modifier.size(15.dp))
                                    }
                                }
                                if (obs != null) {
                                    Text(
                                        text = "Kent #${obs.id}: ${obs.title} (${obs.prognosis})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = accentSage
                                    )
                                }
                                if (visit.symptoms.isNotBlank()) {
                                    Text(text = visit.symptoms, fontSize = 12.sp, color = textColor)
                                }
                                if (visit.secondPrescriptionAction.isNotBlank() || visit.remedy.isNotBlank()) {
                                    Text(
                                        text = "Plan: ${visit.secondPrescriptionAction} ${visit.remedy}".trim(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentTerracotta
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Summary Notes Card (Preserves compatibility with direct proforma notes)
        GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Overall follow-up summary",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = subtextColor
                )

                ClinicalTextField(
                    label = "Scheduled follow-up date",
                    value = formData.followUpDate,
                    onValueChange = { onUpdateForm(formData.copy(followUpDate = it)) },
                    placeholder = "e.g. In 7 days / In 14 days / In 1 month",
                    testTag = "input_follow_up_date",
                    isDark = isDark
                )

                ClinicalTextField(
                    label = "Current symptoms at follow-up",
                    value = formData.followUpCurrentSymptoms,
                    onValueChange = { onUpdateForm(formData.copy(followUpCurrentSymptoms = it)) },
                    placeholder = "Record status of presenting symptoms, new complaints, or sensations...",
                    minLines = 3,
                    testTag = "input_follow_up_symptoms",
                    isDark = isDark
                )

                ClinicalTextField(
                    label = "Improvement status (Hering's law)",
                    value = formData.followUpImprovementStatus,
                    onValueChange = { onUpdateForm(formData.copy(followUpImprovementStatus = it)) },
                    placeholder = "General well-being, energy, sleep, direction of cure (above downward, within outward).",
                    minLines = 2,
                    testTag = "input_follow_up_status",
                    isDark = isDark
                )

                ClinicalTextField(
                    label = "Next prescription (Placebo / Repeat / Complementary)",
                    value = formData.followUpNextPrescription,
                    onValueChange = { onUpdateForm(formData.copy(followUpNextPrescription = it)) },
                    placeholder = "e.g. Sac Lac / Wait and watch; or repeat potency when improvement ceases.",
                    minLines = 2,
                    testTag = "input_follow_up_next_rx",
                    isDark = isDark
                )
            }
        }
    }
}
