package com.example.ui.screens.caseflow

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClinicalFormData
import com.example.data.LsmcRow
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary

@Composable
fun AcuteLsmcStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val mutedColor = if (isDark) androidx.compose.ui.graphics.Color(0xFF98989D) else androidx.compose.ui.graphics.Color(0xFF78716C)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            IosSectionHeader(title = "O.D.P. Summary", isDark = isDark)
            IosGroupedBox(isDark = isDark) {
                IosGroupedTextCell(
                    label = "Onset, Duration & Progression",
                    value = formData.acuteOdp,
                    onValueChange = { onUpdateForm(formData.copy(acuteOdp = it)) },
                    placeholder = "Sudden violent onset after cold dry wind; rapid course...",
                    isDark = isDark,
                    testTag = "input_acute_odp",
                    minLines = 3,
                    imeAction = ImeAction.Done
                )
            }
        }

        formData.lsmcRows.forEachIndexed { index, row ->
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "COMPLAINT #${index + 1} · L.S.M.C.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.45.sp,
                        color = mutedColor
                    )
                    if (formData.lsmcRows.size > 1) {
                        Text(
                            text = "Remove",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier
                                .clickable {
                                    val updated = formData.lsmcRows.toMutableList()
                                    updated.removeAt(index)
                                    onUpdateForm(formData.copy(lsmcRows = updated))
                                }
                                .testTag("btn_delete_lsmc_$index")
                        )
                    }
                }
                IosGroupedBox(isDark = isDark) {
                    IosGroupedTwoColRow(
                        isDark = isDark,
                        leftContent = {
                            IosGroupedTextCell(
                                label = "Location",
                                value = row.location,
                                onValueChange = { newVal ->
                                    val updated = formData.lsmcRows.toMutableList()
                                    updated[index] = row.copy(location = newVal)
                                    onUpdateForm(formData.copy(lsmcRows = updated))
                                },
                                placeholder = "Anatomical site",
                                isDark = isDark,
                                testTag = "input_lsmc_loc_$index"
                            )
                        },
                        rightContent = {
                            IosGroupedTextCell(
                                label = "Sensation",
                                value = row.sensation,
                                onValueChange = { newVal ->
                                    val updated = formData.lsmcRows.toMutableList()
                                    updated[index] = row.copy(sensation = newVal)
                                    onUpdateForm(formData.copy(lsmcRows = updated))
                                },
                                placeholder = "Burning / Throbbing",
                                isDark = isDark,
                                testTag = "input_lsmc_sens_$index"
                            )
                        }
                    )
                    IosHairlineDivider(isDark = isDark)
                    IosGroupedTextCell(
                        label = "Modalities (< Aggravation / > Amelioration)",
                        value = row.modality,
                        onValueChange = { newVal ->
                            val updated = formData.lsmcRows.toMutableList()
                            updated[index] = row.copy(modality = newVal)
                            onUpdateForm(formData.copy(lsmcRows = updated))
                        },
                        placeholder = "< Cold drinks, > Warm sips",
                        isDark = isDark,
                        testTag = "input_lsmc_mod_$index"
                    )
                    IosHairlineDivider(isDark = isDark)
                    IosGroupedTextCell(
                        label = "Concomitants",
                        value = row.concomitant,
                        onValueChange = { newVal ->
                            val updated = formData.lsmcRows.toMutableList()
                            updated[index] = row.copy(concomitant = newVal)
                            onUpdateForm(formData.copy(lsmcRows = updated))
                        },
                        placeholder = "Cold sweat, anxious restlessness",
                        isDark = isDark,
                        testTag = "input_lsmc_concom_$index",
                        imeAction = ImeAction.Done
                    )
                    if (index == formData.lsmcRows.lastIndex) {
                        IosHairlineDivider(isDark = isDark)
                        IosActionFooterRow(
                            label = "Add Complaint Row",
                            isDark = isDark,
                            accentColor = accent,
                            testTag = "btn_add_lsmc_row",
                            onClick = {
                                val updated = formData.lsmcRows.toMutableList()
                                updated.add(LsmcRow())
                                onUpdateForm(formData.copy(lsmcRows = updated))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TableInputCell(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isDark: Boolean,
    testTag: String
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    var isFocused by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { if (!isFocused) Text(placeholder, fontSize = 11.5.sp, maxLines = 1) },
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TerracottaPrimary,
            unfocusedBorderColor = borderColor,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedContainerColor = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant,
            unfocusedContainerColor = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
        ),
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .testTag(testTag)
    )
}
