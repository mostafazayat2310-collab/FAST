package com.editfastpro.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.editfastpro.app.data.model.BehindPersonEffect
import com.editfastpro.app.data.model.ExportConfig
import com.editfastpro.app.data.model.ExportFps
import com.editfastpro.app.data.model.ExportResolution
import com.editfastpro.app.data.model.MotionGraphicLayer
import com.editfastpro.app.data.model.TransitionType
import com.editfastpro.app.data.model.VideoEffectType
import com.editfastpro.app.engine.CaptionLibrary
import com.editfastpro.app.engine.MotionLibrary
import com.editfastpro.app.ui.theme.DangerRed
import com.editfastpro.app.ui.theme.ElectricCyan
import com.editfastpro.app.ui.theme.NeonGreen
import com.editfastpro.app.ui.theme.ObsidianBg
import com.editfastpro.app.ui.theme.StudioViolet
import com.editfastpro.app.ui.theme.SurfaceCard
import com.editfastpro.app.ui.theme.SurfaceElevated
import com.editfastpro.app.ui.theme.TextSecondary
import com.editfastpro.app.ui.theme.WarningAmber
import com.editfastpro.app.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.delay

private enum class EditorTab(val label: String, val icon: ImageVector) {
    AI("AI", Icons.Default.AutoAwesome),
    CAPTIONS("كابشن 70", Icons.Default.Subtitles),
    MOTIONS("موشن 80", Icons.Default.AutoFixHigh),
    EFFECTS("تأثيرات", Icons.Default.GraphicEq),
    TRANSITIONS("ترانزيشن", Icons.Default.SwapHoriz),
    AUDIO("صوت و VO", Icons.Default.Mic)
}

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    onOpenBrand: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(EditorTab.AI) }
    var aiPrompt by remember { mutableStateOf("") }
    var showExportDialog by remember { mutableStateOf(false) }
    var showFindReplaceDialog by remember { mutableStateOf(false) }
    var showTtsDialog by remember { mutableStateOf(false) }
    var editingMotion by remember { mutableStateOf<MotionGraphicLayer?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importMusicTrack(it) } }

    val primaryClipUri = state.project.clips.firstOrNull()?.uriString

    val exoPlayer = remember(primaryClipUri) {
        ExoPlayer.Builder(context).build().apply {
            primaryClipUri?.let {
                setMediaItem(MediaItem.fromUri(Uri.parse(it)))
                prepare()
            }
        }
    }

    // Live 80ms playhead sync for real-time per-word caption & motion graphic preview!
    LaunchedEffect(exoPlayer) {
        while (true) {
            viewModel.updatePlayhead(exoPlayer.currentPosition.coerceAtLeast(0L))
            delay(80L)
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    val activeCaption = state.project.captions.firstOrNull { state.playheadMs in it.startMs..it.endMs }
        ?: state.project.captions.firstOrNull()
    val activeMotion = state.project.motions.lastOrNull { state.playheadMs in it.startMs..it.endMs }

    Scaffold(containerColor = ObsidianBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCard)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                    }
                    IconButton(onClick = { viewModel.undo() }, enabled = state.canUndo) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "تراجع",
                            tint = if (state.canUndo) ElectricCyan else TextSecondary.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = state.canRedo) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "إعادة",
                            tint = if (state.canRedo) ElectricCyan else TextSecondary.copy(alpha = 0.4f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenBrand) {
                        Icon(Icons.Default.Palette, contentDescription = "الهوية", tint = ElectricCyan)
                    }
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(34.dp).padding(end = 6.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تصدير", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Status Banner
            state.statusBanner?.let { banner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioViolet.copy(alpha = 0.25f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(banner, color = ElectricCyan, fontSize = 11.sp, maxLines = 1)
                }
            }

            // Live Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (primaryClipUri != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("لم يتم اختيار فيديو بعد", color = TextSecondary)
                }

                // Behind-person indicator preview
                val behindEffect = state.project.clips.firstOrNull()?.behindPersonEffect ?: BehindPersonEffect.NONE
                if (behindEffect != BehindPersonEffect.NONE) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val color = if (behindEffect == BehindPersonEffect.LINES_BEHIND_YOU) ElectricCyan else NeonGreen
                        for (i in 0..5) {
                            val y = size.height * (0.2f + i * 0.1f)
                            drawLine(
                                color = color.copy(alpha = 0.55f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y - 35f),
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Live synced Motion Graphic badge (tap to edit!)
                activeMotion?.let { motion ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioViolet.copy(alpha = 0.88f))
                            .clickable { editingMotion = motion }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(motion.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (motion.subtitle.isNotBlank()) {
                                Text(motion.subtitle, color = ElectricCyan, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // Live per-word synced Captions preview!
                activeCaption?.let { seg ->
                    val style = CaptionLibrary.styles.firstOrNull { it.id == seg.styleId }
                    val highlight = runCatching {
                        Color(android.graphics.Color.parseColor(style?.highlightColorHex ?: "#FFD600"))
                    }.getOrDefault(WarningAmber)
                    val primary = runCatching {
                        Color(android.graphics.Color.parseColor(style?.primaryColorHex ?: "#FFFFFF"))
                    }.getOrDefault(Color.White)

                    val activeWordIdx = seg.words.indexOfFirst { state.playheadMs in it.startMs..it.endMs }
                        .let { if (it >= 0) it else 0 }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 26.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (seg.replaceWithTranslation && !seg.translatedText.isNullOrBlank()) {
                            Text(seg.translatedText, color = highlight, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        } else {
                            Text(
                                text = buildAnnotatedString {
                                    seg.words.forEachIndexed { idx, w ->
                                        val isNow = idx == activeWordIdx
                                        withStyle(
                                            SpanStyle(
                                                color = if (isNow) highlight else primary,
                                                fontSize = if (isNow) 19.sp else 17.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        ) {
                                            append("${w.text}${w.emoji?.let { " $it" } ?: ""}")
                                        }
                                        if (idx < seg.words.lastIndex) append(" ")
                                    }
                                },
                                textAlign = TextAlign.Center
                            )
                            seg.translatedText?.let {
                                Text(it, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Multi-Track Timeline + Manual Split & Delete
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCard)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.project.clips.forEach { clip ->
                            val isSelected = clip.id == state.selectedClipId
                            Box(
                                modifier = Modifier
                                    .width(106.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) StudioViolet.copy(alpha = 0.35f) else SurfaceElevated)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) ElectricCyan else ElectricCyan.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { viewModel.selectClip(clip.id) }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text("${clip.label} (${clip.speed}x)", color = Color.White, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                    IconButton(onClick = { viewModel.splitSelectedClipAtPlayhead() }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.ContentCut, contentDescription = "قص عند المؤشر", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    }
                    if (state.project.clips.size > 1) {
                        IconButton(onClick = { viewModel.deleteSelectedClip() }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = DangerRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianBg)
                ) {
                    val bars = if (state.waveform.isEmpty()) List(48) { 0.35f } else state.waveform
                    val step = size.width / bars.size
                    bars.forEachIndexed { idx, amp ->
                        val h = size.height * amp
                        drawLine(
                            color = NeonGreen.copy(alpha = 0.85f),
                            start = Offset(idx * step, (size.height - h) / 2f),
                            end = Offset(idx * step, (size.height + h) / 2f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Active Tool Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceElevated)
                    .padding(10.dp)
            ) {
                when (activeTab) {
                    EditorTab.AI -> {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = aiPrompt,
                                    onValueChange = { aiPrompt = it },
                                    placeholder = { Text("اكتب أمر المونتاج بالعربي...", fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        viewModel.executeAiPrompt(aiPrompt)
                                        aiPrompt = ""
                                    },
                                    modifier = Modifier.clip(CircleShape).background(ElectricCyan)
                                ) {
                                    if (state.isProcessingAi) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                                    } else {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "تنفيذ", tint = Color.Black)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.runAutoCutPauses() },
                                        leadingIcon = { Icon(Icons.Default.ContentCut, null, modifier = Modifier.size(15.dp)) },
                                        label = { Text("قص السكتات", fontSize = 11.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.removeFillerAndRepeats() },
                                        label = { Text("حذف الحشو والتكرار", fontSize = 11.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.cleanVoiceNoise() },
                                        leadingIcon = { Icon(Icons.Default.CleaningServices, null, modifier = Modifier.size(15.dp)) },
                                        label = { Text("عزل الضوضاء", fontSize = 11.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.executeAiPrompt("ريلز") },
                                        label = { Text("تحويل لريلز", fontSize = 11.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.setClipSpeed(1.25f) },
                                        label = { Text("سرعة 1.25x", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }

                    EditorTab.CAPTIONS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.runWhisperTranscription() },
                                        leadingIcon = { Icon(Icons.Default.Subtitles, null, modifier = Modifier.size(15.dp)) },
                                        label = { Text("تفريغ الكابشن AI", fontSize = 11.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.translateCaptionsTo("English") },
                                        leadingIcon = { Icon(Icons.Default.Translate, null, modifier = Modifier.size(15.dp)) },
                                        label = { Text("ترجمة EN", fontSize = 11.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.toggleReplaceWithTranslation() },
                                        label = { Text("تبديل عرض الترجمة", fontSize = 11.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = { showFindReplaceDialog = true },
                                        leadingIcon = { Icon(Icons.Default.FindReplace, null, modifier = Modifier.size(15.dp)) },
                                        label = { Text("بحث واستبدال", fontSize = 11.sp) }
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(CaptionLibrary.styles) { style ->
                                    FilterChip(
                                        selected = state.project.activeCaptionStyleId == style.id,
                                        onClick = { viewModel.selectCaptionStyle(style.id) },
                                        label = { Text(style.nameAr, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }

                    EditorTab.MOTIONS -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MotionLibrary.templates) { tpl ->
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.addMotionFromTemplate(tpl.id) },
                                    label = { Text(tpl.titleAr, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    EditorTab.EFFECTS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(BehindPersonEffect.entries) { eff ->
                                    FilterChip(
                                        selected = state.project.clips.firstOrNull()?.behindPersonEffect == eff,
                                        onClick = { viewModel.setBehindPersonEffect(eff) },
                                        label = { Text(eff.labelAr, fontSize = 11.sp) }
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(VideoEffectType.entries) { eff ->
                                    FilterChip(
                                        selected = state.project.clips.firstOrNull()?.effect == eff,
                                        onClick = { viewModel.setEffectAll(eff) },
                                        label = { Text(eff.labelAr, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }

                    EditorTab.TRANSITIONS -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TransitionType.entries) { tr ->
                                FilterChip(
                                    selected = state.project.clips.firstOrNull()?.transitionIn == tr,
                                    onClick = { viewModel.setTransitionAll(tr) },
                                    label = { Text(tr.labelAr, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    EditorTab.AUDIO -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.toggleVoiceOverRecording() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isRecordingVo) DangerRed else StudioViolet
                                )
                            ) {
                                Icon(if (state.isRecordingVo) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                                Spacer(Modifier.width(5.dp))
                                Text(if (state.isRecordingVo) "إيقاف" else "تسجيل VO", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { showTtsDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCard)
                            ) {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("تعليق TTS", fontSize = 12.sp, color = ElectricCyan)
                            }
                            Button(
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCard)
                            ) {
                                Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("إضافة موسيقى/SFX", fontSize = 12.sp, color = NeonGreen)
                            }
                        }
                    }
                }
            }

            // Bottom Tool Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                EditorTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeTab = tab }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) ElectricCyan else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(tab.label, color = if (selected) ElectricCyan else TextSecondary, fontSize = 10.sp)
                    }
                }
            }
        }
    }

    editingMotion?.let { layer ->
        var title by remember(layer) { mutableStateOf(layer.title) }
        var sub by remember(layer) { mutableStateOf(layer.subtitle) }
        AlertDialog(
            onDismissRequest = { editingMotion = null },
            containerColor = SurfaceCard,
            title = { Text("تعديل الموشن جرافيك", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("العنوان") })
                    OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("الوصف الفرعي") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateMotionLayer(layer.id, title, sub)
                    editingMotion = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingMotion = null }) { Text("إلغاء", color = TextSecondary) }
            }
        )
    }

    if (showFindReplaceDialog) {
        var findTxt by remember { mutableStateOf("") }
        var replaceTxt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFindReplaceDialog = false },
            containerColor = SurfaceCard,
            title = { Text("بحث واستبدال في الكابشن", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = findTxt, onValueChange = { findTxt = it }, label = { Text("الكلمة الحالية") })
                    OutlinedTextField(value = replaceTxt, onValueChange = { replaceTxt = it }, label = { Text("الكلمة البديلة") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.findAndReplaceCaptions(findTxt, replaceTxt)
                    showFindReplaceDialog = false
                }) { Text("استبدال الكل") }
            },
            dismissButton = {
                TextButton(onClick = { showFindReplaceDialog = false }) { Text("إلغاء", color = TextSecondary) }
            }
        )
    }

    if (showTtsDialog) {
        var script by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTtsDialog = false },
            containerColor = SurfaceCard,
            title = { Text("توليد تعليق صوتي مجاني (TTS)", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = script,
                    onValueChange = { script = it },
                    label = { Text("اكتب النص المطلوب نطقه...") },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.generateOfflineVoiceOver(script)
                    showTtsDialog = false
                }) { Text("توليد وإضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showTtsDialog = false }) { Text("إلغاء", color = TextSecondary) }
            }
        )
    }

    if (showExportDialog) {
        var res by remember { mutableStateOf(ExportResolution.FHD_1080) }
        var fps by remember { mutableStateOf(ExportFps.FPS_60) }
        var burnCaptions by remember { mutableStateOf(true) }
        var burnMotions by remember { mutableStateOf(true) }
        var includeWatermark by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { if (!state.isExporting) showExportDialog = false },
            containerColor = SurfaceCard,
            title = { Text("تصدير الفيديو محلياً", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الجودة:", color = TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExportResolution.entries.forEach { r ->
                            FilterChip(selected = res == r, onClick = { res = r }, label = { Text(r.label, fontSize = 10.sp) })
                        }
                    }
                    Text("معدل الإطارات:", color = TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExportFps.entries.forEach { f ->
                            FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text(f.label, fontSize = 11.sp) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = burnCaptions, onCheckedChange = { burnCaptions = it })
                        Text("حرق الكابشن (كلمة بكلمة + أنيميشن)", color = Color.White, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = burnMotions, onCheckedChange = { burnMotions = it })
                        Text("حرق قوالب الموشن جرافيك (80 قالب)", color = Color.White, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeWatermark, onCheckedChange = { includeWatermark = it })
                        Text("إظهار شعار واسم الحساب (Logo + Handle)", color = Color.White, fontSize = 12.sp)
                    }
                    if (state.isExporting) {
                        LinearProgressIndicator(progress = { state.exportProgress }, modifier = Modifier.fillMaxWidth(), color = ElectricCyan)
                        Text("${(state.exportProgress * 100).toInt()}%", color = ElectricCyan, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    state.exportError?.let { Text(it, color = DangerRed, fontSize = 12.sp) }
                    if (state.lastExportedUri != null) {
                        Text("تم الحفظ في المعرض داخل Movies/EditFastPro", color = NeonGreen, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startExport(
                            ExportConfig(
                                aspectRatio = state.project.aspectRatio,
                                resolution = res,
                                fps = fps,
                                includeBrandWatermark = includeWatermark,
                                burnInCaptions = burnCaptions,
                                burnInMotions = burnMotions
                            )
                        )
                    },
                    enabled = !state.isExporting
                ) { Text("بدء التصدير") }
            },
            dismissButton = {
                TextButton(onClick = { if (state.isExporting) viewModel.cancelExport(); showExportDialog = false }) {
                    Text("إغلاق", color = TextSecondary)
                }
            }
        )
    }
}
