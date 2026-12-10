package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ImportProgress
import com.example.data.UserProfile
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    rubricCount: Int,
    remedyCount: Int,
    isDark: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onImportRepertory: () -> Unit,
    importProgress: ImportProgress,
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentClinicianName = userProfile.clinicianName
    val currentRole = userProfile.role
    var isEditingName by remember { mutableStateOf(false) }
    var editedName by remember(currentClinicianName) { mutableStateOf(currentClinicianName) }
    var editedRole by remember(currentRole) { mutableStateOf(currentRole) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val inputBorderColor = if (isDark) DarkGlassBorder else LightGlassBorder

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title
        item {
            Column {
                Text(
                    text = "Clinician Settings",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) TerracottaLight else TerracottaPrimary
                )
                Text(
                    text = "Practitioner Profile",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    letterSpacing = (-0.35).sp,
                    color = textColor
                )
            }
        }

        // Profile Info Card
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0x33B5502F) else Color(0x22B5502F))
                                .border(1.5.dp, if (isDark) TerracottaLight else TerracottaPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = if (isDark) TerracottaLight else TerracottaPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        if (!isEditingName) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile.clinicianName,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    letterSpacing = (-0.2).sp,
                                    color = textColor
                                )
                                Text(
                                    text = "${userProfile.role} • Offline Local Profile",
                                    fontSize = 13.sp,
                                    color = subtextColor
                                )
                            }
                            IconButton(
                                onClick = { isEditingName = true },
                                modifier = Modifier.testTag("btn_edit_profile")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = subtextColor)
                            }
                        } else {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = editedName,
                                    onValueChange = { editedName = it },
                                    label = { Text("Clinician Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val pillBgOff = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (editedRole == "Doctor") TerracottaPrimary else pillBgOff)
                                            .clickable { editedRole = "Doctor" }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("Doctor", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = if (editedRole == "Doctor") Color.White else textColor)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (editedRole == "Student") TerracottaPrimary else pillBgOff)
                                            .clickable { editedRole = "Student" }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("Student", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = if (editedRole == "Student") Color.White else textColor)
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (editedName.isNotBlank()) {
                                            onUpdateProfile(editedName.trim(), editedRole)
                                            isEditingName = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("btn_save_profile_changes")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Changes", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clinician Identity & Data Isolation Session Card
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = if (isDark) TerracottaLight else TerracottaPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Clinician session",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (isDark) TerracottaLight else TerracottaPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) Color(0x335B7E68) else Color(0x225B7E68))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Isolated",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) SageGreenLight else SageGreenPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = "All case records in the library are securely associated with clinician name \"$currentClinicianName\". Logging out returns to the Clinician Sign-In screen:\n• Signing in with \"$currentClinicianName\" instantly restores all your cases.\n• Signing in with a different name initializes a clean workspace.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = subtextColor
                    )

                    Button(
                        onClick = { showLogoutDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color(0x33B5502F) else Color(0x22B5502F),
                            contentColor = if (isDark) TerracottaLight else TerracottaPrimary
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDark) TerracottaLight.copy(alpha = 0.5f) else TerracottaPrimary.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_logout_clinician")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Log Out / Switch Clinician",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Appearance Mode (Light / Dark)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.Brightness4 else Icons.Default.Brightness7,
                            contentDescription = null,
                            tint = if (isDark) TerracottaLight else TerracottaPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dark appearance",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = textColor
                            )
                            Text(
                                text = if (isDark) "Warm charcoal canvas" else "Warm paper canvas",
                                fontSize = 12.sp,
                                color = subtextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Switch(
                        checked = isDark,
                        onCheckedChange = { onToggleTheme(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TerracottaPrimary
                        ),
                        modifier = Modifier.testTag("switch_dark_mode")
                    )
                }
            }
        }

        // Repertory Database Management
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = if (isDark) TerracottaLight else TerracottaPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Kent repertory index",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (isDark) TerracottaLight else TerracottaPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (rubricCount > 0) Color(0x335B7E68) else Color(0x33E53935))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (rubricCount > 0) "Ready" else "Setup needed",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (rubricCount > 0) (if (isDark) SageGreenLight else SageGreenPrimary) else Color(0xFFE53935),
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$rubricCount",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    letterSpacing = (-0.25).sp,
                                    color = textColor
                                )
                                Text("Rubrics", fontSize = 11.5.sp, color = subtextColor)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$remedyCount",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    letterSpacing = (-0.25).sp,
                                    color = textColor
                                )
                                Text("Remedy Names", fontSize = 11.5.sp, color = subtextColor)
                            }
                        }
                    }

                    if (importProgress.isImporting) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = importProgress.currentStatus,
                                    fontSize = 11.5.sp,
                                    color = textColor
                                )
                                Text(
                                    text = "${importProgress.processedCount} / ${importProgress.totalCount}",
                                    fontSize = 11.5.sp,
                                    color = subtextColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = {
                                    if (importProgress.totalCount > 0) {
                                        importProgress.processedCount.toFloat() / importProgress.totalCount
                                    } else {
                                        0f
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = TerracottaPrimary
                            )
                        }
                    } else {
                        Button(
                            onClick = onImportRepertory,
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_import_repertory_dataset")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (rubricCount > 0) "Re-index Repertory Datasets" else "Import Repertory Datasets",
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Classical Wisdom Citation
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = if (isDark) SageGreenLight else SageGreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Organon of Medicine · § 153",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (isDark) SageGreenLight else SageGreenPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“In searching after a specific homoeopathic remedy... the more striking, singular, uncommon and peculiar (characteristic) signs and symptoms of the case of disease are chiefly and almost solely to be kept in view.”",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = textColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "— Dr. Christian Friedrich Samuel Hahnemann",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = subtextColor
                    )
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = "Log Out Clinician?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "You are currently signed in as $currentClinicianName ($currentRole).",
                        fontSize = 13.5.sp,
                        color = textColor
                    )
                    Text(
                        text = "Data Continuity Details:\n• Logging back in as \"$currentClinicianName\" will immediately restore all your saved case records.\n• Logging in with a different clinician name will initialize a fresh workspace.",
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = subtextColor
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("btn_confirm_logout")
                ) {
                    Text("Log Out", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false }
                ) {
                    Text("Cancel", color = subtextColor)
                }
            },
            containerColor = if (isDark) DarkGlassSurface else LightGlassSurface,
            shape = RoundedCornerShape(18.dp)
        )
    }
}
