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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClinicalFormData
import com.example.data.KentHierarchyHelper
import com.example.data.KentObservationsCatalog
import com.example.data.SymptomAnalysisItem
import com.example.data.SymptomEvaluationItem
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
    isDark: Boolean
) {
    val context = LocalContext.current
    val maritalOptions = listOf("Single", "Married", "Widowed", "Divorced", "Child")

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

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "SR. NO.",
                    value = formData.srNo,
                    onValueChange = { onUpdateForm(formData.copy(srNo = it)) },
                    placeholder = "e.g. 101",
                    testTag = "input_sr_no",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "O.P.D. CASE NO.",
                    value = formData.opdCaseNo,
                    onValueChange = { onUpdateForm(formData.copy(opdCaseNo = it)) },
                    placeholder = "e.g. OPD-2026/045",
                    testTag = "input_opd_no",
                    isDark = isDark,
                    modifier = Modifier.weight(1.3f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "PATIENT NAME *",
                    value = formData.name,
                    onValueChange = { onUpdateForm(formData.copy(name = it)) },
                    placeholder = "Full Name",
                    testTag = "input_patient_name",
                    isDark = isDark,
                    modifier = Modifier.weight(1.8f)
                )
                ClinicalTextField(
                    label = "DATE (DD/MM/YYYY)",
                    value = formData.date,
                    onValueChange = { onUpdateForm(formData.copy(date = it)) },
                    placeholder = "dd/MM/yyyy",
                    testTag = "input_case_date",
                    isDark = isDark,
                    modifier = Modifier.weight(1.35f),
                    trailingIcon = {
                        IconButton(onClick = ::openDatePicker) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Pick date",
                                tint = if (isDark) TerracottaLight else TerracottaPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "AGE",
                    value = formData.age,
                    onValueChange = { onUpdateForm(formData.copy(age = it)) },
                    placeholder = "e.g. 34 yrs",
                    testTag = "input_patient_age",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "SEX",
                    value = formData.sex,
                    onValueChange = { onUpdateForm(formData.copy(sex = it)) },
                    placeholder = "Male / Female / Other",
                    testTag = "input_patient_gender",
                    isDark = isDark,
                    modifier = Modifier.weight(1.2f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "QUALIFICATION",
                    value = formData.qualification,
                    onValueChange = { onUpdateForm(formData.copy(qualification = it)) },
                    placeholder = "e.g. Graduate, M.Sc.",
                    testTag = "input_qualification",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "RELIGION",
                    value = formData.religion,
                    onValueChange = { onUpdateForm(formData.copy(religion = it)) },
                    placeholder = "e.g. Hindu / Christian / Muslim",
                    testTag = "input_religion",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "OCCUPATION",
                    value = formData.occupation,
                    onValueChange = { onUpdateForm(formData.copy(occupation = it)) },
                    placeholder = "e.g. Software Engineer, Farmer",
                    testTag = "input_patient_occupation",
                    isDark = isDark,
                    modifier = Modifier.weight(1.2f)
                )
                ClinicalDropdown(
                    label = "MARITAL STATUS",
                    selectedValue = formData.maritalStatus,
                    options = maritalOptions,
                    onSelect = { onUpdateForm(formData.copy(maritalStatus = it)) },
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    testTag = "dropdown_marital_status"
                )
            }

            ClinicalTextField(
                label = "RESIDENTIAL ADDRESS",
                value = formData.address,
                onValueChange = { onUpdateForm(formData.copy(address = it)) },
                placeholder = "Full Address & Contact details",
                testTag = "input_patient_contact",
                isDark = isDark,
                minLines = 2
            )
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
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Record any co-existing secondary complaints, side effects, or minor symptoms that accompany the primary disorder.",
                fontSize = 12.sp,
                color = subtextColor
            )
            ClinicalTextField(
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
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Personal characteristics & generals",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isDark) TerracottaLight else TerracottaPrimary
            )

            // Appetite & Thirst
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "APPETITE",
                    value = formData.appetite,
                    onValueChange = { onUpdateForm(formData.copy(appetite = it)) },
                    placeholder = "e.g. Ravenous, easy satiety, loss of appetite",
                    testTag = "input_ph_appetite",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "THIRST",
                    value = formData.thirst,
                    onValueChange = { onUpdateForm(formData.copy(thirst = it)) },
                    placeholder = "e.g. Thirstless, sips often, large cold drinks",
                    testTag = "input_ph_thirst",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            // Desire & Aversion
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "DESIRE (CRAVINGS)",
                    value = formData.desire,
                    onValueChange = { onUpdateForm(formData.copy(desire = it)) },
                    placeholder = "e.g. Sweets, salt, pungent, spicy, eggs",
                    testTag = "input_ph_desire",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "AVERSION",
                    value = formData.aversion,
                    onValueChange = { onUpdateForm(formData.copy(aversion = it)) },
                    placeholder = "e.g. Milk, fat/meat, bread, warm food",
                    testTag = "input_ph_aversion",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            // Urine & Bowel
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "URINE",
                    value = formData.urine,
                    onValueChange = { onUpdateForm(formData.copy(urine = it)) },
                    placeholder = "e.g. Clear, offensive, burning, nocturnal frequency",
                    testTag = "input_ph_urine",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "BOWEL (STOOL)",
                    value = formData.bowel,
                    onValueChange = { onUpdateForm(formData.copy(bowel = it)) },
                    placeholder = "e.g. Constipated hard dry, ineffectual urging",
                    testTag = "input_ph_bowel",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            // Perspiration
            ClinicalTextField(
                label = "PERSPIRATION",
                value = formData.perspiration,
                onValueChange = { onUpdateForm(formData.copy(perspiration = it)) },
                placeholder = "e.g. Profuse head/chest, staining yellow, offensive foot sweat",
                testTag = "input_ph_perspiration",
                isDark = isDark
            )

            // Sleep & Dream
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "SLEEP",
                    value = formData.sleep,
                    onValueChange = { onUpdateForm(formData.copy(sleep = it)) },
                    placeholder = "e.g. Insomnia 2-4 AM, restless, starts on falling asleep",
                    testTag = "input_ph_sleep",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "DREAM",
                    value = formData.dream,
                    onValueChange = { onUpdateForm(formData.copy(dream = it)) },
                    placeholder = "e.g. Falling, snakes, anxious business, ghosts",
                    testTag = "input_ph_dream",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            // Thermal State (with Quick Selector Chips)
            Column {
                Text(
                    text = "Thermal state",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) TerracottaLight else TerracottaPrimary,
                    fontFamily = InterFontFamily
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    thermals.forEach { state ->
                        val isSelected = formData.thermalState.equals(state, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) TerracottaPrimary else (if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant))
                                .clickable { onUpdateForm(formData.copy(thermalState = state)) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                color = if (isSelected) Color.White else textColor
                            )
                        }
                    }
                }
            }

            // Tendency to
            ClinicalTextField(
                label = "TENDENCY TO",
                value = formData.tendencyTo,
                onValueChange = { onUpdateForm(formData.copy(tendencyTo = it)) },
                placeholder = "e.g. Catch cold easily, suppuration, hemorrhage, skin eruptions",
                testTag = "input_ph_tendency",
                isDark = isDark
            )

            // Addiction & Allergy
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "ADDICTION",
                    value = formData.addiction,
                    onValueChange = { onUpdateForm(formData.copy(addiction = it)) },
                    placeholder = "e.g. Tobacco, alcohol, tea, none",
                    testTag = "input_ph_addiction",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "ALLERGY",
                    value = formData.allergy,
                    onValueChange = { onUpdateForm(formData.copy(allergy = it)) },
                    placeholder = "e.g. Dust, pollen, NSAIDs, sulfur",
                    testTag = "input_ph_allergy",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            // Milestones & Vaccinations
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "MILESTONES",
                    value = formData.milestones,
                    onValueChange = { onUpdateForm(formData.copy(milestones = it)) },
                    placeholder = "e.g. Normal walking/dentition / Delayed",
                    testTag = "input_ph_milestones",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "VACCINATIONS",
                    value = formData.vaccinations,
                    onValueChange = { onUpdateForm(formData.copy(vaccinations = it)) },
                    placeholder = "e.g. Fully vaccinated, bad effects of vaccination",
                    testTag = "input_ph_vaccinations",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }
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
    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Clinical vital signs",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isDark) TerracottaLight else TerracottaPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "TEMPERATURE",
                    value = formData.temperature,
                    onValueChange = { onUpdateForm(formData.copy(temperature = it)) },
                    placeholder = "e.g. 98.6 °F",
                    testTag = "input_vital_temp",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "PULSE",
                    value = formData.pulse,
                    onValueChange = { onUpdateForm(formData.copy(pulse = it)) },
                    placeholder = "e.g. 78 bpm, full / thready",
                    testTag = "input_vital_pulse",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClinicalTextField(
                    label = "R.R. (RESPIRATORY RATE)",
                    value = formData.rr,
                    onValueChange = { onUpdateForm(formData.copy(rr = it)) },
                    placeholder = "e.g. 18 /min",
                    testTag = "input_vital_rr",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "B.P. (BLOOD PRESSURE)",
                    value = formData.bp,
                    onValueChange = { onUpdateForm(formData.copy(bp = it)) },
                    placeholder = "e.g. 120/80 mmHg",
                    testTag = "input_vital_bp",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }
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
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val tableBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header with toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Menstrual history (if applicable)",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (isDark) TerracottaLight else TerracottaPrimary
                    )
                    Text(
                        text = if (formData.menstrualApplicable) "Active / Completed" else "Skipped / Not applicable for this patient",
                        fontSize = 11.sp,
                        color = subtextColor
                    )
                }

                Switch(
                    checked = formData.menstrualApplicable,
                    onCheckedChange = { onUpdateForm(formData.copy(menstrualApplicable = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = TerracottaPrimary),
                    modifier = Modifier.testTag("switch_menstrual_applicable")
                )
            }

            AnimatedVisibility(visible = formData.menstrualApplicable) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ClinicalTextField(
                            label = "MENARCHE",
                            value = formData.menarche,
                            onValueChange = { onUpdateForm(formData.copy(menarche = it)) },
                            placeholder = "e.g. At 13 years",
                            testTag = "input_menarche",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        ClinicalTextField(
                            label = "L.M.P. (LAST MENSTRUAL PERIOD)",
                            value = formData.lmp,
                            onValueChange = { onUpdateForm(formData.copy(lmp = it)) },
                            placeholder = "e.g. 15th of last month",
                            testTag = "input_lmp",
                            isDark = isDark,
                            modifier = Modifier.weight(1.3f)
                        )
                    }

                    // Cycle Toggle (Regular / Irregular) & Duration
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cycle regularity",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) TerracottaLight else TerracottaPrimary,
                                fontFamily = InterFontFamily
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (formData.cycleRegular) TerracottaPrimary else (if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant))
                                        .clickable { onUpdateForm(formData.copy(cycleRegular = true)) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Regular",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (formData.cycleRegular) Color.White else textColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (!formData.cycleRegular) TerracottaPrimary else (if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant))
                                        .clickable { onUpdateForm(formData.copy(cycleRegular = false)) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Irregular",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (!formData.cycleRegular) Color.White else textColor
                                    )
                                }
                            }
                        }

                        ClinicalTextField(
                            label = "DURATION",
                            value = formData.menstrualDuration,
                            onValueChange = { onUpdateForm(formData.copy(menstrualDuration = it)) },
                            placeholder = "e.g. 4-5 days / 28 days cycle",
                            testTag = "input_menstrual_duration",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Character, Flow & Quantity
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ClinicalTextField(
                            label = "CHARACTER OF MENSES",
                            value = formData.characterOfMenses,
                            onValueChange = { onUpdateForm(formData.copy(characterOfMenses = it)) },
                            placeholder = "e.g. Clotted, stringy, acrid, dark",
                            testTag = "input_menstrual_character",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        ClinicalTextField(
                            label = "FLOW & QUANTITY",
                            value = formData.flowAndQuantity,
                            onValueChange = { onUpdateForm(formData.copy(flowAndQuantity = it)) },
                            placeholder = "e.g. Scanty, profuse, night only",
                            testTag = "input_menstrual_flow",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Colour & Odour
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ClinicalTextField(
                            label = "COLOUR",
                            value = formData.menstrualColour,
                            onValueChange = { onUpdateForm(formData.copy(menstrualColour = it)) },
                            placeholder = "e.g. Bright red, pitch black, pale",
                            testTag = "input_menstrual_colour",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        ClinicalTextField(
                            label = "ODOUR",
                            value = formData.menstrualOdour,
                            onValueChange = { onUpdateForm(formData.copy(menstrualOdour = it)) },
                            placeholder = "e.g. Offensive, pungent, odorless",
                            testTag = "input_menstrual_odour",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Concomitants Table: Before, Beginning, During, After menses
                    Text(
                        text = "Concomitants table (Before, Beginning, During, After)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) TerracottaLight else TerracottaPrimary,
                        fontFamily = InterFontFamily
                    )

                    val scroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scroll)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, tableBorderColor, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .background(if (isDark) Color(0x33B5502F) else Color(0x20B5502F))
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text("BEFORE MENSES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.width(170.dp))
                            Text("BEGINNING OF MENSES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.width(170.dp))
                            Text("DURING MENSES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.width(170.dp))
                            Text("AFTER MENSES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.width(170.dp))
                        }
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                            TableInputCell(
                                value = formData.concomitantBefore,
                                onValueChange = { onUpdateForm(formData.copy(concomitantBefore = it)) },
                                placeholder = "e.g. Sadness, headache",
                                modifier = Modifier.width(170.dp),
                                isDark = isDark,
                                testTag = "input_concom_before"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TableInputCell(
                                value = formData.concomitantBeginning,
                                onValueChange = { onUpdateForm(formData.copy(concomitantBeginning = it)) },
                                placeholder = "e.g. Severe cramps, vomiting",
                                modifier = Modifier.width(170.dp),
                                isDark = isDark,
                                testTag = "input_concom_begin"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TableInputCell(
                                value = formData.concomitantDuring,
                                onValueChange = { onUpdateForm(formData.copy(concomitantDuring = it)) },
                                placeholder = "e.g. Diarrhea, weeping",
                                modifier = Modifier.width(170.dp),
                                isDark = isDark,
                                testTag = "input_concom_during"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TableInputCell(
                                value = formData.concomitantAfter,
                                onValueChange = { onUpdateForm(formData.copy(concomitantAfter = it)) },
                                placeholder = "e.g. Extreme prostration",
                                modifier = Modifier.width(170.dp),
                                isDark = isDark,
                                testTag = "input_concom_after"
                            )
                        }
                    }

                    // Leucorrhoea
                    Text(
                        text = "Leucorrhoea details",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) TerracottaLight else TerracottaPrimary,
                        fontFamily = InterFontFamily
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ClinicalTextField(
                            label = "CHARACTER",
                            value = formData.leucorrhoeaCharacter,
                            onValueChange = { onUpdateForm(formData.copy(leucorrhoeaCharacter = it)) },
                            placeholder = "e.g. Bland, acrid, albuminous",
                            testTag = "input_leuco_char",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        ClinicalTextField(
                            label = "OCCURRENCE",
                            value = formData.leucorrhoeaOccurrence,
                            onValueChange = { onUpdateForm(formData.copy(leucorrhoeaOccurrence = it)) },
                            placeholder = "e.g. Mid-cycle, before menses",
                            testTag = "input_leuco_occ",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        ClinicalTextField(
                            label = "PAIN",
                            value = formData.leucorrhoeaPain,
                            onValueChange = { onUpdateForm(formData.copy(leucorrhoeaPain = it)) },
                            placeholder = "e.g. Sacral aching",
                            testTag = "input_leuco_pain",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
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
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Obstetric history (if applicable)",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (isDark) TerracottaLight else TerracottaPrimary
                    )
                    Text(
                        text = if (formData.obstetricApplicable) "Active / Recorded" else "Skipped / Not applicable for this patient",
                        fontSize = 11.sp,
                        color = subtextColor
                    )
                }

                Switch(
                    checked = formData.obstetricApplicable,
                    onCheckedChange = { onUpdateForm(formData.copy(obstetricApplicable = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = TerracottaPrimary),
                    modifier = Modifier.testTag("switch_obstetric_applicable")
                )
            }

            AnimatedVisibility(visible = formData.obstetricApplicable) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClinicalTextField(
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
    isDark: Boolean
) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "General physical examination (G.P.E.)",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isDark) TerracottaLight else TerracottaPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClinicalTextField(
                    label = "CONSCIOUSNESS",
                    value = formData.consciousness,
                    onValueChange = { onUpdateForm(formData.copy(consciousness = it)) },
                    placeholder = "e.g. Alert, oriented, drowsy",
                    testTag = "input_gpe_consciousness",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "BUILT",
                    value = formData.built,
                    onValueChange = { onUpdateForm(formData.copy(built = it)) },
                    placeholder = "e.g. Moderate, emaciated, obese",
                    testTag = "input_gpe_built",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClinicalTextField(
                    label = "HEIGHT",
                    value = formData.height,
                    onValueChange = { onUpdateForm(formData.copy(height = it)) },
                    placeholder = "e.g. 172 cm",
                    testTag = "input_gpe_height",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "WEIGHT",
                    value = formData.weight,
                    onValueChange = { onUpdateForm(formData.copy(weight = it)) },
                    placeholder = "e.g. 68 kg",
                    testTag = "input_gpe_weight",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClinicalTextField(
                    label = "SKIN",
                    value = formData.skin,
                    onValueChange = { onUpdateForm(formData.copy(skin = it)) },
                    placeholder = "e.g. Dry, moist, pale, eruptions",
                    testTag = "input_gpe_skin",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "CONJUNCTIVA",
                    value = formData.conjunctiva,
                    onValueChange = { onUpdateForm(formData.copy(conjunctiva = it)) },
                    placeholder = "e.g. Pink, pale (pallor), icteric",
                    testTag = "input_gpe_conjunctiva",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClinicalTextField(
                    label = "NAILS",
                    value = formData.nails,
                    onValueChange = { onUpdateForm(formData.copy(nails = it)) },
                    placeholder = "e.g. Clubbing, koilonychia, brittle",
                    testTag = "input_gpe_nails",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "TONGUE",
                    value = formData.tongue,
                    onValueChange = { onUpdateForm(formData.copy(tongue = it)) },
                    placeholder = "e.g. White coated, mapped, strawberry, dry red",
                    testTag = "input_gpe_tongue",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClinicalTextField(
                    label = "TEETH",
                    value = formData.teeth,
                    onValueChange = { onUpdateForm(formData.copy(teeth = it)) },
                    placeholder = "e.g. Intact, caries, sordes, bleeding gums",
                    testTag = "input_gpe_teeth",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ClinicalTextField(
                    label = "LYMPH NODES",
                    value = formData.lymphNodes,
                    onValueChange = { onUpdateForm(formData.copy(lymphNodes = it)) },
                    placeholder = "e.g. Non-palpable / Cervical enlarged",
                    testTag = "input_gpe_lymph",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }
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
    isDark: Boolean
) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Systemic examination",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isDark) TerracottaLight else TerracottaPrimary
            )

            ClinicalTextField(
                label = "RESPIRATORY SYSTEM (R.S.)",
                value = formData.respiratorySystem,
                onValueChange = { onUpdateForm(formData.copy(respiratorySystem = it)) },
                placeholder = "e.g. Vesicular breath sounds bilaterally, wheeze / rhonchi in right base...",
                minLines = 2,
                testTag = "input_sys_rs",
                isDark = isDark
            )

            ClinicalTextField(
                label = "CARDIO VASCULAR SYSTEM (C.V.S.)",
                value = formData.cardiovascularSystem,
                onValueChange = { onUpdateForm(formData.copy(cardiovascularSystem = it)) },
                placeholder = "e.g. S1 S2 heard, no murmurs / gallop...",
                minLines = 2,
                testTag = "input_sys_cvs",
                isDark = isDark
            )

            ClinicalTextField(
                label = "GASTRO INTESTINAL SYSTEM (G.I.S.)",
                value = formData.gastrointestinalSystem,
                onValueChange = { onUpdateForm(formData.copy(gastrointestinalSystem = it)) },
                placeholder = "e.g. Soft, non-tender, no hepatosplenomegaly, normal bowel sounds...",
                minLines = 2,
                testTag = "input_sys_gis",
                isDark = isDark
            )

            ClinicalTextField(
                label = "CENTRAL NERVOUS SYSTEM (C.N.S.)",
                value = formData.centralNervousSystem,
                onValueChange = { onUpdateForm(formData.copy(centralNervousSystem = it)) },
                placeholder = "e.g. Higher functions intact, cranial nerves normal, reflexes 2+...",
                minLines = 2,
                testTag = "input_sys_cns",
                isDark = isDark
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
    isDark: Boolean
) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Clinical investigations & laboratory findings",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isDark) TerracottaLight else TerracottaPrimary
            )

            ClinicalTextField(
                label = "BLOOD INVESTIGATIONS",
                value = formData.investigationBlood,
                onValueChange = { onUpdateForm(formData.copy(investigationBlood = it)) },
                placeholder = "e.g. Hb: 12.4 gm%, TLC: 8,400, ESR: 18 mm/hr, Fasting Blood Sugar: 94 mg/dl...",
                minLines = 3,
                testTag = "input_inv_blood",
                isDark = isDark
            )

            ClinicalTextField(
                label = "URINE INVESTIGATIONS",
                value = formData.investigationUrine,
                onValueChange = { onUpdateForm(formData.copy(investigationUrine = it)) },
                placeholder = "e.g. Routine: Albumin nil, Sugar nil, Pus cells 1-2 / hpf...",
                minLines = 2,
                testTag = "input_inv_urine",
                isDark = isDark
            )

            ClinicalTextField(
                label = "RADIOLOGY (X-RAY / USG / CT / MRI)",
                value = formData.investigationRadiology,
                onValueChange = { onUpdateForm(formData.copy(investigationRadiology = it)) },
                placeholder = "e.g. Chest X-Ray PA: Clear lung fields, USG Abdomen: Normal liver...",
                minLines = 3,
                testTag = "input_inv_radiology",
                isDark = isDark
            )

            ClinicalTextField(
                label = "OTHER INVESTIGATIONS (ECG, BIOPSY, ALLERGY TESTS)",
                value = formData.investigationOther,
                onValueChange = { onUpdateForm(formData.copy(investigationOther = it)) },
                placeholder = "e.g. 12-lead ECG normal sinus rhythm...",
                minLines = 2,
                testTag = "input_inv_other",
                isDark = isDark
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
    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ClinicalTextField(
                label = "PROVISIONAL CLINICAL DIAGNOSIS *",
                value = formData.provisionalDiagnosis,
                onValueChange = { onUpdateForm(formData.copy(provisionalDiagnosis = it)) },
                placeholder = "e.g. Acute Allergic Rhinitis / Acute Bronchitis / Enteric Fever...",
                minLines = 4,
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
    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ClinicalTextField(
                label = "FINAL CLINICAL DIAGNOSIS (WITH NOSOLOGICAL CODE) *",
                value = formData.finalDiagnosis,
                onValueChange = { onUpdateForm(formData.copy(finalDiagnosis = it)) },
                placeholder = "e.g. Chronic Bronchial Asthma / Rheumatoid Arthritis...",
                minLines = 4,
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
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Record the clinician's own objective observations of the patient's demeanor, body language, facial micro-expressions, posture, speech tempo, tone, emotional expression, and manner of relating during the consultation (distinct from what the patient verbally reports).",
                fontSize = 12.sp,
                color = subtextColor
            )

            ClinicalTextField(
                label = "CLINICIAN'S CLINICAL OBSERVATION *",
                value = formData.clinicianObservation,
                onValueChange = { onUpdateForm(formData.copy(clinicianObservation = it)) },
                placeholder = "e.g. Patient sits on the very edge of the chair, biting nails nervously. Rapid anxious speech, avoids eye contact when discussing family. Extremely orderly clothing with neat pocket handkerchief...",
                minLines = 8,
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
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = if (isAcute) {
                    "Patient's own account of their acute mental state, fears, anxieties, mood alterations, and psychological reactions during this illness."
                } else {
                    "Comprehensive account of patient's mental disposition, childhood environment, grief, mortification, life milestones, personality temperament, and interpersonal relationships."
                },
                fontSize = 12.sp,
                color = subtextColor
            )

            ClinicalTextField(
                label = if (isAcute) "ACUTE MENTAL STATE & PERSONALITY *" else "MENTAL & LIFE SPAN NARRATIVE *",
                value = formData.mentalLifeSpan,
                onValueChange = { onUpdateForm(formData.copy(mentalLifeSpan = it)) },
                placeholder = "Enter patient's subjective psychological state in their own words...",
                minLines = 9,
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

    GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ClinicalDropdown(
                label = "PREDOMINANT MIASM *",
                selectedValue = formData.predominantMiasm,
                options = miasms,
                onSelect = { onUpdateForm(formData.copy(predominantMiasm = it)) },
                isDark = isDark,
                testTag = "dropdown_predominant_miasm"
            )

            ClinicalTextField(
                label = "MIASMATIC REASONING & CLINICAL ANALYSIS NOTES",
                value = formData.miasmaticNotes,
                onValueChange = { onUpdateForm(formData.copy(miasmaticNotes = it)) },
                placeholder = "Detail the clinical justification: Psoric functional disturbances and itch, Sycotic overgrowth/incoordination, Syphilitic destructive degeneration, or Tubercular rapid wasting...",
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
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    var quickNote by remember { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick Intake Pull + Hinglish / Raw Note Extractor
        GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Classification & Frequency (Kent Hierarchy)",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = accentTerracotta
                )
                Text(
                    text = "Pull symptoms directly from your case intake or type quick notes separated by commas.",
                    fontSize = 12.sp,
                    color = subtextColor
                )

                OutlinedButton(
                    onClick = {
                        val pulled = KentHierarchyHelper.extractSymptomsFromForm(formData)
                        if (pulled.isEmpty()) {
                            statusNotice = "No symptoms found in earlier intake fields yet."
                        } else {
                            val existingKeys = formData.symptomAnalysisList.map { it.symptomText.trim().lowercase() }.toSet()
                            val newItems = pulled.filter { it.symptomText.trim().lowercase() !in existingKeys }
                            val merged = formData.symptomAnalysisList + newItems
                            onUpdateForm(formData.copy(symptomAnalysisList = merged))
                            statusNotice = if (newItems.isNotEmpty()) {
                                "Pulled ${newItems.size} symptom(s) from case intake."
                            } else {
                                "All intake symptoms are already in Analysis."
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_auto_pull_symptoms")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentTerracotta)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Auto-Pull Symptoms from Case Intake",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTerracotta
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = quickNote,
                        onValueChange = { quickNote = it },
                        placeholder = { Text("Quick clinical note (e.g. headache in sun, desires salt, worse 2 AM)", fontSize = 12.sp, color = subtextColor) },
                        singleLine = true,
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
                            .weight(1f)
                            .testTag("input_quick_extract")
                    )

                    Button(
                        onClick = {
                            val extracted = KentHierarchyHelper.extractQuickNoteSymptoms(quickNote)
                            if (extracted.isNotEmpty()) {
                                val existingKeys = formData.symptomAnalysisList.map { it.symptomText.trim().lowercase() }.toSet()
                                val fresh = extracted.filter { it.symptomText.trim().lowercase() !in existingKeys }
                                onUpdateForm(formData.copy(symptomAnalysisList = formData.symptomAnalysisList + fresh))
                                quickNote = ""
                                statusNotice = "Extracted ${fresh.size} classified symptom(s)."
                            }
                        },
                        enabled = quickNote.trim().length >= 3,
                        colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("btn_quick_extract")
                    ) {
                        Text("Extract", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                    }
                }

                if (statusNotice != null) {
                    Text(
                        text = statusNotice!!,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentSage
                    )
                }
            }
        }

        if (formData.symptomAnalysisList.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No symptoms analyzed yet. Tap 'Auto-Pull' above or '+ Add Symptom' below.",
                        fontSize = 12.5.sp,
                        color = subtextColor
                    )
                }
            }
        } else {
            formData.symptomAnalysisList.forEachIndexed { index, item ->
                GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(pillBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = (index + 1).toString().padStart(2, '0'),
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = subtextColor
                                    )
                                }
                                Text(
                                    text = "Symptom",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtextColor
                                )
                            }

                            IconButton(
                                onClick = {
                                    val updated = formData.symptomAnalysisList.toMutableList()
                                    updated.removeAt(index)
                                    onUpdateForm(formData.copy(symptomAnalysisList = updated))
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove symptom", tint = subtextColor, modifier = Modifier.size(16.dp))
                            }
                        }

                        ClinicalTextField(
                            label = "Symptom description",
                            value = item.symptomText,
                            onValueChange = { newVal ->
                                val updated = formData.symptomAnalysisList.toMutableList()
                                updated[index] = item.copy(symptomText = newVal)
                                onUpdateForm(formData.copy(symptomAnalysisList = updated))
                            },
                            placeholder = "e.g. Extreme thirst for large quantities of ice cold water",
                            testTag = "input_analysis_text_$index",
                            isDark = isDark
                        )

                        // 2x2 Symptom Classification Chips (Mental/Physical General/Particular)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Symptom classification",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentTerracotta,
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
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isTypeSelected) cardBg else pillBg)
                                                .border(
                                                    width = if (isTypeSelected) 1.2.dp else 0.8.dp,
                                                    color = if (isTypeSelected) accentTerracotta else borderColor,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    val updated = formData.symptomAnalysisList.toMutableList()
                                                    updated[index] = item.copy(type = tp)
                                                    onUpdateForm(formData.copy(symptomAnalysisList = updated))
                                                }
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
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

                        HorizontalDivider(thickness = 0.8.dp, color = if (isDark) EditorialDividerDark else EditorialDividerLight)

                        // Frequency Toggle (Common / Uncommon) — Zero Eval badge here!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Frequency",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = subtextColor
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pillBg)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("Common", "Uncommon").forEach { freq ->
                                    val isSelected = item.frequency.equals(freq, ignoreCase = true)
                                    val activeBg = if (freq == "Common") accentSage else accentTerracotta
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) activeBg else Color.Transparent)
                                            .clickable {
                                                val updated = formData.symptomAnalysisList.toMutableList()
                                                updated[index] = item.copy(frequency = freq)
                                                onUpdateForm(formData.copy(symptomAnalysisList = updated))
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = freq,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else subtextColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                val updated = formData.symptomAnalysisList.toMutableList()
                updated.add(SymptomAnalysisItem(type = "Physical General", frequency = "Common"))
                onUpdateForm(formData.copy(symptomAnalysisList = updated))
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
            Text("Add Symptom to Analysis", fontWeight = FontWeight.SemiBold)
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
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val count3 = formData.symptomEvaluationList.count { it.grade == "+++" }
    val count2 = formData.symptomEvaluationList.count { it.grade == "++" }
    val count1 = formData.symptomEvaluationList.count { it.grade == "+" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Intensity Summary Strip (+++ | ++ | +)
        GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EvalMetricCell(count = count3, label = "+++ High", valueColor = accentTerracotta, subtextColor = subtextColor, modifier = Modifier.weight(1f))
                Box(modifier = Modifier.width(0.8.dp).height(24.dp).background(dividerColor))
                EvalMetricCell(count = count2, label = "++ Marked", valueColor = Color(0xFFD97724), subtextColor = subtextColor, modifier = Modifier.weight(1f))
                Box(modifier = Modifier.width(0.8.dp).height(24.dp).background(dividerColor))
                EvalMetricCell(count = count1, label = "+ Common", valueColor = accentSage, subtextColor = subtextColor, modifier = Modifier.weight(1f))
            }
        }

        GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Evaluation of symptoms (Kent's hierarchy)",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = accentTerracotta
                )
                Text(
                    text = "Grades (+ / ++ / +++) assigned here flow directly into Totality and weighted Kent Repertorization.",
                    fontSize = 12.sp,
                    color = subtextColor
                )

                if (formData.symptomAnalysisList.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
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
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentTerracotta)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (formData.symptomEvaluationList.isEmpty()) {
                                "Auto-populate from Analysis (${formData.symptomAnalysisList.size})"
                            } else {
                                "Sync Updated Symptoms from Analysis (${formData.symptomAnalysisList.size})"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTerracotta
                        )
                    }
                }

                if (formData.symptomEvaluationList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No symptoms evaluated yet.", fontSize = 12.sp, color = subtextColor)
                    }
                } else {
                    formData.symptomEvaluationList.forEachIndexed { index, item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.8.dp, borderColor, RoundedCornerShape(12.dp)),
                            color = pillBg
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isDark) DarkGlassSurface else LightGlassSurface)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(item.type, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = subtextColor)
                                        }
                                        val isUncommon = item.frequency.equals("Uncommon", ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isUncommon) accentTerracotta.copy(alpha = 0.14f) else (if (isDark) DarkGlassSurface else LightGlassSurface))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = item.frequency,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isUncommon) accentTerracotta else subtextColor
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            val updated = formData.symptomEvaluationList.toMutableList()
                                            updated.removeAt(index)
                                            onUpdateForm(formData.copy(symptomEvaluationList = updated))
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete item", tint = subtextColor, modifier = Modifier.size(16.dp))
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ClinicalTextField(
                                        label = "Symptom text",
                                        value = item.symptomText,
                                        onValueChange = { newVal ->
                                            val updated = formData.symptomEvaluationList.toMutableList()
                                            updated[index] = item.copy(symptomText = newVal)
                                            onUpdateForm(formData.copy(symptomEvaluationList = updated))
                                        },
                                        placeholder = "Symptom",
                                        testTag = "input_eval_text_$index",
                                        isDark = isDark,
                                        modifier = Modifier.weight(1.7f)
                                    )

                                    Column(modifier = Modifier.weight(1.3f)) {
                                        Text(
                                            text = "Intensity",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentTerracotta,
                                            fontFamily = InterFontFamily
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            grades.forEach { g ->
                                                val isSelected = item.grade == g
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minWidth = 28.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSelected) accentTerracotta else (if (isDark) DarkGlassSurface else LightGlassSurface))
                                                        .border(0.8.dp, if (isSelected) accentTerracotta else borderColor, RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            val updated = formData.symptomEvaluationList.toMutableList()
                                                            updated[index] = item.copy(grade = g)
                                                            onUpdateForm(formData.copy(symptomEvaluationList = updated))
                                                        }
                                                        .padding(vertical = 8.dp),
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
                    }
                }

                Button(
                    onClick = {
                        val updated = formData.symptomEvaluationList.toMutableList()
                        updated.add(SymptomEvaluationItem(grade = "+", type = "Physical General", frequency = "Common"))
                        onUpdateForm(formData.copy(symptomEvaluationList = updated))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_add_eval_symptom")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Symptom to Evaluation")
                }
            }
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
