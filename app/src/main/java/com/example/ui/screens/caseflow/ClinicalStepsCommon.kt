package com.example.ui.screens.caseflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CaseEntity
import com.example.data.ClinicalFormData
import com.example.data.KentHierarchyHelper
import com.example.data.KentObservationsCatalog
import com.example.data.PatientHistoryHelper
import com.example.data.SymptomAnalysisItem
import com.example.data.SymptomEvaluationItem
import com.example.ui.components.rememberFieldAttachmentController
import com.example.ui.components.PatientHistoryDialog
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TABULAR_NUMS
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary

// -------------------------------------------------------------------------------------------------
// Step 1: Case Identification
// -------------------------------------------------------------------------------------------------
@Composable
fun CaseIdentificationStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean,
    onOpenQuickCase: () -> Unit = {},
    onOpenStepsPicker: () -> Unit = {},
    filledStepCount: Int = 0,
    missingClinicalGaps: List<String> = emptyList(),
    currentCaseId: String = "",
    allCases: List<CaseEntity> = emptyList(),
    onOpenExistingCase: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val maritalOptions = listOf("Single", "Married", "Widowed", "Divorced")
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val textColor = if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1917)
    val subtextColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)

    var showReturningHistoryDialog by remember { mutableStateOf(false) }
    val returningVisits = remember(formData.phone, formData.name, currentCaseId, allCases) {
        PatientHistoryHelper.findMatchingPatientCases(
            targetPhone = formData.phone,
            targetName = formData.name,
            excludeCaseId = currentCaseId,
            allCases = allCases
        )
    }

    if (showReturningHistoryDialog && returningVisits.isNotEmpty()) {
        PatientHistoryDialog(
            patientName = formData.name.ifBlank { returningVisits.first().patientName },
            patientPhone = formData.phone,
            visits = returningVisits,
            isDark = isDark,
            onDismiss = { showReturningHistoryDialog = false },
            onOpenCase = { id ->
                showReturningHistoryDialog = false
                onOpenExistingCase(id)
            }
        )
    }

    LaunchedEffect(formData.date) {
        if (formData.date.isBlank()) {
            onUpdateForm(formData.copy(date = KentObservationsCatalog.todayDateFormatted()))
        }
    }

    fun openDatePicker() {
        val cal = java.util.Calendar.getInstance()
        val existing = formData.date.trim()
        if (existing.isNotBlank()) {
            val formats = listOf("dd/MM/yyyy", "dd-MM-yyyy", "ddMMyyyy", "yyyy-MM-dd")
            for (pat in formats) {
                try {
                    val parsed = java.text.SimpleDateFormat(pat, java.util.Locale.getDefault()).apply {
                        isLenient = false
                    }.parse(existing)
                    if (parsed != null) {
                        cal.time = parsed
                        break
                    }
                } catch (_: Exception) {}
            }
        }
        android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val formatted = String.format(
                    java.util.Locale.getDefault(),
                    "%02d/%02d/%04d",
                    dayOfMonth,
                    month + 1,
                    year
                )
                onUpdateForm(formData.copy(date = formatted))
            },
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH),
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Pure iPhone minimal Quick Case entry row (NO outer mic, NO emoji, NO subtitle clutter)
        IosGroupedBox(isDark = isDark) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable(onClick = onOpenQuickCase)
                    .testTag("btn_open_quick_case")
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Case",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    fontFamily = InterFontFamily
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filledStepCount > 0) {
                        Surface(
                            color = accentSage.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "$filledStepCount filled",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentSage,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Quick Case",
                        tint = subtextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (filledStepCount > 0 || missingClinicalGaps.isNotEmpty()) {
            IosGroupedBox(isDark = isDark) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (filledStepCount > 0) "$filledStepCount Proforma steps filled" else "Intake check",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentSage
                        )
                        if (filledStepCount > 0) {
                            Text(
                                text = "View steps",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.clickable(onClick = onOpenStepsPicker)
                            )
                        }
                    }
                    if (missingClinicalGaps.isNotEmpty()) {
                        Text(
                            text = "Not mentioned: ${missingClinicalGaps.joinToString(", ")}",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = subtextColor
                        )
                    }
                }
            }
        }

        IosSectionHeader(title = "Case Identification", isDark = isDark)

        IosGroupedBox(isDark = isDark) {
            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "SR. NO.",
                        value = formData.srNo,
                        onValueChange = { onUpdateForm(formData.copy(srNo = it)) },
                        placeholder = "e.g. 101",
                        testTag = "input_sr_no",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "O.P.D. CASE NO.",
                        value = formData.opdCaseNo,
                        onValueChange = { onUpdateForm(formData.copy(opdCaseNo = it)) },
                        placeholder = "e.g. OPD-2026/045",
                        testTag = "input_opd_no",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "PATIENT NAME",
                        value = formData.name,
                        onValueChange = { onUpdateForm(formData.copy(name = it)) },
                        placeholder = "Full Name",
                        testTag = "input_patient_name",
                        isRequired = true,
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "DATE (DD/MM/YYYY)",
                        value = formData.date,
                        onValueChange = { onUpdateForm(formData.copy(date = it)) },
                        placeholder = "dd/MM/yyyy",
                        testTag = "input_case_date",
                        isDark = isDark,
                        trailingIcon = {
                            IconButton(
                                onClick = ::openDatePicker,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Pick date",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "AGE",
                        value = formData.age,
                        onValueChange = { onUpdateForm(formData.copy(age = it)) },
                        placeholder = "e.g. 34 yrs",
                        testTag = "input_patient_age",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedDropdownCell(
                        label = "SEX",
                        selectedValue = formData.sex,
                        options = listOf("Male", "Female", "Other"),
                        onSelect = { onUpdateForm(formData.copy(sex = it)) },
                        testTag = "input_patient_gender",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "QUALIFICATION",
                        value = formData.qualification,
                        onValueChange = { onUpdateForm(formData.copy(qualification = it)) },
                        placeholder = "e.g. Graduate",
                        testTag = "input_qualification",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "RELIGION",
                        value = formData.religion,
                        onValueChange = { onUpdateForm(formData.copy(religion = it)) },
                        placeholder = "e.g. Hindu / Christian",
                        testTag = "input_religion",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "OCCUPATION",
                        value = formData.occupation,
                        onValueChange = { onUpdateForm(formData.copy(occupation = it)) },
                        placeholder = "e.g. Software Engineer",
                        testTag = "input_patient_occupation",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedDropdownCell(
                        label = "MARITAL STATUS",
                        selectedValue = formData.maritalStatus,
                        options = maritalOptions,
                        onSelect = { onUpdateForm(formData.copy(maritalStatus = it)) },
                        isDark = isDark,
                        testTag = "dropdown_marital_status"
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "WHATSAPP / PHONE NO.",
                value = formData.phone,
                onValueChange = { onUpdateForm(formData.copy(phone = it)) },
                placeholder = "e.g. 9876543210 (for direct WhatsApp Rx)",
                testTag = "input_patient_phone",
                keyboardType = KeyboardType.Phone,
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "RESIDENTIAL ADDRESS",
                value = formData.address,
                onValueChange = { onUpdateForm(formData.copy(address = it)) },
                placeholder = "Full Address",
                testTag = "input_patient_contact",
                isDark = isDark,
                minLines = 2,
                imeAction = ImeAction.Done
            )
        }

        if (returningVisits.isNotEmpty()) {
            val latestPrev = returningVisits.first()
            val latestPrevForm = remember(latestPrev.id, latestPrev.dateModified) {
                ClinicalFormData.fromCaseEntity(latestPrev)
            }
            IosGroupedBox(isDark = isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Returning Patient · ${returningVisits.size} previous visit${if (returningVisits.size == 1) "" else "s"}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentSage
                            )
                            val lastRx = listOf(latestPrev.prescribedRemedyFullName.ifBlank { latestPrev.prescribedRemedy }, latestPrev.potency)
                                .filter { it.isNotBlank() }.joinToString(" ")
                            Text(
                                text = buildString {
                                    append("Last visit: ${latestPrev.caseDate.ifBlank { "Recorded" }}")
                                    if (lastRx.isNotBlank()) append(" · Rx: $lastRx")
                                },
                                fontSize = 11.5.sp,
                                color = subtextColor
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showReturningHistoryDialog = true },
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).testTag("btn_view_returning_history")
                        ) {
                            Text("View History", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                        }
                        Button(
                            onClick = {
                                onUpdateForm(
                                    formData.copy(
                                        name = formData.name.ifBlank { latestPrevForm.name },
                                        age = formData.age.ifBlank { latestPrevForm.age },
                                        sex = formData.sex.ifBlank { latestPrevForm.sex },
                                        qualification = formData.qualification.ifBlank { latestPrevForm.qualification },
                                        religion = formData.religion.ifBlank { latestPrevForm.religion },
                                        occupation = formData.occupation.ifBlank { latestPrevForm.occupation },
                                        maritalStatus = if (formData.maritalStatus == "Single" && latestPrevForm.maritalStatus.isNotBlank()) latestPrevForm.maritalStatus else formData.maritalStatus,
                                        phone = formData.phone.ifBlank { latestPrevForm.phone },
                                        address = formData.address.ifBlank { latestPrevForm.address },
                                        thermalState = formData.thermalState.ifBlank { latestPrevForm.thermalState },
                                        thirst = formData.thirst.ifBlank { latestPrevForm.thirst },
                                        desire = formData.desire.ifBlank { latestPrevForm.desire },
                                        aversion = formData.aversion.ifBlank { latestPrevForm.aversion },
                                        pastHistoryRows = if (formData.pastHistoryRows.all { it.disease.isBlank() } && latestPrevForm.pastHistoryRows.any { it.disease.isNotBlank() }) latestPrevForm.pastHistoryRows else formData.pastHistoryRows,
                                        familyHistoryRows = if (formData.familyHistoryRows.all { it.healthIllness.isBlank() && it.relationship.isBlank() } && latestPrevForm.familyHistoryRows.any { it.healthIllness.isNotBlank() || it.relationship.isNotBlank() }) latestPrevForm.familyHistoryRows else formData.familyHistoryRows
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentSage),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).testTag("btn_autofill_returning")
                        ) {
                            Text("Auto-Fill History", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Associated Complaints
// -------------------------------------------------------------------------------------------------
@Composable
fun AssociatedComplaintsStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val subtextColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Associated Complaints", isDark = isDark)
        Text(
            text = "Record any co-existing secondary complaints, side effects, or minor symptoms that accompany the primary disorder.",
            fontSize = 12.sp,
            lineHeight = 16.5.sp,
            color = subtextColor,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "ASSOCIATED COMPLAINTS (IF ANY)",
                value = formData.associatedComplaints,
                onValueChange = { onUpdateForm(formData.copy(associatedComplaints = it)) },
                placeholder = "e.g. Mild lower back stiffness in morning, dry cough on lying down...",
                minLines = 6,
                testTag = "input_associated_complaints",
                isDark = isDark
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Personal History (15 individual fields)
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalHistoryStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val thermals = listOf("Chilly", "Hot", "Ambithermal")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Personal Characteristics & Generals", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "APPETITE",
                        value = formData.appetite,
                        onValueChange = { onUpdateForm(formData.copy(appetite = it)) },
                        placeholder = "e.g. Ravenous, easy satiety",
                        quickSuggestions = listOf("Good", "Poor", "Ravenous", "Easy satiety"),
                        testTag = "input_ph_appetite",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "THIRST",
                        value = formData.thirst,
                        onValueChange = { onUpdateForm(formData.copy(thirst = it)) },
                        placeholder = "e.g. Thirstless, sips often",
                        quickSuggestions = listOf("Thirstless", "Small sips", "Large cold", "Moderate"),
                        testTag = "input_ph_thirst",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "DESIRE (CRAVINGS)",
                        value = formData.desire,
                        onValueChange = { onUpdateForm(formData.copy(desire = it)) },
                        placeholder = "Sweets, salt, spicy",
                        quickSuggestions = listOf("Sweets", "Salt", "Spicy", "Sour", "Warm drinks", "Cold drinks"),
                        testTag = "input_ph_desire",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "AVERSION",
                        value = formData.aversion,
                        onValueChange = { onUpdateForm(formData.copy(aversion = it)) },
                        placeholder = "Milk, fat/meat",
                        quickSuggestions = listOf("Milk", "Fats / Meat", "Sweets", "Bread", "Cold water"),
                        testTag = "input_ph_aversion",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "URINE",
                        value = formData.urine,
                        onValueChange = { onUpdateForm(formData.copy(urine = it)) },
                        placeholder = "Clear, burning",
                        quickSuggestions = listOf("Clear", "Burning", "Frequent night", "Scanty"),
                        testTag = "input_ph_urine",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "BOWEL (STOOL)",
                        value = formData.bowel,
                        onValueChange = { onUpdateForm(formData.copy(bowel = it)) },
                        placeholder = "Regular / Constipated",
                        quickSuggestions = listOf("Regular", "Constipated", "Hard dry", "Loose"),
                        testTag = "input_ph_bowel",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "PERSPIRATION",
                value = formData.perspiration,
                onValueChange = { onUpdateForm(formData.copy(perspiration = it)) },
                placeholder = "Scanty, profuse, staining",
                quickSuggestions = listOf("Scanty", "Profuse", "Head & neck", "Offensive", "Staining yellow"),
                testTag = "input_ph_perspiration",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "SLEEP",
                        value = formData.sleep,
                        onValueChange = { onUpdateForm(formData.copy(sleep = it)) },
                        placeholder = "Sound / Restless",
                        quickSuggestions = listOf("Sound", "Insomnia", "Restless", "Unrefreshing"),
                        testTag = "input_ph_sleep",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "DREAM",
                        value = formData.dream,
                        onValueChange = { onUpdateForm(formData.copy(dream = it)) },
                        placeholder = "Anxious, falling",
                        quickSuggestions = listOf("None", "Anxious", "Falling", "Business", "Frightful"),
                        testTag = "input_ph_dream",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedChipsCell(
                label = "THERMAL STATE",
                options = thermals,
                selectedValue = formData.thermalState,
                onSelect = { onUpdateForm(formData.copy(thermalState = it)) },
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "TENDENCY TO",
                value = formData.tendencyTo,
                onValueChange = { onUpdateForm(formData.copy(tendencyTo = it)) },
                placeholder = "Catch cold, skin eruptions",
                testTag = "input_ph_tendency",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "ADDICTION",
                        value = formData.addiction,
                        onValueChange = { onUpdateForm(formData.copy(addiction = it)) },
                        placeholder = "None / Tobacco / Alcohol",
                        quickSuggestions = listOf("None", "Tea / Coffee", "Tobacco", "Alcohol", "Smoking"),
                        testTag = "input_ph_addiction",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "ALLERGY",
                        value = formData.allergy,
                        onValueChange = { onUpdateForm(formData.copy(allergy = it)) },
                        placeholder = "Dust, pollen, none",
                        quickSuggestions = listOf("None", "Dust", "Pollen", "Food", "Drug"),
                        testTag = "input_ph_allergy",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedDropdownCell(
                        label = "MILESTONES",
                        selectedValue = formData.milestones,
                        options = listOf("Normal", "Delayed Walking", "Delayed Speech", "Late Dentition", "Not Applicable"),
                        onSelect = { onUpdateForm(formData.copy(milestones = it)) },
                        testTag = "input_ph_milestones",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedDropdownCell(
                        label = "VACCINATIONS",
                        selectedValue = formData.vaccinations,
                        options = listOf("Up to Date", "Partial", "Unvaccinated", "Reaction Noted"),
                        onSelect = { onUpdateForm(formData.copy(vaccinations = it)) },
                        testTag = "input_ph_vaccinations",
                        isDark = isDark
                    )
                }
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Vital Examination
// -------------------------------------------------------------------------------------------------
@Composable
fun VitalExaminationStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Clinical Vital Signs", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "TEMPERATURE",
                        value = formData.temperature,
                        onValueChange = { onUpdateForm(formData.copy(temperature = it)) },
                        placeholder = "e.g. 98.6",
                        suffixText = "°F",
                        testTag = "input_vital_temp",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "PULSE",
                        value = formData.pulse,
                        onValueChange = { onUpdateForm(formData.copy(pulse = it)) },
                        placeholder = "e.g. 78 bpm",
                        suffixText = "/min",
                        testTag = "input_vital_pulse",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "R.R. (RESPIRATORY RATE)",
                        value = formData.rr,
                        onValueChange = { onUpdateForm(formData.copy(rr = it)) },
                        placeholder = "e.g. 18",
                        suffixText = "/min",
                        testTag = "input_vital_rr",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "B.P. (BLOOD PRESSURE)",
                        value = formData.bp,
                        onValueChange = { onUpdateForm(formData.copy(bp = it)) },
                        placeholder = "e.g. 120/80",
                        suffixText = "mmHg",
                        testTag = "input_vital_bp",
                        isDark = isDark,
                        imeAction = ImeAction.Done
                    )
                }
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Menstrual History (if applicable)
// -------------------------------------------------------------------------------------------------
@Composable
fun MenstrualHistoryStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val isMalePatient = formData.sex.equals("Male", ignoreCase = true) || formData.sex.equals("M", ignoreCase = true)
    val numericAge = formData.age.filter { it.isDigit() }.toIntOrNull()
    val isChildPatient = numericAge != null && numericAge < 10
    val subtextColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if ((isMalePatient || isChildPatient) && !formData.menstrualApplicable) {
            IosGroupedBox(isDark = isDark) {
                Text(
                    text = if (isMalePatient) {
                        "Patient sex is recorded as Male — keep Menstrual History skipped."
                    } else {
                        "Patient age is under 10 yrs — keep Menstrual History skipped."
                    },
                    fontSize = 12.sp,
                    color = subtextColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                )
            }
        }
        IosSectionHeader(title = "Menstrual History", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedToggleRow(
                title = "Menstrual history (if applicable)",
                subtitle = if (formData.menstrualApplicable) "Active / Completed" else "Skipped / Not applicable for this patient",
                checked = formData.menstrualApplicable,
                onCheckedChange = { onUpdateForm(formData.copy(menstrualApplicable = it)) },
                isDark = isDark,
                switchTestTag = "switch_menstrual_applicable"
            )

            AnimatedVisibility(visible = formData.menstrualApplicable) {
                Column {
                    IosHairlineDivider(isDark)
                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "MENARCHE",
                                value = formData.menarche,
                                onValueChange = { onUpdateForm(formData.copy(menarche = it)) },
                                placeholder = "e.g. At 13 years",
                                testTag = "input_menarche",
                                isDark = isDark
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "L.M.P.",
                                value = formData.lmp,
                                onValueChange = { onUpdateForm(formData.copy(lmp = it)) },
                                placeholder = "e.g. 15th last month",
                                testTag = "input_lmp",
                                isDark = isDark
                            )
                        }
                    )
                    IosHairlineDivider(isDark)

                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedChipsCell(
                                label = "CYCLE REGULARITY",
                                options = listOf("Regular", "Irregular"),
                                selectedValue = if (formData.cycleRegular) "Regular" else "Irregular",
                                onSelect = { onUpdateForm(formData.copy(cycleRegular = it == "Regular")) },
                                isDark = isDark
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "DURATION",
                                value = formData.menstrualDuration,
                                onValueChange = { onUpdateForm(formData.copy(menstrualDuration = it)) },
                                placeholder = "e.g. 4-5 / 28 days",
                                testTag = "input_menstrual_duration",
                                isDark = isDark
                            )
                        }
                    )
                    IosHairlineDivider(isDark)

                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "CHARACTER OF MENSES",
                                value = formData.characterOfMenses,
                                onValueChange = { onUpdateForm(formData.copy(characterOfMenses = it)) },
                                placeholder = "e.g. Clotted, acrid",
                                testTag = "input_menstrual_character",
                                isDark = isDark
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "FLOW & QUANTITY",
                                value = formData.flowAndQuantity,
                                onValueChange = { onUpdateForm(formData.copy(flowAndQuantity = it)) },
                                placeholder = "e.g. Scanty, profuse",
                                testTag = "input_menstrual_flow",
                                isDark = isDark
                            )
                        }
                    )
                    IosHairlineDivider(isDark)

                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "COLOUR",
                                value = formData.menstrualColour,
                                onValueChange = { onUpdateForm(formData.copy(menstrualColour = it)) },
                                placeholder = "e.g. Bright red, dark",
                                testTag = "input_menstrual_colour",
                                isDark = isDark
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "ODOUR",
                                value = formData.menstrualOdour,
                                onValueChange = { onUpdateForm(formData.copy(menstrualOdour = it)) },
                                placeholder = "e.g. Offensive, odorless",
                                testTag = "input_menstrual_odour",
                                isDark = isDark
                            )
                        }
                    )
                }
            }
        }

        AnimatedVisibility(visible = formData.menstrualApplicable) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosSectionHeader(title = "Concomitants (Before · Beginning · During · After)", isDark = isDark)
                IosGroupedBox(isDark = isDark) {
                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "BEFORE MENSES",
                                value = formData.concomitantBefore,
                                onValueChange = { onUpdateForm(formData.copy(concomitantBefore = it)) },
                                placeholder = "e.g. Sadness, headache",
                                testTag = "input_concom_before",
                                isDark = isDark
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "BEGINNING OF MENSES",
                                value = formData.concomitantBeginning,
                                onValueChange = { onUpdateForm(formData.copy(concomitantBeginning = it)) },
                                placeholder = "e.g. Severe cramps, vomiting",
                                testTag = "input_concom_begin",
                                isDark = isDark
                            )
                        }
                    )
                    IosHairlineDivider(isDark)
                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "DURING MENSES",
                                value = formData.concomitantDuring,
                                onValueChange = { onUpdateForm(formData.copy(concomitantDuring = it)) },
                                placeholder = "e.g. Diarrhea, weeping",
                                testTag = "input_concom_during",
                                isDark = isDark
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "AFTER MENSES",
                                value = formData.concomitantAfter,
                                onValueChange = { onUpdateForm(formData.copy(concomitantAfter = it)) },
                                placeholder = "e.g. Extreme prostration",
                                testTag = "input_concom_after",
                                isDark = isDark
                            )
                        }
                    )
                }

                IosSectionHeader(title = "Leucorrhoea Details", isDark = isDark)
                IosGroupedBox(isDark = isDark) {
                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "CHARACTER",
                                value = formData.leucorrhoeaCharacter,
                                onValueChange = { onUpdateForm(formData.copy(leucorrhoeaCharacter = it)) },
                                placeholder = "e.g. Bland, acrid",
                                testTag = "input_leuco_char",
                                isDark = isDark
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "OCCURRENCE",
                                value = formData.leucorrhoeaOccurrence,
                                onValueChange = { onUpdateForm(formData.copy(leucorrhoeaOccurrence = it)) },
                                placeholder = "e.g. Mid-cycle, before",
                                testTag = "input_leuco_occ",
                                isDark = isDark
                            )
                        }
                    )
                    IosHairlineDivider(isDark)
                    IosGroupedTextCell(
                        label = "PAIN",
                        value = formData.leucorrhoeaPain,
                        onValueChange = { onUpdateForm(formData.copy(leucorrhoeaPain = it)) },
                        placeholder = "e.g. Sacral aching, lower abdominal dragging",
                        testTag = "input_leuco_pain",
                        isDark = isDark,
                        imeAction = ImeAction.Done
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Obstetric History (if applicable)
// -------------------------------------------------------------------------------------------------
@Composable
fun ObstetricHistoryStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val isMalePatient = formData.sex.equals("Male", ignoreCase = true) || formData.sex.equals("M", ignoreCase = true)
    val subtextColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isMalePatient && !formData.obstetricApplicable) {
            IosGroupedBox(isDark = isDark) {
                Text(
                    text = "Patient sex is recorded as Male — keep Obstetric History skipped.",
                    fontSize = 12.sp,
                    color = subtextColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                )
            }
        }
        IosSectionHeader(title = "Obstetric History", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedToggleRow(
                title = "Obstetric history (if applicable)",
                subtitle = if (formData.obstetricApplicable) "Active / Recorded" else "Skipped / Not applicable for this patient",
                checked = formData.obstetricApplicable,
                onCheckedChange = { onUpdateForm(formData.copy(obstetricApplicable = it)) },
                isDark = isDark,
                switchTestTag = "switch_obstetric_applicable"
            )
            AnimatedVisibility(visible = formData.obstetricApplicable) {
                Column {
                    IosHairlineDivider(isDark)
                    IosGroupedTextCell(
                        label = "G P A L (GRAVIDA, PARA, ABORTIONS, LIVING)",
                        value = formData.gpal,
                        onValueChange = { onUpdateForm(formData.copy(gpal = it)) },
                        placeholder = "e.g. G2 P1 A1 L1 — Full term normal delivery in 2022; 1 spontaneous abortion at 8 weeks in 2024",
                        minLines = 3,
                        testTag = "input_gpal",
                        isDark = isDark
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// General Physical Examination (10 fields)
// -------------------------------------------------------------------------------------------------
@Composable
fun GeneralPhysicalExamStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean,
    caseId: String = "draft"
) {
    val photoCtrl = rememberFieldAttachmentController(
        caseId = caseId,
        attachments = formData.attachments,
        onAttachmentsChanged = { onUpdateForm(formData.copy(attachments = it)) },
        isDark = isDark
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "General Physical Examination (G.P.E.)", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedDropdownCell(
                        label = "CONSCIOUSNESS",
                        selectedValue = formData.consciousness,
                        options = listOf("Alert & Oriented", "Drowsy", "Lethargic", "Stuporous", "Unconscious"),
                        onSelect = { onUpdateForm(formData.copy(consciousness = it)) },
                        testTag = "input_gpe_consciousness",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Consciousness") },
                        hasAttachment = photoCtrl.hasPhotos("Consciousness"),
                        onPreviewAttachment = { photoCtrl.openPreview("Consciousness") },
                        attachMenuContent = { photoCtrl.AttachPopup("Consciousness") }
                    )
                },
                rightContent = {
                    IosGroupedDropdownCell(
                        label = "BUILT",
                        selectedValue = formData.built,
                        options = listOf("Moderate", "Lean / Asthenic", "Stout / Obese", "Emaciated"),
                        onSelect = { onUpdateForm(formData.copy(built = it)) },
                        testTag = "input_gpe_built",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Built") },
                        hasAttachment = photoCtrl.hasPhotos("Built"),
                        onPreviewAttachment = { photoCtrl.openPreview("Built") },
                        attachMenuContent = { photoCtrl.AttachPopup("Built") }
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "HEIGHT",
                        value = formData.height,
                        onValueChange = { onUpdateForm(formData.copy(height = it)) },
                        placeholder = "e.g. 172",
                        suffixText = "cm",
                        testTag = "input_gpe_height",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Height") },
                        hasAttachment = photoCtrl.hasPhotos("Height"),
                        onPreviewAttachment = { photoCtrl.openPreview("Height") },
                        attachMenuContent = { photoCtrl.AttachPopup("Height") }
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "WEIGHT",
                        value = formData.weight,
                        onValueChange = { onUpdateForm(formData.copy(weight = it)) },
                        placeholder = "e.g. 68",
                        suffixText = "kg",
                        testTag = "input_gpe_weight",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Weight") },
                        hasAttachment = photoCtrl.hasPhotos("Weight"),
                        onPreviewAttachment = { photoCtrl.openPreview("Weight") },
                        attachMenuContent = { photoCtrl.AttachPopup("Weight") }
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "SKIN",
                        value = formData.skin,
                        onValueChange = { onUpdateForm(formData.copy(skin = it)) },
                        placeholder = "Dry, moist, pale",
                        quickSuggestions = listOf("Normal", "Dry", "Moist", "Pale", "Flushed"),
                        testTag = "input_gpe_skin",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Skin") },
                        hasAttachment = photoCtrl.hasPhotos("Skin"),
                        onPreviewAttachment = { photoCtrl.openPreview("Skin") },
                        attachMenuContent = { photoCtrl.AttachPopup("Skin") }
                    )
                },
                rightContent = {
                    IosGroupedDropdownCell(
                        label = "CONJUNCTIVA",
                        selectedValue = formData.conjunctiva,
                        options = listOf("Pink / Normal", "Pale (Pallor)", "Icteric (Yellow)", "Congested", "Cyanotic"),
                        onSelect = { onUpdateForm(formData.copy(conjunctiva = it)) },
                        testTag = "input_gpe_conjunctiva",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Conjunctiva") },
                        hasAttachment = photoCtrl.hasPhotos("Conjunctiva"),
                        onPreviewAttachment = { photoCtrl.openPreview("Conjunctiva") },
                        attachMenuContent = { photoCtrl.AttachPopup("Conjunctiva") }
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "NAILS",
                        value = formData.nails,
                        onValueChange = { onUpdateForm(formData.copy(nails = it)) },
                        placeholder = "Normal, brittle",
                        quickSuggestions = listOf("Normal", "Pale", "Brittle", "Clubbing"),
                        testTag = "input_gpe_nails",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Nails") },
                        hasAttachment = photoCtrl.hasPhotos("Nails"),
                        onPreviewAttachment = { photoCtrl.openPreview("Nails") },
                        attachMenuContent = { photoCtrl.AttachPopup("Nails") }
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "TONGUE",
                        value = formData.tongue,
                        onValueChange = { onUpdateForm(formData.copy(tongue = it)) },
                        placeholder = "Clean, coated",
                        quickSuggestions = listOf("Clean moist", "White coated", "Yellow coated", "Dry", "Mapped"),
                        testTag = "input_gpe_tongue",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Tongue") },
                        hasAttachment = photoCtrl.hasPhotos("Tongue"),
                        onPreviewAttachment = { photoCtrl.openPreview("Tongue") },
                        attachMenuContent = { photoCtrl.AttachPopup("Tongue") }
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "TEETH",
                        value = formData.teeth,
                        onValueChange = { onUpdateForm(formData.copy(teeth = it)) },
                        placeholder = "Intact, caries",
                        quickSuggestions = listOf("Intact", "Caries", "Bleeding gums", "Dentures"),
                        testTag = "input_gpe_teeth",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Teeth") },
                        hasAttachment = photoCtrl.hasPhotos("Teeth"),
                        onPreviewAttachment = { photoCtrl.openPreview("Teeth") },
                        attachMenuContent = { photoCtrl.AttachPopup("Teeth") }
                    )
                },
                rightContent = {
                    IosGroupedDropdownCell(
                        label = "LYMPH NODES",
                        selectedValue = formData.lymphNodes,
                        options = listOf("Non-palpable", "Cervical Enlarged", "Axillary Enlarged", "Inguinal Enlarged", "Generalized"),
                        onSelect = { onUpdateForm(formData.copy(lymphNodes = it)) },
                        testTag = "input_gpe_lymph",
                        isDark = isDark,
                        onAttachClick = { photoCtrl.openMenu("Lymph Nodes") },
                        hasAttachment = photoCtrl.hasPhotos("Lymph Nodes"),
                        onPreviewAttachment = { photoCtrl.openPreview("Lymph Nodes") },
                        attachMenuContent = { photoCtrl.AttachPopup("Lymph Nodes") }
                    )
                }
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Systemic Examination (4 systems)
// -------------------------------------------------------------------------------------------------
@Composable
fun SystemicExamStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean,
    caseId: String = "draft"
) {
    val photoCtrl = rememberFieldAttachmentController(
        caseId = caseId,
        attachments = formData.attachments,
        onAttachmentsChanged = { onUpdateForm(formData.copy(attachments = it)) },
        isDark = isDark
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Systemic Examination", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "RESPIRATORY SYSTEM (R.S.)",
                value = formData.respiratorySystem,
                onValueChange = { onUpdateForm(formData.copy(respiratorySystem = it)) },
                placeholder = "e.g. Vesicular breath sounds bilaterally, wheeze / rhonchi in right base...",
                minLines = 2,
                testTag = "input_sys_rs",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("Respiratory") },
                hasAttachment = photoCtrl.hasPhotos("Respiratory"),
                onPreviewAttachment = { photoCtrl.openPreview("Respiratory") },
                attachMenuContent = { photoCtrl.AttachPopup("Respiratory") }
            )
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "CARDIO VASCULAR SYSTEM (C.V.S.)",
                value = formData.cardiovascularSystem,
                onValueChange = { onUpdateForm(formData.copy(cardiovascularSystem = it)) },
                placeholder = "e.g. S1 S2 heard, no murmurs / gallop...",
                minLines = 2,
                testTag = "input_sys_cvs",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("Cardiovascular") },
                hasAttachment = photoCtrl.hasPhotos("Cardiovascular"),
                onPreviewAttachment = { photoCtrl.openPreview("Cardiovascular") },
                attachMenuContent = { photoCtrl.AttachPopup("Cardiovascular") }
            )
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "GASTRO INTESTINAL SYSTEM (G.I.S.)",
                value = formData.gastrointestinalSystem,
                onValueChange = { onUpdateForm(formData.copy(gastrointestinalSystem = it)) },
                placeholder = "e.g. Soft, non-tender, no hepatosplenomegaly, normal bowel sounds...",
                minLines = 2,
                testTag = "input_sys_gis",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("Gastrointestinal") },
                hasAttachment = photoCtrl.hasPhotos("Gastrointestinal"),
                onPreviewAttachment = { photoCtrl.openPreview("Gastrointestinal") },
                attachMenuContent = { photoCtrl.AttachPopup("Gastrointestinal") }
            )
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "CENTRAL NERVOUS SYSTEM (C.N.S.)",
                value = formData.centralNervousSystem,
                onValueChange = { onUpdateForm(formData.copy(centralNervousSystem = it)) },
                placeholder = "e.g. Higher functions intact, cranial nerves normal, reflexes 2+...",
                minLines = 2,
                testTag = "input_sys_cns",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("CNS") },
                hasAttachment = photoCtrl.hasPhotos("CNS"),
                onPreviewAttachment = { photoCtrl.openPreview("CNS") },
                attachMenuContent = { photoCtrl.AttachPopup("CNS") }
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Investigation (4 labeled sections)
// -------------------------------------------------------------------------------------------------
@Composable
fun InvestigationStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean,
    caseId: String = "draft"
) {
    val photoCtrl = rememberFieldAttachmentController(
        caseId = caseId,
        attachments = formData.attachments,
        onAttachmentsChanged = { onUpdateForm(formData.copy(attachments = it)) },
        isDark = isDark
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Clinical Investigations & Laboratory Findings", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "BLOOD INVESTIGATIONS",
                value = formData.investigationBlood,
                onValueChange = { onUpdateForm(formData.copy(investigationBlood = it)) },
                placeholder = "e.g. Hb: 12.4 gm%, TLC: 8,400, ESR: 18 mm/hr, Fasting Blood Sugar: 94 mg/dl...",
                minLines = 3,
                testTag = "input_inv_blood",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("Blood") },
                hasAttachment = photoCtrl.hasPhotos("Blood"),
                onPreviewAttachment = { photoCtrl.openPreview("Blood") },
                attachMenuContent = { photoCtrl.AttachPopup("Blood") }
            )
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "URINE INVESTIGATIONS",
                value = formData.investigationUrine,
                onValueChange = { onUpdateForm(formData.copy(investigationUrine = it)) },
                placeholder = "e.g. Routine: Albumin nil, Sugar nil, Pus cells 1-2 / hpf...",
                minLines = 2,
                testTag = "input_inv_urine",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("Urine") },
                hasAttachment = photoCtrl.hasPhotos("Urine"),
                onPreviewAttachment = { photoCtrl.openPreview("Urine") },
                attachMenuContent = { photoCtrl.AttachPopup("Urine") }
            )
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "RADIOLOGY (X-RAY / USG / CT / MRI)",
                value = formData.investigationRadiology,
                onValueChange = { onUpdateForm(formData.copy(investigationRadiology = it)) },
                placeholder = "e.g. Chest X-Ray PA: Clear lung fields, USG Abdomen: Normal liver...",
                minLines = 3,
                testTag = "input_inv_radiology",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("Radiology") },
                hasAttachment = photoCtrl.hasPhotos("Radiology"),
                onPreviewAttachment = { photoCtrl.openPreview("Radiology") },
                attachMenuContent = { photoCtrl.AttachPopup("Radiology") }
            )
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "OTHER INVESTIGATIONS (ECG, BIOPSY, ALLERGY TESTS)",
                value = formData.investigationOther,
                onValueChange = { onUpdateForm(formData.copy(investigationOther = it)) },
                placeholder = "e.g. 12-lead ECG normal sinus rhythm...",
                minLines = 2,
                testTag = "input_inv_other",
                isDark = isDark,
                onAttachClick = { photoCtrl.openMenu("Other Lab") },
                hasAttachment = photoCtrl.hasPhotos("Other Lab"),
                onPreviewAttachment = { photoCtrl.openPreview("Other Lab") },
                attachMenuContent = { photoCtrl.AttachPopup("Other Lab") }
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Diagnosis Steps
// -------------------------------------------------------------------------------------------------
@Composable
fun ProvisionalDiagnosisStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Provisional Diagnosis", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "PROVISIONAL CLINICAL DIAGNOSIS",
                value = formData.provisionalDiagnosis,
                onValueChange = { onUpdateForm(formData.copy(provisionalDiagnosis = it)) },
                placeholder = "e.g. Acute Allergic Rhinitis / Acute Bronchitis / Enteric Fever...",
                minLines = 4,
                isRequired = true,
                testTag = "input_provisional_diagnosis",
                isDark = isDark
            )
        }
    }
}

