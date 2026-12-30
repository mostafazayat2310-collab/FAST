package com.editfastpro.app.engine

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.RgbMatrix
import com.editfastpro.app.data.model.VideoEffectType

/**
 * Real Media3 GPU 4x4 RGB color grading matrices for cinematic LUTs.
 */
@OptIn(UnstableApi::class)
object ColorLutMatrices {

    fun matrixFor(effect: VideoEffectType): RgbMatrix? = when (effect) {
        VideoEffectType.TEAL_ORANGE -> RgbMatrix { _, _ ->
            floatArrayOf(
                1.12f, 0.04f, -0.05f, 0f,
                0.00f, 1.00f, 0.04f, 0f,
                -0.06f, 0.08f, 1.15f, 0f,
                0f, 0f, 0f, 1f
            )
        }
        VideoEffectType.WARM_GOLD -> RgbMatrix { _, _ ->
            floatArrayOf(
                1.15f, 0.06f, 0.00f, 0f,
                0.02f, 1.04f, 0.00f, 0f,
                0.00f, 0.00f, 0.86f, 0f,
                0f, 0f, 0f, 1f
            )
        }
        VideoEffectType.COOL_CYBER -> RgbMatrix { _, _ ->
            floatArrayOf(
                0.90f, 0.00f, 0.08f, 0f,
                0.02f, 1.06f, 0.08f, 0f,
                0.05f, 0.05f, 1.22f, 0f,
                0f, 0f, 0f, 1f
            )
        }
        VideoEffectType.VHS_RETRO -> RgbMatrix { _, _ ->
            floatArrayOf(
                1.08f, 0.08f, 0.04f, 0f,
                0.04f, 0.96f, 0.02f, 0f,
                0.02f, 0.04f, 0.84f, 0f,
                0f, 0f, 0f, 1f
            )
        }
        VideoEffectType.CINEMATIC_LUT -> RgbMatrix { _, _ ->
            floatArrayOf(
                1.06f, 0.02f, -0.02f, 0f,
                0.00f, 1.02f, 0.02f, 0f,
                -0.02f, 0.04f, 1.08f, 0f,
                0f, 0f, 0f, 1f
            )
        }
        else -> null
    }
}
