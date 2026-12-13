package com.example.ui.screens.caseflow

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ClinicalFormData
import com.example.data.QuickCaseIntakeEngine
import com.example.data.QuickCaseParseResult
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCaseFullScreenDialog(
    isAcute: Boolean,
    existingForm: ClinicalFormData,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onApplyParsed: (QuickCaseParseResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val previewScrollState = rememberScrollState()

    val canvasBg = if (isDark) Color(0xFF0A0B0D) else Color(0xFFF2EFE9)
    val barBg = iosGroupedSurfaceColor(isDark)
    val textColor = if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1917)
    val mutedColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)
    val chipBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF7F4EE)
    val borderColor = iosGroupedBorderColor(isDark)
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val accentColor = if (isAcute) {
        if (isDark) TerracottaLight else TerracottaPrimary
    } else {
        accentSage
    }

    var narrativeText by remember { mutableStateOf("") }
    var fillEmptyOnly by remember { mutableStateOf(true) }
    var isParsing by remember { mutableStateOf(false) }
    var isEditorFocused by remember { mutableStateOf(false) }
    var pendingPreview by remember { mutableStateOf<QuickCaseParseResult?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                narrativeText = if (narrativeText.isBlank()) spoken else "${narrativeText.trim()} $spoken"
            }
        }
    }

    fun launchSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak patient clinical summary")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Speech recognition not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    fun loadClinicalSample() {
        narrativeText = if (isAcute) {
            "Rahul Verma, 34M. Severe throbbing frontal headache since 2 days, worse sunlight and motion, better tight pressure. Anxious restlessness with fear of death, worse after midnight. Chilly, thirstless, desires sweets, hard knotty stool, sleeplessness. Temp 100.4 F, BP 124/82, Pulse 88."
        } else {
            "Meena Shah, 42F. Chronic bilateral knee joint pain and morning stiffness for 3 years, worse cold damp weather and first motion, better continued gentle walking. Anxiety about health with easy weeping, worse consolation. Past Hx: Suppressed eczema. Family Hx: Father diabetes and asthma. Chilly, desires salt, aversion to milk. BP 130/84."
        }
    }

    fun appendPromptHint(hint: String) {
        narrativeText = if (narrativeText.isBlank()) hint else "${narrativeText.trimEnd()}\n$hint"
    }

    fun gapTemplateFor(gap: String): String = when (gap) {
        "Thirst" -> "Thirst: "
        "Thermal state" -> "Thermal (Chilly/Hot): "
        "Mental state" -> "Mind: "
        "Sleep" -> "Sleep: "
        else -> "$gap: "
    }

    Dialog(
        onDismissRequest = {
            if (!isParsing) {
                if (pendingPreview != null) pendingPreview = null else onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Top Bar (Back + Title + Clean Vector Mic Icon Only in Editor mode)
            Surface(modifier = Modifier.fillMaxWidth(), color = barBg) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (!isParsing) {
                                        if (pendingPreview != null) pendingPreview = null else onDismiss()
                                    }
                                },
                                modifier = Modifier.testTag("btn_close_quick_case")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = textColor
                                )
                            }
                            Column {
                                Text(
                                    text = if (pendingPreview == null) "Quick Case" else "Extraction Preview",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = (-0.25).sp,
                                    color = textColor
                                )
                                Text(
                                    text = if (pendingPreview == null) {
                                        if (isAcute) "Acute Proforma" else "Chronic Proforma"
                                    } else {
                                        "Verify extracted details before applying"
                                    },
                                    fontSize = 11.5.sp,
                                    color = mutedColor
                                )
                            }
                        }

                        if (pendingPreview == null) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(chipBg)
                                    .border(0.8.dp, borderColor, CircleShape)
                                    .clickable(enabled = !isParsing) { launchSpeechRecognition() }
                                    .testTag("btn_quick_case_mic"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Voice Input",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = iosHairlineColor(isDark))
                }
            }

            if (pendingPreview == null) {
                // =========================================================================
                // STAGE 1: NARRATIVE INPUT EDITOR
                // =========================================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        IosSectionHeader(title = "Case Summary", isDark = isDark)
                        IosGroupedBox(isDark = isDark) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Patient Narrative",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedColor
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
                                            .clickable(enabled = !isParsing) { loadClinicalSample() },
                                        color = chipBg,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (isAcute) "Acute Sample" else "Chronic Sample",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    if (narrativeText.isNotEmpty()) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
                                                .clickable(enabled = !isParsing) { narrativeText = "" },
                                            color = chipBg,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "Clear",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = mutedColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            IosHairlineDivider(isDark = isDark)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 200.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                if (narrativeText.isEmpty() && !isEditorFocused) {
                                    Text(
                                        text = "Enter full case summary in English or Hinglish...\n\nName, Age/Sex, Chief complaint & modalities, Mind, Thermal, Thirst, Desires/Aversion, Stool, Sleep, Past/Family history, Vitals.",
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = mutedColor.copy(alpha = 0.6f)
                                    )
                                }
                                BasicTextField(
                                    value = narrativeText,
                                    onValueChange = { narrativeText = it },
                                    textStyle = TextStyle(
                                        color = textColor,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                        fontFamily = InterFontFamily
                                    ),
                                    cursorBrush = SolidColor(accentColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 190.dp)
                                        .onFocusChanged { isEditorFocused = it.isFocused }
                                        .testTag("input_quick_case_narrative")
                                )
                            }
                        }
                    }

                    Column {
                        IosSectionHeader(title = "Quick Prompts", isDark = isDark)
                        IosGroupedBox(isDark = isDark) {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                listOf(
                                    "Age / Sex" to "Name, Age, Sex: ",
                                    "Modalities" to "Worse: , Better: ",
                                    "Mind" to "Mind: ",
                                    "Generals" to "Thermal: , Thirst: , Desires: ",
                                    "Stool / Sleep" to "Stool: , Sleep: ",
                                    "Past / Family" to "Past Hx: , Family Hx: ",
                                    "Vitals" to "Temp , BP , Pulse "
                                ).forEach { (label, template) ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
                                            .clickable(enabled = !isParsing) { appendPromptHint(template) },
                                        color = chipBg,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IosGroupedBox(isDark = isDark) {
                        IosGroupedToggleRow(
                            title = "Fill empty fields only",
                            subtitle = "Preserves entries you already typed in steps",
                            checked = fillEmptyOnly,
                            onCheckedChange = { fillEmptyOnly = it },
                            isDark = isDark,
                            accentColor = accentColor,
                            switchTestTag = "switch_quick_case_fill_empty"
                        )
                    }
                }
            } else {
                // =========================================================================
                // STAGE 2: GROUNDED PREVIEW-BEFORE-APPLY REVIEW
                // =========================================================================
                val preview = pendingPreview!!
                val f = preview.updatedForm

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(previewScrollState)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Engine Mode & Symptom Verification Banner
                    IosGroupedBox(isDark = isDark) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = (if (preview.usedCloudAi) accentSage else accentColor).copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (preview.usedCloudAi) "Cloud AI · Grounded" else "Offline Clinical Parser",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (preview.usedCloudAi) accentSage else accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "${preview.filledStepTitles.size} steps ready",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor
                                )
                            }
                            if (preview.clinicalSymptomCount == 0) {
                                Text(
                                    text = "No active clinical symptoms detected — Analysis, Evaluation & Totality kept clean.",
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = mutedColor
                                )
                            }
                        }
                    }

                    // Case Identification Summary
                    val idLines = listOfNotNull(
                        f.name.takeIf { it.isNotBlank() }?.let { "Name: $it" },
                        f.age.takeIf { it.isNotBlank() }?.let { "Age: $it" },
                        f.sex.takeIf { it.isNotBlank() }?.let { "Sex: $it" },
                        f.occupation.takeIf { it.isNotBlank() }?.let { "Occupation: $it" },
                        f.address.takeIf { it.isNotBlank() }?.let { "Address: $it" }
                    )
                    if (idLines.isNotEmpty()) {
                        IosSectionHeader(title = "Case Identification", isDark = isDark)
                        IosGroupedBox(isDark = isDark) {
                            Text(
                                text = idLines.joinToString("  ·  "),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 19.sp,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }

                    // Chief Complaints / LSMC
                    val lsmcLines = f.lsmcRows.mapNotNull { row ->
                        val parts = listOf(row.location, row.sensation, row.modality, row.concomitant).filter { it.isNotBlank() }
                        if (parts.isEmpty()) null else parts.joinToString(" · ")
                    }
                    if (lsmcLines.isNotEmpty() || f.chronicChiefComplaint.isNotBlank() || f.acuteOdp.isNotBlank() || f.duration.isNotBlank()) {
                        IosSectionHeader(title = "Chief Complaints & O.D.P.", isDark = isDark)
                        IosGroupedBox(isDark = isDark) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (f.chronicChiefComplaint.isNotBlank()) {
                                    Text(f.chronicChiefComplaint, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = textColor)
                                }
                                lsmcLines.forEachIndexed { idx, line ->
                                    Text("LSMC #${idx + 1}: $line", fontSize = 12.5.sp, color = textColor)
                                }
                                val odp = f.acuteOdp.ifBlank { listOf(f.onset, f.duration, f.progress).filter { it.isNotBlank() }.joinToString(" · ") }
                                if (odp.isNotBlank()) {
                                    Text("O.D.P.: $odp", fontSize = 12.sp, color = mutedColor)
                                }
                            }
                        }
                    }

                    // Generals & Vitals
                    val genVitals = listOfNotNull(
                        f.thirst.takeIf { it.isNotBlank() }?.let { "Thirst: $it" },
                        f.appetite.takeIf { it.isNotBlank() }?.let { "Appetite: $it" },
                        f.desire.takeIf { it.isNotBlank() }?.let { "Desires: $it" },
                        f.aversion.takeIf { it.isNotBlank() }?.let { "Aversion: $it" },
                        f.urine.takeIf { it.isNotBlank() }?.let { "Urine: $it" },
                        f.bowel.takeIf { it.isNotBlank() }?.let { "Bowel: $it" },
                        f.sleep.takeIf { it.isNotBlank() }?.let { "Sleep: $it" },
                        f.perspiration.takeIf { it.isNotBlank() }?.let { "Perspiration: $it" },
                        f.temperature.takeIf { it.isNotBlank() }?.let { "Temp: $it" },
                        f.bp.takeIf { it.isNotBlank() }?.let { "BP: $it" },
                        f.pulse.takeIf { it.isNotBlank() }?.let { "Pulse: $it" },
                        f.rr.takeIf { it.isNotBlank() }?.let { "RR: $it" }
                    )
                    if (genVitals.isNotEmpty()) {
                        IosSectionHeader(title = "Personal History & Vitals", isDark = isDark)
                        IosGroupedBox(isDark = isDark) {
                            Text(
                                text = genVitals.joinToString("\n"),
                                fontSize = 12.5.sp,
                                lineHeight = 18.5.sp,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }

                    // Extracted Analysis / Evaluation Symptoms (Removable before apply!)
                    if (f.symptomEvaluationList.isNotEmpty()) {
                        IosSectionHeader(
                            title = "Analysis, Evaluation & Totality (${f.symptomEvaluationList.size})",
                            isDark = isDark
                        )
                        IosGroupedBox(isDark = isDark) {
                            f.symptomEvaluationList.forEachIndexed { idx, sym ->
                                val tag = preview.symptomGrounding[sym.symptomText.lowercase()] ?: "Grounded"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 13.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = sym.symptomText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textColor
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("${sym.type} (${sym.grade})", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                                            Text("· $tag", fontSize = 11.sp, color = accentSage, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val newEval = f.symptomEvaluationList.toMutableList().apply { removeAt(idx) }
                                            val newAnalysis = f.symptomAnalysisList.filterNot {
                                                it.symptomText.equals(sym.symptomText, ignoreCase = true)
                                            }
                                            val newTotality = newEval.mapIndexed { i, item ->
                                                "${i + 1}. ${item.symptomText} (${item.grade})"
                                            }.joinToString("\n")
                                            val newFilled = preview.filledStepTitles.toMutableSet()
                                            if (newAnalysis.isEmpty()) newFilled.remove("Analysis of Symptoms")
                                            if (newEval.isEmpty()) newFilled.remove("Evaluation of Symptoms")
                                            if (newTotality.isBlank()) newFilled.remove("Totality of Symptoms")
                                            pendingPreview = preview.copy(
                                                updatedForm = f.copy(
                                                    symptomAnalysisList = newAnalysis,
                                                    symptomEvaluationList = newEval,
                                                    totalityNotes = newTotality
                                                ),
                                                filledStepTitles = newFilled,
                                                clinicalSymptomCount = newAnalysis.size
                                            )
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Exclude symptom", tint = mutedColor, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < f.symptomEvaluationList.lastIndex) {
                                    IosHairlineDivider(isDark = isDark)
                                }
                            }
                        }
                    }

                    // Clarifying Missing Gap Chips (1-tap jump back to add)
                    if (preview.missingClinicalGaps.isNotEmpty()) {
                        IosSectionHeader(title = "Not Mentioned (Tap to Add)", isDark = isDark)
                        IosGroupedBox(isDark = isDark) {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                preview.missingClinicalGaps.forEach { gap ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
                                            .clickable {
                                                appendPromptHint(gapTemplateFor(gap))
                                                pendingPreview = null
                                            },
                                        color = chipBg,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "+ $gap",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = accentColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Footer Bar
            Surface(modifier = Modifier.fillMaxWidth(), color = barBg) {
                Column {
                    HorizontalDivider(thickness = 0.6.dp, color = iosHairlineColor(isDark))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!isParsing) {
                                    if (pendingPreview != null) pendingPreview = null else onDismiss()
                                }
                            },
                            enabled = !isParsing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (pendingPreview == null) "Cancel" else "Edit Text",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (pendingPreview == null) {
                            Button(
                                onClick = {
                                    if (narrativeText.isBlank()) {
                                        Toast.makeText(context, "Enter patient details first", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isParsing = true
                                    scope.launch {
                                        val result = QuickCaseIntakeEngine.parseAndFill(
                                            rawNarrative = narrativeText,
                                            isAcute = isAcute,
                                            existingForm = existingForm,
                                            fillEmptyOnly = fillEmptyOnly
                                        )
                                        isParsing = false
                                        pendingPreview = result
                                    }
                                },
                                enabled = !isParsing,
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_apply_quick_case")
                            ) {
                                if (isParsing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Analyzing...", color = Color.White, fontWeight = FontWeight.SemiBold)
                                } else {
                                    Text("Review & Extract", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            Button(
                                onClick = { onApplyParsed(pendingPreview!!) },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_confirm_quick_case")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Confirm & Apply", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
