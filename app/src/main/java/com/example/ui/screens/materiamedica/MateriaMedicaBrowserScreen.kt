package com.example.ui.screens.materiamedica

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ImportProgress
import com.example.data.MateriaMedicaEntity
import com.example.data.MateriaMedicaRemedySummary
import com.example.data.MateriaMedicaRepository
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MateriaMedicaBrowserScreen(
    materiaMedicaRepository: MateriaMedicaRepository,
    importProgress: ImportProgress = ImportProgress(),
    onImportRequested: ((Uri) -> Unit)? = null,
    onOpenQuickRepertorization: (() -> Unit)? = null,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val tableBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    var searchMode by remember { mutableIntStateOf(0) } // 0 = By Remedy, 1 = By Symptom
    var selectedBook by remember { mutableStateOf(MateriaMedicaRepository.BOOK_ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedLetter by remember { mutableStateOf<Char?>(null) }
    var symptomResults by remember { mutableStateOf<List<MateriaMedicaEntity>>(emptyList()) }
    var isSearchingSymptoms by remember { mutableStateOf(false) }
    var viewingRemedyAbbrev by remember { mutableStateOf<String?>(null) }
    var viewingRemedyName by remember { mutableStateOf<String?>(null) }

    val allSummaries by materiaMedicaRepository.getAllRemediesSummary(selectedBook).collectAsState(initial = emptyList())
    val totalSections by materiaMedicaRepository.getTotalSectionCount().collectAsState(initial = 0)
    val distinctRemedies by materiaMedicaRepository.getDistinctRemedyCount().collectAsState(initial = 0)

    LaunchedEffect(searchMode, searchQuery, selectedBook) {
        if (searchMode == 1 && searchQuery.trim().length >= 3) {
            isSearchingSymptoms = true
            delay(200)
            symptomResults = materiaMedicaRepository.searchSymptomText(searchQuery, selectedBook)
            isSearchingSymptoms = false
        } else {
            symptomResults = emptyList()
            isSearchingSymptoms = false
        }
    }

    // Filter summaries by search query and letter
    val filteredSummaries = remember(allSummaries, searchQuery, selectedLetter, searchMode) {
        if (searchMode == 1) {
            emptyList()
        } else {
            allSummaries.filter { rem ->
                val matchesLetter = selectedLetter == null || rem.remedyFullName.startsWith(selectedLetter.toString(), ignoreCase = true)
                val matchesSearch = searchQuery.isBlank() ||
                        rem.remedyAbbreviation.contains(searchQuery, ignoreCase = true) ||
                        rem.remedyFullName.contains(searchQuery, ignoreCase = true)
                matchesLetter && matchesSearch
            }
        }
    }

    val alphabet = ('A'..'Z').toList()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedBook == MateriaMedicaRepository.BOOK_ALL) {
                        "5 Classical Materia Medicas"
                    } else {
                        selectedBook
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentTerracotta
                )
                Text(
                    text = "Materia Medica",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.35).sp,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (distinctRemedies > 0) {
                        "$distinctRemedies remedies · $totalSections sections"
                    } else {
                        "Boericke · Allen · Clarke · Boger · Kent"
                    },
                    fontSize = 12.sp,
                    color = subtextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Quick Repertorization Shortcut or Offline Status Badge
            if (onOpenQuickRepertorization != null) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.8.dp, accentTerracotta.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { onOpenQuickRepertorization() },
                    color = accentTerracotta.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Quick Repertorization",
                            tint = accentTerracotta,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Quick Rep",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTerracotta,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.8.dp, accentSage.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    color = accentSage.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = accentSage,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Offline",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentSage,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Classical Book Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            val bookOptions = listOf(
                MateriaMedicaRepository.BOOK_ALL to "All Books",
                MateriaMedicaRepository.BOOK_BOERICKE to "Boericke",
                MateriaMedicaRepository.BOOK_ALLEN to "Allen's Keynotes",
                MateriaMedicaRepository.BOOK_CLARKE to "Clarke Dict.",
                MateriaMedicaRepository.BOOK_BOGER to "Boger Synoptic",
                MateriaMedicaRepository.BOOK_KENT to "Kent Lectures"
            )
            items(bookOptions) { (bookKey, label) ->
                val isSel = selectedBook == bookKey
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.8.dp, if (isSel) accentTerracotta else tableBorderColor, RoundedCornerShape(8.dp))
                        .clickable { selectedBook = bookKey },
                    color = if (isSel) accentTerracotta else pillBg
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSel) Color.White else textColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search Mode Switcher (By Remedy | By Symptom Reverse Search)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(pillBg)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("By Remedy" to 0, "By Symptom" to 1).forEach { (label, modeIdx) ->
                val isSelected = searchMode == modeIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) cardBg else Color.Transparent)
                        .clickable {
                            searchMode = modeIdx
                            searchQuery = ""
                        }
                        .padding(vertical = 8.dp)
                        .testTag(if (modeIdx == 0) "mm_mode_remedy" else "mm_mode_symptom"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) accentTerracotta else subtextColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Import progress status
        if (importProgress.isImporting) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(0.8.dp, accentTerracotta, RoundedCornerShape(10.dp)),
                color = accentTerracotta.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = accentTerracotta,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = importProgress.currentStatus,
                        fontSize = 12.sp,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Field (natural height, never clipped!)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = if (searchMode == 0) {
                        "Search remedy (e.g. Arsenicum, Ars)"
                    } else {
                        "Search symptom (e.g. bleeding gums, worse night)"
                    },
                    fontSize = 13.sp,
                    color = subtleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = subtextColor,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = subtextColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mm_search_input"),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentTerracotta,
                unfocusedBorderColor = tableBorderColor,
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                focusedContainerColor = cardBg,
                unfocusedContainerColor = cardBg
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Alphabet Quick Jump Row (only in Remedy mode)
        if (searchMode == 0) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item {
                    LetterChip(
                        label = "All",
                        isSelected = selectedLetter == null,
                        onClick = { selectedLetter = null },
                        isDark = isDark
                    )
                }
                items(alphabet) { char ->
                    val hasRemedies = allSummaries.any { it.remedyFullName.startsWith(char.toString(), ignoreCase = true) }
                    LetterChip(
                        label = char.toString(),
                        isSelected = selectedLetter == char,
                        hasRemedies = hasRemedies,
                        onClick = {
                            selectedLetter = if (selectedLetter == char) null else char
                        },
                        isDark = isDark
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Content Area
        if (allSummaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
                    .border(0.8.dp, tableBorderColor, RoundedCornerShape(14.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                val activeBookName = when (selectedBook) {
                    MateriaMedicaRepository.BOOK_ALL -> "Materia Medica"
                    MateriaMedicaRepository.BOOK_ALLEN -> "Allen's Keynotes"
                    MateriaMedicaRepository.BOOK_CLARKE -> "Clarke's Dictionary"
                    MateriaMedicaRepository.BOOK_BOGER -> "Boger's Synoptic Key"
                    MateriaMedicaRepository.BOOK_KENT -> "Kent's Lectures"
                    else -> "Boericke Materia Medica"
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = accentTerracotta,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "Loading $activeBookName",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = textColor
                    )
                    Text(
                        text = "Preparing pre-bundled remedy monographs for offline lookup.",
                        fontSize = 12.sp,
                        color = subtextColor
                    )
                }
            }
        } else if (searchMode == 1) {
            val activeBookName = when (selectedBook) {
                MateriaMedicaRepository.BOOK_ALL -> "Materia Medica (5 books)"
                MateriaMedicaRepository.BOOK_ALLEN -> "Allen's Keynotes"
                MateriaMedicaRepository.BOOK_CLARKE -> "Clarke's Dictionary"
                MateriaMedicaRepository.BOOK_BOGER -> "Boger Synoptic"
                MateriaMedicaRepository.BOOK_KENT -> "Kent's Lectures"
                else -> "Boericke"
            }
            when {
                searchQuery.trim().length < 3 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = accentTerracotta,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Reverse Symptom Search",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = textColor
                            )
                            Text(
                                text = "Enter at least 3 characters (e.g. thirstless, dry cough, vertigo morning) to find matching $activeBookName remedies.",
                                fontSize = 12.5.sp,
                                color = subtextColor
                            )
                        }
                    }
                }
                isSearchingSymptoms -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accentTerracotta, modifier = Modifier.size(28.dp))
                    }
                }
                symptomResults.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No $activeBookName sections matched \"$searchQuery\"",
                            fontSize = 13.sp,
                            color = subtextColor
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(symptomResults, key = { it.id }) { item ->
                            SymptomMatchCard(
                                entity = item,
                                query = searchQuery,
                                onClick = {
                                    viewingRemedyAbbrev = item.remedyAbbreviation
                                    viewingRemedyName = item.remedyFullName
                                },
                                isDark = isDark,
                                tableBorderColor = tableBorderColor,
                                cardBg = cardBg,
                                pillBg = pillBg,
                                textColor = textColor,
                                subtextColor = subtextColor,
                                accentColor = accentTerracotta
                            )
                        }
                    }
                }
            }
        } else if (filteredSummaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No remedies match \"$searchQuery\"",
                    fontSize = 13.sp,
                    color = subtextColor
                )
            }
        } else {
            // Remedy List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredSummaries, key = { it.remedyAbbreviation }) { rem ->
                    RemedySummaryCard(
                        summary = rem,
                        onClick = {
                            viewingRemedyAbbrev = rem.remedyAbbreviation
                            viewingRemedyName = rem.remedyFullName
                        },
                        isDark = isDark,
                        tableBorderColor = tableBorderColor,
                        cardBg = cardBg,
                        textColor = textColor,
                        subtextColor = subtextColor
                    )
                }
            }
        }
    }

    // Modal Remedy Full Profile Dialog
    if (viewingRemedyAbbrev != null) {
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingRemedyAbbrev!!,
            initialFullName = viewingRemedyName,
            materiaMedicaRepository = materiaMedicaRepository,
            onDismiss = {
                viewingRemedyAbbrev = null
                viewingRemedyName = null
            },
            onImportRequested = onImportRequested,
            isDark = isDark
        )
    }
}

