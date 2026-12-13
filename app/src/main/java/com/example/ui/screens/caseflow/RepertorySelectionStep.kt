package com.example.ui.screens.caseflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClinicalFormData
import com.example.data.RepertoryRepository
import com.example.ui.theme.InterFontFamily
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
        isDark = isDark,
        showContinueButton = false
    )
}

@Composable
fun RepertorySelectionCard(
    selectedType: String,
    onSelectRepertory: (String) -> Unit,
    onContinue: () -> Unit,
    isDark: Boolean,
    ctaText: String = "Continue to Homeopathic Repertorization",
    showContinueButton: Boolean = true
) {
    val textColor = if (isDark) Color(0xFFF5F5F7) else Color(0xFF1C1917)
    val subtextColor = if (isDark) Color(0xFF98989D) else Color(0xFF78716C)
    val accentColor = if (isDark) TerracottaLight else TerracottaPrimary

    // Details under each repertory stay hidden by default and reveal only when tapped
    var expandedDetailsKey by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("step_repertory_selection"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IosSectionHeader(
            title = "Select Classical Repertory (6 Books)",
            isDark = isDark
        )

        IosGroupedBox(isDark = isDark) {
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .background(if (isSelected) accentColor.copy(alpha = 0.055f) else Color.Transparent)
                        .clickable { handleTap() }
                        .testTag(itemTag)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = if (isSelected) accentColor.copy(alpha = 0.16f) else (if (isDark) Color(0xFF2C2C2E) else Color(0xFFF3EFE8)),
                            shape = CircleShape,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = if (isSelected) accentColor else subtextColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "${idx + 1}. ${opt.title}",
                                fontFamily = InterFontFamily,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (isSelected) accentColor else textColor
                            )
                            AnimatedVisibility(visible = isExpanded) {
                                Text(
                                    text = opt.subtitle,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.5.sp,
                                    color = subtextColor,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (idx < RepertoryRepository.ALL_REPERTORY_OPTIONS.lastIndex) {
                    IosHairlineDivider(isDark = isDark)
                }
            }
        }

        if (showContinueButton) {
            Spacer(modifier = Modifier.height(4.dp))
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
