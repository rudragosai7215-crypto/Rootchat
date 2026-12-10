package com.example.ui.screens.caseflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClinicalFormData
import com.example.data.RepertoryRepository
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary

/**
 * Step: Selection of Repertory
 *
 * Placed before Homeopathic Repertorization in Acute, Chronic & Quick Repertorization flows.
 * Displays 6 classical repertory books numbered 1..6; descriptions expand only on tap.
 */
@Composable
fun RepertorySelectionStep(
    formData: ClinicalFormData,
    onUpdateForm: (ClinicalFormData) -> Unit,
    repertoryRepository: RepertoryRepository,
    rubricCount: Int,
    remedyCount: Int,
    onNavigateNext: () -> Unit,
    isDark: Boolean
) {
    val selectedType = formData.repertoryType.ifBlank { RepertoryRepository.REPERTORY_ORIGINAL_KENT }
    RepertorySelectionCard(
        selectedType = selectedType,
        onSelectRepertory = { key -> onUpdateForm(formData.copy(repertoryType = key)) },
        onContinue = onNavigateNext,
        isDark = isDark
    )
}

@Composable
fun RepertorySelectionCard(
    selectedType: String,
    onSelectRepertory: (String) -> Unit,
    onContinue: () -> Unit,
    isDark: Boolean,
    ctaText: String = "Continue to Homeopathic Repertorization"
) {
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val accentColor = if (isDark) TerracottaLight else TerracottaPrimary
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder

    // Details under each repertory stay hidden by default and reveal only when tapped
    var expandedDetailsKey by remember { mutableStateOf<String?>(null) }

    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("step_repertory_selection"),
        isDark = isDark
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = accentColor.copy(alpha = 0.15f),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Repertory specification · 6 classical books",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = accentColor
                    )
                    Text(
                        text = "Selection of Repertory",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.25).sp,
                        color = textColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            RepertoryRepository.ALL_REPERTORY_OPTIONS.forEachIndexed { idx, opt ->
                val isSelected = selectedType == opt.key
                val isExpanded = expandedDetailsKey == opt.key
                val itemTag = when (opt.key) {
                    RepertoryRepository.REPERTORY_ORIGINAL_KENT -> "option_original_kent"
                    RepertoryRepository.REPERTORY_EXTENDED_KENT -> "option_extended_kent"
                    else -> "option_${opt.key.lowercase()}"
                }
                val handleTap = {
                    onSelectRepertory(opt.key)
                    expandedDetailsKey = if (expandedDetailsKey == opt.key && isSelected) null else opt.key
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) accentColor else borderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { handleTap() }
                        .testTag(itemTag),
                    color = if (isSelected) {
                        if (isDark) Color(0x22B5502F) else Color(0x0EB5502F)
                    } else {
                        if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { handleTap() },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = accentColor,
                                    unselectedColor = subtextColor
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "${idx + 1}. ${opt.title}",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = textColor
                                )
                                AnimatedVisibility(visible = isExpanded) {
                                    Text(
                                        text = opt.subtitle,
                                        fontSize = 11.5.sp,
                                        color = subtextColor,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                        }

                        if (isSelected) {
                            Surface(
                                color = accentColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Selected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Navigation Button to proceed to Homeopathic Repertorization
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_proceed_to_repertorization"),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ctaText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
