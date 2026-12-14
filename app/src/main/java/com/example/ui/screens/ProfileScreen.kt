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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.ClinicProfileDetails
import com.example.data.ClinicProfileStore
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
    isDark: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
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

    val loadedClinic = remember(userProfile.workspaceId) {
        ClinicProfileStore.load(context, userProfile.workspaceId)
    }
    var clinicName by remember(loadedClinic) { mutableStateOf(loadedClinic.clinicName) }
    var clinicQualification by remember(loadedClinic) { mutableStateOf(loadedClinic.qualification) }
    var clinicRegNo by remember(loadedClinic) { mutableStateOf(loadedClinic.regNo) }
    var clinicPhone by remember(loadedClinic) { mutableStateOf(loadedClinic.clinicPhone) }
    var clinicAddress by remember(loadedClinic) { mutableStateOf(loadedClinic.clinicAddress) }
    var isEditingClinic by remember { mutableStateOf(false) }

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

        // Clinic & Prescription Header Card (used in 1-Page Rx PDF & WhatsApp Rx)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), isDark = isDark, shape = RoundedCornerShape(14.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Clinic & Rx Header",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = textColor
                            )
                            Text(
                                text = "Printed on 1-Page Rx PDF & WhatsApp prescriptions",
                                fontSize = 11.5.sp,
                                color = subtextColor
                            )
                        }
                        if (!isEditingClinic) {
                            IconButton(
                                onClick = { isEditingClinic = true },
                                modifier = Modifier.size(32.dp).testTag("btn_edit_clinic_profile")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Clinic", tint = subtextColor, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (!isEditingClinic) {
                        val summaryClinic = clinicName.ifBlank { "RootChart Homoeopathic Clinic (Default)" }
                        val summarySub = listOf(clinicQualification, clinicRegNo.takeIf { it.isNotBlank() }?.let { "Reg: $it" }, clinicPhone)
                            .filterNotNull()
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        Text(
                            text = summaryClinic,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) TerracottaLight else TerracottaPrimary
                        )
                        if (summarySub.isNotBlank()) {
                            Text(text = summarySub, fontSize = 12.sp, color = textColor)
                        }
                        if (clinicAddress.isNotBlank()) {
                            Text(text = clinicAddress, fontSize = 11.5.sp, color = subtextColor)
                        }
                    } else {
                        OutlinedTextField(
                            value = clinicName,
                            onValueChange = { clinicName = it },
                            label = { Text("Clinic Name", fontSize = 12.sp) },
                            placeholder = { Text("e.g. Aarogya Homoeopathic Clinic", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = clinicQualification,
                                onValueChange = { clinicQualification = it },
                                label = { Text("Degree", fontSize = 12.sp) },
                                placeholder = { Text("BHMS, MD", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = clinicRegNo,
                                onValueChange = { clinicRegNo = it },
                                label = { Text("Reg. No.", fontSize = 12.sp) },
                                placeholder = { Text("Reg #", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = clinicPhone,
                            onValueChange = { clinicPhone = it },
                            label = { Text("Clinic Contact No.", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = clinicAddress,
                            onValueChange = { clinicAddress = it },
                            label = { Text("Clinic Address", fontSize = 12.sp) },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { isEditingClinic = false }) {
                                Text("Cancel", color = subtextColor)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    ClinicProfileStore.save(
                                        context,
                                        userProfile.workspaceId,
                                        ClinicProfileDetails(
                                            qualification = clinicQualification,
                                            clinicName = clinicName,
                                            regNo = clinicRegNo,
                                            clinicPhone = clinicPhone,
                                            clinicAddress = clinicAddress
                                        )
                                    )
                                    isEditingClinic = false
                                    Toast.makeText(context, "Clinic header saved", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("btn_save_clinic_profile")
                            ) {
                                Text("Save Clinic", fontSize = 12.sp, color = Color.White)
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
                        text = "Cases stay linked to \"$currentClinicianName\".",
                        fontSize = 12.sp,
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
                        text = "Cases remain saved under \"$currentClinicianName\".",
                        fontSize = 12.5.sp,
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
