package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.data.KentObservationsCatalog
import com.example.data.RepertoryRepository
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TABULAR_NUMS
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class MonthlyBucket(
    val label: String,
    val totalCount: Int,
    val isCurrentMonth: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    caseList: List<CaseEntity>,
    totalCases: Int,
    acuteCases: Int,
    chronicCases: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val completedCount = remember(caseList) { caseList.count { it.isCompleted } }
    val draftCount = remember(totalCases, completedCount) { (totalCases - completedCount).coerceAtLeast(0) }
    val completionPct = remember(totalCases, completedCount) {
        if (totalCases > 0) (completedCount * 100) / totalCases else 0
    }

    // 6-Month Activity Trend
    val monthlyBuckets = remember(caseList) {
        val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())
        val cal = Calendar.getInstance()
        val nowYear = cal.get(Calendar.YEAR)
        val nowMonth = cal.get(Calendar.MONTH)
        val list = mutableListOf<MonthlyBucket>()
        for (offset in 5 downTo 0) {
            val slot = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val yr = slot.get(Calendar.YEAR)
            val mo = slot.get(Calendar.MONTH)
            val cnt = caseList.count { c ->
                val cCal = Calendar.getInstance().apply { timeInMillis = c.dateCreated }
                cCal.get(Calendar.YEAR) == yr && cCal.get(Calendar.MONTH) == mo
            }
            list.add(
                MonthlyBucket(
                    label = monthFmt.format(slot.time),
                    totalCount = cnt,
                    isCurrentMonth = (yr == nowYear && mo == nowMonth)
                )
            )
        }
        list
    }

    // Top Prescribed Remedies
    val topRemedies = remember(caseList) {
        caseList
            .filter { it.prescribedRemedy.isNotBlank() }
            .groupBy { it.prescribedRemedyFullName.ifBlank { it.prescribedRemedy }.trim() }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
            .take(6)
    }

    // Chronic Miasm Distribution
    val miasmCounts = remember(caseList) {
        caseList
            .filter { it.caseType.equals("CHRONIC", ignoreCase = true) && it.miasmaticEvaluation.isNotBlank() }
            .groupBy { it.miasmaticEvaluation.trim() }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
            .take(5)
    }

    // Potency Distribution
    val topPotencies = remember(caseList) {
        caseList
            .filter { it.potency.isNotBlank() }
            .groupBy { it.potency.trim().uppercase() }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
            .take(6)
    }

    // Repertory Books Used + Follow-up Outcomes
    val repertoryUsage = remember(caseList) {
        caseList
            .map { c ->
                val repKey = try {
                    ClinicalFormData.fromCaseEntity(c).repertoryType
                } catch (_: Exception) {
                    RepertoryRepository.REPERTORY_ORIGINAL_KENT
                }
                RepertoryRepository.repertoryDisplayTitle(repKey)
            }
            .groupBy { it }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
    }

    val followUpStats = remember(caseList) {
        var totalVisits = 0
        val obsCounts = mutableMapOf<Int, Int>()
        for (c in caseList) {
            val visits = try {
                ClinicalFormData.fromCaseEntity(c).followUpVisits
            } catch (_: Exception) {
                emptyList()
            }
            totalVisits += visits.size
            for (v in visits) {
                if (v.kentObservationId > 0) {
                    obsCounts[v.kentObservationId] = (obsCounts[v.kentObservationId] ?: 0) + 1
                }
            }
        }
        val topObs = obsCounts.entries.sortedByDescending { it.value }.take(4).mapNotNull { (id, cnt) ->
            KentObservationsCatalog.getById(id)?.let { obs -> "${obs.id}. ${obs.title}" to cnt }
        }
        Pair(totalVisits, topObs)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Clinical analytics",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentTerracotta
                )
                Text(
                    text = "Practice Reports",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.35).sp,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Case volume, similimum patterns & potency habits",
                    fontSize = 12.5.sp,
                    color = subtextColor
                )
            }
        }

        // 1. 3-Metric Clinical Overview Strip (Matches Home Rhythm)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReportKpiCell(
                        value = "$totalCases",
                        label = "Total cases",
                        valueColor = textColor,
                        subtextColor = subtextColor,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(0.8.dp).height(26.dp).background(dividerColor))
                    ReportKpiCell(
                        value = "$completedCount ($completionPct%)",
                        label = "Completed",
                        valueColor = accentSage,
                        subtextColor = subtextColor,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(0.8.dp).height(26.dp).background(dividerColor))
                    ReportKpiCell(
                        value = "$draftCount",
                        label = "Open drafts",
                        valueColor = accentTerracotta,
                        subtextColor = subtextColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Primary Visual: 6-Month Consultation Activity Chart
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monthly consultation activity",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Last 6 months",
                            fontSize = 11.5.sp,
                            color = subtleColor,
                            maxLines = 1
                        )
                    }

                    val maxMonthly = (monthlyBuckets.maxOfOrNull { it.totalCount } ?: 0).coerceAtLeast(1)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        monthlyBuckets.forEach { bucket ->
                            val fraction = bucket.totalCount.toFloat() / maxMonthly.toFloat()
                            val barColor = if (bucket.isCurrentMonth) {
                                accentTerracotta
                            } else if (bucket.totalCount > 0) {
                                accentSage.copy(alpha = 0.72f)
                            } else {
                                pillBg
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = "${bucket.totalCount}",
                                    fontSize = 11.sp,
                                    fontWeight = if (bucket.isCurrentMonth) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (bucket.isCurrentMonth) accentTerracotta else subtextColor,
                                    style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.58f)
                                        .height((64f * fraction).coerceAtLeast(4f).dp)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(barColor)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = bucket.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (bucket.isCurrentMonth) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (bucket.isCurrentMonth) textColor else subtextColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Case Ratio Distribution (Properly Fitted Columns)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Case ratio distribution",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = textColor
                    )

                    if (totalCases == 0) {
                        Text(
                            text = "No cases recorded yet to compute protocol ratios.",
                            fontSize = 12.5.sp,
                            color = subtextColor
                        )
                    } else {
                        val acutePct = (acuteCases.toFloat() / totalCases * 100).toInt()
                        val chronicPct = 100 - acutePct

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Acute: $acuteCases ($acutePct%)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentTerracotta,
                                style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Chronic: $chronicCases ($chronicPct%)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentSage,
                                style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        LinearProgressIndicator(
                            progress = { if (totalCases > 0) acuteCases.toFloat() / totalCases else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = accentTerracotta,
                            trackColor = accentSage
                        )
                    }
                }
            }
        }

        // 4. Top Prescribed Similimums
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Most prescribed remedies",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = textColor
                    )

                    if (topRemedies.isEmpty()) {
                        Text(
                            text = "Prescribe remedies in Acute, Chronic or Quick cases to build rankings.",
                            fontSize = 12.5.sp,
                            color = subtextColor
                        )
                    } else {
                        val maxCount = topRemedies.maxOfOrNull { it.second } ?: 1
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            topRemedies.forEach { (remedy, count) ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = remedy,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$count ${if (count == 1) "case" else "cases"}",
                                            fontSize = 11.5.sp,
                                            color = subtextColor,
                                            style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
                                            maxLines = 1
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { count.toFloat() / maxCount },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = accentTerracotta,
                                        trackColor = pillBg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Chronic Miasmatic Breakdown & Potency Preferences
        if (miasmCounts.isNotEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Chronic miasmatic profile",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = textColor
                        )
                        val mMax = miasmCounts.maxOfOrNull { it.second } ?: 1
                        miasmCounts.forEach { (miasm, cnt) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = miasm,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$cnt",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentSage,
                                        style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
                                        maxLines = 1
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { cnt.toFloat() / mMax },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = accentSage,
                                    trackColor = pillBg
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Potency preferences",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = textColor
                    )

                    if (topPotencies.isEmpty()) {
                        Text(
                            text = "Potency distribution populates as prescriptions are completed.",
                            fontSize = 12.5.sp,
                            color = subtextColor
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topPotencies.forEach { (potency, count) ->
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(pillBg)
                                        .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = potency,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            color = textColor,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "$count ${if (count == 1) "case" else "cases"}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = accentTerracotta,
                                            style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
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

        // 6. Repertory Books Used
        if (repertoryUsage.isNotEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Repertory books used",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = textColor
                        )
                        val rMax = repertoryUsage.maxOfOrNull { it.second } ?: 1
                        repertoryUsage.forEach { (bookTitle, cnt) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bookTitle,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$cnt ${if (cnt == 1) "case" else "cases"}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentTerracotta,
                                        style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
                                        maxLines = 1
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { cnt.toFloat() / rMax },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = accentTerracotta,
                                    trackColor = pillBg
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Follow-Up & Kent Observation Outcomes
        if (followUpStats.first > 0) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Follow-up & Kent observations",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${followUpStats.first} visits logged",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentSage
                            )
                        }
                        if (followUpStats.second.isNotEmpty()) {
                            followUpStats.second.forEach { (obsLabel, cnt) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = obsLabel,
                                        fontSize = 12.5.sp,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$cnt×",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentSage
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

@Composable
private fun ReportKpiCell(
    value: String,
    label: String,
    valueColor: Color,
    subtextColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = valueColor,
            style = TextStyle(fontFeatureSettings = TABULAR_NUMS),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = subtextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
