package com.editfastpro.app.engine

import com.editfastpro.app.data.model.AiEditAction
import com.editfastpro.app.data.model.BehindPersonEffect
import com.editfastpro.app.data.model.BrandKit
import com.editfastpro.app.data.model.TransitionType
import com.editfastpro.app.data.model.VideoEffectType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Conversational AI Video Editing Agent.
 * Understands plain Arabic & English editing commands and converts them
 * into direct timeline mutations. Works completely offline via fast intent parsing,
 * and can optionally call Gemini / OpenAI API when the user provides a key.
 */
object AiEditorAgent {

    private val client = OkHttpClient()

    suspend fun interpretCommand(
        prompt: String,
        brandKit: BrandKit
    ): List<AiEditAction> = withContext(Dispatchers.IO) {
        val localActions = parseLocalIntents(prompt)
        if (localActions.isNotEmpty() || brandKit.aiApiKey.isBlank()) {
            return@withContext localActions.ifEmpty {
                listOf(
                    AiEditAction.AddMessageOnly(
                        "جرّب مثلاً: \"قص السكتات وضيف كابشن أصفر وزووم ونظف الصوت\" أو أضف مفتاح Gemini في الإعدادات."
                    )
                )
            }
        }
        return@withContext callGeminiPlanner(prompt, brandKit.aiApiKey)
            .ifEmpty { localActions }
    }

    private fun parseLocalIntents(raw: String): List<AiEditAction> {
        val p = raw.lowercase()
        val actions = mutableListOf<AiEditAction>()

        if (listOf("سكتات", "صمت", "فراغات", "pause", "silence", "auto cut", "autocut", "اقطع").any { it in p }) {
            actions.add(AiEditAction.AutoCutPauses())
        }
        if (listOf("حشو", "آآ", "امم", "إمم", "filler", "um", "uh").any { it in p }) {
            actions.add(AiEditAction.RemoveFillerWords)
        }
        if (listOf("تكرار", "متكرر", "اخر مره", "آخر مرة", "repeat", "last take").any { it in p }) {
            actions.add(AiEditAction.RemoveRepeatsKeepLastTake)
        }
        if (listOf("صوت", "ضوضاء", "دوشة", "صدى", "نقي", "نظف", "clean", "noise", "echo").any { it in p }) {
            actions.add(AiEditAction.CleanVoiceNoiseAndEcho)
        }
        if (listOf("زووم", "تقريب", "zoom").any { it in p }) {
            actions.add(AiEditAction.ApplySmartZooms)
        }
        if (listOf("أصفر", "اصفر", "yellow", "كابشن").any { it in p }) {
            actions.add(AiEditAction.ApplyCaptionStyle(if ("أخضر" in p || "neon" in p) "neon_green" else "yellow_pop"))
        }
        if (listOf("ترجم", "translate", "انجليزي", "english").any { it in p }) {
            actions.add(AiEditAction.TranslateCaptions("en"))
        }
        if (listOf("موشن", "اشترك", "تابع", "subscribe", "follow", "counter", "رقم").any { it in p }) {
            val tplId = when {
                "رقم" in p || "counter" in p || "عد" in p -> "counter_1"
                "مقارن" in p || "compare" in p -> "counter_2"
                "خريطة" in p || "رحل" in p || "map" in p -> "map_trip_1"
                else -> "cta_1"
            }
            actions.add(
                AiEditAction.AddMotionGraphic(
                    templateId = tplId,
                    title = if (tplId == "counter_1") "+100K" else "تابعنا للمزيد",
                    subtitle = raw.take(36)
                )
            )
        }
        if (listOf("خطوط وراك", "خطوط خلف", "lines behind").any { it in p }) {
            actions.add(AiEditAction.SetBehindPersonEffect(BehindPersonEffect.LINES_BEHIND_YOU))
        }
        if (listOf("موجة", "wave").any { it in p }) {
            actions.add(AiEditAction.SetBehindPersonEffect(BehindPersonEffect.WAVE_BEHIND))
        }
        if (listOf("ترانزيشن", "انتقال", "transition").any { it in p }) {
            val tr = when {
                "جليتش" in p || "glitch" in p -> TransitionType.GLITCH_RGB
                "فلاش" in p || "flash" in p -> TransitionType.FLASH_WHITE
                "زووم" in p || "zoom" in p -> TransitionType.ZOOM_IN_PUNCH
                else -> TransitionType.WHIP_PAN_LEFT
            }
            actions.add(AiEditAction.SetTransitionAll(tr))
        }
        if (listOf("سينمائي", "cinematic", "فلتر", "filter").any { it in p }) {
            actions.add(AiEditAction.SetVideoEffectAll(VideoEffectType.TEAL_ORANGE))
        }
        if (listOf("ريلز", "شورتس", "قسم", "highlight", "reels", "shorts").any { it in p }) {
            actions.add(AiEditAction.GenerateShortReels(targetCount = 3))
        }
        return actions
    }

    private fun callGeminiPlanner(prompt: String, apiKey: String): List<AiEditAction> {
        return try {
            val sysPrompt = """
                Convert this video editing instruction into a JSON array of action strings from:
                AUTO_CUT, REMOVE_FILLERS, REMOVE_REPEATS, CLEAN_VOICE, SMART_ZOOM, CAPTION_YELLOW, CAPTION_NEON, TRANSLATE_EN, LINES_BEHIND, WAVE_BEHIND, MOTION_CTA, MOTION_COUNTER, GENERATE_REELS.
                Return ONLY a valid JSON array. User command: $prompt
            """.trimIndent()

            val bodyJson = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", sysPrompt))
                    )
                )
            )

            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                val text = resp.body?.string() ?: return emptyList()
                val root = JSONObject(text)
                val out = root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                mapTokensToActions(out)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun mapTokensToActions(raw: String): List<AiEditAction> {
        val actions = mutableListOf<AiEditAction>()
        if ("AUTO_CUT" in raw) actions.add(AiEditAction.AutoCutPauses())
        if ("REMOVE_FILLERS" in raw) actions.add(AiEditAction.RemoveFillerWords)
        if ("REMOVE_REPEATS" in raw) actions.add(AiEditAction.RemoveRepeatsKeepLastTake)
        if ("CLEAN_VOICE" in raw) actions.add(AiEditAction.CleanVoiceNoiseAndEcho)
        if ("SMART_ZOOM" in raw) actions.add(AiEditAction.ApplySmartZooms)
        if ("CAPTION_YELLOW" in raw) actions.add(AiEditAction.ApplyCaptionStyle("yellow_pop"))
        if ("CAPTION_NEON" in raw) actions.add(AiEditAction.ApplyCaptionStyle("neon_green"))
        if ("TRANSLATE_EN" in raw) actions.add(AiEditAction.TranslateCaptions("en"))
        if ("LINES_BEHIND" in raw) actions.add(AiEditAction.SetBehindPersonEffect(BehindPersonEffect.LINES_BEHIND_YOU))
        if ("WAVE_BEHIND" in raw) actions.add(AiEditAction.SetBehindPersonEffect(BehindPersonEffect.WAVE_BEHIND))
        if ("MOTION_CTA" in raw) actions.add(AiEditAction.AddMotionGraphic("cta_1", "تابعنا الآن"))
        if ("MOTION_COUNTER" in raw) actions.add(AiEditAction.AddMotionGraphic("counter_1", "+100K", "متابع"))
        if ("GENERATE_REELS" in raw) actions.add(AiEditAction.GenerateShortReels())
        return actions
    }
}
