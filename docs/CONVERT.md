# تحويل المشاريع — Sketchware ↔ Android Studio

من Forge Hub ← «تحويل المشاريع».

## استيراد مشروع Android Studio إلى Sketchware

اختر ZIP مشروع Android Studio. البرنامج:

- يجد وحدة التطبيق و`AndroidManifest.xml` (الاسم، الحزمة، الإصدار، الأذونات، الأنشطة واللانشر).
- يحوّل كل Activity لصفحة Sketchware (اللانشر تصبح `main`)، وكل layout XML لعناصر حقيقية في المحرر (نوع، id، نص، hint، أبعاد، هوامش، padding، ألوان، صورة)، مع حل `@string/` و`@color/`.
- يحوّل كود النشاط القابل للتعرف لبلوكات منطق: `findViewById` لربط العناصر، عبارات `onCreate` إلى بلوكات Add Source في `initializeLogic`، و`setOnClickListener` إلى أحداث `onClick` ببلوكات Add Source، و`Intent` بين الصفحات لأسماء كلاسات Sketchware المولّدة، والأذونات لبلوكات `addPermission`.
- ينقل `values` والصور وdrawable XML، ويحفظ السورس الأصلي كاملًا داخل المشروع (`data/<id>/java/`) كمرجع Add Source، مع تقرير استيراد.

بعد الاستيراد افتح المشروع من قائمة المشاريع وابنِه بزر Run كأي مشروع Sketchware.

### حدود بصدق

- الكود المعقد (Fragments، Compose، مكتبات خارجية، معماريات MVVM) لا يتحول لبلوكات تلقائيًا؛ يبقى محفوظًا كـAdd Source وتحتاج إعادة بنائه ببلوكات أو كود.
- عناصر غير معروفة في layout تتحول لحاوية LinearLayout حفاظًا على البنية والأبناء.
- Kotlin مدعوم في الأنماط الشائعة (findViewById وclick وIntent)؛ الباقي Add Source.

## تصدير مشروع Sketchware إلى Android Studio

اضغط أي مشروع في صفحة التحويل. ينتج ZIP في `SketchForgeExports` ببنية Gradle قياسية:

- `settings.gradle` و`build.gradle` و`app/build.gradle` (namespace/applicationId/minSdk/targetSdk/إصدار، AppCompat + Material).
- `AndroidManifest.xml` بالأنشطة والأذونات من بلوكات `addPermission`.
- `res/layout/<page>.xml` مولّدة من عناصر كل صفحة، و`values/strings.xml` و`themes.xml` وملفات values المشروع.
- كلاس Java لكل صفحة: حقول العناصر و`findViewById` وكود `initializeLogic` وأحداث `onClick` مولّدة من البلوكات نفسها.
- صور المشروع في `res/drawable`، وملفات Add Source Java في حزمة `addsource`.

افتح الـZIP في Android Studio وابنِه مباشرة.

## اختبار آلي

`.github/workflows/convert-test.yml` + `ci_convert.py`: يبني مشروع Android Studio تجريبيًا حقيقيًا (صفحتان، عداد نقر، Intent، إذن، موارد)، يستورده داخل البرنامج على محاكي، يفتحه في المحرر، يبنيه بـRun، ثم يصدّره ويتحقق من بنية الـZIP والكود والم manifest.
