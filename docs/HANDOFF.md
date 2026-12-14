# Marlin: ملخص النقل (HANDOFF)

آخر تحديث: 2026-12-14 (PATCH 0.272)
الحالة الدقيقة في `docs/STATUS.md` (المرجع الأصدق). هذا الملف للقواعد والطريقة فقط؛ يُحدَّث مع كل PATCH.

## الحالة السريعة
- 0.272 (وضع مضغوط للأفقي: دمج الأشرطة وتصغير الطبقات) لم يُجرَّب؛ التالي: ازدحام العمودي
- آخر بناء أخضر مؤكد: 0.270 (الإعدادات: بلور وتقليل الحركة). 0.271 (حوارات الرموز الرقمية إلى خيارات مرئية) لم يُجرَّب؛ التالية: الجهاز (S-16 وS-20)، ثم الترجمة S-03
- ردّ على المستخدم بلا كلام زائد: المضمون فقط في 50 كلمة أو أقل إلا إن طلب (`instructions/REPLY_STYLE.md`)
- مسارا المهارتين الفعليان (0.270): `/mnt/skills/plugins/impeccable:impeccable` (`SKILL.md` و`references/anti-patterns.md` و`design-principles.md` و`scripts/slop_detector.py`؛ بلا سكربت `context`) و`/mnt/skills/plugins/ui-ux-pro-max` (`SKILL.md` و`references/quick-reference.md` و`scripts/search.py`؛ بلا `pro-rules.md`)؛ المساران الآخران في الملفات القديمة غير موجودين
- S-18 على 4 دفعات بقرار المستخدم (التبويبات «ب»: شريط زجاجي عائم فوق اللوحة؛ الأشرطة والتبويبات والأزرار كلها على بلور): 1 سطح زجاجي (0.252 ✔)، 2 الصف (0.253 ✔: 100% تحت الاسم، قفل بدائرة وظهور ✓، اختصار بنقاط)، 3 شريط التبويبات الزجاجي العائم (0.254: كبسولة بلور فوق اللوحة، أيقونات فقط 48dp)، 4 مقسومة إلى 3 بطلبه: 4أ ترويسة (0.256 ✔)، 4ب تذييل «الشفافية %» ثابت (0.257)، 4ج صقل؛ لا تبدأ التالية قبل قوله «ابدأ»؛ لكل دفعة كلمة صور (الدفعة 2: `layer row`)
- بعد S-18: الجهاز (S-16 وS-20 وB-13)، ثم الترجمة S-03، ثم S-23 مع S-21، ثم الكود (S-04، ثم S-01 مع S-05)، ثم الميزات (S-15 دفعة وحده)؛ لا تبدأ دفعة إلا بعد «التالي» أو «تم»
- قوائم التحديد: «أقنعة» قسم مستقل عن «دمج» (0.249)؛ `MenuEntry.asHeader()` لعنوان داخل قائمة؛ B-40 مفتوح (تحرير القناع)
- لوحة الطبقات زجاجية داكنة (0.252): `Box(frame.glass(...))` مع `LocalSoftDark` و`LocalOnDark` و`LpInk` أبيض؛ أي نص أو أيقونة جديدة فيها بيضاء، والداكن فقط على الصف المحدد (برتقالي) والحالي (خوخي)؛ التبويبات كبسولة بلور مستقلة فوق اللوحة (0.254)
- **الأسلوب (قرار المستخدم، التفاصيل في `instructions/UI_STYLE.md`)**: الأشرطة والتبويبات والأزرار والبطاقات كلها بلور (`glass` من `Glass.kt`)، وابتعاد كامل عن Material 3 ولغة Google؛ لا `Button` ولا `Card` ولا `TopAppBar` ولا `Switch` ولا `DropdownMenu` ولا `MaterialTheme` جديدة، ولا ripple؛ المتبقي القديم يُزال في S-30
- قرار ثابت: المحرر LTR دائمًا، وشاشة المشاريع تتبع لغة الجهاز؛ أي `Dialog` أو `Popup` جديد يمرّر `LocalLayoutDirection`
- 3D في ملف واحد `Scene3D.kt` (حوار «مشهد 3D (كاميرا)» من قائمة التحديد، تأثير)؛ الحقول: العمق، حجم الحافة، الحافة، لون الوجه، لون الجانب (`ColorDialog`)، الشكل (مسطح/أسطوانة/كرة)، زاوية الالتفاف، الأرضية (ظل/انعكاس)، شدة الانعكاس، دقة PNG وزرّا الحفظ

