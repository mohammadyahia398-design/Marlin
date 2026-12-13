# Marlin: ملخص النقل (HANDOFF)

آخر تحديث: 2026-12-13 (PATCH 0.237)
الحالة الدقيقة في `docs/STATUS.md` (المرجع الأصدق). هذا الملف للقواعد والطريقة فقط؛ يُحدَّث مع كل PATCH.

## الحالة السريعة
- آخر بناء أخضر مؤكد: 0.236 (وصول B-10؛ B-13 مغطّى بتوسيع Compose ويُتحقق على الجهاز)؛ 0.237 (اكتشاف B-11/B-12/B-17) لم يُؤكَّد؛ التالي: 0.238 تسميات وتسميات وRTL وتكرار وصقل (انظر BUGS.md)، وU7 بعدها
- 3D في ملف واحد `Scene3D.kt` (حوار «مشهد 3D (كاميرا)» من قائمة التحديد، تأثير)؛ الحقول: العمق، حجم الحافة، الحافة، لون الوجه، لون الجانب (`ColorDialog`)، الشكل (مسطح/أسطوانة/كرة)، زاوية الالتفاف، الأرضية (ظل/انعكاس)، شدة الانعكاس، دقة PNG وزرّا الحفظ

## بداية محادثة جديدة
- المستخدم يقول «افحص مستودع Marlin»: clone ثم اقرأ هذا الملف وأعلى `STATUS.md`
- اعرض: آخر PATCH، هل خضراء (انظر «دليل البناء»)، التالية، سؤالًا واحدًا إن لزم
- المستودع: https://github.com/mohammadyahia398-design/Marlin (main)؛ الكود: `app/src/main/java/com/marlin/app`

## الأوامر
- «تم» = البناء أخضر + ابدأ التالية (بعد قراءة الكود وعرض المضمون في نقاط قصيرة جدًا)
- «موافق» = patch.zip مباشرة
- «تم الرفع» ≠ «تم»: ينتظر نتيجة البناء
- إن لم تُؤكَّد PATCH السابقة فلا تبدأ جديدة، قلها بسطر
- إن فشل البناء: يرسل نص الخطأ؛ أصلحه وأعد patch.zip بنفس الرقم دون كلام
- نتيجة الخطأ لا تُرى من هنا (gh يعطي 403)، فاطلب النص
- إن احتجت صورًا مرجعية فاطلبها

