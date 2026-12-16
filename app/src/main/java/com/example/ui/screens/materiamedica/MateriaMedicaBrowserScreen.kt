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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.VisualMateriaMedicaCatalog
import com.example.data.VisualRemedyEntry
import com.example.data.VisualSymptomSearchHit
import com.example.ui.screens.caseflow.IosGroupedBox
import com.example.ui.screens.caseflow.IosGroupedListItem
import com.example.ui.screens.caseflow.IosHairlineDivider
import com.example.ui.screens.caseflow.IosSearchBar
import com.example.ui.screens.caseflow.IosSegmentedControl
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
    selectedBook: String = MateriaMedicaRepository.BOOK_ALL,
    preloadedSummaries: List<MateriaMedicaRemedySummary>? = null,
    preloadedDistinctRemedies: Int? = null,
    preloadedTotalSections: Int? = null,
    onSelectedBookChanged: (String) -> Unit = {},
    onOpenVisualRemedy: (VisualRemedyEntry) -> Unit = {},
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

    val isRootChartBook = selectedBook == MateriaMedicaRepository.BOOK_ROOTCHART

    var searchMode by rememberSaveable { mutableIntStateOf(0) } // 0 = By Remedy, 1 = By Symptom
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedLetter by rememberSaveable { mutableStateOf<Char?>(null) }
    var symptomResults by remember { mutableStateOf<List<MateriaMedicaEntity>>(emptyList()) }
    var isSearchingSymptoms by remember { mutableStateOf(false) }
    var viewingRemedyAbbrev by remember { mutableStateOf<String?>(null) }
    var viewingRemedyName by remember { mutableStateOf<String?>(null) }
    var viewingRemedyBook by remember { mutableStateOf<String?>(null) }

    val dbBookKey = if (isRootChartBook) MateriaMedicaRepository.BOOK_ALL else selectedBook
    val allSummaries = preloadedSummaries ?: materiaMedicaRepository.getAllRemediesSummary(dbBookKey).collectAsState(initial = emptyList()).value
    val totalSections = preloadedTotalSections ?: materiaMedicaRepository.getTotalSectionCount().collectAsState(initial = 0).value
    val distinctRemedies = preloadedDistinctRemedies ?: materiaMedicaRepository.getDistinctRemedyCount().collectAsState(initial = 0).value

    LaunchedEffect(searchMode, searchQuery, selectedBook) {
        if (!isRootChartBook && searchMode == 1 && searchQuery.trim().length >= 3) {
            isSearchingSymptoms = true
            delay(200)
            symptomResults = materiaMedicaRepository.searchSymptomText(searchQuery, selectedBook)
            isSearchingSymptoms = false
        } else {
            symptomResults = emptyList()
            isSearchingSymptoms = false
        }
    }

    val rootChartFiltered = remember(isRootChartBook, searchQuery, selectedLetter, searchMode) {
        if (!isRootChartBook || searchMode == 1) {
            emptyList()
        } else {
            VisualMateriaMedicaCatalog.ALL_REMEDIES.filter { rem ->
                val matchesLetter = selectedLetter == null ||
                    rem.name.startsWith(selectedLetter.toString(), ignoreCase = true)
                val matchesSearch = searchQuery.isBlank() ||
                    rem.name.contains(searchQuery, ignoreCase = true) ||
                    rem.abbreviation.contains(searchQuery, ignoreCase = true) ||
                    rem.metadataRows.any { it.value.contains(searchQuery, ignoreCase = true) }
                matchesLetter && matchesSearch
            }
        }
    }

    val rootChartSymptomHits = remember(isRootChartBook, searchMode, searchQuery) {
        if (isRootChartBook && searchMode == 1 && searchQuery.trim().length >= 3) {
            VisualMateriaMedicaCatalog.searchSymptoms(searchQuery)
        } else {
            emptyList()
        }
    }

    // Filter summaries by search query and letter
    val filteredSummaries = remember(allSummaries, searchQuery, selectedLetter, searchMode, isRootChartBook) {
        if (isRootChartBook || searchMode == 1) {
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
                    text = when {
                        isRootChartBook -> {
                            val count = VisualMateriaMedicaCatalog.ALL_REMEDIES.size
                            "$count ${if (count == 1) "remedy" else "remedies"} · RootChart"
                        }
                        distinctRemedies > 0 -> "$distinctRemedies remedies · $totalSections sections"
                        else -> "RootChart · Boericke · Allen · Clarke · Boger · Kent"
                    },
                    fontSize = 12.sp,
                    color = subtextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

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

        Spacer(modifier = Modifier.height(10.dp))

        // Classical & RootChart Book Filter Pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val bookOptions = listOf(
                MateriaMedicaRepository.BOOK_ALL to "All Books",
                MateriaMedicaRepository.BOOK_ROOTCHART to "RootChart",
                MateriaMedicaRepository.BOOK_BOERICKE to "Boericke",
                MateriaMedicaRepository.BOOK_ALLEN to "Allen's Keynotes",
                MateriaMedicaRepository.BOOK_CLARKE to "Clarke Dict.",
                MateriaMedicaRepository.BOOK_BOGER to "Boger Synoptic",
                MateriaMedicaRepository.BOOK_KENT to "Kent Lectures"
            )
            items(bookOptions) { (bookKey, label) ->
                val isSel = selectedBook == bookKey
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSel) accentTerracotta else pillBg)
                        .clickable { onSelectedBookChanged(bookKey) }
                        .testTag("mm_book_${bookKey.lowercase()}")
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSel) Color.White else textColor,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // iOS Segmented Control: By Remedy | By Symptom
        IosSegmentedControl(
            options = listOf("By Remedy", "By Symptom"),
            selectedIndex = searchMode,
            onSelect = { modeIdx ->
                searchMode = modeIdx
                searchQuery = ""
            },
            isDark = isDark,
            accentSelectedText = true,
            testTags = listOf("mm_mode_remedy", "mm_mode_symptom"),
            modifier = Modifier.fillMaxWidth()
        )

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

        // Clean iOS Search Pill
        IosSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = if (searchMode == 0) "Search remedy" else "Search symptom (3+ chars)",
            isDark = isDark,
            testTag = "mm_search_input"
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Alphabet Quick Jump Row (only in Remedy mode)
        if (searchMode == 0) {
            val activeLetters = remember(allSummaries, isRootChartBook) {
                if (isRootChartBook) {
                    VisualMateriaMedicaCatalog.ALL_REMEDIES
                        .mapNotNull { it.name.firstOrNull()?.uppercaseChar() }
                        .toSet()
                } else {
                    allSummaries
                        .mapNotNull { it.remedyFullName.firstOrNull()?.uppercaseChar() }
                        .toSet()
                }
            }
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
                    LetterChip(
                        label = char.toString(),
                        isSelected = selectedLetter == char,
                        hasRemedies = char in activeLetters,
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
        if (isRootChartBook) {
            if (searchMode == 1) {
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
                                    text = "Enter at least 3 characters (e.g. sacrum pubes, music)",
                                    fontSize = 12.5.sp,
                                    color = subtextColor
                                )
                            }
                        }
                    }
                    rootChartSymptomHits.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No RootChart sections matched \"$searchQuery\"",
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
                            items(rootChartSymptomHits) { hit ->
                                VisualSymptomMatchCard(
                                    hit = hit,
                                    query = searchQuery,
                                    onClick = { onOpenVisualRemedy(hit.entry) },
                                    isDark = isDark,
                                    pillBg = pillBg,
                                    textColor = textColor,
                                    subtextColor = subtextColor,
                                    accentColor = accentTerracotta
                                )
                            }
                        }
                    }
                }
            } else if (rootChartFiltered.isEmpty()) {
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(
                        items = rootChartFiltered,
                        key = { _, entry -> entry.key }
                    ) { idx, entry ->
                        IosGroupedListItem(
                            index = idx,
                            totalCount = rootChartFiltered.size,
                            isDark = isDark
                        ) {
                            RootChartSummaryRow(
                                entry = entry,
                                onClick = { onOpenVisualRemedy(entry) },
                                isDark = isDark,
                                textColor = textColor,
                                subtextColor = subtextColor
                            )
                        }
                    }
                }
            }
        } else if (allSummaries.isEmpty()) {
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
                                text = "Enter at least 3 characters (e.g. thirstless, dry cough)",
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
                                    viewingRemedyBook = item.bookSource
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
            // Remedy List (Virtualized LazyColumn preserving iOS Grouped Card border)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                itemsIndexed(
                    items = filteredSummaries,
                    key = { idx, rem -> "${rem.remedyAbbreviation.lowercase()}|${rem.remedyFullName}|$idx" }
                ) { idx, rem ->
                    IosGroupedListItem(
                        index = idx,
                        totalCount = filteredSummaries.size,
                        isDark = isDark
                    ) {
                        RemedySummaryRow(
                            summary = rem,
                            onClick = {
                                viewingRemedyAbbrev = rem.remedyAbbreviation
                                viewingRemedyName = rem.remedyFullName
                                viewingRemedyBook = if (selectedBook == MateriaMedicaRepository.BOOK_ALL) null else selectedBook
                            },
                            isDark = isDark,
                            textColor = textColor,
                            subtextColor = subtextColor
                        )
                    }
                }
            }
        }
    }

    // Modal Remedy Full Profile Dialog
    if (viewingRemedyAbbrev != null) {
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingRemedyAbbrev!!,
            initialFullName = viewingRemedyName,
            initialSearchQuery = if (searchMode == 1) searchQuery.trim() else "",
            initialBookSource = viewingRemedyBook,
            materiaMedicaRepository = materiaMedicaRepository,
            onDismiss = {
                viewingRemedyAbbrev = null
                viewingRemedyName = null
                viewingRemedyBook = null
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
        val idx = MateriaMedicaHighlightUtils.findBestMatchStartIndex(raw, query)
        if (idx <= 30 || raw.length <= 200) {
            if (raw.length > 200) raw.take(200).trimEnd() + "..." else raw
        } else {
            val start = (idx - 42).coerceAtLeast(0)
            val end = (start + 195).coerceAtMost(raw.length)
            "..." + raw.substring(start, end).trim() + if (end < raw.length) "..." else ""
        }
    }

    val highlightResult = remember(snippetText, query, isDark) {
        MateriaMedicaHighlightUtils.highlightMatches(
            text = snippetText,
            terms = HighlightTerms(),
            isDark = isDark,
            userQuery = query,
            allowWordFallbackForMultiWordQuery = true
        )
    }

    IosGroupedBox(
        isDark = isDark,
        modifier = Modifier.clickable(onClick = onClick)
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

            Text(
                text = highlightResult.annotatedText,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = subtextColor
            )
        }
    }
}

