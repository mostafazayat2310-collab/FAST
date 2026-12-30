# EditFastPro v3.0 (Android APK Project)

مشروع أندرويد متكامل مكتوب بـ **Kotlin + Jetpack Compose + AndroidX Media3 1.5.0 + Google ML Kit** مبني تلقائياً عبر **GitHub Actions**، بمونتاج وتصدير محلي بالكامل على جهازك بدون إعلانات أو كريديت.

## أبرز ما تمت إضافته وتقويته في v3.0
- **تلوين الكلمة المنطوقة فقط + أنيميشن فعلي في المعاينة والتصدير (`ExportOverlayEngine.kt` + `EditorScreen.kt`)**:
  - تلوين كل كلمة لحظياً عبر `SpannableStringBuilder` + `ForegroundColorSpan` + `RelativeSizeSpan`.
  - تنفيذ حسابي فعلي لكل حركات الكابشن: `WORD_POP`، `KARAOKE_FILL`، `SLIDE_UP`، `TYPEWRITER`، `GLOW_PULSE`، `BOUNCE_SCALE`.
  - مزامنة المعاينة الحية مع `exoPlayer.currentPosition` كل `80ms`.
- **70 ستايل كابشن و80 قالب موشن جرافيك قابل للتعديل (`CaptionLibrary.kt` + `MotionLibrary.kt`)**:
  - ستايلات Reels وTikTok وPodcast وSports وNews وArabic Story مع قاموس إيموجي مصري/عربي.
  - 80 قالب موشن (عناوين، متابعة واشتراك، عدّاد أرقام، فقاعات شات، إطارات وتاجات، **رحلة على الخريطة بمسار متحرك**، نصوص 3D) مع إمكانية تعديل النص والوصف بالضغط على القالب.
- **خطوط مخصصة TTF/OTF + شعار القناة (Logo) (`BrandSettingsScreen.kt`)**:
  - رفع أي ملف خط `.ttf/.otf` وتطبيقه فعلياً داخل الفيديو المُصدَّر بـ `Typeface.createFromFile()`.
  - رفع شعار PNG/JPG ليظهر بجانب اسم الحساب كعلامة مائية في الفيديو.
- **دمج الصوت والفويس أوفر والموسيقى في الـ MP4 النهائي (`MediaExportEngine.kt`)**:
  - بناء `Composition` متعددة المسارات تدمج الفيديو + الفويس أوفر + تعليق TTS + ملفات الموسيقى/SFX المرفوعة من الجهاز في ملف واحد.
  - إضافة مصفوفات ألوان GPU حقيقية **`RgbMatrix` LUTs** (`EffectsCatalog.kt`).
- **قص يدوي عند المؤشر + حذف التكرار من التايم لاين + Undo/Redo (35 خطوة)**:
  - قص المقطع عند موضع الـ Playhead، إعادة الترتيب، تعديل السرعة، الحذف، وحذف الجمل المكررة من الكابشن والتايم لاين.
- **ذكاء اصطناعي كامل**:
  - أوفلاين مجاناً: قص السكتات (VAD)، عزل الضوضاء والصدى (`WAV 16kHz`)، تعليق صوتي TTS، تقييم الريلز (`Viral Score`)، وعزل الشخص بـ ML Kit.
  - بمفتاحك الاختياري في الإعدادات: **Groq / OpenAI Whisper STT** (تفريغ كلمة بكلمة باللهجة المصرية والعربية) + **Gemini 2.0 Flash** (أوامر مونتاج وترجمة).

## طريقة بناء APK على GitHub
1. أنشئ Repository جديد على GitHub وارفع كل الملفات (تأكد من وجود `.github/workflows/build-apk.yml`).
2. افتح تبويب **Actions** وشغّل **Build EditFastPro APK**.
3. بعد اكتمال البناء، حمّل **`EditFastPro-debug-apk`** من قسم **Artifacts**.
