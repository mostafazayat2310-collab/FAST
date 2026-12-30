package com.editfastpro.app.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.editfastpro.app.data.model.BehindPersonEffect
import com.google.mlkit.vision.segmentation.SegmentationMask
import kotlin.math.sin

/**
 * Mask-aware compositor that draws animated "Lines Behind You" or "Wave Behind"
 * strictly behind the segmented speaker silhouette using ML Kit Selfie Segmentation.
 */
object BehindPersonRenderer {

    suspend fun compositeBehindPerson(
        sourceFrame: Bitmap,
        effect: BehindPersonEffect,
        phaseRad: Float = 0f,
        accentColor: Int = Color.parseColor("#00E5FF")
    ): Bitmap {
        if (effect == BehindPersonEffect.NONE) return sourceFrame
        val mask: SegmentationMask = SegmentationEngine.extractPersonMask(sourceFrame) ?: return sourceFrame

        val w = sourceFrame.width
        val h = sourceFrame.height
        val output = sourceFrame.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)

        // 1) Draw animated lines/waves over the frame
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.008f).coerceAtLeast(4f)
            strokeCap = Paint.Cap.ROUND
            alpha = 205
        }

        when (effect) {
            BehindPersonEffect.LINES_BEHIND_YOU -> {
                for (i in 0..6) {
                    val y = h * (0.18f + i * 0.11f) + sin(phaseRad + i * 0.7f) * 18f
                    canvas.drawLine(0f, y, w.toFloat(), y - h * 0.06f, paint)
                }
            }
            BehindPersonEffect.WAVE_BEHIND -> {
                for (band in 0..3) {
                    val path = Path()
                    val baseY = h * (0.30f + band * 0.14f)
                    for (x in 0..w step 24) {
                        val waveY = baseY + sin((x / 90f) + phaseRad + band) * 32f
                        if (x == 0) path.moveTo(x.toFloat(), waveY) else path.lineTo(x.toFloat(), waveY)
                    }
                    canvas.drawPath(path, paint)
                }
            }
            BehindPersonEffect.NEON_OUTLINE -> {
                // Handled by mask alpha below
            }
            BehindPersonEffect.NONE -> Unit
        }

        // 2) Re-draw only the foreground person pixels on top of the lines
        val maskBuf = mask.buffer
        maskBuf.rewind()
        val mw = mask.width
        val mh = mask.height

        val fgBitmap = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888)
        val maskPixels = IntArray(mw * mh)
        for (i in 0 until mw * mh) {
            val fgConfidence = maskBuf.float
            val alpha = if (fgConfidence > 0.55f) 255 else 0
            maskPixels[i] = Color.argb(alpha, 255, 255, 255)
        }
        fgBitmap.setPixels(maskPixels, 0, mw, 0, 0, mw, mh)
        val scaledMask = Bitmap.createScaledBitmap(fgBitmap, w, h, true)

        val personLayer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pCanvas = Canvas(personLayer)
        pCanvas.drawBitmap(sourceFrame, 0f, 0f, null)
        val xferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        pCanvas.drawBitmap(scaledMask, 0f, 0f, xferPaint)

        canvas.drawBitmap(personLayer, 0f, 0f, null)
        fgBitmap.recycle()
        scaledMask.recycle()
        personLayer.recycle()
        return output
    }
}
