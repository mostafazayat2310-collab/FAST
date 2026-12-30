package com.editfastpro.app.engine

import com.editfastpro.app.data.model.CaptionAnimation
import com.editfastpro.app.data.model.CaptionStyle

object CaptionLibrary {

    val styles: List<CaptionStyle> = listOf(
        CaptionStyle("yellow_pop", "أصفر بوب", "Yellow Pop", "#FFFFFF", "#FFD600", "#AA000000", CaptionAnimation.WORD_POP, 26f, false, true, "Reels"),
        CaptionStyle("yellow_pop_v2", "أصفر بوب بولد كبير", "Yellow Pop V2", "#FFFFFF", "#FFD600", "#AA000000", CaptionAnimation.KARAOKE_FILL, 30f, true, true, "Reels"),
        CaptionStyle("yellow_pop_v3", "أصفر بوب هادي", "Yellow Pop V3", "#FFFFFF", "#FFD600", "#AA000000", CaptionAnimation.SLIDE_UP, 23f, false, true, "Reels"),
        CaptionStyle("yellow_pop_v4", "أصفر بوب ريلز سريع", "Yellow Pop V4", "#FFFFFF", "#FFD600", null, CaptionAnimation.TYPEWRITER, 28f, false, true, "Reels"),
        CaptionStyle("neon_green", "نيون أخضر", "Neon Green", "#FFFFFF", "#00FF9D", "#88000000", CaptionAnimation.GLOW_PULSE, 26f, false, true, "TikTok"),
        CaptionStyle("neon_green_v2", "نيون أخضر بولد كبير", "Neon Green V2", "#FFFFFF", "#00FF9D", "#88000000", CaptionAnimation.BOUNCE_SCALE, 30f, true, true, "TikTok"),
        CaptionStyle("neon_green_v3", "نيون أخضر هادي", "Neon Green V3", "#FFFFFF", "#00FF9D", "#88000000", CaptionAnimation.NONE, 23f, false, true, "TikTok"),
        CaptionStyle("neon_green_v4", "نيون أخضر ريلز سريع", "Neon Green V4", "#FFFFFF", "#00FF9D", null, CaptionAnimation.WORD_POP, 28f, false, true, "TikTok"),
        CaptionStyle("hormozi_cyan", "هورموزي سيان", "Hormozi Cyan", "#FFFFFF", "#00E5FF", null, CaptionAnimation.BOUNCE_SCALE, 26f, false, true, "Reels"),
        CaptionStyle("hormozi_cyan_v2", "هورموزي سيان بولد كبير", "Hormozi Cyan V2", "#FFFFFF", "#00E5FF", null, CaptionAnimation.SLIDE_UP, 30f, true, true, "Reels"),
        CaptionStyle("hormozi_cyan_v3", "هورموزي سيان هادي", "Hormozi Cyan V3", "#FFFFFF", "#00E5FF", null, CaptionAnimation.TYPEWRITER, 23f, false, true, "Reels"),
        CaptionStyle("hormozi_cyan_v4", "هورموزي سيان ريلز سريع", "Hormozi Cyan V4", "#FFFFFF", "#00E5FF", null, CaptionAnimation.GLOW_PULSE, 28f, false, true, "Reels"),
        CaptionStyle("karaoke_violet", "كاريوكي موف", "Karaoke Violet", "#E2E8F0", "#B388FF", "#AA12121F", CaptionAnimation.KARAOKE_FILL, 26f, false, true, "Podcast"),
        CaptionStyle("karaoke_violet_v2", "كاريوكي موف بولد كبير", "Karaoke Violet V2", "#E2E8F0", "#B388FF", "#AA12121F", CaptionAnimation.NONE, 30f, true, true, "Podcast"),
        CaptionStyle("karaoke_violet_v3", "كاريوكي موف هادي", "Karaoke Violet V3", "#E2E8F0", "#B388FF", "#AA12121F", CaptionAnimation.WORD_POP, 23f, false, true, "Podcast"),
        CaptionStyle("karaoke_violet_v4", "كاريوكي موف ريلز سريع", "Karaoke Violet V4", "#E2E8F0", "#B388FF", null, CaptionAnimation.KARAOKE_FILL, 28f, false, true, "Podcast"),
        CaptionStyle("minimal_white", "أبيض نقي", "Minimal White", "#FFFFFF", "#FFFFFF", "#66000000", CaptionAnimation.SLIDE_UP, 26f, false, true, "Minimal"),
        CaptionStyle("minimal_white_v2", "أبيض نقي بولد كبير", "Minimal White V2", "#FFFFFF", "#FFFFFF", "#66000000", CaptionAnimation.TYPEWRITER, 30f, true, true, "Minimal"),
        CaptionStyle("minimal_white_v3", "أبيض نقي هادي", "Minimal White V3", "#FFFFFF", "#FFFFFF", "#66000000", CaptionAnimation.GLOW_PULSE, 23f, false, true, "Minimal"),
        CaptionStyle("minimal_white_v4", "أبيض نقي ريلز سريع", "Minimal White V4", "#FFFFFF", "#FFFFFF", null, CaptionAnimation.BOUNCE_SCALE, 28f, false, true, "Minimal"),
        CaptionStyle("fire_red", "أحمر ناري", "Fire Red", "#FFFFFF", "#FF3D57", "#9909090D", CaptionAnimation.WORD_POP, 26f, false, true, "Viral"),
        CaptionStyle("fire_red_v2", "أحمر ناري بولد كبير", "Fire Red V2", "#FFFFFF", "#FF3D57", "#9909090D", CaptionAnimation.WORD_POP, 30f, true, true, "Viral"),
        CaptionStyle("fire_red_v3", "أحمر ناري هادي", "Fire Red V3", "#FFFFFF", "#FF3D57", "#9909090D", CaptionAnimation.KARAOKE_FILL, 23f, false, true, "Viral"),
        CaptionStyle("fire_red_v4", "أحمر ناري ريلز سريع", "Fire Red V4", "#FFFFFF", "#FF3D57", null, CaptionAnimation.SLIDE_UP, 28f, false, true, "Viral"),
        CaptionStyle("gold_luxury", "ذهبي فخم", "Gold Luxury", "#FFF8E1", "#FFC107", "#AA15120A", CaptionAnimation.GLOW_PULSE, 26f, false, true, "Luxury"),
        CaptionStyle("gold_luxury_v2", "ذهبي فخم بولد كبير", "Gold Luxury V2", "#FFF8E1", "#FFC107", "#AA15120A", CaptionAnimation.GLOW_PULSE, 30f, true, true, "Luxury"),
        CaptionStyle("gold_luxury_v3", "ذهبي فخم هادي", "Gold Luxury V3", "#FFF8E1", "#FFC107", "#AA15120A", CaptionAnimation.BOUNCE_SCALE, 23f, false, true, "Luxury"),
        CaptionStyle("gold_luxury_v4", "ذهبي فخم ريلز سريع", "Gold Luxury V4", "#FFF8E1", "#FFC107", null, CaptionAnimation.NONE, 28f, false, true, "Luxury"),
        CaptionStyle("podcast_sky", "بودكاست سماوي", "Podcast Sky", "#FFFFFF", "#38BDF8", "#CC0F172A", CaptionAnimation.TYPEWRITER, 26f, false, true, "Podcast"),
        CaptionStyle("podcast_sky_v2", "بودكاست سماوي بولد كبير", "Podcast Sky V2", "#FFFFFF", "#38BDF8", "#CC0F172A", CaptionAnimation.KARAOKE_FILL, 30f, true, true, "Podcast"),
        CaptionStyle("podcast_sky_v3", "بودكاست سماوي هادي", "Podcast Sky V3", "#FFFFFF", "#38BDF8", "#CC0F172A", CaptionAnimation.SLIDE_UP, 23f, false, true, "Podcast"),
        CaptionStyle("podcast_sky_v4", "بودكاست سماوي ريلز سريع", "Podcast Sky V4", "#FFFFFF", "#38BDF8", null, CaptionAnimation.TYPEWRITER, 28f, false, true, "Podcast"),
        CaptionStyle("arabic_rose", "ستوري وردي", "Arabic Rose", "#F8FAFC", "#F472B6", "#990B0B14", CaptionAnimation.SLIDE_UP, 26f, false, true, "Arabic"),
        CaptionStyle("arabic_rose_v2", "ستوري وردي بولد كبير", "Arabic Rose V2", "#F8FAFC", "#F472B6", "#990B0B14", CaptionAnimation.BOUNCE_SCALE, 30f, true, true, "Arabic"),
        CaptionStyle("arabic_rose_v3", "ستوري وردي هادي", "Arabic Rose V3", "#F8FAFC", "#F472B6", "#990B0B14", CaptionAnimation.NONE, 23f, false, true, "Arabic"),
        CaptionStyle("arabic_rose_v4", "ستوري وردي ريلز سريع", "Arabic Rose V4", "#F8FAFC", "#F472B6", null, CaptionAnimation.WORD_POP, 28f, false, true, "Arabic"),
        CaptionStyle("tiktok_mint", "تيك توك مينت", "Tiktok Mint", "#FFFFFF", "#2DD4BF", null, CaptionAnimation.BOUNCE_SCALE, 26f, false, true, "TikTok"),
        CaptionStyle("tiktok_mint_v2", "تيك توك مينت بولد كبير", "Tiktok Mint V2", "#FFFFFF", "#2DD4BF", null, CaptionAnimation.SLIDE_UP, 30f, true, true, "TikTok"),
        CaptionStyle("tiktok_mint_v3", "تيك توك مينت هادي", "Tiktok Mint V3", "#FFFFFF", "#2DD4BF", null, CaptionAnimation.TYPEWRITER, 23f, false, true, "TikTok"),
        CaptionStyle("tiktok_mint_v4", "تيك توك مينت ريلز سريع", "Tiktok Mint V4", "#FFFFFF", "#2DD4BF", null, CaptionAnimation.GLOW_PULSE, 28f, false, true, "TikTok"),
        CaptionStyle("electric_blue", "أزرق إلكتريك", "Electric Blue", "#FFFFFF", "#3B82F6", "#BB0A1024", CaptionAnimation.WORD_POP, 26f, false, true, "Tech"),
        CaptionStyle("electric_blue_v2", "أزرق إلكتريك بولد كبير", "Electric Blue V2", "#FFFFFF", "#3B82F6", "#BB0A1024", CaptionAnimation.NONE, 30f, true, true, "Tech"),
        CaptionStyle("electric_blue_v3", "أزرق إلكتريك هادي", "Electric Blue V3", "#FFFFFF", "#3B82F6", "#BB0A1024", CaptionAnimation.WORD_POP, 23f, false, true, "Tech"),
        CaptionStyle("electric_blue_v4", "أزرق إلكتريك ريلز سريع", "Electric Blue V4", "#FFFFFF", "#3B82F6", null, CaptionAnimation.KARAOKE_FILL, 28f, false, true, "Tech"),
        CaptionStyle("sunset_orange", "غروب برتقالي", "Sunset Orange", "#FFF7ED", "#FB923C", "#AA1C1008", CaptionAnimation.WORD_POP, 26f, false, true, "Vlog"),
        CaptionStyle("sunset_orange_v2", "غروب برتقالي بولد كبير", "Sunset Orange V2", "#FFF7ED", "#FB923C", "#AA1C1008", CaptionAnimation.TYPEWRITER, 30f, true, true, "Vlog"),
        CaptionStyle("sunset_orange_v3", "غروب برتقالي هادي", "Sunset Orange V3", "#FFF7ED", "#FB923C", "#AA1C1008", CaptionAnimation.GLOW_PULSE, 23f, false, true, "Vlog"),
        CaptionStyle("sunset_orange_v4", "غروب برتقالي ريلز سريع", "Sunset Orange V4", "#FFF7ED", "#FB923C", null, CaptionAnimation.BOUNCE_SCALE, 28f, false, true, "Vlog"),
        CaptionStyle("ice_cyan", "جليدي ناعم", "Ice Cyan", "#FFFFFF", "#A5F3FC", null, CaptionAnimation.SLIDE_UP, 26f, false, true, "Minimal"),
        CaptionStyle("ice_cyan_v2", "جليدي ناعم بولد كبير", "Ice Cyan V2", "#FFFFFF", "#A5F3FC", null, CaptionAnimation.WORD_POP, 30f, true, true, "Minimal"),
        CaptionStyle("ice_cyan_v3", "جليدي ناعم هادي", "Ice Cyan V3", "#FFFFFF", "#A5F3FC", null, CaptionAnimation.KARAOKE_FILL, 23f, false, true, "Minimal"),
        CaptionStyle("ice_cyan_v4", "جليدي ناعم ريلز سريع", "Ice Cyan V4", "#FFFFFF", "#A5F3FC", null, CaptionAnimation.SLIDE_UP, 28f, false, true, "Minimal"),
        CaptionStyle("breaking_news", "عاجل أحمر", "Breaking News", "#FFFFFF", "#EF4444", "#DD111111", CaptionAnimation.TYPEWRITER, 26f, false, true, "News"),
        CaptionStyle("breaking_news_v2", "عاجل أحمر بولد كبير", "Breaking News V2", "#FFFFFF", "#EF4444", "#DD111111", CaptionAnimation.GLOW_PULSE, 30f, true, true, "News"),
        CaptionStyle("breaking_news_v3", "عاجل أحمر هادي", "Breaking News V3", "#FFFFFF", "#EF4444", "#DD111111", CaptionAnimation.BOUNCE_SCALE, 23f, false, true, "News"),
        CaptionStyle("breaking_news_v4", "عاجل أحمر ريلز سريع", "Breaking News V4", "#FFFFFF", "#EF4444", null, CaptionAnimation.NONE, 28f, false, true, "News"),
        CaptionStyle("emerald_biz", "أخضر بيزنس", "Emerald Biz", "#ECFDF5", "#10B981", "#BB042117", CaptionAnimation.KARAOKE_FILL, 26f, false, true, "Business"),
        CaptionStyle("emerald_biz_v2", "أخضر بيزنس بولد كبير", "Emerald Biz V2", "#ECFDF5", "#10B981", "#BB042117", CaptionAnimation.KARAOKE_FILL, 30f, true, true, "Business"),
        CaptionStyle("emerald_biz_v3", "أخضر بيزنس هادي", "Emerald Biz V3", "#ECFDF5", "#10B981", "#BB042117", CaptionAnimation.SLIDE_UP, 23f, false, true, "Business"),
        CaptionStyle("emerald_biz_v4", "أخضر بيزنس ريلز سريع", "Emerald Biz V4", "#ECFDF5", "#10B981", null, CaptionAnimation.TYPEWRITER, 28f, false, true, "Business"),
        CaptionStyle("cinema_amber", "سينما كلاسيك", "Cinema Amber", "#FDE68A", "#FFFFFF", "#55000000", CaptionAnimation.NONE, 26f, false, true, "Cinema"),
        CaptionStyle("cinema_amber_v2", "سينما كلاسيك بولد كبير", "Cinema Amber V2", "#FDE68A", "#FFFFFF", "#55000000", CaptionAnimation.BOUNCE_SCALE, 30f, true, true, "Cinema"),
        CaptionStyle("cinema_amber_v3", "سينما كلاسيك هادي", "Cinema Amber V3", "#FDE68A", "#FFFFFF", "#55000000", CaptionAnimation.NONE, 23f, false, true, "Cinema"),
        CaptionStyle("cinema_amber_v4", "سينما كلاسيك ريلز سريع", "Cinema Amber V4", "#FDE68A", "#FFFFFF", null, CaptionAnimation.WORD_POP, 28f, false, true, "Cinema"),
        CaptionStyle("purple_glow", "توهج بنفسجي", "Purple Glow", "#FFFFFF", "#D8B4FE", "#88190A2E", CaptionAnimation.GLOW_PULSE, 26f, false, true, "Reels"),
        CaptionStyle("purple_glow_v2", "توهج بنفسجي بولد كبير", "Purple Glow V2", "#FFFFFF", "#D8B4FE", "#88190A2E", CaptionAnimation.SLIDE_UP, 30f, true, true, "Reels"),
        CaptionStyle("purple_glow_v3", "توهج بنفسجي هادي", "Purple Glow V3", "#FFFFFF", "#D8B4FE", "#88190A2E", CaptionAnimation.TYPEWRITER, 23f, false, true, "Reels"),
        CaptionStyle("purple_glow_v4", "توهج بنفسجي ريلز سريع", "Purple Glow V4", "#FFFFFF", "#D8B4FE", null, CaptionAnimation.GLOW_PULSE, 28f, false, true, "Reels"),
        CaptionStyle("lime_energy", "ليموني حماسي", "Lime Energy", "#FFFFFF", "#A3E635", "#99090D04", CaptionAnimation.BOUNCE_SCALE, 26f, false, true, "Sports"),
        CaptionStyle("lime_energy_v2", "ليموني حماسي بولد كبير", "Lime Energy V2", "#FFFFFF", "#A3E635", "#99090D04", CaptionAnimation.NONE, 30f, true, true, "Sports")
    )

