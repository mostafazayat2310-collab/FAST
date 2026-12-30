package com.editfastpro.app.ui.viewmodel

import android.app.Application
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.editfastpro.app.data.model.AiEditAction
import com.editfastpro.app.data.model.AspectRatioPreset
import com.editfastpro.app.data.model.AudioTrack
import com.editfastpro.app.data.model.BehindPersonEffect
import com.editfastpro.app.data.model.BrandKit
import com.editfastpro.app.data.model.CaptionSegment
import com.editfastpro.app.data.model.CaptionWord
import com.editfastpro.app.data.model.EditProject
import com.editfastpro.app.data.model.ExportConfig
import com.editfastpro.app.data.model.MotionGraphicLayer
import com.editfastpro.app.data.model.ReelCandidate
import com.editfastpro.app.data.model.TransitionType
import com.editfastpro.app.data.model.VideoClip
import com.editfastpro.app.data.model.VideoEffectType
import com.editfastpro.app.data.repository.BrandKitRepository
import com.editfastpro.app.engine.AiEditorAgent
import com.editfastpro.app.engine.AudioDspEngine
import com.editfastpro.app.engine.CaptionLibrary
import com.editfastpro.app.engine.MediaExportEngine
import com.editfastpro.app.engine.MotionLibrary
import com.editfastpro.app.engine.SpeechToTextEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class EditorUiState(
    val project: EditProject = EditProject(),
    val waveform: List<Float> = emptyList(),
    val selectedClipId: String? = null,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isProcessingAi: Boolean = false,
    val isRecordingVo: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val statusBanner: String? = null,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val lastExportedUri: Uri? = null,
    val exportError: String? = null
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val brandRepo = BrandKitRepository(application)
    private val exportEngine = MediaExportEngine(application)
    private var mediaRecorder: MediaRecorder? = null
    private var currentVoFile: File? = null

    private val undoStack = ArrayDeque<EditProject>()
    private val redoStack = ArrayDeque<EditProject>()

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val brandKit: StateFlow<BrandKit> = brandRepo.brandKitFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BrandKit())

    private fun pushProject(newProject: EditProject, banner: String? = null) {
        val current = _uiState.value.project
        if (current != newProject) {
            undoStack.addLast(current)
            if (undoStack.size > 35) undoStack.removeFirst()
            redoStack.clear()
        }
        _uiState.value = _uiState.value.copy(
            project = newProject,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            statusBanner = banner ?: _uiState.value.statusBanner
        )
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.project)
        _uiState.value = _uiState.value.copy(
            project = prev,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            statusBanner = "تم التراجع"
        )
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.project)
        _uiState.value = _uiState.value.copy(
            project = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            statusBanner = "تمت الإعادة"
        )
    }

    fun updatePlayhead(ms: Long) {
        if (ms != _uiState.value.playheadMs) {
            _uiState.value = _uiState.value.copy(playheadMs = ms.coerceAtLeast(0L))
        }
    }

    fun startProjectFromVideo(uri: Uri, aspectRatio: AspectRatioPreset) {
        viewModelScope.launch {
            undoStack.clear()
            redoStack.clear()
            val durationMs = getVideoDurationMs(uri)
            val clip = VideoClip(
                uriString = uri.toString(),
                label = "الفيديو الأساسي",
                sourceStartMs = 0L,
                sourceEndMs = durationMs.coerceAtLeast(1000L),
                timelineStartMs = 0L
            )
            val project = EditProject(
                name = "ريلز ${System.currentTimeMillis() % 1000}",
                aspectRatio = aspectRatio,
                clips = listOf(clip),
                captions = buildStarterArabicCaptions(durationMs)
            )
            _uiState.value = EditorUiState(
                project = project,
                selectedClipId = clip.id,
                statusBanner = "تم استيراد الفيديو محلياً • 70 كابشن و80 موشن جاهزين"
            )
            val bars = AudioDspEngine.extractWaveform(getApplication(), uri, 72)
            _uiState.value = _uiState.value.copy(waveform = bars)
        }
    }

    fun selectClip(clipId: String) {
        _uiState.value = _uiState.value.copy(selectedClipId = clipId)
    }

    fun splitSelectedClipAtPlayhead() {
        val state = _uiState.value
        val id = state.selectedClipId ?: state.project.clips.firstOrNull()?.id ?: return
        val idx = state.project.clips.indexOfFirst { it.id == id }
        if (idx < 0) return
        val clip = state.project.clips[idx]
        val cutMs = state.playheadMs.coerceIn(clip.sourceStartMs + 300L, clip.sourceEndMs - 300L)
        if (clip.sourceEndMs - clip.sourceStartMs < 700L) {
            _uiState.value = state.copy(statusBanner = "المقطع قصير جداً للقص")
            return
        }
        val left = clip.copy(
            id = "${clip.id}_a_${System.currentTimeMillis() % 100}",
            label = "${clip.label} (1)",
            sourceEndMs = cutMs
        )
        val right = clip.copy(
            id = "${clip.id}_b_${System.currentTimeMillis() % 100}",
            label = "${clip.label} (2)",
            sourceStartMs = cutMs,
            timelineStartMs = left.timelineStartMs + left.durationMs
        )
        val newList = state.project.clips.toMutableList().apply {
            removeAt(idx)
            add(idx, left)
            add(idx + 1, right)
        }
        pushProject(state.project.copy(clips = newList), "تم قص المقطع عند ${(cutMs / 1000f)}s")
        _uiState.value = _uiState.value.copy(selectedClipId = right.id)
    }

    fun moveClipOrder(clipId: String, direction: Int) {
        val list = _uiState.value.project.clips.toMutableList()
        val idx = list.indexOfFirst { it.id == clipId }
        val target = idx + direction
        if (idx !in list.indices || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        pushProject(_uiState.value.project.copy(clips = list), "تم إعادة ترتيب المقاطع")
    }

    fun deleteSelectedClip() {
        val id = _uiState.value.selectedClipId ?: return
        val proj = _uiState.value.project
        if (proj.clips.size <= 1) {
            _uiState.value = _uiState.value.copy(statusBanner = "لا يمكن حذف المقطع الوحيد")
            return
        }
        val remaining = proj.clips.filterNot { it.id == id }
        pushProject(proj.copy(clips = remaining), "تم حذف المقطع")
        _uiState.value = _uiState.value.copy(selectedClipId = remaining.firstOrNull()?.id)
    }

    fun setClipSpeed(speed: Float) {
        val id = _uiState.value.selectedClipId ?: return
        val proj = _uiState.value.project
        val updated = proj.clips.map { if (it.id == id) it.copy(speed = speed.coerceIn(0.5f, 2.5f)) else it }
        pushProject(proj.copy(clips = updated), "تم تغيير سرعة المقطع إلى ${speed}x")
    }

    fun importMusicTrack(uri: Uri) {
        val title = queryFileName(uri) ?: "موسيقى / مؤثر صوتي"
        val track = AudioTrack(
            title = title,
            uriString = uri.toString(),
            startMs = _uiState.value.playheadMs,
            isVoiceOver = false
        )
        val proj = _uiState.value.project
        pushProject(proj.copy(audioTracks = proj.audioTracks + track), "تم إضافة الصوت: $title (سيُدمج في التصدير)")
    }

    fun importCustomFont(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val app = getApplication<Application>()
                val fontsDir = File(app.filesDir, "fonts").apply { mkdirs() }
                val rawName = queryFileName(uri) ?: "custom_font.ttf"
                val dest = File(fontsDir, rawName)
                app.contentResolver.openInputStream(uri)?.use { inp ->
                    FileOutputStream(dest).use { out -> inp.copyTo(out) }
                }
                val updated = brandKit.value.copy(
                    customFontUri = dest.absolutePath,
                    customFontName = rawName.substringBeforeLast('.')
                )
                brandRepo.saveBrandKit(updated)
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(statusBanner = "تم تحميل الخط المخصص: ${updated.customFontName}")
                }
            }.onFailure {
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(statusBanner = "تعذر تحميل ملف الخط")
                }
            }
        }
    }

    fun importBrandLogo(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val app = getApplication<Application>()
                val brandDir = File(app.filesDir, "brand").apply { mkdirs() }
                val dest = File(brandDir, "logo.png")
                app.contentResolver.openInputStream(uri)?.use { inp ->
                    FileOutputStream(dest).use { out -> inp.copyTo(out) }
                }
                brandRepo.saveBrandKit(brandKit.value.copy(logoUri = dest.absolutePath))
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(statusBanner = "تم حفظ شعار القناة (Logo) للعلامة المائية!")
                }
            }
        }
    }

    fun selectCaptionStyle(styleId: String) {
        val proj = _uiState.value.project
        val updatedCaptions = proj.captions.map { it.copy(styleId = styleId) }
        pushProject(proj.copy(captions = updatedCaptions, activeCaptionStyleId = styleId), "تم تطبيق ستايل الكابشن على كل الجمل")
    }

    fun findAndReplaceCaptions(findText: String, replaceText: String) {
        if (findText.isBlank()) return
        val proj = _uiState.value.project
        var count = 0
        val updated = proj.captions.map { seg ->
            seg.copy(
                words = seg.words.map { w ->
                    if (w.text.contains(findText, ignoreCase = true)) {
                        count++
                        val newWord = w.text.replace(findText, replaceText, ignoreCase = true)
                        w.copy(text = newWord, emoji = CaptionLibrary.suggestEmoji(newWord))
                    } else w
                }
            )
        }
        pushProject(proj.copy(captions = updated), "تم استبدال $count كلمة في الكابشن")
    }

    fun toggleReplaceWithTranslation() {
        val proj = _uiState.value.project
        val next = !(proj.captions.firstOrNull()?.replaceWithTranslation ?: false)
        val updated = proj.captions.map { it.copy(replaceWithTranslation = next) }
        pushProject(
            proj.copy(captions = updated),
            if (next) "تم استبدال النص بالترجمة" else "تم عرض الترجمة أسفل الكلام"
        )
    }

    fun runWhisperTranscription() {
        val firstClip = _uiState.value.project.clips.firstOrNull() ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isProcessingAi = true,
                statusBanner = "جاري استخراج الصوت (WAV 16kHz + تنقية) وتفريغه بالذكاء الاصطناعي..."
            )
            val wavFile = File(getApplication<Application>().cacheDir, "stt_${System.currentTimeMillis()}.wav")
            val ok = AudioDspEngine.extractAudioToWav(
                context = getApplication(),
                uri = Uri.parse(firstClip.uriString),
                outFile = wavFile,
                applyNoiseClean = true
            )
            if (!ok) {
                _uiState.value = _uiState.value.copy(
                    isProcessingAi = false,
                    statusBanner = "تعذر استخراج الصوت من الفيديو"
                )
                return@launch
            }
            val result = SpeechToTextEngine.transcribeWavToCaptions(
                wavFile = wavFile,
                brandKit = brandKit.value,
                styleId = _uiState.value.project.activeCaptionStyleId
            )
            wavFile.delete()
            result.onSuccess { segments ->
                if (segments.isNotEmpty()) {
                    pushProject(
                        _uiState.value.project.copy(captions = segments),
                        "تم تفريغ ${segments.size} جملة باللهجة المختارة مع إيموجي تلقائي!"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(statusBanner = "لم يتم العثور على كلام واضح")
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(statusBanner = err.message ?: "تعذر التفريغ")
            }
            _uiState.value = _uiState.value.copy(isProcessingAi = false)
        }
    }

    fun translateCaptionsTo(targetLang: String = "English") {
        val kit = brandKit.value
        if (kit.aiApiKey.isBlank()) {
            _uiState.value = _uiState.value.copy(statusBanner = "أضف مفتاح Gemini API في الإعدادات لتفعيل الترجمة")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingAi = true, statusBanner = "جاري ترجمة الكابشن...")
            val translated = SpeechToTextEngine.translateCaptionsWithGemini(
                captions = _uiState.value.project.captions,
                targetLang = targetLang,
                geminiApiKey = kit.aiApiKey
            )
            pushProject(_uiState.value.project.copy(captions = translated), "تمت ترجمة الكابشن إلى $targetLang")
            _uiState.value = _uiState.value.copy(isProcessingAi = false)
        }
    }

    fun generateOfflineVoiceOver(script: String) {
        if (script.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingAi = true, statusBanner = "جاري توليد التعليق الصوتي محلياً...")
            val outFile = File(getApplication<Application>().cacheDir, "tts_vo_${System.currentTimeMillis()}.wav")
            val ok = SpeechToTextEngine.synthesizeVoiceOverOffline(
                context = getApplication(),
                scriptText = script,
                languageTag = brandKit.value.defaultDialect,
                outFile = outFile
            )
            if (ok) {
                val track = AudioTrack(
                    title = "AI فويس أوفر",
                    uriString = Uri.fromFile(outFile).toString(),
                    startMs = _uiState.value.playheadMs,
                    isVoiceOver = true,
                    isNoiseCleaned = true
                )
                pushProject(
                    _uiState.value.project.copy(audioTracks = _uiState.value.project.audioTracks + track),
                    "تم توليد وإضافة التعليق الصوتي وسيُدمج في التصدير!"
                )
            } else {
                _uiState.value = _uiState.value.copy(statusBanner = "تأكد من تفعيل محرك Google TTS العربي في الهاتف")
            }
            _uiState.value = _uiState.value.copy(isProcessingAi = false)
        }
    }

    fun addMotionFromTemplate(templateId: String) {
        val tpl = MotionLibrary.templates.firstOrNull { it.id == templateId } ?: return
        val proj = _uiState.value.project
        val start = _uiState.value.playheadMs
        val layer = MotionGraphicLayer(
            templateId = tpl.id,
            title = tpl.defaultHeadline,
            subtitle = tpl.defaultSubtitle,
            accentColorHex = tpl.accentColorHex,
            startMs = start,
            endMs = (start + tpl.defaultDurationMs).coerceAtMost(proj.totalDurationMs.coerceAtLeast(start + 2000L))
        )
        pushProject(proj.copy(motions = proj.motions + layer), "تم إضافة موشن: ${tpl.titleAr}")
    }

    fun updateMotionLayer(layerId: String, newTitle: String, newSubtitle: String) {
        val proj = _uiState.value.project
        val updated = proj.motions.map {
            if (it.id == layerId) it.copy(title = newTitle, subtitle = newSubtitle) else it
        }
        pushProject(proj.copy(motions = updated), "تم تعديل الموشن جرافيك")
    }

    fun setBehindPersonEffect(effect: BehindPersonEffect) {
        val proj = _uiState.value.project
        pushProject(proj.copy(clips = proj.clips.map { it.copy(behindPersonEffect = effect) }), "تم تفعيل: ${effect.labelAr}")
    }

    fun setTransitionAll(transition: TransitionType) {
        val proj = _uiState.value.project
        pushProject(proj.copy(clips = proj.clips.map { it.copy(transitionIn = transition) }), "تم تطبيق الترانزيشن: ${transition.labelAr}")
    }

    fun setEffectAll(effect: VideoEffectType) {
        val proj = _uiState.value.project
        pushProject(proj.copy(clips = proj.clips.map { it.copy(effect = effect) }), "تم تطبيق الفلتر: ${effect.labelAr}")
    }

    fun runAutoCutPauses() {
        val firstClip = _uiState.value.project.clips.firstOrNull() ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingAi = true, statusBanner = "جاري تحليل الصوت وحذف السكتات...")
            val keepRanges = AudioDspEngine.detectSpeechRanges(
                context = getApplication(),
                uri = Uri.parse(firstClip.uriString),
                totalDurationMs = firstClip.sourceEndMs
            )
            val newClips = AudioDspEngine.applyKeepRangesToClip(firstClip, keepRanges)
            pushProject(_uiState.value.project.copy(clips = newClips), "تم القص التلقائي: ${newClips.size} مقاطع بدون سكتات")
            _uiState.value = _uiState.value.copy(isProcessingAi = false)
        }
    }

    /**
     * Removes filler words & repeated takes from captions AND keeps only non-repeated video segments.
     */
    fun removeFillerAndRepeats() {
        val proj = _uiState.value.project
        val (noFillers, fillerCount) = AudioDspEngine.removeFillerWords(proj.captions)
        val (noRepeats, repeatCount) = AudioDspEngine.removeRepeatsKeepLastTake(noFillers)

        // Real video timeline cut when repeats were detected
        var updatedClips = proj.clips
        if (repeatCount > 0 && noRepeats.isNotEmpty() && proj.clips.size == 1) {
            val baseClip = proj.clips.first()
            val keepRanges = noRepeats.map { it.startMs to it.endMs }
            updatedClips = AudioDspEngine.applyKeepRangesToClip(baseClip, keepRanges)
        }

        pushProject(
            proj.copy(captions = noRepeats, clips = updatedClips),
            "تم حذف $fillerCount كلمة حشو و $repeatCount جملة مكررة (وتحديث التايم لاين)"
        )
    }

    fun cleanVoiceNoise() {
        val proj = _uiState.value.project
        pushProject(
            proj.copy(voiceCleanApplied = true, audioTracks = proj.audioTracks.map { it.copy(isNoiseCleaned = true) }),
            "تم تفعيل عزل الضوضاء والصدى مجاناً على الجهاز"
        )
    }

    fun executeAiPrompt(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingAi = true, statusBanner = "جاري تنفيذ أمر الذكاء الاصطناعي...")
            val actions = AiEditorAgent.interpretCommand(prompt, brandKit.value)
            val logs = mutableListOf<String>()

            actions.forEach { action ->
                when (action) {
                    is AiEditAction.AutoCutPauses -> { runAutoCutPauses(); logs.add("قص السكتات") }
                    is AiEditAction.RemoveFillerWords -> { removeFillerAndRepeats(); logs.add("حذف الحشو والتكرار") }
                    is AiEditAction.RemoveRepeatsKeepLastTake -> { removeFillerAndRepeats(); logs.add("حذف التكرار") }
                    is AiEditAction.CleanVoiceNoiseAndEcho -> { cleanVoiceNoise(); logs.add("تنظيف الصوت") }
                    is AiEditAction.ApplySmartZooms -> {
                        val clips = _uiState.value.project.clips.mapIndexed { idx, clip ->
                            clip.copy(isSmartZoomEnabled = true, zoomScale = if (idx % 2 == 1) 1.14f else 1.0f)
                        }
                        pushProject(_uiState.value.project.copy(clips = clips))
                        logs.add("زووم ذكي")
                    }
                    is AiEditAction.ApplyCaptionStyle -> { selectCaptionStyle(action.styleId); logs.add("ستايل الكابشن") }
                    is AiEditAction.AddMotionGraphic -> { addMotionFromTemplate(action.templateId); logs.add("إضافة موشن") }
                    is AiEditAction.SetTransitionAll -> { setTransitionAll(action.transition); logs.add("ترانزيشن") }
                    is AiEditAction.SetVideoEffectAll -> { setEffectAll(action.effect); logs.add("فلتر LUT") }
                    is AiEditAction.SetBehindPersonEffect -> { setBehindPersonEffect(action.effect); logs.add(action.effect.labelAr) }
                    is AiEditAction.GenerateShortReels -> {
                        val total = _uiState.value.project.totalDurationMs.coerceAtLeast(30_000L)
                        val chunk = (total / action.targetCount).coerceAtLeast(10_000L)
                        val reels = List(action.targetCount) { i ->
                            ReelCandidate(
                                title = "ريل مقترح #${i + 1}",
                                startMs = i * chunk,
                                endMs = ((i + 1) * chunk).coerceAtMost(total),
                                viralScore = AudioDspEngine.computeViralScore(
                                    durationMs = chunk,
                                    cutDensity = _uiState.value.project.clips.size,
                                    hasCaptions = _uiState.value.project.captions.isNotEmpty()
                                ) - i * 4,
                                reasonAr = "إيقاع سريع + بداية جذابة"
                            )
                        }
                        pushProject(_uiState.value.project.copy(reelCandidates = reels))
                        logs.add("توليد ${reels.size} ريلز")
                    }
                    is AiEditAction.TranslateCaptions -> { translateCaptionsTo(action.targetLang); logs.add("ترجمة") }
                    is AiEditAction.AddMessageOnly -> logs.add(action.message)
                }
            }

            _uiState.value = _uiState.value.copy(
                isProcessingAi = false,
                statusBanner = if (logs.isEmpty()) "جاهز" else "تم تنفيذ: ${logs.joinToString(" • ")}"
            )
        }
    }

    fun toggleVoiceOverRecording() {
        if (_uiState.value.isRecordingVo) stopVoiceOverRecording() else startVoiceOverRecording()
    }

    private fun startVoiceOverRecording() {
        try {
            val file = File(getApplication<Application>().cacheDir, "vo_${System.currentTimeMillis()}.m4a")
            currentVoFile = file
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(getApplication())
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(192_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            _uiState.value = _uiState.value.copy(isRecordingVo = true, statusBanner = "جاري تسجيل التعليق الصوتي...")
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(statusBanner = "تعذر تشغيل الميكروفون: ${e.localizedMessage}")
        }
    }

    private fun stopVoiceOverRecording() {
        try { mediaRecorder?.stop() } catch (_: Exception) {}
        finally {
            mediaRecorder?.release()
            mediaRecorder = null
        }
        val file = currentVoFile
        if (file != null && file.exists()) {
            val track = AudioTrack(
                title = "فويس أوفر",
                uriString = Uri.fromFile(file).toString(),
                startMs = _uiState.value.playheadMs,
                isVoiceOver = true,
                isNoiseCleaned = true
            )
            pushProject(
                _uiState.value.project.copy(audioTracks = _uiState.value.project.audioTracks + track),
                "تم حفظ الفويس أوفر وسيُدمج داخل الفيديو المُصدَّر"
            )
        }
        _uiState.value = _uiState.value.copy(isRecordingVo = false)
    }

    fun saveBrandKit(kit: BrandKit) {
        viewModelScope.launch {
            brandRepo.saveBrandKit(kit)
            _uiState.value = _uiState.value.copy(statusBanner = "تم حفظ الهوية البصرية ومفاتيح AI/Whisper")
        }
    }

    fun startExport(config: ExportConfig) {
        _uiState.value = _uiState.value.copy(
            isExporting = true,
            exportProgress = 0f,
            lastExportedUri = null,
            exportError = null
        )
        exportEngine.exportProject(
            project = _uiState.value.project,
            config = config,
            brandKit = brandKit.value,
            scope = viewModelScope,
            onProgress = { progress -> _uiState.value = _uiState.value.copy(exportProgress = progress) },
            onCompleted = { uri ->
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportProgress = 1f,
                    lastExportedUri = uri,
                    statusBanner = "تم تصدير الفيديو بالكابشن والموشن والصوت وحفظه في المعرض!"
                )
            },
            onError = { err -> _uiState.value = _uiState.value.copy(isExporting = false, exportError = err) }
        )
    }

    fun cancelExport() {
        exportEngine.cancelExport()
        _uiState.value = _uiState.value.copy(isExporting = false)
    }

    private fun queryFileName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
            }
        }.getOrNull()
    }

    private suspend fun getVideoDurationMs(uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(getApplication(), uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
        } catch (_: Exception) {
            15_000L
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    private fun buildStarterArabicCaptions(durationMs: Long): List<CaptionSegment> {
        val end = durationMs.coerceAtLeast(3_000L)
        return listOf(
            CaptionSegment(
                words = listOf(
                    CaptionWord(text = "أهلاً", startMs = 0L, endMs = 450L),
                    CaptionWord(text = "بيك", startMs = 450L, endMs = 800L),
                    CaptionWord(text = "في", startMs = 800L, endMs = 1050L),
                    CaptionWord(text = "فيديو", startMs = 1050L, endMs = 1500L, emoji = "🎬"),
                    CaptionWord(text = "رهيب", startMs = 1500L, endMs = 2200L.coerceAtMost(end), emoji = "🔥")
                ),
                styleId = "yellow_pop"
            )
        )
    }
}
