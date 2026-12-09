package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary

enum class NavTab {
    HOME,
    LIBRARY,
    MATERIA_MEDICA,
    REPORTS,
    PROFILE
}

@Composable
fun RootChartBottomBar(
    currentTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    onNewCaseClicked: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val barBg = if (isDark) Color(0xFF15161A) else Color(0xFFFFFFFF)
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val activeColor = if (isDark) CreamIvoryText else DarkBrownText
    val inactiveColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val plusBg = if (isDark) TerracottaLight else TerracottaPrimary
    val plusTint = if (isDark) Color(0xFF111214) else Color.White

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barBg,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = "Home",
                    selected = currentTab == NavTab.HOME,
                    iconSelected = Icons.Filled.Home,
                    iconUnselected = Icons.Outlined.Home,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_home",
                    modifier = Modifier.weight(1f),
                    onClick = { onTabSelected(NavTab.HOME) }
                )

                BottomNavItem(
                    label = "Cases",
                    selected = currentTab == NavTab.LIBRARY,
                    iconSelected = Icons.Filled.CollectionsBookmark,
                    iconUnselected = Icons.Outlined.CollectionsBookmark,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_library",
                    modifier = Modifier.weight(1f),
                    onClick = { onTabSelected(NavTab.LIBRARY) }
                )

                // Integrated Classic "+" Pill (Instagram / YouTube style)
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(plusBg)
                            .clickable { onNewCaseClicked() }
                            .testTag("new_case_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Start New Case",
                            tint = plusTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                BottomNavItem(
                    label = "Materia",
                    selected = currentTab == NavTab.MATERIA_MEDICA,
                    iconSelected = Icons.Filled.MenuBook,
                    iconUnselected = Icons.Outlined.MenuBook,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_materia_medica",
                    modifier = Modifier.weight(1f),
                    onClick = { onTabSelected(NavTab.MATERIA_MEDICA) }
                )

                BottomNavItem(
                    label = "Profile",
                    selected = currentTab == NavTab.PROFILE || currentTab == NavTab.REPORTS,
                    iconSelected = Icons.Filled.Person,
                    iconUnselected = Icons.Outlined.Person,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_profile",
                    modifier = Modifier.weight(1f),
                    onClick = { onTabSelected(NavTab.PROFILE) }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    iconSelected: ImageVector,
    iconUnselected: ImageVector,
    activeColor: Color,
    inactiveColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) iconSelected else iconUnselected,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) activeColor else inactiveColor,
            fontSize = 11.sp,
            fontFamily = InterFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
