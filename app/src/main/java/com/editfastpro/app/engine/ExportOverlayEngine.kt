package com.editfastpro.app.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import com.editfastpro.app.data.model.BrandKit
import com.editfastpro.app.data.model.CaptionAnimation
import com.editfastpro.app.data.model.CaptionSegment
import com.editfastpro.app.data.model.EditProject
import com.editfastpro.app.data.model.ExportConfig
import com.editfastpro.app.data.model.MotionGraphicLayer
import java.io.File
import kotlin.math.sin

/**
 * Hardware-accelerated frame-accurate Media3 BitmapOverlay (v3.0).
 * - True per-word coloring via SpannableStringBuilder (ONLY spoken word highlighted!)
 * - Real per-frame math for WORD_POP, KARAOKE_FILL, SLIDE_UP, TYPEWRITER, GLOW_PULSE, BOUNCE_SCALE
 * - Real custom TTF/OTF Typeface.createFromFile() support from BrandKit
 * - Real Brand Kit Logo bitmap + handle watermark
 * - Editable Motion Graphics cards (Headlines, Subscribe/Follow pills, Counters, Map Trip routes)
 */
@OptIn(UnstableApi::class)
class TimelineCanvasOverlay(
    private val project: EditProject,
    private val config: ExportConfig,
    private val brandKit: BrandKit,
    private val videoWidth: Int,
    private val videoHeight: Int
) : BitmapOverlay() {

    private var lastBucket: Long = -1L
    private val canvasBitmap: Bitmap = Bitmap.createBitmap(
        videoWidth.coerceAtLeast(360),
        videoHeight.coerceAtLeast(360),
        Bitmap.Config.ARGB_8888
    )
    private val canvas = Canvas(canvasBitmap)

    private val customTypeface: Typeface = loadCustomTypeface(brandKit.customFontUri)
    private val logoBitmap: Bitmap? = loadLogoBitmap(brandKit.logoUri)

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = videoWidth * 0.005f
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = customTypeface
        textAlign = Paint.Align.CENTER
    }
    private val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = customTypeface
        textAlign = Paint.Align.CENTER
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val currentMs = presentationTimeUs / 1000L
        // 50ms bucket (20 updates/sec) for crisp word pop & typewriter animations while staying fast
        val bucket = currentMs / 50L
        if (bucket == lastBucket) return canvasBitmap
        lastBucket = bucket

        canvasBitmap.eraseColor(Color.TRANSPARENT)

        if (config.includeBrandWatermark) {
            drawBrandWatermark()
        }

        if (config.burnInMotions) {
            project.motions
                .filter { currentMs in it.startMs..it.endMs }
                .forEach { drawMotionLayer(it, currentMs) }
        }

        if (config.burnInCaptions) {
            project.captions
                .firstOrNull { currentMs in it.startMs..it.endMs }
                ?.let { drawCaptionSegment(it, currentMs) }
        }

        return canvasBitmap
    }

    private fun drawBrandWatermark() {
        val padX = videoWidth * 0.045f
        val topY = videoHeight * 0.048f
        var textX = padX

        logoBitmap?.let { bmp ->
            val size = (videoWidth * 0.075f).toInt().coerceAtLeast(36)
            val dst = RectF(padX, topY - size * 0.35f, padX + size, topY + size * 0.65f)
            canvas.drawBitmap(bmp, null, dst, null)
            textX = padX + size + videoWidth * 0.018f
        }

        if (brandKit.brandHandle.isNotBlank()) {
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = videoWidth * 0.028f
            textPaint.color = Color.argb(210, 255, 255, 255)
            textPaint.setShadowLayer(6f, 0f, 2f, Color.argb(180, 0, 0, 0))
            canvas.drawText(brandKit.brandHandle, textX, topY + videoWidth * 0.015f, textPaint)
            textPaint.clearShadowLayer()
            textPaint.textAlign = Paint.Align.CENTER
        }
    }

    private fun drawMotionLayer(layer: MotionGraphicLayer, currentMs: Long) {
        val accent = safeColor(layer.accentColorHex, Color.parseColor("#00E5FF"))
        val enterT = ((currentMs - layer.startMs).toFloat() / 320f).coerceIn(0f, 1f)
        val exitT = ((layer.endMs - currentMs).toFloat() / 220f).coerceIn(0f, 1f)
        val progress = minOf(enterT, exitT)
        val eased = 1f - (1f - progress) * (1f - progress)
        val alpha = (eased * 245).toInt()
        val slideOffset = (1f - enterT) * (videoHeight * 0.032f)

        val cardW = videoWidth * 0.80f * layer.scale
        val cardH = videoHeight * 0.115f * layer.scale
        val cx = videoWidth * layer.xRatio
        val cy = videoHeight * layer.yRatio + slideOffset
        val rect = RectF(cx - cardW / 2f, cy - cardH / 2f, cx + cardW / 2f, cy + cardH / 2f)

        bgPaint.color = Color.argb((alpha * 0.88f).toInt(), 12, 16, 28)
        canvas.drawRoundRect(rect, 32f, 32f, bgPaint)

        strokePaint.color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawRoundRect(rect, 32f, 32f, strokePaint)

        // Draw animated route line if template is map trip
        if (layer.templateId.startsWith("map_trip")) {
            val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
                strokeWidth = 6f
                style = Paint.Style.STROKE
            }
            val startX = rect.left + 48f
            val endX = rect.right - 48f
            val lineY = rect.bottom - 20f
            canvas.drawLine(startX, lineY, startX + (endX - startX) * enterT, lineY, routePaint)
            for (s in 0..4) {
                val px = startX + (endX - startX) * (s / 4f)
                bgPaint.color = Color.argb(alpha, 255, 255, 255)
                canvas.drawCircle(px, lineY, 7f, bgPaint)
            }
        }

        textPaint.color = Color.argb(alpha, 255, 255, 255)
        textPaint.textSize = videoWidth * 0.048f * layer.scale
        canvas.drawText(
            layer.title,
            cx,
            cy - if (layer.subtitle.isNotBlank()) cardH * 0.06f else -cardH * 0.12f,
            textPaint
        )

        if (layer.subtitle.isNotBlank()) {
            subPaint.color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
            subPaint.textSize = videoWidth * 0.030f * layer.scale
            canvas.drawText(layer.subtitle, cx, cy + cardH * 0.28f, subPaint)
        }
    }

    private fun drawCaptionSegment(seg: CaptionSegment, currentMs: Long) {
        val style = CaptionLibrary.styles.firstOrNull { it.id == seg.styleId }
        val primaryColor = safeColor(style?.primaryColorHex, Color.WHITE)
        val highlightColor = safeColor(style?.highlightColorHex, Color.parseColor("#FFD600"))
        val anim = style?.animation ?: CaptionAnimation.WORD_POP
        val bgHex = style?.backgroundHex
        val segElapsed = (currentMs - seg.startMs).coerceAtLeast(0L)
        val enterProgress = (segElapsed.toFloat() / 220f).coerceIn(0f, 1f)

        val slideY = when (anim) {
            CaptionAnimation.SLIDE_UP -> (1f - enterProgress) * (videoHeight * 0.04f)
            else -> 0f
        }
        val baseY = videoHeight * seg.yPositionRatio + slideY
        val fontSize = videoWidth * 0.056f * ((style?.fontSizeSp ?: 26f) / 26f).coerceIn(0.85f, 1.25f)

        if (seg.replaceWithTranslation && !seg.translatedText.isNullOrBlank()) {
            val sp = SpannableStringBuilder(seg.translatedText)
            sp.setSpan(ForegroundColorSpan(highlightColor), 0, sp.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            drawSpannablePill(sp, baseY, bgHex, fontSize, alpha = (enterProgress * 255).toInt(), glowRadius = 8f)
            return
        }

        val activeIdx = seg.words.indexOfFirst { currentMs in it.startMs..it.endMs }
            .let { if (it >= 0) it else seg.words.indexOfLast { w -> currentMs >= w.startMs }.coerceAtLeast(0) }

        val visibleWords = if (anim == CaptionAnimation.TYPEWRITER) {
            seg.words.take((activeIdx + 1).coerceAtLeast(1))
        } else {
            seg.words
        }

        // True per-word SpannableStringBuilder coloring ONLY the active spoken word
        val spannable = SpannableStringBuilder()
        visibleWords.forEachIndexed { idx, w ->
            val rawTxt = if (style?.uppercase == true) w.text.uppercase() else w.text
            val emojiPart = if (style?.autoEmoji != false && !w.emoji.isNullOrBlank()) " ${w.emoji}" else ""
            val token = "$rawTxt$emojiPart"
            val start = spannable.length
            spannable.append(token)
            val end = spannable.length

            val isActive = idx == activeIdx
            val isSpokenAlready = idx <= activeIdx
            val wordColor = when (anim) {
                CaptionAnimation.KARAOKE_FILL -> if (isSpokenAlready) highlightColor else primaryColor
                else -> if (isActive) highlightColor else primaryColor
            }
            spannable.setSpan(ForegroundColorSpan(wordColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            if (isActive && (anim == CaptionAnimation.WORD_POP || anim == CaptionAnimation.BOUNCE_SCALE)) {
                val wordElapsed = (currentMs - w.startMs).coerceAtLeast(0L)
                val pulse = if (anim == CaptionAnimation.BOUNCE_SCALE) {
                    1.18f - (wordElapsed.coerceAtMost(180L) / 180f) * 0.12f
                } else {
                    1.14f
                }
                spannable.setSpan(RelativeSizeSpan(pulse), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

            if (idx < visibleWords.lastIndex) spannable.append(" ")
        }

        val glowRadius = when (anim) {
            CaptionAnimation.GLOW_PULSE -> 14f + sin(currentMs / 110.0).toFloat() * 6f
            else -> 8f
        }
        val alpha = if (anim == CaptionAnimation.SLIDE_UP) (enterProgress * 255).toInt() else 255

        drawSpannablePill(spannable, baseY, bgHex ?: "#AA090A0F", fontSize, alpha, glowRadius, highlightColor)

        if (seg.showTranslationBelow && !seg.translatedText.isNullOrBlank()) {
            subPaint.color = Color.argb((alpha * 0.9f).toInt(), 226, 232, 240)
            subPaint.textSize = videoWidth * 0.032f
            canvas.drawText(seg.translatedText, videoWidth / 2f, baseY + fontSize * 1.55f, subPaint)
        }
    }

    private fun drawSpannablePill(
        text: CharSequence,
        centerY: Float,
        bgHex: String?,
        fontSize: Float,
        alpha: Int,
        glowRadius: Float,
        glowColor: Int = Color.BLACK
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontSize
            typeface = customTypeface
            this.alpha = alpha
            setShadowLayer(glowRadius, 0f, 3f, if (glowRadius > 10f) glowColor else Color.argb(210, 0, 0, 0))
        }
        val maxWidth = (videoWidth * 0.88f).toInt().coerceAtLeast(120)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()

        val textHeight = layout.height.toFloat()
        val padH = videoWidth * 0.045f
        val padV = fontSize * 0.36f
        val rect = RectF(
            (videoWidth - maxWidth) / 2f - padH / 2f,
            centerY - textHeight / 2f - padV,
            (videoWidth + maxWidth) / 2f + padH / 2f,
            centerY + textHeight / 2f + padV
        )

        if (bgHex != null) {
            val baseBg = safeColor(bgHex, Color.argb(175, 0, 0, 0))
            bgPaint.color = Color.argb(
                ((Color.alpha(baseBg) * alpha) / 255).coerceIn(0, 255),
                Color.red(baseBg),
                Color.green(baseBg),
                Color.blue(baseBg)
            )
            canvas.drawRoundRect(rect, 28f, 28f, bgPaint)
        }

        canvas.save()
        canvas.translate((videoWidth - maxWidth) / 2f, centerY - textHeight / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun loadCustomTypeface(fontPath: String?): Typeface {
        if (!fontPath.isNullOrBlank()) {
            runCatching {
                val file = File(fontPath)
                if (file.exists()) return Typeface.createFromFile(file)
            }
        }
        return Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun loadLogoBitmap(logoPath: String?): Bitmap? {
        if (logoPath.isNullOrBlank()) return null
        return runCatching {
            val file = File(logoPath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()
    }

    private fun safeColor(hex: String?, fallback: Int): Int {
        if (hex.isNullOrBlank()) return fallback
        return runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
    }

    override fun release() {
        super.release()
        if (!canvasBitmap.isRecycled) canvasBitmap.recycle()
        logoBitmap?.let { if (!it.isRecycled) it.recycle() }
    }
}