@Composable
fun FinalDiagnosisStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Final Diagnosis", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "FINAL CLINICAL DIAGNOSIS (WITH NOSOLOGICAL CODE)",
                value = formData.finalDiagnosis,
                onValueChange = { onUpdateForm(formData.copy(finalDiagnosis = it)) },
                placeholder = "e.g. Chronic Bronchial Asthma / Rheumatoid Arthritis...",
                minLines = 4,
                isRequired = true,
                testTag = "input_final_diagnosis",
                isDark = isDark
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Observation Step (Clinician's observation)
// -------------------------------------------------------------------------------------------------
@Composable
fun ObservationStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosSectionHeader(title = "Clinician Observation", isDark = isDark)
            IosInfoIconButton(
                title = "Clinician Observation",
                guidance = "Record objective observations of demeanor, body language, posture, speech tempo, and emotional manner (distinct from patient's own words).",
                isDark = isDark
            )
        }
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "CLINICAL OBSERVATION",
                value = formData.clinicianObservation,
                onValueChange = { onUpdateForm(formData.copy(clinicianObservation = it)) },
                placeholder = "Restless posture, avoids eye contact...",
                minLines = 8,
                isRequired = true,
                testTag = "input_clinician_observation",
                isDark = isDark
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Mental & Life Span (Patient's account)
// -------------------------------------------------------------------------------------------------
@Composable
fun MentalLifeSpanStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean,
    isAcute: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosSectionHeader(
                title = if (isAcute) "Acute Mental State" else "Mental & Life Span",
                isDark = isDark
            )
            IosInfoIconButton(
                title = if (isAcute) "Acute Mental State" else "Mental & Life Span",
                guidance = if (isAcute) {
                    "Patient's own account of acute mental state, fears, anxieties, mood alterations, and psychological reactions during this illness."
                } else {
                    "Comprehensive account of mental disposition, childhood environment, grief, mortification, life milestones, temperament, and relationships."
                },
                isDark = isDark
            )
        }
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = if (isAcute) "ACUTE MENTAL STATE" else "MENTAL & LIFE SPAN",
                value = formData.mentalLifeSpan,
                onValueChange = { onUpdateForm(formData.copy(mentalLifeSpan = it)) },
                placeholder = if (isAcute) "Fears, anxiety, mood in patient's words..." else "Temperament, grief, life events...",
                minLines = 9,
                isRequired = true,
                testTag = "input_mental_life_span",
                isDark = isDark
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Miasmatic Evaluation (Chronic)
// -------------------------------------------------------------------------------------------------
@Composable
fun MiasmaticEvaluationStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val miasms = listOf("Psoric", "Sycotic", "Syphilitic", "Tubercular", "Mixed")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Miasmatic Evaluation", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedDropdownCell(
                label = "PREDOMINANT MIASM *",
                selectedValue = formData.predominantMiasm,
                options = miasms,
                onSelect = { onUpdateForm(formData.copy(predominantMiasm = it)) },
                isDark = isDark,
                testTag = "dropdown_predominant_miasm"
            )
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "MIASMATIC REASONING",
                value = formData.miasmaticNotes,
                onValueChange = { onUpdateForm(formData.copy(miasmaticNotes = it)) },
                placeholder = "Psoric, Sycotic or Syphilitic justification...",
                minLines = 6,
                testTag = "input_miasmatic_notes",
                isDark = isDark
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Analysis of Symptoms
// -------------------------------------------------------------------------------------------------
@Composable
fun AnalysisOfSymptomsStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val types = KentHierarchyHelper.ALL_TYPES
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    var statusNotice by remember { mutableStateOf<String?>(null) }
    var draftDefaultType by remember { mutableStateOf("Physical General") }
    var draftDefaultFreq by remember { mutableStateOf("Common") }

    val muted = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)
    val chipBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    // Keep at least 1 manual Totality/Symptom card visible by default so doctors fill directly
    val displayItems = if (formData.symptomAnalysisList.isEmpty()) {
        listOf(SymptomAnalysisItem(symptomText = "", type = draftDefaultType, frequency = draftDefaultFreq))
    } else {
        formData.symptomAnalysisList
    }
    val isShowingDraftPlaceholder = formData.symptomAnalysisList.isEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosSectionHeader(title = "Classification & Frequency", isDark = isDark)
            IosInfoIconButton(
                title = "Symptom Analysis",
                guidance = "Classify each clinical symptom into Mental/Physical General or Particular and mark whether it is Common or Uncommon.",
                isDark = isDark
            )
        }

        // Compact Auto-Pull bar (Quick clinical note + Extract removed)
        IosGroupedBox(isDark = isDark) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 46.dp)
                    .clickable {
                        val pulled = KentHierarchyHelper.extractSymptomsFromForm(formData)
                        if (pulled.isEmpty()) {
                            statusNotice = "No intake symptoms found yet."
                        } else {
                            val existingKeys = formData.symptomAnalysisList.map { it.symptomText.trim().lowercase() }.toSet()
                            val newItems = pulled.filter { it.symptomText.trim().lowercase() !in existingKeys }
                            val merged = formData.symptomAnalysisList + newItems
                            onUpdateForm(formData.copy(symptomAnalysisList = merged))
                            statusNotice = if (newItems.isNotEmpty()) {
                                "Pulled ${newItems.size} symptom(s) from intake."
                            } else {
                                "All intake symptoms already added."
                            }
                        }
                    }
                    .testTag("btn_auto_pull_symptoms")
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = accentTerracotta)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Auto-Pull from Case Intake",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentTerracotta
                )
            }
            if (statusNotice != null) {
                IosHairlineDivider(isDark)
                Text(
                    text = statusNotice!!,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = accentSage,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        displayItems.forEachIndexed { index, item ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SYMPTOM ${(index + 1).toString().padStart(2, '0')}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.45.sp,
                        color = muted
                    )
                    if (!isShowingDraftPlaceholder && formData.symptomAnalysisList.size > 1) {
                        Text(
                            text = "Remove",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTerracotta,
                            modifier = Modifier.clickable {
                                val updated = formData.symptomAnalysisList.toMutableList()
                                updated.removeAt(index)
                                onUpdateForm(formData.copy(symptomAnalysisList = updated))
                            }
                        )
                    }
                }
                IosGroupedBox(isDark = isDark) {
                    IosGroupedTextCell(
                        label = "SYMPTOM DESCRIPTION",
                        value = item.symptomText,
                        onValueChange = { newVal ->
                            if (isShowingDraftPlaceholder) {
                                if (newVal.isNotEmpty()) {
                                    onUpdateForm(
                                        formData.copy(
                                            symptomAnalysisList = listOf(
                                                item.copy(symptomText = newVal)
                                            )
                                        )
                                    )
                                }
                            } else {
                                val updated = formData.symptomAnalysisList.toMutableList()
                                updated[index] = item.copy(symptomText = newVal)
                                onUpdateForm(formData.copy(symptomAnalysisList = updated))
                            }
                        },
                        placeholder = "Type clinical symptom...",
                        testTag = "input_analysis_text_$index",
                        isDark = isDark
                    )
                    IosHairlineDivider(isDark)

                    // 2x2 Symptom Classification Chips (Mental/Physical General/Particular)
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Classification",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = muted,
                            fontFamily = InterFontFamily
                        )
                        types.chunked(2).forEach { rowTypes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTypes.forEach { tp ->
                                    val isTypeSelected = item.type.equals(tp, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isTypeSelected) accentTerracotta.copy(alpha = 0.14f) else chipBg)
                                            .border(
                                                width = if (isTypeSelected) 1.dp else 0.8.dp,
                                                color = if (isTypeSelected) accentTerracotta else iosGroupedBorderColor(isDark),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                if (isShowingDraftPlaceholder) {
                                                    draftDefaultType = tp
                                                } else {
                                                    val updated = formData.symptomAnalysisList.toMutableList()
                                                    updated[index] = item.copy(type = tp)
                                                    onUpdateForm(formData.copy(symptomAnalysisList = updated))
                                                }
                                            }
                                            .padding(vertical = 9.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tp,
                                            fontSize = 12.sp,
                                            fontWeight = if (isTypeSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isTypeSelected) accentTerracotta else textColor,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IosHairlineDivider(isDark)

                    // Frequency Segmented Toggle (Common / Uncommon)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Frequency",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = muted
                        )
                        IosSegmentedControl(
                            options = listOf("Common", "Uncommon"),
                            selectedIndex = if (item.frequency.equals("Uncommon", ignoreCase = true)) 1 else 0,
                            onSelect = { selIdx ->
                                val freq = if (selIdx == 1) "Uncommon" else "Common"
                                if (isShowingDraftPlaceholder) {
                                    draftDefaultFreq = freq
                                } else {
                                    val updated = formData.symptomAnalysisList.toMutableList()
                                    updated[index] = item.copy(frequency = freq)
                                    onUpdateForm(formData.copy(symptomAnalysisList = updated))
                                }
                            },
                            isDark = isDark,
                            accentSelectedText = true,
                            modifier = Modifier.width(184.dp)
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val base = if (isShowingDraftPlaceholder) {
                    mutableListOf(SymptomAnalysisItem(type = draftDefaultType, frequency = draftDefaultFreq))
                } else {
                    formData.symptomAnalysisList.toMutableList()
                }
                base.add(SymptomAnalysisItem(type = "Physical General", frequency = "Common"))
                onUpdateForm(formData.copy(symptomAnalysisList = base))
            },
            colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("btn_add_analysis_symptom")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Symptom", fontWeight = FontWeight.SemiBold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Evaluation of Symptoms
// -------------------------------------------------------------------------------------------------
@Composable
fun EvaluationOfSymptomsStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val grades = listOf("+", "++", "+++")
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val count3 = formData.symptomEvaluationList.count { it.grade == "+++" }
    val count2 = formData.symptomEvaluationList.count { it.grade == "++" }
    val count1 = formData.symptomEvaluationList.count { it.grade == "+" }

    val muted = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)
    val chipBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Intensity Summary Strip (+++ | ++ | + only)
        IosGroupedBox(isDark = isDark) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 11.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EvalMetricCell(count = count3, label = "+++", valueColor = accentTerracotta, subtextColor = muted, modifier = Modifier.weight(1f))
                Box(modifier = Modifier.width(0.6.dp).height(24.dp).background(iosHairlineColor(isDark)))
                EvalMetricCell(count = count2, label = "++", valueColor = Color(0xFFD97724), subtextColor = muted, modifier = Modifier.weight(1f))
                Box(modifier = Modifier.width(0.6.dp).height(24.dp).background(iosHairlineColor(isDark)))
                EvalMetricCell(count = count1, label = "+", valueColor = accentSage, subtextColor = muted, modifier = Modifier.weight(1f))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosSectionHeader(title = "Evaluation of Symptoms", isDark = isDark)
            IosInfoIconButton(
                title = "Evaluation Guide",
                guidance = "Grades (+ / ++ / +++) assigned here flow directly into Totality and weighted Kent Repertorization.",
                isDark = isDark
            )
        }

        if (formData.symptomAnalysisList.isNotEmpty()) {
            IosGroupedBox(isDark = isDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            val existingByText = formData.symptomEvaluationList.associateBy { it.symptomText.trim().lowercase() }
                            val synced = formData.symptomAnalysisList
                                .filter { it.symptomText.isNotBlank() }
                                .map { an ->
                                    val existing = existingByText[an.symptomText.trim().lowercase()]
                                    SymptomEvaluationItem(
                                        symptomText = an.symptomText,
                                        grade = existing?.grade ?: KentHierarchyHelper.suggestedEvaluationGrade(an.type, an.frequency),
                                        type = an.type,
                                        frequency = an.frequency
                                    )
                                }
                            if (synced.isNotEmpty()) {
                                onUpdateForm(formData.copy(symptomEvaluationList = synced))
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentTerracotta)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (formData.symptomEvaluationList.isEmpty()) {
                            "Auto-populate from Analysis (${formData.symptomAnalysisList.size})"
                        } else {
                            "Sync Updated Symptoms from Analysis (${formData.symptomAnalysisList.size})"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTerracotta
                    )
                }
            }
        }

        if (formData.symptomEvaluationList.isEmpty()) {
            IosGroupedBox(isDark = isDark) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No symptoms evaluated yet.", fontSize = 12.sp, color = muted)
                }
            }
        } else {
            formData.symptomEvaluationList.forEachIndexed { index, item ->
                IosGroupedBox(isDark = isDark) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(chipBg)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(item.type, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = muted)
                            }
                            val isUncommon = item.frequency.equals("Uncommon", ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isUncommon) accentTerracotta.copy(alpha = 0.14f) else chipBg)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = item.frequency,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isUncommon) accentTerracotta else muted
                                )
                            }
                        }

                        Text(
                            text = "Remove",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTerracotta,
                            modifier = Modifier.clickable {
                                val updated = formData.symptomEvaluationList.toMutableList()
                                updated.removeAt(index)
                                onUpdateForm(formData.copy(symptomEvaluationList = updated))
                            }
                        )
                    }
                    IosHairlineDivider(isDark)

                    IosGroupedTextCell(
                        label = "SYMPTOM TEXT",
                        value = item.symptomText,
                        onValueChange = { newVal ->
                            val updated = formData.symptomEvaluationList.toMutableList()
                            updated[index] = item.copy(symptomText = newVal)
                            onUpdateForm(formData.copy(symptomEvaluationList = updated))
                        },
                        placeholder = "Symptom",
                        testTag = "input_eval_text_$index",
                        isDark = isDark
                    )
                    IosHairlineDivider(isDark)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Intensity",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = muted,
                            fontFamily = InterFontFamily
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            grades.forEach { g ->
                                val isSelected = item.grade == g
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) accentTerracotta else chipBg)
                                        .border(0.8.dp, if (isSelected) accentTerracotta else iosGroupedBorderColor(isDark), RoundedCornerShape(8.dp))
                                        .clickable {
                                            val updated = formData.symptomEvaluationList.toMutableList()
                                            updated[index] = item.copy(grade = g)
                                            onUpdateForm(formData.copy(symptomEvaluationList = updated))
                                        }
                                        .padding(vertical = 7.dp, horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = g,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (isSelected) Color.White else textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                val updated = formData.symptomEvaluationList.toMutableList()
                updated.add(SymptomEvaluationItem(grade = "+", type = "Physical General", frequency = "Common"))
                onUpdateForm(formData.copy(symptomEvaluationList = updated))
            },
            colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("btn_add_eval_symptom")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Symptom to Evaluation", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EvalMetricCell(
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
            fontSize = 17.sp,
            color = valueColor,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = TABULAR_NUMS)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = subtextColor,
            maxLines = 1
        )
    }
}
