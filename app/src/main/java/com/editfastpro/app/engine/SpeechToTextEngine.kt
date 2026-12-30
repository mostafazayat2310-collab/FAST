package com.editfastpro.app.engine

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import com.editfastpro.app.data.model.BrandKit
import com.editfastpro.app.data.model.CaptionSegment
import com.editfastpro.app.data.model.CaptionWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Full Speech-to-Text, Translation & Offline AI Voice-Over Engine (v3.1).
 * - PRIMARY (Default): Gemini 2.0 Flash Audio-to-Captions (ONE single free Google AI Studio key
 *   does Captions + Translation + AI Timeline Agent — works reliably in Egypt!).
 * - OPTIONAL: Groq Whisper (`whisper-large-v3-turbo`) or OpenAI Whisper (`whisper-1`).
 * - Offline free Android `TextToSpeech.synthesizeToFile()` voice-over generator.
 */
object SpeechToTextEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun transcribeWavToCaptions(
        wavFile: File,
        brandKit: BrandKit,
        styleId: String = "yellow_pop"
    ): Result<List<CaptionSegment>> = withContext(Dispatchers.IO) {
        val useGemini = brandKit.sttProvider.lowercase() == "gemini" ||
            (brandKit.sttApiKey.isBlank() && brandKit.aiApiKey.isNotBlank())

        if (useGemini) {
            return@withContext transcribeWithGemini(wavFile, brandKit, styleId)
        }

        if (brandKit.sttApiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("أضف مفتاح Gemini API (موصى به) من Google AI Studio في شاشة الإعدادات لتفعيل الكابشن التلقائي.")
            )
        }

        val isGroq = brandKit.sttProvider.lowercase() != "openai"
        val endpoint = if (isGroq) {
            "https://api.groq.com/openai/v1/audio/transcriptions"
        } else {
            "https://api.openai.com/v1/audio/transcriptions"
        }
        val modelName = if (isGroq) "whisper-large-v3-turbo" else "whisper-1"
        val langCode = brandKit.defaultDialect.substringBefore("-").ifBlank { "ar" }

        val dialectPrompt = when (brandKit.defaultDialect) {
            "ar-EG" -> "تفريغ دقيق باللهجة المصرية العامية مع علامات ترقيم واضحة."
            "ar-SA" -> "تفريغ دقيق باللهجة الخليجية السعودية."
            "ar-LB" -> "تفريغ دقيق باللهجة الشامية."
            else -> ""
        }

        val bodyBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", wavFile.name, wavFile.asRequestBody("audio/wav".toMediaType()))
            .addFormDataPart("model", modelName)
            .addFormDataPart("language", langCode)
            .addFormDataPart("response_format", "verbose_json")
            .addFormDataPart("timestamp_granularities[]", "word")
            .addFormDataPart("timestamp_granularities[]", "segment")

        if (dialectPrompt.isNotBlank()) {
            bodyBuilder.addFormDataPart("prompt", dialectPrompt)
        }

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${brandKit.sttApiKey.trim()}")
            .post(bodyBuilder.build())
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("خطأ التفريغ (${response.code}): ${raw.take(180)}")
                }
                parseWhisperJsonToSegments(raw, styleId)
            }
        }
    }

    /**
     * Transcribes mono 16kHz WAV directly using Gemini 2.0 Flash multimodal audio input.
     * Works with ONE single free API key from aistudio.google.com/apikey.
     */
    private fun transcribeWithGemini(
        wavFile: File,
        brandKit: BrandKit,
        styleId: String
    ): Result<List<CaptionSegment>> {
        val apiKey = brandKit.aiApiKey.trim()
        if (apiKey.isBlank()) {
            return Result.failure(
                IllegalStateException("أضف مفتاح Gemini API في شاشة الإعدادات لتشغيل الكابشن التلقائي.")
            )
        }
        val dialectDesc = when (brandKit.defaultDialect) {
            "ar-EG" -> "Egyptian Arabic (عامية مصرية)"
            "ar-SA" -> "Gulf Arabic (لهجة خليجية)"
            "ar-LB" -> "Levantine Arabic (لهجة شامية)"
            else -> "English"
        }

        return runCatching {
            val base64Audio = Base64.encodeToString(wavFile.readBytes(), Base64.NO_WRAP)
            val prompt = """
                Listen carefully to this audio in $dialectDesc and transcribe every spoken word accurately with timestamps in seconds.
                Return ONLY a valid JSON array (no markdown fences, no commentary) where each object has:
                {"word": "الكلمة", "start": 0.0, "end": 0.45}
            """.trimIndent()

            val parts = JSONArray()
                .put(JSONObject().put("text", prompt))
                .put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "audio/wav")
                            .put("data", base64Audio)
                    )
                )

            val payload = JSONObject().put(
                "contents",
                JSONArray().put(JSONObject().put("parts", parts))
            )

            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("خطأ Gemini (${resp.code}): ${raw.take(180)}")
                }
                val text = JSONObject(raw)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()

                val startIdx = text.indexOf('[')
                val endIdx = text.lastIndexOf(']')
                if (startIdx < 0 || endIdx <= startIdx) {
                    throw IllegalStateException("لم يُرجع Gemini قائمة كلمات صالحة.")
                }
                val arr = JSONArray(text.substring(startIdx, endIdx + 1))
                val allWords = mutableListOf<CaptionWord>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val wordTxt = obj.optString("word").trim()
                    if (wordTxt.isBlank()) continue
                    val startMs = (obj.optDouble("start", i * 0.35) * 1000.0).toLong().coerceAtLeast(0L)
                    val endMs = (obj.optDouble("end", startMs / 1000.0 + 0.32) * 1000.0).toLong()
                        .coerceAtLeast(startMs + 120L)
                    allWords.add(
                        CaptionWord(
                            text = wordTxt,
                            startMs = startMs,
                            endMs = endMs,
                            emoji = CaptionLibrary.suggestEmoji(wordTxt)
                        )
                    )
                }
                allWords.chunked(4).map { chunk ->
                    CaptionSegment(words = chunk, styleId = styleId)
                }
            }
        }
    }

    private fun parseWhisperJsonToSegments(rawJson: String, styleId: String): List<CaptionSegment> {
        val root = JSONObject(rawJson)
        val wordsArray = root.optJSONArray("words")
        if (wordsArray != null && wordsArray.length() > 0) {
            val allWords = mutableListOf<CaptionWord>()
            for (i in 0 until wordsArray.length()) {
                val obj = wordsArray.getJSONObject(i)
                val wordTxt = obj.optString("word").trim()
                if (wordTxt.isBlank()) continue
                val startMs = (obj.optDouble("start", 0.0) * 1000.0).toLong()
                val endMs = (obj.optDouble("end", 0.25) * 1000.0).toLong().coerceAtLeast(startMs + 120L)
                allWords.add(
                    CaptionWord(
                        text = wordTxt,
                        startMs = startMs,
                        endMs = endMs,
                        emoji = CaptionLibrary.suggestEmoji(wordTxt)
                    )
                )
            }
            return allWords.chunked(4).map { chunk ->
                CaptionSegment(words = chunk, styleId = styleId)
            }
        }

        val segsArray = root.optJSONArray("segments") ?: JSONArray()
        val result = mutableListOf<CaptionSegment>()
        for (i in 0 until segsArray.length()) {
            val obj = segsArray.getJSONObject(i)
            val txt = obj.optString("text").trim()
            if (txt.isBlank()) continue
            val startMs = (obj.optDouble("start", 0.0) * 1000.0).toLong()
            val endMs = (obj.optDouble("end", 1.0) * 1000.0).toLong().coerceAtLeast(startMs + 300L)
            val tokens = txt.split(Regex("\\s+"))
            val step = ((endMs - startMs) / tokens.size.coerceAtLeast(1)).coerceAtLeast(120L)
            val words = tokens.mapIndexed { idx, w ->
                CaptionWord(
                    text = w,
                    startMs = startMs + idx * step,
                    endMs = startMs + (idx + 1) * step,
                    emoji = CaptionLibrary.suggestEmoji(w)
                )
            }
            result.add(CaptionSegment(words = words, styleId = styleId))
        }
        return result
    }

    suspend fun translateCaptionsWithGemini(
        captions: List<CaptionSegment>,
        targetLang: String,
        geminiApiKey: String
    ): List<CaptionSegment> = withContext(Dispatchers.IO) {
        if (geminiApiKey.isBlank() || captions.isEmpty()) return@withContext captions
        val lines = captions.map { it.fullText }
        val prompt = """
            Translate each line into $targetLang accurately and naturally for short-form video subtitles.
            Return ONLY a JSON array of strings with the exact same length (${lines.size}).
            Lines: ${JSONArray(lines)}
        """.trimIndent()

        val bodyJson = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            )
        )
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${geminiApiKey.trim()}")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val text = JSONObject(raw)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()
                val jsonStart = text.indexOf('[')
                val jsonEnd = text.lastIndexOf(']')
                if (jsonStart < 0 || jsonEnd <= jsonStart) return@withContext captions
                val arr = JSONArray(text.substring(jsonStart, jsonEnd + 1))
                captions.mapIndexed { idx, seg ->
                    val tr = arr.optString(idx, seg.translatedText ?: "")
                    seg.copy(translatedText = tr.ifBlank { seg.translatedText })
                }
            }
        }.getOrDefault(captions)
    }

    suspend fun synthesizeVoiceOverOffline(
        context: Context,
        scriptText: String,
        languageTag: String = "ar",
        outFile: File
    ): Boolean = suspendCancellableCoroutine { cont ->
        var ttsRef: TextToSpeech? = null
        ttsRef = TextToSpeech(context.applicationContext) { status ->
            if (status != TextToSpeech.SUCCESS) {
                if (cont.isActive) cont.resume(false)
                ttsRef?.shutdown()
                return@TextToSpeech
            }
            val tts = ttsRef ?: return@TextToSpeech
            val locale = if (languageTag.startsWith("ar")) Locale("ar", "EG") else Locale.US
            tts.language = locale
            val utteranceId = "vo_${System.currentTimeMillis()}"
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId) {
                        if (cont.isActive) cont.resume(outFile.exists() && outFile.length() > 100L)
                        tts.shutdown()
                    }
                }
                override fun onError(id: String?) {
                    if (id == utteranceId) {
                        if (cont.isActive) cont.resume(false)
                        tts.shutdown()
                    }
                }
            })
            val res = tts.synthesizeToFile(scriptText, Bundle(), outFile, utteranceId)
            if (res != TextToSpeech.SUCCESS) {
                if (cont.isActive) cont.resume(false)
                tts.shutdown()
            }
        }
    }
}
