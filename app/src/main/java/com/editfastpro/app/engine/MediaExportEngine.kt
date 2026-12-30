package com.editfastpro.app.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.TextureOverlay
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.editfastpro.app.data.model.BrandKit
import com.editfastpro.app.data.model.EditProject
import com.editfastpro.app.data.model.ExportConfig
import com.editfastpro.app.data.model.VideoEffectType
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(UnstableApi::class)
class MediaExportEngine(private val context: Context) {

    private var transformer: Transformer? = null
    private var progressJob: Job? = null

    fun exportProject(
        project: EditProject,
        config: ExportConfig,
        brandKit: BrandKit,
        scope: CoroutineScope,
        onProgress: (Float) -> Unit,
        onCompleted: (Uri?) -> Unit,
        onError: (String) -> Unit
    ) {
        if (project.clips.isEmpty()) {
            onError("لا توجد مقاطع فيديو في المشروع للتصدير.")
            return
        }

        val outFile = File(
            context.cacheDir,
            "EditFastPro_${System.currentTimeMillis()}.mp4"
        )

        val targetW = (config.aspectRatio.width * config.resolution.scaleFactor).toInt().coerceAtLeast(360)
        val targetH = (config.aspectRatio.height * config.resolution.scaleFactor).toInt().coerceAtLeast(360)

        val burnOverlay = TimelineCanvasOverlay(
            project = project,
            config = config,
            brandKit = brandKit,
            videoWidth = targetW,
            videoHeight = targetH
        )
        val overlayEffect = OverlayEffect(listOf<TextureOverlay>(burnOverlay))
        // 1) Primary video sequence (clips + aspect ratio + smart zoom + GPU RGB LUT + burn-in overlays)
        val videoItems = project.clips.map { clip ->
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.sourceStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.sourceEndMs.coerceAtLeast(clip.sourceStartMs + 100L))
                        .build()
                )
                .build()

            val videoEffects = buildList<Effect> {
                add(
                    Presentation.createForWidthAndHeight(
                        targetW,
                        targetH,
                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                    )
                )
                if (clip.zoomScale > 1.01f) {
                    add(
                        ScaleAndRotateTransformation.Builder()
                            .setScale(clip.zoomScale, clip.zoomScale)
                            .build()
                    )
                }
                when (clip.effect) {
                    VideoEffectType.HIGH_CONTRAST_BW -> {
                        add(RgbFilter.createGrayscaleFilter())
                        add(Contrast(0.28f))
                    }
                    else -> {
                        ColorLutMatrices.matrixFor(clip.effect)?.let { add(it) }
                    }
                }
                if (config.burnInCaptions || config.burnInMotions || config.includeBrandWatermark) {
                    add(overlayEffect)
                }
            }

            EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(emptyList(), videoEffects))
                .setRemoveAudio(clip.volume <= 0.01f)
                .build()
        }

        val sequences = mutableListOf(EditedMediaItemSequence(videoItems))

        // 2) Mix Voice-Over / TTS / Music audio tracks into final MP4!
        val extraAudioItems = project.audioTracks.mapNotNull { track ->
            runCatching {
                val uri = Uri.parse(track.uriString)
                val item = MediaItem.Builder().setUri(uri).build()
                EditedMediaItem.Builder(item)
                    .setRemoveVideo(true)
                    .build()
            }.getOrNull()
        }
        if (extraAudioItems.isNotEmpty()) {
            sequences.add(EditedMediaItemSequence(extraAudioItems))
        }

        val composition = Composition.Builder(sequences).build()

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                progressJob?.cancel()
                onProgress(1f)
                val savedUri = saveMp4ToGallery(outFile, project.name)
                onCompleted(savedUri)
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                progressJob?.cancel()
                onError(exportException.localizedMessage ?: "حدث خطأ أثناء التصدير")
            }
        }

        transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(listener)
            .build()

        transformer?.start(composition, outFile.absolutePath)

        progressJob = scope.launch(Dispatchers.Main) {
            val holder = ProgressHolder()
            while (true) {
                val state = transformer?.getProgress(holder) ?: Transformer.PROGRESS_STATE_NOT_STARTED
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                }
                delay(180L)
            }
        }
    }

    fun cancelExport() {
        progressJob?.cancel()
        transformer?.cancel()
        transformer = null
    }

    private fun saveMp4ToGallery(sourceFile: File, projectName: String): Uri? {
        val safeName = projectName.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").ifBlank { "EditFastPro" }
        val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/EditFastPro")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Exception) {
            null
        }
    }
}
