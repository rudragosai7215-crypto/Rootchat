package com.example.ui.screens.caseflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.outlined.MenuBook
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
import com.example.data.CompassAggDuration
import com.example.data.CompassHeringDirection
import com.example.data.CompassResponsePattern
import com.example.data.CompassSeverity
import com.example.data.FollowUpQueueHelper
import com.example.data.FollowUpVisitItem
import com.example.data.KentHierarchyHelper
import com.example.data.KentObservationsCatalog
import com.example.data.KentReactionCompass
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
    caseEntity: CaseEntity? = null,
    allCases: List<CaseEntity> = emptyList()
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

    val crossCaseLink = remember(caseEntity?.id, formData.phone, formData.name, allCases) {
        RemedyRelationshipRepository.findPreviousPatientRemedy(caseEntity?.id.orEmpty(), formData, allCases)
    }
    var crossCaseRelSet by remember { mutableStateOf<RemedyRelationshipSet?>(null) }

    LaunchedEffect(focusRemedyAbbr) {
        relSet = if (focusRemedyAbbr.isNotBlank()) {
            RemedyRelationshipRepository.getRelationshipsForRemedy(focusRemedyAbbr, materiaMedicaRepository)
        } else null
    }
    LaunchedEffect(crossCaseLink?.remedyAbbr) {
        val abbr = crossCaseLink?.remedyAbbr.orEmpty()
        crossCaseRelSet = if (abbr.isNotBlank()) {
            RemedyRelationshipRepository.getRelationshipsForRemedy(abbr, materiaMedicaRepository)
        } else null
    }

    // Check Inimical conflict against previous follow-up visits AND cross-case patient history using full DB + Gibson-Miller
    val inimicalWarning = remember(formData.prescribedRemedy, formData.followUpVisits, crossCaseLink, crossCaseRelSet, relSet) {
        val current = formData.prescribedRemedy
        if (current.isBlank()) {
            null
        } else {
            val crossHit = crossCaseLink?.let { link ->
                val (hasCross, crossMsg, bridge) = RemedyRelationshipRepository.checkInimicalWithPreloaded(
                    prevSet = crossCaseRelSet,
                    prevRemedyRaw = link.remedyAbbr,
                    nextRemedyRaw = current
                )
                if (hasCross) {
                    val bNote = bridge?.let { " Safe bridge: $it." }.orEmpty()
                    "Prev Case (${link.dateStr}: ${link.remedyAbbr}): ${crossMsg.orEmpty()}$bNote"
                } else null
            }
            crossHit ?: formData.followUpVisits
                .map { it.remedy }
                .filter { it.isNotBlank() }
                .firstNotNullOfOrNull { prev ->
                    val (hasConflict, msg, bridge) = RemedyRelationshipRepository.checkInimicalWithPreloaded(
                        prevSet = relSet,
                        prevRemedyRaw = current,
                        nextRemedyRaw = prev
                    )
                    if (hasConflict) {
                        msg + (bridge?.let { " Safe bridge: $it." }.orEmpty())
                    } else null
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
                                text = "Duration of Action: ${durInfo.durationLabel} · ${durInfo.actionCategory}",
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
// Follow Up Step (Reaction Compass + Remedy Sequence Chain + 2nd Rx Safety + Visit Timeline)
// -------------------------------------------------------------------------------------------------
private enum class FollowUpBannerTone { SAGE, AMBER, RED }
private data class FollowUpPriorityBanner(
    val tone: FollowUpBannerTone,
    val title: String,
    val detail: String
)

private data class SequenceChainNode(
    val headerLabel: String,
    val remedyLabel: String,
    val subLabel: String,
    val isCrossCaseLinked: Boolean = false,
    val isCurrentPlanned: Boolean = false,
    val isDanger: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FollowUpStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    isDark: Boolean,
    isAcute: Boolean = false,
    materiaMedicaRepository: MateriaMedicaRepository? = null,
    caseEntity: CaseEntity? = null,
    allCases: List<CaseEntity> = emptyList()
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val amberColor = if (isDark) Color(0xFFE0A854) else Color(0xFF9E6716)
    val redColor = if (isDark) Color(0xFFF07171) else Color(0xFFC62828)

    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var draftVisitDate by remember { mutableStateOf(fmt.format(Date())) }
    var draftVisitSymptoms by remember { mutableStateOf("") }
    var draftAction by remember { mutableStateOf("") }
    var draftRemedy by remember { mutableStateOf("") }
    var draftPotency by remember { mutableStateOf("") }
    var viewingFollowUpMmRemedy by remember { mutableStateOf<String?>(null) }
    var showAllFollowUpRelations by remember { mutableStateOf(false) }

    // Reaction Compass States (Compact Collapsible Drawer with Guided | 1-12 List)
    var compassDrawerOpen by remember { mutableStateOf(false) }
    var compassTabMode by remember { mutableIntStateOf(0) } // 0 = Guided, 1 = 1-12 List
    var aggChoice by remember { mutableStateOf(CompassAggDuration.NONE) }
    var respChoice by remember { mutableStateOf(CompassResponsePattern.RAPID_BETTER) }
    var dirChoice by remember { mutableStateOf(CompassHeringDirection.NORMAL) }
    var hasNewSymptoms by remember { mutableStateOf(false) }
    var manualObsId by remember { mutableIntStateOf(0) } // > 0 when 1-12 list chosen directly

    val compassResult = remember(compassTabMode, manualObsId, aggChoice, respChoice, dirChoice, hasNewSymptoms) {
        if (compassTabMode == 1 && manualObsId > 0) {
            KentReactionCompass.fromObservationId(manualObsId)
        } else {
            KentReactionCompass.resolve(aggChoice, respChoice, dirChoice, hasNewSymptoms)
        }
    }
    LaunchedEffect(compassResult.observationId, compassResult.actionText) {
        if (draftAction.isBlank() || KentObservationsCatalog.observations.any { it.secondPrescriptionAction == draftAction } || draftAction == "Re-check totality & obstacles") {
            draftAction = compassResult.actionText
        }
    }

    // Patient Cross-Case + Current Case Remedy Resolution
    val crossCaseLink = remember(caseEntity?.id, formData.phone, formData.name, allCases) {
        RemedyRelationshipRepository.findPreviousPatientRemedy(caseEntity?.id.orEmpty(), formData, allCases)
    }

    val previousRemedyRaw = remember(formData.followUpVisits, formData.prescribedRemedy, crossCaseLink) {
        formData.followUpVisits.lastOrNull {
            it.remedy.isNotBlank() && !RemedyRelationshipRepository.resolveInputRemedyAndPotency(it.remedy).isSacLac
        }?.remedy
            ?: formData.prescribedRemedy.takeIf { it.isNotBlank() }
            ?: crossCaseLink?.remedyAbbr.orEmpty()
    }
    val previousPotencyRaw = remember(formData.followUpVisits, formData.potency, crossCaseLink) {
        formData.followUpVisits.lastOrNull {
            it.remedy.isNotBlank() && !RemedyRelationshipRepository.resolveInputRemedyAndPotency(it.remedy).isSacLac
        }?.potency
            ?: formData.potency.takeIf { it.isNotBlank() }
            ?: crossCaseLink?.potency.orEmpty()
    }
    val previousDateStr = remember(formData.followUpVisits, formData.date, caseEntity?.caseDate, crossCaseLink) {
        formData.followUpVisits.lastOrNull { it.date.isNotBlank() }?.date
            ?: formData.date.takeIf { it.isNotBlank() }
            ?: caseEntity?.caseDate.takeIf { !it.isNullOrBlank() }
            ?: crossCaseLink?.dateStr
    }

    val prevResolved = remember(previousRemedyRaw, previousPotencyRaw) {
        RemedyRelationshipRepository.resolveInputRemedyAndPotency(previousRemedyRaw, previousPotencyRaw)
    }

    // Zero-latency UI typing: pre-load full DB relationships once when previousRemedy changes!
    var prevRelSet by remember { mutableStateOf<RemedyRelationshipSet?>(null) }
    LaunchedEffect(prevResolved.canonicalAbbr) {
        prevRelSet = if (prevResolved.canonicalAbbr.isNotBlank() && !prevResolved.isSacLac) {
            RemedyRelationshipRepository.getRelationshipsForRemedy(prevResolved.canonicalAbbr, materiaMedicaRepository)
        } else null
    }

    val nextResolved = remember(draftRemedy, draftPotency) {
        RemedyRelationshipRepository.resolveInputRemedyAndPotency(draftRemedy, draftPotency)
    }

    val daysElapsed = remember(previousDateStr) {
        RemedyRelationshipRepository.parseDaysElapsed(previousDateStr)
    }
    val prevDuration = remember(prevResolved.canonicalAbbr) {
        RemedyRelationshipRepository.getDurationForRemedy(prevResolved.canonicalAbbr)
    }

    val (hasInimical, inimicalMsg, inimicalBridge) = remember(prevRelSet, prevResolved.canonicalAbbr, draftRemedy) {
        if (draftRemedy.isBlank() || prevResolved.canonicalAbbr.isBlank()) {
            Triple(false, null, null)
        } else {
            RemedyRelationshipRepository.checkInimicalWithPreloaded(prevRelSet, prevResolved.canonicalAbbr, draftRemedy)
        }
    }

    val isVerifiedGoodSequence = remember(prevRelSet, nextResolved) {
        val nxt = nextResolved.canonicalAbbr
        if (nextResolved.isSacLac || nxt.isBlank() || prevRelSet == null) false
        else prevRelSet!!.complementary.any { it.equals(nxt, ignoreCase = true) } ||
            prevRelSet!!.followsWell.any { it.equals(nxt, ignoreCase = true) }
    }

    val durationCaution = remember(prevResolved.canonicalAbbr, nextResolved, previousDateStr, isAcute) {
        if (nextResolved.isSacLac || !nextResolved.canonicalAbbr.equals(prevResolved.canonicalAbbr, ignoreCase = true)) {
            null
        } else {
            val isStepUp = nextResolved.potency.isNotBlank() &&
                !nextResolved.potency.equals(prevResolved.potency, ignoreCase = true)
            if (isStepUp) null
            else RemedyRelationshipRepository.checkRepetitionTimingCaution(
                remedyAbbrOrName = prevResolved.canonicalAbbr,
                lastDateStr = previousDateStr,
                potency = nextResolved.potency.ifBlank { prevResolved.potency },
                isAcute = isAcute
            )
        }
    }

    // SINGLE Highest-Priority Banner (No stacked multi-alert clutter!)
    val priorityBanner = remember(
        hasInimical, inimicalMsg, inimicalBridge, compassResult, nextResolved,
        durationCaution, isVerifiedGoodSequence, isAcute, prevResolved, prevDuration, formData.predominantMiasm
    ) {
        when {
            hasInimical -> FollowUpPriorityBanner(
                tone = FollowUpBannerTone.RED,
                title = inimicalMsg ?: "Inimical Sequence Conflict",
                detail = inimicalBridge?.let { "Safe bridge / complementary option: $it." }
                    ?: "Avoid prescribing these two remedies consecutively without an intercurrent."
            )
            compassResult.severity == CompassSeverity.DANGER -> FollowUpPriorityBanner(
                tone = FollowUpBannerTone.RED,
                title = "Kent #${compassResult.observationId}: ${compassResult.title}",
                detail = compassResult.guidance
            )
            nextResolved.isLmScale -> FollowUpPriorityBanner(
                tone = FollowUpBannerTone.SAGE,
                title = "LM Scale (${nextResolved.potency.ifBlank { "LM" }}): Frequent repetition allowed",
                detail = "50-millesimal doses may be repeated daily as clinically indicated without Centesimal wait limits (Organon §246)."
            )
            durationCaution != null -> FollowUpPriorityBanner(
                tone = FollowUpBannerTone.AMBER,
                title = "Chronic Duration Window Active (${prevResolved.canonicalAbbr})",
                detail = durationCaution
            )
            !isAcute && (compassResult.observationId in listOf(0, 5, 6)) -> {
                val inter = RemedyRelationshipRepository.suggestIntercurrentForMiasm(
                    formData.predominantMiasm,
                    prevResolved.canonicalAbbr
                )
                FollowUpPriorityBanner(
                    tone = FollowUpBannerTone.AMBER,
                    title = "Obstacle & Block Check (${if (compassResult.observationId > 0) "Kent #${compassResult.observationId}" else "No Response"})",
                    detail = "1) Rule out coffee, camphor, mint & maintaining cause. 2) If clean totality stalls, consider intercurrent: $inter."
                )
            }
            isVerifiedGoodSequence -> FollowUpPriorityBanner(
                tone = FollowUpBannerTone.SAGE,
                title = "Verified Sequence: ${prevResolved.canonicalAbbr} → ${nextResolved.canonicalAbbr}",
                detail = "Classical Complementary / Follows Well — safe next sequence."
            )
            isAcute -> FollowUpPriorityBanner(
                tone = FollowUpBannerTone.SAGE,
                title = "Acute Protocol (${nextResolved.potency.ifBlank { prevResolved.potency.ifBlank { "30C" } }})",
                detail = "Centesimal chronic duration lock relaxed — adjust repetition spacing to acute intensity."
            )
            else -> FollowUpPriorityBanner(
                tone = when (compassResult.severity) {
                    CompassSeverity.CURATIVE -> FollowUpBannerTone.SAGE
                    CompassSeverity.WARN -> FollowUpBannerTone.AMBER
                    CompassSeverity.DANGER -> FollowUpBannerTone.RED
                    CompassSeverity.NEUTRAL -> FollowUpBannerTone.SAGE
                },
                title = if (compassResult.observationId > 0) {
                    "Kent #${compassResult.observationId}: ${compassResult.actionText}"
                } else {
                    compassResult.actionText
                },
                detail = compassResult.guidance
            )
        }
    }

    // Sequence Chain Nodes (Cross-Case Linked + Initial Rx + Visits + Planned Step)
    val sequenceNodes = remember(crossCaseLink, formData.prescribedRemedy, formData.potency, formData.followUpVisits, draftRemedy, draftPotency, prevResolved, nextResolved, hasInimical, isVerifiedGoodSequence, daysElapsed) {
        buildList {
            if (crossCaseLink != null && formData.followUpVisits.none { it.remedy.equals(crossCaseLink.remedyAbbr, ignoreCase = true) }) {
                add(
                    SequenceChainNode(
                        headerLabel = "PREV CASE · ${crossCaseLink.dateStr.take(6)}",
                        remedyLabel = "${crossCaseLink.remedyAbbr} ${crossCaseLink.potency}".trim(),
                        subLabel = crossCaseLink.caseType,
                        isCrossCaseLinked = true
                    )
                )
            }
            if (formData.prescribedRemedy.isNotBlank() && formData.followUpVisits.isEmpty()) {
                val initRes = RemedyRelationshipRepository.resolveInputRemedyAndPotency(formData.prescribedRemedy, formData.potency)
                add(
                    SequenceChainNode(
                        headerLabel = "CURRENT RX",
                        remedyLabel = "${initRes.canonicalAbbr} ${initRes.potency}".trim(),
                        subLabel = formData.date.ifBlank { "Active" }
                    )
                )
            }
            formData.followUpVisits.takeLast(3).forEachIndexed { idx, v ->
                val vRes = RemedyRelationshipRepository.resolveInputRemedyAndPotency(v.remedy, v.potency)
                add(
                    SequenceChainNode(
                        headerLabel = "VISIT · ${v.date.take(6)}",
                        remedyLabel = "${vRes.canonicalAbbr.ifBlank { "RX" }} ${vRes.potency}".trim(),
                        subLabel = if (v.kentObservationId > 0) "Kent #${v.kentObservationId}" else v.secondPrescriptionAction.ifBlank { "Recorded" }
                    )
                )
            }
            val plannedRem = when {
                nextResolved.isSacLac -> "SAC LAC"
                nextResolved.canonicalAbbr.isNotBlank() -> "${nextResolved.canonicalAbbr} ${nextResolved.potency}".trim()
                else -> "Hold / Observe"
            }
            val sub = when {
                hasInimical -> "Inimical!"
                nextResolved.isSacLac -> "Placebo Wait"
                isVerifiedGoodSequence -> "Good Sequence ✓"
                nextResolved.canonicalAbbr.isNotBlank() && nextResolved.canonicalAbbr == prevResolved.canonicalAbbr -> "Repeat / Step-Up"
                else -> "Planned"
            }
            add(
                SequenceChainNode(
                    headerLabel = daysElapsed?.let { "NEXT (+${it}d)" } ?: "NEXT STEP",
                    remedyLabel = plannedRem,
                    subLabel = sub,
                    isCurrentPlanned = true,
                    isDanger = hasInimical
                )
            )
        }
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

                // 1. Remedy Sequence Chain (Shown in Chronic or when Cross-Case / Visits exist)
                if (!isAcute || sequenceNodes.size > 1) {
                    val seqTrailing = when {
                        isAcute -> "Acute ${prevResolved.potency.ifBlank { "30C" }}"
                        prevDuration != null && daysElapsed != null -> "${prevResolved.canonicalAbbr}: Day $daysElapsed / ~${prevDuration.approxWeeks * 7}d"
                        prevDuration != null -> "${prevResolved.canonicalAbbr}: ${prevDuration.actionCategory}"
                        else -> ""
                    }
                    IosSectionHeader(
                        title = "Remedy Sequence",
                        trailingText = seqTrailing,
                        isDark = isDark
                    )
                    IosGroupedBox(isDark = isDark) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            sequenceNodes.forEachIndexed { idx, node ->
                                val nodeBg = when {
                                    node.isDanger -> redColor.copy(alpha = 0.12f)
                                    node.isCurrentPlanned -> accentSage.copy(alpha = 0.12f)
                                    else -> pillBg
                                }
                                val nodeBorder = when {
                                    node.isDanger -> redColor
                                    node.isCurrentPlanned -> accentSage
                                    node.isCrossCaseLinked -> accentTerracotta.copy(alpha = 0.7f)
                                    else -> borderColor
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(0.8.dp, nodeBorder, RoundedCornerShape(10.dp))
                                        .background(nodeBg)
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = node.headerLabel,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (node.isCrossCaseLinked) accentTerracotta else subtextColor
                                        )
                                        Text(
                                            text = node.remedyLabel,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        Text(
                                            text = node.subLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = when {
                                                node.isDanger -> redColor
                                                node.isCurrentPlanned -> accentSage
                                                else -> subtextColor
                                            }
                                        )
                                    }
                                }
                                if (idx < sequenceNodes.lastIndex) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        tint = subtextColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Reaction Compass Card (Visit Date + Symptom Reaction + Compact Collapsible Compass)
                IosSectionHeader(
                    title = "Reaction Compass",
                    trailingText = if (compassDrawerOpen) "Done" else "Edit",
                    trailingColor = accentTerracotta,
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
                        placeholder = "e.g. 16 Dec 2026",
                        testTag = "input_followup_visit_date",
                        isDark = isDark
                    )
                    IosHairlineDivider(isDark)

                    IosGroupedTextCell(
                        label = "SYMPTOM REACTION SINCE LAST DOSE",
                        value = draftVisitSymptoms,
                        onValueChange = { draftVisitSymptoms = it },
                        placeholder = "e.g. Old rash returned briefly; sleeping deeply and 60% better.",
                        minLines = 2,
                        testTag = "input_followup_visit_symptoms",
                        isDark = isDark
                    )
                    IosHairlineDivider(isDark)

                    // Compact 1-Row Compass Summary (Tap to Expand Guided / Manual 1-12)
                    val dirBadgeBg = when (compassResult.severity) {
                        CompassSeverity.CURATIVE -> accentSage.copy(alpha = 0.14f)
                        CompassSeverity.DANGER -> redColor.copy(alpha = 0.14f)
                        CompassSeverity.WARN -> amberColor.copy(alpha = 0.14f)
                        CompassSeverity.NEUTRAL -> pillBg
                    }
                    val dirBadgeFg = when (compassResult.severity) {
                        CompassSeverity.CURATIVE -> accentSage
                        CompassSeverity.DANGER -> redColor
                        CompassSeverity.WARN -> amberColor
                        CompassSeverity.NEUTRAL -> subtextColor
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { compassDrawerOpen = !compassDrawerOpen }
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (compassResult.observationId > 0) {
                                    "Kent #${compassResult.observationId}: ${compassResult.title}"
                                } else {
                                    compassResult.title
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor
                            )
                            Text(
                                text = "Action: ${compassResult.actionText}",
                                fontSize = 11.5.sp,
                                color = subtextColor
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(dirBadgeBg)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = compassResult.heringBadge,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = dirBadgeFg
                                )
                            }
                            Icon(
                                imageVector = if (compassDrawerOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Toggle Reaction Compass",
                                tint = subtextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = compassDrawerOpen) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IosHairlineDivider(isDark)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pattern Assessment",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtextColor
                                )
                                IosSegmentedControl(
                                    options = listOf("Guided", "1–12 List"),
                                    selectedIndex = compassTabMode,
                                    onSelect = { compassTabMode = it },
                                    isDark = isDark,
                                    modifier = Modifier.width(160.dp)
                                )
                            }

                            if (compassTabMode == 0) {
                                CompassChipRow(
                                    label = "1. Initial Aggravation",
                                    options = CompassAggDuration.entries.toList(),
                                    selected = aggChoice,
                                    labelOf = { it.label },
                                    onSelect = { aggChoice = it; manualObsId = 0 },
                                    isDark = isDark,
                                    textColor = textColor,
                                    pillBg = pillBg,
                                    borderColor = borderColor
                                )
                                CompassChipRow(
                                    label = "2. Chief & Generals Response",
                                    options = CompassResponsePattern.entries.toList(),
                                    selected = respChoice,
                                    labelOf = { it.label },
                                    onSelect = { respChoice = it; manualObsId = 0 },
                                    isDark = isDark,
                                    textColor = textColor,
                                    pillBg = pillBg,
                                    borderColor = borderColor
                                )
                                CompassChipRow(
                                    label = "3. Direction (Hering's Law)",
                                    options = CompassHeringDirection.entries.toList(),
                                    selected = dirChoice,
                                    labelOf = { it.label },
                                    onSelect = { dirChoice = it; manualObsId = 0 },
                                    isDark = isDark,
                                    textColor = textColor,
                                    pillBg = pillBg,
                                    borderColor = borderColor
                                )
                                CompassChipRow(
                                    label = "4. New Unrelated Symptoms?",
                                    options = listOf(false, true),
                                    selected = hasNewSymptoms,
                                    labelOf = { if (it) "Yes — New Symptoms" else "No" },
                                    onSelect = { hasNewSymptoms = it; manualObsId = 0 },
                                    isDark = isDark,
                                    textColor = textColor,
                                    pillBg = pillBg,
                                    borderColor = borderColor
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 240.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KentObservationsCatalog.observations.forEach { obs ->
                                        val isChosen = compassResult.observationId == obs.id
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(0.8.dp, if (isChosen) accentSage else borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    manualObsId = obs.id
                                                    draftAction = obs.secondPrescriptionAction
                                                },
                                            color = if (isChosen) accentSage.copy(alpha = 0.14f) else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "${obs.id}. ${obs.title}",
                                                    fontSize = 12.sp,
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
                        }
                    }
                }

                // 3. 2nd Prescription & Single Priority Safety Guard
                IosSectionHeader(
                    title = "2nd Prescription",
                    isDark = isDark
                )
                val compList = prevRelSet?.complementary.orEmpty()
                val followsList = prevRelSet?.followsWell.orEmpty()
                val antidotesList = prevRelSet?.antidotes.orEmpty()
                val compareList = prevRelSet?.compare.orEmpty()
                val inimicalList = prevRelSet?.inimical.orEmpty()
                val totalRelCount = compList.size + followsList.size + antidotesList.size + compareList.size
                IosGroupedBox(isDark = isDark) {
                    // Quick Next Options (Clean iPhone Minimal Row + Expandable Show All)
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (prevResolved.canonicalAbbr.isNotBlank()) {
                                    "Quick Next Options (${prevResolved.canonicalAbbr} ${prevResolved.potency})".trim()
                                } else {
                                    "Quick Next Options"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = subtextColor
                            )
                            if (totalRelCount > 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showAllFollowUpRelations = !showAllFollowUpRelations }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (showAllFollowUpRelations) "Show Less" else "Show All ($totalRelCount)",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentTerracotta
                                    )
                                    Icon(
                                        imageVector = if (showAllFollowUpRelations) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (showAllFollowUpRelations) "Show Less" else "Show All Relations",
                                        tint = accentTerracotta,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        // Compact Default Row: 1st ALWAYS Step-Up, 2nd Smart Pick by Kent 1–12 Observation
                        val obsId = compassResult.observationId
                        val smartPickShownSacLac = obsId in listOf(2, 3, 4, 7, 11) || obsId == 8 ||
                            (obsId in listOf(1, 9, 10, 12) && antidotesList.isEmpty()) ||
                            (obsId in listOf(0, 5, 6) && compList.isEmpty() && followsList.isEmpty())

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (prevResolved.canonicalAbbr.isNotBlank() && !prevResolved.isSacLac) {
                                val nextPot = RemedyRelationshipRepository.nextStepUpPotency(prevResolved.potency)
                                val isStepUpSelected = nextResolved.canonicalAbbr.equals(prevResolved.canonicalAbbr, ignoreCase = true) &&
                                    draftPotency.equals(nextPot, ignoreCase = true)
                                QuickOptionPill(
                                    label = "Step-Up: ${prevResolved.canonicalAbbr} $nextPot",
                                    bgColor = if (isStepUpSelected) accentTerracotta.copy(alpha = 0.14f) else pillBg,
                                    fgColor = if (isStepUpSelected) accentTerracotta else textColor,
                                    borderColor = Color.Transparent,
                                    onClick = {
                                        draftRemedy = prevResolved.canonicalAbbr
                                        draftPotency = nextPot
                                        draftAction = "Step up potency to $nextPot"
                                    }
                                )
                            }

                            when {
                                obsId in listOf(1, 9, 10, 12) && antidotesList.isNotEmpty() -> {
                                    val firstAnti = antidotesList.first()
                                    FollowUpRelationSplitChip(
                                        displayLabel = "Antidote: $firstAnti",
                                        rawAbbr = firstAnti,
                                        isSelected = nextResolved.canonicalAbbr.equals(firstAnti, ignoreCase = true),
                                        isComplementary = false,
                                        isDanger = true,
                                        showBookButton = materiaMedicaRepository != null,
                                        accentTerracotta = accentTerracotta,
                                        accentSage = accentSage,
                                        redColor = redColor,
                                        textColor = textColor,
                                        subtextColor = subtextColor,
                                        pillBg = pillBg,
                                        borderColor = borderColor,
                                        onSelect = {
                                            draftRemedy = firstAnti
                                            draftAction = "Antidote: $firstAnti"
                                        },
                                        onReadMm = { viewingFollowUpMmRemedy = firstAnti }
                                    )
                                }
                                obsId == 8 && prevResolved.canonicalAbbr.isNotBlank() && !prevResolved.isSacLac -> {
                                    QuickOptionPill(
                                        label = "Sac Lac (Wait)",
                                        bgColor = accentSage.copy(alpha = if (nextResolved.isSacLac) 0.22f else 0.12f),
                                        fgColor = accentSage,
                                        borderColor = Color.Transparent,
                                        onClick = {
                                            draftRemedy = "Sac Lac"
                                            draftPotency = "SL"
                                            draftAction = "Wait & watch (Sac Lac)"
                                        }
                                    )
                                    QuickOptionPill(
                                        label = "Step-Down: ${prevResolved.canonicalAbbr} LM 1",
                                        bgColor = amberColor.copy(alpha = 0.13f),
                                        fgColor = amberColor,
                                        borderColor = Color.Transparent,
                                        onClick = {
                                            draftRemedy = prevResolved.canonicalAbbr
                                            draftPotency = "LM 1"
                                            draftAction = "Step down to LM 1 (oversensitive)"
                                        }
                                    )
                                }
                                obsId in listOf(0, 5, 6) && compList.isNotEmpty() -> {
                                    val firstComp = compList.first()
                                    FollowUpRelationSplitChip(
                                        displayLabel = "Comp: $firstComp",
                                        rawAbbr = firstComp,
                                        isSelected = nextResolved.canonicalAbbr.equals(firstComp, ignoreCase = true),
                                        isComplementary = true,
                                        isDanger = false,
                                        showBookButton = materiaMedicaRepository != null,
                                        accentTerracotta = accentTerracotta,
                                        accentSage = accentSage,
                                        redColor = redColor,
                                        textColor = textColor,
                                        subtextColor = subtextColor,
                                        pillBg = pillBg,
                                        borderColor = borderColor,
                                        onSelect = {
                                            draftRemedy = firstComp
                                            draftAction = "Complementary: $firstComp"
                                        },
                                        onReadMm = { viewingFollowUpMmRemedy = firstComp }
                                    )
                                }
                                obsId in listOf(0, 5, 6) && followsList.isNotEmpty() -> {
                                    val firstFol = followsList.first()
                                    FollowUpRelationSplitChip(
                                        displayLabel = "Follows: $firstFol",
                                        rawAbbr = firstFol,
                                        isSelected = nextResolved.canonicalAbbr.equals(firstFol, ignoreCase = true),
                                        isComplementary = false,
                                        isDanger = false,
                                        showBookButton = materiaMedicaRepository != null,
                                        accentTerracotta = accentTerracotta,
                                        accentSage = accentSage,
                                        redColor = redColor,
                                        textColor = textColor,
                                        subtextColor = subtextColor,
                                        pillBg = pillBg,
                                        borderColor = borderColor,
                                        onSelect = {
                                            draftRemedy = firstFol
                                            draftAction = "Follows well: $firstFol"
                                        },
                                        onReadMm = { viewingFollowUpMmRemedy = firstFol }
                                    )
                                }
                                else -> {
                                    QuickOptionPill(
                                        label = "Sac Lac (Wait)",
                                        bgColor = accentSage.copy(alpha = if (nextResolved.isSacLac) 0.22f else 0.12f),
                                        fgColor = accentSage,
                                        borderColor = Color.Transparent,
                                        onClick = {
                                            draftRemedy = "Sac Lac"
                                            draftPotency = "SL"
                                            draftAction = "Wait & watch (Sac Lac)"
                                        }
                                    )
                                }
                            }
                        }

                        // Expanded Relations Drawer (only when Show All is tapped)
                        AnimatedVisibility(visible = showAllFollowUpRelations && totalRelCount > 0) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                IosHairlineDivider(isDark)

                                if (!smartPickShownSacLac) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        QuickOptionPill(
                                            label = "Sac Lac (Wait)",
                                            bgColor = accentSage.copy(alpha = if (nextResolved.isSacLac) 0.22f else 0.12f),
                                            fgColor = accentSage,
                                            borderColor = Color.Transparent,
                                            onClick = {
                                                draftRemedy = "Sac Lac"
                                                draftPotency = "SL"
                                                draftAction = "Wait & watch (Sac Lac)"
                                            }
                                        )
                                    }
                                }

                                if (compList.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "COMPLEMENTARY",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp,
                                            color = subtextColor
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            compList.forEach { compAbbr ->
                                                FollowUpRelationSplitChip(
                                                    displayLabel = compAbbr,
                                                    rawAbbr = compAbbr,
                                                    isSelected = nextResolved.canonicalAbbr.equals(compAbbr, ignoreCase = true),
                                                    isComplementary = true,
                                                    isDanger = false,
                                                    showBookButton = materiaMedicaRepository != null,
                                                    accentTerracotta = accentTerracotta,
                                                    accentSage = accentSage,
                                                    redColor = redColor,
                                                    textColor = textColor,
                                                    subtextColor = subtextColor,
                                                    pillBg = pillBg,
                                                    borderColor = borderColor,
                                                    onSelect = {
                                                        draftRemedy = compAbbr
                                                        draftAction = "Complementary: $compAbbr"
                                                    },
                                                    onReadMm = { viewingFollowUpMmRemedy = compAbbr }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (followsList.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "FOLLOWS WELL",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp,
                                            color = subtextColor
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            followsList.forEach { folAbbr ->
                                                FollowUpRelationSplitChip(
                                                    displayLabel = folAbbr,
                                                    rawAbbr = folAbbr,
                                                    isSelected = nextResolved.canonicalAbbr.equals(folAbbr, ignoreCase = true),
                                                    isComplementary = false,
                                                    isDanger = false,
                                                    showBookButton = materiaMedicaRepository != null,
                                                    accentTerracotta = accentTerracotta,
                                                    accentSage = accentSage,
                                                    redColor = redColor,
                                                    textColor = textColor,
                                                    subtextColor = subtextColor,
                                                    pillBg = pillBg,
                                                    borderColor = borderColor,
                                                    onSelect = {
                                                        draftRemedy = folAbbr
                                                        draftAction = "Follows well: $folAbbr"
                                                    },
                                                    onReadMm = { viewingFollowUpMmRemedy = folAbbr }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (antidotesList.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "ANTIDOTES",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp,
                                            color = subtextColor
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            antidotesList.forEach { antiAbbr ->
                                                FollowUpRelationSplitChip(
                                                    displayLabel = antiAbbr,
                                                    rawAbbr = antiAbbr,
                                                    isSelected = nextResolved.canonicalAbbr.equals(antiAbbr, ignoreCase = true),
                                                    isComplementary = false,
                                                    isDanger = false,
                                                    showBookButton = materiaMedicaRepository != null,
                                                    accentTerracotta = accentTerracotta,
                                                    accentSage = accentSage,
                                                    redColor = redColor,
                                                    textColor = textColor,
                                                    subtextColor = subtextColor,
                                                    pillBg = pillBg,
                                                    borderColor = borderColor,
                                                    onSelect = {
                                                        draftRemedy = antiAbbr
                                                        draftAction = "Antidote: $antiAbbr"
                                                    },
                                                    onReadMm = { viewingFollowUpMmRemedy = antiAbbr }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (compareList.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "COMPARE / DIFFERENTIAL",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp,
                                            color = subtextColor
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            compareList.forEach { cmpAbbr ->
                                                FollowUpRelationSplitChip(
                                                    displayLabel = cmpAbbr,
                                                    rawAbbr = cmpAbbr,
                                                    isSelected = nextResolved.canonicalAbbr.equals(cmpAbbr, ignoreCase = true),
                                                    isComplementary = false,
                                                    isDanger = false,
                                                    showBookButton = materiaMedicaRepository != null,
                                                    accentTerracotta = accentTerracotta,
                                                    accentSage = accentSage,
                                                    redColor = redColor,
                                                    textColor = textColor,
                                                    subtextColor = subtextColor,
                                                    pillBg = pillBg,
                                                    borderColor = borderColor,
                                                    onSelect = {
                                                        draftRemedy = cmpAbbr
                                                        draftAction = "Compare / Consider: $cmpAbbr"
                                                    },
                                                    onReadMm = { viewingFollowUpMmRemedy = cmpAbbr }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (inimicalList.isNotEmpty()) {
                                    Text(
                                        text = "Inimical (Avoid direct sequence): ${inimicalList.joinToString(", ")}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = redColor
                                    )
                                }
                            }
                        }
                    }
                    IosHairlineDivider(isDark)

                    // 1. Single Full-Width Box for Second Rx / Action
                    IosGroupedTextCell(
                        label = "SECOND RX / ACTION",
                        value = draftAction,
                        onValueChange = { draftAction = it },
                        placeholder = "Wait & watch / Step-Up potency / Complementary remedy",
                        testTag = "input_followup_visit_action",
                        isDark = isDark
                    )
                    IosHairlineDivider(isDark)

                    // 2. Side-by-Side Row: REMEDY (Left) | POTENCY (Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(modifier = Modifier.weight(1.38f)) {
                            IosGroupedTextCell(
                                label = "REMEDY",
                                value = draftRemedy,
                                onValueChange = { draftRemedy = it },
                                placeholder = "e.g. SEP / SL",
                                testTag = "input_followup_visit_remedy",
                                isDark = isDark,
                                imeAction = ImeAction.Next,
                                trailingIcon = if (materiaMedicaRepository != null && (draftRemedy.isNotBlank() || prevResolved.canonicalAbbr.isNotBlank())) {
                                    {
                                        val mmTarget = nextResolved.canonicalAbbr.takeIf { it.isNotBlank() && !nextResolved.isSacLac }
                                            ?: draftRemedy.trim().takeIf { it.isNotBlank() && !nextResolved.isSacLac }
                                            ?: prevResolved.canonicalAbbr
                                        if (mmTarget.isNotBlank()) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(pillBg)
                                                    .clickable { viewingFollowUpMmRemedy = mmTarget }
                                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.MenuBook,
                                                    contentDescription = "Read Materia Medica",
                                                    tint = accentTerracotta,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "MM",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentTerracotta
                                                )
                                            }
                                        }
                                    }
                                } else null
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(0.6.dp)
                                .fillMaxHeight()
                                .background(iosHairlineColor(isDark))
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            IosGroupedTextCell(
                                label = "POTENCY",
                                value = draftPotency,
                                onValueChange = { draftPotency = it },
                                placeholder = "200C / LM 1",
                                testTag = "input_followup_visit_potency",
                                isDark = isDark,
                                imeAction = ImeAction.Done
                            )
                        }
                    }
                    IosHairlineDivider(isDark)

                    // 3. Minimal Potency Quick Strip + Single Priority Banner + Save Button
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("SL", "30C", "200C", "1M", "10M", "LM 1").forEach { pot ->
                                val sel = draftPotency.equals(pot, ignoreCase = true)
                                QuickOptionPill(
                                    label = pot,
                                    bgColor = if (sel) accentTerracotta else pillBg,
                                    fgColor = if (sel) Color.White else textColor,
                                    borderColor = Color.Transparent,
                                    onClick = { draftPotency = pot }
                                )
                            }
                        }

                        // SINGLE Highest-Priority Banner
                        val bColor = when (priorityBanner.tone) {
                            FollowUpBannerTone.RED -> redColor
                            FollowUpBannerTone.AMBER -> amberColor
                            FollowUpBannerTone.SAGE -> accentSage
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.8.dp, bColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                            color = bColor.copy(alpha = 0.11f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = priorityBanner.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = bColor
                                )
                                Text(
                                    text = priorityBanner.detail,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = textColor
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val resolvedRem = if (nextResolved.isSacLac) "SAC LAC" else nextResolved.canonicalAbbr.ifBlank { draftRemedy.trim().uppercase() }
                                val resolvedPot = if (nextResolved.isSacLac) "" else nextResolved.potency.ifBlank { draftPotency.trim() }
                                val finalObsId = compassResult.observationId
                                val newVisit = FollowUpVisitItem(
                                    date = draftVisitDate.trim().ifBlank { fmt.format(Date()) },
                                    symptoms = draftVisitSymptoms.trim(),
                                    kentObservationId = finalObsId,
                                    improvementStatus = compassResult.prognosis,
                                    secondPrescriptionAction = draftAction.trim().ifBlank { compassResult.actionText },
                                    remedy = resolvedRem,
                                    potency = resolvedPot,
                                    heringDirection = compassResult.severity.name
                                )
                                val updatedVisits = formData.followUpVisits + newVisit
                                val statusSummary = if (finalObsId > 0) {
                                    "Kent #$finalObsId: ${compassResult.title} (${compassResult.heringBadge})"
                                } else {
                                    compassResult.title
                                }
                                onUpdateForm(
                                    formData.copy(
                                        followUpVisits = updatedVisits,
                                        followUpDate = newVisit.date,
                                        followUpCurrentSymptoms = newVisit.symptoms.ifBlank { formData.followUpCurrentSymptoms },
                                        followUpImprovementStatus = statusSummary,
                                        followUpNextPrescription = buildString {
                                            if (newVisit.secondPrescriptionAction.isNotBlank()) append(newVisit.secondPrescriptionAction)
                                            if (newVisit.remedy.isNotBlank()) {
                                                if (isNotEmpty()) append(" — ")
                                                append(newVisit.remedy)
                                                if (newVisit.potency.isNotBlank()) append(" ${newVisit.potency}")
                                            }
                                        }.ifBlank { formData.followUpNextPrescription }
                                    )
                                )
                                draftVisitSymptoms = ""
                                manualObsId = 0
                                draftRemedy = ""
                                draftPotency = ""
                            },
                            enabled = draftVisitSymptoms.isNotBlank() || compassResult.observationId > 0 || draftAction.isNotBlank() || draftRemedy.isNotBlank(),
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

                // 4. Chronological Visit Timeline (Includes Potency + Hering Direction Badge)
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
                                val sev = runCatching { CompassSeverity.valueOf(visit.heringDirection) }.getOrNull()
                                    ?: if (obs != null) KentReactionCompass.fromObservationId(obs.id).severity else CompassSeverity.NEUTRAL
                                val badgeColor = when (sev) {
                                    CompassSeverity.CURATIVE -> accentSage
                                    CompassSeverity.DANGER -> redColor
                                    CompassSeverity.WARN -> amberColor
                                    CompassSeverity.NEUTRAL -> subtextColor
                                }
                                val badgeLabel = when (sev) {
                                    CompassSeverity.CURATIVE -> "Curative ✓"
                                    CompassSeverity.DANGER -> "Danger !"
                                    CompassSeverity.WARN -> "Caution"
                                    CompassSeverity.NEUTRAL -> "Recorded"
                                }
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
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(badgeColor.copy(alpha = 0.14f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = badgeLabel,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = badgeColor
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val remaining = formData.followUpVisits.filterNot { it.id == visit.id }
                                                        onUpdateForm(formData.copy(followUpVisits = remaining))
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Remove visit", tint = subtextColor, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                        if (obs != null) {
                                            Text(
                                                text = "Kent #${obs.id}: ${obs.title}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = accentSage
                                            )
                                        }
                                        if (visit.symptoms.isNotBlank()) {
                                            Text(text = visit.symptoms, fontSize = 12.sp, color = textColor)
                                        }
                                        if (visit.secondPrescriptionAction.isNotBlank() || visit.remedy.isNotBlank()) {
                                            val rxLabel = buildString {
                                                append("Plan: ")
                                                if (visit.secondPrescriptionAction.isNotBlank()) append(visit.secondPrescriptionAction)
                                                if (visit.remedy.isNotBlank()) {
                                                    if (visit.secondPrescriptionAction.isNotBlank()) append(" · ")
                                                    append(visit.remedy)
                                                    if (visit.potency.isNotBlank()) append(" ${visit.potency}")
                                                }
                                            }
                                            Text(
                                                text = rxLabel,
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

                // 5. Summary Notes Card (Preserves compatibility with direct proforma notes)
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

    if (viewingFollowUpMmRemedy != null && materiaMedicaRepository != null) {
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingFollowUpMmRemedy!!,
            materiaMedicaRepository = materiaMedicaRepository,
            onDismiss = { viewingFollowUpMmRemedy = null },
            onSelectRemedy = { chosen ->
                draftRemedy = chosen
                if (draftAction.isBlank() || draftAction == "Wait & watch" || draftAction.startsWith("Wait & watch")) {
                    draftAction = "2nd Rx: $chosen"
                }
            },
            selectActionLabel = "Use",
            isDark = isDark
        )
    }
}

@Composable
private fun FollowUpRelationSplitChip(
    displayLabel: String,
    rawAbbr: String,
    isSelected: Boolean,
    isComplementary: Boolean,
    isDanger: Boolean,
    showBookButton: Boolean,
    accentTerracotta: Color,
    accentSage: Color,
    redColor: Color,
    textColor: Color,
    subtextColor: Color,
    pillBg: Color,
    borderColor: Color,
    onSelect: () -> Unit,
    onReadMm: () -> Unit
) {
    val bg = when {
        isSelected -> accentTerracotta.copy(alpha = 0.14f)
        isDanger -> redColor.copy(alpha = 0.11f)
        isComplementary -> accentSage.copy(alpha = 0.11f)
        else -> pillBg
    }
    val bd = when {
        isSelected -> accentTerracotta.copy(alpha = 0.55f)
        else -> Color.Transparent
    }
    val fg = when {
        isSelected -> accentTerracotta
        isDanger -> redColor
        isComplementary -> accentSage
        else -> textColor
    }

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .then(
                if (bd != Color.Transparent) Modifier.border(0.7.dp, bd, RoundedCornerShape(9.dp))
                else Modifier
            ),
        color = bg,
        shape = RoundedCornerShape(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = displayLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                modifier = Modifier
                    .clickable(onClick = onSelect)
                    .padding(
                        start = 10.dp,
                        end = if (showBookButton) 7.dp else 10.dp,
                        top = 6.dp,
                        bottom = 6.dp
                    )
            )
            if (showBookButton) {
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(14.dp)
                        .background(borderColor.copy(alpha = 0.55f))
                )
                Box(
                    modifier = Modifier
                        .clickable(onClick = onReadMm)
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = "Read $rawAbbr Materia Medica",
                        tint = if (isSelected) accentTerracotta else subtextColor,
                        modifier = Modifier.size(12.5.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> CompassChipRow(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    isDark: Boolean,
    textColor: Color,
    pillBg: Color,
    borderColor: Color
) {
    val activeBg = if (isDark) CreamIvoryText else DarkBrownText
    val activeFg = if (isDark) Color(0xFF1C1C1E) else Color.White
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) CreamIvoryMuted else DarkBrownMuted
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { opt ->
                val isSel = opt == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.8.dp, if (isSel) activeBg else borderColor, RoundedCornerShape(8.dp))
                        .background(if (isSel) activeBg else pillBg)
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = labelOf(opt),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSel) activeFg else textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickOptionPill(
    label: String,
    bgColor: Color,
    fgColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(999.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1
        )
    }
}
