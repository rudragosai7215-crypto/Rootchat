package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.data.KentHierarchyHelper
import com.example.data.LsmcRow
import com.example.data.MateriaMedicaRepository
import com.example.data.RepertorizationScore
import com.example.data.RepertoryRepository
import com.example.data.SelectedRubric
import com.example.data.SymptomEvaluationItem
import com.example.ui.screens.caseflow.RepertorizationStep
import com.example.ui.screens.caseflow.RepertorySelectionCard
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
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary

@Composable
fun QuickRepertorizationScreen(
    selectedRubrics: List<SelectedRubric>,
    repertoryType: String,
    clinicalNote: String,
    sortByCoverage: Boolean,
    repertoryRepository: RepertoryRepository,
    materiaMedicaRepository: MateriaMedicaRepository?,
    rubricCount: Int,
    remedyCount: Int,
    isDark: Boolean,
    isSaving: Boolean,
    onAddRubric: (SelectedRubric) -> Unit,
    onRemoveRubric: (Long) -> Unit,
    onUpdateRubric: (SelectedRubric) -> Unit,
    onRepertoryTypeChanged: (String) -> Unit,
    onClinicalNoteChanged: (String) -> Unit,
    onToggleSortByCoverage: (Boolean) -> Unit,
    onClearAll: () -> Unit,
    onSaveAsCase: (patientName: String, age: String, caseType: String, prescribedRemedy: String, onDone: (Boolean) -> Unit) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var showSaveDialog by remember { mutableStateOf(false) }
    var isSelectingRepertory by remember { mutableStateOf(true) }
    var patientNameInput by remember { mutableStateOf("") }
    var patientAgeInput by remember { mutableStateOf("") }
    var selectedCaseType by remember { mutableStateOf("ACUTE") }
    var remedyInput by remember { mutableStateOf("") }

    BackHandler(enabled = !showSaveDialog) {
        if (!isSelectingRepertory) {
            isSelectingRepertory = true
        } else {
            onClose()
        }
    }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    var repertorizationResults by remember { mutableStateOf<List<RepertorizationScore>>(emptyList()) }
    LaunchedEffect(selectedRubrics, sortByCoverage) {
        repertorizationResults = repertoryRepository.computeRepertorization(
            selectedRubrics = selectedRubrics,
            sortByCoverage = sortByCoverage
        )
    }

    val syntheticFormData = remember(clinicalNote, repertoryType) {
        val analysis = KentHierarchyHelper.extractQuickNoteSymptoms(clinicalNote)
        val evaluation = analysis.map { item ->
            SymptomEvaluationItem(
                symptomText = item.symptomText,
                grade = KentHierarchyHelper.suggestedEvaluationGrade(item.type, item.frequency),
                type = item.type,
                frequency = item.frequency
            )
        }
        ClinicalFormData(
            chronicChiefComplaint = clinicalNote,
            lsmcRows = if (clinicalNote.isNotBlank()) listOf(LsmcRow(sensation = clinicalNote)) else listOf(LsmcRow()),
            symptomAnalysisList = analysis,
            symptomEvaluationList = evaluation,
            totalityNotes = clinicalNote,
            repertoryType = repertoryType
        )
    }

    val syntheticCaseEntity = remember(clinicalNote, selectedRubrics) {
        CaseEntity(
            id = "quick_rep_scratchpad",
            caseType = "ACUTE",
            patientName = "Quick Repertorization",
            chiefComplaint = clinicalNote,
            totalitySymptomNotes = clinicalNote,
            selectedRubricsJson = RepertoryRepository.serializeSelectedRubrics(selectedRubrics)
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showSaveDialog = false },
            containerColor = cardBg,
            title = {
                Text(
                    text = "Save as Clinical Case",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = textColor
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Repertorization stays out of your Case Library until you save it here.",
                        fontSize = 12.sp,
                        color = subtextColor
                    )

                    OutlinedTextField(
                        value = patientNameInput,
                        onValueChange = { patientNameInput = it },
                        label = { Text("Patient Name", fontSize = 12.sp) },
                        placeholder = { Text("e.g. John Doe", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentTerracotta,
                            unfocusedBorderColor = borderColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_quick_save_patient_name")
                    )

                    OutlinedTextField(
                        value = patientAgeInput,
                        onValueChange = { patientAgeInput = it },
                        label = { Text("Age (optional)", fontSize = 12.sp) },
                        placeholder = { Text("e.g. 34", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentTerracotta,
                            unfocusedBorderColor = borderColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ACUTE" to "Acute Case", "CHRONIC" to "Chronic Case").forEach { (typeKey, typeLabel) ->
                            val isSelected = selectedCaseType == typeKey
                            val chipColor = if (typeKey == "ACUTE") accentTerracotta else accentSage
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 1.2.dp else 0.8.dp,
                                        color = if (isSelected) chipColor else borderColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedCaseType = typeKey },
                                color = if (isSelected) chipColor.copy(alpha = 0.14f) else pillBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = typeLabel,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) chipColor else textColor
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = remedyInput,
                        onValueChange = { remedyInput = it },
                        label = { Text("Prescribed Remedy (optional)", fontSize = 12.sp) },
                        placeholder = { Text("e.g. Ars.", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentTerracotta,
                            unfocusedBorderColor = borderColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAsCase(
                            patientNameInput,
                            patientAgeInput,
                            selectedCaseType,
                            remedyInput
                        ) { ok ->
                            showSaveDialog = false
                            Toast.makeText(
                                context,
                                if (ok) "Saved to Case Library" else "Failed to save case",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("btn_confirm_save_quick_rep")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Save Case", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveDialog = false },
                    enabled = !isSaving
                ) {
                    Text("Cancel", color = subtextColor)
                }
            }
        )
    }

    GlassBackgroundScaffold(isDark = isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top Editorial Bar with Save as Case Option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            if (!isSelectingRepertory) {
                                isSelectingRepertory = true
                            } else {
                                onClose()
                            }
                        },
                        modifier = Modifier.testTag("btn_close_quick_rep")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textColor
                        )
                    }
                    Column(modifier = Modifier.padding(end = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = accentTerracotta,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Quick Repertorization",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                letterSpacing = (-0.25).sp,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isSelectingRepertory) {
                                "Step 1 of 2 · Select Repertory"
                            } else if (selectedRubrics.isEmpty()) {
                                "Step 2 of 2 · Direct Repertorization"
                            } else {
                                "Step 2 of 2 · ${selectedRubrics.size} rubric(s) · Scratchpad"
                            },
                            fontSize = 11.5.sp,
                            color = subtextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedRubrics.isNotEmpty() || clinicalNote.isNotBlank()) {
                        IconButton(
                            onClick = {
                                onClearAll()
                                Toast.makeText(context, "Quick scratchpad cleared", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Clear Scratchpad",
                                tint = subtextColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = selectedRubrics.isNotEmpty()) {
                                remedyInput = repertorizationResults.firstOrNull()?.abbreviation.orEmpty()
                                showSaveDialog = true
                            }
                            .testTag("btn_save_quick_rep"),
                        color = if (selectedRubrics.isNotEmpty()) {
                            accentTerracotta
                        } else {
                            pillBg
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = "Save as Case",
                                tint = if (selectedRubrics.isNotEmpty()) Color.White else subtleColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Save",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedRubrics.isNotEmpty()) Color.White else subtleColor
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

            // Main Scrollable Direct Repertorization Workspace
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSelectingRepertory) {
                    // Step 1: Select Repertory
                    RepertorySelectionCard(
                        selectedType = repertoryType,
                        onSelectRepertory = onRepertoryTypeChanged,
                        onContinue = { isSelectingRepertory = false },
                        isDark = isDark,
                        ctaText = "Continue to Quick Repertorization"
                    )
                } else {
                    // Step 2: Active Repertory Pill + Switch Button
                    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Active Repertory",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtextColor
                                )
                                Text(
                                    text = RepertoryRepository.repertoryDisplayTitle(repertoryType),
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = accentTerracotta,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, accentTerracotta.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable { isSelectingRepertory = true },
                                color = accentTerracotta.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Change",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentTerracotta,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // 1-Line English Clinical Symptom Bar (powers AI Suggest + Evaluation Auto-Grade)
                    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Clinical Symptom Note (Optional)",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = accentTerracotta
                            )
                            OutlinedTextField(
                                value = clinicalNote,
                                onValueChange = onClinicalNoteChanged,
                                placeholder = {
                                    Text(
                                        text = "Type symptoms in English (e.g. anxious at 2 AM, headache worse in sun, desires salt)",
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                },
                                trailingIcon = {
                                    if (clinicalNote.isNotEmpty()) {
                                        IconButton(onClick = { onClinicalNoteChanged("") }) {
                                            Icon(
                                                imageVector = Icons.Filled.Clear,
                                                contentDescription = "Clear note",
                                                tint = subtextColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                maxLines = 2,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentTerracotta,
                                    unfocusedBorderColor = borderColor,
                                    focusedTextColor = textColor,
                                    unfocusedTextColor = textColor,
                                    focusedContainerColor = pillBg,
                                    unfocusedContainerColor = pillBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_quick_rep_note")
                            )
                        }
                    }

                    // Direct Repertorization Engine (Select Rubrics + Kent Grid + Results + MM)
                    RepertorizationStep(
                        selectedRubrics = selectedRubrics,
                        onAddRubric = onAddRubric,
                        onRemoveRubric = onRemoveRubric,
                        repertoryRepository = repertoryRepository,
                        repertorizationResults = repertorizationResults,
                        rubricCount = rubricCount,
                        remedyCount = remedyCount,
                        isDark = isDark,
                        materiaMedicaRepository = materiaMedicaRepository,
                        caseEntity = syntheticCaseEntity,
                        repertoryType = repertoryType,
                        formData = syntheticFormData,
                        onUpdateRubric = onUpdateRubric,
                        sortByCoverage = sortByCoverage,
                        onToggleSortByCoverage = onToggleSortByCoverage
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