@Composable
private fun SymptomMatchCard(
    entity: MateriaMedicaEntity,
    query: String,
    onClick: () -> Unit,
    isDark: Boolean,
    tableBorderColor: Color,
    cardBg: Color,
    pillBg: Color,
    textColor: Color,
    subtextColor: Color,
    accentColor: Color
) {
    val snippetText = remember(entity.symptomText, query) {
        val raw = entity.symptomText.trim()
        val firstToken = query.trim().split("\\s+".toRegex()).firstOrNull { it.length >= 2 } ?: query.trim()
        val idx = raw.indexOf(firstToken, ignoreCase = true)
        if (idx <= 30 || raw.length <= 180) {
            if (raw.length > 180) raw.take(180).trimEnd() + "..." else raw
        } else {
            val start = (idx - 40).coerceAtLeast(0)
            val end = (start + 175).coerceAtMost(raw.length)
            "..." + raw.substring(start, end).trim() + if (end < raw.length) "..." else ""
        }
    }

    val tokens = remember(query) {
        query.trim().split("\\s+".toRegex()).filter { it.length >= 2 }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(0.8.dp, tableBorderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = cardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = entity.remedyAbbreviation.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1
                    )
                }

                Text(
                    text = entity.remedyFullName,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pillBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${entity.bookSource} · ${entity.section}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val annotated = remember(snippetText, tokens) {
                buildAnnotatedString {
                    var cursor = 0
                    val lower = snippetText.lowercase()
                    val matchRanges = mutableListOf<IntRange>()
                    for (t in tokens) {
                        val lt = t.lowercase()
                        var startIdx = lower.indexOf(lt)
                        while (startIdx >= 0) {
                            matchRanges.add(startIdx until (startIdx + lt.length))
                            startIdx = lower.indexOf(lt, startIdx + lt.length)
                        }
                    }
                    val sorted = matchRanges.sortedBy { it.first }
                    for (r in sorted) {
                        if (r.first < cursor) continue
                        if (r.first > cursor) append(snippetText.substring(cursor, r.first))
                        withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold)) {
                            append(snippetText.substring(r.first, r.last + 1))
                        }
                        cursor = r.last + 1
                    }
                    if (cursor < snippetText.length) {
                        append(snippetText.substring(cursor))
                    }
                }
            }

            Text(
                text = annotated,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = subtextColor
            )
        }
    }
}

