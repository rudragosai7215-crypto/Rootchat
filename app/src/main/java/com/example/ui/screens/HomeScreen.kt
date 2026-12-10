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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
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
    onNavigateToMateriaMedica: (() -> Unit)? = null,
    onNavigateToProfile: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val cardSurface = if (isDark) DarkGlassSurface else LightGlassSurface
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onNavigateToMateriaMedica != null) {
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(0.8.dp, borderColor, CircleShape)
                                .clickable { onNavigateToMateriaMedica() },
                            color = cardSurface,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = "Materia Medica",
                                    tint = textColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(0.8.dp, borderColor, CircleShape)
                            .clickable { onToggleTheme?.invoke() },
                        color = cardSurface,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDark) Icons.Filled.WbSunny else Icons.Filled.NightsStay,
                                contentDescription = "Toggle Theme",
                                tint = if (isDark) Color(0xFFF3D07A) else textColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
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
                        text = "Search patient, complaint or remedy...",
                        fontSize = 13.5.sp,
                        color = subtleColor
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
                            text = if (searchQuery.isNotEmpty()) "No matching cases found" else "No consultations yet",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) {
                                "Try a different patient, complaint or remedy keyword."
                            } else {
                                "Tap Acute Case or Chronic Case above to begin."
                            },
                            fontSize = 12.5.sp,
                            color = subtextColor,
                            textAlign = TextAlign.Center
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

        // Subtle Hahnemann Footnote
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\"The highest ideal of cure is rapid, gentle and permanent restoration of health.\" — Organon §2",
                    fontFamily = InterFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = subtleColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun BotanicalLeafBranch(
    modifier: Modifier = Modifier,
    tint: Color = SageGreenPrimary.copy(alpha = 0.5f)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val stemPath = Path().apply {
            moveTo(w * 0.92f, h * 0.08f)
            quadraticTo(w * 0.5f, h * 0.45f, w * 0.08f, h * 0.92f)
        }
        drawPath(
            path = stemPath,
            color = tint,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        val leafConfigs = listOf(
            Triple(w * 0.82f, h * 0.16f, -30f),
            Triple(w * 0.68f, h * 0.28f, 35f),
            Triple(w * 0.52f, h * 0.42f, -32f),
            Triple(w * 0.38f, h * 0.56f, 38f),
            Triple(w * 0.24f, h * 0.72f, -35f),
            Triple(w * 0.12f, h * 0.86f, 32f)
        )

        for ((lx, ly, rot) in leafConfigs) {
            drawContext.canvas.save()
            drawContext.canvas.translate(lx, ly)
            drawContext.canvas.rotate(rot)
            val leafPath = Path().apply {
                moveTo(0f, 0f)
                quadraticTo(10.dp.toPx(), -5.dp.toPx(), 18.dp.toPx(), 0f)
                quadraticTo(10.dp.toPx(), 5.dp.toPx(), 0f, 0f)
            }
            drawPath(
                path = leafPath,
                color = tint,
                style = Stroke(width = 1.3.dp.toPx())
            )
            drawContext.canvas.restore()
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
                    fontSize = 11.5.sp,
                    color = subtextColor,
                    maxLines = 1,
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

    val initials = remember(caseEntity.patientName) {
        val parts = caseEntity.patientName.trim().split(" ").filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "PT"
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
                text = initials,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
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
            val secondaryLine = complaintSummary.ifBlank {
                buildString {
                    if (caseEntity.patientAge.isNotBlank()) append("${caseEntity.patientAge}y")
                    if (caseEntity.patientGender.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(caseEntity.patientGender)
                    }
                    if (isEmpty()) append(if (isAcute) "Acute consultation" else "Chronic consultation")
                }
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
                    .clip(RoundedCornerShape(999.dp))
                    .background(avatarBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = rxName.ifBlank { if (isAcute) "Acute" else "Chronic" },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = avatarFg,
                    maxLines = 1
                )
            }
            Text(
                text = dateStr,
                fontSize = 11.sp,
                color = subtleColor
            )
        }
    }
}
