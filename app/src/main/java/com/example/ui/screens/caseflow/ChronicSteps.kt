package com.example.ui.screens.caseflow

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClinicalFormData
import com.example.data.FamilyHistoryRow
import com.example.data.PastHistoryRow
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary

@Composable
fun ChronicChiefComplaintStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column {
        IosSectionHeader(title = "Chief Complaints", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "Patient's Own Words",
                value = formData.chronicChiefComplaint,
                onValueChange = { onUpdateForm(formData.copy(chronicChiefComplaint = it)) },
                placeholder = "Describe primary complaints in the patient's own words...",
                isDark = isDark,
                testTag = "input_chronic_chief_complaint",
                minLines = 6,
                isRequired = true,
                imeAction = ImeAction.Done
            )
        }
    }
}

@Composable
fun ChronicOdpStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column {
        IosSectionHeader(title = "Onset · Duration · Progress", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "Onset",
                value = formData.onset,
                onValueChange = { onUpdateForm(formData.copy(onset = it)) },
                placeholder = "Gradual, insidious, or sudden after specific trigger",
                isDark = isDark,
                testTag = "input_odp_onset",
                minLines = 2,
                imeAction = ImeAction.Next
            )
            IosHairlineDivider(isDark = isDark)
            IosGroupedTextCell(
                label = "Duration",
                value = formData.duration,
                onValueChange = { onUpdateForm(formData.copy(duration = it)) },
                placeholder = "e.g. 6 months, 3 years, recurring every winter",
                isDark = isDark,
                testTag = "input_odp_duration",
                imeAction = ImeAction.Next
            )
            IosHairlineDivider(isDark = isDark)
            IosGroupedTextCell(
                label = "Progress",
                value = formData.progress,
                onValueChange = { onUpdateForm(formData.copy(progress = it)) },
                placeholder = "Stable, progressively worsening, or seasonal",
                isDark = isDark,
                testTag = "input_odp_progress",
                minLines = 3,
                imeAction = ImeAction.Done
            )
        }
    }
}

@Composable
fun ChronicHpcStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column {
        IosSectionHeader(title = "History of Presenting Complaint", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "Chronological Narrative",
                value = formData.hpcNarrative,
                onValueChange = { onUpdateForm(formData.copy(hpcNarrative = it)) },
                placeholder = "Origin, episodes, exacerbations, prior treatments & course...",
                isDark = isDark,
                testTag = "input_chronic_hpc",
                minLines = 8,
                isRequired = true,
                imeAction = ImeAction.Done
            )
        }
    }
}

