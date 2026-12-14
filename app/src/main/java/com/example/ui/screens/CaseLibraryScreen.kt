package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.mutableIntStateOf
import com.example.data.PatientHistoryHelper
import com.example.data.PatientSummaryGroup
import com.example.ui.components.PatientHistoryDialog
import com.example.ui.components.PatientRxShareDialog
import com.example.ui.screens.caseflow.IosSegmentedControl
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.data.PdfExporter
import com.example.data.RepertoryRepository
import com.example.ui.theme.CaseTypeBadge
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LibraryFilter {
    ALL,
    ACUTE,
    CHRONIC,
    COMPLETED,
    DRAFTS
}

@Composable
fun CaseLibraryScreen(
    caseList: List<CaseEntity>,
    repertoryRepository: RepertoryRepository,
    onOpenCase: (String) -> Unit,
    onDuplicateCase: (String) -> Unit,
    onDeleteCase: (String) -> Unit,
    onNewCaseClicked: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var caseToDelete by remember { mutableStateOf<CaseEntity?>(null) }
    var libraryMode by remember { mutableIntStateOf(0) } // 0 = Cases, 1 = Patients
    var viewingPatientGroup by remember { mutableStateOf<PatientSummaryGroup?>(null) }
    var sharingRxCase by remember { mutableStateOf<CaseEntity?>(null) }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val inputBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder

    val patientGroups = remember(caseList, searchQuery) {
        val all = PatientHistoryHelper.buildPatientGroups(caseList)
        if (searchQuery.isBlank()) all
        else {
            val q = searchQuery.lowercase().trim()
            all.filter { g ->
                g.displayName.lowercase().contains(q) ||
                    g.phone.lowercase().contains(q) ||
                    g.visits.any { v ->
                        v.prescribedRemedy.lowercase().contains(q) ||
                            v.prescribedRemedyFullName.lowercase().contains(q) ||
                            v.clinicalDiagnosis.lowercase().contains(q)
                    }
            }
        }
    }

    viewingPatientGroup?.let { pg ->
        PatientHistoryDialog(
            patientName = pg.displayName,
            patientPhone = pg.phone,
            visits = pg.visits,
            isDark = isDark,
            onDismiss = { viewingPatientGroup = null },
            onOpenCase = onOpenCase
        )
    }

    sharingRxCase?.let { target ->
        val targetForm = remember(target.id, target.dateModified) { ClinicalFormData.fromCaseEntity(target) }
        PatientRxShareDialog(
            caseEntity = target,
            formData = targetForm,
            repertoryRepository = repertoryRepository,
            isDark = isDark,
            isPostCompletion = false,
            onDismiss = { sharingRxCase = null }
        )
    }

    val filteredCases = remember(caseList, searchQuery, selectedFilter) {
        caseList.filter { c ->
            // Filter chip match
            val filterMatch = when (selectedFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.ACUTE -> c.caseType.equals("ACUTE", ignoreCase = true)
                LibraryFilter.CHRONIC -> c.caseType.equals("CHRONIC", ignoreCase = true)
                LibraryFilter.COMPLETED -> c.isCompleted
                LibraryFilter.DRAFTS -> !c.isCompleted
            }

            // Search query match
            val searchMatch = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.lowercase().trim()
                val complaintSummary = ClinicalFormData.formatChiefComplaintSummary(c).lowercase()
                c.patientName.lowercase().contains(q) ||
                complaintSummary.contains(q) ||
                c.clinicalDiagnosis.lowercase().contains(q) ||
                c.prescribedRemedy.lowercase().contains(q) ||
                c.prescribedRemedyFullName.lowercase().contains(q)
            }

            filterMatch && searchMatch
        }
    }

    // Delete Confirmation Dialog
    if (caseToDelete != null) {
        AlertDialog(
            onDismissRequest = { caseToDelete = null },
            title = {
                Text(
                    text = "Delete Case Record?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Are you sure you want to permanently delete the case for ${caseToDelete?.patientName.orEmpty()}? This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        caseToDelete?.let { onDeleteCase(it.id) }
                        caseToDelete = null
                        Toast.makeText(context, "Case record deleted", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Delete", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { caseToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Library Title Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clinical Records",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) TerracottaLight else TerracottaPrimary
                    )
                    Text(
                        text = "Case Library",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        letterSpacing = (-0.35).sp,
                        color = textColor
                    )
                    Text(
                        text = "${filteredCases.size} of ${caseList.size} cases",
                        fontSize = 13.sp,
                        color = subtextColor,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onNewCaseClicked() }
                        .testTag("btn_library_new_case"),
                    color = if (isDark) TerracottaLight else TerracottaPrimary,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Case",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "New Case",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Search Field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search cases") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = subtextColor
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = subtextColor)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isDark) TerracottaLight else TerracottaPrimary,
                    unfocusedBorderColor = inputBorderColor,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    focusedContainerColor = if (isDark) DarkGlassSurface else LightGlassSurface,
                    unfocusedContainerColor = if (isDark) DarkGlassSurface else LightGlassSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
        }

        // Cases vs Patients Segment Toggle
        item {
            IosSegmentedControl(
                options = listOf("Cases (${caseList.size})", "Patients (${patientGroups.size})"),
                selectedIndex = libraryMode,
                onSelect = { libraryMode = it },
                isDark = isDark,
                accentSelectedText = true,
                testTags = listOf("tab_library_cases", "tab_library_patients")
            )
        }

        // Filter Chips Row (Cases mode only)
        if (libraryMode == 0) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LibraryFilter.values()) { filter ->
                        val isSelected = selectedFilter == filter
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = when (filter) {
                                        LibraryFilter.ALL -> "All Cases"
                                        LibraryFilter.ACUTE -> "Acute"
                                        LibraryFilter.CHRONIC -> "Chronic"
                                        LibraryFilter.COMPLETED -> "Completed"
                                        LibraryFilter.DRAFTS -> "Drafts"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isDark) TerracottaLight else TerracottaPrimary,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                borderColor = inputBorderColor,
                                selectedBorderColor = TerracottaPrimary,
                                enabled = true,
                                selected = isSelected
                            )
                        )
                    }
                }
            }
        }

        if (libraryMode == 1) {
            if (patientGroups.isEmpty()) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = subtextColor, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No patient records found", fontWeight = FontWeight.SemiBold, color = textColor)
                        }
                    }
                }
            } else {
                items(patientGroups, key = { it.key }) { group ->
                    val accent = if (isDark) TerracottaLight else TerracottaPrimary
                    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
                    val latestRx = listOf(
                        group.latestCase.prescribedRemedyFullName.ifBlank { group.latestCase.prescribedRemedy },
                        group.latestCase.potency
                    ).filter { it.isNotBlank() }.joinToString(" ")
                    GlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewingPatientGroup = group },
                        isDark = isDark
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = group.displayName.take(2).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = accent
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.displayName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = textColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(accentSage.copy(alpha = 0.14f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${group.visits.size} visit${if (group.visits.size == 1) "" else "s"}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentSage
                                        )
                                    }
                                }
                                val sub = listOfNotNull(
                                    group.phone.takeIf { it.isNotBlank() },
                                    listOfNotNull(group.age.takeIf { it.isNotBlank() }, group.gender.takeIf { it.isNotBlank() })
                                        .joinToString("/").takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(sub, fontSize = 12.sp, color = subtextColor)
                                }
                                if (latestRx.isNotBlank()) {
                                    Text("Latest Rx: $latestRx", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = accent)
                                }
                            }
                        }
                    }
                }
            }
        } else if (filteredCases.isEmpty()) {
            item {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    isDark = isDark
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = null,
                            tint = if (isDark) TerracottaLight else TerracottaPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching cases" else "No clinical cases",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = textColor
                        )
                        if (searchQuery.isEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onNewCaseClicked() },
                                color = if (isDark) TerracottaLight else TerracottaPrimary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Start New Case",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredCases, key = { it.id }) { item ->
                LibraryCaseCard(
                    caseEntity = item,
                    onOpen = { onOpenCase(item.id) },
                    onDuplicate = { onDuplicateCase(item.id) },
                    onDelete = { caseToDelete = item },
                    onShareRx = { sharingRxCase = item },
                    onExportPdf = {
                        coroutineScope.launch {
                            val selectedRubrics = RepertoryRepository.parseSelectedRubrics(item.selectedRubricsJson)
                            val scores = repertoryRepository.computeRepertorization(selectedRubrics)
                            val pdfFile = withContext(Dispatchers.IO) {
                                PdfExporter.exportCaseToPdf(context, item, selectedRubrics, scores)
                            }
                            if (pdfFile != null) {
                                PdfExporter.sharePdf(context, pdfFile)
                            } else {
                                Toast.makeText(context, "Error creating PDF export", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun LibraryCaseCard(
    caseEntity: CaseEntity,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onShareRx: () -> Unit,
    onExportPdf: () -> Unit,
    isDark: Boolean
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val accentColor = if (isDark) TerracottaLight else TerracottaPrimary
    val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(caseEntity.dateModified))

    val finalDiagnosisText = remember(caseEntity.clinicalDiagnosis) {
        val raw = caseEntity.clinicalDiagnosis
        when {
            raw.contains("Final:") -> {
                val parts = raw.split("|")
                val finalPart = parts.find { it.contains("Final:") }?.replace("Final:", "")?.trim()
                if (!finalPart.isNullOrBlank()) finalPart else "Not specified"
            }
            raw.contains("Provisional:") -> {
                val provPart = raw.replace("Provisional:", "").trim()
                if (provPart.isNotBlank()) provPart else "Not specified"
            }
            raw.isNotBlank() -> raw.trim()
            else -> "Not specified"
        }
    }

    val remedyText = remember(caseEntity.prescribedRemedy, caseEntity.prescribedRemedyFullName, caseEntity.potency) {
        val name = caseEntity.prescribedRemedyFullName.ifBlank { caseEntity.prescribedRemedy }.trim()
        if (name.isBlank()) {
            "Pending Similimum"
        } else if (caseEntity.potency.isNotBlank()) {
            "$name ${caseEntity.potency}"
        } else {
            name
        }
    }

    val isAcute = caseEntity.caseType.equals("ACUTE", ignoreCase = true)
    val patientInitial = caseEntity.patientName.trim().take(1).uppercase().ifEmpty { "P" }

    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        isDark = isDark,
        shape = RoundedCornerShape(14.dp),
        onClick = onOpen
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: Avatar + Patient Name + Badges + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Patient Initials Avatar Square (Clean Editorial)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (isAcute) {
                                    if (isDark) TerracottaLight.copy(alpha = 0.18f) else TerracottaPrimary.copy(alpha = 0.12f)
                                } else {
                                    if (isDark) Color(0x2E7AA88C) else Color(0x1F4E745D)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = patientInitial,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (isAcute) (if (isDark) TerracottaLight else TerracottaPrimary)
                            else (if (isDark) Color(0xFF88B097) else Color(0xFF385542))
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = caseEntity.patientName.ifBlank { "Unnamed Patient" },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                color = textColor,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val demographic = buildString {
                                if (caseEntity.patientAge.isNotBlank()) append("${caseEntity.patientAge}y")
                                if (caseEntity.patientGender.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(caseEntity.patientGender)
                                }
                            }
                            if (demographic.isNotBlank()) {
                                Text(
                                    text = "($demographic)",
                                    fontSize = 11.5.sp,
                                    color = subtextColor,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            CaseTypeBadge(caseType = caseEntity.caseType, isDark = isDark)
                            if (caseEntity.isCompleted) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isDark) Color(0x335B7E68) else Color(0x225B7E68))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Completed",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFF88B097) else Color(0xFF385542)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action icons (Direct PDF + More Menu)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExportPdf,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Export PDF",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Options",
                                tint = subtextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(if (isDark) DarkGlassSurface else LightGlassSurface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open / Edit Case") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpen()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("WhatsApp / 1-Page Rx") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onShareRx()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as PDF") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onExportPdf()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate Case") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Case", color = Color(0xFFE53935)) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE53935)) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Middle Clinical Summary Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Final Diagnosis
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Diagnosis:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = subtextColor,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.width(68.dp)
                        )
                        Text(
                            text = finalDiagnosisText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = textColor,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Prescribed Remedy
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Remedy:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentColor,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.width(68.dp)
                        )
                        Text(
                            text = remedyText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Bottom strip: Date + Open action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Updated $dateStr",
                    fontSize = 11.5.sp,
                    color = subtextColor
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Open Case",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = accentColor
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
