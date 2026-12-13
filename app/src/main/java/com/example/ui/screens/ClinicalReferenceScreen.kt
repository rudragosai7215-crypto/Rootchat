package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.ReferenceBookDao
import com.example.data.ReferenceSectionEntity
import com.example.data.RemedyDurationInfo
import com.example.data.RemedyRelationshipRepository
import com.example.data.RemedyRelationshipSet
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassBackgroundScaffold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClinicalReferenceScreen(
    referenceBookDao: ReferenceBookDao,
    isDark: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    // Tabs: 0 = Aphorisms (§1–291), 1 = Duration & Relations
    var activeTab by remember { mutableIntStateOf(0) }
    var organonEdition by remember { mutableStateOf("ORGANON_6") }
    var searchQuery by remember { mutableStateOf("") }
    var sections by remember { mutableStateOf<List<ReferenceSectionEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var expandedSectionIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var durationFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Acute, 2=Moderate, 3=Deep

    val allDurationProfiles = remember { RemedyRelationshipRepository.getAllDurationProfiles() }

    val activeBookKey = when (activeTab) {
        0 -> organonEdition
        else -> ""
    }

    LaunchedEffect(activeTab, organonEdition, searchQuery) {
        if (activeTab == 1) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        if (searchQuery.isNotBlank()) delay(180)
        val loaded = withContext(Dispatchers.IO) {
            if (searchQuery.isBlank()) {
                referenceBookDao.getSectionsByBook(activeBookKey)
            } else {
                referenceBookDao.searchBookSections(activeBookKey, searchQuery.trim())
            }
        }
        sections = loaded
        isLoading = false
    }

    val filteredDurations = remember(allDurationProfiles, durationFilter, searchQuery) {
        allDurationProfiles.filter { (dur, _) ->
            val catOk = when (durationFilter) {
                1 -> dur.approxWeeks == 0
                2 -> dur.approxWeeks in 1..3
                3 -> dur.approxWeeks >= 4
                else -> true
            }
            val q = searchQuery.trim()
            val searchOk = q.isBlank() || dur.abbreviation.contains(q, ignoreCase = true) ||
                dur.durationLabel.contains(q, ignoreCase = true)
            catOk && searchOk
        }
    }

    GlassBackgroundScaffold(isDark = isDark) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("btn_close_ref_hub")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textColor
                        )
                    }
                    Column {
                        Text(
                            text = "Classical study library",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentSage
                        )
                        Text(
                            text = "Study Hub",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.AutoStories,
                    contentDescription = null,
                    tint = accentSage,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(20.dp)
                )
            }

            // 2-Tab Selector: Aphorisms & Duration/Relations ONLY
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    0 to "Aphorisms (§1–291)",
                    1 to "Duration & Relations"
                )
                tabs.forEach { (idx, label) ->
                    val isSel = activeTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, if (isSel) accentTerracotta else borderColor, RoundedCornerShape(10.dp))
                            .clickable {
                                activeTab = idx
                                searchQuery = ""
                                expandedSectionIds = emptySet()
                            }
                            .testTag("ref_tab_$idx"),
                        color = if (isSel) accentTerracotta else pillBg
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSel) Color.White else textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Search Bar + Tab-Specific Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = when (activeTab) {
                                0 -> "Search aphorism (e.g. §153, LM scale, vital force)..."
                                else -> "Filter remedy (e.g. SULPH, ACON, CALC, PULS)..."
                            },
                            fontSize = 12.5.sp,
                            color = subtleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = subtextColor, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = subtextColor, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentTerracotta,
                        unfocusedBorderColor = borderColor,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedContainerColor = cardBg,
                        unfocusedContainerColor = cardBg
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (activeTab == 0) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            val is6 = organonEdition == "ORGANON_6"
                            EditionChip("6th Ed. (Boericke 1922)", is6, accentSage, borderColor, pillBg, textColor) {
                                organonEdition = "ORGANON_6"
                            }
                        }
                        item {
                            val is5 = organonEdition == "ORGANON_5"
                            EditionChip("5th Ed. (Dudgeon 1849)", is5, accentSage, borderColor, pillBg, textColor) {
                                organonEdition = "ORGANON_5"
                            }
                        }
                        item {
                            EditionChip("§153 Keynotes", false, accentTerracotta, borderColor, pillBg, textColor) {
                                searchQuery = "§153"
                            }
                        }
                        item {
                            EditionChip("§246 LM Scale", false, accentTerracotta, borderColor, pillBg, textColor) {
                                searchQuery = "§246"
                            }
                        }
                    }
                } else if (activeTab == 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            0 to "All (${allDurationProfiles.size})",
                            1 to "Acute (<1 wk)",
                            2 to "Moderate (1–3 wks)",
                            3 to "Deep (4–6+ wks)"
                        ).forEach { (id, lbl) ->
                            item {
                                val sel = durationFilter == id
                                EditionChip(lbl, sel, accentTerracotta, borderColor, pillBg, textColor) {
                                    durationFilter = id
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

            // Main Content
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accentTerracotta, modifier = Modifier.size(30.dp))
                }
            } else if (activeTab == 1) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Gibson-Miller & Boger Duration of Action · Classical Repetition Guide",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = subtextColor
                        )
                    }
                    items(filteredDurations, key = { it.first.abbreviation }) { (dur, rel) ->
                        DurationProfileCard(
                            dur = dur,
                            rel = rel,
                            isDark = isDark,
                            cardBg = cardBg,
                            borderColor = borderColor,
                            textColor = textColor,
                            subtextColor = subtextColor,
                            accentTerracotta = accentTerracotta,
                            accentSage = accentSage
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (sections.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching passages found for \"$searchQuery\".",
                                    fontSize = 13.sp,
                                    color = subtextColor
                                )
                            }
                        }
                    } else {
                        items(sections, key = { it.id }) { sec ->
                            val isLong = sec.contentText.length > 420
                            val isExpanded = !isLong || sec.id in expandedSectionIds
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(0.8.dp, borderColor, RoundedCornerShape(12.dp))
                                    .clickable(enabled = isLong) {
                                        expandedSectionIds = if (sec.id in expandedSectionIds) {
                                            expandedSectionIds - sec.id
                                        } else {
                                            expandedSectionIds + sec.id
                                        }
                                    },
                                color = cardBg
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = sec.chapterOrSection,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentTerracotta,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = sec.title,
                                                fontFamily = InterFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = textColor
                                            )
                                        }
                                        if (isLong) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null,
                                                tint = subtextColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (isExpanded) sec.contentText else sec.contentText.take(320) + "...",
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = textColor
                                    )

                                    if (sec.notesText.isNotBlank()) {
                                        AnimatedVisibility(visible = isExpanded) {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(0.8.dp, borderColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                                color = pillBg
                                            ) {
                                                Text(
                                                    text = sec.notesText,
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 16.5.sp,
                                                    color = subtextColor,
                                                    modifier = Modifier.padding(10.dp)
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

@Composable
private fun EditionChip(
    label: String,
    isSelected: Boolean,
    accent: Color,
    borderColor: Color,
    pillBg: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(0.8.dp, if (isSelected) accent else borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = if (isSelected) accent else pillBg
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) Color.White else textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationProfileCard(
    dur: RemedyDurationInfo,
    rel: RemedyRelationshipSet,
    isDark: Boolean,
    cardBg: Color,
    borderColor: Color,
    textColor: Color,
    subtextColor: Color,
    accentTerracotta: Color,
    accentSage: Color
) {
    val speedColor = when {
        dur.approxWeeks == 0 -> accentTerracotta
        dur.approxWeeks <= 3 -> if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00)
        else -> accentSage
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(12.dp)),
        color = cardBg
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dur.abbreviation,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = textColor
                )
                Surface(
                    color = speedColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = dur.actionCategory,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = speedColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Duration: ${dur.durationLabel}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = subtextColor
            )
            if (rel.sourceLabel.isNotBlank()) {
                Text(
                    text = "Source: ${rel.sourceLabel}",
                    fontSize = 10.5.sp,
                    color = subtextColor
                )
            }
            if (rel.complementary.isNotEmpty() || rel.followsWell.isNotEmpty() || rel.inimical.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (rel.complementary.isNotEmpty()) {
                        Text(
                            text = "Comp: ${rel.complementary.joinToString(", ")}",
                            fontSize = 11.sp,
                            color = accentSage
                        )
                    }
                    if (rel.followsWell.isNotEmpty()) {
                        Text(
                            text = "· Follows: ${rel.followsWell.take(4).joinToString(", ")}",
                            fontSize = 11.sp,
                            color = subtextColor
                        )
                    }
                    if (rel.inimical.isNotEmpty()) {
                        Text(
                            text = "· Avoid: ${rel.inimical.joinToString(", ")}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)
                        )
                    }
                }
            }
        }
    }
}
