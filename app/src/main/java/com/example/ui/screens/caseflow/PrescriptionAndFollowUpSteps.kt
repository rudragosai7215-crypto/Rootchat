package com.example.ui.screens.caseflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.screens.materiamedica.MateriaMedicaHighlightUtils
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiRubricSuggester
import com.example.data.AiSourceMode
import com.example.data.CandidateRubricSuggestion
import com.example.data.CaseEntity
import com.example.data.ClinicProfileStore
import com.example.data.ClinicalFormData
import com.example.data.FollowUpQueueHelper
import com.example.data.FollowUpVisitItem
import com.example.data.KentHierarchyHelper
import com.example.data.KentObservationsCatalog
import com.example.data.MateriaMedicaRepository
import com.example.data.PdfExporter
import com.example.data.RemedyRelationshipRepository
import com.example.data.RemedyRelationshipSet
import com.example.data.RepertorizationScore
import com.example.data.RepertoryRepository
import com.example.data.RubricEntity
import com.example.data.SelectedRubric
import com.example.data.SymptomRubricGroup
import com.example.data.WhatsAppShareHelper
import com.example.ui.components.PatientRxShareDialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.ui.screens.materiamedica.MateriaMedicaViewerDialog
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBgBase
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightBgBase
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TABULAR_NUMS
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


