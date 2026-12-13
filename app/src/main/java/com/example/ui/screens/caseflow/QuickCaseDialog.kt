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
import java.util.Locale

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

    val canvasBg = if (isDark) Color(0xFF0A0B0D) else Color(0xFFF2EFE9)
    val barBg = iosGroupedSurfaceColor(isDark)
    val textColor = if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1917)
    val mutedColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)
    val chipBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF7F4EE)
    val borderColor = iosGroupedBorderColor(isDark)
    val accentColor = if (isAcute) {
        if (isDark) TerracottaLight else TerracottaPrimary
    } else {
        if (isDark) SageGreenLight else SageGreenPrimary
    }

    var narrativeText by remember { mutableStateOf("") }
    var fillEmptyOnly by remember { mutableStateOf(true) }
    var isParsing by remember { mutableStateOf(false) }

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
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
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

    Dialog(
        onDismissRequest = { if (!isParsing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Top Bar (Back + Title + Clean Vector Mic Icon Only)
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
                                onClick = { if (!isParsing) onDismiss() },
                                modifier = Modifier.testTag("btn_close_quick_case")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Close Quick Case",
                                    tint = textColor
                                )
                            }
                            Column {
                                Text(
                                    text = "Quick Case",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = (-0.25).sp,
                                    color = textColor
                                )
                                Text(
                                    text = if (isAcute) "Acute Proforma" else "Chronic Proforma",
                                    fontSize = 11.5.sp,
                                    color = mutedColor
                                )
                            }
                        }

                        // Pure Vector Mic Icon Button inside Full Screen Only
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
                    HorizontalDivider(thickness = 0.6.dp, color = iosHairlineColor(isDark))
                }
            }

            // Scrollable Grouped Body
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
                            if (narrativeText.isEmpty()) {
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
                            onClick = { if (!isParsing) onDismiss() },
                            enabled = !isParsing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold)
                        }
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
                                    onApplyParsed(result)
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
                                Text("Apply to Proforma", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
