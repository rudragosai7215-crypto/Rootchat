package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.data.MateriaMedicaRepository
import com.example.data.RepertorizationScore
import com.example.data.RepertoryRepository
import com.example.data.SelectedRubric
import com.example.ui.screens.caseflow.AcuteLsmcStep
import com.example.ui.screens.caseflow.AnalysisOfSymptomsStep
import com.example.ui.screens.caseflow.AssociatedComplaintsStep
import com.example.ui.screens.caseflow.CaseIdentificationStep
import com.example.ui.screens.caseflow.ChronicChiefComplaintStep
import com.example.ui.screens.caseflow.ChronicHpcStep
import com.example.ui.screens.caseflow.ChronicOdpStep
import com.example.ui.screens.caseflow.EvaluationOfSymptomsStep
import com.example.ui.screens.caseflow.FamilyHistoryTableStep
import com.example.ui.screens.caseflow.FinalDiagnosisStep
import com.example.ui.screens.caseflow.FollowUpStep
import com.example.ui.screens.caseflow.GeneralPhysicalExamStep
import com.example.ui.screens.caseflow.InvestigationStep
import com.example.ui.screens.caseflow.ManagementStep
import com.example.ui.screens.caseflow.MenstrualHistoryStep
import com.example.ui.screens.caseflow.QuickCaseFullScreenDialog
import com.example.ui.screens.caseflow.MentalLifeSpanStep
import com.example.ui.screens.caseflow.MiasmaticEvaluationStep
import com.example.ui.screens.caseflow.ObservationStep
import com.example.ui.screens.caseflow.ObstetricHistoryStep
import com.example.ui.screens.caseflow.PastHistoryTableStep
import com.example.ui.screens.caseflow.PersonalHistoryStep
import com.example.ui.screens.caseflow.PrescriptionStep
import com.example.ui.screens.caseflow.ProvisionalDiagnosisStep
import com.example.ui.screens.caseflow.RepertorizationStep
import com.example.ui.screens.caseflow.RepertorySelectionStep
import com.example.ui.screens.caseflow.SystemicExamStep
import com.example.ui.screens.caseflow.TotalityOfSymptomsStep
import com.example.ui.screens.caseflow.VitalExaminationStep
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassBackgroundScaffold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaseFlowScreen(
    initialCase: CaseEntity,
    repertoryRepository: RepertoryRepository,
    rubricCount: Int,
    remedyCount: Int,
    onSaveCase: (CaseEntity) -> Unit,
    onFinishCase: (CaseEntity) -> Unit,
    onCancel: (CaseEntity?) -> Unit,
    onImportPrompt: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    materiaMedicaRepository: MateriaMedicaRepository? = null,
    isSaving: Boolean = false,
    saveError: String? = null,
    onClearSaveError: () -> Unit = {}
) {
    val context = LocalContext.current
    val isAcute = initialCase.caseType.equals("ACUTE", ignoreCase = true)
    val totalSteps = if (isAcute) 21 else 27

    var currentStep by remember(initialCase.id) { mutableIntStateOf(initialCase.currentStep.coerceIn(0, totalSteps - 1)) }
    var caseData by remember(initialCase.id) { mutableStateOf(initialCase) }
    var formData by remember(initialCase.id) { mutableStateOf(ClinicalFormData.fromCaseEntity(initialCase)) }
    var showStepListDialog by remember { mutableStateOf(false) }
    var showQuickCaseModal by remember { mutableStateOf(false) }
    var filledStepsFromQuickCase by remember(initialCase.id) { mutableStateOf<Set<String>>(emptySet()) }
    var missingGapsFromQuickCase by remember(initialCase.id) { mutableStateOf<List<String>>(emptyList()) }
    val scrollState = rememberScrollState()

    LaunchedEffect(currentStep) {
        scrollState.scrollTo(0)
    }

    // Selected Rubrics State (strictly unique by rubric id)
    var selectedRubrics by remember(initialCase.id) {
        mutableStateOf(RepertoryRepository.parseSelectedRubrics(initialCase.selectedRubricsJson).distinctBy { it.id })
    }

    val handleAddRubric: (SelectedRubric) -> Unit = { rubric ->
        if (selectedRubrics.none { it.id == rubric.id }) {
            selectedRubrics = selectedRubrics + rubric
        }
    }

    val handleRemoveRubric: (Long) -> Unit = { rubricId ->
        selectedRubrics = selectedRubrics.filter { it.id != rubricId }
    }

    val handleUpdateRubric: (SelectedRubric) -> Unit = { updatedRubric ->
        selectedRubrics = selectedRubrics.map { if (it.id == updatedRubric.id) updatedRubric else it }
    }

    // Repertorization Results Cache & Sort Mode (Score vs Coverage)
    var sortByCoverage by remember { mutableStateOf(false) }
    var repertorizationResults by remember { mutableStateOf<List<RepertorizationScore>>(emptyList()) }

    // Compute repertorization whenever selected rubrics or sort mode change
    LaunchedEffect(selectedRubrics, sortByCoverage) {
        repertorizationResults = repertoryRepository.computeRepertorization(
            selectedRubrics = selectedRubrics,
            sortByCoverage = sortByCoverage
        )
    }

    val stepTitles = remember(isAcute) {
        if (isAcute) {
            listOf(
                "Case Identification",
                "Chief Complaints (LSMC with O.D.P.)",
                "Associated Complaints",
                "Personal History",
                "Vital Examination",
                "Menstrual History (if applicable)",
                "Patient's Obstetric History (if applicable)",
                "General Physical Examination",
                "Systemic Examination",
                "Clinical Investigations",
                "Provisional Diagnosis",
                "Clinician's Observation",
                "Acute Mental State & Personality",
                "Analysis of Symptoms",
                "Evaluation of Symptoms",
                "Totality of Symptoms",
                "Selection of Repertory",
                "Homeopathic Repertorization",
                "Selection of Acute Similimum",
                "Management (Advices)",
                "Follow-up & Prognosis"
            )
        } else {
            listOf(
                "Case Identification",
                "Chief Complaints",
                "O.D.P. (Onset, Duration, Progress)",
                "History of Presenting Complaint (Chronic)",
                "Associated Complaints",
                "Past Medical & Surgical History",
                "Family History",
                "Personal History",
                "Vital Examination",
                "Menstrual History (if applicable)",
                "Patient's Obstetric History (if applicable)",
                "General Physical Examination",
                "Systemic Examination",
                "Clinical Investigations",
                "Provisional Diagnosis",
                "Final Diagnosis",
                "Clinician's Observation",
                "Mental & Life Span Narrative",
                "Miasmatic Evaluation",
                "Analysis of Symptoms",
                "Evaluation of Symptoms",
                "Totality of Symptoms",
                "Selection of Repertory",
                "Homeopathic Repertorization",
                "Selection of Constitutional Similimum",
                "Management (Advices)",
                "Follow-up & Prognosis"
            )
        }
    }

    val accentColor = if (isAcute) {
        if (isDark) TerracottaLight else TerracottaPrimary
    } else {
        if (isDark) SageGreenLight else SageGreenPrimary
    }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val barBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val canvasBg = if (isDark) Color(0xFF0A0B0D) else Color(0xFFF2EFE9)
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight

    // Helper to persist current form state and rubrics state into caseData
    fun updateCaseWithRubrics(): CaseEntity {
        val synced = formData.toCaseEntity(caseData)
        return synced.copy(
            currentStep = currentStep,
            selectedRubricsJson = RepertoryRepository.serializeSelectedRubrics(selectedRubrics)
        )
    }

    fun handleFormUpdate(newForm: ClinicalFormData) {
        formData = newForm
        caseData = newForm.toCaseEntity(caseData)
    }

    // Debounced Autosave engine
    var saveStatusText by remember { mutableStateOf("Saved") }
    var isAutosaving by remember { mutableStateOf(false) }
    var initialAutosaveSkipped by remember { mutableStateOf(false) }

    LaunchedEffect(formData, selectedRubrics, currentStep) {
        if (!initialAutosaveSkipped) {
            initialAutosaveSkipped = true
            return@LaunchedEffect
        }
        saveStatusText = "Editing..."
        delay(1200) // 1.2-second debounce
        isAutosaving = true
        saveStatusText = "Autosaving..."
        val updated = updateCaseWithRubrics()
        onSaveCase(updated)
        delay(300)
        isAutosaving = false
        saveStatusText = "Autosaved"
    }

    // Intercept Android System Back so clinicians never lose work or exit the app accidentally
    BackHandler {
        if (currentStep > 0) {
            val updated = updateCaseWithRubrics()
            onSaveCase(updated)
            currentStep--
        } else {
            val updated = updateCaseWithRubrics()
            onCancel(updated)
        }
    }

    GlassBackgroundScaffold(isDark = isDark) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(canvasBg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Editorial Top Header Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = barBg
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val updated = updateCaseWithRubrics()
                            onCancel(updated)
                        },
                        modifier = Modifier.testTag("btn_close_case_flow")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Save and Close",
                            tint = textColor
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showStepListDialog = true }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isAcute) "Acute Protocol" else "Chronic Protocol",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor,
                            fontFamily = InterFontFamily,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Step ${currentStep + 1} of $totalSteps",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = subtextColor,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = subtextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Autosave Status Pill (Sage Green capsule matching reference)
                    Surface(
                        color = if (isDark) Color(0xFF1E3326) else Color(0xFFE8EFEA),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable {
                            if (!isSaving) {
                                val updated = updateCaseWithRubrics()
                                onSaveCase(updated)
                                saveStatusText = "Saved"
                                Toast.makeText(context, "Case draft saved", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isAutosaving || isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(10.dp),
                                    strokeWidth = 1.5.dp,
                                    color = if (isDark) SageGreenLight else SageGreenPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (isDark) SageGreenLight else SageGreenPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = if (isSaving) "Saving..." else if (isAutosaving) "Saving..." else saveStatusText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) SageGreenLight else SageGreenPrimary
                            )
                        }
                    }
                }
            }

            // Progress Bar
            LinearProgressIndicator(
                progress = { (currentStep + 1).toFloat() / totalSteps },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = accentColor,
                trackColor = dividerColor
            )

            // Step Content Area (Scrollable + Keyboard-safe)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Step Title & Indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Step ${currentStep + 1} of $totalSteps",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = if (isAcute) "Acute proforma" else "Chronic proforma",
                        fontSize = 11.sp,
                        color = subtextColor
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stepTitles[currentStep],
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = (-0.3).sp,
                    color = textColor
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Render dynamic form based on current step
                if (isAcute) {
                    RenderAcuteStep(
                        step = currentStep,
                        formData = formData,
                        caseEntity = caseData,
                        onUpdateForm = ::handleFormUpdate,
                        selectedRubrics = selectedRubrics,
                        onAddRubric = handleAddRubric,
                        onRemoveRubric = handleRemoveRubric,
                        onUpdateRubric = handleUpdateRubric,
                        sortByCoverage = sortByCoverage,
                        onToggleSortByCoverage = { sortByCoverage = it },
                        repertoryRepository = repertoryRepository,
                        materiaMedicaRepository = materiaMedicaRepository,
                        repertorizationResults = repertorizationResults,
                        rubricCount = rubricCount,
                        remedyCount = remedyCount,
                        onNavigateNext = { if (currentStep < totalSteps - 1) currentStep++ },
                        onOpenQuickCase = { showQuickCaseModal = true },
                        onOpenStepsPicker = { showStepListDialog = true },
                        filledStepCount = filledStepsFromQuickCase.size,
                        missingClinicalGaps = missingGapsFromQuickCase,
                        isDark = isDark
                    )
                } else {
                    RenderChronicStep(
                        step = currentStep,
                        formData = formData,
                        caseEntity = caseData,
                        onUpdateForm = ::handleFormUpdate,
                        selectedRubrics = selectedRubrics,
                        onAddRubric = handleAddRubric,
                        onRemoveRubric = handleRemoveRubric,
                        onUpdateRubric = handleUpdateRubric,
                        sortByCoverage = sortByCoverage,
                        onToggleSortByCoverage = { sortByCoverage = it },
                        repertoryRepository = repertoryRepository,
                        materiaMedicaRepository = materiaMedicaRepository,
                        repertorizationResults = repertorizationResults,
                        rubricCount = rubricCount,
                        remedyCount = remedyCount,
                        onNavigateNext = { if (currentStep < totalSteps - 1) currentStep++ },
                        onOpenQuickCase = { showQuickCaseModal = true },
                        onOpenStepsPicker = { showStepListDialog = true },
                        filledStepCount = filledStepsFromQuickCase.size,
                        missingClinicalGaps = missingGapsFromQuickCase,
                        isDark = isDark
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Sticky Editorial Bottom Action Bar (Back / Continue)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = barBg
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    // Back Button
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = {
                                if (isSaving) return@OutlinedButton
                                val updated = updateCaseWithRubrics()
                                onSaveCase(updated)
                                currentStep--
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("btn_step_back")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back", maxLines = 1)
                        }
                    }

                    // Continue / Finish Button
                    Button(
                        onClick = {
                            if (isSaving) return@Button
                            val updated = updateCaseWithRubrics()
                            if (currentStep < totalSteps - 1) {
                                onSaveCase(updated)
                                currentStep++
                            } else {
                                val finishedCase = updated.copy(
                                    isCompleted = true,
                                    dateModified = System.currentTimeMillis()
                                )
                                onFinishCase(finishedCase)
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(if (currentStep == 0) 2f else 1.3f)
                            .heightIn(min = 48.dp)
                            .testTag(if (currentStep < totalSteps - 1) "btn_step_continue" else "btn_finish_case")
                    ) {
                        if (isSaving && currentStep == totalSteps - 1) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving...", fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                        } else {
                            Text(
                                text = if (currentStep < totalSteps - 1) "Continue" else "Complete Case",
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (currentStep < totalSteps - 1) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                }
            }

            if (showStepListDialog) {
                AlertDialog(
                    onDismissRequest = { showStepListDialog = false },
                    title = {
                        Text(
                            text = "Protocol steps",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            letterSpacing = (-0.2).sp,
                            color = textColor
                        )
                    },
                    text = {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(stepTitles) { idx, title ->
                                val isCurrent = idx == currentStep
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (!isSaving) {
                                                val updated = updateCaseWithRubrics().copy(currentStep = idx)
                                                caseData = updated
                                                currentStep = idx
                                                onSaveCase(updated)
                                            }
                                            showStepListDialog = false
                                        }
                                        .background(if (isCurrent) accentColor.copy(alpha = 0.14f) else Color.Transparent)
                                        .border(
                                            width = if (isCurrent) 1.dp else 0.5.dp,
                                            color = if (isCurrent) accentColor else if (isDark) DarkGlassBorder else LightGlassBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    color = Color.Transparent
                                ) {
                                    val stepPopulated = title in filledStepsFromQuickCase || (title == "Homeopathic Repertorization" && selectedRubrics.isNotEmpty())
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = if (isCurrent) accentColor else subtextColor
                                        )
                                        Text(
                                            text = title,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 13.sp,
                                            color = if (isCurrent) accentColor else textColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (stepPopulated) {
                                            Surface(
                                                color = (if (isDark) SageGreenLight else SageGreenPrimary).copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (title == "Homeopathic Repertorization" && selectedRubrics.isNotEmpty()) "${selectedRubrics.size} rubrics" else "Filled",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDark) SageGreenLight else SageGreenPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Current Step",
                                                tint = accentColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showStepListDialog = false }) {
                            Text("Done", color = accentColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }

            if (showQuickCaseModal) {
                QuickCaseFullScreenDialog(
                    isAcute = isAcute,
                    existingForm = formData,
                    isDark = isDark,
                    onDismiss = { showQuickCaseModal = false },
                    onApplyParsed = { parsed ->
                        formData = parsed.updatedForm
                        currentStep = 0
                        val updated = parsed.updatedForm.toCaseEntity(caseData).copy(
                            currentStep = 0,
                            selectedRubricsJson = RepertoryRepository.serializeSelectedRubrics(selectedRubrics)
                        )
                        caseData = updated
                        onSaveCase(updated)
                        filledStepsFromQuickCase = parsed.filledStepTitles
                        missingGapsFromQuickCase = parsed.missingClinicalGaps
                        showQuickCaseModal = false
                        Toast.makeText(
                            context,
                            "Filled ${parsed.filledStepTitles.size} Proforma steps — review from Step 1",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            if (saveError != null) {
                AlertDialog(
                    onDismissRequest = onClearSaveError,
                    title = {
                        Text("Storage Error", fontFamily = InterFontFamily, fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Text(saveError)
                    },
                    confirmButton = {
                        Button(onClick = onClearSaveError) {
                            Text("Dismiss")
                        }
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Acute Protocol Step Router (21 Steps)
// -------------------------------------------------------------------------------------------------
@Composable
private fun RenderAcuteStep(
    step: Int,
    formData: ClinicalFormData,
    caseEntity: CaseEntity,
    onUpdateForm: (ClinicalFormData) -> Unit,
    selectedRubrics: List<SelectedRubric>,
    onAddRubric: (SelectedRubric) -> Unit,
    onRemoveRubric: (Long) -> Unit,
    onUpdateRubric: (SelectedRubric) -> Unit,
    sortByCoverage: Boolean,
    onToggleSortByCoverage: (Boolean) -> Unit,
    repertoryRepository: RepertoryRepository,
    materiaMedicaRepository: MateriaMedicaRepository?,
    repertorizationResults: List<RepertorizationScore>,
    rubricCount: Int,
    remedyCount: Int,
    onNavigateNext: () -> Unit,
    onOpenQuickCase: () -> Unit = {},
    onOpenStepsPicker: () -> Unit = {},
    filledStepCount: Int = 0,
    missingClinicalGaps: List<String> = emptyList(),
    isDark: Boolean
) {
    when (step) {
        0 -> CaseIdentificationStep(
            formData = formData,
            onUpdateForm = onUpdateForm,
            isDark = isDark,
            onOpenQuickCase = onOpenQuickCase,
            onOpenStepsPicker = onOpenStepsPicker,
            filledStepCount = filledStepCount,
            missingClinicalGaps = missingClinicalGaps
        )
        1 -> AcuteLsmcStep(formData, onUpdateForm, isDark)
        2 -> AssociatedComplaintsStep(formData, onUpdateForm, isDark)
        3 -> PersonalHistoryStep(formData, onUpdateForm, isDark)
        4 -> VitalExaminationStep(formData, onUpdateForm, isDark)
        5 -> MenstrualHistoryStep(formData, onUpdateForm, isDark)
        6 -> ObstetricHistoryStep(formData, onUpdateForm, isDark)
        7 -> GeneralPhysicalExamStep(formData, onUpdateForm, isDark)
        8 -> SystemicExamStep(formData, onUpdateForm, isDark)
        9 -> InvestigationStep(formData, onUpdateForm, isDark)
        10 -> ProvisionalDiagnosisStep(formData, onUpdateForm, isDark)
        11 -> ObservationStep(formData, onUpdateForm, isDark)
        12 -> MentalLifeSpanStep(formData, onUpdateForm, isDark, isAcute = true)
        13 -> AnalysisOfSymptomsStep(formData, onUpdateForm, isDark)
        14 -> EvaluationOfSymptomsStep(formData, onUpdateForm, isDark)
        15 -> TotalityOfSymptomsStep(formData, onUpdateForm, selectedRubrics, onAddRubric, onRemoveRubric, repertoryRepository, isDark)
        16 -> RepertorySelectionStep(formData, onUpdateForm, repertoryRepository, rubricCount, remedyCount, onNavigateNext, isDark)
        17 -> RepertorizationStep(selectedRubrics, onAddRubric, onRemoveRubric, repertoryRepository, repertorizationResults, rubricCount, remedyCount, isDark, materiaMedicaRepository = materiaMedicaRepository, caseEntity = caseEntity, repertoryType = formData.repertoryType, formData = formData, onUpdateRubric = onUpdateRubric, sortByCoverage = sortByCoverage, onToggleSortByCoverage = onToggleSortByCoverage)
        18 -> PrescriptionStep(formData, onUpdateForm, repertorizationResults, isDark, isAcute = true, materiaMedicaRepository = materiaMedicaRepository)
        19 -> ManagementStep(formData, onUpdateForm, isDark)
        20 -> FollowUpStep(formData, onUpdateForm, isDark)
    }
}

// -------------------------------------------------------------------------------------------------
// Chronic Protocol Step Router (27 Steps)
// -------------------------------------------------------------------------------------------------
@Composable
private fun RenderChronicStep(
    step: Int,
    formData: ClinicalFormData,
    caseEntity: CaseEntity,
    onUpdateForm: (ClinicalFormData) -> Unit,
    selectedRubrics: List<SelectedRubric>,
    onAddRubric: (SelectedRubric) -> Unit,
    onRemoveRubric: (Long) -> Unit,
    onUpdateRubric: (SelectedRubric) -> Unit,
    sortByCoverage: Boolean,
    onToggleSortByCoverage: (Boolean) -> Unit,
    repertoryRepository: RepertoryRepository,
    materiaMedicaRepository: MateriaMedicaRepository?,
    repertorizationResults: List<RepertorizationScore>,
    rubricCount: Int,
    remedyCount: Int,
    onNavigateNext: () -> Unit,
    onOpenQuickCase: () -> Unit = {},
    onOpenStepsPicker: () -> Unit = {},
    filledStepCount: Int = 0,
    missingClinicalGaps: List<String> = emptyList(),
    isDark: Boolean
) {
    when (step) {
        0 -> CaseIdentificationStep(
            formData = formData,
            onUpdateForm = onUpdateForm,
            isDark = isDark,
            onOpenQuickCase = onOpenQuickCase,
            onOpenStepsPicker = onOpenStepsPicker,
            filledStepCount = filledStepCount,
            missingClinicalGaps = missingClinicalGaps
        )
        1 -> ChronicChiefComplaintStep(formData, onUpdateForm, isDark)
        2 -> ChronicOdpStep(formData, onUpdateForm, isDark)
        3 -> ChronicHpcStep(formData, onUpdateForm, isDark)
        4 -> AssociatedComplaintsStep(formData, onUpdateForm, isDark)
        5 -> PastHistoryTableStep(formData, onUpdateForm, isDark)
        6 -> FamilyHistoryTableStep(formData, onUpdateForm, isDark)
        7 -> PersonalHistoryStep(formData, onUpdateForm, isDark)
        8 -> VitalExaminationStep(formData, onUpdateForm, isDark)
        9 -> MenstrualHistoryStep(formData, onUpdateForm, isDark)
        10 -> ObstetricHistoryStep(formData, onUpdateForm, isDark)
        11 -> GeneralPhysicalExamStep(formData, onUpdateForm, isDark)
        12 -> SystemicExamStep(formData, onUpdateForm, isDark)
        13 -> InvestigationStep(formData, onUpdateForm, isDark)
        14 -> ProvisionalDiagnosisStep(formData, onUpdateForm, isDark)
        15 -> FinalDiagnosisStep(formData, onUpdateForm, isDark)
        16 -> ObservationStep(formData, onUpdateForm, isDark)
        17 -> MentalLifeSpanStep(formData, onUpdateForm, isDark, isAcute = false)
        18 -> MiasmaticEvaluationStep(formData, onUpdateForm, isDark)
        19 -> AnalysisOfSymptomsStep(formData, onUpdateForm, isDark)
        20 -> EvaluationOfSymptomsStep(formData, onUpdateForm, isDark)
        21 -> TotalityOfSymptomsStep(formData, onUpdateForm, selectedRubrics, onAddRubric, onRemoveRubric, repertoryRepository, isDark)
        22 -> RepertorySelectionStep(formData, onUpdateForm, repertoryRepository, rubricCount, remedyCount, onNavigateNext, isDark)
        23 -> RepertorizationStep(selectedRubrics, onAddRubric, onRemoveRubric, repertoryRepository, repertorizationResults, rubricCount, remedyCount, isDark, materiaMedicaRepository = materiaMedicaRepository, caseEntity = caseEntity, repertoryType = formData.repertoryType, formData = formData, onUpdateRubric = onUpdateRubric, sortByCoverage = sortByCoverage, onToggleSortByCoverage = onToggleSortByCoverage)
        24 -> PrescriptionStep(formData, onUpdateForm, repertorizationResults, isDark, isAcute = false, materiaMedicaRepository = materiaMedicaRepository)
        25 -> ManagementStep(formData, onUpdateForm, isDark)
        26 -> FollowUpStep(formData, onUpdateForm, isDark)
    }
}
