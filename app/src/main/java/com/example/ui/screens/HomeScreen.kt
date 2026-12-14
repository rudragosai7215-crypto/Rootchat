package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import com.example.data.ClinicProfileStore
import com.example.data.FollowUpBucket
import com.example.data.FollowUpQueueHelper
import com.example.data.WhatsAppShareHelper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TABULAR_NUMS
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    clinicianName: String,
    clinicianRole: String,
    totalCases: Int,
    acuteCases: Int,
    chronicCases: Int,
    caseList: List<CaseEntity>,
    onStartAcute: () -> Unit,
    onStartChronic: () -> Unit,
    onOpenCase: (String) -> Unit,
    onViewAllLibrary: () -> Unit,
    onNavigateToReports: (() -> Unit)? = null,
    onNavigateToProfile: (() -> Unit)? = null,
    onMarkFollowUpDone: (String) -> Unit = {},
    onRescheduleFollowUp: (String, String) -> Unit = { _, _ -> },
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val cardSurface = if (isDark) DarkGlassSurface else LightGlassSurface
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val followUpQueue = remember(caseList) {
        FollowUpQueueHelper.buildFollowUpQueue(caseList)
    }
    val todayFuCount = remember(followUpQueue) { followUpQueue.count { it.bucket == FollowUpBucket.TODAY } }
    val overdueFuCount = remember(followUpQueue) { followUpQueue.count { it.bucket == FollowUpBucket.OVERDUE } }
    val upcomingFuCount = remember(followUpQueue) { followUpQueue.count { it.bucket == FollowUpBucket.UPCOMING } }
    var selectedFuTab by remember(todayFuCount, overdueFuCount, upcomingFuCount) {
        mutableIntStateOf(
            when {
                todayFuCount > 0 -> 0
                overdueFuCount > 0 -> 1
                else -> 2
            }
        )
    }
    val visibleFollowUps = remember(followUpQueue, selectedFuTab) {
        val targetBucket = when (selectedFuTab) {
            0 -> FollowUpBucket.TODAY
            1 -> FollowUpBucket.OVERDUE
            else -> FollowUpBucket.UPCOMING
        }
        followUpQueue.filter { it.bucket == targetBucket }.take(6)
    }

    val filteredCases = remember(caseList, searchQuery) {
        if (searchQuery.isBlank()) {
            caseList.take(6)
        } else {
            val q = searchQuery.lowercase().trim()
            caseList.filter {
                val complaintSummary = ClinicalFormData.formatChiefComplaintSummary(it).lowercase()
                it.patientName.lowercase().contains(q) ||
                    complaintSummary.contains(q) ||
                    it.prescribedRemedy.lowercase().contains(q) ||
                    it.prescribedRemedyFullName.lowercase().contains(q)
            }.take(10)
        }
    }

    var openDatePopoverCaseId by remember { mutableStateOf<String?>(null) }
    var recentDoneBackup by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    androidx.compose.runtime.LaunchedEffect(recentDoneBackup) {
        if (recentDoneBackup != null) {
            kotlinx.coroutines.delay(5000)
            recentDoneBackup = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (recentDoneBackup != null) 84.dp else 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentTerracotta),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timeline,
                            contentDescription = "RootChart Logo",
                            tint = if (isDark) Color(0xFF111214) else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "RootChart",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            letterSpacing = (-0.4).sp,
                            color = textColor
                        )
                        Text(
                            text = "${clinicianName.ifBlank { "Clinician" }} • $clinicianRole",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = subtextColor
                        )
                    }
                }
            }
        }

        // Top Search Pill (Instant Patient / Remedy Lookup)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search patient, complaint or remedy",
                        fontSize = 13.5.sp,
                        color = subtleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = subtextColor,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Filled.Clear,
                                contentDescription = "Clear search",
                                tint = subtextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentTerracotta,
                    unfocusedBorderColor = borderColor,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    focusedContainerColor = cardSurface,
                    unfocusedContainerColor = cardSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // 2 Flat Protocol Action Cards (Acute / Chronic)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StartCaseBigCard(
                    title = "Acute Case",
                    subtitle = "Rapid onset & LS/MC",
                    accentColor = accentTerracotta,
                    isDark = isDark,
                    icon = Icons.Filled.Bolt,
                    testTag = "card_start_acute",
                    onClick = onStartAcute,
                    modifier = Modifier.weight(1f)
                )

                StartCaseBigCard(
                    title = "Chronic Case",
                    subtitle = "Constitutional & miasm",
                    accentColor = accentSage,
                    isDark = isDark,
                    icon = Icons.Filled.Spa,
                    testTag = "card_start_chronic",
                    onClick = onStartChronic,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Compact 1-Row Clinical Overview Strip (Replaces 3 heavy boxes)
        item {
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                isDark = isDark,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetricStripCell(
                        count = totalCases,
                        label = "Total Cases",
                        valueColor = textColor,
                        subtextColor = subtextColor,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(26.dp)
                            .background(dividerColor)
                    )
                    MetricStripCell(
                        count = acuteCases,
                        label = "Acute",
                        valueColor = accentTerracotta,
                        subtextColor = subtextColor,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(26.dp)
                            .background(dividerColor)
                    )
                    MetricStripCell(
                        count = chronicCases,
                        label = "Chronic",
                        valueColor = accentSage,
                        subtextColor = subtextColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Follow-up Queue (replaces Recent Consultations when search is blank)
        if (searchQuery.isBlank()) {
            item {
                val waGreen = if (isDark) Color(0xFF34D399) else Color(0xFF1F8A4C)
                val redColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                val amberColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
                val pillBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
                val summaryBoxBg = if (isDark) Color(0xFF222225) else Color(0xFFF3F2EE)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Follow-up Queue",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            letterSpacing = (-0.25).sp,
                            color = textColor
                        )
                        if (caseList.isNotEmpty()) {
                            Text(
                                text = "See all (${caseList.size})",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentTerracotta,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onViewAllLibrary() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("btn_view_all_library")
                            )
                        }
                    }

                    // Clean Segmented Pills (Today / Missed / Upcoming)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillBg)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            Triple(0, "Today ($todayFuCount)", accentTerracotta),
                            Triple(1, "Missed ($overdueFuCount)", redColor),
                            Triple(2, "Upcoming ($upcomingFuCount)", accentSage)
                        ).forEach { (idx, label, col) ->
                            val active = selectedFuTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) cardSurface else Color.Transparent)
                                    .clickable {
                                        openDatePopoverCaseId = null
                                        selectedFuTab = idx
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) col else subtextColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (visibleFollowUps.isEmpty()) {
                        GlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            isDark = isDark,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = when (selectedFuTab) {
                                    0 -> "No follow-ups due today"
                                    1 -> "No missed follow-ups"
                                    else -> "No upcoming follow-ups scheduled"
                                },
                                fontSize = 12.5.sp,
                                color = subtextColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            visibleFollowUps.forEach { fu ->
                                val isAcute = fu.caseEntity.caseType.equals("ACUTE", ignoreCase = true)
                                val typeCol = if (isAcute) accentTerracotta else accentSage
                                val badgeColor = when (fu.bucket) {
                                    FollowUpBucket.TODAY -> amberColor
                                    FollowUpBucket.OVERDUE -> redColor
                                    FollowUpBucket.UPCOMING -> accentSage
                                }
                                val badgeText = when (fu.bucket) {
                                    FollowUpBucket.TODAY -> "Today"
                                    FollowUpBucket.OVERDUE -> "Due ${fu.dueDateStr}"
                                    FollowUpBucket.UPCOMING -> fu.dueDateStr
                                }
                                val diagnosisText = fu.form.finalDiagnosis
                                    .ifBlank { fu.form.provisionalDiagnosis }
                                    .ifBlank { fu.caseEntity.clinicalDiagnosis }
                                    .ifBlank { "Not specified" }
                                val remedyText = listOf(
                                    fu.form.prescribedRemedyFullName
                                        .ifBlank { fu.caseEntity.prescribedRemedyFullName }
                                        .ifBlank { fu.form.prescribedRemedy.ifBlank { fu.caseEntity.prescribedRemedy } },
                                    fu.form.potency.ifBlank { fu.caseEntity.potency }
                                ).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Pending Similimum" }

                                GlassPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    isDark = isDark,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenCase(fu.caseEntity.id) }
                                            .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 13.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Top Row: Larger A/C Badge + Patient Name (tap opens case) + Clean Date Pill
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(typeCol.copy(alpha = 0.13f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (isAcute) "A" else "C",
                                                        fontFamily = InterFontFamily,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 17.sp,
                                                        color = typeCol
                                                    )
                                                }
                                                Text(
                                                    text = fu.caseEntity.patientName.ifBlank { "Unnamed Patient" },
                                                    fontFamily = InterFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            // Tappable Date Pill + Animated Frosted Date Popover
                                            Box {
                                                Surface(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .clickable {
                                                            openDatePopoverCaseId = if (openDatePopoverCaseId == fu.caseEntity.id) null else fu.caseEntity.id
                                                        },
                                                    color = badgeColor.copy(alpha = 0.12f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CalendarToday,
                                                            contentDescription = "Change date",
                                                            tint = badgeColor,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = badgeText,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = badgeColor
                                                        )
                                                    }
                                                }

                                                if (openDatePopoverCaseId == fu.caseEntity.id) {
                                                    val popVisible = remember(fu.caseEntity.id) {
                                                        MutableTransitionState(false).apply { targetState = true }
                                                    }
                                                    val popBg = if (isDark) Color(0xEA2B2B30) else Color(0xF6FFFFFF)
                                                    val popBorder = if (isDark) Color(0x30FFFFFF) else Color(0x18141413)
                                                    Popup(
                                                        alignment = Alignment.TopEnd,
                                                        offset = IntOffset(0, 74),
                                                        onDismissRequest = { openDatePopoverCaseId = null },
                                                        properties = PopupProperties(focusable = true)
                                                    ) {
                                                        androidx.compose.animation.AnimatedVisibility(
                                                            visibleState = popVisible,
                                                            enter = scaleIn(
                                                                animationSpec = spring(
                                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                    stiffness = Spring.StiffnessMediumLow
                                                                ),
                                                                transformOrigin = TransformOrigin(1f, 0f)
                                                            ) + fadeIn(),
                                                            exit = scaleOut(transformOrigin = TransformOrigin(1f, 0f)) + fadeOut()
                                                        ) {
                                                            Surface(
                                                                shape = RoundedCornerShape(14.dp),
                                                                color = popBg,
                                                                shadowElevation = 14.dp,
                                                                modifier = Modifier
                                                                    .width(172.dp)
                                                                    .border(0.8.dp, popBorder, RoundedCornerShape(14.dp))
                                                            ) {
                                                                Column(modifier = Modifier.padding(4.dp)) {
                                                                    listOf(
                                                                        "Today" to FollowUpQueueHelper.addDaysFormatted(0),
                                                                        "+3 Days" to FollowUpQueueHelper.addDaysFormatted(3),
                                                                        "+7 Days" to FollowUpQueueHelper.addDaysFormatted(7),
                                                                        "+15 Days" to FollowUpQueueHelper.addDaysFormatted(15)
                                                                    ).forEach { (lbl, dateVal) ->
                                                                        Row(
                                                                            modifier = Modifier
                                                                                .fillMaxWidth()
                                                                                .clip(RoundedCornerShape(9.dp))
                                                                                .clickable {
                                                                                    openDatePopoverCaseId = null
                                                                                    onRescheduleFollowUp(fu.caseEntity.id, dateVal)
                                                                                }
                                                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                                            verticalAlignment = Alignment.CenterVertically
                                                                        ) {
                                                                            Text(lbl, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                                                                            Text(dateVal.substringBeforeLast("/"), fontSize = 11.sp, color = subtextColor)
                                                                        }
                                                                    }
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                                                            .height(0.7.dp)
                                                                            .background(popBorder)
                                                                    )
                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .clip(RoundedCornerShape(9.dp))
                                                                            .clickable {
                                                                                openDatePopoverCaseId = null
                                                                                val cal = Calendar.getInstance()
                                                                                DatePickerDialog(
                                                                                    context,
                                                                                    { _, year, month, dayOfMonth ->
                                                                                        val picked = String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month + 1, year)
                                                                                        onRescheduleFollowUp(fu.caseEntity.id, picked)
                                                                                    },
                                                                                    cal.get(Calendar.YEAR),
                                                                                    cal.get(Calendar.MONTH),
                                                                                    cal.get(Calendar.DAY_OF_MONTH)
                                                                                ).show()
                                                                            }
                                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text("Calendar...", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = accentTerracotta)
                                                                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = accentTerracotta, modifier = Modifier.size(13.dp))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Middle Rounded Summary Box (Diagnosis + Remedy)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(summaryBoxBg)
                                                .padding(horizontal = 13.dp, vertical = 11.dp),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = "Diagnosis:",
                                                    fontSize = 12.5.sp,
                                                    color = subtextColor,
                                                    modifier = Modifier.width(78.dp)
                                                )
                                                Text(
                                                    text = diagnosisText,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = "Remedy:",
                                                    fontSize = 12.5.sp,
                                                    color = subtextColor,
                                                    modifier = Modifier.width(78.dp)
                                                )
                                                Text(
                                                    text = remedyText,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentTerracotta,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        // Bottom Actions Row: Borderless clean Chat Bubble Remind (left) & Terracotta Done (right)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        val clinic = ClinicProfileStore.load(context, fu.caseEntity.workspaceId)
                                                        val msg = WhatsAppShareHelper.buildFollowUpReminderText(
                                                            caseEntity = fu.caseEntity,
                                                            dueDate = fu.dueDateStr,
                                                            clinicDetails = clinic,
                                                            clinicianName = clinicianName
                                                        )
                                                        WhatsAppShareHelper.openWhatsAppChat(context, fu.phone, msg)
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                                    contentDescription = "Remind on WhatsApp",
                                                    tint = waGreen,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Remind",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = waGreen
                                                )
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        openDatePopoverCaseId = null
                                                        recentDoneBackup = Triple(
                                                            fu.caseEntity.id,
                                                            fu.caseEntity.patientName.ifBlank { "Patient" },
                                                            fu.dueDateStr
                                                        )
                                                        onMarkFollowUpDone(fu.caseEntity.id)
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Mark Done",
                                                    tint = accentTerracotta,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Done",
                                                    fontSize = 13.sp,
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
                }
            }
        } else {
            // Search results view when user types in top search bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Matching Cases (${filteredCases.size})",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.25).sp,
                        color = textColor
                    )
                    Text(
                        text = "See all (${caseList.size})",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTerracotta,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onViewAllLibrary() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            if (filteredCases.isEmpty()) {
                item {
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        isDark = isDark
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentTerracotta.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MedicalServices,
                                    contentDescription = null,
                                    tint = accentTerracotta,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No matching cases",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                color = textColor
                            )
                        }
                    }
                }
            } else {
                item {
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        isDark = isDark,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredCases.forEachIndexed { index, caseItem ->
                                HomeCaseRow(
                                    caseEntity = caseItem,
                                    isDark = isDark,
                                    onClick = { onOpenCase(caseItem.id) }
                                )
                                if (index < filteredCases.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.8.dp,
                                        color = dividerColor,
                                        modifier = Modifier.padding(start = 62.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // Floating 5-sec Undo Bar when a follow-up is marked Done
    AnimatedVisibility(
        visible = recentDoneBackup != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        val backup = recentDoneBackup
        if (backup != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0xFF28282C) else Color(0xFF1C1C1E),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "${backup.second} marked done",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Case stays saved in Cases tab",
                            fontSize = 11.sp,
                            color = Color(0xFFA1A1AA)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentTerracotta,
                        modifier = Modifier.clickable {
                            onRescheduleFollowUp(backup.first, backup.third)
                            recentDoneBackup = null
                        }
                    ) {
                        Text(
                            text = "Undo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun MetricStripCell(
    count: Int,
    label: String,
    valueColor: Color,
    subtextColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$count",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            letterSpacing = (-0.3).sp,
            color = valueColor,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = TABULAR_NUMS)
        )
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = subtextColor,
            maxLines = 1
        )
    }
}

@Composable
private fun StartCaseBigCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    isDark: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val surfaceColor = if (isDark) DarkGlassSurface else LightGlassSurface
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val chevronColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag(testTag),
        color = surfaceColor,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = chevronColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = (-0.2).sp,
                    color = textColor,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = subtextColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeCaseRow(
    caseEntity: CaseEntity,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val isAcute = caseEntity.caseType.equals("ACUTE", ignoreCase = true)

    val avatarBg = if (isAcute) {
        if (isDark) TerracottaLight.copy(alpha = 0.18f) else TerracottaPrimary.copy(alpha = 0.12f)
    } else {
        if (isDark) SageGreenLight.copy(alpha = 0.18f) else SageGreenPrimary.copy(alpha = 0.12f)
    }
    val avatarFg = if (isAcute) {
        if (isDark) TerracottaLight else Color(0xFF9E3E1F)
    } else {
        if (isDark) SageGreenLight else Color(0xFF395C47)
    }

    val typeBadgeLetter = if (isAcute) "A" else "C"

    val diagnosisSummary = remember(caseEntity.clinicalDiagnosis) {
        val raw = caseEntity.clinicalDiagnosis.trim()
        when {
            raw.contains("Final:") -> {
                raw.split("|")
                    .find { it.contains("Final:") }
                    ?.replace("Final:", "")
                    ?.trim()
                    .orEmpty()
            }
            raw.contains("Provisional:") -> {
                raw.replace("Provisional:", "").trim()
            }
            else -> raw
        }
    }

    val complaintSummary = remember(caseEntity.chiefComplaint) {
        ClinicalFormData.formatChiefComplaintSummary(caseEntity)
    }

    val dateStr = remember(caseEntity.dateModified) {
        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(caseEntity.dateModified))
    }

    val rxName = remember(caseEntity.prescribedRemedyFullName, caseEntity.prescribedRemedy) {
        caseEntity.prescribedRemedyFullName.ifBlank { caseEntity.prescribedRemedy }.trim()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(avatarBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = typeBadgeLetter,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = avatarFg
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = caseEntity.patientName.ifBlank { "Unnamed Patient" },
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = (-0.15).sp,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val secondaryLine = diagnosisSummary.ifBlank {
                complaintSummary.ifBlank { "No diagnosis recorded" }
            }
            Text(
                text = secondaryLine,
                fontSize = 12.sp,
                color = subtextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 124.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(avatarBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = rxName.ifBlank { if (isAcute) "Acute" else "Chronic" },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = avatarFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = dateStr,
                fontSize = 11.sp,
                color = subtleColor,
                maxLines = 1
            )
        }
    }
}
