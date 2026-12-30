package com.editfastpro.app.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.editfastpro.app.data.model.CaptionSegment
import com.editfastpro.app.data.model.VideoClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

data class SilenceRange(val startMs: Long, val endMs: Long)

object AudioDspEngine {

    private val arabicFillerWords = setOf(
        "آآ", "أأ", "إمم", "امم", "ممم", "يعني", "أه", "اه", "um", "uh", "erm", "hmm", "like"
    )

    /**
     * Decodes a video/audio track to mono RMS dB energy windows directly on-device
     * and returns non-silent keep ranges for Auto-Cut.
     */
    suspend fun detectSpeechRanges(
        context: Context,
        uri: Uri,
        totalDurationMs: Long,
        thresholdDb: Float = -34f,
        minSilenceMs: Long = 350L,
        paddingMs: Long = 90L
    ): List<Pair<Long, Long>> = withContext(Dispatchers.IO) {
        val windowMs = 50L
        val dbLevels = extractRmsDbPerWindow(context, uri, windowMs)
        if (dbLevels.isEmpty()) {
            return@withContext listOf(0L to totalDurationMs.coerceAtLeast(1000L))
        }

        val silentRanges = mutableListOf<SilenceRange>()
        var silenceStartIdx: Int? = null

        for (i in dbLevels.indices) {
            val isSilent = dbLevels[i] < thresholdDb
            if (isSilent && silenceStartIdx == null) {
                silenceStartIdx = i
            } else if (!isSilent && silenceStartIdx != null) {
                val startMs = silenceStartIdx * windowMs
                val endMs = i * windowMs
                if (endMs - startMs >= minSilenceMs) {
                    silentRanges.add(SilenceRange(startMs, endMs))
                }
                silenceStartIdx = null
            }
        }
        if (silenceStartIdx != null) {
            val startMs = silenceStartIdx * windowMs
            val endMs = dbLevels.size * windowMs
            if (endMs - startMs >= minSilenceMs) {
                silentRanges.add(SilenceRange(startMs, endMs))
            }
        }

        val keepRanges = mutableListOf<Pair<Long, Long>>()
        var cursor = 0L
        val effectiveEnd = maxOf(totalDurationMs, dbLevels.size * windowMs)

        for (silence in silentRanges) {
            val keepEnd = (silence.startMs + paddingMs).coerceAtMost(effectiveEnd)
            if (keepEnd - cursor >= 200L) {
                keepRanges.add(cursor to keepEnd)
            }
            cursor = (silence.endMs - paddingMs).coerceAtLeast(cursor)
        }
        if (effectiveEnd - cursor >= 200L) {
            keepRanges.add(cursor to effectiveEnd)
        }

        if (keepRanges.isEmpty()) listOf(0L to effectiveEnd) else keepRanges
    }

