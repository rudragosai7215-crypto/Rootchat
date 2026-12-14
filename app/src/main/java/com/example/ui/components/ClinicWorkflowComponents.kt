package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CaseAttachment
import com.example.data.CaseEntity
import com.example.data.CasePhotoStorage
import com.example.data.ClinicProfileStore
import com.example.data.ClinicalFormData
import com.example.data.KentObservationsCatalog
import com.example.data.PatientHistoryHelper
import com.example.data.PdfExporter
import com.example.data.RepertoryRepository
import com.example.data.WhatsAppShareHelper
import com.example.ui.screens.caseflow.IosGroupedBox
import com.example.ui.screens.caseflow.IosHairlineDivider
import com.example.ui.screens.caseflow.IosSectionHeader
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBgBase
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightBgBase
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaseAttachmentsSection(
    caseId: String,
    attachments: List<CaseAttachment>,
    onAttachmentsChanged: (List<CaseAttachment>) -> Unit,
    isDark: Boolean,
    defaultCategory: String = "Skin / Lesion",
    defaultStage: String = "Before"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    var selectedCategory by remember(defaultCategory) { mutableStateOf(defaultCategory) }
    var selectedStage by remember(defaultStage) { mutableStateOf(defaultStage) }
    var draftNote by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var zoomingAttachment by remember { mutableStateOf<CaseAttachment?>(null) }
    var showCompareDialog by remember { mutableStateOf(false) }

    fun ingestUri(uri: Uri) {
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                CasePhotoStorage.saveUriToCaseStorage(context, uri, caseId)
            }
            if (savedPath != null) {
                val item = CaseAttachment(
                    filePath = savedPath,
                    category = selectedCategory,
                    stage = selectedStage,
                    note = draftNote.trim(),
                    capturedDate = KentObservationsCatalog.todayDateFormatted()
                )
                onAttachmentsChanged(attachments + item)
                draftNote = ""
            } else {
                Toast.makeText(context, "Unable to save selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) ingestUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            ingestUri(uri)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IosSectionHeader(
            title = "Clinical Photos & Lab Reports",
            trailingText = "${attachments.size} attached",
            isDark = isDark
        )
        IosGroupedBox(isDark = isDark) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category & Stage selectors
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CaseAttachment.CATEGORIES.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, if (active) accent else borderColor, RoundedCornerShape(8.dp))
                                .clickable { selectedCategory = cat },
                            color = if (active) accent.copy(alpha = 0.13f) else pillBg
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) accent else textColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CaseAttachment.STAGES.forEach { stage ->
                        val active = selectedStage == stage
                        val stColor = if (stage == "Follow-up") accentSage else accent
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(0.8.dp, if (active) stColor else borderColor, RoundedCornerShape(999.dp))
                                .clickable { selectedStage = stage },
                            color = if (active) stColor.copy(alpha = 0.14f) else Color.Transparent
                        ) {
                            Text(
                                text = stage,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) stColor else subtextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { draftNote = it },
                    placeholder = { Text("Optional caption (e.g. Left forearm patch / Serum IgE)", fontSize = 12.sp, color = subtextColor) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = borderColor,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val uri = CasePhotoStorage.createTempCameraUri(context)
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Camera unavailable: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("btn_attach_camera")
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                    }

                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("btn_attach_gallery")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery / Report", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                    }
                }

                if (attachments.isNotEmpty()) {
                    if (attachments.size >= 2) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.8.dp, accentSage.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .clickable { showCompareDialog = true },
                            color = accentSage.copy(alpha = 0.11f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Compare, contentDescription = null, tint = accentSage, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "Before vs After Side-by-Side Compare",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentSage
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        attachments.forEach { item ->
                            AttachmentThumbnailCard(
                                item = item,
                                isDark = isDark,
                                onClick = { zoomingAttachment = item },
                                onDelete = {
                                    CasePhotoStorage.deleteFileQuietly(item.filePath)
                                    onAttachmentsChanged(attachments.filterNot { it.id == item.id })
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    zoomingAttachment?.let { target ->
        ZoomablePhotoDialog(
            attachment = target,
            isDark = isDark,
            onDismiss = { zoomingAttachment = null },
            onDelete = {
                CasePhotoStorage.deleteFileQuietly(target.filePath)
                onAttachmentsChanged(attachments.filterNot { it.id == target.id })
                zoomingAttachment = null
            }
        )
    }

    if (showCompareDialog && attachments.size >= 2) {
        BeforeAfterCompareDialog(
            attachments = attachments,
            isDark = isDark,
            onDismiss = { showCompareDialog = false }
        )
    }
}

@Composable
fun AttachmentThumbnailCard(
    item: CaseAttachment,
    isDark: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val cardBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    var bmp by remember(item.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.filePath) {
        bmp = withContext(Dispatchers.IO) { CasePhotoStorage.decodeScaledBitmap(item.filePath, 400) }
    }

    Surface(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(11.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        color = cardBg
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
                    .background(if (isDark) Color(0xFF141416) else Color(0xFFEAEAF0))
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp!!.asImageBitmap(),
                        contentDescription = item.category,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.stage,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.stage == "Follow-up") accentSage else Color.White
                    )
                }
                if (onDelete != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(
                    text = item.note.ifBlank { item.category },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.capturedDate.ifBlank { item.category },
                    fontSize = 10.sp,
                    color = subtextColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ZoomablePhotoDialog(
    attachment: CaseAttachment,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var bmp by remember(attachment.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(attachment.filePath) {
        bmp = withContext(Dispatchers.IO) { CasePhotoStorage.decodeScaledBitmap(attachment.filePath, 1400) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${attachment.stage} · ${attachment.category}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = listOf(attachment.capturedDate, attachment.note).filter { it.isNotBlank() }.joinToString(" · "),
                            fontSize = 11.5.sp,
                            color = Color(0xFFB0B0B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        if (onDelete != null) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFF87171))
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                                scale = newScale
                                offset = if (newScale > 1f) offset + pan else Offset.Zero
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp!!.asImageBitmap(),
                            contentDescription = attachment.category,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    } else {
                        Text("Unable to load photo", color = Color(0xFFB0B0B8), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun BeforeAfterCompareDialog(
    attachments: List<CaseAttachment>,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val bg = if (isDark) DarkBgBase else LightBgBase
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val defaultLeft = remember(attachments) {
        attachments.firstOrNull { it.stage == "Before" } ?: attachments.first()
    }
    val defaultRight = remember(attachments) {
        attachments.lastOrNull { it.stage == "Follow-up" && it.id != defaultLeft.id }
            ?: attachments.lastOrNull { it.id != defaultLeft.id }
            ?: attachments.last()
    }
    var leftAtt by remember { mutableStateOf(defaultLeft) }
    var rightAtt by remember { mutableStateOf(defaultRight) }

    var leftBmp by remember(leftAtt.filePath) { mutableStateOf<Bitmap?>(null) }
    var rightBmp by remember(rightAtt.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(leftAtt.filePath) {
        leftBmp = withContext(Dispatchers.IO) { CasePhotoStorage.decodeScaledBitmap(leftAtt.filePath, 900) }
    }
    LaunchedEffect(rightAtt.filePath) {
        rightBmp = withContext(Dispatchers.IO) { CasePhotoStorage.decodeScaledBitmap(rightAtt.filePath, 900) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(18.dp))
                .border(0.9.dp, borderColor, RoundedCornerShape(18.dp)),
            color = bg
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Before vs After Comparison",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = textColor
                        )
                        Text(
                            text = "Compare clinical lesion or report progress",
                            fontSize = 11.5.sp,
                            color = subtextColor
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = subtextColor)
                    }
                }

                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        Triple("BEFORE / LEFT", leftAtt, accent) to { next: CaseAttachment -> leftAtt = next },
                        Triple("AFTER / RIGHT", rightAtt, accentSage) to { next: CaseAttachment -> rightAtt = next }
                    ).forEach { (meta, onPick) ->
                        val (label, att, col) = meta
                        val bmp = if (label.startsWith("BEFORE")) leftBmp else rightBmp
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, col.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                            color = cardBg
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(col.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = col)
                                    if (attachments.size > 2) {
                                        Text(
                                            text = "Switch",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = col,
                                            modifier = Modifier.clickable {
                                                val idx = attachments.indexOfFirst { it.id == att.id }
                                                val next = attachments[(idx + 1) % attachments.size]
                                                onPick(next)
                                            }
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(4.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(att.note.ifBlank { att.category }, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(att.capturedDate, fontSize = 10.sp, color = subtextColor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PatientHistoryDialog(
    patientName: String,
    patientPhone: String,
    visits: List<CaseEntity>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onOpenCase: (String) -> Unit
) {
    val bg = if (isDark) DarkBgBase else LightBgBase
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary

    val orderedVisits = remember(visits) { visits.sortedByDescending { it.dateModified } }
    val latest = orderedVisits.firstOrNull()
    val allPhotos = remember(orderedVisits) {
        orderedVisits.flatMap { c -> ClinicalFormData.fromCaseEntity(c).attachments }
    }
    var zoomingPhoto by remember { mutableStateOf<CaseAttachment?>(null) }
    var showPhotoCompare by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(18.dp))
                .border(0.9.dp, borderColor, RoundedCornerShape(18.dp)),
            color = bg
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
                        }
                        Column {
                            Text(
                                text = patientName.ifBlank { "Patient History" },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                patientPhone.takeIf { it.isNotBlank() },
                                listOfNotNull(latest?.patientAge?.takeIf { it.isNotBlank() }, latest?.patientGender?.takeIf { it.isNotBlank() })
                                    .joinToString("/").takeIf { it.isNotBlank() },
                                "${orderedVisits.size} visit${if (orderedVisits.size == 1) "" else "s"}"
                            ).joinToString(" · ")
                            Text(meta, fontSize = 11.5.sp, color = subtextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = subtextColor)
                    }
                }

                if (allPhotos.isNotEmpty()) {
                    IosGroupedBox(isDark = isDark) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Photos & Labs Across Visits (${allPhotos.size})", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = subtextColor)
                                if (allPhotos.size >= 2) {
                                    Text(
                                        text = "Compare",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentSage,
                                        modifier = Modifier.clickable { showPhotoCompare = true }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                allPhotos.forEach { att ->
                                    AttachmentThumbnailCard(
                                        item = att,
                                        isDark = isDark,
                                        onClick = { zoomingPhoto = att },
                                        onDelete = null
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    itemsIndexed(orderedVisits, key = { _, c -> c.id }) { idx, c ->
                        val form = remember(c.id, c.dateModified) { ClinicalFormData.fromCaseEntity(c) }
                        val isAcute = c.caseType.equals("ACUTE", ignoreCase = true)
                        val typeColor = if (isAcute) accent else accentSage
                        val rxLabel = listOf(
                            c.prescribedRemedyFullName.ifBlank { c.prescribedRemedy },
                            c.potency
                        ).filter { it.isNotBlank() }.joinToString(" ")
                        val summary = form.finalDiagnosis.ifBlank { form.provisionalDiagnosis }
                            .ifBlank { ClinicalFormData.formatChiefComplaintSummary(c) }
                            .ifBlank { "Consultation" }
                        val lastObs = form.followUpVisits.lastOrNull()?.let { fv ->
                            KentObservationsCatalog.getById(fv.kentObservationId)?.title
                        }

                        IosGroupedBox(isDark = isDark) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onOpenCase(c.id)
                                    }
                                    .padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(typeColor.copy(alpha = 0.14f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(if (isAcute) "Acute" else "Chronic", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = typeColor)
                                        }
                                        Text(c.caseDate.ifBlank { "Visit #${orderedVisits.size - idx}" }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                                    }
                                    Text("Open →", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = accent)
                                }
                                Text(summary, fontSize = 12.5.sp, color = textColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (rxLabel.isNotBlank()) {
                                    Text(
                                        text = "Rx: $rxLabel" + if (c.dose.isNotBlank()) " · ${c.dose}" else "",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                }
                                if (!lastObs.isNullOrBlank()) {
                                    Text("Follow-up: $lastObs", fontSize = 11.sp, color = accentSage)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomingPhoto?.let { att ->
        ZoomablePhotoDialog(attachment = att, isDark = isDark, onDismiss = { zoomingPhoto = null })
    }
    if (showPhotoCompare && allPhotos.size >= 2) {
        BeforeAfterCompareDialog(attachments = allPhotos, isDark = isDark, onDismiss = { showPhotoCompare = false })
    }
}

@Composable
fun PatientRxShareDialog(
    caseEntity: CaseEntity,
    formData: ClinicalFormData,
    repertoryRepository: RepertoryRepository? = null,
    isDark: Boolean,
    isPostCompletion: Boolean = false,
    onPhoneUpdated: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bg = if (isDark) DarkBgBase else LightBgBase
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val accent = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val waGreen = if (isDark) Color(0xFF34D399) else Color(0xFF1F8A4C)

    val clinicDetails = remember(caseEntity.workspaceId) {
        ClinicProfileStore.load(context, caseEntity.workspaceId)
    }
    var phoneInput by remember(caseEntity.id, formData.phone) {
        mutableStateOf(WhatsAppShareHelper.extractPhoneCandidate(formData, caseEntity))
    }

    val remDisplay = listOf(
        formData.prescribedRemedyFullName.ifBlank { caseEntity.prescribedRemedyFullName }
            .ifBlank { formData.prescribedRemedy.ifBlank { caseEntity.prescribedRemedy } },
        formData.potency.ifBlank { caseEntity.potency }
    ).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "No remedy selected yet" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(18.dp))
                .border(0.9.dp, borderColor, RoundedCornerShape(18.dp)),
            color = bg
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPostCompletion) "Case Saved & Completed" else "Patient Rx & Share",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = textColor
                        )
                        Text(
                            text = "Send prescription directly to patient's WhatsApp or export PDF",
                            fontSize = 11.5.sp,
                            color = subtextColor
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = subtextColor)
                    }
                }

                // Rx Preview Card
                IosGroupedBox(isDark = isDark) {
                    Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formData.name.ifBlank { caseEntity.patientName }.ifBlank { "Patient" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = formData.date.ifBlank { caseEntity.caseDate },
                                fontSize = 11.sp,
                                color = subtextColor
                            )
                        }
                        Text(text = "Rx: $remDisplay", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = accent)
                        val dosage = listOf(formData.dose.ifBlank { caseEntity.dose }, formData.repetition.ifBlank { caseEntity.repetition })
                            .filter { it.isNotBlank() }.joinToString(" · ")
                        if (dosage.isNotBlank()) {
                            Text(text = "Dosage: $dosage", fontSize = 12.sp, color = subtextColor)
                        }
                        val nextDate = formData.followUpDate.ifBlank { caseEntity.followUpDate }
                        if (nextDate.isNotBlank()) {
                            Text(text = "Next Follow-up: $nextDate", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = accentSage)
                        }
                    }
                }

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it
                        onPhoneUpdated?.invoke(it)
                    },
                    label = { Text("Patient WhatsApp / Phone No.", fontSize = 12.sp) },
                    placeholder = { Text("e.g. 9876543210 or +91...", fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = waGreen,
                        unfocusedBorderColor = borderColor,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_share_whatsapp_phone")
                )

                // Direct Free WhatsApp Text Rx Button
                Button(
                    onClick = {
                        val effectiveForm = formData.copy(phone = phoneInput.trim())
                        val msg = WhatsAppShareHelper.buildPatientRxWhatsAppText(
                            caseEntity = caseEntity,
                            form = effectiveForm,
                            clinicDetails = clinicDetails,
                            clinicianName = caseEntity.clinicianName
                        )
                        WhatsAppShareHelper.openWhatsAppChat(context, phoneInput, msg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = waGreen),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("btn_share_whatsapp_direct")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (phoneInput.isNotBlank()) "WhatsApp Rx to ${phoneInput.trim()}" else "WhatsApp Patient Rx",
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val effectiveForm = formData.copy(phone = phoneInput.trim())
                            val pdf = PdfExporter.exportPatientRxPdf(context, caseEntity, effectiveForm, clinicDetails)
                            if (pdf != null) PdfExporter.sharePdfToWhatsApp(context, pdf)
                        },
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("btn_share_1page_rx_pdf")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("1-Page Rx PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val rubrics = RepertoryRepository.parseSelectedRubrics(caseEntity.selectedRubricsJson)
                                val scores = repertoryRepository?.computeRepertorization(rubrics) ?: emptyList()
                                val file = PdfExporter.exportCaseToPdf(context, caseEntity, rubrics, scores)
                                if (file != null) PdfExporter.sharePdf(context, file)
                            }
                        },
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("btn_share_full_dossier_pdf")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = accentSage, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Full Case PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1)
                    }
                }

                if (isPostCompletion) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Done", color = accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
