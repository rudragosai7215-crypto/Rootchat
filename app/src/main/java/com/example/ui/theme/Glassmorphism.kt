package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GlassBackgroundScaffold(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = if (isDark) DarkBgBase else LightBgBase

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        content()
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    isDark: Boolean = false,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    elevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val defaultBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val defaultBorder = if (isDark) DarkGlassBorder else LightGlassBorder
    val surfaceColor = backgroundColor ?: defaultBg
    val strokeColor = borderColor ?: defaultBorder

    Surface(
        modifier = modifier
            .clip(shape)
            .border(BorderStroke(0.8.dp, strokeColor), shape)
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            ),
        color = surfaceColor,
        shape = shape,
        shadowElevation = elevation
    ) {
        content()
    }
}

@Composable
fun CaseTypeBadge(
    caseType: String,
    modifier: Modifier = Modifier,
    isDark: Boolean = false
) {
    val isAcute = caseType.equals("ACUTE", ignoreCase = true)
    val bgColor = if (isAcute) {
        if (isDark) TerracottaLight.copy(alpha = 0.18f) else TerracottaPrimary.copy(alpha = 0.12f)
    } else {
        if (isDark) SageGreenLight.copy(alpha = 0.18f) else SageGreenPrimary.copy(alpha = 0.12f)
    }
    val textColor = if (isAcute) {
        if (isDark) TerracottaLight else Color(0xFF9E3E1F)
    } else {
        if (isDark) SageGreenLight else Color(0xFF395C47)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = if (isAcute) "Acute" else "Chronic",
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = InterFontFamily
        )
    }
}
