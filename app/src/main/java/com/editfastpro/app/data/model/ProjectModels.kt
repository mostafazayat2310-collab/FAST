package com.editfastpro.app.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AspectRatioPreset(val label: String, val width: Int, val height: Int) {
    REELS_9_16("9:16 Reels/TikTok", 1080, 1920),
    SQUARE_1_1("1:1 Square", 1080, 1080),
    LANDSCAPE_16_9("16:9 YouTube", 1920, 1080)
}

@Serializable
enum class ExportResolution(val label: String, val scaleFactor: Float) {
    HD_720("720p HD", 0.667f),
    FHD_1080("1080p Full HD", 1.0f),
    UHD_4K("4K Ultra HD", 2.0f)
}

@Serializable
enum class ExportFps(val value: Int, val label: String) {
    FPS_30(30, "30 fps"),
    FPS_60(60, "60 fps")
}

@Serializable
data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val label: String = "Clip",
    val sourceStartMs: Long = 0L,
    val sourceEndMs: Long = 10_000L,
    val timelineStartMs: Long = 0L,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val zoomScale: Float = 1.0f,
    val isSmartZoomEnabled: Boolean = false,
    val transitionIn: TransitionType = TransitionType.NONE,
    val effect: VideoEffectType = VideoEffectType.NONE,
    val behindPersonEffect: BehindPersonEffect = BehindPersonEffect.NONE
) {
    val durationMs: Long get() = ((sourceEndMs - sourceStartMs) / speed).toLong().coerceAtLeast(100L)
}

@Serializable
data class CaptionWord(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val emoji: String? = null,
    val isFillerWord: Boolean = false
)

@Serializable
data class CaptionSegment(
    val id: String = UUID.randomUUID().toString(),
    val words: List<CaptionWord>,
    val translatedText: String? = null,
    val styleId: String = "yellow_pop",
    val showTranslationBelow: Boolean = true,
    val replaceWithTranslation: Boolean = false,
    val yPositionRatio: Float = 0.72f
) {
    val startMs: Long get() = words.firstOrNull()?.startMs ?: 0L
    val endMs: Long get() = words.lastOrNull()?.endMs ?: 0L
    val fullText: String get() = words.joinToString(" ") { it.text }
}

@Serializable
enum class CaptionAnimation {
    WORD_POP, KARAOKE_FILL, SLIDE_UP, TYPEWRITER, GLOW_PULSE, BOUNCE_SCALE, NONE
}

@Serializable
data class CaptionStyle(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val primaryColorHex: String,
    val highlightColorHex: String,
    val backgroundHex: String?,
    val animation: CaptionAnimation,
    val fontSizeSp: Float = 26f,
    val uppercase: Boolean = false,
    val autoEmoji: Boolean = true,
    val category: String = "Reels"
)

@Serializable
enum class MotionCategory(val labelAr: String) {
    HEADLINES("عناوين"),
    SOCIAL_CTA("متابعة واشتراك"),
    COUNTERS_CHARTS("أرقام ورسوم"),
    CHAT_BUBBLES("فقاعات شات"),
    FRAMES_TAGS("إطارات وأسماء"),
    MAP_TRIP("رحلة على الخريطة"),
    TEXT_3D("نصوص 3D وأيقونات")
}

@Serializable
data class MotionTemplate(
    val id: String,
    val titleAr: String,
    val category: MotionCategory,
    val defaultHeadline: String,
    val defaultSubtitle: String = "",
    val accentColorHex: String = "#00E5FF",
    val defaultDurationMs: Long = 3_000L
)

@Serializable
data class MotionGraphicLayer(
    val id: String = UUID.randomUUID().toString(),
    val templateId: String,
    val title: String,
    val subtitle: String = "",
    val accentColorHex: String = "#00E5FF",
    val startMs: Long,
    val endMs: Long,
    val xRatio: Float = 0.5f,
    val yRatio: Float = 0.22f,
    val scale: Float = 1.0f,
    val mapStops: List<String> = emptyList()
)

@Serializable
data class AudioTrack(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val uriString: String,
    val startMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 10_000L,
    val volume: Float = 0.85f,
    val isVoiceOver: Boolean = false,
    val isNoiseCleaned: Boolean = false
)

