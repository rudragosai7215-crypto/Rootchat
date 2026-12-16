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


@Composable
internal fun KentGridMatrixCard(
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

    val rowHeight = 72.dp
    val headerHeight = 82.dp
    val colWidth = 82.dp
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
                                .padding(horizontal = 5.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = "#${colIdx + 1}",
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = subtextColor,
                                    maxLines = 1
                                )
                                Text(
                                    text = rem.abbreviation.uppercase(),
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isInspected || isTop1) accentTerracotta else textColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rem.score}p · ${rem.coverage}/${selectedRubrics.size}",
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtextColor,
                                    maxLines = 1,
                                    softWrap = false,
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
    var selectedRemedies by remember(initialRemedy1.abbreviation, initialRemedy2.abbreviation) {
        mutableStateOf(
            listOf(initialRemedy1, initialRemedy2).distinctBy { it.abbreviation.lowercase() }
        )
    }
    var showDifferencesOnly by remember { mutableStateOf(false) }
    var viewingMateriaMedicaRemedy by remember { mutableStateOf<String?>(null) }
    var viewingMateriaMedicaFullName by remember { mutableStateOf<String?>(null) }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val tableBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val surfaceBg = if (isDark) DarkBgBase else LightBgBase
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant

    val cardSurface = if (isDark) DarkGlassSurface else LightGlassSurface
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val slotLabels = remember { listOf("REMEDY A", "REMEDY B", "REMEDY C", "REMEDY D") }
    val slotLetters = remember { listOf("A", "B", "C", "D") }
    val slotColors = remember(isDark) {
        listOf(
            if (isDark) TerracottaLight else TerracottaPrimary,
            if (isDark) Color(0xFF6FB584) else Color(0xFF2F6B4F),
            if (isDark) Color(0xFF6EA5DA) else Color(0xFF2D6291),
            if (isDark) Color(0xFFE0A854) else Color(0xFFA66914)
        )
    }

    val scrollState = rememberScrollState()
    val matrixHorizScroll = rememberScrollState()

    // Strict leads count for each selected remedy across all rubrics
    val leadsCounts = remember(selectedRemedies, selectedRubrics) {
        selectedRemedies.map { target ->
            selectedRubrics.count { rub ->
                val targetGrade = target.gradeBreakdown[rub.id] ?: 0
                if (targetGrade <= 0) false
                else {
                    val maxOther = selectedRemedies
                        .filter { it.abbreviation != target.abbreviation }
                        .maxOfOrNull { it.gradeBreakdown[rub.id] ?: 0 } ?: 0
                    targetGrade > maxOther
                }
            }
        }
    }

    val displayedRubrics = remember(selectedRubrics, selectedRemedies, showDifferencesOnly) {
        if (!showDifferencesOnly) selectedRubrics
        else selectedRubrics.filter { rub ->
            val grades = selectedRemedies.map { it.gradeBreakdown[rub.id] ?: 0 }
            grades.distinct().size > 1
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
                    .padding(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.CompareArrows,
                            contentDescription = null,
                            tint = if (isDark) TerracottaLight else TerracottaPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Compare Remedies (${selectedRemedies.size}/4)",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = if (isDark) TerracottaLight else TerracottaPrimary
                            )
                            Text(
                                text = "Select 2 to 4 remedies for side-by-side differentiation",
                                fontSize = 11.sp,
                                color = subtextColor
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = subtextColor)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Multi-Select Candidate Chips (2 to 4 remedies)
                    if (allCandidates.size > 2) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SELECT 2 TO 4 REMEDIES (${selectedRemedies.size}/4):",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.25.sp,
                                color = subtextColor
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allCandidates.take(16).forEach { cand ->
                                    val slotIdx = selectedRemedies.indexOfFirst {
                                        it.abbreviation.equals(cand.abbreviation, ignoreCase = true)
                                    }
                                    val isSelected = slotIdx >= 0
                                    val slotAccent = if (isSelected) slotColors[slotIdx.coerceIn(0, 3)] else textColor
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .border(
                                                width = if (isSelected) 0.9.dp else 0.8.dp,
                                                color = if (isSelected) slotAccent.copy(alpha = 0.55f) else tableBorderColor,
                                                shape = RoundedCornerShape(9.dp)
                                            )
                                            .clickable {
                                                if (isSelected) {
                                                    if (selectedRemedies.size <= 2) {
                                                        android.widget.Toast.makeText(
                                                            context,
                                                            "Minimum 2 remedies required to compare",
                                                            android.widget.Toast.LENGTH_SHORT
                                                        ).show()
                                                    } else {
                                                        selectedRemedies = selectedRemedies.filterNot {
                                                            it.abbreviation.equals(cand.abbreviation, ignoreCase = true)
                                                        }
                                                    }
                                                } else {
                                                    if (selectedRemedies.size >= 4) {
                                                        android.widget.Toast.makeText(
                                                            context,
                                                            "Maximum 4 remedies can be compared together",
                                                            android.widget.Toast.LENGTH_SHORT
                                                        ).show()
                                                    } else {
                                                        selectedRemedies = selectedRemedies + cand
                                                    }
                                                }
                                            },
                                        color = if (isSelected) slotAccent.copy(alpha = if (isDark) 0.16f else 0.11f) else cardSurface,
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(slotAccent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = slotLetters[slotIdx.coerceIn(0, 3)],
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${cand.abbreviation.uppercase()} (${cand.score}p)",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) slotAccent else textColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Responsive 2-per-row Cards for 2, 3, or 4 Selected Remedies
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        selectedRemedies.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEachIndexed { colIdx, rem ->
                                    val slotIdx = (rowIdx * 2 + colIdx).coerceIn(0, 3)
                                    val slotAccent = slotColors[slotIdx]
                                    val leads = leadsCounts.getOrElse(rowIdx * 2 + colIdx) { 0 }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                width = 0.9.dp,
                                                color = slotAccent.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(14.dp)
                                            ),
                                        color = cardSurface
                                    ) {
                                        Column(modifier = Modifier.padding(11.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(slotAccent.copy(alpha = 0.13f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = slotLabels[slotIdx],
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = slotAccent
                                                    )
                                                }
                                                Text(
                                                    text = "$leads lead${if (leads == 1) "" else "s"}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = subtextColor
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Text(
                                                text = rem.abbreviation.uppercase(),
                                                fontFamily = InterFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = textColor
                                            )
                                            Text(
                                                text = rem.fullName,
                                                fontSize = 11.sp,
                                                color = subtextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "${rem.score} pts",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    color = slotAccent
                                                )
                                                Text(
                                                    text = "· ${rem.coverage}/${selectedRubrics.size} cov",
                                                    fontSize = 11.sp,
                                                    color = subtextColor
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(0.8.dp, tableBorderColor, RoundedCornerShape(9.dp))
                                                    .clickable {
                                                        viewingMateriaMedicaRemedy = rem.abbreviation
                                                        viewingMateriaMedicaFullName = rem.fullName
                                                    }
                                                    .padding(vertical = 6.dp, horizontal = 8.dp),
                                                color = pillBg
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.AutoStories,
                                                        contentDescription = null,
                                                        tint = textColor,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = "View MM",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = textColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Matrix Section Header + Differences Only Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rubric coverage & grades",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = if (isDark) TerracottaLight else TerracottaPrimary
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(
                                    0.8.dp,
                                    if (showDifferencesOnly) accentTerracotta else tableBorderColor,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { showDifferencesOnly = !showDifferencesOnly },
                            color = if (showDifferencesOnly) accentTerracotta.copy(alpha = 0.14f) else pillBg
                        ) {
                            Text(
                                text = "Differences Only",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showDifferencesOnly) accentTerracotta else subtextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Side-by-Side Matrix (Neutral iPhone Table for 2-4 Remedies)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.8.dp, tableBorderColor, RoundedCornerShape(14.dp)),
                        color = cardSurface
                    ) {
                        if (displayedRubrics.isEmpty()) {
                            Text(
                                text = "All selected remedies share identical grades across these rubrics.",
                                fontSize = 12.sp,
                                color = subtextColor,
                                modifier = Modifier.padding(14.dp)
                            )
                        } else {
                            val cellRowHeight = 56.dp
                            val colWidth = if (selectedRemedies.size >= 4) 52.dp else 62.dp
                            Row(modifier = Modifier.fillMaxWidth()) {
                                // Fixed Left Rubric Column
                                Column(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .border(0.7.dp, tableBorderColor)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .background(pillBg)
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = "Rubric (${displayedRubrics.size})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = subtextColor
                                        )
                                    }
                                    displayedRubrics.forEachIndexed { rIdx, rubric ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(cellRowHeight)
                                                .background(if (rIdx % 2 == 1) pillBg.copy(alpha = 0.35f) else Color.Transparent)
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = rubric.rubricText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = textColor,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = rubric.chapter.lowercase().replaceFirstChar { it.uppercase() },
                                                fontSize = 9.5.sp,
                                                color = subtextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Scrollable Neutral Remedy Grade Columns
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(matrixHorizScroll)
                                ) {
                                    selectedRemedies.forEachIndexed { sIdx, rem ->
                                        val slotAccent = slotColors[sIdx.coerceIn(0, 3)]
                                        Column(modifier = Modifier.width(colWidth)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(40.dp)
                                                    .background(pillBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = rem.abbreviation.uppercase(),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = slotAccent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            displayedRubrics.forEachIndexed { rIdx, rubric ->
                                                val g = rem.gradeBreakdown[rubric.id] ?: 0
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(cellRowHeight)
                                                        .background(if (rIdx % 2 == 1) pillBg.copy(alpha = 0.35f) else Color.Transparent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(
                                                                when {
                                                                    g >= 3 -> accentTerracotta
                                                                    g == 2 -> pillBg
                                                                    else -> Color.Transparent
                                                                }
                                                            )
                                                            .then(
                                                                if (g == 2) Modifier.border(0.7.dp, tableBorderColor, RoundedCornerShape(6.dp))
                                                                else Modifier
                                                            )
                                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = if (g > 0) "$g" else "—",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = if (g > 0) FontWeight.Bold else FontWeight.Normal,
                                                            color = when {
                                                                g >= 3 -> Color.White
                                                                g == 2 -> textColor
                                                                g == 1 -> subtextColor
                                                                else -> subtextColor.copy(alpha = 0.55f)
                                                            }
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
}

