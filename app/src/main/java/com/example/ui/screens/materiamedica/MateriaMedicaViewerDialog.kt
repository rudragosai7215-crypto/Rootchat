package com.example.ui.screens.materiamedica

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CaseEntity
import com.example.data.ImportProgress
import com.example.data.MateriaMedicaEntity
import com.example.data.MateriaMedicaRepository
import com.example.data.RemedyNameEntity
import com.example.data.RemedyRelationshipRepository
import com.example.data.RemedyRelationshipSet
import com.example.data.SelectedRubric
import com.example.data.VisualMateriaMedicaCatalog
import com.example.ui.screens.caseflow.IosGroupedBox
import com.example.ui.screens.caseflow.IosHairlineDivider
import com.example.ui.screens.caseflow.IosInfoIconButton
import com.example.ui.screens.caseflow.IosSearchBar
import com.example.ui.screens.caseflow.IosSectionHeader
import com.example.ui.screens.caseflow.iosGroupedBorderColor
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBgBase
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightBgBase
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MateriaMedicaViewerDialog(
    remedyAbbreviation: String,
    initialFullName: String? = null,
    selectedRubrics: List<SelectedRubric> = emptyList(),
    caseEntity: CaseEntity? = null,
    initialSearchQuery: String = "",
    initialBookSource: String? = null,
    materiaMedicaRepository: MateriaMedicaRepository,
    onDismiss: () -> Unit,
    onImportRequested: ((Uri) -> Unit)? = null,
    onSelectRemedy: ((String) -> Unit)? = null,
    selectActionLabel: String = "Select",
    isDark: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && onImportRequested != null) {
            onImportRequested(uri)
        }
    }

    val textColor = if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1C1E)
    val subtextColor = if (isDark) Color(0xFF98989D) else Color(0xFF6E6E73)
    val surfaceBg = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
    val barBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val chipBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    var activeAbbrev by remember(remedyAbbreviation) { mutableStateOf(remedyAbbreviation) }
    var activeInitialFullName by remember(remedyAbbreviation, initialFullName) { mutableStateOf(initialFullName) }
    var navHistory by remember(remedyAbbreviation) { mutableStateOf<List<Pair<String, String?>>>(emptyList()) }

    var availableBooks by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeBook by remember { mutableStateOf(MateriaMedicaRepository.BOOK_BOERICKE) }
    var sections by remember { mutableStateOf<List<MateriaMedicaEntity>>(emptyList()) }
    var remedyDetails by remember { mutableStateOf<RemedyNameEntity?>(null) }
    var relationships by remember { mutableStateOf<RemedyRelationshipSet?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedSectionFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember(remedyAbbreviation, initialSearchQuery) { mutableStateOf(initialSearchQuery) }
    var showOnlyCaseMatches by remember { mutableStateOf(false) }
    var selectedRelBook by remember(activeAbbrev) { mutableStateOf("All") }

    // Case terms (exact phrases + related words) for auto-highlighting
    val caseTerms = remember(selectedRubrics, caseEntity) {
        MateriaMedicaHighlightUtils.extractCaseTerms(selectedRubrics, caseEntity)
    }

    // Track which book was already loaded to avoid redundant duplicate SQL queries
    var lastLoadedBook by remember(activeAbbrev) { mutableStateOf<String?>(null) }

    // Load available books + sections + clinical relationships from repository on IO dispatcher
    LaunchedEffect(activeAbbrev) {
        isLoading = true
        selectedSectionFilter = null
        val details = withContext(Dispatchers.IO) { materiaMedicaRepository.getRemedyDetails(activeAbbrev) }
        remedyDetails = details

        val books = withContext(Dispatchers.IO) { materiaMedicaRepository.getAvailableBooksForRemedy(activeAbbrev) }
        availableBooks = books
        val preferred = initialBookSource?.let { initBook ->
            books.firstOrNull { it.equals(initBook, ignoreCase = true) }
        }
        val defaultBook = preferred ?: books.firstOrNull() ?: MateriaMedicaRepository.BOOK_BOERICKE
        lastLoadedBook = defaultBook
        activeBook = defaultBook
        val loaded = withContext(Dispatchers.IO) {
            if (books.isNotEmpty()) {
                materiaMedicaRepository.getSectionsForRemedySync(activeAbbrev, defaultBook)
            } else {
                materiaMedicaRepository.getSectionsForRemedySync(activeAbbrev)
            }
        }
        sections = loaded
        relationships = RemedyRelationshipRepository.getRelationshipsForRemedy(activeAbbrev, materiaMedicaRepository)
        isLoading = false
    }

    LaunchedEffect(activeAbbrev, activeBook) {
        if (availableBooks.isNotEmpty() && lastLoadedBook != activeBook) {
            lastLoadedBook = activeBook
            isLoading = true
            selectedSectionFilter = null
            sections = withContext(Dispatchers.IO) {
                materiaMedicaRepository.getSectionsForRemedySync(activeAbbrev, activeBook)
            }
            isLoading = false
        }
    }

    val remedyDisplayName = remedyDetails?.fullName ?: activeInitialFullName ?: activeAbbrev.uppercase()
    val remedyCommonName = remedyDetails?.commonName?.takeIf { it.isNotBlank() }
    val visualEntry = remember(activeAbbrev, remedyDisplayName) {
        VisualMateriaMedicaCatalog.findRemedy(activeAbbrev)
            ?: VisualMateriaMedicaCatalog.findRemedy(remedyDisplayName)
    }
    var showVisualRootChart by remember(activeAbbrev) { mutableStateOf(false) }

    // Offload text highlighting off UI Main Thread (with debounce while typing) to prevent lag on 20k+ char sections
    var sectionHighlightResults by remember(sections, isDark) {
        mutableStateOf<Map<Long, HighlightResult>>(emptyMap())
    }
    LaunchedEffect(sections, caseTerms, searchQuery, isDark) {
        val hasTerms = searchQuery.isNotBlank() ||
            caseTerms.exactPhrases.isNotEmpty() ||
            caseTerms.meaningPhrases.isNotEmpty() ||
            caseTerms.relatedWords.isNotEmpty()
        if (sections.isEmpty() || !hasTerms) {
            sectionHighlightResults = emptyMap()
            return@LaunchedEffect
        }
        if (searchQuery.isNotBlank()) {
            delay(130)
        }
        val computed = withContext(Dispatchers.Default) {
            sections.associate { sec ->
                sec.id to MateriaMedicaHighlightUtils.highlightMatches(
                    text = sec.symptomText,
                    terms = caseTerms,
                    isDark = isDark,
                    userQuery = searchQuery
                )
            }
        }
        sectionHighlightResults = computed
    }
    val totalExactMatchesCount = remember(sectionHighlightResults) {
        sectionHighlightResults.values.sumOf { it.exactMatchCount }
    }
    val totalWordMatchesCount = remember(sectionHighlightResults) {
        sectionHighlightResults.values.sumOf { it.wordMatchCount }
    }
    val totalMatchesCount = remember(totalExactMatchesCount, totalWordMatchesCount) {
        totalExactMatchesCount + totalWordMatchesCount
    }

    // Filter and prioritize sections:
    // 1. Highest priority — exact phrase match: sections with exact matches rank first
    // 2. Lower priority — related word matches: sections with word matches rank below exact matches
    val filteredSections = remember(sections, selectedSectionFilter, searchQuery, showOnlyCaseMatches, sectionHighlightResults) {
        val filtered = sections.filter { sec ->
            val matchesSection = selectedSectionFilter == null || sec.section.equals(selectedSectionFilter, ignoreCase = true)
            val res = sectionHighlightResults[sec.id]
            val totalMatches = res?.totalCount ?: 0
            val matchesSearch = searchQuery.isBlank() ||
                    sec.section.contains(searchQuery, ignoreCase = true) ||
                    sec.symptomText.contains(searchQuery, ignoreCase = true) ||
                    totalMatches > 0
            val matchesCaseFilter = !showOnlyCaseMatches || totalMatches > 0
            matchesSection && matchesSearch && matchesCaseFilter
        }

        filtered.sortedWith(
            compareByDescending<MateriaMedicaEntity> { sectionHighlightResults[it.id]?.exactMatchCount ?: 0 }
                .thenByDescending { sectionHighlightResults[it.id]?.wordMatchCount ?: 0 }
        )
    }

    val availableSections = remember(sections) {
        sections.map { it.section }.distinct()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f)
                .clip(RoundedCornerShape(20.dp)),
            color = surfaceBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Clean iPhone Navigation Header Bar
                Surface(color = barBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (navHistory.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        val prev = navHistory.last()
                                        navHistory = navHistory.dropLast(1)
                                        activeAbbrev = prev.first
                                        activeInitialFullName = prev.second
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = textColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = remedyDisplayName,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        letterSpacing = (-0.25).sp,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(accentTerracotta.copy(alpha = 0.14f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = activeAbbrev.uppercase(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentTerracotta,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (remedyCommonName != null) {
                                    Text(
                                        text = remedyCommonName,
                                        fontSize = 12.sp,
                                        color = subtextColor,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (onSelectRemedy != null) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            onSelectRemedy(activeAbbrev.uppercase())
                                            onDismiss()
                                        },
                                    color = accentTerracotta,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = selectActionLabel,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            IosInfoIconButton(
                                title = "Source Monograph",
                                guidance = MateriaMedicaRepository.bookDisplayTitle(activeBook),
                                isDark = isDark
                            )
                            Text(
                                text = "Done",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = accentTerracotta,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onDismiss)
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                IosHairlineDivider(isDark = isDark)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Clean Book Switcher Pills
                    if (availableBooks.isNotEmpty() || visualEntry != null) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (visualEntry != null) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(chipBg)
                                            .clickable { showVisualRootChart = true }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "RootChart",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            items(availableBooks) { bk ->
                                val isSel = activeBook.equals(bk, ignoreCase = true)
                                val label = when (bk) {
                                    MateriaMedicaRepository.BOOK_ALLEN -> "Allen's Keynotes"
                                    MateriaMedicaRepository.BOOK_CLARKE -> "Clarke Dict."
                                    MateriaMedicaRepository.BOOK_BOGER -> "Boger Synoptic"
                                    MateriaMedicaRepository.BOOK_KENT -> "Kent Lectures"
                                    else -> "Boericke"
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (isSel) accentTerracotta else chipBg)
                                        .clickable { activeBook = bk }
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
                    }

                    // Compact Case Match Filter Bar (Zero yellow AI box)
                    if (totalMatchesCount > 0) {
                        IosGroupedBox(isDark = isDark) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$totalMatchesCount case match${if (totalMatchesCount == 1) "" else "es"} highlighted",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (showOnlyCaseMatches) accentTerracotta else chipBg)
                                        .clickable { showOnlyCaseMatches = !showOnlyCaseMatches }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (showOnlyCaseMatches) "Show All" else "Matches Only",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (showOnlyCaseMatches) Color.White else accentTerracotta
                                    )
                                }
                            }
                        }
                    }

                    // Clean iOS Search Pill
                    IosSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Filter sections",
                        isDark = isDark
                    )

                    // Section Quick Jump Pills
                    if (availableSections.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                SectionChip(
                                    label = "All (${sections.size})",
                                    isSelected = selectedSectionFilter == null,
                                    onClick = { selectedSectionFilter = null },
                                    isDark = isDark
                                )
                            }
                            items(availableSections) { secName ->
                                val matchCount = sections.filter { it.section == secName }
                                    .sumOf { sectionHighlightResults[it.id]?.totalCount ?: 0 }
                                SectionChip(
                                    label = if (matchCount > 0) "$secName ($matchCount)" else secName,
                                    isSelected = selectedSectionFilter.equals(secName, ignoreCase = true),
                                    hasMatches = matchCount > 0,
                                    onClick = {
                                        selectedSectionFilter = if (selectedSectionFilter.equals(secName, ignoreCase = true)) null else secName
                                    },
                                    isDark = isDark
                                )
                            }
                        }
                    }

                    // Content View
                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = accentTerracotta,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    } else if (sections.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            IosGroupedBox(isDark = isDark) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No Entry Available",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp,
                                        color = textColor
                                    )
                                    Text(
                                        text = "$remedyDisplayName is not listed in ${MateriaMedicaRepository.bookDisplayTitle(activeBook)}.",
                                        fontSize = 12.5.sp,
                                        color = subtextColor
                                    )
                                }
                            }
                        }
                    } else if (filteredSections.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching sections",
                                fontSize = 13.sp,
                                color = subtextColor
                            )
                        }
                    } else {
                        // Display Relationships & Sections in LazyColumn
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            val activeRels = relationships
                            if (activeRels != null && !activeRels.isEmpty && selectedSectionFilter == null && searchQuery.isBlank()) {
                                item {
                                    val bookSources = remember(activeRels) {
                                        listOf("All") + activeRels.bySource.map { it.bookSource }.distinct()
                                    }
                                    val selectedSourceEntry = remember(activeRels, selectedRelBook) {
                                        if (selectedRelBook == "All") null
                                        else activeRels.bySource.firstOrNull { it.bookSource.equals(selectedRelBook, ignoreCase = true) }
                                    }
                                    val displayComp = selectedSourceEntry?.complementary ?: activeRels.complementary
                                    val displayFollows = selectedSourceEntry?.followsWell ?: activeRels.followsWell
                                    val displayAnt = selectedSourceEntry?.antidotes ?: activeRels.antidotes
                                    val displayInim = selectedSourceEntry?.inimical ?: activeRels.inimical
                                    val displayCmp = selectedSourceEntry?.compare ?: activeRels.compare

                                    fun openRelated(targetAbbr: String) {
                                        navHistory = navHistory + (activeAbbrev to remedyDisplayName)
                                        activeAbbrev = targetAbbr
                                        activeInitialFullName = null
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IosSectionHeader(
                                            title = "Clinical Relationships",
                                            trailingText = "Tap remedy",
                                            isDark = isDark
                                        )
                                        IosGroupedBox(isDark = isDark) {
                                            // Source Filter Strip inside Relationships Card
                                            if (bookSources.size > 2) {
                                                LazyRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                                ) {
                                                    items(bookSources) { srcName ->
                                                        val isSelSrc = selectedRelBook.equals(srcName, ignoreCase = true)
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(if (isSelSrc) accentTerracotta else chipBg)
                                                                .clickable { selectedRelBook = srcName }
                                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                                        ) {
                                                            Text(
                                                                text = srcName,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = if (isSelSrc) FontWeight.SemiBold else FontWeight.Medium,
                                                                color = if (isSelSrc) Color.White else textColor,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                IosHairlineDivider(isDark)
                                            }

                                            if (activeRels.durationInfo != null) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "DURATION OF ACTION",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.35.sp,
                                                        color = subtextColor
                                                    )
                                                    Text(
                                                        text = "${activeRels.durationInfo.durationLabel} · ${activeRels.durationInfo.actionCategory}",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentSage
                                                    )
                                                }
                                                IosHairlineDivider(isDark)
                                            }

                                            var needsDivider = false
                                            if (displayComp.isNotEmpty()) {
                                                val compBySrc = if (selectedSourceEntry != null) emptyList() else activeRels.bySource.mapNotNull { s ->
                                                    if (s.complementary.isNotEmpty()) s.bookSource to s.complementary else null
                                                }
                                                RelationshipPillGroup(
                                                    title = "Complementary",
                                                    remedies = displayComp,
                                                    sourceRows = compBySrc,
                                                    tintColor = accentSage,
                                                    subtextColor = subtextColor,
                                                    chipBg = chipBg,
                                                    onTapRemedy = ::openRelated
                                                )
                                                needsDivider = true
                                            }
                                            if (displayFollows.isNotEmpty()) {
                                                if (needsDivider) IosHairlineDivider(isDark)
                                                val fwBySrc = if (selectedSourceEntry != null) emptyList() else activeRels.bySource.mapNotNull { s ->
                                                    if (s.followsWell.isNotEmpty()) s.bookSource to s.followsWell else null
                                                }
                                                RelationshipPillGroup(
                                                    title = "Follows Well",
                                                    remedies = displayFollows,
                                                    sourceRows = fwBySrc,
                                                    tintColor = accentTerracotta,
                                                    subtextColor = subtextColor,
                                                    chipBg = chipBg,
                                                    onTapRemedy = ::openRelated
                                                )
                                                needsDivider = true
                                            }
                                            if (displayAnt.isNotEmpty()) {
                                                if (needsDivider) IosHairlineDivider(isDark)
                                                val antBySrc = if (selectedSourceEntry != null) emptyList() else activeRels.bySource.mapNotNull { s ->
                                                    if (s.antidotes.isNotEmpty()) s.bookSource to s.antidotes else null
                                                }
                                                RelationshipPillGroup(
                                                    title = "Antidotes",
                                                    remedies = displayAnt,
                                                    sourceRows = antBySrc,
                                                    tintColor = if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00),
                                                    subtextColor = subtextColor,
                                                    chipBg = chipBg,
                                                    onTapRemedy = ::openRelated
                                                )
                                                needsDivider = true
                                            }
                                            if (displayInim.isNotEmpty()) {
                                                if (needsDivider) IosHairlineDivider(isDark)
                                                val inimBySrc = if (selectedSourceEntry != null) emptyList() else activeRels.bySource.mapNotNull { s ->
                                                    if (s.inimical.isNotEmpty()) s.bookSource to s.inimical else null
                                                }
                                                RelationshipPillGroup(
                                                    title = "Inimical (Avoid Sequence)",
                                                    remedies = displayInim,
                                                    sourceRows = inimBySrc,
                                                    tintColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828),
                                                    subtextColor = subtextColor,
                                                    chipBg = chipBg,
                                                    onTapRemedy = ::openRelated
                                                )
                                                needsDivider = true
                                            }
                                            if (displayCmp.isNotEmpty()) {
                                                if (needsDivider) IosHairlineDivider(isDark)
                                                val cmpBySrc = if (selectedSourceEntry != null) emptyList() else activeRels.bySource.mapNotNull { s ->
                                                    if (s.compare.isNotEmpty()) s.bookSource to s.compare else null
                                                }
                                                RelationshipPillGroup(
                                                    title = "Compare / Similar",
                                                    remedies = displayCmp,
                                                    sourceRows = cmpBySrc,
                                                    tintColor = subtextColor,
                                                    subtextColor = subtextColor,
                                                    chipBg = chipBg,
                                                    onTapRemedy = ::openRelated
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            items(filteredSections, key = { it.id }) { sec ->
                                val highlightRes = sectionHighlightResults[sec.id]
                                val annotatedText = highlightRes?.annotatedText ?: remember(sec.id, sec.symptomText) {
                                    AnnotatedString(sec.symptomText)
                                }
                                val matchCount = highlightRes?.totalCount ?: 0
                                val textChunks = remember(annotatedText) {
                                    if (annotatedText.length <= 4000) {
                                        listOf(annotatedText)
                                    } else {
                                        val chunks = mutableListOf<AnnotatedString>()
                                        var pos = 0
                                        while (pos < annotatedText.length) {
                                            val maxEnd = (pos + 3600).coerceAtMost(annotatedText.length)
                                            val splitAt = if (maxEnd < annotatedText.length) {
                                                val nl = annotatedText.text.lastIndexOf('\n', maxEnd)
                                                val dot = annotatedText.text.lastIndexOf(". ", maxEnd)
                                                val sp = annotatedText.text.lastIndexOf(' ', maxEnd)
                                                when {
                                                    nl > pos + 1500 -> nl + 1
                                                    dot > pos + 1500 -> dot + 2
                                                    sp > pos + 1500 -> sp + 1
                                                    else -> maxEnd
                                                }
                                            } else {
                                                maxEnd
                                            }
                                            chunks.add(annotatedText.subSequence(pos, splitAt))
                                            pos = splitAt
                                        }
                                        chunks
                                    }
                                }

                                IosGroupedBox(isDark = isDark) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sec.section.lowercase().replaceFirstChar { it.uppercase() },
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            color = accentTerracotta
                                        )

                                        if (matchCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(accentTerracotta.copy(alpha = 0.14f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "$matchCount match${if (matchCount > 1) "es" else ""}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentTerracotta
                                                )
                                            }
                                        }
                                    }
                                    IosHairlineDivider(isDark)
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        textChunks.forEach { chunk ->
                                            Text(
                                                text = chunk,
                                                fontSize = 14.sp,
                                                lineHeight = 20.5.sp,
                                                color = textColor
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

    if (showVisualRootChart && visualEntry != null) {
        Dialog(
            onDismissRequest = { showVisualRootChart = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            VisualMateriaMedicaScreen(
                isDark = isDark,
                entry = visualEntry,
                materiaMedicaRepository = materiaMedicaRepository,
                onClose = { showVisualRootChart = false }
            )
        }
    }
}

@Composable
private fun SectionChip(
    label: String,
    isSelected: Boolean,
    hasMatches: Boolean = false,
    onClick: () -> Unit,
    isDark: Boolean
) {
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val activeBg = accent
    val inactiveBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val contentColor = when {
        isSelected -> Color.White
        hasMatches -> accent
        else -> if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1C1E)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (isSelected) activeBg else inactiveBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected || hasMatches) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipPillGroup(
    title: String,
    remedies: List<String>,
    sourceRows: List<Pair<String, List<String>>> = emptyList(),
    tintColor: Color,
    subtextColor: Color,
    chipBg: Color,
    onTapRemedy: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = tintColor
        )
        if (sourceRows.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sourceRows.forEach { (bookName, list) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = bookName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = subtextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .width(66.dp)
                                .padding(top = 6.dp)
                        )
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            list.forEach { abbr ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(chipBg)
                                        .clickable { onTapRemedy(abbr) }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = abbr.uppercase(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tintColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                remedies.forEach { abbr ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(chipBg)
                            .clickable { onTapRemedy(abbr) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = abbr.uppercase(),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tintColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
