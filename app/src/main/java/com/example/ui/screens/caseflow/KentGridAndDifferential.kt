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
                                            fontSize = 11.5.sp,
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
                                            fontSize = 11.5.sp,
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