@Composable
fun PastHistoryTableStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val accent = if (isDark) SageGreenLight else SageGreenPrimary
    val mutedColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        formData.pastHistoryRows.forEachIndexed { index, row ->
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PAST ILLNESS / SURGERY #${index + 1}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.45.sp,
                        color = mutedColor
                    )
                    if (formData.pastHistoryRows.size > 1) {
                        Text(
                            text = "Remove",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier.clickable {
                                val updated = formData.pastHistoryRows.toMutableList()
                                updated.removeAt(index)
                                onUpdateForm(formData.copy(pastHistoryRows = updated))
                            }
                        )
                    }
                }
                IosGroupedBox(isDark = isDark) {
                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "Disease / Illness",
                                value = row.disease,
                                onValueChange = { newVal ->
                                    val updated = formData.pastHistoryRows.toMutableList()
                                    updated[index] = row.copy(disease = newVal)
                                    onUpdateForm(formData.copy(pastHistoryRows = updated))
                                },
                                placeholder = "Typhoid, Eczema...",
                                isDark = isDark,
                                testTag = "input_past_disease_$index"
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "Duration / Age",
                                value = row.duration,
                                onValueChange = { newVal ->
                                    val updated = formData.pastHistoryRows.toMutableList()
                                    updated[index] = row.copy(duration = newVal)
                                    onUpdateForm(formData.copy(pastHistoryRows = updated))
                                },
                                placeholder = "At age 12 / 3 wks",
                                isDark = isDark,
                                testTag = "input_past_duration_$index"
                            )
                        }
                    )
                    IosHairlineDivider(isDark = isDark)
                    IosGroupedTextCell(
                        label = "Treatment Taken",
                        value = row.treatment,
                        onValueChange = { newVal ->
                            val updated = formData.pastHistoryRows.toMutableList()
                            updated[index] = row.copy(treatment = newVal)
                            onUpdateForm(formData.copy(pastHistoryRows = updated))
                        },
                        placeholder = "Steroid cream, Antibiotics, Surgery...",
                        isDark = isDark,
                        testTag = "input_past_treatment_$index",
                        imeAction = ImeAction.Done
                    )
                    if (index == formData.pastHistoryRows.lastIndex) {
                        IosHairlineDivider(isDark = isDark)
                        IosActionFooterRow(
                            label = "Add Past History Row",
                            isDark = isDark,
                            accentColor = accent,
                            onClick = {
                                val updated = formData.pastHistoryRows.toMutableList()
                                updated.add(PastHistoryRow(no = "${updated.size + 1}"))
                                onUpdateForm(formData.copy(pastHistoryRows = updated))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FamilyHistoryTableStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val accent = if (isDark) SageGreenLight else SageGreenPrimary
    val mutedColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        formData.familyHistoryRows.forEachIndexed { index, row ->
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FAMILY MEMBER #${index + 1}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.45.sp,
                        color = mutedColor
                    )
                    if (formData.familyHistoryRows.size > 1) {
                        Text(
                            text = "Remove",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier.clickable {
                                val updated = formData.familyHistoryRows.toMutableList()
                                updated.removeAt(index)
                                onUpdateForm(formData.copy(familyHistoryRows = updated))
                            }
                        )
                    }
                }
                IosGroupedBox(isDark = isDark) {
                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "Relationship",
                                value = row.relationship,
                                onValueChange = { newVal ->
                                    val updated = formData.familyHistoryRows.toMutableList()
                                    updated[index] = row.copy(relationship = newVal)
                                    onUpdateForm(formData.copy(familyHistoryRows = updated))
                                },
                                placeholder = "Father / Mother",
                                isDark = isDark,
                                testTag = "input_family_rel_$index"
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "Status",
                                value = row.aliveDead,
                                onValueChange = { newVal ->
                                    val updated = formData.familyHistoryRows.toMutableList()
                                    updated[index] = row.copy(aliveDead = newVal)
                                    onUpdateForm(formData.copy(familyHistoryRows = updated))
                                },
                                placeholder = "Alive (68) / Deceased",
                                isDark = isDark,
                                testTag = "input_family_status_$index"
                            )
                        }
                    )
                    IosHairlineDivider(isDark = isDark)
                    IosGroupedTextCell(
                        label = "Health & Illness Details",
                        value = row.healthIllness,
                        onValueChange = { newVal ->
                            val updated = formData.familyHistoryRows.toMutableList()
                            updated[index] = row.copy(healthIllness = newVal)
                            onUpdateForm(formData.copy(familyHistoryRows = updated))
                        },
                        placeholder = "Type 2 DM, Hypertension, Asthma, TB, Cancer...",
                        isDark = isDark,
                        testTag = "input_family_illness_$index",
                        imeAction = ImeAction.Done
                    )
                    if (index == formData.familyHistoryRows.lastIndex) {
                        IosHairlineDivider(isDark = isDark)
                        IosActionFooterRow(
                            label = "Add Family History Row",
                            isDark = isDark,
                            accentColor = accent,
                            onClick = {
                                val updated = formData.familyHistoryRows.toMutableList()
                                updated.add(FamilyHistoryRow(no = "${updated.size + 1}"))
                                onUpdateForm(formData.copy(familyHistoryRows = updated))
                            }
                        )
                    }
                }
            }
        }
    }
}