    private val emojiMap = mapOf(
        "فلوس" to "💰", "مال" to "💵", "كاش" to "💸", "money" to "💰", "دولار" to "💵",
        "سر" to "🤫", "اسرار" to "🤫", "أسرار" to "🤫", "secret" to "🤫",
        "نار" to "🔥", "رهيب" to "🔥", "عالمي" to "🔥", "fire" to "🔥", "جامد" to "🔥",
        "فيديو" to "🎬", "مونتاج" to "✂️", "تعديل" to "✂️", "ريلز" to "📱",
        "ذكاء" to "🤖", "اصطناعي" to "🤖", "ai" to "🤖",
        "سريع" to "⚡", "بسرعة" to "⚡", "fast" to "⚡", "فوراً" to "⚡",
        "نجاح" to "🚀", "نمو" to "📈", "تطوير" to "🚀", "قوي" to "💪",
        "هدف" to "🎯", "جول" to "⚽", "مباراة" to "🏟️", "كورة" to "⚽", "بطولة" to "🏆",
        "سؤال" to "❓", "مهم" to "⚠️", "تحذير" to "🚨", "خطر" to "🚨",
        "خطأ" to "❌", "غلط" to "❌", "صح" to "✅", "ممتاز" to "✅",
        "كاميرا" to "🎥", "تصوير" to "🎥", "صوت" to "🎙️", "مايك" to "🎙️",
        "لايك" to "👍", "اشترك" to "🔔", "فولو" to "➕", "تابعني" to "➕", "subscribe" to "🔔",
        "وقت" to "⏱️", "ثانية" to "⏱️", "دقيقة" to "⏱️", "ساعة" to "⏰",
        "فكرة" to "💡", "معلومة" to "💡", "مجاناً" to "🎁", "مجانا" to "🎁", "هدية" to "🎁"
    )

    fun suggestEmoji(word: String): String? {
        val clean = word.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
        return emojiMap[clean]
    }
}