@Composable
private fun RemedySummaryRow(
    summary: MateriaMedicaRemedySummary,
    onClick: () -> Unit,
    isDark: Boolean,
    textColor: Color,
    subtextColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun RootChartSummaryRow(
    entry: VisualRemedyEntry,
    onClick: () -> Unit,
    isDark: Boolean,
    textColor: Color,
    subtextColor: Color
) {
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("rootchart_remedy_${entry.key}")
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = if (isDark) 0.16f else 0.12f))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entry.abbreviation.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.pins.size} keynotes · 15s visual",
                fontSize = 12.sp,
                color = subtextColor,
                maxLines = 1
            )
        }

        Icon(
            imageVector = Icons.Filled.MenuBook,
            contentDescription = "Read profile",
            tint = subtextColor,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun VisualSymptomMatchCard(
    hit: VisualSymptomSearchHit,
    query: String,
    onClick: () -> Unit,
    isDark: Boolean,
    pillBg: Color,
    textColor: Color,
    subtextColor: Color,
    accentColor: Color
) {
    val highlightResult = remember(hit.snippet, query, isDark) {
        MateriaMedicaHighlightUtils.highlightMatches(
            text = hit.snippet,
            terms = HighlightTerms(),
            isDark = isDark,
            userQuery = query,
            allowWordFallbackForMultiWordQuery = true
        )
    }

    IosGroupedBox(
        isDark = isDark,
        modifier = Modifier.clickable(onClick = onClick)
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
                        text = hit.entry.abbreviation.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1
                    )
                }

                Text(
                    text = hit.entry.name,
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
                        text = "RootChart · ${hit.section}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = highlightResult.annotatedText,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = subtextColor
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

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) activeBg else inactiveBg)
            .clickable(enabled = hasRemedies, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) Color.White else (if (hasRemedies) (if (isDark) CreamIvoryText else DarkBrownText) else (if (isDark) Color(0x44FFFFFF) else Color(0x44000000))),
            maxLines = 1
        )
    }
}
