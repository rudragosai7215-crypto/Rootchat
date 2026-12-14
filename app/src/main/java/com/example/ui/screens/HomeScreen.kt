package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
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

        // Today's / Upcoming Follow-Up Queue
        if (followUpQueue.isNotEmpty() && searchQuery.isBlank()) {
            item {
                val waGreen = if (isDark) Color(0xFF34D399) else Color(0xFF1F8A4C)
                val redColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                val pillBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Text(
                            text = "${followUpQueue.size} scheduled",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTerracotta
                        )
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
                                    .clickable { selectedFuTab = idx }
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

                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        isDark = isDark,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (visibleFollowUps.isEmpty()) {
                            Text(
                                text = when (selectedFuTab) {
                                    0 -> "No follow-ups due today"
                                    1 -> "No missed follow-ups"
                                    else -> "No upcoming follow-ups scheduled"
                                },
                                fontSize = 12.5.sp,
                                color = subtextColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                visibleFollowUps.forEachIndexed { idx, fu ->
                                    val badgeColor = when (fu.bucket) {
                                        FollowUpBucket.TODAY -> accentTerracotta
                                        FollowUpBucket.OVERDUE -> redColor
                                        FollowUpBucket.UPCOMING -> accentSage
                                    }
                                    val badgeText = when (fu.bucket) {
                                        FollowUpBucket.TODAY -> "Today"
                                        FollowUpBucket.OVERDUE -> "Due ${fu.dueDateStr}"
                                        FollowUpBucket.UPCOMING -> fu.dueDateStr
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenCase(fu.caseEntity.id) }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = fu.caseEntity.patientName.ifBlank { "Unnamed Patient" },
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(badgeColor.copy(alpha = 0.13f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(badgeText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = badgeColor)
                                            }
                                        }
                                        Text(
                                            text = fu.subtitle,
                                            fontSize = 12.sp,
                                            color = subtextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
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
                                                    },
                                                color = waGreen.copy(alpha = 0.13f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = waGreen, modifier = Modifier.size(12.dp))
                                                    Text("Remind", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = waGreen)
                                                }
                                            }

                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onMarkFollowUpDone(fu.caseEntity.id) },
                                                color = accentSage.copy(alpha = 0.13f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = accentSage, modifier = Modifier.size(12.dp))
                                                    Text("Done", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accentSage)
                                                }
                                            }

                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        onRescheduleFollowUp(fu.caseEntity.id, FollowUpQueueHelper.addDaysFormatted(7))
                                                    },
                                                color = pillBg
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = textColor, modifier = Modifier.size(11.dp))
                                                    Text("+7d", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                                                }
                                            }

                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onOpenCase(fu.caseEntity.id) },
                                                color = pillBg
                                            ) {
                                                Text(
                                                    text = "Open",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = textColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (idx < visibleFollowUps.lastIndex) {
                                        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Consultations Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Consultations",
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
        }

        // Clean Grouped List or Empty State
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
                            text = if (searchQuery.isNotEmpty()) "No matching cases" else "No consultations yet",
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

        item {
            Spacer(modifier = Modifier.height(8.dp))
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