@Serializable
enum class TransitionType(val labelAr: String, val category: String) {
    NONE("بدون", "Basic"),
    CROSS_DISSOLVE("تلاشي ناعم", "Basic"),
    ZOOM_IN_PUNCH("زووم سينمائي للداخل", "Zoom"),
    ZOOM_OUT_SNAP("زووم للخارج", "Zoom"),
    WHIP_PAN_LEFT("سحبة سريعة يسار", "Motion"),
    WHIP_PAN_RIGHT("سحبة سريعة يمين", "Motion"),
    GLITCH_RGB("جليتش RGB", "Glitch"),
    FLASH_WHITE("فلاش أبيض", "Light"),
    SPIN_BLUR("دوران ضبابي", "Motion"),
    FILM_BURN("احتراق فيلم", "Cinematic"),
    LUMA_FADE("تلاشي ضوئي", "Cinematic"),
    SLIDE_UP_SMOOTH("انزلاق للأعلى", "Slide")
}

@Serializable
enum class VideoEffectType(val labelAr: String, val category: String) {
    NONE("بدون", "Basic"),
    CINEMATIC_LUT("لون سينمائي", "Color"),
    TEAL_ORANGE("تيل آند أورانج", "Color"),
    HIGH_CONTRAST_BW("أبيض وأسود حاد", "Color"),
    WARM_GOLD("إضاءة ذهبية", "Color"),
    COOL_CYBER("سايبورج بارد", "Color"),
    VHS_RETRO("ريترو VHS", "Retro"),
    CHROMATIC_ABERRATION("انحراف لوني", "Glitch"),
    CAMERA_SHAKE("اهتزاز كاميرا", "Motion"),
    SOFT_GLOW("توهج ناعم", "Light"),
    VIGNETTE_DARK("تعتيم الأطراف", "Cinematic")
}

@Serializable
enum class BehindPersonEffect(val labelAr: String) {
    NONE("بدون"),
    LINES_BEHIND_YOU("خطوط متحركة خلفك"),
    WAVE_BEHIND("موجة خلف الشخص"),
    NEON_OUTLINE("إطار نيون حول الشخص")
}

@Serializable
data class ReelCandidate(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val viralScore: Int,
    val reasonAr: String
)

@Serializable
data class BrandKit(
    val brandHandle: String = "@YourHandle",
    val primaryColorHex: String = "#00E5FF",
    val secondaryColorHex: String = "#7C4DFF",
    val logoUri: String? = null,
    val customFontUri: String? = null,
    val customFontName: String = "Cairo Bold",
    val defaultDialect: String = "ar-EG",
    val aiProvider: String = "gemini",
    val aiApiKey: String = "",
    val sttProvider: String = "gemini", // "gemini" or "openai"
    val sttApiKey: String = ""
)

@Serializable
data class ExportConfig(
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.REELS_9_16,
    val resolution: ExportResolution = ExportResolution.FHD_1080,
    val fps: ExportFps = ExportFps.FPS_30,
    val includeBrandWatermark: Boolean = true,
    val burnInCaptions: Boolean = true,
    val burnInMotions: Boolean = true
)

@Serializable
data class EditProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "مشروع جديد",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.REELS_9_16,
    val clips: List<VideoClip> = emptyList(),
    val captions: List<CaptionSegment> = emptyList(),
    val motions: List<MotionGraphicLayer> = emptyList(),
    val audioTracks: List<AudioTrack> = emptyList(),
    val reelCandidates: List<ReelCandidate> = emptyList(),
    val activeCaptionStyleId: String = "yellow_pop",
    val voiceCleanApplied: Boolean = false,
    val lastAiLog: String = ""
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.durationMs }.coerceAtLeast(0L)
}

sealed class AiEditAction {
    data class AutoCutPauses(val thresholdDb: Float = -34f, val minSilenceMs: Long = 350L) : AiEditAction()
    data object RemoveFillerWords : AiEditAction()
    data object RemoveRepeatsKeepLastTake : AiEditAction()
    data object CleanVoiceNoiseAndEcho : AiEditAction()
    data object ApplySmartZooms : AiEditAction()
    data class ApplyCaptionStyle(val styleId: String) : AiEditAction()
    data class AddMotionGraphic(val templateId: String, val title: String, val subtitle: String = "") : AiEditAction()
    data class SetTransitionAll(val transition: TransitionType) : AiEditAction()
    data class SetVideoEffectAll(val effect: VideoEffectType) : AiEditAction()
    data class SetBehindPersonEffect(val effect: BehindPersonEffect) : AiEditAction()
    data class GenerateShortReels(val targetCount: Int = 3) : AiEditAction()
    data class TranslateCaptions(val targetLang: String = "en") : AiEditAction()
    data class AddMessageOnly(val message: String) : AiEditAction()
}