## مهارات الواجهة (إلزامي في كل مرة)
- التفاصيل الكاملة في `instructions/UI_SKILLS.md` (اقرأه، وأولًا `instructions/README.md`)؛ هذا الملخص لا يغني عنه
- في أي خطوة تعدّل الواجهة (شريط، حوار، قائمة، لوحة، لون، نص، تسمية، حركة، وصول): مهارتا impeccable وUI UX Pro Max معًا، بمراجعهما وسكربتاتهما، في كل محادثة جديدة، ولو كان التعديل صغيرًا
- `/mnt/skills/plugins/impeccable/SKILL.md` (نحو 7KB) ثم `reference/` المناسبة (دائمًا `android.md` و`operate.md` و`mode-operate.md` و`craft-floor.md` قبل أول تعديل)، وسكربتها: `sh /mnt/skills/plugins/impeccable/scripts/impeccable context --target <ملف>` مرة لكل محادثة (الملف بلا صلاحية تنفيذ فيُشغَّل عبر `sh`)
- `/mnt/skills/plugins/ui-ux-pro-max/SKILL.md` ثم `references/quick-reference.md` و`references/pro-rules.md`، وسكربتها: `python3 /mnt/skills/plugins/ui-ux-pro-max/scripts/search.py "<2-5 كلمات>" --stack jetpack-compose` (و`--domain ux|web|style|color|icons` عند الحاجة)
- في الرد سطر واحد: ما قُرئ وما شُغّل؛ وما لا يُنفَّذ هنا (جهاز، لقطات) في سطر
- مخطط لاحق: إعادة بناء الواجهة على المهارتين (S-29)؛ لا تبدأ إلا بعد «التالي»

## حلقة الصور المرجعية (إلزامي مع كل تعديل واجهة؛ التفاصيل في `instructions/UI_IMAGES.md`)
- قبل أي تعديل واجهة: أعطه كلمة مفتاحية واحدة (إنجليزية) ليبحث بها عن صورة مرجعية، مثل `banner`؛ ثم انتظر صوره ولا تعدّل قبلها
- بعد الصور: اقرأ الكود والمهارتين، اعرض النتائج في نقاط قصيرة جدًا، «موافق» = patch.zip
- بعد «تم» (أخضر): كلمة جديدة للجزء التالي، مثل `panel shape`؛ كلمة واحدة في كل رسالة
- إن لم تلزم صور لخطوة فقل ذلك في سطر

## مراجعة الواجهة (مهارة /impeccable، مراجعة من الكود لا من الجهاز)
- طلب المستخدم: مراجعة كل الواجهات والأزرار والأشرطة على 5 دفعات؛ لا تبدأ دفعة إلا بعد قوله «التالي»؛ كل دفعة: اقرأ الكود، اعرض النتائج في نقاط قصيرة جدًا، ثم «موافق» = patch.zip (مع تحديث الأخطاء والمقترحات وSTATUS وHANDOFF)
- الدفعة 1 (الأساس: `Dimens` و`Palette` و`IconTap`): نُفِّذت في 0.238
- الدفعة 2: الأشرطة (TopBar وBars وToolRail وBottomDock وContextBar وPopMenu): نُفِّذت في 0.239 (`MainBar` صف واحد بلا تبويبات: بحث، ملف، رمز، عرض، نافذة، إعادة تلوين)
- الدفعة 3: اللوحات الجانبية (LayersPanel وColorDock وSideSliders وColorPicker): نُفِّذت في 0.240 (`SideSliders` بلا تغيير)
- الدفعة 4: الحوارات كلها: نُفِّذت في 0.241 (`swatchTap` للمربعات اللونية، أدوار وحالات في `SoftButton` و`SoftChip` و`SoftRadio`، `heading` للعناوين، عناوين الحوارات في `strings.xml` بـ `dlg_*`)
- الدفعة 5: شاشة المشاريع والحالات الفارغة وحركة الواجهة وRTL: نُفِّذت في 0.242 (`MotionPrefs`، تباين، شبكة متكيفة؛ RTL باقٍ B-16)
- دفعة التسميات (B-14 وB-15 وB-18): نُفِّذت في 0.243 بتغيير الاسم المعروض فقط (`shownAs`) مع بقاء مفاتيح `MenuEntry.label`؛ `MenuEntry.why` لسبب التعطيل؛ `ActionList.add(nameRes)`
- دفعة التنظيف (0.244): نُفِّذت دون B-19 (مؤجل إلى S-23)؛ الألوان كلها من `Palette` (`white` و`black` و`sceneShadow`)
- 0.245: `touchNarrow` = 40، وأزرار الطبقات 48dp ارتفاعًا؛ أزرار الأشرطة (`IconTap` 40dp) لم تُلمس
- معايير المراجعة (impeccable): تباين النص 4.5:1، لا نص تحت 12sp، أهداف لمس 48dp، حالات (تعطيل وفراغ وخطأ)، أسماء وصول، مصطلحات متسقة، لا زخرفة بلا وظيفة
- تصحيح: Compose يوسّع منطقة اللمس إلى 48dp تلقائيًا (صحيح)، لكن حدود الوصول الدلالية لا تتوسع؛ لذلك B-13 يبقى مفتوحًا للتحقق على الجهاز

## بداية محادثة جديدة
- الأمر الجاهز للنسخ: `instructions/NEW_CHAT.md` (0.255)
- المستخدم يقول «افحص مستودع Marlin»: clone ثم اقرأ `instructions/README.md` (ملزم) ثم هذا الملف وأعلى `STATUS.md`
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
- بلور بلا Material (`instructions/UI_STYLE.md`): لا استيراد جديد من `androidx.compose.material3` إطلاقًا؛ ما هو مستورد (`Text` و`Icon` و`LocalContentColor`) يُستبدل في S-30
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
