package com.example.ui.screens.materiamedica

import android.content.Intent
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AtlasTagStyle
import com.example.data.MateriaMedicaRepository
import com.example.data.VisualAtlasStore
import com.example.data.VisualMateriaMedicaCatalog
import com.example.data.VisualRemedyEntry
import com.example.ui.screens.caseflow.IosSegmentedControl
import com.example.ui.theme.CreamIvoryMuted
import com.example.ui.theme.CreamIvorySubtle
import com.example.ui.theme.CreamIvoryText
import com.example.ui.theme.DarkBrownMuted
import com.example.ui.theme.DarkBrownSubtle
import com.example.ui.theme.DarkBrownText
import com.example.ui.theme.DarkGlassBorder
import com.example.ui.theme.DarkGlassSurface
import com.example.ui.theme.DarkGlassSurfaceVariant
import com.example.ui.theme.EditorialDividerDark
import com.example.ui.theme.EditorialDividerLight
import com.example.ui.theme.GlassBackgroundScaffold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightGlassBorder
import com.example.ui.theme.LightGlassSurface
import com.example.ui.theme.LightGlassSurfaceVariant
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.SageGreenPrimary
import com.example.ui.theme.TABULAR_NUMS
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualMateriaMedicaScreen(
    isDark: Boolean,
    onClose: () -> Unit,
    entry: VisualRemedyEntry = VisualMateriaMedicaCatalog.SABINA_DEMO,
    materiaMedicaRepository: MateriaMedicaRepository? = null,
    onStartCaseWithRemedy: ((caseType: String, abbrev: String, fullName: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val textColor = if (isDark) CreamIvoryText else DarkBrownText
    val subtextColor = if (isDark) CreamIvoryMuted else DarkBrownMuted
    val subtleColor = if (isDark) CreamIvorySubtle else DarkBrownSubtle
    val cardBg = if (isDark) DarkGlassSurface else LightGlassSurface
    val pillBg = if (isDark) DarkGlassSurfaceVariant else LightGlassSurfaceVariant
    val borderColor = if (isDark) DarkGlassBorder else LightGlassBorder
    val dividerColor = if (isDark) EditorialDividerDark else EditorialDividerLight
    val accentTerracotta = if (isDark) TerracottaLight else TerracottaPrimary
    val accentSage = if (isDark) SageGreenLight else SageGreenPrimary
    val amberColor = if (isDark) Color(0xFFE0A854) else Color(0xFF9E6716)

    // Persistent State (Bookmark, 4 OPD Checks, Margin Note)
    var isBookmarked by remember(entry.key) {
        mutableStateOf(VisualAtlasStore.isBookmarked(context, entry.key))
    }
    var checkedQuestions by remember(entry.key) {
        mutableStateOf(VisualAtlasStore.getCheckedQuestionIndices(context, entry.key))
    }
    var marginNote by remember(entry.key) {
        mutableStateOf(VisualAtlasStore.getMarginNote(context, entry.key))
    }
    var noteSavedStatus by remember { mutableStateOf("Saved locally on device") }

    // Screen & UI Controls
    var appModeIndex by remember { mutableIntStateOf(0) } // 0 = Clinic, 1 = Exam
    var showShareDialog by remember { mutableStateOf(false) }
    var isVideoMode by remember { mutableStateOf(false) }
    var showPins by remember { mutableStateOf(true) }
    var activePinId by remember { mutableIntStateOf(entry.pins.getOrNull(2)?.id ?: 1) }

    // Collapsible sections (compact by default per V5 layout)
    var particularsExpanded by remember { mutableStateOf(false) }
    var storyExpanded by remember { mutableStateOf(false) }
    var selectedRegionIdx by remember { mutableIntStateOf(0) }
    var selectedDiffIdx by remember { mutableIntStateOf(0) }
    var mcqSelections by remember(entry.key) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var viewingRelatedAbbrev by remember { mutableStateOf<String?>(null) }
    var showCaseTypeChoice by remember { mutableStateOf(false) }

    // MediaPlayer State (Clinic safe: muted by default)
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(true) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var totalDurMs by remember { mutableLongStateOf(entry.durationMs) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaPlayer?.stop()
            } catch (_: Exception) {}
            try {
                mediaPlayer?.release()
            } catch (_: Exception) {}
            mediaPlayer = null
        }
    }

    LaunchedEffect(isVideoMode) {
        if (!isVideoMode) {
            isPlaying = false
            try {
                mediaPlayer?.pause()
            } catch (_: Exception) {}
        }
    }

    // 60ms exact whisper-aligned pin sync ticker
    LaunchedEffect(isVideoMode, isPlaying, mediaPlayer) {
        while (isVideoMode && isPlaying) {
            val mp = mediaPlayer
            if (mp != null) {
                val pos = try {
                    mp.currentPosition.toLong().coerceAtLeast(0L)
                } catch (_: Exception) {
                    currentPosMs
                }
                val dur = try {
                    mp.duration.toLong().takeIf { it > 0L } ?: entry.durationMs
                } catch (_: Exception) {
                    entry.durationMs
                }
                currentPosMs = pos
                totalDurMs = dur

                var matchedPin = entry.pins.first().id
                for (pin in entry.pins) {
                    if (pos >= pin.startMs) matchedPin = pin.id
                }
                if (matchedPin != activePinId) {
                    activePinId = matchedPin
                }
            }
            delay(60L)
        }
    }

    fun seekToMs(ms: Long) {
        val mp = mediaPlayer ?: return
        val clamped = ms.coerceIn(0L, totalDurMs.coerceAtLeast(1L))
        currentPosMs = clamped
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mp.seekTo(clamped, MediaPlayer.SEEK_CLOSEST)
            } else {
                mp.seekTo(clamped.toInt())
            }
            if (!mp.isPlaying) {
                mp.start()
                isPlaying = true
            }
        } catch (_: Exception) {}
    }

    val activePin = remember(activePinId, entry.pins) {
        entry.pins.firstOrNull { it.id == activePinId } ?: entry.pins.first()
    }
    val regionKeys = remember(entry.particularsByRegion) { entry.particularsByRegion.keys.toList() }

    GlassBackgroundScaffold(isDark = isDark) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top Bar (Clean Option 2: Remedy Title ONLY, no duplicate abbreviation pill)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("btn_close_visual_mm")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textColor
                        )
                    }
                    Text(
                        text = entry.name,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.35).sp,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = !isBookmarked
                            isBookmarked = next
                            VisualAtlasStore.setBookmarked(context, entry.key, next)
                            Toast.makeText(
                                context,
                                if (next) "${entry.name} bookmarked" else "Bookmark removed",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("btn_bookmark_visual_mm")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) accentTerracotta else textColor
                        )
                    }
                    IconButton(
                        onClick = { showShareDialog = true },
                        modifier = Modifier.testTag("btn_share_visual_mm")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Summary",
                            tint = textColor
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Book Badge + Clinic | Exam Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ROOTCHART MATERIA MEDICA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = subtextColor
                    )
                    IosSegmentedControl(
                        options = listOf("Clinic", "Exam"),
                        selectedIndex = appModeIndex,
                        onSelect = { appModeIndex = it },
                        isDark = isDark,
                        modifier = Modifier.width(142.dp)
                    )
                }

                // Clean Structured Metadata Card (Option 2: Botanical, Common Name, Family, Prover)
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    entry.metadataRows.forEachIndexed { idx, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = subtextColor
                            )
                            Text(
                                text = row.value,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                textAlign = TextAlign.End
                            )
                        }
                        if (idx < entry.metadataRows.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entry.tags.forEach { tag ->
                            val bg = when (tag.style) {
                                AtlasTagStyle.ACCENT -> accentTerracotta.copy(alpha = 0.13f)
                                AtlasTagStyle.SAGE -> accentSage.copy(alpha = 0.13f)
                                AtlasTagStyle.NEUTRAL -> pillBg
                            }
                            val fg = when (tag.style) {
                                AtlasTagStyle.ACCENT -> accentTerracotta
                                AtlasTagStyle.SAGE -> accentSage
                                AtlasTagStyle.NEUTRAL -> textColor
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(bg)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = tag.text,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentTerracotta.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = androidx.compose.ui.text.buildAnnotatedString {
                                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = accentTerracotta))
                                append("Memory Hook: ")
                                pop()
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = textColor))
                                append(entry.memoryHook)
                                pop()
                            },
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(9.dp))

                    Text(
                        text = "In OPD Chair: ${entry.opdChairCue}",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = subtextColor
                    )
                }

                // Exam Focus Card (visible in Exam Mode)
                AnimatedVisibility(visible = appModeIndex == 1) {
                    AtlasCard(
                        cardBg = cardBg,
                        borderColor = amberColor.copy(alpha = 0.7f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(amberColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Exam Focus",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = amberColor
                                )
                            }
                            Text(
                                text = "Viva Traps, 3-Mark Rubrics & MCQs",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        entry.examTraps.forEachIndexed { idx, trap ->
                            BulletPointRow(
                                label = trap.label,
                                detail = trap.detail,
                                dotColor = accentTerracotta,
                                textColor = textColor,
                                subtextColor = subtextColor
                            )
                            if (idx < entry.examTraps.lastIndex) {
                                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                            }
                        }
                        if (entry.keyKentRubrics.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "3-Mark Kent Rubrics",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = amberColor
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                entry.keyKentRubrics.forEach { rubric ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(pillBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = rubric,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor
                                        )
                                    }
                                }
                            }
                        }
                        if (entry.examMcqs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Quick Self-Test (Tap to answer)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = amberColor
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            entry.examMcqs.forEachIndexed { qIdx, mcq ->
                                val chosen = mcqSelections[qIdx]
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = if (qIdx < entry.examMcqs.lastIndex) 8.dp else 0.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .border(0.8.dp, borderColor, RoundedCornerShape(11.dp))
                                        .background(pillBg)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${qIdx + 1}. ${mcq.question}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor
                                    )
                                    mcq.options.forEachIndexed { oIdx, optText ->
                                        val isPicked = chosen == oIdx
                                        val isCorrect = oIdx == mcq.correctIndex
                                        val optBg = when {
                                            chosen == null -> cardBg
                                            isPicked && isCorrect -> accentSage.copy(alpha = 0.16f)
                                            isPicked && !isCorrect -> accentTerracotta.copy(alpha = 0.16f)
                                            chosen != null && isCorrect -> accentSage.copy(alpha = 0.10f)
                                            else -> cardBg
                                        }
                                        val optBorder = when {
                                            chosen == null -> borderColor
                                            isPicked && isCorrect -> accentSage
                                            isPicked && !isCorrect -> accentTerracotta
                                            chosen != null && isCorrect -> accentSage.copy(alpha = 0.5f)
                                            else -> borderColor
                                        }
                                        val optFg = when {
                                            chosen != null && isCorrect -> accentSage
                                            isPicked && !isCorrect -> accentTerracotta
                                            else -> textColor
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(0.8.dp, optBorder, RoundedCornerShape(8.dp))
                                                .background(optBg)
                                                .clickable { mcqSelections = mcqSelections + (qIdx to oIdx) }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = "${('A' + oIdx)}) $optText",
                                                fontSize = 12.sp,
                                                fontWeight = if (isPicked || (chosen != null && isCorrect)) FontWeight.SemiBold else FontWeight.Normal,
                                                color = optFg
                                            )
                                        }
                                    }
                                    if (chosen != null) {
                                        Text(
                                            text = mcq.explanation,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                            color = subtextColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Center Compact Portrait <-> 15s Flow Motion Card
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IosSegmentedControl(
                            options = listOf("Photo", "Motion · 15s"),
                            selectedIndex = if (isVideoMode) 1 else 0,
                            onSelect = { idx -> isVideoMode = (idx == 1) },
                            isDark = isDark,
                            accentSelectedText = true,
                            testTags = listOf("atlas_mode_photo", "atlas_mode_video"),
                            modifier = Modifier.width(205.dp)
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(0.8.dp, borderColor, RoundedCornerShape(999.dp))
                                .background(pillBg)
                                .clickable { showPins = !showPins }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (showPins) "Pins: On" else "Pins: Off",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Centered Compact 78% Width Frame (preserving 100% pin accuracy)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .widthIn(max = 300.dp)
                                .aspectRatio(576f / 836f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(0.8.dp, borderColor, RoundedCornerShape(14.dp))
                                .background(Color(0xFFF6F4EF))
                        ) {
                            val boxW = constraints.maxWidth
                            val boxH = constraints.maxHeight

                            if (!isVideoMode) {
                                Image(
                                    painter = painterResource(id = R.drawable.sabina_poster),
                                    contentDescription = "${entry.name} Clinical Atlas Portrait",
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AndroidView(
                                    modifier = Modifier.fillMaxSize(),
                                    factory = { ctx ->
                                        TextureView(ctx).apply {
                                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                                private var destroyed = false
                                                private var activeSurface: Surface? = null
                                                private var localPlayer: MediaPlayer? = null

                                                override fun onSurfaceTextureAvailable(
                                                    surfaceTexture: SurfaceTexture,
                                                    width: Int,
                                                    height: Int
                                                ) {
                                                    destroyed = false
                                                    val surface = Surface(surfaceTexture)
                                                    activeSurface = surface
                                                    try {
                                                        mediaPlayer?.release()
                                                    } catch (_: Exception) {}
                                                    val mp = MediaPlayer()
                                                    localPlayer = mp
                                                    mediaPlayer = mp
                                                    try {
                                                        mp.setOnErrorListener { _, _, _ ->
                                                            isPlaying = false
                                                            true
                                                        }
                                                        val uri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.sabina_motion}")
                                                        mp.setDataSource(ctx, uri)
                                                        mp.setSurface(surface)
                                                        mp.isLooping = true
                                                        mp.setOnPreparedListener { prepared ->
                                                            if (destroyed || localPlayer !== prepared || !isVideoMode) {
                                                                try {
                                                                    prepared.release()
                                                                } catch (_: Exception) {}
                                                                return@setOnPreparedListener
                                                            }
                                                            try {
                                                                val vol = if (isMuted) 0f else 1f
                                                                prepared.setVolume(vol, vol)
                                                                try {
                                                                    prepared.playbackParams = prepared.playbackParams.setSpeed(playbackSpeed)
                                                                } catch (_: Exception) {}
                                                                totalDurMs = prepared.duration.toLong().takeIf { it > 0L } ?: entry.durationMs
                                                                prepared.start()
                                                                isPlaying = true
                                                            } catch (_: Exception) {
                                                                isPlaying = false
                                                            }
                                                        }
                                                        mp.prepareAsync()
                                                    } catch (_: Exception) {
                                                        isPlaying = false
                                                    }
                                                }

                                                override fun onSurfaceTextureSizeChanged(
                                                    surface: SurfaceTexture,
                                                    width: Int,
                                                    height: Int
                                                ) {}

                                                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                                    destroyed = true
                                                    isPlaying = false
                                                    val mp = localPlayer ?: mediaPlayer
                                                    localPlayer = null
                                                    mediaPlayer = null
                                                    try {
                                                        mp?.setSurface(null)
                                                    } catch (_: Exception) {}
                                                    try {
                                                        mp?.stop()
                                                    } catch (_: Exception) {}
                                                    try {
                                                        mp?.release()
                                                    } catch (_: Exception) {}
                                                    try {
                                                        activeSurface?.release()
                                                    } catch (_: Exception) {}
                                                    activeSurface = null
                                                    return true
                                                }

                                                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                                            }
                                        }
                                    }
                                )
                            }

                            // Numbered Floating Hotspot Pins 1..5
                            if (showPins) {
                                entry.pins.forEach { pin ->
                                    val isSel = pin.id == activePinId
                                    val pinSize = if (isSel) 26.dp else 22.dp
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                val px = (boxW * pin.xPercent).roundToInt()
                                                val py = (boxH * pin.yPercent).roundToInt()
                                                val half = with(density) { (pinSize / 2).roundToPx() }
                                                IntOffset(px - half, py - half)
                                            }
                                            .size(pinSize)
                                            .clip(CircleShape)
                                            .border(2.dp, Color.White, CircleShape)
                                            .background(if (isSel) accentTerracotta else Color(0xD81C1917))
                                            .clickable {
                                                activePinId = pin.id
                                                if (isVideoMode) seekToMs(pin.startMs)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = pin.id.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Minimal Apple Single-Row Player Bar (Only when Motion is active)
                    AnimatedVisibility(visible = isVideoMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Play / Pause Circle
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .border(0.8.dp, borderColor, CircleShape)
                                        .background(pillBg)
                                        .clickable {
                                            val mp = mediaPlayer ?: return@clickable
                                            try {
                                                if (mp.isPlaying) {
                                                    mp.pause()
                                                    isPlaying = false
                                                } else {
                                                    mp.start()
                                                    isPlaying = true
                                                }
                                            } catch (_: Exception) {}
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = textColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Interactive Thin 3dp Scrubber Line + Thumb Dot (Tap OR Drag to Seek)
                                val progress = (currentPosMs.toFloat() / totalDurMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                                var scrubberWidthPx by remember { mutableFloatStateOf(1f) }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                        .onSizeChanged { sz ->
                                            scrubberWidthPx = sz.width.toFloat().coerceAtLeast(1f)
                                        }
                                        .pointerInput(totalDurMs) {
                                            detectTapGestures { offset ->
                                                val ratio = (offset.x / scrubberWidthPx).coerceIn(0f, 1f)
                                                seekToMs((ratio * totalDurMs).toLong())
                                            }
                                        }
                                        .pointerInput(totalDurMs) {
                                            detectHorizontalDragGestures { change, _ ->
                                                change.consume()
                                                val ratio = (change.position.x / scrubberWidthPx).coerceIn(0f, 1f)
                                                seekToMs((ratio * totalDurMs).toLong())
                                            }
                                        },
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(pillBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(accentTerracotta)
                                        )
                                    }
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val thumbX = (maxWidth - 10.dp) * progress
                                        Box(
                                            modifier = Modifier
                                                .offset(x = thumbX)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(accentTerracotta)
                                        )
                                    }
                                }

                                // Tabular Seconds Label
                                val sec = (currentPosMs / 1000L).coerceAtLeast(0L)
                                Text(
                                    text = "0:${sec.toString().padStart(2, '0')}",
                                    style = androidx.compose.ui.text.TextStyle(
                                        fontFeatureSettings = TABULAR_NUMS,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = subtextColor
                                    ),
                                    modifier = Modifier.width(32.dp),
                                    textAlign = TextAlign.End
                                )

                                // Speaker Toggle Circle (OPD Safe Muted Default)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .border(
                                            0.8.dp,
                                            if (isMuted) borderColor else accentSage.copy(alpha = 0.5f),
                                            CircleShape
                                        )
                                        .background(if (isMuted) pillBg else accentSage.copy(alpha = 0.14f))
                                        .clickable {
                                            val nextMuted = !isMuted
                                            isMuted = nextMuted
                                            val vol = if (nextMuted) 0f else 1f
                                            try {
                                                mediaPlayer?.setVolume(vol, vol)
                                            } catch (_: Exception) {}
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isMuted) "Unmute Voice" else "Mute Voice",
                                        tint = if (isMuted) subtleColor else accentSage,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }

                                // Speed Toggle Pill (1x / 1.5x)
                                Box(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .border(0.8.dp, borderColor, RoundedCornerShape(999.dp))
                                        .background(pillBg)
                                        .clickable {
                                            val nextSpeed = if (playbackSpeed == 1f) 1.5f else 1f
                                            playbackSpeed = nextSpeed
                                            try {
                                                mediaPlayer?.let { mp ->
                                                    mp.playbackParams = mp.playbackParams.setSpeed(nextSpeed)
                                                }
                                            } catch (_: Exception) {}
                                        }
                                        .padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (playbackSpeed == 1f) "1x" else "1.5x",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                }
                            }

                            if (isMuted) {
                                Text(
                                    text = "OPD Safe: Muted by default — tap speaker icon for voiceover",
                                    fontSize = 11.sp,
                                    color = subtextColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scrollable Pin Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entry.pins.forEach { pin ->
                            val isSel = pin.id == activePinId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .border(
                                        0.8.dp,
                                        if (isSel) accentTerracotta else borderColor,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .background(if (isSel) accentTerracotta else pillBg)
                                    .clickable {
                                        activePinId = pin.id
                                        if (isVideoMode) seekToMs(pin.startMs)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = pin.chipLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) Color.White else subtextColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(9.dp))

                    Text(
                        text = activePin.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = activePin.description,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = subtextColor
                    )
                }

                // Section 01: 4 Questions to Confirm in OPD + Rule-Out Trap
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    val matchCount = checkedQuestions.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(num = "01", title = "4 Questions to Confirm in OPD", textColor = textColor, pillBg = pillBg, subtextColor = subtextColor)
                        Text(
                            text = if (matchCount >= 3) "$matchCount/4 · Strong" else "$matchCount/4 Matched",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentSage
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        entry.opdQuestions.forEachIndexed { idx, q ->
                            val isChecked = checkedQuestions.contains(idx)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .border(
                                        0.9.dp,
                                        if (isChecked) accentSage else Color.Transparent,
                                        RoundedCornerShape(11.dp)
                                    )
                                    .background(if (isChecked) accentSage.copy(alpha = 0.11f) else pillBg)
                                    .clickable {
                                        val next = if (isChecked) checkedQuestions - idx else checkedQuestions + idx
                                        checkedQuestions = next
                                        VisualAtlasStore.setCheckedQuestionIndices(context, entry.key, next)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .border(
                                            1.4.dp,
                                            if (isChecked) accentSage else subtleColor,
                                            RoundedCornerShape(5.dp)
                                        )
                                        .background(if (isChecked) accentSage else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = q,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(11.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(9.dp))
                    Text(
                        text = "Rule-Out Trap: ${entry.ruleOutTrap}",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = subtextColor
                    )

                    if (onStartCaseWithRemedy != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(accentSage)
                                .clickable { showCaseTypeChoice = true }
                                .padding(vertical = 10.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (matchCount >= 3) {
                                    "✓ Strong Match ($matchCount/4) — Use ${entry.name} in Case"
                                } else {
                                    "✓ Confirm & Use ${entry.name} in Case"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Section 02: Action & Guiding Keynotes
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    SectionHeader(num = "02", title = "Action & Guiding Keynotes", textColor = textColor, pillBg = pillBg, subtextColor = subtextColor)
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillBg)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Pathogenesis: ${entry.pathogenesisSummary}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = textColor
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    entry.guidingKeynotes.forEachIndexed { idx, kn ->
                        BulletPointRow(
                            label = kn.label,
                            detail = kn.detail,
                            dotColor = accentTerracotta,
                            textColor = textColor,
                            subtextColor = subtextColor
                        )
                        if (idx < entry.guidingKeynotes.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                        }
                    }
                }

                // Section 03: Regional Particulars (Collapsible)
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    val rot3 by animateFloatAsState(if (particularsExpanded) 0f else -90f, label = "chev3")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { particularsExpanded = !particularsExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(num = "03", title = "Regional Particulars", textColor = textColor, pillBg = pillBg, subtextColor = subtextColor)
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand or Collapse",
                            tint = subtextColor,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(rot3)
                        )
                    }

                    AnimatedVisibility(visible = particularsExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            IosSegmentedControl(
                                options = regionKeys,
                                selectedIndex = selectedRegionIdx.coerceIn(0, (regionKeys.size - 1).coerceAtLeast(0)),
                                onSelect = { selectedRegionIdx = it },
                                isDark = isDark,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val activeKey = regionKeys.getOrNull(selectedRegionIdx) ?: ""
                            val items = entry.particularsByRegion[activeKey].orEmpty()
                            items.forEachIndexed { idx, item ->
                                BulletPointRow(
                                    label = item.label,
                                    detail = item.detail,
                                    dotColor = accentTerracotta,
                                    textColor = textColor,
                                    subtextColor = subtextColor
                                )
                                if (idx < items.lastIndex) {
                                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                }
                            }
                        }
                    }
                }

                // Section 04: Modalities Contrast Table
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    SectionHeader(num = "04", title = "Modalities (< Worse vs > Better)", textColor = textColor, pillBg = pillBg, subtextColor = subtextColor)
                    Spacer(modifier = Modifier.height(10.dp))
                    ComparisonTable(
                        col1Header = "Factor",
                        col2Header = "< Aggravation",
                        col3Header = "> Amelioration",
                        col2Color = accentTerracotta,
                        col3Color = accentSage,
                        rows = entry.modalityRows.map { Triple(it.factor, it.worse, it.better) },
                        isDark = isDark,
                        borderColor = borderColor,
                        dividerColor = dividerColor,
                        textColor = textColor,
                        subtextColor = subtextColor
                    )
                }

                // Section 05: Differential Table + Posology + Relations
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    SectionHeader(num = "05", title = "Differential & Posology", textColor = textColor, pillBg = pillBg, subtextColor = subtextColor)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entry.differentials.forEachIndexed { idx, diff ->
                            val isSel = idx == selectedDiffIdx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, if (isSel) textColor else borderColor, RoundedCornerShape(8.dp))
                                    .background(if (isSel) textColor else pillBg)
                                    .clickable { selectedDiffIdx = idx }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = diff.chipLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) cardBg else textColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(9.dp))
                    val activeDiff = entry.differentials.getOrNull(selectedDiffIdx) ?: entry.differentials.first()
                    val diffTargetAbbrev = activeDiff.otherAbbrev.takeIf { it.isNotBlank() && materiaMedicaRepository != null }
                    ComparisonTable(
                        col1Header = "Compare",
                        col2Header = entry.name.uppercase(),
                        col3Header = if (diffTargetAbbrev != null) "${activeDiff.otherName} ↗" else activeDiff.otherName,
                        col2Color = textColor,
                        col3Color = accentTerracotta,
                        onCol3HeaderClick = diffTargetAbbrev?.let { abbr -> { viewingRelatedAbbrev = abbr } },
                        rows = activeDiff.rows.map { Triple(it.feature, it.primaryValue, it.otherValue) },
                        isDark = isDark,
                        borderColor = borderColor,
                        dividerColor = dividerColor,
                        textColor = textColor,
                        subtextColor = subtextColor
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(9.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entry.posology.forEach { pos ->
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pos.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pos.detail,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    color = subtextColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(9.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CLINICAL RELATIONS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = subtextColor
                        )
                        if (materiaMedicaRepository != null) {
                            Text(
                                text = "Tap remedy to read",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentTerracotta
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        entry.relationGroups.forEach { grp ->
                            val fg = when (grp.tone) {
                                AtlasTagStyle.SAGE -> accentSage
                                AtlasTagStyle.ACCENT -> accentTerracotta
                                AtlasTagStyle.NEUTRAL -> textColor
                            }
                            val bg = when (grp.tone) {
                                AtlasTagStyle.SAGE -> accentSage.copy(alpha = 0.13f)
                                AtlasTagStyle.ACCENT -> accentTerracotta.copy(alpha = 0.13f)
                                AtlasTagStyle.NEUTRAL -> pillBg
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${grp.label}:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtextColor,
                                    modifier = Modifier
                                        .width(98.dp)
                                        .padding(top = 5.dp)
                                )
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    grp.remedies.forEach { abbr ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .border(0.7.dp, borderColor, RoundedCornerShape(7.dp))
                                                .background(bg)
                                                .clickable(enabled = materiaMedicaRepository != null) {
                                                    viewingRelatedAbbrev = abbr
                                                }
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = abbr,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = fg
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 06: OPD Story & Persistent Margin Note (Collapsible)
                AtlasCard(cardBg = cardBg, borderColor = borderColor) {
                    val rot6 by animateFloatAsState(if (storyExpanded) 0f else -90f, label = "chev6")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { storyExpanded = !storyExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(num = "06", title = "OPD Story & Margin Note", textColor = textColor, pillBg = pillBg, subtextColor = subtextColor)
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand or Collapse",
                            tint = subtextColor,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(rot6)
                        )
                    }

                    AnimatedVisibility(visible = storyExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(
                                text = "Case Vignette: ${entry.opdStory}",
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = subtextColor
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = marginNote,
                                onValueChange = {
                                    marginNote = it
                                    noteSavedStatus = "Unsaved edits"
                                },
                                placeholder = {
                                    Text(
                                        text = "Your personal clinic note / cured case tip for ${entry.name}...",
                                        fontSize = 12.5.sp,
                                        color = subtleColor
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = pillBg,
                                    unfocusedContainerColor = pillBg,
                                    focusedBorderColor = accentTerracotta,
                                    unfocusedBorderColor = borderColor,
                                    focusedTextColor = textColor,
                                    unfocusedTextColor = textColor
                                ),
                                shape = RoundedCornerShape(10.dp),
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = noteSavedStatus,
                                    fontSize = 11.sp,
                                    color = subtextColor
                                )
                                Text(
                                    text = "Save Note",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentTerracotta,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            VisualAtlasStore.saveMarginNote(context, entry.key, marginNote.trim())
                                            noteSavedStatus = "Saved permanently on device"
                                            Toast.makeText(context, "Margin note saved", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 4-Line Study & OPD Share Dialog
    if (showShareDialog) {
        Dialog(
            onDismissRequest = { showShareDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "4-Line Study & OPD Share",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentSage
                        )
                        Text(
                            text = "Done",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTerracotta,
                            modifier = Modifier
                                .clickable { showShareDialog = false }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pillBg)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = entry.shareSummary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = textColor
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Copy Summary",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentSage,
                            modifier = Modifier
                                .clickable {
                                    clipboard.setText(AnnotatedString(entry.shareSummary))
                                    Toast.makeText(context, "4-line summary copied", Toast.LENGTH_SHORT).show()
                                    showShareDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Share...",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTerracotta,
                            modifier = Modifier
                                .clickable {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, entry.shareSummary)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "${entry.name} Summary"))
                                    showShareDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCaseTypeChoice && onStartCaseWithRemedy != null) {
        Dialog(
            onDismissRequest = { showCaseTypeChoice = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Start Case with ${entry.name}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "${entry.name} (${entry.abbreviation}) will be pre-selected in the case prescription sheet.",
                        fontSize = 12.5.sp,
                        color = subtextColor
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentTerracotta)
                                .clickable {
                                    showCaseTypeChoice = false
                                    onStartCaseWithRemedy("ACUTE", entry.abbreviation, entry.name)
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Acute Case", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentSage)
                                .clickable {
                                    showCaseTypeChoice = false
                                    onStartCaseWithRemedy("CHRONIC", entry.abbreviation, entry.name)
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Chronic Case", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (viewingRelatedAbbrev != null && materiaMedicaRepository != null) {
        MateriaMedicaViewerDialog(
            remedyAbbreviation = viewingRelatedAbbrev!!,
            materiaMedicaRepository = materiaMedicaRepository,
            onDismiss = { viewingRelatedAbbrev = null },
            isDark = isDark
        )
    }
}

@Composable
private fun AtlasCard(
    cardBg: Color,
    borderColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.8.dp, borderColor, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionHeader(
    num: String,
    title: String,
    textColor: Color,
    pillBg: Color,
    subtextColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(pillBg)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = num,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = subtextColor
            )
        }
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun BulletPointRow(
    label: String,
    detail: String,
    dotColor: Color,
    textColor: Color,
    subtextColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = textColor))
                append("$label: ")
                pop()
                pushStyle(androidx.compose.ui.text.SpanStyle(color = subtextColor))
                append(detail)
                pop()
            },
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ComparisonTable(
    col1Header: String,
    col2Header: String,
    col3Header: String,
    col2Color: Color,
    col3Color: Color,
    onCol3HeaderClick: (() -> Unit)? = null,
    rows: List<Triple<String, String, String>>,
    isDark: Boolean,
    borderColor: Color,
    dividerColor: Color,
    textColor: Color,
    subtextColor: Color
) {
    val headBg = if (isDark) Color(0xFF2C2B27) else Color(0xFFECE8E0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(0.8.dp, borderColor, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headBg)
                .padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Text(
                text = col1Header.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = subtextColor,
                modifier = Modifier.weight(0.26f)
            )
            Text(
                text = col2Header,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = col2Color,
                modifier = Modifier
                    .weight(0.37f)
                    .padding(horizontal = 4.dp)
            )
            Text(
                text = col3Header,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = col3Color,
                modifier = Modifier
                    .weight(0.37f)
                    .then(if (onCol3HeaderClick != null) Modifier.clickable(onClick = onCol3HeaderClick) else Modifier)
                    .padding(start = 4.dp)
            )
        }
        rows.forEachIndexed { idx, (k, v1, v2) ->
            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = k,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = subtextColor,
                    modifier = Modifier.weight(0.26f)
                )
                Text(
                    text = v1,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = textColor,
                    modifier = Modifier
                        .weight(0.37f)
                        .padding(horizontal = 4.dp)
                )
                Text(
                    text = v2,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = textColor,
                    modifier = Modifier
                        .weight(0.37f)
                        .padding(start = 4.dp)
                )
            }
        }
    }
}