    /**
     * Extracts audio track from any video URI into a clean mono 16-bit PCM WAV file,
     * optionally running the on-device high-pass + noise gate voice cleaner.
     * Ideal for feeding Groq/OpenAI Whisper STT with ultra-clear audio.
     */
    suspend fun extractAudioToWav(
        context: Context,
        uri: Uri,
        outFile: File,
        applyNoiseClean: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val pcmStream = ByteArrayOutputStream()
        var sampleRate = 16000
        try {
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex == -1 || format == null) return@withContext false

            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext false
            sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val monoShorts = ArrayList<Short>(sampleRate * 10)

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sz = extractor.readSampleData(inBuf, 0)
                        if (sz < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        val sb = outBuf.asShortBuffer()
                        val total = sb.remaining()
                        var i = 0
                        while (i < total) {
                            var sum = 0
                            for (c in 0 until channels) {
                                if (i + c < total) sum += sb.get(i + c).toInt()
                            }
                            monoShorts.add((sum / channels.coerceAtLeast(1)).toShort())
                            i += channels
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            // Downsample to 16kHz for compact, fast Whisper uploads
            val targetRate = 16000
            val stride = (sampleRate.toFloat() / targetRate).coerceAtLeast(1f)
            val targetCount = (monoShorts.size / stride).toInt().coerceAtLeast(1)
            val resampled = ShortArray(targetCount) { idx ->
                val srcIdx = (idx * stride).toInt().coerceIn(0, monoShorts.lastIndex)
                monoShorts[srcIdx]
            }

            val finalPcm = if (applyNoiseClean) {
                cleanPcmVoiceBuffer(resampled, targetRate)
            } else {
                resampled
            }

            val byteBuf = ByteBuffer.allocate(finalPcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            finalPcm.forEach { byteBuf.putShort(it) }
            pcmStream.write(byteBuf.array())

            writeWavFile(outFile, pcmStream.toByteArray(), targetRate, 1, 16)
            true
        } catch (_: Exception) {
            false
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private fun writeWavFile(
        outFile: File,
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }
        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            fos.write(pcmData)
        }
    }

    suspend fun extractWaveform(
        context: Context,
        uri: Uri,
        barCount: Int = 80
    ): List<Float> = withContext(Dispatchers.IO) {
        val dbLevels = extractRmsDbPerWindow(context, uri, windowMs = 60L)
        if (dbLevels.isEmpty()) return@withContext List(barCount) { 0.25f }
        val step = (dbLevels.size.toFloat() / barCount).coerceAtLeast(1f)
        List(barCount) { idx ->
            val from = (idx * step).toInt().coerceIn(0, dbLevels.lastIndex)
            val to = ((idx + 1) * step).toInt().coerceIn(from + 1, dbLevels.size)
            val avgDb = dbLevels.subList(from, to).average().toFloat()
            ((avgDb + 60f) / 60f).coerceIn(0.08f, 1.0f)
        }
    }

    fun removeFillerWords(captions: List<CaptionSegment>): Pair<List<CaptionSegment>, Int> {
        var removedCount = 0
        val updated = captions.mapNotNull { seg ->
            val filtered = seg.words.filterNot { word ->
                val clean = word.text.trim().lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                val isFiller = word.isFillerWord || clean in arabicFillerWords
                if (isFiller) removedCount++
                isFiller
            }
            if (filtered.isEmpty()) null else seg.copy(words = filtered)
        }
        return updated to removedCount
    }

    fun removeRepeatsKeepLastTake(captions: List<CaptionSegment>): Pair<List<CaptionSegment>, Int> {
        if (captions.size < 2) return captions to 0
        val result = mutableListOf<CaptionSegment>()
        var removed = 0
        for (i in captions.indices) {
            val currentNorm = normalizeArabic(captions[i].fullText)
            val nextNorm = captions.getOrNull(i + 1)?.let { normalizeArabic(it.fullText) }
            if (nextNorm != null && similarity(currentNorm, nextNorm) >= 0.72f) {
                removed++
            } else {
                result.add(captions[i])
            }
        }
        return result to removed
    }

    fun applyKeepRangesToClip(clip: VideoClip, keepRanges: List<Pair<Long, Long>>): List<VideoClip> {
        var timelineCursor = clip.timelineStartMs
        return keepRanges.mapIndexed { index, (start, end) ->
            val clampedStart = start.coerceIn(clip.sourceStartMs, clip.sourceEndMs)
            val clampedEnd = end.coerceIn(clampedStart + 100L, clip.sourceEndMs)
            val part = clip.copy(
                id = "${clip.id}_cut_$index",
                label = "${clip.label} #${index + 1}",
                sourceStartMs = clampedStart,
                sourceEndMs = clampedEnd,
                timelineStartMs = timelineCursor
            )
            timelineCursor += part.durationMs
            part
        }
    }

    /**
     * Spectral noise gate + 85Hz high-pass rumble removal for clean vocal tracks.
     */
    fun cleanPcmVoiceBuffer(
        samples: ShortArray,
        sampleRate: Int,
        gateThresholdDb: Float = -42f
    ): ShortArray {
        val out = ShortArray(samples.size)
        val rc = 1.0f / (2.0f * Math.PI.toFloat() * 85f)
        val dt = 1.0f / sampleRate
        val alpha = rc / (rc + dt)
        var prevX = 0f
        var prevY = 0f
        val thresholdAmp = Math.pow(10.0, (gateThresholdDb / 20.0)).toFloat() * Short.MAX_VALUE

        for (i in samples.indices) {
            val x = samples[i].toFloat()
            val y = alpha * (prevY + x - prevX)
            prevX = x
            prevY = y
            val gated = if (abs(y) < thresholdAmp) y * 0.10f else y * 1.18f
            out[i] = gated.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    fun computeViralScore(durationMs: Long, cutDensity: Int, hasCaptions: Boolean): Int {
        var score = 72
        if (durationMs in 15_000L..45_000L) score += 12
        if (cutDensity >= 2) score += 8
        if (hasCaptions) score += 6
        return score.coerceIn(60, 99)
    }

    private fun extractRmsDbPerWindow(context: Context, uri: Uri, windowMs: Long): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val results = mutableListOf<Float>()
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex == -1 || format == null) return emptyList()

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val samplesPerWindow = ((sampleRate * windowMs) / 1000L).toInt().coerceAtLeast(1)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var sumSq = 0.0
            var count = 0

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        val shortBuf = outBuf.asShortBuffer()
                        val totalShorts = shortBuf.remaining()
                        var i = 0
                        while (i < totalShorts) {
                            var mono = 0.0
                            for (c in 0 until channels) {
                                if (i + c < totalShorts) mono += shortBuf.get(i + c).toDouble()
                            }
                            mono /= channels.coerceAtLeast(1)
                            val norm = mono / 32768.0
                            sumSq += norm * norm
                            count++
                            if (count >= samplesPerWindow) {
                                val rms = sqrt(sumSq / count).coerceAtLeast(1e-6)
                                results.add((20.0 * log10(rms)).toFloat())
                                sumSq = 0.0
                                count = 0
                            }
                            i += channels
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }
        } catch (_: Exception) {
            return emptyList()
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
        return results
    }

    private fun normalizeArabic(text: String): String =
        text.lowercase()
            .replace(Regex("[إأآا]"), "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun similarity(a: String, b: String): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val setA = a.split(" ").toSet()
        val setB = b.split(" ").toSet()
        val intersection = setA.intersect(setB).size.toFloat()
        val union = setA.union(setB).size.toFloat()
        return if (union == 0f) 0f else intersection / union
    }
}