@Composable
private fun RemedySummaryCard(
    summary: MateriaMedicaRemedySummary,
    onClick: () -> Unit,
    isDark: Boolean,
    tableBorderColor: Color,
    cardBg: Color,
    textColor: Color,
    subtextColor: Color
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(0.8.dp, tableBorderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = cardBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDark) TerracottaLight.copy(alpha = 0.16f) else TerracottaPrimary.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = summary.remedyAbbreviation.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) TerracottaLight else TerracottaPrimary,
                    maxLines = 1
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.remedyFullName,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.sectionCount} sections",
                    fontSize = 12.sp,
                    color = subtextColor,
                    maxLines = 1
                )
            }

            Icon(
                imageVector = Icons.Filled.MenuBook,
                contentDescription = "Read profile",
                tint = subtextColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LetterChip(
    label: String,
    isSelected: Boolean,
    hasRemedies: Boolean = true,
    onClick: () -> Unit,
    isDark: Boolean
) {
    val activeBg = if (isDark) TerracottaLight else TerracottaPrimary
    val inactiveBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val activeBorder = if (isDark) TerracottaLight else TerracottaPrimary
    val inactiveBorder = if (isDark) DarkGlassBorder else LightGlassBorder

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(0.8.dp, if (isSelected) activeBorder else inactiveBorder, RoundedCornerShape(8.dp))
            .clickable(enabled = hasRemedies, onClick = onClick),
        color = if (isSelected) activeBg else inactiveBg
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) Color.White else (if (hasRemedies) (if (isDark) CreamIvoryText else DarkBrownText) else (if (isDark) Color(0x44FFFFFF) else Color(0x44000000))),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            maxLines = 1
        )
    }
}