// -------------------------------------------------------------------------------------------------
// Prescription Step
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrescriptionStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    repertorizationResults: List<RepertorizationScore>,
    isDark: Boolean,
    isAcute: Boolean,
    materiaMedicaRepository: MateriaMedicaRepository? = null,
    caseEntity: CaseEntity? = null
) {
    val context = LocalContext.current
    var showPatientRxDialog by remember { mutableStateOf(false) }
    val top3 = remember(repertorizationResults) { repertorizationResults.take(3) }
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val potencies = listOf("30C", "200C", "1M", "10M", "LM 1", "6X", "Q")

    val focusRemedyAbbr = remember(formData.prescribedRemedy, top3) {
        formData.prescribedRemedy.ifBlank { top3.firstOrNull()?.abbreviation.orEmpty() }
    }
    var relSet by remember { mutableStateOf<RemedyRelationshipSet?>(null) }
    var viewingRelationshipRemedy by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(focusRemedyAbbr) {
        relSet = if (focusRemedyAbbr.isNotBlank()) {
            RemedyRelationshipRepository.getRelationshipsForRemedy(focusRemedyAbbr, materiaMedicaRepository)
        } else null
    }

    // Check Inimical conflict against previous follow-up visits or other top candidates
    val inimicalWarning = remember(formData.prescribedRemedy, formData.followUpVisits) {
        val current = formData.prescribedRemedy
        if (current.isBlank()) {
            null
        } else {
            val prevRemedies = formData.followUpVisits.map { it.remedy }.filter { it.isNotBlank() }
            prevRemedies.firstNotNullOfOrNull { prev ->
                val (hasConflict, msg) = RemedyRelationshipRepository.checkInimicalConflict(current, prev)
                if (hasConflict) msg else null
            }
        }
    }

    if (viewingRelationshipRemedy != null && materiaMedicaRepository != null) {
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingRelationshipRemedy!!,
            materiaMedicaRepository = materiaMedicaRepository,
            onDismiss = { viewingRelationshipRemedy = null },
            isDark = isDark
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (inimicalWarning != null) {
            val warnColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, warnColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                color = warnColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = warnColor, modifier = Modifier.size(18.dp))
                    Text(
                        text = inimicalWarning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = warnColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        IosSectionHeader(
            title = if (isAcute) "Acute Similimum Prescription" else "Constitutional Similimum Prescription",
            isDark = isDark
        )
        IosGroupedBox(isDark = isDark) {
            // Top-3 quick-select chips
            if (top3.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Top repertorized candidates (tap to select)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = subtextColor,
                        fontFamily = InterFontFamily
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        top3.forEachIndexed { idx, rem ->
                            val isSelected = formData.prescribedRemedy.equals(rem.abbreviation, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.8.dp, if (isSelected) accentTerracotta else borderColor, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onUpdateForm(
                                            formData.copy(
                                                prescribedRemedy = rem.abbreviation.uppercase(),
                                                prescribedRemedyFullName = rem.fullName
                                            )
                                        )
                                    }
                                    .testTag("chip_top_${idx + 1}_remedy"),
                                color = if (isSelected) accentTerracotta.copy(alpha = 0.16f) else pillBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1} ${rem.abbreviation.uppercase()}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (isSelected) accentTerracotta else textColor
                                    )
                                    Text(
                                        text = "(${rem.score} pts)",
                                        fontSize = 11.5.sp,
                                        color = subtextColor
                                    )
                                }
                            }
                        }
                    }
                }
                IosHairlineDivider(isDark)
            }

            IosGroupedTextCell(
                label = "PRESCRIBED REMEDY (ABBREVIATION)",
                value = formData.prescribedRemedy,
                onValueChange = { onUpdateForm(formData.copy(prescribedRemedy = it)) },
                placeholder = "e.g. Acon, Bell, Ars, Puls, Nux-v",
                isRequired = true,
                testTag = "input_prescribed_remedy",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "REMEDY FULL SCIENTIFIC NAME",
                value = formData.prescribedRemedyFullName,
                onValueChange = { onUpdateForm(formData.copy(prescribedRemedyFullName = it)) },
                placeholder = "e.g. Aconitum Napellus",
                testTag = "input_prescribed_remedy_fullname",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedChipsCell(
                label = "POTENCY QUICK SELECT",
                options = potencies,
                selectedValue = formData.potency,
                onSelect = { onUpdateForm(formData.copy(potency = it)) },
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "POTENCY",
                        value = formData.potency,
                        onValueChange = { onUpdateForm(formData.copy(potency = it)) },
                        placeholder = "e.g. 200C / 1M / LM 1",
                        testTag = "input_potency",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "DOSE",
                        value = formData.dose,
                        onValueChange = { onUpdateForm(formData.copy(dose = it)) },
                        placeholder = "e.g. 4 pills / 2 drops",
                        testTag = "input_dose",
                        isDark = isDark
                    )
                }
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "REPETITION",
                value = formData.repetition,
                onValueChange = { onUpdateForm(formData.copy(repetition = it)) },
                placeholder = "e.g. Stat single dose / Every 4 hours / Weekly once",
                testTag = "input_repetition",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "CLINICAL INSTRUCTIONS & DIETARY REGIMEN",
                value = formData.instructions,
                onValueChange = { onUpdateForm(formData.copy(instructions = it)) },
                placeholder = "Avoid strong coffee, camphor, raw onion; clean mouth before dose; report any aggravation.",
                minLines = 3,
                testTag = "input_instructions",
                isDark = isDark,
                imeAction = ImeAction.Done
            )
        }

        // Clinical Remedy Relationships Card (Complementary, Follows Well, Antidotes, Inimical)
        val activeRels = relSet
        if (activeRels != null && !activeRels.isEmpty) {
            IosSectionHeader(
                title = "Remedy Relationships (${activeRels.remedyAbbreviation})",
                trailingText = if (materiaMedicaRepository != null) "Tap to read MM" else null,
                isDark = isDark
            )
            IosGroupedBox(isDark = isDark) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val durInfo = activeRels.durationInfo
                    if (durInfo != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, accentSage.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                            color = accentSage.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = "Duration of Action (Gibson-Miller): ${durInfo.durationLabel} · ${durInfo.actionCategory}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    val onChipClick: (String) -> Unit = { abbr ->
                        if (materiaMedicaRepository != null) {
                            viewingRelationshipRemedy = abbr
                        } else {
                            onUpdateForm(formData.copy(prescribedRemedy = abbr, prescribedRemedyFullName = ""))
                        }
                    }

                    if (activeRels.complementary.isNotEmpty()) {
                        PrescriptionRelRow("Complementary (Acute → Chronic)", activeRels.complementary, accentSage, onChipClick)
                    }
                    if (activeRels.followsWell.isNotEmpty()) {
                        PrescriptionRelRow("Follows well", activeRels.followsWell, accentTerracotta, onChipClick)
                    }
                    if (activeRels.antidotes.isNotEmpty()) {
                        PrescriptionRelRow("Antidotes", activeRels.antidotes, if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00), onChipClick)
                    }
                    if (activeRels.inimical.isNotEmpty()) {
                        PrescriptionRelRow("Inimical (Do not follow)", activeRels.inimical, if (isDark) Color(0xFFF07171) else Color(0xFFC62828), onChipClick)
                    }
                }
            }
        }

        // Quick Patient Rx Share Card
        val previewCase = remember(caseEntity, formData) {
            formData.toCaseEntity(caseEntity ?: CaseEntity(caseType = if (isAcute) "ACUTE" else "CHRONIC"))
        }
        if (showPatientRxDialog) {
            PatientRxShareDialog(
                caseEntity = previewCase,
                formData = formData,
                isDark = isDark,
                isPostCompletion = false,
                onPhoneUpdated = { p -> onUpdateForm(formData.copy(phone = p)) },
                onDismiss = { showPatientRxDialog = false }
            )
        }
        IosSectionHeader(title = "Patient Prescription & WhatsApp", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            val waGreen = if (isDark) Color(0xFF34D399) else Color(0xFF1F8A4C)
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (formData.phone.isNotBlank()) "Direct share ready for ${formData.phone}" else "Share 1-page prescription slip or direct WhatsApp message",
                    fontSize = 12.sp,
                    color = subtextColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val clinicDetails = ClinicProfileStore.load(context, previewCase.workspaceId)
                            val msg = WhatsAppShareHelper.buildPatientRxWhatsAppText(
                                caseEntity = previewCase,
                                form = formData,
                                clinicDetails = clinicDetails,
                                clinicianName = previewCase.clinicianName
                            )
                            WhatsAppShareHelper.openWhatsAppChat(context, formData.phone, msg)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = waGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("btn_rx_whatsapp_step")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp Rx", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showPatientRxDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("btn_rx_slip_options")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = accentTerracotta, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("1-Page Rx PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrescriptionRelRow(
    title: String,
    items: List<String>,
    tint: Color,
    onTap: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text = title, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = tint)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { abbr ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.8.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .clickable { onTap(abbr) },
                    color = tint.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = abbr.uppercase(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tint,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Management Step (Advices)
// -------------------------------------------------------------------------------------------------
@Composable
fun ManagementStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(title = "Management & Advices", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "MANAGEMENT & ADVICES",
                value = formData.managementAdvices,
                onValueChange = { onUpdateForm(formData.copy(managementAdvices = it)) },
                placeholder = "Diet, rest & regimen advice...",
                minLines = 7,
                isRequired = true,
                testTag = "input_management_advices",
                isDark = isDark
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Follow Up Step (Kent's 12 Observations + Second Prescription Guide + Visit Timeline)
// -------------------------------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FollowUpStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var draftVisitDate by remember { mutableStateOf(fmt.format(Date())) }
    var draftVisitSymptoms by remember { mutableStateOf("") }
    var draftObservationId by remember { mutableIntStateOf(0) }
    var draftAction by remember { mutableStateOf("") }
    var draftRemedy by remember { mutableStateOf("") }
    var draftPotency by remember { mutableStateOf("") }
    var showKentPicker by remember { mutableStateOf(false) }

    val previousRemedy = remember(formData.followUpVisits, formData.prescribedRemedy) {
        formData.followUpVisits.lastOrNull { it.remedy.isNotBlank() }?.remedy
            ?: formData.prescribedRemedy
    }
    val previousVisitDate = remember(formData.followUpVisits) {
        formData.followUpVisits.lastOrNull { it.date.isNotBlank() }?.date
    }
    val repetitionTimingCaution = remember(previousRemedy, previousVisitDate, draftRemedy) {
        val target = draftRemedy.ifBlank { previousRemedy }
        if (target.isNotBlank() && target.equals(previousRemedy, ignoreCase = true)) {
            RemedyRelationshipRepository.checkRepetitionTimingCaution(previousRemedy, previousVisitDate)
        } else null
    }
    val draftInimicalAlert = remember(draftRemedy, previousRemedy) {
        if (draftRemedy.isNotBlank() && previousRemedy.isNotBlank()) {
            RemedyRelationshipRepository.checkInimicalConflict(previousRemedy, draftRemedy).second
        } else null
    }
    val selectedObs = remember(draftObservationId) {
        KentObservationsCatalog.getById(draftObservationId)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IosSectionHeader(title = "Next Follow-Up Appointment", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Schedule for Home Follow-up Queue",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtextColor
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("+3 days" to 3, "+5 days" to 5, "+7 days" to 7, "+15 days" to 15, "+1 month" to 30).forEach { (lbl, days) ->
                        val target = FollowUpQueueHelper.addDaysFormatted(days)
                        val active = formData.followUpDate == target
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, if (active) accentTerracotta else borderColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    onUpdateForm(formData.copy(followUpDate = target, followUpCompleted = false))
                                },
                            color = if (active) accentTerracotta.copy(alpha = 0.14f) else pillBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) accentTerracotta else textColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            IosHairlineDivider(isDark)
            IosGroupedTextCell(
                label = "NEXT FOLLOW-UP DATE (DD/MM/YYYY)",
                value = formData.followUpDate,
                onValueChange = { onUpdateForm(formData.copy(followUpDate = it, followUpCompleted = false)) },
                placeholder = "e.g. 21/12/2026",
                testTag = "input_next_follow_up_date",
                isDark = isDark,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val cal = Calendar.getInstance()
                            android.app.DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val formatted = String.format(Locale.getDefault(), "%02d/%02d/%04d", d, m + 1, y)
                                    onUpdateForm(formData.copy(followUpDate = formatted, followUpCompleted = false))
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Pick next follow-up date",
                            tint = accentTerracotta,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            )
        }

        IosSectionHeader(title = "Follow-Up Status", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedToggleRow(
                title = "Follow-up visit (if applicable)",
                subtitle = if (formData.followUpApplicable) "Active / Recorded" else "Disabled / Not recorded yet",
                checked = formData.followUpApplicable,
                onCheckedChange = { onUpdateForm(formData.copy(followUpApplicable = it)) },
                isDark = isDark,
                switchTestTag = "switch_follow_up_applicable"
            )
        }

        AnimatedVisibility(visible = formData.followUpApplicable) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Add Follow-Up Visit + Kent's 12 Observations Card
        IosSectionHeader(
            title = "Follow-Up Visit & Kent's 12 Observations",
            trailingText = "${formData.followUpVisits.size} visit(s)",
            isDark = isDark
        )
        IosGroupedBox(isDark = isDark) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Quick visit date",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subtextColor,
                    fontFamily = InterFontFamily
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Today" to 0, "+7 days" to 7, "+14 days" to 14, "+1 month" to 30).forEach { (lbl, days) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
                                    draftVisitDate = fmt.format(cal.time)
                                },
                            color = pillBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "VISIT DATE",
                value = draftVisitDate,
                onValueChange = { draftVisitDate = it },
                placeholder = "e.g. 12 Dec 2026",
                testTag = "input_followup_visit_date",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "SYMPTOM REACTION SINCE LAST PRESCRIPTION",
                value = draftVisitSymptoms,
                onValueChange = { draftVisitSymptoms = it },
                placeholder = "e.g. Joint pain worsened briefly on day 1, now 70% better and sleeping deeply.",
                minLines = 2,
                testTag = "input_followup_visit_symptoms",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // Kent's 12 Observations Picker Toggle
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.8.dp, if (draftObservationId > 0) accentSage else borderColor, RoundedCornerShape(10.dp))
                        .clickable { showKentPicker = !showKentPicker },
                    color = if (draftObservationId > 0) accentSage.copy(alpha = 0.1f) else pillBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedObs != null) {
                                    "Kent #${selectedObs.id}: ${selectedObs.title}"
                                } else {
                                    "Select Kent's observation (1–12)"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedObs != null) accentSage else textColor
                            )
                            Text(
                                text = selectedObs?.let { "Action: ${it.secondPrescriptionAction}" }
                                    ?: "Evaluates post-remedy reaction",
                                fontSize = 11.5.sp,
                                color = subtextColor
                            )
                        }
                        Icon(
                            imageVector = if (showKentPicker) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = subtextColor
                        )
                    }
                }

                if (repetitionTimingCaution != null) {
                    val amberColor = if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(0.8.dp, amberColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                        color = amberColor.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = "Duration Caution: $repetitionTimingCaution",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = amberColor,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showKentPicker) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KentObservationsCatalog.observations.forEach { obs ->
                            val isChosen = draftObservationId == obs.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, if (isChosen) accentSage else borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        draftObservationId = obs.id
                                        draftAction = obs.secondPrescriptionAction
                                        showKentPicker = false
                                    },
                                color = if (isChosen) accentSage.copy(alpha = 0.14f) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "${obs.id}. ${obs.title}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isChosen) accentSage else textColor
                                    )
                                    Text(
                                        text = obs.secondPrescriptionAction,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = accentTerracotta
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedObs != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, accentSage.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        color = accentSage.copy(alpha = 0.08f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Prognosis: ${selectedObs.prognosis} · ${selectedObs.secondPrescriptionAction}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentSage
                            )
                            Text(
                                text = selectedObs.clinicalGuidance,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = textColor
                            )
                        }
                    }
                }
            }
            IosHairlineDivider(isDark)

            IosGroupedTwoColRow(
                isDark = isDark,
                leftContent = {
                    IosGroupedTextCell(
                        label = "SECOND RX / ACTION",
                        value = draftAction,
                        onValueChange = { draftAction = it },
                        placeholder = "Sac Lac / Repeat / Remedy",
                        testTag = "input_followup_visit_action",
                        isDark = isDark
                    )
                },
                rightContent = {
                    IosGroupedTextCell(
                        label = "REMEDY (IF CHANGED)",
                        value = draftRemedy,
                        onValueChange = { draftRemedy = it },
                        placeholder = "e.g. Calc / Sac Lac",
                        testTag = "input_followup_visit_remedy",
                        isDark = isDark,
                        imeAction = ImeAction.Done
                    )
                }
            )

            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (draftInimicalAlert != null) {
                    val warnColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(0.8.dp, warnColor, RoundedCornerShape(8.dp)),
                        color = warnColor.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = warnColor, modifier = Modifier.size(16.dp))
                            Text(text = draftInimicalAlert, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = warnColor)
                        }
                    }
                }

                Button(
                    onClick = {
                        val newVisit = FollowUpVisitItem(
                            date = draftVisitDate.trim().ifBlank { fmt.format(Date()) },
                            symptoms = draftVisitSymptoms.trim(),
                            kentObservationId = draftObservationId,
                            improvementStatus = selectedObs?.prognosis.orEmpty(),
                            secondPrescriptionAction = draftAction.trim(),
                            remedy = draftRemedy.trim().uppercase(),
                            potency = draftPotency.trim()
                        )
                        val updatedVisits = formData.followUpVisits + newVisit
                        onUpdateForm(
                            formData.copy(
                                followUpVisits = updatedVisits,
                                followUpDate = newVisit.date,
                                followUpCurrentSymptoms = newVisit.symptoms.ifBlank { formData.followUpCurrentSymptoms },
                                followUpImprovementStatus = selectedObs?.let { "Kent #${it.id}: ${it.title} (${it.prognosis})" }
                                    ?: formData.followUpImprovementStatus,
                                followUpNextPrescription = buildString {
                                    if (newVisit.secondPrescriptionAction.isNotBlank()) append(newVisit.secondPrescriptionAction)
                                    if (newVisit.remedy.isNotBlank()) {
                                        if (isNotEmpty()) append(" — ")
                                        append(newVisit.remedy)
                                    }
                                }.ifBlank { formData.followUpNextPrescription }
                            )
                        )
                        draftVisitSymptoms = ""
                        draftObservationId = 0
                        draftAction = ""
                        draftRemedy = ""
                        draftPotency = ""
                    },
                    enabled = draftVisitSymptoms.isNotBlank() || draftObservationId > 0 || draftAction.isNotBlank() || draftRemedy.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = accentTerracotta),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("btn_add_followup_visit")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Visit to Timeline", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }

        // 2. Chronological Visit Timeline
        if (formData.followUpVisits.isNotEmpty()) {
            IosSectionHeader(
                title = "Follow-Up Visit Timeline",
                trailingText = "${formData.followUpVisits.size} recorded",
                trailingColor = accentSage,
                isDark = isDark
            )
            IosGroupedBox(isDark = isDark) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    formData.followUpVisits.forEachIndexed { idx, visit ->
                        val obs = KentObservationsCatalog.getById(visit.kentObservationId)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.8.dp, borderColor, RoundedCornerShape(10.dp)),
                            color = pillBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Visit #${idx + 1} · ${visit.date.ifBlank { "Scheduled" }}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val remaining = formData.followUpVisits.filterNot { it.id == visit.id }
                                            onUpdateForm(formData.copy(followUpVisits = remaining))
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove visit", tint = subtextColor, modifier = Modifier.size(15.dp))
                                    }
                                }
                                if (obs != null) {
                                    Text(
                                        text = "Kent #${obs.id}: ${obs.title} (${obs.prognosis})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = accentSage
                                    )
                                }
                                if (visit.symptoms.isNotBlank()) {
                                    Text(text = visit.symptoms, fontSize = 12.sp, color = textColor)
                                }
                                if (visit.secondPrescriptionAction.isNotBlank() || visit.remedy.isNotBlank()) {
                                    Text(
                                        text = "Plan: ${visit.secondPrescriptionAction} ${visit.remedy}".trim(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentTerracotta
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Summary Notes Card (Preserves compatibility with direct proforma notes)
        IosSectionHeader(title = "Overall Follow-Up Summary", isDark = isDark)
        IosGroupedBox(isDark = isDark) {
            IosGroupedTextCell(
                label = "SCHEDULED FOLLOW-UP DATE",
                value = formData.followUpDate,
                onValueChange = { onUpdateForm(formData.copy(followUpDate = it, followUpCompleted = false)) },
                placeholder = "e.g. 21/12/2026",
                testTag = "input_follow_up_date",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "CURRENT SYMPTOMS AT FOLLOW-UP",
                value = formData.followUpCurrentSymptoms,
                onValueChange = { onUpdateForm(formData.copy(followUpCurrentSymptoms = it)) },
                placeholder = "Record status of presenting symptoms, new complaints, or sensations...",
                minLines = 3,
                testTag = "input_follow_up_symptoms",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "IMPROVEMENT STATUS (HERING'S LAW)",
                value = formData.followUpImprovementStatus,
                onValueChange = { onUpdateForm(formData.copy(followUpImprovementStatus = it)) },
                placeholder = "General well-being, energy, sleep, direction of cure (above downward, within outward).",
                minLines = 2,
                testTag = "input_follow_up_status",
                isDark = isDark
            )
            IosHairlineDivider(isDark)

            IosGroupedTextCell(
                label = "NEXT PRESCRIPTION (PLACEBO / REPEAT / COMPLEMENTARY)",
                value = formData.followUpNextPrescription,
                onValueChange = { onUpdateForm(formData.copy(followUpNextPrescription = it)) },
                placeholder = "Sac Lac / Wait & watch / Repeat...",
                minLines = 2,
                testTag = "input_follow_up_next_rx",
                isDark = isDark
            )
        }
            }
        }
    }
}
