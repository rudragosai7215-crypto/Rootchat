package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCaseBottomSheet(
    onDismiss: () -> Unit,
    onSelectQuickRepertorization: () -> Unit = {},
    onSelectMateriaMedica: () -> Unit = {},
    onSelectVisualMm: () -> Unit = {},
    onSelectReferenceHub: () -> Unit = {},
    onSelectAcute: () -> Unit = {},
    onSelectChronic: () -> Unit = {},
    quickRepRubricCount: Int = 0,
    isDark: Boolean,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val sheetBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillSurface = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        scrimColor = Color(0x66000000),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp, top = 4.dp)
        ) {
            Text(
                text = "Quick Tools",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                fontFamily = InterFontFamily,
                color = textColor
            )
            Spacer(modifier = Modifier.height(14.dp))

            // 1. Direct Quick Repertorization
            ProtocolCard(
                title = "Quick Repertorization",
                badge = if (quickRepRubricCount > 0) "$quickRepRubricCount active" else "Direct",
                description = "",
                accentColor = accentTerracotta,
                icon = Icons.Filled.Bolt,
                isDark = isDark,
                testTag = "btn_quick_repertorization",
                onClick = {
                    onDismiss()
                    onSelectQuickRepertorization()
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Materia Medica Reference
            ProtocolCard(
                title = "Materia Medica",
                badge = "5 Books",
                description = "",
                accentColor = accentSage,
                icon = Icons.Filled.MenuBook,
                isDark = isDark,
                testTag = "btn_open_materia_medica",
                onClick = {
                    onDismiss()
                    onSelectMateriaMedica()
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3. RootChart Visual Materia Medica (Sabina Demo)
            ProtocolCard(
                title = "Visual Materia Medica",
                badge = "Sabina Demo",
                description = "",
                accentColor = accentTerracotta,
                icon = Icons.Filled.PlayCircle,
                isDark = isDark,
                testTag = "btn_open_visual_mm",
                onClick = {
                    onDismiss()
                    onSelectVisualMm()
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Dedicated Study Hub (Organon Aphorisms & Remedy Duration/Relations)
            ProtocolCard(
                title = "Study Hub",
                badge = "2 Guides",
                description = "",
                accentColor = accentTerracotta,
                icon = Icons.Filled.AutoStories,
                isDark = isDark,
                testTag = "btn_open_reference_hub",
                onClick = {
                    onDismiss()
                    onSelectReferenceHub()
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Compact Full-Case Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Full Case:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtextColor
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onSelectAcute()
                        }
                        .testTag("btn_start_acute_protocol"),
                    color = pillSurface,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FlashOn,
                            contentDescription = null,
                            tint = accentTerracotta,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Acute",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onSelectChronic()
                        }
                        .testTag("btn_start_chronic_protocol"),
                    color = pillSurface,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = accentSage,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Chronic",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartCaseProtocolSheet(
    onDismiss: () -> Unit,
    onSelectAcute: () -> Unit,
    onSelectChronic: () -> Unit,
    isDark: Boolean,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val sheetBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val textColor = if (isDark) CreamIvoryText else DarkBrownText

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        scrimColor = Color(0x66000000),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp, top = 6.dp)
        ) {
            Text(
                text = "Case protocol",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) TerracottaLight else TerracottaPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Start New Case",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                fontFamily = InterFontFamily,
                color = textColor
            )
            Spacer(modifier = Modifier.height(14.dp))

            ProtocolCard(
                title = "Acute Protocol",
                badge = "Acute",
                description = "Rapid onset · LS/MC",
                accentColor = if (isDark) TerracottaLight else TerracottaPrimary,
                icon = Icons.Filled.FlashOn,
                isDark = isDark,
                testTag = "btn_library_start_acute",
                onClick = {
                    onDismiss()
                    onSelectAcute()
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            ProtocolCard(
                title = "Chronic Protocol",
                badge = "Chronic",
                description = "Constitutional · Miasmatic",
                accentColor = if (isDark) SageGreenLight else SageGreenPrimary,
                icon = Icons.Filled.Spa,
                isDark = isDark,
                testTag = "btn_library_start_chronic",
                onClick = {
                    onDismiss()
                    onSelectChronic()
                }
            )
        }
    }
}

@Composable
private fun ProtocolCard(
    title: String,
    badge: String,
    description: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val surfaceColor = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val chevronColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag(testTag),
        color = surfaceColor,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.2).sp,
                        color = textColor,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badge.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(accentColor.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                if (description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = subtextColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = chevronColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