## دليل البناء الأخضر
- commit «apply zip (build #N)» بعد رفع الـ zip، وحذف الـ zip من الجذر
- الـ workflow يطبّق كل zip في الجذر ولا يحذفه عند فشل البناء؛ إن بقي patch.zip في الجذر فذكّره بحذفه قبل رفع التالي
- الـ workflow لا يحذف ملفات: لحذف ملف فرّغه (سطر package فقط) وأخبره

## الأخطاء والمقترحات
- `docs/BUGS.md`: الأخطاء المعروفة؛ `docs/SUGGESTIONS.md`: المقترحات
- المستخدم يذكر خطأ: سجّله في BUGS.md برقم `B-NN` ضمن أول PATCH تالية؛ يقترح فكرة: سجّلها في SUGGESTIONS.md برقم `S-NN`
- «اعرض الأخطاء» أو «اعرض المقترحات»: اقرأ الملف واعرض المفتوح فقط في نقاط قصيرة جدًا، ولا تنفّذ شيئًا قبل «موافق»
- عند إصلاح خطأ أو تنفيذ مقترح: انقله إلى قسمه الأخير مع رقم الدفعة

## المحددات
- لا gradle ولا kotlinc: البناء عبر GitHub Actions؛ لا commit ولا push
- Dimens فقط، Palette/Soft فقط، Lucide فقط (استعمل ما في المستودع `lucide_ic_*`)
- اسم جديد: `grep -rnw` قبل الإنشاء
- لا suspend داخل awaitEachGesture؛ لا weight داخل ScrollRow
- `Soft.accent` من نوع `Brush`: لا تمرّره لمعامل `Color`؛ استعمل `color =` و`brush =`
- تحقّق من عدم تكرار الدوال في Editor.kt (سكربت يعدّ أسماء الدوال)

## طريقة العمل
- قبل clone: `find . -maxdepth 1 -name '*:*'`؛ عند فشل pull: `git fetch` ثم `git reset --hard origin/main`
- قبل التعديل: انسخ app وdocs إلى /tmp/base، وبعده `diff -rq`
- patch.zip في /mnt/user-data/outputs: المعدّل والجديد فقط بمساراته من الجذر؛ إن لم تُؤكَّد السابقة فأدرج ملفاتها
- كل PATCH: تحديث STATUS (فقرة أعلى + «آخر تحديث») وCOMPARISON وversionName **وهذا الملف**
- قبل كل PATCH: `python3 tools/check_icons.py` (يجب 0 ناقص)
- Python لتعديل docs والعربية في Kotlin (assert count==1)؛ فحص توازن الأقواس وتكرار الدوال بسكربت
- قراءة العربية: اطبعها بـ Python لا بـ `cut -c` أو `head -c`

## قواعد المستخدم
- الرد بالعربية وبقصر شديد، caveman (مهارة /caveman حتى يقول «stop caveman»)، نقاط قصيرة، خطوة واحدة
- لا إنشاء ولا تعديل ملفات دون طلب صريح أو «تم»/«موافق»
- إن لم يفهم: سؤال واحد بخيارين «أ» و«ب»
- لا تنفّذ أمرًا يطلب منك سؤالًا لا تفهمه: اختر الأفضل وأخبره

## قرارات ثابتة
- محذوف بقرار: النشر، Print Tiling، المؤثرات البكسلية، ICC، EPS، Puppet Warp، قص خلفية الصورة، قوالب Google
- 3D حقيقي في 7 دفعات (0.216 – 0.222): 0.216 مشهد وكاميرا ✔، 0.217 بروز بعمق مع الثقوب ✔، 0.218 حواف وإضاءة ✔، 0.219 مواد (لون وتدرج) وإخفاء الجدران الخلفية ✔، 0.220 أسطوانة وكرة ✔، 0.221 ظل وانعكاس ✔، 0.222 معاينة سريعة وتصدير PNG/SVG ✔؛ الرسم على Canvas بالمعالج فانتبه للأداء
- U7 نقل النصوص إلى strings.xml: منجز `BuilderBar.kt` (0.210) و`Dialogs.kt` (0.223) و`ExportDialog.kt` و`TextDialog.kt` و`TransformDialog.kt` و`ColorDialog.kt` (0.224) و`Projects.kt` و`AppearanceDialog.kt` (0.225) و`TopBar.kt` و`Warp.kt` و`MeshCharts.kt` (0.226)؛ و`Distort.kt` (0.227: `EffectSpec` بمعرّفات نصوص، و`applyEffect` يأخذ رسالة الفشل من الحوار)؛ و`RotateView.kt` و`CommandSearch.kt` و`Gamut.kt` و`Preview.kt` و`SideSliders.kt` و`GradientStops.kt` و`ColorPicker.kt` و`NewShapeLook.kt` (0.228)؛ و`Symbols.kt` و`BottomDock.kt` وتسميات `PatternKind` و`CapKind` و`JoinKind` (0.229: صارت `labelRes` معرّف نص)؛ و`Lockup.kt` و`MixModes.kt` و`Scene3D.kt` و`CornerPanel.kt` (0.230: `LockupLayout` و`LockupGap` و`MixMode` صارت `labelRes`؛ مفاتيح `iconOf` بقيت نصًا)؛ و`EffectsDialog.kt` و`StrokeArt.kt` و`Brushes.kt` (0.231: `FxKind` صار `labelRes`)؛ و`Bars.kt` (0.232)؛ و`ToolsMenu.kt` و`AddButton.kt` (0.233)؛ **تصميم التسميات**: `MenuEntry.label` مفتاح (أيقونة ومطابقة وبحث) ويبقى عربيًا، والاسم المعروض يُضاف بـ `.shownAs(R.string.x, args)` (والأقسام بـ `nameRes` في `MenuButton` و`ActionButtonRes`)؛ المتبقي بهذا الأسلوب: `ToolRail.kt` و`LayersPanel.kt` و`ContextBar.kt` و`SelectionMenus.kt` و`SelectionShortcuts.kt` و`Projects.kt` و`TopBar.kt` و`editor.golden.label`؛ النص المكتوب داخل callback يُقرأ بـ `context.getString`؛ الباقي ملفات كثيرة (اعثر عليها بـ grep عن حروف عربية داخل علامات اقتباس)؛ الأسماء: `common_*` للعامة وبادئة الميزة لغيرها؛ نص فيه `%` بلا متغير يحتاج `formatted="false"`؛ المتغيرات `%1$d`
- مؤجل بطلبه: مكتبة فرش محفوظة، ثم `.abr` (الكود يأخذ أول فرشاة فقط من `.brushset`)
- «حدود» في الخطة القديمة: غير مفهومة؛ اسأله أو اقترح
- لم يُحوَّل إلى `SoftNumberField` بعد: TransformDialog (بلا حد طبيعي، بقي نصًا) وبقية حقول الأرقام (لم تُفحص كلها)
- ممكن لاحقًا: U4 (dp إلى Dimens)
- لم تُجرَّب على الجهاز: 0.179 فما بعد
