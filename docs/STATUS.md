# Marlin: الحالة

آخر تحديث: 2026-12-14 (PATCH 0.266)

## PATCH 0.266 (منتقي اللون: لوح وشفافية وأرقام وبلور؛ دفعة 4 من 4؛ فوق 0.265 الأخضر)
- versionName "0.266.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.265 أخضر (build #312)
- المرجع: 3 صور `iPad color picker opacity slider`
- `ColorPicker.kt`: نوع رابع «لوح»؛ منزلق «الشفافية» بمربعات؛ رقم لكل منزلق
- `ColorDialog.kt` و`Editor.kt`: الشفافية تُمرَّر فقط إن حُرِّك المنزلق (تعبئة وحد وأشكال جديدة)؛ 3D بلا منزلق
- `Glass.kt` و`SoftUi.kt`: اللوحة العائمة بلور (`positionOnScreen`)
- يلزم فحص الجهاز: فتح حوار اللون (البلور عبر نافذتين قد يزيح أو ينهار)، باقي الأشرطة الزجاجية، تباين النص
- التالي: حقل HEX (كلمة 5)

## PATCH 0.265 (منتقي اللون: قرص تشبع وسطوع داخل حلقة الصبغة؛ دفعة 3 من 4؛ فوق 0.264)
- versionName "0.265.$build". لم يُجرَّب البناء
- المرجع: صورة `iPad vector app color picker circle inside hue ring` (حلقة وقرص تدرج داخلها وثلاثة منزلقات)؛ القرار المثبت يغلب
- `ColorPicker.kt`: نوع «دائرة»: حلقة صبغة وداخلها قرص (أبيض أعلى اليسار، الصبغة أعلى اليمين، أسود أسفل)، مربع S/V منحنٍ إلى دائرة (`discAt` و`discPoint`)؛ منزلقات الصبغة والتشبع والسطوع بأزرار − و+
- `strings.xml`: `picker_saturation`
- لوحات المرجع المحفوظة: مؤجلة إلى «الأخيرة» و«ألواني»
- يلزم فحص الجهاز: حافة القرص، دقة اللمس قرب الحلقة، طول اللوحة مع ثلاثة منزلقات (تمرير)، TalkBack
- الخطوة التالية بعد «تم»: كلمة الصور 4 (مربع التدرجات والشفافية)

## PATCH 0.264 (منتقي اللون: المثلث يدور مع الصبغة داخل الحلقة؛ دفعة 2 من 4؛ يضم 0.263 لأنه لم يدخل main)
- versionName "0.264.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.262 أخضر (build #309). 0.263 لم يدخل main: `patch (9).zip` طُبّق بلا تغيير ملفات؛ هذه الدفعة تتضمن ملفات 0.263 كاملة
- المرجع: صورة `iPad vector app color picker triangle inside hue ring` (حلقة قوس قزح ومثلث يدور فيشير رأس اللون إلى علامة الحلقة، الأبيض يمينًا والأسود أسفل عند الأزرق، علامتان مجوفتان، حقول H وS وL وRGB وCMYK وHEX)؛ القرار المثبت يغلب
- `ColorPicker.kt`: نوع «مثلث»: رؤوسه تدور مع الصبغة (`PickerGeo.corner(h, turn)`: 0 لون، 120 أبيض، 240 أسود)؛ `bary` تأخذ الصبغة؛ العلامة داخله تتبع الرؤوس الدوارة؛ شريط الصبغة بـ − و+ تحت المثلث كما في المربع (خطوة 1°)
- لم يتغير: الحلقة (24dp) والعلامتان ونوعا الدائرة والمربع وحقول القيم
- ما قرأته: المهارتان كما في 0.263؛ `search.py`: ux «color wheel triangle drag» (لا قاعدة خاصة؛ لا اللون وحده)، وux «dragging movements» (بديل للسحب: حقول الأرقام وأزرار − و+ موجودة)، وstack jetpack-compose «drag threshold touch» بلا نتيجة مؤكدة
- يلزم فحص الجهاز: نعومة الدوران أثناء سحب الحلقة، دقة اللمس قرب رؤوس المثلث، تباين الأبيض والأسود على الخلفية، TalkBack
- الخطوة التالية بعد «تم»: كلمة الصور 3 (`iPad vector app color picker circle inside hue ring`)

## PATCH 0.263 (منتقي اللون: مربع مائل 45° داخل حلقة الصبغة وأزرار − و+ للمنزلقات؛ دفعة 1 من 4؛ فوق 0.262 الأخضر)
- versionName "0.263.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.262 أخضر
- المرجع: صورة `iPad vector app color picker square inside hue ring` (مربع مائل 45° داخل حلقة قوس قزح، علامتان مجوفتان، منزلقات H وS وB بأزرار − و+ ورقم)؛ القرار المثبت (بلور بلا Material، Lucide) يغلب
- `ColorPicker.kt`: نوع «مربع» صار مربعًا مائلًا 45° داخل حلقة الصبغة (أبيض أعلى، الصبغة يمينًا، أسود أسفل ويسارًا)؛ لمس الحلقة يغيّر الصبغة ولمس المربع يغيّر التشبع والسطوع (السحب خارجه يثبت عند الحد)؛ علامة على الحلقة وعلامة داخل المربع؛ `PickerGeo.side` و`diamondAt` و`diamondPoint`
- `BarSlider`: زر − قبله وزر + بعده (`IconTap` بـ Lucide، 48dp، معطّل عند الحد، اسمه «تقليل/زيادة + اسم المنزلق»)؛ خطوة السطوع 1% وخطوة الصبغة 1°؛ شريط الصبغة بقي تحت المربع للتدقيق
- `strings.xml`: `picker_less` و`picker_more`
- ما قرأته: المهارتان كاملتين (`SKILL.md` و`reference/` المناسبة و`craft-floor.md`؛ `quick-reference.md` و`pro-rules.md`)؛ `search.py`: ux «color picker hue ring square» (لا قاعدة خاصة؛ لا يُعتمد اللون وحده: للمنتقي اسم hex ودلالة موجودان)، وstyle «dark glass panel color picker» (لا قاعدة خاصة)، وstack jetpack-compose «color picker slider touch» و«slider thumb» وweb «slider plus minus stepper» و«color picker» بلا نتيجة مؤكدة؛ المسارات الفعلية: `/mnt/skills/plugins/impeccable` و`/mnt/skills/plugins/ui-ux-pro-max:ui-ux-pro-max` (`scripts/search.py` موجود)؛ نص التتبع الذي يطلبه impeccable لم يُنفَّذ
- لم يتغير: نوعا الدائرة والمثلث، وحقول القيم، والطيف، والانسجام، و«ألواني»
- يلزم فحص الجهاز: دقة اللمس على الحلقة (24dp) والمربع، تمرير الإصبع من المربع إلى خارجه، عرض الصف (− + شريط) في اللوحة الضيقة نحو 300dp، تباين الأيقونة على البلور، TalkBack للمنزلق والأزرار
- الخطوة التالية بعد «تم»: كلمة الصور 2 (`iPad vector app color picker triangle inside hue ring`)؛ ثم دفعة 2 للون (الأخيرة وألواني بزر +)

## PATCH 0.262 (حوار اللون: لوحة بلور عائمة بجانب عمود الأدوات وتبويبات للنوع؛ دفعة 1 من 2؛ فوق 0.261 الأخضر)
- versionName "0.262.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.261 أخضر
- المرجع: صورة `iPad vector app style panel` (Linearity: لوحة Fill عائمة داكنة بجانب العمود بتبويبين Solid/Gradient، سجل وألوان العلامة بزر +، وتبويبات سفلية)؛ القرار المثبت (بلور بلا Material) يغلب. الدفعة 2: صفا «الأخيرة» و«ألواني» بزر + (المقترح)
- `SoftUi.kt`: `LocalSoftFloating` جديد؛ `SoftDialog` حين يكون صحيحًا: لوحة مستديرة الزوايا الأربع (`radiusPanel`)، بعرض أقصى `panelWidth`، عند أسفل اليسار بعد عمود الأدوات (`touch + pad8`) وبهامش `pad8`، بلا تعتيم للوحة الرسم، وبلا المقبض؛ الحوارات الأخرى بلا تغيير
- `ColorDialog.kt`: يُشغَّل عائمًا (`LocalSoftFloating`)؛ أزرار الراديو الثلاثة (واحد، خطي، شعاعي) صارت ثلاثة تبويبات `SoftChip` في صف واحد بارتفاع 48dp (تغيير النوع يعيد التحرير إلى اللون الأول كما كان)؛ يشمل كل مواضع استدعاء `ColorDialog` (المشروع، الطبقة، المشهد 3D)
- ما قرأته: المهارتان كما في 0.259؛ `search.py`: ux «color picker swatches history» (لا يُعتمد اللون وحده: للمربعات أسماء hex ودلالة اختيار موجودة)، وweb «color picker panel tabs» (حتى 5 تبويبات: ثلاثة)، وstyle «dark glass panel»
- لم يتغير: محتوى الحوار (المنتقي، القيم، الطيف، الانسجام، الأحمر، ألواني) وأزرار موافق وإلغاء
- يلزم فحص الجهاز: أن اللوحة لا تحجب عمود الأدوات، وعلى الهاتف الضيق (عرضها نحو 300dp)، وتباين النص على البلور، ولوحة المفاتيح مع حقل hex، TalkBack للتبويبات
- الخطوة التالية بعد «تم»: دفعة 2 (الأخيرة وألواني بزر +) بعد كلمة صور

## PATCH 0.261 (الشريط السياقي السفلي: كبسولة بلور عائمة تلتف على أزرارها؛ فوق 0.260 الأخضر)
- versionName "0.261.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.260 أخضر
- المرجع: صورة `iPad vector app bottom toolbar` (كبسولة سياقية عائمة فوق اللوحة تلتف على نحو 8 أيقونات بيضاء، بلا زر مظلَّل، فوقها شريحة قياس زرقاء؛ ليست شريط تنقل ثابتًا)؛ القرار المثبت (بلور بلا Material) يغلب
- `Bars.kt` (`ActionRow`): كان شريطًا بعرض الشاشة كلها؛ صار كبسولة بلور تلتف على أزرارها في الوسط (`Box` مركزي + `ScrollRow`)، وتتمرر جانبيًا إن ضاقت؛ الفراغ بين الأزرار `pad8` بدل `pad4`؛ يشمل الشريط السياقي و`MainBar`
- `IconButtons.kt` (`IconTap`): زر الأيقونة `outlined` على البلور بلا خلفية فردية (شفاف)؛ الزر النصي («تم» و«إلغاء») يبقى بخلفية `white12`؛ لا أثر على الأسطح الفاتحة
- شريحة القياس (`DimensionLabel`) موجودة أصلًا تحت التحديد، لم تُلمس
- ما قرأته: المهارتان كما في 0.259؛ `search.py`: ux «floating contextual toolbar selection» (لا قاعدة خاصة: أسماء وصول وحالة)، وweb «bottom bar action icons» (3 إلى 5 عناصر، أيقونات زخرفية مخفية)، وux «contrast text 4.5 dark glass»
- لم يتغير: صف التراجع والإعادة واللون والقائمة، وأسماء الوصول وأحجام اللمس (48dp)
- يلزم فحص الجهاز: وضوح الأيقونة المعطّلة بلا خلفية (شفافية 50%)، تباين الأبيض على البلور، عرض الكبسولة على الهاتف الضيق، التمرير الجانبي
- الخطوة التالية بعد «تم»: كلمة صور جديدة (اللوحة اليمنى أو الشريط الجانبي)، ثم S-16 وS-20 على الجهاز

## PATCH 0.260 (الشريط العلوي: ثلاث كبسولات بلور واسم المشروع؛ فوق 0.259 الأخضر)
- versionName "0.260.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.259 أخضر
- المرجع: صورة `iPad vector app top bar` (Linearity Curve: ثلاث مناطق أفقية، العنوان بجانب أزرار اليسار، فراغات بدل فواصل، أزرار بتسميات تحتها)؛ القرار المثبت (بلور بلا Material، أيقونات فقط) يغلب فلا تسميات تحت الأيقونات، ولا Undo/Redo هنا (موجودان في `BottomDock`)
- `TopBar.kt`: بدل كبسولة واحدة ثلاث كبسولات `glass`: (رجوع، طبقات، إخفاء) ثم اسم المشروع ثم (أدوات، المزيد)؛ لمس الاسم يفتح إعادة التسمية (`onRename`، `Role.Button`، `onClickLabel`)؛ الاسم `BasicText` بسطر واحد وينتهي بـ«…» ويأخذ العرض المتبقي (`weight(1f, fill = false)`)؛ فراغ `pad8` بين الكبسولات؛ `Capsule` يقبل `modifier`؛ بلا استيراد material3 جديد؛ قائمة «المزيد» ما زالت فيها «اسم المشروع»
- ما قرأته: المهارتان كما في 0.259 (impeccable: `SKILL.md` و`android.md` و`operate.md` و`mode-operate.md` و`craft-floor.md` و`layout.md` و`adapt.native.md`؛ UI UX Pro Max: `SKILL.md` و`quick-reference.md` و`pro-rules.md`)؛ `search.py`: ux «top bar icon labels navigation» (أسماء وصول لأزرار الأيقونات: موجودة)، وux «icon labels caption»، وweb «toolbar overflow collapse» بلا نتيجة مؤكدة
- لم يتغير: الأزرار وأحجامها (48dp من 0.259) وقوائم الأدوات و«المزيد»
- يلزم فحص الجهاز: عرض الاسم على الهاتف الضيق (الكبسولتان الجانبيتان نحو 152 و104dp)، تباين الأبيض على البلور، TalkBack للاسم
- الخطوة التالية بعد «تم»: كلمة صور جديدة (الشريط السفلي أو الجانبي)، ثم S-16 وS-20 على الجهاز

## PATCH 0.259 (B-13: أهداف لمس 48dp في الأشرطة وعمود الأدوات؛ فوق 0.258 الأخضر)
- versionName "0.259.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.258 أخضر
- المرجع: صورتان (Procreate Pocket على جهاز لوحي: أشرطة عائمة داكنة منفصلة عن اللوحة: عمود أدوات يسار، شريط علوي، شريط سياقي سفلي، لوحة يمين، ولوحة أرقام عائمة)؛ القرار المثبت (بلور بلا Material) يغلب
- `Dimens.touch` من 40 إلى 48dp: كل أزرار `IconTap` وصفوف `PopMenu` وحقول `SoftUi` وألواح الألوان والمنزلقات الجانبية صارت 48dp بحد أدنى (أُغلق B-13 في الأشرطة)؛ `touchNarrow` بقي 40
- `ToolRail.kt`: الفراغ الرأسي بين أزرار العمود ومجموعاته من `pad4` إلى `pad8` (8dp بين الأهداف)، والعمود أعرض تلقائيًا (`railWidth()` = `touch`)
- `instructions/REPLY_STYLE.md` (جديد): لا كلام زائد، المضمون فقط في 50 كلمة أو أقل إلا إن طلب المستخدم؛ أُدرج في الفهرس وفي `NEW_CHAT.md`؛ ومسارات المهارتين الفعلية في `UI_SKILLS.md`
- ما قرأته: impeccable (`SKILL.md` و`android.md` و`operate.md` و`mode-operate.md` و`craft-floor.md` و`layout.md` و`adapt.native.md`؛ لا `PRODUCT.md`) وUI UX Pro Max (`SKILL.md` و`quick-reference.md` و`pro-rules.md`)؛ `search.py`: ux «touch target size spacing» (48dp وفراغ 8dp)، وweb «icon button toolbar touch» (فراغ 8dp وأسماء للأزرار)، وstyle «dark glass floating toolbar» (بلور بشفافية 15-30%)، وstack jetpack-compose «touch target» بلا نتيجة مؤكدة
- لم يتغير: `touchBig` وأحجام الأيقونات وألوان البلور
- يلزم فحص الجهاز: ضيق عمود الأدوات والشريط العلوي على الهاتف الضيق (الأزرار أكبر بـ8dp)، تمرير العمود، Accessibility Scanner وTalkBack
- الخطوة التالية بعد «تم»: S-16 وS-20 على الجهاز، ثم S-03

## PATCH 0.258 (S-18 دفعة 4ج من 3: صقل لوحة الطبقات؛ فوق 0.257 الأخضر؛ بها تنتهي S-18)
- versionName "0.258.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.257 أخضر
- المرجع: صورتان `blur panel divider` (Procreate، قائمة Adjustments وشريط شرائح): فواصل رفيعة بين المجموعات، شريط داكن شفاف، مقابض دائرية؛ والقرار المثبت (بلور بلا Material) يغلب
- `LayersPanel.kt`: `LpDivider` (خط رفيع `Dimens.hairline` بلون `LpFaint`) تحت الترويسة وفوق التذييل ليفصل الثابت عن القائمة المتحركة؛ التذييل يمرّر `trackHeight = touchBig` و`hollowThumb = true`
- `SoftUi.kt` (`SoftNumberField`): معاملان اختياريان بقيمتين افتراضيتين تحفظان السلوك القديم: `trackHeight` (الافتراضي `Dimens.touch`) و`hollowThumb` (مقبض حلقة بمركز معتم بدل القرص الممتلئ)؛ لا تغيير في بقية الحوارات
- أثره: شريط التذييل 48dp ارتفاعًا (يغلق جزءه من B-13)، ومقبضه حلقة كالمرجع
- ما قرأته: impeccable كاملًا (`SKILL.md` و`references/` و`templates/`؛ `slop_detector.py` ما زال بخطأ صياغة سطر 54؛ لا `PRODUCT.md` ولا `DESIGN.md`) وUI UX Pro Max (`SKILL.md` و`quick-reference.md` وجداول jetpack-compose وapp-interface وmotion)؛ `search.py`: ux «divider hairline separator» بلا نتيجة، وweb «touch spacing» (8dp بين الأهداف)، وstyle «slider thumb ring» بلا نتيجة، وstack «accessibility» (contentDescription وsemantics)، وux «contrast text 4.5» (أبيض على داكن)
- لم يتغير: الترويسة والصفوف والتبويبات
- يلزم فحص الجهاز: وضوح الفاصل على البلور، المقبض الحلقة فوق المسار، ارتفاع التذييل على الهاتف الضيق، TalkBack
- الخطوة التالية بعد «تم»: S-18 مكتملة؛ ثم الجهاز (S-16 وS-20 وB-13) أو ما تختاره

## PATCH 0.257 (S-18 دفعة 4ب من 3: تذييل «الشفافية %» ثابت؛ فوق 0.256 الأخضر)
- versionName "0.257.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.256 أخضر
- المرجع: صورة `opacity slider panel footer` (Affinity): عنوان يسارًا والنسبة يمينًا، مقبض حلقة مفرغة، مسار فاتح حتى المقبض؛ والقرار المثبت (بلور بلا Material) يغلب
- `LayersPanel.kt`: `LpOpacityFooter` أسفل قائمة تبويب الطبقات خارج التمرير: `SoftNumberField` الموجود (شريط + رقم يُكتب) داخل سطح البلور الداكن، بعنوان «الشفافية %» (`layers_opacity_pct`)؛ يعرض شفافية أول شكل محدد ويطبّقها على المحدد كله (`editor.setOpacity`)؛ خطوة تراجع واحدة لكل لمسة (قيمة حية أثناء السحب ثم تثبيت عند الرفع)؛ دون تحديد: معطّل بشفافية 40% ولا يقبل لمسًا ودلالة `disabled`
- دلالات الشريط: `stateDescription` («N%») و`progressBarRangeInfo` و`setProgress` (بديل عن السحب لقارئ الشاشة، 19 خطوة)
- ما قرأته (كاملًا): impeccable (`SKILL.md` و`references/design-principles.md` و`anti-patterns.md` و`templates/`)؛ لا `PRODUCT.md` ولا `DESIGN.md` في المستودع (يُقترح `init` لاحقًا)؛ `slop_detector.py` فشل بخطأ صياغة في سطر 54 (وهو للويب أصلًا، فلم يُشغَّل). UI UX Pro Max: `SKILL.md` و`quick-reference.md` كله و`data/stacks/jetpack-compose.csv` (52 قاعدة) و`app-interface.csv` و`motion.csv`؛ `search.py`: stack «semantics» و«hoist»، وux «dragging alternative» (بديل لقارئ الشاشة عن السحب: نُفِّذ) و«disabled state opacity» (التعطيل 0.38–0.5 مع دلالة: نُفِّذ 0.4)، وweb «touch target size» (48dp: الشريط 40dp، يُعالج في 4ج مع B-13)، وstyle «dark glass translucent»، و`--design-system -p Marlin` (موجّه للويب فتُجوهل)
- ملاحظة: `nav-label-icon` (تبويبات بأيقونة واسم) يخالف قرار المستخدم (أيقونات فقط)؛ القرار يغلب
- لم يتغير: الترويسة والصفوف؛ شكل مقبض الشريط من `SoftNumberField` كما هو (حلقة مفرغة في المرجع: يُنظر في 4ج)
- يلزم فحص الجهاز: ارتفاع التذييل على الهاتف الضيق، تباين الأبيض على البلور، شفافية مجموعة متعددة القيم (يُعرض أول شكل)، TalkBack (الشريط بلا قيمة دلالية بعد)
- الخطوة التالية بعد «ابدأ»: 4ج (صقل: فاصل خفيف، دلالات الشريط، 48dp)؛ كلمة الصور بعد «تم»

## PATCH 0.256 (S-18 دفعة 4أ من 3: ترويسة لوحة الطبقات؛ فوق 0.255، و0.254 أخضر مؤكد)
- versionName "0.256.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.254 أخضر
- الدفعة 4 قُسمت بطلبه إلى 3: 4أ الترويسة (هذه)، 4ب تذييل «الشفافية %» ثابت، 4ج صقل (فاصل خفيف، دلالات، 48dp)
- المرجع: صورة `layers panel header footer` (Procreate): عنوان «Layers» و«+» بلا إطار، لوحة داكنة شفافة بحد رفيع، بلا تذييل أزرار؛ القرار المثبت (تكرار وحذف ثابتان) يغلب
- `LayersPanel.kt` (`LpHeader`): سطر الترويسة: «الطبقات» يبدأ من البداية، ثم تكرار وحذف (أيقونات Lucide بلا إطار، 48dp، يتبعان التحديد: معطّلان بنسبة 40% ولا يُلمسان دون تحديد) ثم «+» ثم إغلاق؛ «تحديد» والبحث نزلا إلى سطر هادئ تحت الترويسة (العرض لا يتسع لستة أزرار)
- `LpIcon` و`LpRound`: معامل `enabled` (شفافية 40% ومنع اللمس)؛ `lpIconName` صارت `@Composable` وتقرأ اسمي «تكرار» و«حذف» من `strings.xml` (`layers_duplicate` و`layers_delete`)
- ما قرأته: impeccable (`SKILL.md` و`design-principles.md` و`anti-patterns.md`؛ لا `reference/android.md` ولا `craft-floor.md` ولا سكربت `context` في هذه النسخة) وUI UX Pro Max (`SKILL.md` و`quick-reference.md`؛ ولا `pro-rules.md`)؛ `search.py`: stack jetpack-compose «pinned header footer list» بلا نتيجة، وux «slider label value fixed footer» (موضع ثابت دون تغطية المحتوى)، وicons «icon only button add» (اسم وصول لكل زر أيقوني)، وstyle «glassmorphism dark header» (تباين 4.5:1)
- لم يتغير: التبويبات، الصفوف، التذييل (4ب)
- يلزم فحص الجهاز: ازدحام الترويسة على 290dp (اسم + 4 × 48)، ارتفاع السطر الجديد، وضوح المعطّل، TalkBack
- الخطوة التالية بعد «ابدأ»: 4ب (تذييل «الشفافية %» ثابت)؛ كلمة الصور بعد «تم»

## PATCH 0.255 (توثيق فقط: أمر المحادثة الجديدة؛ فوق 0.254 غير المؤكد)
- versionName "0.255.$build". لا تغيير في السلوك
- جديد: `instructions/NEW_CHAT.md` (أمر جاهز للنسخ إلى أي محادثة: قراءة الملفات، المهارتان، كلمة الصور، «موافق» و«تم»)؛ مدرج في `instructions/README.md` وفي `HANDOFF`
- الـ zip يضم ملفات 0.254 أيضًا لأنها لم تُؤكَّد
- الخطوة التالية بعد «ابدأ»: S-18 الدفعة 4

## PATCH 0.254 (S-18 دفعة 3 من 4: شريط التبويبات الزجاجي العائم؛ فوق 0.253 الأخضر)
- versionName "0.254.$build". لم يُجرَّب البناء
- مؤكد من المستخدم: 0.253 أخضر
- المرجع: صورة `panel shape` (iPad vector app layers panel): شريط أيقونات مستدير فوق اللوحة، وتحته اللوحة مستقلة
- `LayersPanel.kt` (`SidePanel`) فقط: صار عمودًا: كبسولة بلور (`glass(CircleShape)`) للتبويبات الأربعة (تحديد، طبقات، نمط، مكتبة) ثم `pad8` ثم اللوحة الزجاجية (`weight(1f)`)؛ الصف القديم أسفل اللوحة حُذف فزادت مساحة القائمة
- التبويبات أيقونات فقط بحجم `big` (48dp)، والمختار بقرص أبيض شفاف (`active`) دون نقطة؛ الاسم يُقرأ للقارئ (contentDescription) ويظهر بالضغط المطوّل، والحالة `selected`
- ما قرأته: impeccable (`SKILL.md` و`references/` الاثنان، وليس فيه `reference/android.md` ولا `craft-floor.md` ولا سكربت `context`) وUI UX Pro Max (`SKILL.md` و`quick-reference.md`؛ ولا `pro-rules.md` في هذه النسخة)؛ شغّلت `search.py`: stack jetpack-compose «tab bar selected» بلا نتيجة، ثم «semantics selected» (Semantics: Modifier.semantics)، وux «icon only tabs labels» (تسميات وصول لأزرار الأيقونات، لا لون وحده)، وstyle «glassmorphism dark floating» (تباين النص 4.5:1 على الزجاج)
- تحذير المهارة: تنقّل بأيقونات فقط يخالف توصية «أيقونة واسم»؛ القرار بالمرجع (أيقونات فقط) والاسم بالضغط المطوّل
- قرار: S-30 يُوسَّع: يُزال كل Material حتى `Text` و`Icon` و`LocalContentColor`؛ `instructions/UI_STYLE.md` بصياغة جديدة (لا استيراد جديد من `material3` إطلاقًا)
- لم يتغير: الترويسة والتذييل (الدفعة 4)، محتوى التبويبات، أهداف اللمس في الصفوف
- يلزم فحص الجهاز: عرض الكبسولة على الهاتف الضيق (4 × 48dp داخل 290dp)، وتكلفة بلورين معًا أثناء السحب، وتباين القرص الأبيض الشفاف، وTalkBack
- الخطوة التالية بعد «ابدأ»: الدفعة 4 (ترويسة حذف وتكرار وإضافة ثابتة وتذييل «الشفافية %» ثابت)؛ كلمة الصور بعد «تم»

## PATCH 0.253 (S-18 دفعة 2 من 4: صف الطبقة؛ فوق 0.252 الأخضر)
- versionName "0.253.$build". البناء أخضر مؤكد (من المستخدم في 0.254)
- مؤكد من المستخدم: 0.252 أخضر
- المرجع: صورة `layer row` (iPad vector app layers panel). الصفوف الثلاثة (طبقة ومجموعة وشكل) في `LayersPanel.kt`
- «100%» صارت تحت الاسم دائمًا بخط 12sp (كان صف الشكل يخفيها عند 100%)؛ لمسها يفتح قائمة النسب، ودلالتها «الشفافية N%»
- الاسم الطويل ينتهي بنقاط (`Ellipsis`) وعدد العناصر `(n)` يبقى كاملًا (`LpName`)
- القفل داخل دائرة رفيعة (`LpRound` بـ `ring`)؛ الظهور صار `circle_check` (ظاهر) و`circle` (مخفي) بدل العين، في الطبقة والمجموعة والشكل والصورة المرجعية؛ الحالة بالشكل لا باللون وحده، وتُقرأ للقارئ (`stateDescription`: مقفلة/مفتوحة/ظاهرة/مخفية)
- `strings.xml`: `layers_locked` و`layers_unlocked` و`layers_visible` و`layers_hidden` و`layers_opacity`
- جديد: `instructions/UI_STYLE.md` (قرار المستخدم): الأشرطة والأزرار والبطاقات كلها بلور، وابتعاد كامل عن Material 3 ولغة Google؛ مدرج في فهرس `instructions/README.md` وفي `HANDOFF` و`UI_SKILLS`. المتبقي من Material: S-30
- لم يتغير: السطح الزجاجي، التبويبات (أسفل بعد)، الترويسة والتذييل، أهداف اللمس (B-13)
- يلزم فحص الجهاز: ضيق الاسم الطويل، ارتفاع الصف مع تكبير الخط (الاسم 14sp والنسبة 12sp في 48dp)، منطقة لمس النسبة (نحو 24dp بصريًا، وCompose يوسّعها)، تباين القفل البرتقالي على الزجاج، TalkBack
- الخطوة التالية بعد «ابدأ»: الدفعة 3 (شريط التبويبات الزجاجي العائم)

## PATCH 0.252 (S-18 دفعة 1 من 4: سطح اللوحة زجاجي داكن؛ فوق 0.251)
- versionName "0.252.$build". لم يُجرَّب البناء
- قرار المستخدم: S-18 في 4 دفعات، والتبويبات «ب» (شريط زجاجي عائم فوق اللوحة، كما في الصورة)، والأشرطة والتبويبات والأزرار كلها على بلور؛ لا تبدأ الدفعة التالية قبل قوله «ابدأ»
- الدفعات: 1) سطح زجاجي داكن وألوان النص (هذه)؛ 2) الصف: «100%» تحت الاسم، قفل ودائرة ظهور ✓، اختصار بنقاط؛ 3) شريط التبويبات الزجاجي العائم فوق اللوحة؛ 4) ترويسة ثابتة (حذف وتكرار وإضافة) وتذييل «الشفافية %» ثابت
- المرجع البصري: iPad vector app layers panel (لوحة زجاجية داكنة يتسرب منها لون الرسم، ترويسة وتذييل ثابتان، شريط أيقونات عائم فوقها)
- `LayersPanel.kt` فقط: `SidePanel` صار `Box(frame.glass(...))` بدل `SoftSurface` بسطح فاتح، ويمرّر `LocalSoftDark` و`LocalOnDark` و`LocalContentColor` أبيض؛ `LpInk` (أبيض) و`LpFaint` (`Palette.white12`) بدل `Soft.ink` و`Soft.tint`؛ لون التفعيل (بحث وتصفية وقفل) برتقالي `LpOrange` بدل `Soft.accentA` الداكن؛ النص الداكن بقي فقط على الصف المحدد (برتقالي) والحالي (خوخي) وصف الجذر (`onLight`)
- التباين المحسوب: أبيض على الزجاج `glassDark` (70%) نحو 6.5:1 فوق خلفية بيضاء و8.7:1 فوق البرتقالي؛ لم يُقَس على الجهاز
- لم يتغير: التخطيط والتبويبات (أسفل بعد) والحركة والدلالات
- يلزم فحص الجهاز: وضوح النص فوق ألوان الرسم، وتأثير البلور في الأداء أثناء السحب
- الخطوة التالية بعد «ابدأ»: الدفعة 2 (الصف)؛ كلمة الصور لها: `layer row`

## PATCH 0.251 (توثيق فقط: مجلد التعليمات؛ فوق 0.250 الأخضر)
- versionName "0.251.$build". لا تغيير في السلوك
- مؤكد من المستخدم: 0.250 أخضر ومعه 0.249 (S-17 وS-22)؛ صُحّحت عبارة «لم يُؤكَّد» في 0.249 و0.250
- جديد: مجلد `instructions/` (`README.md` فهرس وقاعدة، و`UI_SKILLS.md`): في أي خطوة تعدّل الواجهة تُستعمل مهارتا impeccable وUI UX Pro Max بمراجعهما وسكربتاتهما (`impeccable context` عبر `sh`، و`search.py --stack jetpack-compose`)، في كل محادثة جديدة
- `HANDOFF`: قسم «مهارات الواجهة» يشير إلى المجلد ويصحّح حجم impeccable (نحو 7KB، وله `reference/` و`scripts/`)؛ «بداية محادثة جديدة» تبدأ بقراءة `instructions/README.md`
- `instructions/UI_IMAGES.md` (جديد) وقسم «حلقة الصور المرجعية» في `HANDOFF`: قبل كل تعديل واجهة كلمة مفتاحية واحدة للمستخدم، ثم صوره، ثم النتائج و«موافق» والباتش، وبعد «تم» الكلمة التالية
- `README.md` الجذر: سطر يشير إلى المجلد
- الخطوة التالية بعد «التالي»: S-18 (لوحة الطبقات الزجاجية؛ ينتظر اختيار أ/ب لمكان التبويبات)، ثم الجهاز (S-16 وS-20 وB-13)

## PATCH 0.250 (توثيق فقط: مهارات الواجهة؛ فوق 0.249 غير المؤكد)
- versionName "0.250.$build". لا تغيير في السلوك. البناء أخضر مؤكد
- `HANDOFF`: قسم «مهارات الواجهة (إلزامي في كل مرة)»: قراءة impeccable وui-ux-pro-max كاملتين مع المراجع والسكربتات قبل أي عمل على الواجهة
- `SUGGESTIONS`: `S-29` إعادة بناء الواجهة على المهارتين
- الـ zip يضم ملفات 0.249 أيضًا لأنها لم تُؤكَّد
- الخطوة التالية بعد «التالي»: S-18 (ينتظر الصورة)، ثم الجهاز (S-16 وS-20 وB-13)

## PATCH 0.249 (صغيرة ب: S-17 وS-22؛ فوق 0.248 الأخضر)
- versionName "0.249.$build". البناء أخضر مؤكد
- S-17: أيقونة `pencil_line` لصف «اسم المشروع» و`clipboard_paste` لـ«لصق» (كانت `square_plus`) في `Icons.kt`؛ `MenuEntry.header` و`asHeader()` جديدان، و`PopHeader` في `PopMenu.kt` (نص صغير بلا صف ولا نقر، دلالته heading)؛ صف «اللوحة: …» في قائمة «عرض» صار عنوانًا
- S-22: الأقنعة الست (القص، الشفافية، التحرير، الإطلاق، العكس، تبديل القص) انتقلت من «دمج» (15 بندًا) إلى قسم جديد «أقنعة» (بأيقونة `venetian_mask` وحدّ أدنى شكلان كـ«دمج»)؛ «دمج» بقي 9 بنود؛ «تحويل» بلا تقسيم (13 بندًا)
- الجديد في الكود: `SelectionMenus.kt` (`ToolGroup("أقنعة")`) و`ToolsMenu.kt` و`ContextBar.kt` (حدّ الشكلين لـ«أقنعة»)
- سُجّل B-40: «تحرير القناع» لا يعمل أبدًا من القائمة (يشترط شكلًا واحدًا والقسم يشترط اثنين)
- S-18 لم يُنفَّذ: ينتظر الصورة المرجعية
- أسماء أيقونات Lucide فُحصت في الحزمة العامة لا في `icons-lucide-android:2.2.1`؛ إن غاب اسم يفشل البناء
- الخطوة التالية بعد «التالي»: الجهاز (S-16 وS-20 وB-13)، وS-18 إن وصلت الصورة

## PATCH 0.248 (صغيرة أ: S-19 وS-10؛ فوق 0.247 الأخضر)
- versionName "0.248.$build". البناء أخضر مؤكد
- S-19: 156 تسمية حقل صارت في `strings.xml` (`field_*`) من `MainActivity.kt` و`Outline.kt` و`TransformEach.kt`
- S-10: ملف جديد `ImageColors.kt` (`mainColors` و`contrastRatio` و`LocalPicture`)؛ في `ColorDialog` سطر تباين، وزر «ألوان من الصورة» يظهر عند وجود صورة مرجعية ويحفظ في «ألواني»
- S-15 لم يُنفَّذ: يحتاج حفظ معاملات القطاع في ملف المشروع؛ دفعة وحده
- الخطوة التالية بعد «التالي»: «صغيرة ب» (S-17 وS-22 وS-18)

## PATCH 0.247 (توثيق فقط: مقارنة الأدوات؛ فوق 0.246 الأخضر)
- versionName "0.247.$build". لا تغيير في الكود
- `COMPARISON`: جدول مقارنة الأدوات المشتركة مع vectorcraft
- `SUGGESTIONS`: `S-24..S-28`
- الخطوة التالية بعد «التالي»: دفعة «صغيرة أ» (S-19 وS-10 وS-15)

## PATCH 0.246 (B-16: RTL؛ فوق 0.245 الأخضر)
- versionName "0.246.$build". لم يُجرَّب البناء
- `AndroidManifest.xml`: `supportsRtl="true"`
- `MarlinScreen`: المحرر داخل `LocalLayoutDirection = Ltr`؛ شاشة المشاريع تتبع لغة الجهاز
- `SoftDialog` و`PopMenu` وتلميح `IconTap`: يمرّرون اتجاه المستدعي إلى النافذة الجديدة
- فحص الجهاز (لغة عربية): المشاريع معكوسة وقوائمها وحواراتها RTL؛ المحرر وقوائمه وحواراته كما كان
- الخطوة التالية: B-13 المتبقي (الجهاز)، ثم U7 (S-03 وS-19) بعد «التالي»

## PATCH 0.245 (B-13 جزئيًا: أهداف لمس الطبقات؛ فوق 0.244 الأخضر)
- versionName "0.245.$build". لم يُجرَّب البناء
- `LayersPanel`: كل `Dimens.touch` (9 مواضع) صار `Dimens.touchBig` (48dp = ارتفاع الصف، فلا يكبر الصف)؛ أزرار الصف الضيقة (النسبة والقفل والعين والطي) 40×48 بدل 32×40؛ المقبض 40×48 بدل 24×48
- `Dimens.touchNarrow` = 40
- الثمن: اسم الطبقة أضيق نحو 40dp (يُقطع بنقاط)؛ يلزم فحص الجهاز
- لم يُلمس: أزرار الأشرطة (`IconTap` 40dp) و`SideSliders`؛ B-13 يبقى مفتوحًا لهما ولعرض 48 الكامل بـ Accessibility Scanner
- الخطوة التالية: B-16 (RTL) على الجهاز، ثم U7 (S-03 وS-19) بعد «التالي»

## PATCH 0.244 (دفعة التنظيف والصقل: B-01..B-03 وB-05 وB-06 وB-07 وB-20؛ فوق 0.243 الأخضر)
- versionName "0.244.$build". لم يُجرَّب البناء
- حُذفت الدوال الميتة من `Editor.kt`: `cycleBoardCorner` و`setCornerRadius` و`moveLayer` (B-01..B-03)
- `Palette`: جديد `white` و`black` و`sceneShadow`؛ `Scene3D.kt` يقرأ `Palette.sceneShadow` (B-05)
- B-06: كل `Color.White` و`Color.Black` صارت `Palette.white` و`Palette.black` (64 موضعًا في 15 ملفًا)؛ `Color.Gray` صار `Palette.gray400` (3 مواضع: حدّا مربعين وخط متقطع؛ الرمادي أفتح قليلًا)
- B-07: `CanvasArea.kt` يعيد `editor.dragging = false` في `finally`، فلا تبقى الأشرطة خافتة إن أُلغيت الإيماءة
- B-20: أُغلق دون تغيير: الأيقونات الثلاث زخرفية بجانب نص، و`null` صحيح
- B-19 بقي مفتوحًا (تصميم واجهة كبير)؛ سُجّل `S-23`
- الخطوة التالية: على الجهاز فقط (B-13 وB-16)، ثم U7 (S-03 وS-19) بعد «التالي»

## PATCH 0.243 (دفعة التسميات: B-14 وB-15 وB-18؛ فوق 0.242 الأخضر)
- versionName "0.243.$build". لم يُجرَّب البناء
- الأسماء المعروضة فقط (`shownAs`)؛ مفاتيح `MenuEntry.label` بقيت (أيقونات وبحث)
- `strings.xml`: `topbar_layers` و`bars_tab_layers` = «الطبقات»؛ `corner_close_panel` = «إغلاق الزوايا»؛ `transform_title` = «تحويل رقمي»؛ جديد: `menu_transform_numeric` و`menu_duplicate` و`menu_join_points` و`menu_cut_at_point` و`menu_union` و`menu_keep_ratio` و`why_need_two` و`why_need_point` و`why_need_two_points` و`rotate_fit_hint`
- `LayersPanel`: «قيم» صارت «الموضع والحجم» (`dlg_pos_size`)، و«رؤوس الأسهم» صارت «رؤوس أسهم» (`arrow_title`)
- `SelectionMenus`: «قيم» تعرض «تحويل رقمي»، و«دمج» (اتحاد) تعرض «اتحاد»، و«نسبة» تعرض «حفظ النسبة»
- `ContextBar`: `ActionList.add(..., nameRes)` و`ActionItem` لعرض «تكرار» بدل «نسخ الشكل»؛ «مقص» (نقطة) تعرض «قص عند النقطة»؛ «دمج نقطتين» تعرض «وصل نقطتين»؛ `selectionMore` صار ينسخ `res` و`args` (كان يفقد الاسم المعروض) ويضيف سبب التعطيل
- `MenuEntry.why` (مورد نص) يقرأه `PopRow` كـ `stateDescription` عند التعطيل: «اختر شكلين أو أكثر»، «اختر نقطة»، «اختر نقطتين»
- `RotateView`: زر % يعلن «اضغط للملاءمة» (`state`)
- أُصلح `B-14` و`B-15` و`B-18`؛ سُجّل `S-22`
- الخطوة التالية: دفعة التنظيف والصقل (B-01..B-03 وB-05 وB-06 وB-07 وB-19 وB-20) بعد «التالي»

## PATCH 0.242 (مراجعة الواجهة impeccable، الدفعة 5 من 5: المشاريع والحركة؛ فوق 0.241 الأخضر)
- versionName "0.242.$build". لم يُجرَّب البناء
- `Motion.kt`: `MotionPrefs.reduced` من `ANIMATOR_DURATION_SCALE == 0`؛ عندها `enterSpring` و`exitSpring` و`pressSpring` تعيد `snap()`؛ يُحدَّث في `onCreate` و`onResume` (`MainActivity.kt`)
- `Projects.kt`: تباين التاريخ والحالة الفارغة 0.7؛ الشبكة `Adaptive(Dimens.cardMin)` (جديد: 96dp)
- الحالة الفارغة بلا تغيير: زر «لوحة جديدة» ظاهر دائمًا أسفل الشاشة، فلا حاجة لزر ثانٍ
- «الإعدادات» كما هي (S-21)؛ RTL (B-16) مفتوح عمدًا: يحتاج الجهاز
- سُجّل `B-37..B-39` (مُصلَحة) و`S-21`
- انتهت مراجعة الواجهة (5 من 5). الخطوة التالية: ما بقي من الخطة: تسميات (B-14، B-15، B-18)، RTL (B-16، الجهاز)، تنظيف (B-19 وB-01..B-07 وB-20)، ثم U7 وS-19

## PATCH 0.241 (مراجعة الواجهة impeccable، الدفعة 4 من 5: الحوارات؛ فوق 0.240 الأخضر)
- versionName "0.241.$build". لم يُجرَّب البناء
- `SoftUi.kt`: `SoftButton` دور زر؛ `SoftChip` دور زر و`selected`؛ `SoftRadio` دور `RadioButton` و`selected`؛ عنوان `SoftDialog` `heading()`؛ دالة جديدة `Modifier.swatchTap(c, chosen, onPick)` (الرمز اسمًا، دور زر، `selected`)
- `ColorDialog`: المربعات بـ `swatchTap`؛ صفوف الوضع `selectable` بدور `RadioButton`؛ «حفظ» و«حذف» المعطّلان يعلنان السبب (`stateDescription`)؛ حدود المربعات `Palette.gray400` بدل `Color.Gray`
- `GridDialog` (`Dialogs.kt`): دوائر الألوان بـ `swatchTap`
- حوار «مشاركة»: زر «إغلاق» بدل «إلغاء»
- «تخصيص الشريط»: الرقاقات تعلن «ظاهر/مخفي»
- U7: 47 عنوان حوار (`dlg_*`) في `MainActivity.kt` و`LayersPanel.kt` و`Outline.kt` و`TransformEach.kt`، ونصوص «مساعدة» و«تخصيص الشريط» و«مشاركة» و«تم»؛ تسميات الحقول بقيت حرفية (S-19)
- تُرك: شريط السحب `white40` (زخرفة بلا نص)؛ `Color.White` في `SoftDialog` (B-06)
- سُجّل `B-31..B-36` (مُصلَحة) و`S-19` و`S-20`؛ عُدّل `B-19`
- الخطوة التالية: الدفعة 5 (شاشة المشاريع والحالات الفارغة وحركة الواجهة وRTL) بعد «التالي»

## PATCH 0.240 (مراجعة الواجهة impeccable، الدفعة 3 من 5: اللوحات الجانبية؛ فوق 0.239 الأخضر)
- versionName "0.240.$build". لم يُجرَّب البناء
- `ColorPicker`: دلالات للمنتقي (اسم وقيمة)، وللشريطين (اسم وقيمة ونطاق وخطوات 5%)، ودور تبويب وحالة لأزرار الأنواع؛ حلقة الصبغة 24dp (`Dimens.iconLarge`) وارتفاع الشريطين `Dimens.touch`
- `ColorDock`: يعلن اللون الحالي (`#RRGGBB` أو «بلا لون»)، وظله `Dimens.elevation`
- `LayersPanel`: نص الصف المحدد `Soft.ink` بدل الأبيض على البرتقالي (7.7:1 بدل 2.2:1)؛ دور زر لـ `LpIcon` والصفوف وعناصرها، و`selected` للصفوف؛ تبويبات اللوحة بـ `active`؛ مقبض السحب والإجراء المعطّل 0.5
- `SideSliders` بلا تغيير (دلالاته من 0.236)
- سُجّل `B-26..B-30` (مُصلَحة) و`S-18`؛ نصان جديدان: `picker_area` و`color_dock_none`
- الخطوة التالية: الدفعة 4 (الحوارات كلها) بعد «التالي»

## PATCH 0.239 (مراجعة الواجهة impeccable، الدفعة 2 من 5: الأشرطة؛ فوق 0.238 الأخضر)
- versionName "0.239.$build". لم يُجرَّب البناء
- `IconTap`: `Role.Button`، و`disabled()` عند التعطيل، و`selected` عند الاختيار، ومعامل `state` اختياري لوصف الحالة؛ التلميح 3 ثوانٍ (`Dimens.tipMs`)
- `PopRow`: دور زر و`selected`، والمعطّل 0.5 بدل 0.35
- «حذف»: لون الخطر كاملًا في `ContextBar` و`SelectionShortcuts`، و`ActionButton` يلوّن ما يبدأ بـ«حذف»
- `BottomDock`: نقطة «القائمة» لها حالة للقارئ (`dock_menu_waiting`)
- `MainBar` (`Bars.kt`): صف واحد بلا تبويبات؛ حُذف تبويب «طبقات» (الطبقات في TopBar وقائمة «نافذة») و«المساطر والأدلة» من «نافذة» (باقية في «عرض»)
- «المزيد» من `topbar_more` بدل نص حرفي (3 في `ContextBar` و1 في `SelectionShortcuts`)؛ أيقونة «مساعدة» (`ic_marlin_help`) في قائمة «…»
- تنظيف: فرع ميت في `TopBar`، ومعامل `onLongClick` غير المستعمل في `ToolRail`
- سُجّل `B-21..B-25` (مُصلَحة) و`S-17`؛ نُقل `B-04` إلى المُصلَحة؛ نص واحد جديد: `dock_menu_waiting`
- الخطوة التالية: الدفعة 3 (اللوحات الجانبية: LayersPanel وColorDock وSideSliders وColorPicker) بعد «التالي»

## PATCH 0.238 (مراجعة الواجهة impeccable، الدفعة 1 من 5: الأساس؛ فوق 0.237 الأخضر)
- versionName "0.238.$build". لم يُجرَّب البناء
- المراجعة تقرأ الكود فقط: لا dp ولا sp حرفية خارج `Dimens`، وتباين الأبيض على الزجاج الداكن 6.4:1 فأعلى
- `Dimens.textValue` من 10sp إلى 12sp (نسب الطبقات والمنزلقان وقيمة الزر وتسمية الأبعاد)؛ قد يزيد زرٌّ بقيمة نحو 4dp في الطول
- `IconTap` (`IconButtons.kt`): شفافية الأيقونة المعطّلة من 0.32 إلى 0.5 (التباين كان 2.0:1)
- `B-13`: لم يُغيَّر التخطيط عمدًا؛ Compose يوسّع منطقة اللمس إلى 48dp لكن حدود الوصول الدلالية تبقى 40 و32؛ تكبيرها يضيّق أسماء الطبقات
- سُجّل `B-20` (ثلاث أيقونات بلا وصف) و`S-16` (فحص الوصول على الجهاز)
- الخطوة التالية: الدفعة 2 من المراجعة (الأشرطة)؛ بلا نصوص جديدة

## PATCH 0.237 (اكتشاف B-11 وB-12 وB-17؛ فوق 0.236 الأخضر)
- versionName \"0.237.$build\". لم يُجرَّب البناء
- `B-11`: نقطة تنبيه (`Palette.coral`) على زر «القائمة» (`BottomDock.kt`، `DockRound(badge)`) عند أداة التحديد مع وجود تحديد والقائمة مغلقة
- `B-12`: الضغط المطوّل على مجموعة أدوات يعرض اسمها (حُذف `onLongClick` من `ToolRail.kt`)؛ القائمة بالضغطة الثانية كما كانت
- `B-17`: زر «…» (`ic_marlin_more`) على بطاقة المشروع يفتح قائمة الضغط المطوّل نفسها (`Projects.kt`)
- بلا نصوص جديدة (`topbar_more` موجود)
- الخطوة التالية: 0.238 = تسميات (B-14، B-15، B-18)

## PATCH 0.236 (وصول B-10؛ فوق 0.235 الأخضر)
- versionName "0.236.$build". لم يُجرَّب البناء
- `B-10`: `ColorDock.kt` دائرة اللون لها اسم «اللون» ودور زر وتسمية نقر «اختيار اللون»؛ `SideSliders.kt` (`VSlider`) فيه `semantics` (اسم، قيمة، نطاق 0..1، خطوات 5%، `setProgress`) والرقم المرئي مخفي عن القارئ منعًا للتكرار؛ `Projects.kt` زر الإعدادات صار أيقونة `lucide_ic_sliders_horizontal` بدل الترس، باسم «الإعدادات» ودور زر
- `B-13` لم يُغيَّر فيه الكود عمدًا: Compose يوسّع منطقة اللمس والوصول تلقائيًا إلى 48dp (`ViewConfiguration.minimumTouchTargetSize`)، وتكبير `Dimens.touch` أو استعمال `minimumInteractiveComponentSize` يوسّع التخطيط ويضيّق أسماء الطبقات (اللوحة 300dp)؛ يبقى مفتوحًا للتحقق على الجهاز
- نصوص جديدة: `color_dock_name` و`color_dock_pick`
- الخطوة التالية: 0.237 = اكتشاف (B-11، B-12، B-17)

## PATCH 0.235 (إصلاح أمان B-08 وB-09؛ فوق 0.234)
- versionName "0.235.$build". لم يُجرَّب البناء
- `B-08`: حوار تأكيد (حذف/إلغاء) قبل «حذف اللوحة» و«مسح الأدلة» (`Bars.kt`) و«مسح الكل» للشرائح (`ContextBar.kt`)؛ المفاتيح `confirmDeleteBoard` و`confirmClearGuides` و`confirmClearSlices` في `MainActivity.kt`؛ الدوال في `Editor.kt` لم تتغير؛ لم يُضف تراجع (سجله للأشكال فقط)
- `B-09`: `BottomDock.kt` صار `context = drawer == Menu || !optional || busy`، فيبقى شريط السياق («تم» و«إلغاء») ظاهرًا مع «القائمة»
- النصوص في strings.xml: `confirm_board_*` و`confirm_guides_*` و`confirm_slices_*`
- الخطوة التالية: 0.236 = وصول (B-10 دلالات صوتية، B-13 أهداف لمس 48dp)؛ U7 يتأجل بعدها

## توثيق فقط (بلا تغيير في الكود ولا في versionName)
- `docs/BUGS.md`: أُضيفت `B-08` إلى `B-19` من تحليل الواجهة (حرجة: حذف بلا تأكيد، «القائمة» تخفي «تم» و«إلغاء»، دلالات الوصول)
- خطة الإصلاح: 7 دفعات (أمان ← وصول ← اكتشاف ← تسميات ← RTL ← تكرار وقوائم ← صقل + B-01..B-07)
- بناء 0.234 لم يُؤكَّد أخضر بعد

## PATCH 0.234 («تحديد بمسار» S-12؛ فوق 0.233، ولم يُؤكَّد أخضر 0.233 من هنا)
- versionName "0.234.$build". لم يُجرَّب البناء
- `PickMode.Path` جديد في `Select.kt`؛ قائمة «تحديد» فيها إدخال «تحديد بمسار» (أيقونة `lucide_ic_route` الموجودة)؛ يفعَّل مثل «لاسو»
- السلوك: يسحب المستخدم خطًا مفتوحًا؛ `pathSelect` يثخّنه بعرض اللمس ثم يحدد كل شكل يتقاطع الخط مع مساحته أو مع حدّه (فتعمل المسارات المفتوحة والأشكال بلا تعبئة)؛ يحترم `pickable()` والنطاق و«تحديد متعدد»
- `CanvasArea.kt`: يُرسم الخط فقط دون تعبئة الحلقة الشفافة
- الرسائل نصوص عربية في `Select.kt` (لم يُنقل الملف بعد إلى strings.xml)؛ لم أطّلع على `select_by_path.rs` من vectorcraft (لا رابط له في المستودع)؛ المنطق مبني على تقاطع المسار نفسه الموجود في اللاسو
- الخطوة التالية: بعد تأكيد الأخضر، 0.235 = متابعة U7 (`ToolRail.kt` ثم `LayersPanel.kt`)

## PATCH 0.233 («نقل نصوص ToolsMenu وAddButton بأسلوب shownAs»؛ فوق 0.232 الأخضر)
- versionName "0.233.$build". لم يُجرَّب البناء
- U7: `AddButton.kt` (أحد عشر شكلًا بـ `shape_*`، و«نص» تعيد استعمال `text_title`) و`ToolsMenu.kt` («بحث» و«إعادة تلوين» والتكبير `tools_zoom_now` و`tools_zoom_to` بـ `%1$d%%`، ورسالتا `tools_need_one` و`tools_need_two`)؛ لا تغيير في السلوك
- `Section` في `ToolsMenu.kt`: `need` صار معرّف نص، وأُضيف `nameRes`؛ عناوين «عرض» و«رمز» و«ملف» تعيد استعمال `bars_tab_view` و`bars_symbol` و`bars_tab_file`
- `PopTabs` (في `PopMenu.kt`) صار فيه `names: Map<String, Int>` اختياريًا؛ المفتاح يبقى للأيقونة والاسم المعروض من strings.xml
- `gated()` صار ينسخ `res` و`args` فلا تضيع التسميات المنقولة
- مفاتيح «تحديد» و«دمج» و«نمط» بقيت عربية (من `ToolGroup`)؛ أسماؤها المعروضة تُنقل مع `SelectionMenus.kt`
- أسماء جديدة (15): `shape_*` و`tools_*`
- الخطوة التالية: `ToolRail.kt` ثم `LayersPanel.kt` ثم `ContextBar.kt`

## PATCH 0.232 («فصل مفتاح التسمية عن الاسم المعروض في MenuEntry ونقل نصوص Bars.kt»؛ فوق 0.231 الأخضر)
- versionName "0.232.$build". لم يُجرَّب البناء
- تصميم جديد: `MenuEntry` يبقى `label` فيه مفتاحًا (أيقونة `iconOf` و`plainName` ومطابقة `PopMenu` وترتيب البحث وعلامة «✓ ») وصار فيه `res` و`args` و`shownAs(id, args)` و`shownText(resources)`؛ الاسم المعروض يأتي من `strings.xml` إن وُجد `res` وإلا من `label`
- `PopRow` (في `PopMenu.kt`) و`CommandSearch` يعرضان `shownText`؛ البحث يطابق الاسم المعروض لا المفتاح
- `MenuButton` صار فيه `nameRes: Int? = null` اختياريًا؛ و`ActionButtonRes(label, nameRes, enabled, onClick)` جديد و`ActionButton` كما هو (يستدعي `ActionButtonCore`)؛ لا تغيير في بقية المستدعين
- `Bars.kt`: كل `MenuEntry` في `viewEntries` و`windowEntries` و`symbolEntries` و`fileEntries` يأخذ `.shownAs(R.string.…)`؛ وتبويبات `MAIN_TABS` و«بحث» وأزرار الشريط الرئيسي من `strings.xml`؛ المفاتيح العربية بقيت في `label` عمدًا
- لم يُنقل: `editor.golden.label` (من `Golden.kt`)؛ ولا تعديل لبقية الملفات التي تبني `MenuEntry` (`ContextBar.kt` و`LayersPanel.kt` و`ToolRail.kt` و`SelectionMenus.kt` و`SelectionShortcuts.kt` و`Projects.kt` و`TopBar.kt` و`ToolsMenu.kt` و`AddButton.kt`): تُنقل لاحقًا بـ `.shownAs`
- أسماء جديدة (55): `view_*` و`window_*` و`symbol_*` و`file_*` و`bars_*`؛ المُعاد استعماله: `projects_new_board` و`export_title` و`projects_share` و`chart_title`
- الخطوة التالية: `ToolsMenu.kt` و`AddButton.kt` بـ `.shownAs` (مع عناوين الأقسام بـ `nameRes`)؛ ثم `ToolRail.kt` ثم `LayersPanel.kt`

## PATCH 0.231 («نقل نصوص EffectsDialog وStrokeArt وBrushes وتسميات FxKind إلى strings.xml»؛ فوق 0.230 الأخضر)
- versionName "0.231.$build". لم يُجرَّب البناء
- U7: `EffectsDialog.kt` (حوارا الظل والتوهج والتمازج) و`StrokeArt.kt` (العرض المتغير ورؤوس الأسهم) و`Brushes.kt` (فرشاة على مسار) و`AddButton.kt` («إضافة» فقط): صارت `stringResource`؛ لا تغيير في السلوك؛ 38 نصًا جديدًا في `strings.xml`
- `FxKind` في `Effects.kt` صار فيه `labelRes: Int` بدل `label: String`؛ لا أحد غير `EffectsDialog.kt` يقرأ `label`
- `blend_steps` بمتغير `%1$d` (`BLEND_MAX`)؛ نصوص فيها `%` بلا متغير (`effects_opacity` و`blend_curve` و`common_size_percent` و`brush_jitter`) بـ `formatted="false"`
- مُعاد الاستعمال: `common_ok` و`common_cancel` و`common_convert_to_shapes`؛ جديد عام: `common_apply` و`common_size_percent`
- أسماء جديدة: `effects_*` و`blend_*` و`width_*` و`arrow_*` و`brush_*` و`add_button`
- لم يُنفَّذ: تسميات `MenuEntry` الاثنتا عشرة في `AddButton.kt` («مستطيل» وغيرها): مفاتيح أيقونات في `Icons.kt` و`plainName`؛ تنتظر تصميم فصل مفتاح الأيقونة عن الاسم المعروض مع `ToolsMenu.kt` و`SelectionMenus.kt`
- الخطوة التالية: `Bars.kt` (76 نصًا) وحدها؛ ثم `ToolRail.kt` ثم `LayersPanel.kt`

## PATCH 0.230 («نقل نصوص Lockup وMixModes وScene3D وCornerPanel إلى strings.xml»؛ فوق 0.229 الأخضر)
- versionName "0.230.$build". لم يُجرَّب البناء
- U7: `Lockup.kt` (19 نصًا) و`MixModes.kt` (18) و`Scene3D.kt` (17) و`CornerPanel.kt` (10 عرض): صارت `stringResource`؛ لا تغيير في السلوك؛ 59 نصًا جديدًا في `strings.xml`
- تصميم الـ enums: `LockupLayout` و`LockupGap` و`MixMode` صار فيها `labelRes: Int` بدل `label: String`؛ لا أحد غيرها يقرأ `label`
- رسالة الحفظ في `Scene3D.kt` داخل `main.post` تُقرأ بـ `ctx.getString`
- `CornerPanel.kt`: مفاتيح `iconOf("نقص")` و`iconOf("زيادة")` و`iconOf("حادة")` و`iconOf("تطبيق على الكل")` و`iconOf("إغلاق اللوحة")` ومفتاح التفعيل والتعطيل بقيت نصًا لأنها مفاتيح أيقونات في `Icons.kt`؛ والعرض صار من `strings.xml`
- أُخرج `ToolsMenu.kt` من الدفعة: تسميات `MenuEntry` («بحث» و«إعادة تلوين» و«تكبير N%») وعناوين الأقسام («عرض» و«رمز» و«ملف») مفاتيح أيقونات ومفاتيح تبويب (`iconOf` و`plainName` و`openSection`)، وعناوين مجموعات التحديد («تحديد» و«دمج» و«نمط») تأتي من `SelectionMenus.kt`؛ يحتاج تصميمًا مع `SelectionMenus.kt` و`Icons.kt` (فصل مفتاح الأيقونة عن الاسم المعروض)
- أسماء جديدة: `lockup_*` و`mix_*` و`scene3d_*` و`corner_*`؛ المُعاد استعماله: `common_ok` و`common_cancel` و`common_close`
- الخطوة التالية: `EffectsDialog.kt` و`StrokeArt.kt` و`AddButton.kt` و`Brushes.kt`؛ ثم `Bars.kt` و`ToolRail.kt` و`LayersPanel.kt` (دفعة لكل ملف)

## PATCH 0.229 («نقل نصوص Symbols وBottomDock وتسميات النقش والنهايات والزوايا إلى strings.xml»؛ فوق 0.228 الأخضر)
- versionName "0.229.$build". لم يُجرَّب البناء
- U7: `Symbols.kt` (5 نصوص) و`BottomDock.kt` (4 نصوص): صارت `stringResource`؛ لا تغيير في السلوك. مفاتيح `iconOf("تراجع")` و`iconOf("إعادة")` بقيت نصًا لأنها مفاتيح أيقونات في `Icons.kt`
- تصميم الـ enums: `PatternKind` و`CapKind` و`JoinKind` صار فيها `labelRes: Int` (معرّف نص) بدل `label: String`؛ و`AppearanceDialog.kt` يقرأها بـ `stringResource(it.labelRes)` داخل Composable (3 مواضع)؛ لا أحد غيره يستعمل `label` لهذه الثلاثة
- أسماء جديدة (17): `symbols_*` و`dock_*` و`pattern_*` و`cap_*` و`join_*`؛ المُعاد استعماله: `topbar_undo` و`topbar_redo` و`common_delete` و`common_close`
- لم يُنفَّذ: `Edge` في `Arrange.kt` (يُستعمل `label` في `SelectionMenus.kt` مع `plainName` في `PopMenu.kt` مفتاحًا، فيحتاج تصميمًا)؛ والاسم الافتراضي «رمز N» في `Symbols.kt` (قراءة JSON بلا context)؛ وبقية الملفات (نحو 1750 نصًا)
- الخطوة التالية: متابعة U7 (`GridKind` و`BOARD_CORNER_NAMES` في `Board.kt` و`Edge`؛ ثم نصوص `Editor.kt` بتصميم يقرأ النص خارج Composable)

## PATCH 0.228 («نقل نصوص ثمانية ملفات صغيرة إلى strings.xml»؛ فوق 0.227 الأخضر)
- versionName "0.228.$build". لم يُجرَّب البناء
- U7: `RotateView.kt` و`CommandSearch.kt` و`Gamut.kt` و`Preview.kt` و`SideSliders.kt` و`GradientStops.kt` و`ColorPicker.kt` و`NewShapeLook.kt`: كل النصوص العربية الثابتة صارت `stringResource` (29 نصًا، 23 اسمًا جديدًا)؛ لا تغيير في السلوك؛ كلها داخل Composable فلا حاجة لـ `context.getString`
- بادئات الأسماء: `rotate_*` و`command_search_*` و`gamut_*` و`preview_*` و`slider_*` و`gradient_*` و`picker_*` و`newlook_*`؛ المُعاد استعماله: `common_close` و`common_delete`
- `PickerKinds` في `ColorPicker.kt` صارت قائمة معرّفات نصوص ويُقرأ الاسم بـ `stringResource` عند الرسم
- `newlook_border_width` يُستعمل مرتين في `NewShapeLook.kt`؛ `preview_image_desc` بمتغير `%1$s`؛ نصان فيهما `%` بلا متغير (`gradient_mid_title` و`gradient_position`) بـ `formatted="false"`
- لم يُنفَّذ: بقية الملفات (نحو 1780 نصًا)؛ الأكبر `Editor.kt` و`MainActivity.kt` و`Icons.kt`
- الخطوة التالية: متابعة U7 (ملفات صغيرة أخرى؛ ولا بد لنصوص `Editor.kt` من تصميم لقراءة النص خارج Composable)

## PATCH 0.227 («نقل نصوص مؤثرات المسار Distort.kt إلى strings.xml»؛ فوق 0.226 الأخضر)
- versionName "0.227.$build". لم يُجرَّب البناء
- U7: `Distort.kt`: نصوص المؤثرات السبعة (التنعيم، التقعير والانتفاخ، التعرّج، الخشونة، الالتواء، المغلف، المنظور) صارت في `strings.xml` (31 اسمًا)؛ لا تغيير في السلوك
- `EffectSpec` صارت `titleRes` و`nameRes` و`labelRes` (معرّفات نصوص) بدل `title` و`name` و`labels`؛ `EffectDialog` في `Dialogs.kt` يقرأها بـ `stringResource`؛ و`runEffect` يعدّ الحقول من `labelRes.size`
- `Editor.applyEffect(key, v, failed)`: صار يأخذ رسالة الفشل جاهزة من `EffectDialog` (`effect_failed` بمتغير `%1$s` واسم المؤثر) لأن `Editor` بلا `context`
- المكرر أُعيد استعماله: `effect_size` و`effect_corners` (تعرّج وخشونة)؛ بادئة الأسماء `effect_*`؛ النصوص التي فيها `%` بلا متغير بـ `formatted="false"`
- لم يُنفَّذ: بقية الملفات (نحو 1810 نصًا)؛ الأكبر `Editor.kt` و`MainActivity.kt` و`Icons.kt` وفيها نصوص خارج Composable
- الخطوة التالية: متابعة U7 (ملفات صغيرة أخرى؛ ولا بد لنصوص `Editor.kt` من تصميم لقراءة النص خارج Composable)

## PATCH 0.226 («نقل نصوص الشريط العلوي والتشويه والشبكة والرسم البياني إلى strings.xml»؛ فوق 0.225 الأخضر)
- versionName "0.226.$build". لم يُجرَّب البناء
- U7: `TopBar.kt` و`Warp.kt` و`MeshCharts.kt`: كل النصوص العربية الثابتة صارت `stringResource`؛ لا تغيير في السلوك (52 نصًا)
- بادئات الأسماء: `topbar_*` و`warp_*` و`mesh_*` و`chart_*`؛ العام الجديد: `common_cut` و`common_copy` و`common_paste` و`common_paste_in_place` (تتكرر في قائمتين في `TopBar.kt`)
- `WARP_STYLES` صارت أزواج (معرّف نص، رقم النمط) ويُقرأ الاسم بـ `stringResource` عند الرسم
- `TextFieldsDialog`: `okLabel` الافتراضي صار `common_ok`
- نص بمتغير: `topbar_project_name` (`%1$s`)؛ ونصان فيهما `%` بلا متغير (`warp_strength` و`chart_gap`) بـ `formatted="false"`
- أُضيف `common_convert_to_shapes` («تحويل إلى أشكال») ولم يُستعمل بعد: يتكرر في `Brushes.kt` و`EffectsDialog.kt` وسيُستعمل عند نقلهما
- لم يُنفَّذ: `Distort.kt` (32 نصًا؛ ليس Composable فيحتاج قراءة تصميمه) وبقية الملفات (نحو 1840 نصًا)
- الخطوة التالية: متابعة U7 بعد قراءة تصميم `Distort.kt`

## PATCH 0.225 («نقل نصوص شاشة المشاريع ونافذة المظهر إلى strings.xml»؛ فوق 0.224 الأخضر)
- versionName "0.225.$build". لم يُجرَّب البناء
- U7: `Projects.kt` و`AppearanceDialog.kt`: كل النصوص العربية الثابتة صارت `stringResource` أو `context.getString`؛ لا تغيير في السلوك
- بادئات الأسماء: `projects_*` و`appearance_*`؛ الجديد العام `common_delete` و`common_close`؛ المكرر أُعيد استعماله: `common_ok` و`common_cancel` و`color_mode_linear` و`color_mode_radial` و`color_hex_first` و`color_hex_second` و`transform_width` و`transform_height`
- خارج Composable يُقرأ بـ `ctx.getString`: Toast («اللوحة فارغة»، «تعذّرت المشاركة»)، عنوان «مشاركة»، الأسماء الافتراضية (كتالوج، مشروعي، بلا اسم، مشروع، «مشروع N» ، لوحة 1، «(نسخة)»)
- `BOARD_SIZES` صارت `Triple` من معرّف نص وعرض وارتفاع، ويُقرأ الاسم بـ `stringResource` عند الرسم
- نصوص بمتغيرات: `projects_catalog_n` و`projects_fresh_name` و`appearance_fill_n` و`appearance_border_n` (`%1$d`)، و`projects_copy_name` و`projects_version` و`projects_catalog_delete_msg` و`projects_delete_msg` (`%1$s`)؛ ونصان فيهما `%` بلا متغير (`formatted="false"`)
- لم يُنفَّذ: بقية الملفات (نحو 1890 نصًا في 60 ملفًا؛ الأكبر `Editor.kt` و`MainActivity.kt` و`Icons.kt` خارج Composable في أغلبها)؛ تسميات `PatternKind` و`JoinKind` و`CapKind` (حقل `label` في ملفاتها) باقية
- الخطوة التالية: متابعة U7 (ملفات صغيرة مثل `Distort.kt` و`Warp.kt` و`MeshCharts.kt` و`TopBar.kt`)

## PATCH 0.224 («نقل نصوص حوارات التصدير والنص والقيم واللون إلى strings.xml»؛ فوق 0.223 الأخضر)
- versionName "0.224.$build". البناء أخضر (أكّده المستخدم)
- U7: `ExportDialog.kt` و`TextDialog.kt` و`TransformDialog.kt` و`ColorDialog.kt`: كل النصوص العربية الثابتة صارت `stringResource`؛ لا تغيير في السلوك
- بادئات الأسماء: `export_*`، `text_*`، `transform_*`، `color_*`؛ و«موافق» و«إلغاء» و«أدخل أرقامًا صحيحة» من `common_*`
- `TextDialog`: رسائل الخطوط تُقرأ بـ `app.getString` لأنها تُكتب داخل callback (خارج Composable)؛ و`أُضيف %1$d خط` بمتغير
- `ColorDialog`: صارت أسماء الأوضاع `val modes` داخل الدالة (كانت `Modes` ثابتًا خاصًا في الملف)
- لم يُنفَّذ: بقية الملفات (نحو 1990 نصًا في 62 ملفًا؛ الأكبر `Editor.kt` و`MainActivity.kt` و`Icons.kt` خارج Composable في أغلبها)
- الخطوة التالية: متابعة U7 (`Projects.kt` و`AppearanceDialog.kt` وملفات صغيرة أخرى)

## PATCH 0.223 («نقل نصوص Dialogs.kt إلى strings.xml»؛ فوق 0.222 الأخضر)
- versionName "0.223.$build". البناء أخضر (أكّده المستخدم)
- U7 (ثاني ملف بعد `BuilderBar.kt`): كل النصوص العربية الثابتة في `Dialogs.kt` (35 نصًا) صارت `stringResource(R.string...)`؛ لا تغيير في السلوك
- `strings.xml`: أسماء عامة `common_ok` و`common_cancel` و`common_auto` و`common_bad_numbers`، وبادئة الميزة لغيرها (`grid_repeat_*`، `dot_grid_*`، `board_corner_*`، `pdf_page_*`، `rename_group_title`)
- نصان فيهما متغير الصفحة (`pdf_page_label`، `pdf_page_error`) بصيغة `%1$d`؛ ونصان فيهما `%` بلا متغير (`formatted="false"`)
- لم يُنفَّذ: بقية الملفات (فيها نصوص عربية ثابتة كثيرة، مثل `Projects.kt` و`TextDialog.kt` و`TransformDialog.kt` و`ColorDialog.kt`)
- الخطوة التالية: متابعة U7 على ملف أو ملفين لكل دفعة

## PATCH 0.222 («معاينة سريعة وتصدير PNG/SVG»؛ فوق 0.221 الأخضر)
- versionName "0.222.$build". البناء أخضر (أكّده المستخدم)
- الدفعة 7 من 7 لـ3D حقيقي: انتهى المسار
- `Scene3D.kt`: أثناء السحب (والإصبع على الشاشة + 250 ملّي ثانية) يُرسم المشهد بلا انعكاس ولا تدرجات ولا خطوط حدود، ثم يعود كاملًا؛ الرسم كله في `paintScene` (يُستعمل للشاشة والتصدير)
- «حفظ PNG»: يرسم المشهد الحالي على `ImageBitmap` بعرض «دقة PNG» (512 – 4096، الافتراضي 2048) وارتفاع = العرض ÷ 1.3 بخلفية gray900، ويحفظه في Download/Marlin باسم `Marlin-3D.png` على خيط جانبي
- «حفظ SVG (تقريبي)»: المجسّم فقط (1000×770) بمضلعات مسقطة، لون واحد لكل مضلع، بلا تدرج ولا أرضية ولا ظل؛ الاسم `Marlin-3D.svg`
- `Export.kt`: صارت `saveFile` عامة (كانت private)، ولا تغيير في سلوكها
- حدود: PNG بعرض 4096 يحتاج نحو 50 ميغابايت ذاكرة وقد يفشل على جهاز ضعيف (تظهر «تعذّر الحفظ»)؛ النتيجة تظهر رسالةً في المحرر لا داخل الحوار؛ لم يُجرَّب على الجهاز
- المؤجل بعد 3D: نقل النصوص إلى strings.xml (انظر HANDOFF)

## PATCH 0.221 («ظل ساقط وانعكاس على أرضية»؛ فوق 0.220 الأخضر)
- versionName "0.221.$build". البناء أخضر (أكّده المستخدم)
- الدفعة 6 من 7 لـ3D حقيقي
- `Scene3D.kt`: حقلا «الأرضية» (0 بلا، 1 ظل، 2 ظل وانعكاس) و«شدة الانعكاس» (0 – 1، الافتراضي 0.35)
- الرسم صار دوال مستقلة: `sceneRings` (إسقاط النقاط: كما هي، أو مقلوبة في الأرضية، أو ظلًّا)، `sceneWalls` (الجدران المواجهة وإضاءتها)، `paintSceneSolid`، `paintSceneShadow` و`paintSceneFloor`
- الأرضية مستوى أفقي عند أخفض نقطة (y الأكبر) بلون gray800؛ الظل وجهان وكل الجدران مسقطة بضوء ثابت في فضاء الموديل (0.5، 0.8، -0.6) بلون معتّم؛ الانعكاس نسخة مقلوبة تُمزج ألوانها نحو لون الأرضية بنسبة (1 - الشدة)
- الترتيب: الأرضية ثم الانعكاس ثم الظل ثم المجسّم
- لم يُنفَّذ: معاينة سريعة وتصدير (0.222)
- حدود: الانعكاس يضاعف كلفة الرسم؛ الظل لا يدور مع الكاميرا؛ لم يُجرَّب على الجهاز
- الخطوة التالية: 0.222 معاينة سريعة أثناء التدوير وجودة عالية عند الإفلات + تصدير PNG عالي الدقة

## PATCH 0.220 («الالتفاف على أسطوانة وكرة»؛ فوق 0.219 الأخضر)
- versionName "0.220.$build". البناء أخضر (أكّده المستخدم)
- الدفعة 5 من 7 لـ3D حقيقي
- `Scene3D.kt`: حقلا «الشكل» (0 مسطح، 1 أسطوانة، 2 كرة) و«زاوية الالتفاف» (10 – 180 درجة)؛ الحوار صار قابلًا للتمرير
- `sceneWarp`: x إلى زاوية، وy إلى ارتفاع (أسطوانة) أو خط عرض (كرة)، وz إلى البعد عن المحور/المركز؛ نصف القطر = 1 ÷ الزاوية بالراديان فيبقى طول القوس؛ الوجه الأمامي في الخارج
- النموذج يحمل الإحداثيات المسطحة (`fx/fy/fz`) إلى جانب الملتفة؛ اتجاه «الخارج» للجدار يُقرأ من المسطحة ثم يُستعمل مع العمودي الملتف للإضاءة والإخفاء
- لم يُنفَّذ: نصف قطر مستقل عن الزاوية، التفاف أكثر من 180° (الرسم بوجه قريب وبعيد لا يكفي له)، ظل (0.221)، إضافة للوحة (0.222)
- حدود: عند الزاوية الكبيرة قد تتقاطع الأجزاء المتقعّرة؛ لم يُجرَّب على الجهاز
- الخطوة التالية: 0.221 ظل ساقط وانعكاس على أرضية

## PATCH 0.219 («مواد: لون وتدرج للوجه والجانب»؛ فوق 0.218 الأخضر)
- versionName "0.219.$build". البناء أخضر (أكّده المستخدم)
- الدفعة 4 من 7 لـ3D حقيقي
- `Scene3D.kt`: زرّا «لون الوجه» و«لون الجانب» يفتحان `ColorDialog` (لون واحد أو تدرج خطي/دائري)؛ الوجه الأمامي والخلفي بمادة واحدة، والجدران بمادة ثانية؛ الافتراضي أبيض وبرتقالي
- التدرج يغطي صندوق المجسّم كله على الشاشة، ويُظلَّل بالإضاءة نفسها (`sceneBrush`)؛ جدران التدرج تعيد استعمال فرش بـ12 درجة ظل لتخفيف الكلفة
- ترتيب الرسم: تُخفى الجدران المدارة عن الكاميرا (اتجاه الخارج من `ox/oy`)، فلا تتداخل خلف المجسّم؛ الباقي مرتّب بالعمق كما في 0.217؛ لم تُفرز الأوجه مع الجدران لأن الثقوب تحتاج الوجه كله بقاعدة Even-Odd
- لم يُنفَّذ: التفاف على أسطوانة وكرة (0.220)، ظل (0.221)، إضافة للوحة (0.222)
- حدود: الألوان لا تُحفظ بين فتحات الحوار؛ لم يُجرَّب على الجهاز

## PATCH 0.218 («حواف مشطوفة/مستديرة وإضاءة» في المشهد؛ فوق 0.217 الأخضر)
- versionName "0.218.$build". البناء أخضر (أكّده المستخدم)
- الدفعة 3 من 7 لـ3D حقيقي
- `Scene3D.kt`: حقلا «الحافة» (0 حادة، 1 مشطوفة، 2 مستديرة بأربع شرائح) و«حجم الحافة» (0 – 50)؛ كل نقطة تُزاح للداخل على منصّف زاويتها (`insetDirs` ضمن `flattenForScene`) واتجاه الداخل من التعشيش (ثقب = خارج مضلعه) واتجاه الدوران
- الملف الجانبي (`sceneProfile`) سلسلة حلقات من الوجه الأمامي إلى الخلفي؛ الجدران بين كل حلقتين متتاليتين، والترتيب بالعمق كما في 0.217
- الإضاءة: ضوء ثابت من أعلى اليسار أمام الكاميرا (`sceneShade`)؛ ظل كل جدار من عموده بعد التدوير مقلوبًا نحو الكاميرا، وظل أدنى 0.35؛ الوجهان بالظل نفسه
- حجم الحافة محدود بـ 90% من نصف العمق وبـ 0.15 من أطول ضلع
- لم يُنفَّذ: مواد وألوان (0.219)، إضافة للوحة (0.222)
- حدود: الحافة الكبيرة على شكل رفيع قد تقلب الحلقات الداخلية؛ الرسم يُعاد كل إطار وقد يثقل مع الحافة المستديرة؛ لم يُجرَّب على الجهاز

## PATCH 0.217 («بروز بعمق مع الثقوب» داخل المشهد؛ فوق 0.216 الأخضر #244)
- versionName "0.217.$build". لم يُجرَّب البناء
- الدفعة 2 من 7 لـ3D حقيقي
- `Scene3D.kt`: صار المجسّم مملوءًا: وجه بعيد، ثم جدران جانبية (مضلّع لكل ضلع) مرتبة من الأبعد للأقرب بمتوسط العمق، ثم الوجه القريب؛ الوجهان بقاعدة Even-Odd فتبقى الثقوب مفتوحة
- الوجه القريب يُحدَّد من `cos(yaw)*cos(pitch)`؛ الألوان ثابتة (أبيض، برتقالي للجدران، رمادي للبعيد) وخط فاصل رفيع
- `projectScene` تعيد العمق أيضًا (`out[2]`)
- لم يُنفَّذ: إضافة للوحة (مع التصدير 0.222)، إضاءة (0.218)، مواد (0.219)
- حدود: ترتيب الجدران بالمتوسط قد يخطئ في الأشكال شديدة التقعّر؛ الرسم يُعاد كل إطار (الأداء في 0.222)؛ لم يُجرَّب على الجهاز

## PATCH 0.216 («مشهد 3D (كاميرا)»؛ فوق 0.215 الأخضر)
- versionName "0.216.$build". لم يُجرَّب البناء
- الدفعة 1 من 7 لـ3D حقيقي (يستبدل «بروز 3D الزائف» لاحقًا؛ الزائف باقٍ الآن)
- `Scene3D.kt` (جديد): `Scene3DDialog`؛ المحدد يُبسَّط إلى نقاط (`flattenForScene`) ويُسقَط بمنظور (`projectScene`)؛ سلك فقط: الوجه الأمامي أبيض، الخلفي برتقالي، أضلاع رمادية
- سحب بإصبع = تدوير (أفقي وعمودي)، إصبعان = تقريب؛ حقل «العمق (1 – 200)»
- `Editor.selectionSilhouette` صارت عامة (كانت private)؛ `SelectionMenus.kt`: «مشهد 3D (كاميرا)»؛ `MainActivity.kt`: الحوار `"scene3d"`
- لا يضيف شيئًا للوحة. القادم 0.217: بروز بعمق حقيقي مع الثقوب
- حدود: لم تُجرَّب على الجهاز؛ الرسم بلا إضاءة وبلا ترتيب وجوه

## PATCH 0.215 (إصلاحات الإطار والتعبئة؛ فوق 0.214 الأخضر)
- versionName "0.215.$build". لم يُجرَّب البناء
- الدفعة 3 من 3 لميزة الإطار والتعبئة
- `Editor.paintSelected` («لون»): للشكل ذي الطبقات يلوّن أول تعبئة وأول إطار فقط (لكلٍّ شفافيته) ويبقي السمك والموضع والطبقات الأخرى؛ كان يمسح الإطار أو التعبئة
- `Editor.paintLayer`: يحدّث `color` الأساسي للشكل؛ معامل `width` اختياري لسمك أول إطار؛ `layerWidth()` جديدة
- `NewShapeLook.kt`: `LayerColorDialog` (حوار «لون الإطار» و«لون التعبئة»)؛ في حوار الإطار حقل «سمك الإطار» يُطبَّق فقط إن غُيّر؛ `MainActivity.kt` يستدعيه
- لم يُنفَّذ: «إطار فقط» للقلم/مربعات/بورد؛ تدرج في طبقة الإطار/التعبئة
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.214 («لون الإطار» و«لون التعبئة»؛ فوق 0.213 الأخضر #241)
- versionName "0.214.$build". لم يُجرَّب البناء
- الدفعة 2 من 3 لميزة الإطار والتعبئة (0.215: إصلاحات بعد تجربتك)
- `SelectionMenus.kt`: «لون الإطار» و«لون التعبئة» بعد «لون»؛ `Icons.kt`: أيقونتاهما؛ `MainActivity.kt`: الحوارات `"bordercolor"` و`"fillcolor"` (ColorDialog نفسه)
- `Editor.kt`: `paintLayer(color, border)` يغيّر أول طبقة حد أو تعبئة فقط (يبقى السمك والموضع)؛ إن لم توجد الطبقة تُضاف (حد بـ STROKE_WIDTH وموضع Center)؛ `layerColor` للون الابتدائي
- إصلاح: `paintSelected` («لون») لم يعد يمسح سمك الإطار للشكل الفارغ
- لا يمسّ: «مظهر»، الخط
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.213 («الشكل الجديد: مملوء / إطار فقط»؛ فوق 0.212 الأخضر)
- versionName "0.213.$build". لم يُجرَّب البناء
- الدفعة 1 من 3 لميزة الإطار والتعبئة (0.214: لون الإطار والتعبئة منفصلان؛ 0.215: إصلاحات)
- الخيار في حوار «اللون» عند عدم وجود تحديد: «مملوء / إطار فقط» وسمك الإطار (يُطبَّق فورًا ويُحفظ في UiPrefs)
- `UiPrefs.kt`: `newOutline` و`newBorderWidth` و`keepNewLook`
- `NewShapeLook.kt` (جديد): `NewShapeLookRows`؛ `ColorDialog.kt`: معامل `extra`؛ `MainActivity.kt`: يمرّره في فرع «لا تحديد»
- `Editor.endDraw`: عند «إطار فقط» تُرسم الدائرة/المربع بـ style=Center وطبقة حد بلون الشكل الجديد وسمك `newBorderWidth` بلا تعبئة
- لا يمسّ: الخط، `Shaper.kt`، `customShape`، `closeLoop`
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.212 («إضافة صورة وتحويلها»؛ فوق 0.211 الأخضر)
- versionName "0.212.$build". لم يُجرَّب البناء
- «إضافة صورة وتحويلها» في قائمة الملف: تُختار صورة، ويظهر حوار بمعاينة حية للتتبع (الوضع، العتبة، التسامح، البقع، الحجم)، ثم تُضاف شكلًا عاديًا
- الوضع 0 تلقائي: شكل الصورة (الشفافية) إن وجدت بكسلات شفافة، وإلا الداكن ثم الفاتح؛ 1 شكل الصورة؛ 2 الداكن؛ 3 الفاتح
- `Outline.kt`: `traceForPlacement` و`PlaceImageDialog`؛ `Reference.kt`: `decodePicked` (لا تمسّ الصورة المرجعية)؛ `Editor.kt`: `previewTraced`
- `Bars.kt`: `FileActions.onPlaceImage` والزر؛ `MainActivity.kt`: المنتقي والحوار `"placeimage"`
- الصورة الأصلية لا تبقى في اللوحة، بل الشكل فقط. `Trace.kt` بلا تغيير
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.211 («إنشاء حد» بمعاينة حية؛ فوق 0.210)
- versionName "0.211.$build". لم يُجرَّب البناء (0.210 لم تُؤكَّد خضراء)
- جديد: `Outline.kt` (`CreateOutlineDialog`): سماكة، سدّ فجوات، زوايا مستديرة/حادة، ومعاينة حية للحد
- `Editor.kt`: `createdOutline` و`previewCreatedOutline` و`addCreatedOutline` (الحد شكل مستقل خلف المحدد، خطوة تراجع واحدة)
- `SelectionMenus.kt`: زر «إنشاء حد»؛ `MainActivity.kt`: `"createoutline"`
- لم يُنفَّذ: حد لصورة PNG (PATCH 0.212: تتبع الشفافية ثم الحد)
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.210 (U7 الدفعة 1: نصوص BuilderBar إلى strings.xml؛ فوق 0.209 الأخضر #237)
- versionName "0.210.$build". لم يُجرَّب البناء
- جديد: `app/src/main/res/values/strings.xml` بـ 10 نصوص `builder_...`
- `BuilderBar.kt`: 10 نصوص `Text("...")` صارت `Text(stringResource(R.string.builder_...))`
- بقيت في الكود: عناوين `OptionTitle("...")`، ونصوص بمتغيرات («مخصص: ...»)، وبقية الملفات
- الخطة: ملف واحد في كل دفعة (`Dialogs.kt` ثم `Projects.kt` ...)
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.209 (flattenRing بالقطع حسب الطول؛ فوق 0.208 الأخضر #236)
- versionName "0.209.$build". لم يُجرَّب البناء
- `Pathfinder.kt`: `flattenRing` (تُستعمل في `separate`) تقطع المنحنى بـ `flattenSteps` بدل 16 ثابتة
- `Builder.kt`: `flattenSteps` صارت `internal` للمشاركة
- لم يُمسّ: `Liquify.kt` (`/ 16f` للسوائل)، و`safeOp`، و`isSliver`
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.208 (رسالة عند إزاحة حافة في العمليات؛ فوق 0.207 الأخضر #235)
- versionName "0.208.$build". لم يُجرَّب البناء
- `Geometry.kt`: `nudgeCount` عامة (set خاص) تزيد عند نجاح `safeOp` بعد إزاحة؛ نتيجة `safeOp` وسلوكها بلا تغيير
- `Editor.kt`: `combine` تقارن العدّاد قبل وبعد؛ إن زاد تظهر «أُزيحت حافة بمقدار ضئيل لإتمام العملية» (وفي التقسيم تُضمَّن في رسالته)
- بقية استدعاءات `safeOp` (البنّاء، pathfinder، إلخ) لا تعرض رسالة عمدًا، كي لا تتكرر أثناء المعاينة الحية
- لم يُنفَّذ: «لا إزاحة إلا بعد فشل ثانٍ»؛ `Path.op` حتمي فالمحاولة الثانية بلا إزاحة تفشل مثل الأولى
- حدود: لم تُجرَّب على الجهاز

## PATCH 0.207 (حدّ الشظايا قابل للضبط؛ فوق 0.206 الأخضر #234)
- versionName "0.207.$build". لم يُجرَّب البناء
- `Geometry.kt`: `isSliver` تقرأ `UiPrefs.sliverLimit` بدل 0.4 الثابتة؛ ثوابت `SLIVER_LIMIT_DEFAULT` (0.4) و`_MIN` (0.1) و`_MAX` (2)
- `UiPrefs.kt`: `sliverLimit` تُحمَّل من الجهاز، و`keepSliver(ctx, v)` تحفظها
- `BuilderBar.kt`: قسم «حدّ الشظايا» في «خيارات البنّاء» بحقل منزلق (0.1 إلى 2، خطوة 0.1؛ الكتابة تقبل منزلتين) يحفظ عند ترك الحقل؛ `fmtLimit` خاصة بالملف
- الأثر عام: كل استدعاءات `isSliver` (البنّاء ودمج المسارات والتحرير) تتبع الحدّ
- لم يُمسّ: `safeOp` (مؤجل)
- حدود: لم تُجرَّب على الجهاز؛ لا زر لإعادة 0.4

## PATCH 0.206 (البنّاء: قطع المنحنى حسب الطول؛ فوق 0.205 الأخضر #233)
- versionName "0.206.$build". لم يُجرَّب البناء
- `Builder.kt`: `flatten` تقطع كل منحنى بعدد = (طول المضلع المحيط ÷ 4) بين 8 و64 بدل 16 ثابتة؛ `flattenSteps` جديدة
- لم يُمسّ: `flattenRing` في `Pathfinder.kt` (16 ثابتة)، و`safeOp`، و`isSliver`
- مؤجل: `safeOp` (لا إزاحة إلا بعد فشل ثانٍ + رسالة)، وحدّ `isSliver` في «خيارات البنّاء» و`UiPrefs`

## PATCH 0.205 (اختيار صفحة PDF؛ فوق 0.204 الأخضر #232)
- versionName "0.205.$build". لم يُجرَّب البناء
- `PdfImport.kt`: `pdfPageCount` جديدة، و`pdfPageContours(ctx, uri, page)` تأخذ رقم الصفحة من 0 (الافتراضي 0)
- `MainActivity`: ملف بصفحة واحدة يُتتبع مباشرة؛ بعدة صفحات تظهر `PdfPageDialog` (حقل منزلق 1 إلى العدد) ثم يبدأ التتبع، وتظهر ملاحظة «الصفحة N» بعد النجاح
- حدود: صفحة واحدة في كل مرة؛ النافذة لا تنجو من تدوير الشاشة؛ ملف بصفحات كثيرة يُختار رقمه بالكتابة أدق؛ لم تُجرَّب على الجهاز

## PATCH 0.204 (بورد: حجم قطع الزوايا ولون النقاط وحجمها؛ فوق 0.203 الأخضر #231؛ أخضر #232)
- versionName "0.204.$build". لم يُجرَّب البناء
- `Board.kt`: `roundBoardCorners` يأخذ `cut` (10% إلى 50% من الضلع الأقصر، والافتراضي 40%). `Editor.boardCut` و`changeBoardCorner`
- زر «الزوايا» في بورد يفتح `BoardCornerDialog`: ثلاثة أنماط وحقل منزلق لحجم القطع. النمط والحجم يُحفظان في `UiPrefs` ويرجعان عند الفتح
- لون النقاط: صف ألوان (تلقائي + ألوان البنّاء والمحفوظة) في نافذة «شبكة النقاط»؛ `Editor.gridColor` ويُحفظ
- حجم النقاط: `drawGrid` يحدّ النقطة بـ 20% من المسافة بين النقاط (وأدناها خط رفيع) فلا تغطي اللوحة عند التصغير
- حدود: التغيير يسري على الأشكال الجديدة فقط؛ تقليل حجم النقاط يظهر أيضًا بالتكبير الافتراضي لشبكة كثيفة (مسافة 20)؛ لم تُجرَّب على الجهاز

## PATCH 0.203 (حقول الأرقام المنزلقة؛ فوق 0.202 الأخضر #230)
- versionName "0.203.$build". لم يُجرَّب البناء
- `CornerPanel`: نصف قطر الزاوية صار `SoftNumberField` بمدى `0..maxRadius`، والشكل يتغير أثناء السحب. `Editor.setCornerRadiusLive` و`endCornerLive`: سحب أو كتابة واحدة = خطوة تراجع واحدة
- `ExportDialog`: «حجم حر» صار `SoftNumberField` (16–4096)، وتظهر رسالة حمراء إن كان خارج المدى
- `SoftNumberField`: معامل جديد `onFinished` (نهاية سحب أو نقر أو كتابة)؛ الاستعمالات القديمة بلا تغيير
- لم يُحوَّل عمدًا: `TransformDialog` (موضع وحجم بلا حد طبيعي)؛ بقية حقول الأرقام لم تُفحص كلها
- حدود: الكتابة داخل الحقل تطبّق كل رقم مباشرة؛ السحب في «حجم حر» خشن (~13 بكسل للخطوة)، والكتابة أدق؛ لم تُجرَّب على الجهاز

## PATCH 0.202 (دمج الحروف وبروز زائف وستنسل؛ فوق 0.201 الأخضر #229)
- versionName "0.202.$build". لم يُجرَّب البناء
- `Editor`: `weldSelected` و`addExtrude` و`cutStencil`؛ النوافذ في `Warp.kt`؛ البنود في «⋯» ← «تأثير» والبحث
- حدود: البروز لون واحد بلا إضاءة؛ سدّ الفجوات يدوّر الزوايا الداخلية قليلًا؛ الدمج يأخذ تعبئة الشكل السفلي؛ لم تُجرَّب على الجهاز
- 3D الحقيقي: مؤجل لاحقًا بطلبك (كان محذوفًا)

## PATCH 0.201 (تشويه جماعي وحد خارجي وظل مقطوع؛ فوق 0.200 الأخضر #228)
- versionName "0.201.$build". لم يُجرَّب البناء
- `Warp.kt` جديد (ثلاث نوافذ)، `Editor`: `warpSelected` و`addOutlineBehind` و`addCutShadow`؛ `Distort.kt`: نمط 5 (موجة)
- البنود في «⋯» ← «تأثير» والبحث
- حدود: الحد والظل لا يتبعان النص إن تغير بعدهما؛ لونهما الأولي ثابت (برتقالي ورمادي)؛ لم تُجرَّب على الجهاز
- التالية: دمج الحروف، extrude زائف، قص ستنسل

## PATCH 0.200 (تباعد العربي داخل الكلمة بالكشيدة؛ فوق 0.199 الأخضر #227)
- versionName "0.200.$build". لم يُجرَّب البناء
- `TextShapes.kt`: «تباعد الحروف» الموجب يمد الوصلة بين الحرفين المتصلين بكشيدة من الخط نفسه بطول التباعد، مدموجة في الحرف؛ دون «كل حرف شكل مستقل» تبقى الكلمة شكلًا واحدًا
- حدود: خط بلا كشيدة لا يتباعد داخل الكلمة؛ السالب لا يقرّب المتصل؛ خطوط النستعليق ووصلات فوق السطر قد تنكسر؛ على منحنى حاد قد تظهر فجوة؛ لا يعمل داخل مساحة؛ لم تُجرَّب على الجهاز
- التالية: 0.201 تشويه النص (قوس، موجة، علم، انتفاخ) + حد خارجي وظل مقطوع

## PATCH 0.199 (تباعد الحروف ونص على مسار؛ فوق 0.198 الأخضر #226)
- versionName "0.199.$build". لم يُجرَّب البناء
- `TextShapes.kt`: «تباعد الحروف» بين السلاسل غير المتصلة فقط (العربي المتصل لا يتقطع)؛ على المسار «إزاحة %» و«ارتفاع»
- `TextDialog.kt`: `TextPlace` وثلاثة حقول `SoftNumberField`؛ `Editor.addText` يمررها
- حدود: القيم قبل الإضافة فقط؛ التباعد لا يعمل داخل مساحة؛ دون «كل حرف شكل مستقل» يكون بين الكلمات؛ على مسار مفتوح قد يلتف الزائد إلى الطرف الآخر؛ Kerning يدوي بنقل الحرف؛ لم تُجرَّب على الجهاز
- التالية: 0.200 تشويه النص (قوس، موجة، علم، انتفاخ) + حد خارجي وظل مقطوع

## PATCH 0.198 (تحويل إلى مسارات؛ فوق 0.197 الأخضر #225)
- versionName "0.198.$build". لم يُجرَّب البناء
- `Pathify.kt` جديد و`Editor.pathifySelected`؛ البند في «⋯» ← «مسار» والبحث. يحوّل الأنواع الحيّة والزوايا والحدود والمظهر المتعدد والنقش إلى أشكال معبأة (الأجزاء المتعددة في مجموعة)، ويفك الرموز وLive Paint، ويطبّق قناع قص الطبقة إن حُدد كل ما يقصه
- يبقى: الظل والتوهج (على الجزء السفلي)، قناع الشفافية، المزج، الاسم، الطبقة. النص أشكال أصلًا
- حدود: نقش يزيد على 4000 خلية لا يُحوَّل؛ المزج على أشكال متعددة قد يختلف قليلًا؛ قناع قص طبقة فيها شكل مقفل أو مخفي لا يُطبَّق؛ لم تُجرَّب على الجهاز
- التالية: 0.199 نص على مسار (إزاحة، قلب) وحروف مفردة

## PATCH 0.197 (ملخص النقل داخل المستودع؛ فوق 0.196 الأخضر #224)
- versionName "0.197.$build". لم يُجرَّب البناء. docs فقط
- `docs/HANDOFF.md` جديد: الأوامر والمحددات وطريقة العمل وقواعد المستخدم والقرارات الثابتة؛ يُحدَّث مع كل PATCH. محادثة جديدة: «افحص مستودع Marlin» فيُقرأ هو وأعلى STATUS
- التالية: «حدود» قيد التوضيح؛ فرش (مكتبة و`.abr`) مؤجلة بطلبك

## PATCH 0.196 (منتقي الألوان سلس بلا اهتزاز؛ فوق 0.195 الأخضر #223)
- versionName "0.196.$build". لم يُجرَّب البناء
- `ColorPicker.kt`: السبب أن `LaunchedEffect(hex)` كان يعدّ صدى hex قديمًا (أرسله المنتقي نفسه) لونًا خارجيًا فيعيد h/s/v إلى القديم، فيهتز المؤشران في الدائرة والمربع والمثلث. الآن `PickerSync.recent` يحفظ آخر 16 hex أرسلها المنتقي ويتجاهل أصداءها؛ المزامنة تبقى للون يأتي من خارجه فقط
- حدود: hex خارجي يساوي واحدًا من آخر 16 مرسلة يُتجاهل؛ لم تُجرَّب على الجهاز
- التالية: «حدود» قيد التوضيح؛ فرش (مكتبة و`.abr`) مؤجلة بطلبك

## PATCH 0.195 (عمليات المسارات لا تفشل بسهولة؛ فوق 0.194 الأخضر #222)
- versionName "0.195.$build". لم يُجرَّب البناء
- `Geometry.kt`: `safeOp(a, b, type)`؛ إن فشل `Path.op` يعيد المحاولة حتى 3 مرات بعد إزاحة `b` إزاحة ضئيلة (0.01 و0.03 و0.1 وحدة تقريبًا). `op` في `Geometry.kt` و`pfOp` في `Pathfinder.kt` و`pathOp` في `Builder.kt` صارت تستدعيه بدل نسخها الثلاث
- يشمل: دمج وطرح وتقاطع وتقسيم وTrim وMerge وبنّاء وLive Paint وسدّ الفجوات. الحالات الناجحة بلا تغيير (المحاولة الأولى كما كانت)
- حدود: الحافة تنزاح جزءًا ضئيلًا في حالة الفشل فقط؛ إن فشلت المحاولات كلها تبقى رسالة «حرّك أحد الأشكال»؛ لم تُجرَّب على الجهاز
- التالية: «حدود» قيد التوضيح؛ فرش (مكتبة و`.abr`) مؤجلة بطلبك

## PATCH 0.194 (أنماط زوايا «بورد»؛ فوق 0.193 الأخضر #221)
- versionName "0.194.$build". لم يُجرَّب البناء
- `Board.kt`: `BOARD_CORNER_NAMES` (مربعة، ربع دائرة، نصف دائرة) و`roundBoardCorners`: كل زاوية بين ضلعين مستقيمين تُقطع عند 40% من أقصر ضلعين مجاورين، ويوصل القطع بقوس: ربع = وصلة مماسة (bulge = tan(الانعطاف/4))، نصف = نصف دائرة على الوتر. الزاوية المجاورة لقوس تبقى حادة، وطرفا المسار المفتوح لا يُدوَّران
- `Editor.kt`: `boardCorner` و`cycleBoardCorner` (لا يُحفظ بين الجلسات)؛ `finishBoard` يطبّق النمط (تراجع واحد)؛ `CanvasArea.kt`: المعاينة المفتوحة تعرضه؛ `ContextBar.kt`: زر «الزوايا: النمط» في شريط «بورد» يدور بين الثلاثة
- حدود: حجم القطع ثابت 40% (لا حقل رقم)؛ المعاينة لا تُدوّر زاوية الإغلاق؛ لم تُجرَّب على الجهاز
- التالية: تنظيف booleans (أسألك بخيارين)، «حدود» قيد التوضيح

## PATCH 0.193 (استيراد PDF إلى أشكال بالتتبع؛ فوق 0.192 الأخضر #220)
- versionName "0.193.$build". لم يُجرَّب البناء
- `PdfImport.kt` جديد: `pdfPageContours` يرسم الصفحة الأولى بـ `PdfRenderer` (1200 بكسل) ثم `traceBitmap` (العتبة 128، تسامح 1.5، بقع 12، ناعم) إلى مسار واحد (Even-Odd) يلائم اللوحة ويتوسطها
- `MainActivity.kt`: `pdfShapesLauncher`؛ `Bars.kt`: بند «PDF إلى أشكال (تتبع)» في «ملف»؛ النتيجة عبر `Editor.addTraced` (خطوة تراجع واحدة)
- حدود: الصفحة الأولى فقط؛ تتبع لا قراءة للمسارات الأصلية فتضيع الدقة والألوان (حبر داكن واحد على أبيض)؛ 30 ميجابايت؛ لم تُجرَّب على ملف حقيقي
- التالية: حدود (قيد التوضيح)، مكتبة فرش و`.abr` مؤجلة بطلبك

## PATCH 0.192 (استيراد فرش بروكريت وPNG؛ فوق 0.191 الأخضر)
- versionName "0.192.$build". لم يُجرَّب البناء
- `BrushImport.kt` جديد: `brushPatternFromFile`؛ يقرأ `.brush` و`.brushset` (zip: يأخذ `Shape.png` لأول فرشاة) وPNG/JPG عادي، ويتتبعه إلى مسار متجه (ثقوب Even-Odd؛ يقرر عكس الألوان تلقائيًا)
- `Editor.kt`: `importBrushPath` و`placeBrushPattern` (اقتُطع من `importBrushSvg` دون تغيير سلوكه)؛ `MainActivity.kt`: منتقي «فرشاة من ملف» يميّز SVG من الملفات الثنائية؛ `Bars.kt`: اسم البند
- الاستعمال: حدّد المسار، ثم «ملف ← فرشاة من ملف»، فيظهر النمط أمام المسار ويُفتح حوار «فرشاة على مسار» (نثر/مُنحنٍ)
- حدود: الفرشاة تصير نمطًا متجهًا (الحبيبات Grain وضغط القلم وميله لا تُقرأ)؛ فرشاة واحدة لكل استيراد؛ `.abr` لاحقًا؛ لا مكتبة محفوظة بعد؛ التباعد والحجم من plist لا يُقرآن؛ لم تُجرَّب على ملف حقيقي
- 0.193 التالية: مكتبة فرش، `.abr`، استيراد وتصدير، حدود

## PATCH 0.191 (أشكال بارامترية؛ فوق 0.190 الأخضر)
- versionName "0.191.$build". لم يُجرَّب البناء
- `ParamShapes.kt` جديد (رياضيات فقط): `gearPath` و`crescentPath` و`squirclePath` و`flowerPath` و`arrowPath` و`plusPath`
- `Editor.kt`: `addGear` و`addCrescent` و`addSquircle` و`addFlower` و`addArrow` و`addPlus`؛ كلها عبر `addGenerated` فالناتج شكل عادي بخطوة تراجع واحدة
- ترس: أسنان، عمق، فتحة وسطى اختيارية (ثقب حقيقي يعمل مع Even-Odd وNon-Zero). هلال: دائرة مطروحة منها دائرة (حجم وإزاحة). سكويركل: أس 1 إلى 20 (2 قطع ناقص، 4 سكويركل). وردة: بتلات وعمق. سهم: طول وعرض رأس وسمك ساق ونسبة الرأس (يشير لليمين). صليب: حجم وسمك ذراع
- المكان: قائمة «+» و«أشكال ← متقدمة» في `ToolRail.kt` (`AddButton.kt`)، وأيقونات في `Icons.kt`؛ نوافذ `"gear"` و`"crescent"` و`"squircle"` و`"flower"` و`"arrow"` و`"plus"` في `MainActivity.kt`
- حدود: لا معاينة حية؛ الترس والسهم والصليب مضلعات (حواف حادة، تُدوَّر بأداة الزوايا)؛ السكويركل والوردة 240 و360 نقطة خطية لا بيزيه
- 0.192 التالية: عرض متغير، فرش (قد أحتاج صورًا)، استيراد وتصدير، حدود

## PATCH 0.190 (هندسة الشعار 2: جسر وقص وتمديد وشرطات؛ فوق 0.189 الأخضر #213)
- versionName "0.190.$build". لم يُجرَّب البناء
- `Bridge.kt` جديد (رياضيات فقط): `segCross` و`bridgeCurve` و`trimPieces` و`extendTo` و`rayHit` و`dashRuns`
- `Editor.kt`: `smoothBridge` و`trimAtCrossings` و`extendPath` و`dashSplit` و`swapShapes` (يستبدل الشكل بقطعه في مكانه بخطوة تراجع واحدة)
- «جسر ناعم»: خطان؛ منحنى بيزيه مماس للخطين عند أقرب طرفين، معامل الشدّ (% من المسافة). الناتج شكل عادي والخطان باقيان
- «قص عند التقاطعات»: خطان أو أكثر؛ يقطع كل خط عند تقاطعاته، ويحذف القطع الطرفية الأقصر من القيمة (الافتراضي 20)؛ القطع الوسطى تبقى. الناتج خطوط عادية
- «تمديد المسار»: الوضع 1 بطول (السالب يقصّر)، 2 إلى أقرب خط أو دائرة غير محددة (المخفي لا يُحسب)، 3 التقاء خطين محددين عند نقطة تقاطعهما؛ الطرف: 1 أو 2 أو 0
- «تقسيم لشرطات»: خط أو دائرة؛ شرطات حقيقية منفصلة (طول، فراغ، بداية النمط). الخط يعطي خطوطًا، والدائرة أقواسًا بسمك حدها. حد 400 شرطة للشكل و800 للكل
- `SelectionMenus.kt`: أربعة بنود في «هندسة»؛ `MainActivity.kt`: نوافذ `"bridge"` و`"trimCross"` و`"extend"` و`"dashSplit"`
- حدود: لا معاينة حية؛ القص والجسر بين الخطوط المستقيمة فقط؛ التمديد إلى الأقرب يرى الخطوط والدوائر فقط؛ طول الشرطة على الخط يُقاس بين المركزين فتبدو أطول بسمك الخط
- 0.191 التالية: أشكال بارامترية، عرض متغير، فرش، استيراد وتصدير، حدود (قد أحتاج صورًا للفرش)

## PATCH 0.189 (هندسة الشعار 1: مماسات ودوائر؛ فوق 0.188 الأخضر)
- versionName "0.189.$build". لم يُجرَّب البناء
- `Tangents.kt` جديد (رياضيات فقط): `Disc`، `commonTangents` (خارجية وداخلية)، `incircle`، `circumcircle`، `tangentCentres` (دائرتان، أو دائرة وخط؛ من الخارج أو تحيط بهما)
- `Editor.kt`: `commonTangentLines` و`triangleCircle` و`tangentCircle` و`canTangentCircle`؛ الناتج أشكال عادية (خطوط أو دوائر) وخطوة تراجع واحدة. دوائر الإنشاء بحد وسط (`PaintStyle.Center`) و«تعبئة» تملؤها
- `SelectionMenus.kt`: قسم «هندسة» جديد (يظهر في «أدوات» وفي «⋯»): مماسات مشتركة (دائرتان)، دائرة محاطة ودائرة محيطة (شكل بثلاثة رؤوس)، دائرة مماس (دائرتان، أو دائرة وخط)
- `MainActivity.kt`: نافذتا `"tangents"` (النوع: 1 خارجية، 2 داخلية، 0 الكل) و`"tangentCircle"` (نصف القطر، الوضع: 1 من الخارج أو 0 تحيط بهما، رقم الحل)
- حدود: لا معاينة حية؛ «دائرة مماس» مع خط تستعمل المستقيم اللانهائي للخط؛ الرؤوس الثلاثة تُقرأ من `cornerList` (شكل Custom فقط)
- 0.190 التالية: Smooth Bridge، Trim at Crossings، Extend Path، تقسيم لشرطات

## PATCH 0.188 (منهجية الواجهة م6: إزالة تكرار الواجهة؛ فوق 0.187، آخر بناء ناجح #211)
- versionName "0.188.$build". لم يُجرَّب البناء. لا ميزة حُذفت: لكل أمر مكان واحد
- `TopBar.kt`: «…» صار اسم المشروع وقص ونسخ ولصق ولصق في المكان وإظهار المقاسات ومساعدة. حُذف منه تكرار وحذف وإلغاء التحديد وللأمام وللخلف (في اختصارات التحديد وشريط السياق و«أدوات») وملاءمة (في «أدوات ← عرض»)
- `SelectionMenus.kt`: «حذف» بند في «تحديد» ليبقى في «أدوات» بعد خروجه من «…»
- `Bars.kt` (`viewEntries`): حُذف «مقابض الزوايا» (يبقى في «تحويل» بـ`SelectionMenus.kt` وهو يعرف نوع الشكل)
- «تراجع» و«إعادة»: في الشريط السفلي فقط (`BottomDock.kt`)؛ ليسا في الشريط العلوي أصلًا، وتسجيلهما في بحث الأوامر بـ`TopBar.kt` باقٍ
- تُرك عمدًا: اختصارات التحديد و«⋯» فيها مع `SelectionMenus.kt` (صف سريع مقابل قائمة كاملة)، وزر «+» مع `ToolRail.kt` (الحوارات نفسها)، و«أدوات ← عرض» مع قائمة «عرض» في `MainBar`، وقائمة صف الطبقة مع `SelectionMenus.kt`
- التالي: هندسة الشعار (دائرة مماس، مماسات مشتركة، دائرة محاطة ومحيطة، Smooth Bridge، Trim at Crossings، Extend Path، تقسيم لشرطات)

## PATCH 0.187 (منهجية الواجهة م5: حركة موحّدة وإخفاء الواجهة؛ فوق 0.186، آخر بناء ناجح #210)
- versionName "0.187.$build". لم يُجرَّب البناء
- `Dimens.kt`: ثوابت الحركة `springDamp` و`springSlow` و`springFast` و`springPop`؛ و`Motion.kt` الجديد: `enterSpring()` للدخول، `exitSpring()` للخروج، `pressSpring()` للضغط والتبديل
- استُبدلت كل قيم `spring` المتفرقة بها في `SoftUi.kt` (اللوحة السفلية والزر والمربع والاختيار والرقاقة) و`LayersPanel.kt` و`IconButtons.kt`
- `TopBar.kt`: زر «إخفاء» (أيقونة eye-off) جديد في الكبسولة، ومعامل `onHide`
- `MainActivity.kt`: حالة `hidden`؛ الأشرطة (الأدوات والمنزلقات والسفلي والعلوي) تتلاشى بـ `barAlpha` ثم تُزال، واختصارات التحديد تُخفى؛ لمسة قصيرة (بلا سحب ولا إصبعين) على اللوحة، أو Back، تعيدها. المرور بمرحلة Initial على الصندوق الأب فلا تُستهلك اللمسة، فقد تصل اللمسة إلى الأداة
- م6 التالية: إزالة تكرار الواجهة

## PATCH 0.186 (منهجية الواجهة م4-ب: حقول الأرقام منزلق؛ فوق 0.185، آخر بناء ناجح #203)
- versionName "0.186.$build". لم يُجرَّب البناء. نُشر قبلها باتش 0.186 فشل بخطأ «None of the following candidates is applicable» في SoftUi.kt (سطر 305 و306)، لأن Soft.accent من نوع Brush لا Color؛ لم يصل ذلك الباتش إلى المستودع، وأُعيد هنا من الصفر
- `SoftUi.kt`: `SoftNumberField(value, onValueChange, range, label, step = 1f)`: منزلق مرسوم (مسار + مقبض) بسحب أو نقرة، ونقرة على القيمة تفتح كتابة (Done يغلقها). اللون `on: Brush` (أبيض على الداكن، Soft.accent على الفاتح)، والرسم بوسائط مسمّاة `color =` و`brush =` تفاديًا للالتباس
- `Dialogs.kt` (GridDialog): المسافة (20–250) والزاوية (-180–180) صارتا `SoftNumberField`
- لم تُحوَّل بعد: CornerPanel (لوحة فاتحة) وبقية حقول الأرقام (TransformDialog وExportDialog وغيرها)
- م5 التالية: حركة موحّدة، إخفاء الواجهة بلمسة

## PATCH 0.185 (شبكة «بورد» غير المربعة؛ فوق 0.184، آخر بناء ناجح #202)
- versionName "0.185.$build". لم يُجرَّب البناء
- `Board.kt`: `GridKind` (مربعة، مثلثية، سداسية) و`gridDots` (النقاط المرئية، مخزّنة حتى تتغير الشبكة) و`gridDot(p, step, kind, angle)` (الأقرب). التدوير حول مركز اللوحة. المثلثية: صفوف بارتفاع step×0.866 وإزاحة نصف خطوة. السداسية: المثلثية بعد حذف كل نقطة (i - j) % 3 == 0، فـ step = طول ضلع السداسي. مربعة بزاوية 0 = السلوك السابق
- `Editor.kt`: `gridKind` و`gridAngle` و`changeGrid(kind, step, angle)` (المسافة 20–250، الزاوية -180 إلى 180) و`restoreGrid`؛ حُذف `changeGridStep`
- `ContextBar.kt` (بورد): «المسافة: N» صار «الشبكة: النوع» (معطّل أثناء الرسم) ويفتح `GridDialog` (Dialogs.kt): أزرار النوع + حقل المسافة + حقل الزاوية (لا تبويبات)
- `UiPrefs.kt`: حفظ النوع والزاوية على الجهاز؛ المسافة لا تُحفظ (كما كانت)
- `CanvasArea.kt`: `drawGrid` حسب النوع والزاوية
- القوس (مستقيم، ربع، نصف) بضغطة مطوّلة على خط كما هو؛ نمط الزوايا لم يُضف

## PATCH 0.184 (منهجية الواجهة م4-أ: النوافذ لوحة سفلية داكنة؛ فوق 0.183-ب، آخر بناء ناجح #201)
- versionName "0.184.$build". لم يُجرَّب البناء
- `SoftDialog` (SoftUi.kt): ملتصقة بالأسفل (عرض حتى `Dimens.dialogMax`)، زوايا علوية فقط، مقبض أعلاها، تنزلق من الأسفل، ظل `Dimens.sheetDim` (0.12)، أعلى ارتفاع `Dimens.sheetHeight` (0.6 من الشاشة) والمحتوى يتمرر، لوحة المفاتيح تدفعها (ADJUST_RESIZE)
- لونها `Palette.glassDark` بشفافية `Dimens.sheetAlpha`، نص أبيض. `LocalSoftDark` جديد: SoftButton وSoftField وSoftCheckbox وSoftRadio وSoftChip تنقلب فاتحة على الداكن (المؤكَّد قرص أبيض)
- `Soft.inkNow` و`Soft.tintNow`: أبيض داخل اللوحة، وSoft.ink خارجها؛ استُعملا في نصوص النوافذ (MainActivity وProjects وBuilderBar وColorPicker وColorValues)
- يُحتمل: نوافذ فيها ألوان فاتحة صريحة أخرى تبدو باهتة على الداكن؛ أرسل لقطة
- م4-ب التالية: حقول الأرقام منزلق + نقرة للكتابة

## PATCH 0.183-ب (منهجية الواجهة م3-ب: شريط علوي رفيع واختصارات تحديد؛ فوق 0.183، آخر بناء ناجح #200)
- versionName يبقى 0.183. لم يُجرَّب البناء
- `TopBar.kt`: كبسولة واحدة رفيعة في الوسط (رجوع، اللوحة، أدوات، ⋯) بدل ثلاث
- `SelectionShortcuts.kt`: صف واحد من 4 أيقونات بلا نص (تكرار، حذف، قلب أفقي، تدوير +90°) ثم «⋯» فيه قلب عمودي وتدوير -90° وللأمام وللخلف وتجميع وفك التجميع
- `SelectionBar` (ContextBar.kt): ظاهر «نمط» و«تحويل» و«ترتيب» مع «⋯» (كل القوائم)؛ حُذفت منه أيقونات النسخ والقلب والتدوير والحذف (مكانها الصف العائم)؛ «حذف» ما زال في «بحث»
- تنظيف: حُذف `toolTitle` من BottomDock.kt و`Dimens.railTop` و`Dimens.topRoomy`
- الصف العائم أصغر: موضعه تحت التحديد يتغير قليلًا
- ملفات فارغة تُحذف بيدك: LayersDialog.kt وMultiSelectBar.kt وPointBar.kt

## PATCH 0.183 (منهجية الواجهة م3-أ: شريط سياق واحد؛ فوق 0.182-ب، آخر بناء ناجح #199)
- versionName صار 0.183. لم يُجرَّب البناء
- `MultiSelectBar` و`PointBar` دُمجا في `ContextBar`: نقاط ← تحديد متعدد ← بناء ← عام؛ الملفان فُرّغا (سطر package فقط): احذفهما بيدك
- أداة النقاط: 5 أيقونات ظاهرة (إضافة، ناعمة/حادة، حذف نقطة أو حذف النقاط، عدة نقاط، ⋯)؛ مقص وإغلاق المسار ومقابض مستقلة وممحاة المسار وأرقام العقد ومساواة المقابض وحذف مع حفظ الشكل وإضافة نقاط ونسخ الشكل وحذف الشكل تحت «⋯» وفي «بحث»
- التحديد المتعدد: تحديد متعدد (عدده تحته)، تحديد الكل، إلغاء التحديد، حذف، ⋯
- اختصارات التحديد: صف من 4 أيقونات (نسخ، قلب أفقي، تدوير 90، حذف) ثم «⋯» فيه كل القوائم (تحديد، نمط، محاذاة، تحويل، دمج…)
- `IconTap(big = true)` لتراجع وإعادة وزرّي «القائمة» وملء الشاشة
- «تنظيف booleans» لم يُنفَّذ: لم يظهر في الكود ما يُنظَّف بلا تحديد المقصود
- `LayersDialog.kt` الفارغ ما زال موجودًا (يُحذف بيدك)


## PATCH 0.182-ب (منهجية الواجهة م2-ب: قائمة منبثقة واحدة؛ فوق 0.182 المرفوعة، بناء #198)
- versionName بقي 0.182 (م2-ب تكملة). لم يُجرَّب البناء
- `PopMenu.kt` جديد: `PopMenu` القائمة المنبثقة الوحيدة، كبسولة داكنة (`Palette.glassDark`) بأيقونات ونص أبيض، فوق زرها أو بجانبه
- حلّت محل `MenuItems` (Bars) و`SoftMenu` (Soft) و`SectionMenu`؛ الـ 15 استدعاءً صارت `PopMenu`
- الصفوف واحدة (`PopRow`): أيقونة واسم، المفعّل بقرص أبيض شفاف، المعطّل باهت. انتهت شبكة الأيقونات المختلطة بالصفوف
- الأقسام صارت تبويبات أيقونات أعلى القائمة (`PopTabs`) بدل الطيّ، وتُتذكّر آخر تبويب: في مجموعات عمود الأدوات و«المزيد» و«أدوات»
- «أدوات» (المفتاح) تستعمل الصفوف والتبويبات نفسها؛ «بحث» أول صف
- `SectionMenu.kt` فُرّغ (سطر package فقط): احذفه بيدك. حُذف `Dimens.sectionMenuWidth`
- لا ميزة حُذفت. المؤجل: تنظيف booleans يُدرَج في أول دفعة قادمة
- م2 كاملة. التالي: م3 التخطيط (شريط سياق واحد بحد 5، دمج MultiSelectBar وPointBar، اختصارات التحديد 4 أيقونات)

## PATCH 0.182 (منهجية الواجهة م2-أ: زر واحد بمقاسين وصف واحد يتمرر؛ فوق 0.181-ب المرفوعة، بناء #197)
- versionName صار 0.182. لم يُجرَّب البناء. أرقام ما بعد الواجهة تتأخر: هندسة الشعار تأخذ الرقم التالي بعد م6
- `IconTap`: مقاسان فقط بالمعامل `big` (لا = `touch` 40 وأيقونة `icon` 20؛ نعم = `touchBig` 48 وأيقونة `iconLarge` 24)؛ حُذف `iconSize`. عمود الأدوات صار بأيقونة 20 بدل 16. لا زر يستعمل `big` بعد: يُوزَّع في م3
- `ScrollRow` جديد في `Bars.kt`: الصف الأفقي الوحيد، سطر واحد يتمرر جانبيًا ولا يلتف
- `ActionRow` (أشرطة السياق) صار سطرًا واحدًا يتمرر بدل `FlowRow` الملتف، وسطه حين يتسع
- لا `FlowRow` في التطبيق: رقاقات «المظهر» و«الخط» و«تناغم الألوان» وعيّنات «ألواني» والتناغم صارت `ScrollRow`
- لا ميزة حُذفت. المؤجل: تنظيف booleans يُدرَج في أول دفعة قادمة
- التالي: م2-ب قائمة منبثقة واحدة بدل `MenuItems` و`SectionMenu` و`SoftMenu`

## PATCH 0.181-ب (منهجية الواجهة م1-ب: أيقونة لكل أمر؛ فوق 0.181 المرفوعة، بناء #196)
- versionName بقي 0.181 (م1-ب تكملة). لم يُجرَّب البناء
- حُذف أمر «ملف» ← «قوالب من Google» (كان يفتح المتصفح ببحث) مع `onTemplates` في `Bars` و`MainActivity`، بقرارك؛ لا ماتيريال ولا قوالب Google في الواجهة
- أيقونات Lucide (أسماء موجودة في الكود فقط) لتسعة أوامر: شبكة الشعار، الطبقات، تخصيص الشريط، إعادة الواجهة، صورة مرجعية من PDF، استيراد SVG من رابط، تحرير القناع، خيارات البنّاء، لصق في المكان (في موضعين من `TopBar`)
- فحص آلي: `python3 tools/check_icons.py` من جذر المستودع؛ يفشل إن بقي `MenuEntry` أو `IconTap` بلا أيقونة. الآن: 0 ناقص. أشغّله قبل كل PATCH
- م1 كاملة. التالي: م2 المكوّنات (IconTap بمقاسين، صف يتمرر بدل FlowRow، قائمة منبثقة واحدة)

## PATCH 0.181 (منهجية الواجهة م1-أ: مقاسات وظل وقرص تفعيل؛ فوق 0.180 المرفوعة، بناء #195)
- versionName صار 0.181. لم يُجرَّب البناء. تغيير بصري طفيف: بعض المسافات والأنصاف تغيّرت
- `Dimens`: أيقونات 3 فقط (`iconSmall` 16 و`icon` 20 و`iconLarge` 24؛ حُذف `iconInline`)؛ مسافات 3 فقط (`pad4` و`pad8` و`pad16`؛ حُذفت `pad2` و`pad12` و`pad24` و`gapTight` و`gap` و`gapWide`)؛ نصف قطر واحد `radius` (16) بدل 7 أنصاف (الشريط والصف والشريحة والبطاقة والمربع والمصغّرة والعينة)؛ `radiusPanel` و`radiusDialog` باقيان؛ ظل واحد `elevation` (12) بدل 5
- قرص التفعيل واحد: `Palette.activeDisc(onDark)` بدل ثلاثة تعابير (`IconButtons` و`SectionMenu` و`ToolsMenu`)
- `CanvasArea.SelectColor` صار `Palette.blue` (القيمة نفسها). بقي `Color(0xFF000000L or from)` في `Recolor` لأنه لون شكل ARGB وليس ثابتًا
- لا ميزة حُذفت. لا ماتيريال ولا قوالب Google في الواجهة؛ الأيقونات Lucide فقط (م1-ب)
- المؤجل: 0.181 القديم (تنظيف booleans) يُدرَج ضمن أول دفعة قادمة، لا دفعة مستقلة
- الباقي: م1-ب أيقونة لكل أمر وفحص آلي (21 أمرًا بلا أيقونة)، ثم م2 إلى م6، ثم 0.182 هندسة الشعار

## PATCH 0.180 (دقة الإصبع؛ فوق 0.179 المرفوعة، بناء #194)
- versionName صار 0.180. لم يُجرَّب البناء
- مكبّر فوق الإصبع (`Modifier.magnifier` في CanvasArea؛ minSdk 36 فلا حاجة لفحص النسخة): يظهر أثناء سحب نقطة أو مقبض بأداة «نقطة» وأثناء القلم، تكبير ×2، فوق الإصبع وينزل تحته إن لم يتسع. المقاسات في `Dimens` (`loupeSize` و`loupeLift` و`loupeZoom`). موضع الإصبع في `Editor.loupeAt` ويُمحى في `endGesture`
- خيار «المكبّر» في قائمة «نافذة»، مفعّل افتراضيًا ومحفوظ على الجهاز (`UiPrefs.loupeOn` و`toggleLoupe`)
- الأقرب يفوز: عند تداخل مقبض ونقطة بأداة «نقطة» يُختار الأقرب إلى اللمس (`Editor.handleBeatsAnchor`)؛ كان المقبض يفوز دائمًا
- الإزاحة موجودة من قبل (النقطة تتحرك بمقدار حركة الإصبع، والمقبض يحفظ بُعد اللمس `grab`): لم تتغير
- الباقي من الخطة: 0.181 تنظيف booleans، 0.182 هندسة الشعار، ثم منهجية الواجهة، ثم 0.183 أشكال بارامترية وما بعدها

## PATCH 0.179 (تحرير العقد؛ فوق 0.178 المرفوعة، بناء #189)
- versionName صار 0.179. لم يُجرَّب البناء
- «⋯» جديدة في PointBar (تظهر في بحث الأوامر أيضًا) بأربعة أوامر تعمل على النقطة النشطة أو على «عدة نقاط»
- «أرقام العقد» (النافذة "nodes" في MainActivity): X وY وطول وزاوية كل مقبض للنقطة النشطة بمعاينة حية (`nodeInitial` و`previewNodes` و`applyNodes` و`cancelNodes` في Editor)؛ طول أقل من 0.5 يلغي المقبض؛ تبقى النقطة ناعمة فقط إن بقي المقبضان على استقامة واحدة
- «مساواة المقابض» (`equalizeHandles` و`Anchor.equalized` في NodeTools.kt): طول واحد (المتوسط) واتجاهان متعاكسان، النقطة تصير ناعمة؛ تتخطى النقاط التي لها مقبض واحد
- «حذف مع حفظ الشكل» (`deleteKeepingShape` و`Contour.withoutKeepingShape`): تُلاءم مكعبة واحدة (`fitSingleCubic` في Simplify.kt، من Schneider الموجود) عبر كل فجوة؛ الفجوة المستقيمة تبقى خطًا؛ أطراف المسار المفتوح تُحذف فقط؛ يرفض إن بقي أقل من 3 (مغلق) أو 2 (مفتوح)
- «إضافة نقاط» (`addPointsBetween`): نقطة واحدة = نقطة بعدها؛ عدة نقاط = نقطة في منتصف كل مقطع بين نقطتين متجاورتين محددتين
- أيقونات الأربعة من Lucide الموجودة في الكود (hash وarrow_left_right وsquare_minus وsquare_plus)
- الباقي من الخطة: 0.180 دقة الإصبع، 0.181 تنظيف booleans، 0.182 هندسة الشعار، ثم منهجية الواجهة، ثم 0.183 أشكال بارامترية وما بعدها

## تعديل: خلفية اللوحة رمادي غامق
- المنطقة حول ورقة الرسم صارت `Palette.canvasBack` (0xFF2B2D31) في CanvasArea وخلفية الشاشة وخلفية البلور؛ ورقة الرسم وشاشة المشاريع بلا تغيير

## PATCH 0.178 (البنّاء 2: الحواف والخيارات؛ فوق 0.177 المرفوعة، بناء #188)
- versionName صار 0.178. لم يُجرَّب البناء
- الخطوط (أشكال مفتوحة بلا ملء) تُقسم عند تقاطعاتها مع خطوط أخرى ومع حدود الأشكال إلى حواف (`BuildEdge` و`wallEdges` في Builder.kt؛ القطع بـ PathMeasure.getSegment فتبقى المنحنيات دقيقة). نقطة صغيرة عند كل طرف حافة
- لمسة في «دمج» على حافة = تصير خطًا مستقلًا؛ سحب فوق حواف = تُوصل خطًا واحدًا (`chain`: الحافة التي تبدأ حيث انتهت السابقة تكمل منها)؛ «حذف» يحذف الحافة؛ «تلوين» يلوّن حدها (`applyEdges`). الحواف التي لم تُلمس تبقى خطًّا واحدًا، ولا يُمس الخط الذي لم تُلمس حوافه
- «حذف» بلمسة (لا سحب ولا ضغطة طويلة) على الحد المشترك بين منطقتين يزيله فتصيران قطعة واحدة (`borderAt` و`buildBorderDelete`؛ يُبرز الجزآن قبل التطبيق). السحب والضغطة الطويلة يعملان كما كانا
- خيار «المسار المفتوح المملوء مغلق» (`buildOpenClosed`): مفعّل = قطعة (كما كان)، ومعطّل = يعامَل خطًّا وتُقسم حوافه. تغييره في جلسة لم تُلمس يعيد التحليل، وإلا تظهر رسالة
- «تلوين» يغيّر الملء فقط ويبقي الحد والمظهر (`recolorFill`)؛ حد الحافة بـ `recolorBorder`. الدمج يأخذ ملء أول قطعة ومظهرها (بلا تغيير في هذا)
- الإبراز: «تظليل» أو «حد» مع لون (تلقائي أو من الدوائر) للقطعة وللحافة وللحد قبل التطبيق (`BuildMark` و`markPath` في CanvasArea)
- «خيارات البنّاء»: لمسة ثانية على أيقونة البنّاء وهو مفعّل، أو ضغطة طويلة ثم «خيارات البنّاء»، أو «⋯» في شريط السياق. تضم سدّ الفجوات وخط مستقيم وتطبيق فوري ولون الدمج والمسار المفتوح والإبراز ولونه، وتُحفظ في UiPrefs (`keepBuilder`)
- قيد: المستطيل (التحديد من فراغ) يأخذ القطع فقط لا الحواف

## PATCH 0.177 (البنّاء 1: التفاعل؛ فوق 0.176 المرفوعة، بناء #187)
- versionName صار 0.177. لم يُجرَّب البناء
- الحذف المؤقت (بديل Alt): ضغطة طويلة ثم سحب تحذف، والرفع يعيد الوضع السابق (`buildHeld` و`buildActing` و`buildHold`؛ `builderGesture` ينتظر `longPressTimeoutMillis` أولًا)
- إطار أبيض حول القطعة تحت الإصبع قبل التطبيق (`buildHover` و`buildPoint`، `builderMarks` في CanvasArea)
- «خط مستقيم»: السحب يأخذ القطع على خط من نقطة البداية (`buildLine`)
- «لون الدمج: الحوامل / الرسم» (`buildMergeSwatch` و`buildInk`)
- دائرة لون فوق الإصبع أثناء السحب، و«اللون السابق» و«اللون التالي» (`cycleBuildColor`، `builderPalette` في BuilderBar)
- «تطبيق فوري»: كل ضربة تُكتب في الرسم بخطوة تراجع واحدة، وتستمر الجلسة بالوضع نفسه على النتيجة (`buildCommit`؛ التراجع داخل الجلسة يعيد الرسم أيضًا عبر `buildSaved` و`undoShapes`)
- الخيارات الثلاثة تحت «⋯» وتُحفظ في UiPrefs (`keepBuilder`)

## PATCH 0.176 (تطوير «تحويل الحد» والدوران من الزوايا، منقول من vectorcraft بطلب المستخدم؛ فوق 0.175 المرفوعة، بناء #185)
- versionName صار 0.176. لم يُجرَّب البناء. أُرسلت أولًا باسم 0.175 خطأً (تعارض مع 0.175 العمود)، وهذه تصحّحها
- `Ops.kt`: `borderLayerOutline` (من `outline_region`): الحد بعرضه وأطرافه وزواياه وتقطيعه يصير مسارًا نظيفًا واحدًا (اتحاد)، والداخلي/الخارجي بضعف العرض ثم يُقص بالشكل إن كان مغلقًا
- `Editor.outlineSelected` و`outlinedParts`: المظهر المتعدد (`appearance`) يصير ملئًا (شكل واحد يحفظ كل الملء) وفوقه شكل لكل حد بلونه أو تدرجه، والكل في مجموعة «حد محوّل». الحالة العادية كما في 0.174، وتحفظ المجموعات والظل
- الدوران من الزوايا (من `in_rotate_zone`): الضغط خارج أي زاوية للصندوق، أبعد من مقبضها وفي حدود 24dp بعده، يدير التحديد حول مركزه من نقطة الإصبع (`inRotateZone` في `FreeTransform.kt`، `rotGrab` و`ftGrab` في `Editor`). قوس الدوران باقٍ، ورقم الزاوية في الرسالة، وقفل النسبة يقيّد بـ15°
- لا يشمل «تحويل الحد» الحي (مؤثر)

## PATCH 0.175 (لمسة ثانية تفتح مجموعة العمود؛ فوق 0.174 المرفوعة، بناء #184)
- versionName صار 0.175. لم يُجرَّب البناء
- `ToolRail.kt` (`RailGroup`): اللمسة الأولى تختار آخر أداة كما كانت؛ اللمسة الثانية على المجموعة المفعّلة تفتح أدواتها؛ الضغطة الطويلة باقية
- مجموعة بأداة واحدة («لوحة») بلا تغيير
- الباقي من الخطة يتأخر رقمًا: 0.176 تحرير العقد، 0.177 دقة الإصبع، 0.178 تنظيف booleans، 0.179 حد البنّاء

## PATCH 0.174 («تحويل الحد» للخطوط؛ فوق 0.173 المرفوعة، بناء #183)
- versionName صار 0.174. لم يُجرَّب البناء
- `Editor.outlineSelected`: الخط العادي (تعبئة) يصير شكلًا حرًا من كبسولته؛ الخط بحد (وسط/داخل/خارج) يصير حده شكلًا مملوءًا عبر `borderOutline`
- النتيجة تحفظ الطبقة والمزج والقناع والاسم والإخفاء والقفل (المجموعات والظل يحفظهما `replaceSelected`)
- `SelectionMenus.kt`: «تحويل الحد» (مسار) مفعّل للخطوط أيضًا
- لا يشمل مظاهر الحدود المتعددة (`appearance`): تبقى كما هي
- الباقي من الخطة: 0.175 تحرير العقد، 0.176 دقة الإصبع، 0.177 تنظيف booleans، 0.178 حد البنّاء

## تعديل مقابض الصندوق (فوق 0.173، بلا تغيير الإصدار)
- `FreeTransform.kt` فقط: الدوائر والكبسولات أصغر بـ30%، كلها بيضاء بلا حد ملوّن وبظل خفيف جدًا (نصف الظل السابق)
- مقبض الدوران (الركن الأيمن السفلي): قوس صغير جدًا أبيض بظل خفيف، منطقة اللمس كما هي (`hitHandle`)
- لم يُجرَّب البناء

## PATCH 0.173 (إدخال رقمي للدائرة والخط؛ فوق 0.172 المرفوعة، بناء #180)
- versionName صار 0.173. لم يُجرَّب البناء
- «أرقام الشكل» في مجموعة التحويل بجانب «قيم» (`Editor.exactKind`، `exactInitial`، `previewExact`، `applyExact`، `cancelExact`؛ النافذة "exact" في `MainActivity`)
- دائرة محددة: المركز X وY ونصف القطر. خط محدد: البداية X وY والطول والزاوية (درجة، 0 = يمين). معاينة حية أثناء الكتابة، وتدخل في التراجع
- بلا تحديد وأداة «دائرة» أو «خط» نشطة: ترسم شكلًا جديدًا بالأرقام (الافتراضي في وسط اللوحة النشطة) وتحدده
- لا يشمل نهاية الخط بإحداثيين (تُحسب من الطول والزاوية)، ولا الخطوط داخل الأشكال المخصصة
- الباقي من الخطة: 0.174 تحرير العقد، 0.175 دقة الإصبع، 0.176 تنظيف booleans، 0.177 حد البنّاء

## PATCH 0.172 (التقاط ذكي وشبكة الشعار، دفعتان مدمجتان 0.171 و0.172؛ فوق 0.167 المرفوعة، بناء #178)
- versionName صار 0.172. لم يُجرَّب البناء
- إصلاح فشل #179: `private set` لـ`snapMark` في `Editor.kt` انفصل عنه بعد `toggleSmartSnap` (خطأ صياغة)، فرجع مكانه
- 0.171 التقاط ذكي (`SmartSnap.kt`، `Snapping.kt`، `Editor.snapped`): يلتقط الإصبع أثناء الرسم نقطة تقاطع شكلين (دائرة مع دائرة أو خط أو مربع، وخط مع خط)، ونقطة المماس (نقطة الدائرة على خط المراكز نحو دائرة أخرى، ونقطتا المماس من بداية الخط الذي يُرسم إلى الدائرة)، ومنتصف أضلاع المربع. الأولوية: نقاط الشكل المفتاحية ← تقاطع ← مماس ← منتصف ← الحافة. تُجرَّب فقط الأشكال التي يقع الإصبع داخل صندوقها (حد 24). العلامة تختلف: دائرة للنقطة والحافة، × للتقاطع، دائرة بخط للمماس، معيّن للمنتصف (`snapKindMark`). التبديل من قائمة العرض «التقاط ذكي» (`smartSnapOn`، يعمل افتراضيًا). لا يشمل نقل شكل كامل ولا المنحنيات المخصّصة (Custom)
- 0.172 شبكة الشعار (`LogoGrid.kt`، `Editor.logoGrid`): قائمة العرض ← «شبكة الشعار…» تسأل عن عدد الدوائر (2 – 12) ونصف القطر الأكبر والنسبة (1.1 – 3، الافتراضي 1.618) وزاوية المحور. تُرسم سلسلة دوائر متماسّة كل واحدة أصغر بالنسبة، في وسط اللوحة النشطة، مع محور المراكز وخطين موازيين له يمسّان الدائرة الكبرى وخطين أفقيين لأعلى السلسلة وأسفلها. كلها خطوط رفيعة (1.5) في طبقة جديدة مقفلة اسمها «شبكة الشعار»؛ تظل مرئية للالتقاط، وتُخفى الطبقة قبل التصدير. لا تدخل في التراجع (الطبقة تبقى فارغة بعد التراجع)
- الباقي من الخطة: 0.173 إدخال رقمي لكل دائرة وخط، 0.174 تحرير العقد، 0.175 دقة الإصبع، 0.176 تنظيف booleans، 0.177 حد البنّاء

## PATCH 0.167 (Live Paint حي، تحرير القناع، Key Object بضغطة، أدلة بأرقام، لصق في المكان، مسطرة مع العرض المائل، البنّاء؛ فوق 0.166 المرفوعة، بناء #177)
- versionName صار 0.167. لم يُجرَّب البناء
- Live Paint حي (`LivePaint.kt`، `Editor.kt`): «تقسيم المحدد» يُبقي الأشكال داخل مجموعة Live Paint كـ«حبر» في مجموعة داخلية `LP_INK` («Live Paint خطوط»). الملء يذهب للمناطق والشكل المملوء نفسه شفاف (`lpInk`)، والخطوط والحدود تبقى مرسومة. تحريك شكل من الحبر أو تعديله أو حذفه (والمناطق لم تتغير) يعيد التقسيم عند رفع الإصبع (`dragging` صار له setter) أو فورًا في غير السحب: `lpWatch` في setter الأشكال ثم `lpRelive`. كل منطقة جديدة تأخذ لون المنطقة القديمة التي تقع فيها نقطتها الداخلية (`livePaintCut` يعيد نقطة داخل كل منطقة). الحدود الملوّنة للمجموعة تُزال مع رسالة. التراجع لا يعيد التقسيم (المناطق تغيرت معه)
- «تحرير القناع» في قائمة «دمج» للتحديد (شكل واحد له قناع شفافية): يُخرج القناع شكلًا فوقه، وشريط السياق «تم» فقط، و«تم» يرجعه قناعًا بإعداداته (`maskEditBegin` و`maskEditDone`)
- Key Object: ضغطة مطوّلة على شكل داخل تحديد متعدد تجعله مرجع المحاذاة (وعلى المرجع نفسه تلغيه) بدل القطارة (`holdKey`)
- تسميات الأدلة: رقم موضع الدليل (من زاوية اللوح النشط) بجانب الإصبع أثناء السحب (`guideLabel`)
- Snap to Last Location: «لصق في المكان» في «المزيد» و«بحث» (`pasteInPlace`)
- المساطر والأدلة تعمل مع العرض المائل: الأدلة خطوط في العالم تدور مع الرسم، وكل مسطرة تقرأ المحور الأقرب لاتجاهها (`topReadsX`، `rulerTicks`)، والسحب من المسطرة يصنع الدليل الذي يبدو قائمًا على الشاشة
- البنّاء: سحب خارج القطع يرسم مستطيلًا ويطبّق الوضع على كل القطع التي يلمسها (التحريك بإصبعين)؛ «فجوات: صغير/متوسط/كبير» (6/16/36، لمسة على المفعّل تطفئه) و«سدّ الفجوات» اليدوي تحت «⋯» (`ActionList.more`)؛ ActionBar البنّاء 9؛ «تم» يحدد كل القطع الناتجة؛ الخطوط والمسارات المفتوحة بلا ملء تقطع القطع وتسدّ الفراغات وتبقى خطوطًا (لا تصير قطعًا مملوءة)، ويُسدّ الشق الرفيع عند الدمج (`walls`، `closeCuts`)؛ `BUILD_MAX_SHAPES` 48 و`BUILD_MAX_REGIONS` 1000 مع رسالة بالعدد
- الملفات: `Builder.kt` و`LivePaint.kt` و`Editor.kt` و`CanvasArea.kt` و`ContextBar.kt` و`Guides.kt` و`SelectionMenus.kt` و`TopBar.kt` و`app/build.gradle.kts` و`docs`

## PATCH 0.166 (البنّاء يحفظ خصائص الأشكال؛ فوق 0.165 المرفوعة، بناء #176)
- versionName صار 0.166. لم يُجرَّب البناء
- `Builder.kt`: دالة `Shape.carrying(src, whole)` تنسخ ما لا تنسخه `customShape`: الظل والمجموعات والمزج والقناع والطبقة، ومع `whole` الاسم والإخفاء والقفل. تُستعمل في: قطع `startBuild` (من الشكل الأمامي)، وناتج الدمج (من القطعة الأساس)، والمصدر المقصوص في `finish` (كاملة). فلا يفقد الشكل طبقته واسمه ومجموعته ومزجه وقناعه، وتأخذ القطع المستقلة الطبقة والمجموعة والمزج والقناع
- ناتج الدمج صار يحمل `appearance` القطعة الأساس (كان يُهمل)
- يسري على Live Paint أيضًا لأنه يستعمل `startBuild`
- الملفات: `Builder.kt` و`app/build.gradle.kts` و`docs`
- بقية بنود Live Paint والأقنعة ومراجعة البنّاء أُنجزت في 0.167

## PATCH 0.165 (شريط السياق بحد أقصى للأزرار؛ فوق 0.164 المرفوعة)
- versionName صار 0.165. لم يُجرَّب البناء
- `ContextBar.kt`: `ActionBar(max) { add(label, enabled, pinned) { } }` يحل محل `ActionRow` في كل أدوات الشريط. ما زاد على الحد يذهب تحت «⋯» (أيقونة `ic_marlin_more`، بالقائمة ذاتها `MenuItems`) ويبقى في «بحث». الأزرار `pinned` («تم» و«إلغاء») لا تدخل «⋯». الحد 5، وبنّاء وLive Paint 8، وقلم حر 6
- أدوات بأكثر من الحد الآن: «نقاط» (مع عدة نقاط)، «بنّاء»، «Live Paint»، «مربعات»، «لوح». الباقي ضمن الحد فلا يتغير
- لم تُراجَع الأيقونات: الأزرار تبقى كما كانت (`IconTap` بأيقونة إن وُجدت لاسمها)
- الملفات: `ContextBar.kt` و`app/build.gradle.kts` و`docs`
- ملاحظة: الدفعات التالية تأخرت رقمًا: 0.167 Live Paint وأقنعة، 0.168 فرش، 0.169 استيراد وتصدير، 0.170 حدود

## PATCH 0.164 (واجهة سفلية أخف، بلا بنفسجي؛ فوق 0.163 المرفوعة)
- versionName صار 0.164. لم يُجرَّب البناء
- زر «أوامر» السفلي حُذف: «القائمة» تفتح الآن شريط أوامر التحديد (مع «تحديد» و«نقاط») فوق شريطها، فيبقى «نمط» و«ترتيب» على لمستين (`BottomDock.kt`: `Drawer` صار None وMenu، و`context` يظهر مع القائمة لهاتين الأداتين فقط)
- شريط القائمة (`MainBar` في `Bars.kt`) صفّ واحد: بحث، ثم التبويبات الأربعة، ثم أزرار التبويب المفتوح؛ أزرار التبويبات الأخرى تبقى مركّبة بلا مساحة فيجدها البحث
- البنفسجي خرج من الواجهة كلها: `Soft.accentA` و`Soft.accentB` صارا رماديين مزرقّين (0xFF334155 و0xFF64748B)، فتتغير أزرار الحوارات وحقول الإدخال وخانات الاختيار وشرائح المشاريع و`ColorPicker` و`ColorValues` وأيقونات `LayersPanel` المفعّلة
- الملفات: `BottomDock.kt` و`Bars.kt` و`Soft.kt` و`app/build.gradle.kts` و`docs`
- لم يُنجَز: أُنجز شريط السياق في 0.165

## PATCH 0.163 (لون محفوظ، شريط حجم للفرش، قطارة بضغطة مطوّلة؛ فوق 0.162 المرفوعة)
- versionName صار 0.163. لم يُجرَّب البناء
- لون الأشكال الجديدة يُحفظ بين التشغيلات: `UiPrefs` (مفتاح `shapeColor` في SharedPreferences «marlin_ui»)؛ `UiPrefs.load` يعيده إلى `NewShapeColor.value`، و`UiPrefs.keepShapeColor(color)` يضبطه ويحفظه (يستعمله حوار «اللون» بلا تحديد وقطارة الضغط المطوّل)
- شريط حجم جانبي «الحجم» (4 إلى 100، خطوات أدق عند الصغير) لكل أوضاع الفرشاة غير «قلم حر» و«مقص» (`SideSliders.kt`)؛ زر «الحجم» في شريط السياق بقي يدور بالقيم الثلاث، وإن كان الحجم بينها يعرض رقمه
- قطارة بضغطة مطوّلة على اللوحة في أداة «تحديد» (بلا سحب): مع تحديد تنسخ مظهر الشكل تحت الإصبع إلى المحدد (كزر «قطارة»)؛ بلا تحديد تجعل لونه (أو لون الصورة المرجعية) لون الأشكال الجديدة. الضغط في فراغ بلا مرجع لا يفعل شيئًا، وبعد الضغط المطوّل لا يتغير التحديد ولا يتحرك شيء (`Editor.holdEyedrop` وCanvasArea)
- الملفات: `UiPrefs.kt` و`SideSliders.kt` و`Editor.kt` و`CanvasArea.kt` و`MainActivity.kt` و`app/build.gradle.kts` و`docs`
- لم يُنجَز: أُنجز في 0.164 عدا شريط السياق

## PATCH 0.162 (لون بلا تحديد، وتفعيل ناعم في القوائم؛ فوق 0.161 المرفوعة، بناء #172)
- versionName صار 0.162. لم يُجرَّب البناء
- `NewColor.kt` جديد: `NewShapeColor.value` (حالة Compose) = لون الأشكال الجديدة، يبدأ بـ `SHAPE_COLOR_INITIAL` (0xFF1F2937). في `Model.kt`: `SHAPE_COLOR` لم يعد `const` بل خاصية تقرأ `NewShapeColor.value`، فكل شكل جديد (دائرة، مربع، خط، قلم، ناتج بنّاء ودمج، صفوف المظهر الجديدة) يأخذ اللون المختار. الأشكال القائمة لا تتغير
- زر اللون السفلي (`ColorDock.kt`) يعمل بلا تحديد: يعرض لون الأشكال الجديدة ويفتح «اللون»؛ مع التحديد كما كان (يلوّن المحدد). عند اللا تحديد التدرج لا يُحفظ، وتظهر رسالة «لون الأشكال الجديدة»
- الصفوف المفعّلة (✓) في `ToolsMenu` و`SectionMenu`: قرص رمادي خفيف (`Dimens.activeInk`) ونص بلونه، بدل البنفسجي الأبيض النص
- الملفات: `NewColor.kt` (جديد) و`Model.kt` و`ColorDock.kt` و`MainActivity.kt` و`SectionMenu.kt` و`ToolsMenu.kt` و`app/build.gradle.kts` و`docs`
- لم يُنجَز: دمج «أوامر» في «القائمة» (يخفي «نمط» و«ترتيب» عن لمستين)؛ شريطا القائمة المتراصان
- حدود: بقي البنفسجي في الحوارات (`SoftUi` و`ColorPicker` و`Projects`)

## PATCH 0.161 (تخفيف الازدحام: أشرطة أقل، وتفعيل بقرص أبيض شفاف؛ فوق 0.160 المرفوعة)
- versionName صار 0.161. لم يُجرَّب البناء. (الرقم 0.161 القديم لـ Live Paint والأقنعة صار لاحقًا)
- `IconTap`: الزر المفعّل بلا بنفسجي ولا توهج: قرص دائري أبيض شفاف (`Palette.white20`) على الأشرطة الداكنة، ورمادي خفيف (`Dimens.activeInk` 0.14) على الفاتح؛ الأيقونة تبقى بلونها. قوائم الصفوف المفعّلة (✓) في `ToolsMenu` و`SectionMenu` بقيت كما هي
- `ToolRail`: حُذف العمود الثاني (لصق، نسخ، تكرار، تحويل). تبقى الوظائف: التكرار والقلب والتدوير ±90 في نافذة الاختصارات تحت التحديد؛ «تدوير حر» و«تدوير 90» و«قياس» انتقلت إلى «تحويل» في `selectionGroups`؛ النسخ واللصق والقص في «⋯» أعلى. «مقص» في مجموعة «قلم»
- `TopBar`: حُذفت أزرار «تحديد» و«قلم» و«قلم حر» (هي في العمود الأيسر) ونقطة اللون (يبقى زر اللون السفلي). بقي: رجوع | طبقات | مفتاح و«⋯»
- `BottomDock`: حُذفت شريحة اسم الأداة (`toolTitle` بقيت غير مستعملة)
- `MultiSelectBar` تظهر فقط حين يُفعَّل «تحديد متعدد». زر التفعيل صار أول بند في «تحديد» (يظهر في «تحديد» بشريط السياق وفي «أدوات»)، ومنه حُذف بند البحث المكرر في `SelectionBar`. «تحديد الكل» و«إلغاء التحديد» في «تحديد» أيضًا
- `SelectionShortcuts`: اسم قصير تحت كل أيقونة (`value`)
- `Dimens` جديد: `activeInk`
- الملفات: `IconButtons.kt` و`ToolRail.kt` و`TopBar.kt` و`BottomDock.kt` و`MultiSelectBar.kt` و`SelectionMenus.kt` و`ContextBar.kt` و`SelectionShortcuts.kt` و`Dimens.kt` و`app/build.gradle.kts` و`docs`
- لم يُنجَز (دفعة لاحقة): لون يعمل بلا تحديد، دمج «أوامر» في «القائمة»، شريطا القائمة المتراصان
- حدود: `Dimens.railTop` و`topRoomy` و`toolTitle` و`ColorDot` (حُذفت) بلا استعمال؛ تحذيرات لا أخطاء

## PATCH 0.160 (U5+U6 وإيماءتا التراجع والإعادة؛ فوق 0.159 المرفوعة، بناء #170)
- versionName صار 0.160. لم يُجرَّب البناء
- U5: أثناء سحب الإصبع على اللوحة (رسم أو تحريك أو تحريك العرض) تخفت الأشرطة الأربعة (العلوي والأدوات والمنزلقان والسفلي) إلى alpha 0.3 بمدة 150 م ث، وتعود عند الرفع. تبقى تستقبل اللمس. الحالة `Editor.dragging`، وتُضبط من مراقب لمس في `CanvasArea.kt` لا يستهلك الأحداث (مرحلة Initial). النقر العادي لا يُخفتها (يلزم تجاوز `dragSlop`)
- إيماءة جديدة: نقرة سريعة بإصبعين = تراجع، وبثلاثة = إعادة. الشرط: بلا تحريك فوق `dragSlop`، وتنتهي خلال 350 م ث، ونزول الأصابع خلال 200 م ث من الأول. لا تعمل أثناء مقبض المنظور. تُنفَّذ بعد إطار واحد كي ينتهي معالج اللوحة من اللمسة. الإصبع الأول قد يبدأ رسمًا فيُلغيه الثاني كما كان
- U6: `contentDescription` لأزرار أيقونات لوحة الطبقات (`lpIconName`: إغلاق، بحث، إضافة، تصفية، إخفاء، إظهار، فتح، طي، قفل، فتح القفل)، ولصور `Preview` («معاينة بحجم N»)، ولسهمي الطي في `SectionMenu` و`ToolsMenu` («مطوي» و«مفتوح»). الأيقونات التي بجانب نص بقيت `null` عمدًا (زخرفية: `CommandSearch` و`SectionMenu` و`ToolsMenu` وصورة «صورة مرجعية»)، لأن قارئ الشاشة يقرأ النص المجاور
- `Dimens` جديد: `barDim` 0.3، و`dimMs` 150، و`tapMs` 350، و`landMs` 200
- الملفات: `Dimens.kt` و`Editor.kt` و`CanvasArea.kt` و`MainActivity.kt` و`LayersPanel.kt` و`Preview.kt` و`SectionMenu.kt` و`ToolsMenu.kt` و`app/build.gradle.kts` و`docs`
- حدود: لم تُجرَّب الإيماءة على الجهاز؛ إن وقع تراجع غير مقصود عند تكبير سريع فارفع `dragSlop` أو اقصر `tapMs`

## PATCH 0.159 (U4: لا أرقام dp ولا ألوان يدوية في الواجهة؛ فوق 0.158 المرفوعة، بناء #168)
- versionName صار 0.159. لم يُجرَّب البناء. الشكل والسلوك بلا تغيير: كل قيمة نُقلت بالرقم نفسه
- `Dimens` جديد: `elevationBar` 12، `elevationLow` 6، `ringBold` 4، `radiusSwatch` 6، `edgeGap` 50، `edgeGapTopCompact` 44، `edgeGapBottomCompact` 46، `searchListHeight` 260، `sectionMenuWidth` 184. والباقي إلى ثوابت موجودة (`radiusPanel` و`radiusChip` و`radiusThumb` و`radiusTile` و`thumbSmall` و`hairline` و`pad8`)
- `Palette.kt` جديد: كل ألوان `Color(0x…)` الثابتة خارج `Soft` (رماديات، علامات اللوحة، تعبئات المعاينة، الزجاج، ألوان لوحة الطبقات)
- بقي عمدًا: `SelectColor` في `CanvasArea.kt`، ولون العينة المحسوب في `Recolor.kt`، و`Soft` كما هو، و`Colors.kt` (منطق تدرجات)
- لا رقم dp/sp يدوي خارج `Dimens.kt` (فُحص بـ grep)
- الملفات: `Dimens.kt` و`Palette.kt` و`AddButton.kt` و`AppearanceDialog.kt` و`Bars.kt` و`BottomDock.kt` و`BuilderBar.kt` و`CanvasArea.kt` و`ColorDock.kt` و`ColorValues.kt` و`CommandSearch.kt` و`CornerPanel.kt` و`FreeTransform.kt` و`Glass.kt` و`Guides.kt` و`Harmony.kt` و`IconButtons.kt` و`LayersPanel.kt` و`MainActivity.kt` و`MultiSelectBar.kt` و`PointBar.kt` و`Preview.kt` و`Recolor.kt` و`SectionMenu.kt` و`SideSliders.kt` و`TopBar.kt` و`app/build.gradle.kts` و`docs`

## PATCH 0.158 (U1+U2: الأدوات في 6 مجموعات، وشريط التحديد 5 أزرار؛ فوق 0.157 المرفوعة، بناء #167)
- versionName صار 0.158. لم يُجرَّب البناء
- U1 `ToolRail`: ست مجموعات بدل الأزرار السريعة و«كل الأدوات»: تحديد (تحديد، نقاط)؛ أشكال (دائرة، مربع، خط، زوايا، مربعات، ومعها نص وحوارات الأشكال)؛ قلم (قلم، انحناء، قلم حر، فرشاة الكتلة، سكين، مقص، ممحاتان، وأوضاع التشويه السبعة)؛ بناء (بنّاء، Live Paint، تدرج)؛ قياس (قياس المسافة، شرائح)؛ لوحة (بورد)
- لمسة على المجموعة تعيد آخر أداة استُعملت منها، والضغطة الطويلة تفتح كل أدواتها (المجموعة ذات الزاوية الصغيرة فقط). «لوحة» بأداة واحدة: الضغطة الطويلة تُظهر الاسم
- `IconTap`: معاملان جديدان `onLongClick` (يحل محل التلميح حين يُعطى) و`tint`
- «تخصيص الشريط» صار يُخفي المجموعات (أشكال، قلم، بناء، قياس، لوحة)؛ «تحديد» تبقى دائمًا. المفتاح المحفوظ صار `hiddenGroups`، فالأزرار السريعة المخفية قبل 0.158 لا تُخفي مجموعة كاملة. المجموعة المخفية تبقى في «بحث»
- U2 `SelectionBar`: «نمط» و«تحويل» و«ترتيب» ظاهرة، و«⋯» (`MoreMenu`) لوحة أقسام قابلة للطي: تحديد، محاذاة، دمج، مسار، تأثير، تكرار، فكل أمر على بعد لمستين. «حذف» منفصلة بلون `Soft.danger` باهت. «دمج» معطّلة بشكل واحد كما كانت
- «خروج من المجموعة»: زر ظاهر حين لا تحديد (كما كان)، ومع التحديد في «ترتيب»
- تلميح أداة التحديد يذكر الضغطة الطويلة
- `BottomDock.kt` بلا تغيير: أسماء الأدوات فيه كما هي
- الملفات: `ToolRail.kt` و`ContextBar.kt` و`IconButtons.kt` و`UiPrefs.kt` و`MainActivity.kt` و`app/build.gradle.kts` و`docs`

## الدفعة 0.157 (U3: تقسيم `Bars.kt` بلا تغيير في السلوك؛ فوق 0.156، بناء #166)
- versionName صار 0.157. لم يُجرَّب البناء
- `ContextBar.kt` جديد: `ContextBar` و`ShapeActions` و`SelectionBar` منقولة حرفيًا
- `SelectionMenus.kt` جديد: `ToolGroup` و`selectionGroups` منقولة حرفيًا
- `Bars.kt` بقي فيه `MenuEntry` و`MenuItems` و`MenuButton` و`ActionRow` و`ActionButton` وقوائم الملف والعرض والنافذة والرموز و`MainBar` (552 ← 255 سطرًا)
- التغيير الوحيد في الكود: `MenuButton` و`ActionRow` و`ActionButton` صارت `internal` بدل `private` لأنها تُستعمل من الملفين الجديدين. فُحص أن جمع الملفات الثلاثة يعيد الملف الأصلي حرفيًا عدا هذه الكلمة
- الملفات: `Bars.kt` و`ContextBar.kt` و`SelectionMenus.kt` و`app/build.gradle.kts` و`docs`

## الدفعة 0.156 (ظل وتوهج في البنّاء وLive Paint، معاينة الدمج بلا حد، معاينة حدود Live Paint؛ فوق 0.155 المرفوعة، بناء #165)
- versionName صار 0.156. لم يُجرَّب البناء
- ظل وتوهج: قطع `startBuild` وناتج الدمج و`Builder.finish` (المصدر المقصوص) و`livePaintFaces` و`lpSource` تحمل `shadows` من الشكل الأمامي الذي أخذت منه الطلاء. الفراغات المغلقة بلا ظل
- معاينة الدمج بلا حد: حُذف `BUILD_PREVIEW_MAX` و`previewUnion`؛ حلّ محلهما `BuildState.previewGrow(acc, ids)` الذي يضيف القطعة الأخيرة فقط إلى الاتحاد السابق (`Editor.buildPreview` هو المجمّع)
- معاينة Live Paint: عند لمس السطل تظهر المنطقة أو الحد أو الحد المراد محوه بتعبئة زرقاء شفافة وإطار (`Editor.lpPreview` و`livePaintHover` و`livePaintHoverEnd`)، وتختفي عند السحب أو لمسين أو الرفع
- الملفات: `Builder.kt` و`LivePaint.kt` و`Editor.kt` و`CanvasArea.kt` و`app/build.gradle.kts` و`docs`
- حدود: ظل كل منطقة في Live Paint يُرسم لها وحدها (قد يقع على جارتها السابقة في الترتيب)؛ إعادة التقسيم الحية لم تُنجز (دفعة لاحقة)

## الدفعة 0.155 (إصلاح صغير؛ فوق 0.154 المرفوعة، بناء #164)
- versionName صار 0.155. لم يُجرَّب البناء
- `RotateView.kt`: `RoundedCornerShape(24.dp)` اليدوي صار `Dimens.radiusPanel`. لا تغيير آخر
- الملفات: `RotateView.kt` و`app/build.gradle.kts` و`docs`

## الدفعة 0.154 (شاشة اللوحات، الجزء ب: زر «لوحة جديدة» وحجم اللوحة والكتالوجات؛ فوق 0.153 غير المؤكدة، فملفاتها مدرجة)
- versionName صار 0.154. لم يُجرَّب البناء
- زر «لوحة جديدة» شبه عائم أسفل الشاشة في المنتصف؛ يفتح `NewBoardDialog`: مربع 1000×1000 وعمودي A4 وأفقي A4 وشاشة 16:9 ومخصص (`NumberDialog`، بين `BOARD_MIN` و`BOARD_MAX`). الحجم يُكتب في json المشروع الجديد (`ProjectStore.create(ctx, name, w, h, catalog)`). حُذف زر «لوحة فارغة»
- الكتالوجات: شريط أفقي «الكل» وكل كتالوج و«+ كتالوج» (نافذة اسم). ضغطة طويلة على الكتالوج: «إعادة تسمية» و«حذف» (يبقى لوحاته في «الكل»). التخزين: `<cid>.cat` فيه الاسم و`<id>.in` فيه كتالوج المشروع في مجلد `projects`. اللوحة الجديدة تدخل الكتالوج المحدد
- قائمة اللوحة بأيقونات: «إعادة تسمية» و«نقل إلى كتالوج» و«مشاركة» (PNG على أبيض؛ لوحة فارغة تعرض «اللوحة فارغة») و«نسخ» و«حذف». النسخ ينقل الكتالوج معه
- الملفات: `Projects.kt` و`app/build.gradle.kts` و`docs`

## الدفعة 0.153 (شاشة اللوحات؛ فوق 0.152 المرفوعة، بناء #163)
- versionName صار 0.153. لم يُجرَّب البناء
- الشاشة الأولى (`ProjectsScreen` في `Projects.kt`): شريط علوي «Marlin» مع أيقونة إعدادات تفتح نافذة فيها رقم الإصدار فقط؛ قسم «ابدأ جديدًا» بزر «لوحة فارغة» يفتح لوحة جديدة مباشرة باسم تلقائي بلا نافذة اسم؛ قسم «الأخيرة» شبكة 3 أعمدة (صورة ثم الاسم ثم التاريخ). ضغطة طويلة على الخانة تفتح «إعادة تسمية» و«نسخ المشروع» و«حذف»
- الحفظ التلقائي كان موجودًا (`Autosave.kt`: بعد 0.5 ثانية من كل تعديل وعند الخروج) ولم يتغير
- الملفات: `Projects.kt` و`app/build.gradle.kts` و`docs`

## الدفعة 0.152 (أدوات، الجزء ب: تعديل «منحنى» بعد الرسم، «حلزون» حي، نافذة «قيم» بنقطة مرجعية وAbsolute؛ فوق 0.151 المرفوعة، بناء #162)
- versionName صار 0.152 (0.151 ب صار رقمًا مستقلًا). لم يُجرَّب البناء
- «منحنى» (Curvature): بعد إنهاء المسار تبقى نقاطه دوائر بيضاء تُسحب فيُعاد رسم المنحنى عبرها (`CurveEdit` و`curveEditHit` و`curveEditDrag` في `Editor.kt`)؛ تختفي عند تغيير الأداة أو تغيّر الشكل بطريقة أخرى. كل سحبة خطوة تراجع
- «حلزون» حي: بعد إضافته مقبض على دائرته الخارجية؛ البعد عن المركز = نصف القطر، والدوران حول المركز يزيد اللفات أو ينقصها (`SpiralEdit` و`spiralHandle` و`spiralDrag`)؛ رسالة «اللفات N، نصف القطر N»
- «قيم» في «تحويل» صارت نافذة جديدة `TransformDialog.kt` لأي تحديد: 9 نقاط مرجعية، و«Absolute» (X وY للنقطة والعرض والارتفاع والزاوية بالقيم الحالية) أو بدونه (تحريك وعرض % وارتفاع % وتدوير)؛ `Editor.transformSelection`. الحقل غير المعدَّل يبقى بقيمته الدقيقة. نافذة "box" القديمة باقية في الكود بلا زر
- `CanvasArea.kt`: `holdGesture` مشتركة للسحب بإصبع والتكبير بإصبعين
- الملفات: `Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`MainActivity.kt` و`TransformDialog.kt` (جديد) و`app/build.gradle.kts` و`docs`

## الدفعة 0.151 (أدوات، الجزء أ: الشرائح تُحفظ وتُحرَّك وتُحجَّم، و«منظور حر» بأربع زوايا؛ فوق 0.150 المرفوعة، بناء #161)
- versionName صار 0.151. لم يُجرَّب البناء
- «شرائح»: تُحفظ مع المشروع (`slices` في `projectToJson` و`slicesFromProject` و`Editor.loadSlices`، في ملف المشروع والحفظ التلقائي)؛ الشريحة المحددة تُسحب من داخلها للتحريك ومن زواياها الأربع للتحجيم (`sliceGrab` و`sliceMoveBy` و`sliceResize`)، وزواياها مرسومة دوائر بيضاء
- «منظور حر» في «تأثير»: أربع زوايا حرة فوق التحديد تُسحب بمعاينة حية (`Editor.startPerspective` و`perspCorners` و`perspectiveDrag`، مصفوفة `setPolyToPoly`)؛ الزاوية التي تطوي الإطار لا تتحرك؛ «تم» يطبّق كخطوة تراجع واحدة، و«إلغاء» يرجع الشكل. الناتج شكل حر بزاوية مربع صفر
- الملفات: `Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`Icons.kt` و`Project.kt` و`Autosave.kt` و`MainActivity.kt` و`app/build.gradle.kts` و`docs`
- باقٍ لـ 0.151 ب: تعديل Curvature، الحلزون الحي، النقطة المرجعية وAbsolute وعرض القيم

## الدفعة 0.150 (استقرار: زوايا التراجع وزاوية العرض وحفظ الإعدادات؛ فوق 0.149 المرفوعة، بناء #160)
- versionName صار 0.150. لم يُجرَّب البناء
- `Editor.kt`: التراجع والإعادة يرجعان زاوية المربع مع كل خطوة (`historyAngles` و`futureAngles` و`anglesFor`) بدل تصفيرها
- «دمج» و«طرح» وبقية Pathfinder و«إزالة المخفي» و«دمج بنفس اللون» و«مسار مركب» وعمليات «مسار» و«تأثير» (`replaceSelected`): الشكل الناتج يبدأ بزاوية صفر
- زاوية العرض تُحفظ مع المشروع (`viewAngle` في `projectToJson` و`viewAngleFromProject`)، في ملف المشروع والحفظ التلقائي، وترجع عند الفتح (`Editor.loadViewAngle`، تنتظر قياس اللوحة إن لزم)
- `UiPrefs.kt`: حجم «سدّ الفجوات» وسماكة حد Live Paint (`keepToolSizes` و`Editor.restoreToolSizes`) واسم ملف التصدير وحجم PNG الحر (`keepExport`) تبقى بعد إغلاق التطبيق
- الملفات: `Editor.kt` و`Project.kt` و`Autosave.kt` و`MainActivity.kt` و`UiPrefs.kt` و`ExportDialog.kt` و`app/build.gradle.kts` و`docs`

## الدفعة 0.149 (أرقام dp في رسم اللوحة والأيقونات والأدلة من `Dimens`، وصف الطبقة أضيق؛ فوق 0.148 المرفوعة، بناء #159)
- versionName صار 0.149. لم يُجرَّب البناء
- `Dimens` جديد: سماكات `strokeMid` (2) و`strokeBold` (3) و`strokeSelect` (1.8)؛ نقاط `markDot` (4) و`markDotMid` (5) و`markDotBig` (6) و`markDotLarge` (7)؛ شرطات `dashLong` (8) و`dashMid` (6) و`dashShort` (4)؛ لمس `hitHandle` (28) و`hitPoint` (22) و`hitCorner` (20) و`hitBoard` (18) و`hitTolerance` (16) و`hitSnap` (12) و`hitGuide` (10) و`hitEnd` (8) و`dragSlop` (6) و`canvasInset` (108)؛ رسم الأيقونات `iconCornerEdge` (7) و`iconCornerArm` (6) و`iconCornerBend` (2.5) و`iconCheck` (2.4) و`rulerText` (9) و`rulerTick` (5)
- `CanvasArea.kt` و`Guides.kt` و`IconButtons.kt` و`SoftUi.kt` وطرف الإسقاط في `LayersPanel.kt` كلها من `Dimens` بالقيم نفسها (المظهر لا يتغير)
- `LayersPanel.kt`: المسافة بين أزرار صف الطبقة وصف المجموعة وصف الشكل pad2 بدل pad4، وخانة نسبة الطبقة بعرض touchNarrow (32) بدل 40، ليتسع الاسم
- شاشة المشاريع: فُحصت، لا أرقام يدوية فيها
- الملفات: `Dimens.kt` و`CanvasArea.kt` و`Guides.kt` و`IconButtons.kt` و`SoftUi.kt` و`LayersPanel.kt` و`app/build.gradle.kts` و`docs`
- باقٍ: لا شيء من أرقام dp في هذه الملفات

## الدفعة 0.148 (أرقام dp في المكوّنات المشتركة من `Dimens`؛ فوق 0.147 المرفوعة، بناء #158)
- versionName صار 0.148. لم يُجرَّب البناء
- `Dimens` جديد: `rim` (1.5) و`radiusDialog` (28) و`dialogMax` (420) و`popupMax` (280) و`popupMaxHeight` (520) و`menuWidth` (220) و`elevation` (10) و`elevationMenu` (14) و`elevationDialog` (18) و`fieldTall` (56) و`topRoomy` (336)
- من `Dimens` الآن: `SoftUi.kt` و`Soft.kt` و`IconButtons.kt` و`Glass.kt` و`CornerPanel.kt` و`ColorDock.kt` و`AppearanceDialog.kt` و`TopBar.kt` و`ToolsMenu.kt`. فرق صغير: خط حقل `CornerPanel` صار textBody (14) بدل 16، ونصف قطر حد حقل `AppearanceDialog` صار 12 بدل 10
- باقٍ عمدًا: رسم أيقونة الزاوية في `IconButtons.kt` (7 و6 و2.5) وسمك علامة الاختيار 2.4 في `SoftUi.kt` وأرقام الرسم في `Guides.kt`
- الملفات: `Dimens.kt` و`SoftUi.kt` و`Soft.kt` و`IconButtons.kt` و`Glass.kt` و`CornerPanel.kt` و`ColorDock.kt` و`AppearanceDialog.kt` و`TopBar.kt` و`ToolsMenu.kt` و`app/build.gradle.kts` و`docs`
- مؤجل: `CanvasArea.kt` (49 رقمًا، رسم المقابض والتحديد)

## الدفعة 0.147 (أرقام dp الباقية في شاشة المشاريع والألوان والشريط الجانبي من `Dimens`؛ فوق 0.146 المرفوعة، بناء #157)
- versionName صار 0.147. لم يُجرَّب البناء
- `Dimens` جديد: `radiusCard` (22) و`radiusTile` (14) و`thumbBig` (64) و`contentMax` (640) و`pickerSize` (220) و`railTop` (50) و`railTopCompact` (46) و`sliderTrack` (116) و`sliderTrackCompact` (84) و`hairline` (1)
- `Projects.kt` و`ColorPicker.kt` و`ToolRail.kt` و`SideSliders.kt` و`ColorDialog.kt`: لا أرقام dp يدوية؛ فاصل 20 صار pad16، وأيقونتا 18 و24 في شاشة المشاريع صارتا iconInline وiconLarge، ودائرة القطارة الداخلية 10
- الملفات: `Dimens.kt` و`Projects.kt` و`ColorPicker.kt` و`ToolRail.kt` و`SideSliders.kt` و`ColorDialog.kt` و`app/build.gradle.kts` و`docs`
- مؤجل: `CanvasArea.kt` (رسم المقابض والتحديد) و`SoftUi.kt` و`IconButtons.kt` و`Soft.kt` و`Guides.kt` و`Glass.kt`

## الدفعة 0.146 (مقابض الزوايا مثلثات بزاوية الشكل نفسها؛ فوق 0.145 المرفوعة، بناء #156)
- versionName صار 0.146. لم يُجرَّب البناء
- المقبض الدائري صار مثلثًا ناعمًا: رأسه نحو زاوية الشكل وضلعاه على ضلعَي الزاوية، فيفتح بزاوية الشكل الحقيقية (90° للمربع، أوسع للخماسي)؛ الرؤوس مدوّرة (`cornerWedgePath` في `CornerHandles.kt`)
- `CornerHandle` فيه `u` و`v` (اتجاها الضلعين)؛ الرسم في `CanvasArea.kt`: أبيض بحد ملوّن وظل، النشط ممتلئ، المُطفأ باهت. موضع المقبض ومنطقة اللمس والسحب كما كانت
- الملفات: `CornerHandles.kt` و`CanvasArea.kt` و`app/build.gradle.kts` و`docs`

## الدفعة 0.145 (حذف الكود غير المستعمل وبقية dp في لوحة الطبقات؛ فوق 0.144 المرفوعة، بناء #155)
- versionName صار 0.145. لم يُجرَّب البناء
- حُذف: `Editor.cycleStyle` (لا استعمال)، و`livePaintRegions` القديمة في `StrokeArt.kt` مع `opOf` و`solid` و`MAX_PIECES` (لا يستعملها غيرها)، ووسيط `context` من `fileEntries` و`sections` (و`val context` في `ToolsMenu`)
- `Dimens`: `radiusPanel` (26) و`panelWidth` (300) و`panelWidthPhone` (290) و`radiusChip` (18)؛ `LayersPanel.kt` يستعملها مع pad4 وpad8 بدل أرقام dp
- الملفات: `StrokeArt.kt` و`Editor.kt` و`Bars.kt` و`ToolsMenu.kt` و`Dimens.kt` و`LayersPanel.kt` و`app/build.gradle.kts` و`docs`
- يدويًا: احذف `LayersDialog.kt` (فارغ)

## الدفعة 0.144 (حفظ زاوية المربع، وصف الطبقة أوسع للاسم، وتنظيف dp في اللوحات؛ فوق 0.143 المرفوعة، بناء #154)
- versionName صار 0.144. لم يُجرَّب البناء
- حفظ زاوية المربع: حقل اختياري `boxAngles` (معرّف الشكل: درجات) في `projectToJson` (وسيط جديد `boxAngles`) و`boxAnglesFromProject` في `Project.kt`؛ يُكتب في الحفظ التلقائي (`Autosave.kt`، وتدخل `snapshotFlow`) وفي «حفظ المشروع» ويُقرأ عند فتح المشروع وعند الاستعادة (`Editor.loadBoxAngles`، ويُصفَّر في `loadProject`)؛ تُسقَط المعرّفات التي لا شكل لها
- قيد: الـ undo والـ redo ما زالا يصفّران الزاوية؛ وأي عملية تغيّر الشكل تُبقي الزاوية القديمة
- صف الطبقة (`LayersPanel.kt`): السهم والقفل والعين بعرض `Dimens.touchNarrow` (32) وارتفاع touch (40) ليبقى مكان للاسم
- `Dimens`: `touchNarrow` و`thumb` و`thumbSmall` و`radiusRow` و`radiusThumb`؛ في `LayersPanel.kt` صارت الصور المصغّرة والأنصاف الأقطار والأيقونات (18dp إلى `iconInline`) منها
- الملفات: `Project.kt` و`Editor.kt` و`Autosave.kt` و`MainActivity.kt` و`Dimens.kt` و`LayersPanel.kt` و`app/build.gradle.kts` و`docs`
- مؤجل: بقية أرقام dp (فواصل 20/24، لوحات أخرى)، عروض اللوحة 290/300

## الدفعة 0.143 (تسمية الأبعاد للشكل المدوَّر، وتنظيف أرقام dp؛ فوق 0.142 المرفوعة، بناء #153)
- versionName صار 0.143. لم يُجرَّب البناء
- `DimensionLabel.kt`: لشكل واحد مدوَّر يقيس بـ `Editor.transformBox()` (إطاره) ويضع التسمية تحت زوايا `Editor.boxCorners()` المدوَّرة، بدل المربع الأفقي
- `Dimens.radiusBar` (20dp) جديد؛ `SelectionShortcuts.kt` يستعمل pad24 وpad4 وradiusBar بدل 28 وَ6 وَ20
- `DimensionLabel.kt`: pad8 وpad12 بدل 8 وَ14
- `CanvasArea.kt`: دوائر أداة الزاوية (pad8) ودائرة التحديد (pad12) ومربع المرساة (pad8) وسمك حدودها من `Dimens`
- الملفات: `DimensionLabel.kt` و`SelectionShortcuts.kt` و`Dimens.kt` و`CanvasArea.kt` و`app/build.gradle.kts` و`docs`
- مؤجل: صور مصغّرة 28/32 وفواصل 20/24 في اللوحات، حفظ زاوية المربع مع المشروع، ازدحام أزرار صف LayersPanel

## الدفعة 0.142 (مقبض التدوير يتجنب الشريط السفلي، و«سمك الحد» للتعبئة مع الحدود؛ فوق 0.141 المرفوعة، بناء #152)
- versionName صار 0.142. لم يُجرَّب البناء
- `Editor.bottomInset` (ارتفاع الشريط السفلي بالبكسل، يضبطه `MainActivity` من `onSizeChanged` للـ BottomDock)؛ `Editor.rotTop(rotatePx)`: إن كان القوس عند الركن الأيمن السفلي سيقع تحت الشريط انتقل إلى الركن الأيمن العلوي (`ftPoint(..., rotTop)` والقوس يُرسم معكوسًا رأسيًا في `drawFreeTransform`)
- القرار يُثبَّت أثناء السحب (`beginFreeTransform(h, rotatePx)` تثبّته و`endFreeTransform()` تحرّره) كي لا يقفز المقبض والمربع يدور؛ `freeTransformMatrix` فيه وسيط `rotTop` لزاوية البداية
- «سمك الحد»: صار يظهر لكل شكل له حد (فارغ، أو بتعبئة وطبقة حد في `appearance`) عبر `Editor.hasBorder`؛ زر «حد داخلي/وسط/خارجي» يبقى للفارغ فقط
- الملفات: `FreeTransform.kt` و`Editor.kt` و`CanvasArea.kt` و`MainActivity.kt` و`Bars.kt` و`app/build.gradle.kts` و`docs`
- مؤجل: بقايا أرقام dp ثابتة (إلى 0.143)

## الدفعة 0.141 (مقابض الزوايا الحية ناعمة؛ فوق 0.140 المرفوعة، بناء #151)
- versionName صار 0.141. لم يُجرَّب البناء
- مقابض الزوايا (Tool.Select، حلقة `cornerHandlesFor` في `CanvasArea.kt`): قرص أبيض بحد ملوّن رفيع وظل خفيف بنسق مربع الإحاطة، بدل الدائرة الملوّنة المصمتة
- النشط أو في مجموعة الزوايا: أكبر وممتلئ لونًا بحد أبيض؛ الزاوية المطفأة (`cornersOff`): قرص أبيض بحد باهت
- الأحجام من `Dimens` (pad8 وpad12 وpad2) بدل 8/10/2 dp
- الملفات: `CanvasArea.kt` و`app/build.gradle.kts` و`docs`
- مؤجل: مقبض التدوير لا يختبئ تحت الشريط السفلي (يحتاج أن يعرف `Editor` ارتفاع الشريط)

## الدفعة 0.140 (مربع الإحاطة يدور مع الشكل، ومقبض تدوير قوس عند الركن الأيمن السفلي؛ فوق 0.139 المرفوعة، بناء #150 أخضر)
- versionName صار 0.140. لم يُجرَّب البناء
- المربع يدور مع الشكل: `Editor.boxAngle` (زاوية لكل شكل في `boxAngles`، للجلسة فقط) و`transformBox()` يقيس المربع في الإطار المدوَّر؛ يُرسم بـ `rotate` في `drawFreeTransform`؛ المقابض والـ hit والتحجيم والتمديد والميل كلها في الإطار المدوَّر (`turnPoint` و`turnedMatrix` في `FreeTransform.kt`)
- مقبض التدوير: قوس زاوية قائمة بحافة دائرية خارج الركن الأيمن السفلي (`FtHandle.Rot` عند right+g وbottom+g؛ g = pad24)، بدل الدائرة السفلية
- تتحدث الزاوية بالتدوير من المقبض، ومن «اسحب في أي مكان لتدوير التحديد»، ومن «تدوير» (نافذة وزرّا ±90°)؛ القلب يعكسها؛ الـ undo والـ redo يصفّرانها؛ شكلان أو أكثر: المربع أفقي
- ميزة: رسالة «الزاوية N°» أثناء التدوير؛ مع «نسبة» يلصق الزاوية الكلية بمضاعفات 15° (لا الفرق فقط)
- `SelectionShortcuts.kt`: يتبع زوايا المربع المدوَّر (`Editor.boxCorners`)
- الملفات: `FreeTransform.kt` و`Editor.kt` و`CanvasArea.kt` و`SelectionShortcuts.kt` و`app/build.gradle.kts` و`docs`
- حدود: الزاوية لا تُحفظ مع المشروع؛ أي عملية أخرى تغيّر الشكل (دمج، مسار) تُبقي الزاوية القديمة والمربع يظل يحيط بالشكل لكنه قد لا يلاصقه؛ `DimensionLabel` ما زال يقيس بالمربع الأفقي؛ رقم 36 صار `Dimens.pad24` (24dp على كل ضلع)

## الدفعة 0.139 (مقابض الزوايا منفصلة، تعبئة/فارغ، سمك الحد؛ فوق 0.138 المؤكَّدة)
- versionName صار 0.139. لم يُجرَّب البناء
- مقابض الزوايا: مطفأة افتراضيًا (`cornerHandlesOn = false`) وتخص الشكل الذي فُعّلت له (`cornerHandlesShown`)؛ تنطفئ عند تحديد شكل آخر. زر «مقابض الزوايا» في قائمة «تحويل» (للشكل الواحد غير الخط) وما زال في «عرض»
- «تعبئة» في قائمة «نمط» صار تبديلًا بعلامة ✓ (`toggleFill`): تعبئة أو فارغ (حد وسط)
- للشكل الفارغ فقط: «حد داخلي/وسط/خارجي» (`cycleBorderPosition`) و«سمك الحد» (نافذة رقم بمعاينة حية: `previewBorderWidth` و`endBorderPreview`، خطوة تراجع واحدة؛ من 0.5 إلى 200). السمك يُحفظ في `appearance` (حد واحد أو أكثر كلها بالسمك نفسه)
- `cycleStyle` القديم بقي في `Editor.kt` بلا استعمال
- الملفات: `Editor.kt` و`CornerPanel.kt` و`Bars.kt` و`Icons.kt` و`MainActivity.kt` و`app/build.gradle.kts` و`docs`
- حدود: الشكل الذي له تعبئة وحدود معًا في «مظهر» لا يظهر له «سمك الحد» (يُضبط من «مظهر»)؛ التبديل إلى «تعبئة» يمسح «مظهر» الخاص بالشكل كما كان الزر القديم

## الدفعة 0.138 (مربع الإحاطة بنسق كانفا والشريط السفلي في 4 تبويبات؛ فوق 0.137، بناء #148 أخضر)
- versionName صار 0.138. لم يُجرَّب البناء
- مربع الإحاطة (`drawFreeTransform` في `FreeTransform.kt`): خط رفيع بلون واحد؛ مقابض الزوايا دوائر بيضاء بحد ملوّن وظل خفيف؛ مقابض الأضلاع كبسولات بيضاء صغيرة (أفقية للأعلى والأسفل، عمودية لليمين واليسار)؛ مقبض التدوير دائرة تحت الشكل بسهم دوران بدل الدائرة العلوية بخط
- مقبض التدوير صار تحت المربع: `ftPoint` (Rot = أسفل الحافة السفلية + المسافة)؛ منطق السحب والتدوير لم يتغير؛ رسالة التحويل الحر تقول «الدائرة السفلية»
- `SelectionShortcuts.kt`: شريط الاختصارات يبدأ تحت مقبض التدوير (touchBig + pad8)، وفوق المربع عند ضيق المكان بلا حجز مكان للمقبض
- الشريط السفلي (`MainBar` في `Bars.kt`): «بحث» ثابت وأربعة تبويبات: «ملف» (ملف، رمز)، «عرض» (عرض، نافذة)، «طبقات» (طبقات)، «ألوان» (إعادة تلوين)؛ كل التبويبات تبقى مركّبة (`dockKept` صار internal) ليجد البحث عن الأوامر أزرارها
- الملفات: `FreeTransform.kt` و`SelectionShortcuts.kt` و`Bars.kt` و`BottomDock.kt` و`Editor.kt` (رسالة فقط) و`app/build.gradle.kts` و`docs`
- حدود: مقبض التدوير تحت المربع قد يختبئ تحت الشريط السفلي إذا كان الشكل قرب الحافة السفلية؛ بقيت أرقام dp ثابتة في رسم المقابض بالقياس إلى اللوحة (36 للتدوير) وفي `SelectionShortcuts` (28)

## الدفعة 0.137 (توحيد الأزرار والأيقونات؛ فوق 0.136، بناء #147 أخضر)
- versionName صار 0.137. لم يُجرَّب البناء
- أحجام الأزرار من `Dimens` فقط: 28 و34 و36 و38 و40 تصير `touch` (40)، و44 تصير `touchBig` (48) أو `layerRow` (48)؛ أحجام الأيقونات 14 و20 و22 تصير `iconSmall` و`icon` و`iconLarge`؛ ارتفاع الحقول 36 يصير `touch`
- أزرار صف الطبقات (قفل وعين ونسبة وسهم) كلها `touch` × `touch`
- التلميح: تلميح الأداة يظهر مرة واحدة لكل نص؛ الملاحظة والرسالة تظهران دائمًا
- هامش الشريط السفلي بالقياس: الشريط الجانبي والمنزلقان يرتفعان بارتفاع `dockH` المقيس + `pad4` (قبل أول قياس: 46/50)
- `CornerPanel` يأخذ `top` (= `topGap`) بدل 70 ثابتة، و`underTop` يحسب منه بدل 74
- شريط العرض كان يظهر عند الحاجة فقط (عند تغيير العرض)، ولوحة الزوايا عند اختيار زاوية فقط: لا تغيير
- حدود: بقيت صور مصغّرة وفواصل وأنصاف أقطار بأرقام ثابتة (28 و32 و20 و24)؛ تجميع الشريط السفلي في 4 تبويبات للدفعة القادمة

## الدفعة 0.136 (ترتيب الواجهة: سلّم المسافات والخطوط والقياس؛ فوق 0.135، بناء #146 أخضر)
- versionName صار 0.136. لم يُجرَّب البناء
- `Dimens.kt`: سلّم مسافات من ست قيم (`pad2` و`pad4` و`pad8` و`pad12` و`pad16` و`pad24`) وسلّم خطوط من خمس (`textValue` 10 و`textRead` 12 و`textBody` 14 و`textTitle` 18 و`textHead` 24)
- كل `padding` و`spacedBy` و`PaddingValues` في كل الملفات صارت من السلّم (نحو 200 قيمة؛ التقريب: 3 و5 إلى 4، و6 إلى 10 إلى 8، و11 إلى 14 إلى 12، و15 إلى 20 إلى 16، و22 و28 إلى 24). القيم الأكبر من 28 والأحجام (أيقونات وأزرار وأنصاف أقطار) لم تُمَس
- كل `fontSize` رقمي صار من سلّم الخطوط (نحو 97 موضعًا؛ 10 و11 إلى `textValue`، و13 إلى 15 إلى `textBody`، و18 و19 إلى `textTitle`، و24 و28 إلى `textHead`)
- الشريط الجانبي والمنزلقان ورسالة التلميح وشريط العرض تنزل تحت الشريط العلوي بارتفاعه المقيس (`topGap` في `MainActivity.kt`) بدل 44/46/50/54 ثابتة؛ قبل أول قياس تبقى القيم القديمة
- الملفات: نحو 40 ملفًا (كلها تغيير أرقام فقط) و`Dimens.kt` و`MainActivity.kt` و`app/build.gradle.kts` و`docs`
- حدود: بقي نحو 300 `dp` ثابتة لأحجام الأزرار والأيقونات (28 و34 و36 و38 و44…) وللأنصاف الأقطار، وتوحيدها دفعة قادمة؛ الشريط السفلي ما زال بهامش ثابت (46/50)؛ لم تُقلَّل العناصر الظاهرة بعد (اقتراح 3 و4)

## الدفعة 0.135 (Slice وPerspective؛ فوق 0.134، بناء #145 أخضر)
- versionName صار 0.135. لم يُجرَّب البناء
- «منظور (Perspective)» في قائمة «تأثير»: أربع قيم % (تضييق الحافة العلوية والسفلية واليسرى واليمنى، من -45 إلى 45) تُحرّك زوايا صندوق الرسم إلى رباعي، وتُحوَّل النقاط والمقابض بتحويل منظوري حقيقي (`perspective` في `Distort.kt`). معاينة حية عبر `EffectDialog` نفسه، وخطوة تراجع واحدة. المقاطع تُقسَّم قبل التحويل لتنحني الأضلاع
- أداة «شرائح» (Slice) في مجموعة «تعديل»: اسحب على اللوحة لرسم منطقة تصدير، المس منطقة لتحديدها. أزرار: «تصدير الشرائح»، «حذف الشريحة»، «مسح الكل»، «تم». التصدير يحفظ كل شريحة PNG شفافًا باسم `Marlin-logo-slice-N.png` في `Download/Marlin` بحجم الشريحة × مضاعف (1 – 8، افتراضيًا 2)، حتى 4096 بكسل (`exportSlices` في `Export.kt`)
- الملفات: `Slices.kt` (جديد) و`Model.kt` و`Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`BottomDock.kt` و`ToolRail.kt` و`Icons.kt` و`MainActivity.kt` و`Export.kt` و`Distort.kt` و`app/build.gradle.kts`
- حدود: الشرائح لا تُحفظ مع المشروع وتزول عند إغلاق التطبيق؛ لا تراجع لها؛ لا تحريك ولا تحجيم بعد الرسم؛ المنظور بأربع حواف لا بأربع زوايا حرة، وبلا شبكة ولا أداة سحب

## الدفعة 0.134 (إضافات التصدير؛ فوق 0.133، بناء #144 أخضر)
- versionName صار 0.134. لم يُجرَّب البناء
- نافذة «تصدير»: خانات PNG وJPG وWebP (تعمل على كل عرض مختار)، وحقل «حجم حر (16–4096)» يُضاف إلى 256 / 512 / 1024 / 2048. JPG دائمًا على خلفية بيضاء (جودة 95)؛ WebP بلا فقد ويحترم الشفافية
- حقل «اسم الملف» (الافتراضي `Marlin-logo`): تُحذف منه الرموز الممنوعة `\ / : * ? " < > |` ويُقصّ إلى 80 حرفًا؛ الفارغ يرجع للافتراضي. يسري على كل الصيغ والقوالب
- خيار «المحدد فقط» (يظهر مع وجود تحديد): يصدّر الأشكال المحددة وحدها، وتبقى اللوحة أو «قص حول الرسم» كما اخترت
- «ملف» ← «صورة مرجعية من PDF»: الصفحة الأولى فقط، بأطول ضلع 2048، على أبيض، صورة نقطية خلف الرسم (`importPdfReference` في `Reference.kt` عبر `PdfRenderer`)؛ لا تُصدَّر. الحد 30 ميجابايت
- الملفات: `Export.kt` و`ExportDialog.kt` و`Reference.kt` و`Bars.kt` و`MainActivity.kt` و`app/build.gradle.kts`
- حدود: الحفظ باسم موجود في `Download/Marlin` لا يستبدل الملف بالضرورة (قد يتكرر الاسم)؛ استيراد PDF متجهًا لم يُنجز؛ PDF صفحة واحدة فقط؛ الاسم وحجم الحر يُنسيان عند إغلاق النافذة

## الدفعة 0.133 (العرض والمظهر؛ فوق 0.132، بناء #141 أخضر)
- versionName صار 0.133. لم يُجرَّب البناء
- Pathfinder (`Editor.combine`) يحتفظ بالظل والتوهج والمزج (`shadows` و`mix`) للشكل الذي يأخذ منه الطلاء (الأول)؛ قطع «تقسيم» بلا ظل. كذلك `trimShapes` و`mergeShapes` في `Pathfinder.kt`
- القطارة تلتقط لونًا من الصورة المرجعية: اضغط القطارة ثم المس مكانًا فيه الصورة بلا شكل (`Reference.colorAt` و`Editor.referenceSampler`)؛ يُطبَّق لونًا مسطحًا على المحدد ويمسح تدرجه ومظهره المتعدد. الشكل يسبق الصورة إن تحتها شكل
- «تدوير العرض إلى التحديد» (عرض): يدير العرض فيصير أطول ضلع مستقيم في أول شكل محدد أفقيًا (`longestEdgeAngle` في `ViewTurn.kt` الجديد). الدائرة بلا ضلع مستقيم فتعطي رسالة
- تبيّن بالكود أن blur الخلفية الحقيقي موجود (`Glass.kt` بـ `BlurEffect`) وأن docs القديمة تقول مؤجل
- الملفات: `ViewTurn.kt` (جديد) و`Editor.kt` و`Pathfinder.kt` و`Reference.kt` و`Bars.kt` و`Icons.kt` و`MainActivity.kt` و`app/build.gradle.kts`
- حدود: حفظ زاوية العرض في المشروع لم يُنجز (العرض يُلاءَم عند الفتح فتعود الزاوية 0)؛ المسطرة والأدلة تختفي مع العرض المائل؛ التقاط الصورة لون واحد لا مظهر كامل

## الدفعة 0.132 (تحسينات البنّاء؛ فوق 0.131، بناء #140)
- versionName صار 0.132. لم يُجرَّب البناء
- رُفع حد البنّاء إلى 24 شكلًا (`BUILD_MAX_SHAPES`) و500 منطقة (`BUILD_MAX_REGIONS`، خاص بـ `Builder.kt`)؛ يسري على Live Paint أيضًا لأنه يستعمل `startBuild`
- معاينة حية أثناء السحب في البنّاء: دمج = يظهر الناتج الموحّد (`previewGrow`، بلا حد للقطع منذ 0.156)، تلوين = القطعة باللون المختار، حذف = قطعة باهتة بإطار أحمر متقطع. الناتج يُحسب عند إضافة قطعة جديدة فقط (`Editor.buildPreview`)
- معاينة حية لسدّ الفجوات: نافذة «gaps» تعرض الأجزاء التي سيجدها البنّاء بالحجم المكتوب (`Editor.previewGapSize` و`buildTrial`)، وتعمل فقط داخل جلسة بنّاء لم يُعدَّل فيها شيء
- الملفات: `Builder.kt` و`Editor.kt` و`CanvasArea.kt` و`MainActivity.kt` و`app/build.gradle.kts`
- حدود: لا معاينة لحدود Live Paint (لم تُنجز)؛ معاينة الدمج تتوقف فوق 60 قطعة في السحبة الواحدة؛ نافذة سدّ الفجوات من شريط Live Paint لا تعرض معاينة (لا جلسة بنّاء)؛ الحجم يُنسى عند إغلاق التطبيق

## الدفعة 0.131 (Live Paint كامل؛ فوق 0.130، بناء #139 أخضر)
- versionName صار 0.131. لم يُجرَّب البناء
- أداة جديدة «سطل Live Paint» (تعديل ← أخرى؛ `Tool.LivePaint`): لمسة تلوّن منطقة أو حدًّا دون الدخول إلى المجموعة. اللون من دوائر البنّاء نفسها (`buildColor`). السحب بإصبع يحرّك اللوحة، وإصبعان يكبّران
- أوضاعها: «تلوين المناطق» و«تلوين الحدود» و«محو الحد». الحد شكل مملوء باسم «حد Live Paint» داخل المجموعة فوق المناطق، بسماكة «سماكة الحد» (1 إلى 60؛ الأول 4). لمس حد ملوّن في وضع الحدود يستبدله
- حدّ بين منطقتين = الشريط المشترك بينهما؛ حدّ منطقة وحدها = شريط خارجها الذي لا تلمسه مناطق أخرى
- «تقسيم المحدد» (زر في شريط الأداة، وما زال «مسار ← Live Paint»): صار يبني المناطق بمحرك البنّاء (`startBuild`) فيشمل الفراغات المغلقة بين الأشكال، وتبدأ بلا لون (شفافة وتُلمس). الخطوط والأشكال ذات الحد فقط تصير أشرطة تُسوّر المناطق. «سدّ الفجوات» في الشريط يغلق الفتحات الصغيرة بنفس حجم البنّاء
- الملفات: `LivePaint.kt` (جديد: `livePaintFaces` و`lpSource` و`lpEdgeAt` و`lpBand`)، `Editor.kt` (`livePaint` و`livePaintTap` و`lpMode` و`lpWidth`)، `Model.kt` و`Bars.kt` و`CanvasArea.kt` و`BottomDock.kt` و`ToolRail.kt` و`Icons.kt` و`MainActivity.kt` (نافذة «lpwidth» وتلميح)
- حدود: لا إعادة تقسيم حية عند تحريك الأشكال؛ حد المنطقة الوحدها يلوّن محيطها الخارجي كله؛ الحدود المرسومة فوق الأشكال ذات المظهر المتعدد تُؤخذ بأول حد؛ حد 250 منطقة باقٍ؛ `livePaintRegions` القديمة بقيت في `StrokeArt.kt` دون استعمال

## الدفعة 0.130 (سدّ الفجوات في البنّاء؛ فوق 0.129، بناء #138 أخضر)
- versionName صار 0.130. لم يُجرَّب البناء
- البنّاء: زر «سدّ الفجوات» في الصف الثاني، يفتح نافذة بحجم أكبر فتحة تُسدّ (0 = إيقاف، حتى 60؛ الأول 8). الأشكال تُوسَّع بنصف الحجم، فما انغلق صار فراغًا يُعامَل جزءًا (يُحذف أو يُلوَّن أو يُدمج) ثم يعود إلى حدوده الحقيقية
- تغيير الحجم أثناء الجلسة يعيد إيجاد الأجزاء إن لم يُعدَّل شيء؛ وإلا تظهر رسالة «اضغط «تم» أو «إلغاء» أولًا»
- الفراغات المغلقة أصلًا تبقى كما كانت؛ الصغيرة جدًا تبقى أيضًا
- الملفات: `Builder.kt` (`closedGaps`، `startBuild(..., gapSize)`) و`Editor.kt` (`gapSize`، `changeGapSize`) و`Bars.kt` و`MainActivity.kt` (نافذة «gaps» وتلميح)
- حدود: الحجم يُنسى عند إغلاق التطبيق؛ (حُدّثت في 0.132: معاينة الفتحة موجودة، والحدّان 24 و500)

## الدفعة 0.129 (كل مربع وكل شكل وحده؛ فوق 0.128، بناء #137 أخضر)
- versionName صار 0.129. لم يُجرَّب البناء
- «مربعات»: زر «كل مربع وحده». عند «تم» يصير كل مربع شكلًا مستقلًا (كان المتجاورة تندمج)، ويعود إلى أداة «تحديد»؛ المس أي مربع واسحب زواياه وحده
- «بورد»: زر «كل شكل وحده». عند «إنهاء» أو «إغلاق» يُحدَّد الشكل الجديد وحده ويعود إلى «تحديد» ليسحب زواياه
- الزر مطفأ افتراضيًا وفي شريط الأداة فقط، فلا شيء جديد على اللوحة. يُنسى عند إغلاق التطبيق (`Editor.soloPick`)
- الملفات: `Editor.kt` و`Bars.kt`
- حدود: لا يُحفظ الاختيار على الجهاز؛ المسار المفتوح في «بورد» يبقى كما كان

## الدفعة 0.128 (فحص الأدوات المتقدمة؛ فوق 0.127، بناء #136 أخضر)
- versionName صار 0.128. لم يُجرَّب البناء
- نتيجة الفحص: Convert Anchor كان لنقطة واحدة؛ لا أداة Gradient مستقلة؛ لا Slice (سكين يقص فقط)؛ لا شبكة Perspective («مغلف» نمط 4 فقط)
- «نقاط» ← «نقطة ناعمة/حادة» تعمل الآن على كل النقاط المحددة في «عدة نقاط» (الاسم يحمل العدد). كلها ناعمة ← تصير حادة، وإلا تصير كلها ناعمة (`Editor.toggleSmooth`)
- «زوايا» وزوايا التحديد: سحب زاوية من مجموعة محددة (زر «عدة زوايا») يغيّر كل زوايا المجموعة بنفس المقدار (`dragCornerHandle` و`dragCorner`)
- أداة «تدرج» جديدة (الشريط الجانبي ← «تعديل»): المس شكلًا ثم اسحب؛ اتجاه السحب يصير زاوية التدرج. شكل بلا تدرج يأخذ لونه إلى الأبيض (أو الأسود للون الفاتح). أزرار «خطي» و«دائري» و«إزالة التدرج». معاينة خط السحب
- الملفات: `Model.kt` و`Editor.kt` و`Bars.kt` و`BottomDock.kt` و`CanvasArea.kt` و`MainActivity.kt` و`ToolRail.kt` و`Icons.kt`
- حدود: التدرج يغطي حدود الشكل (طول السحب لا يغيّر شيئًا، الاتجاه فقط)؛ يمسح المظهر المتعدد للشكل كما تفعل نافذة «اللون»؛ Slice وPerspective مؤجلان
- الباقي: Puppet Warp، Slice وPerspective، ثم النشر

## الدفعة 0.127 (خطوط متغيرة وتحميل قوالب من الإنترنت؛ فوق 0.126، بناء #135 أخضر)
- versionName صار 0.127. لم يُجرَّب البناء
- خطوط متغيرة: عند اختيار خط من ملف فيه جدول `fvar` تظهر في نافذة «نص» خانة لكل محور (wght وwdth وغيرهما) بمداه؛ القيم تُطبَّق عبر `Typeface.Builder.setFontVariationSettings`؛ محاور الخط تُقرأ في `fontAxes` (`Fonts.kt`، تدعم TTC)
- «ملف» ← «قوالب من Google»: يفتح المتصفح ببحث عن قوالب موك أب SVG مجانية. لا قوالب مدمجة
- «ملف» ← «استيراد SVG من رابط»: يحمّل ملف SVG من رابط https مباشر (حتى 5 ميغابايت) ويستورده كالمعتاد. أُضيف إذن `INTERNET` في `AndroidManifest.xml`
- الملفات: `Fonts.kt` و`TextDialog.kt` و`Bars.kt` و`MainActivity.kt` (`downloadSvg`) و`AndroidManifest.xml`
- حدود: الخط المتغير يبقى بقيم المحاور عند الإدراج فقط (لا تعديل حي)؛ الرابط يجب أن يؤدي مباشرة إلى ملف SVG لا إلى صفحة؛ لا خطوط متغيرة للنظام

## الدفعة 0.126 (تحسين EPS وفرشاة من ملف SVG؛ فوق 0.125، بناء #134 أخضر)
- versionName صار 0.126. لم يُجرَّب البناء
- EPS (`Eps.kt`): كل طبقات التعبئة والحدود (كان الأول فقط)؛ التدرج الخطي والدائري بكل نقاطه (`shfill` من PostScript Level 3)؛ الحد الداخلي والخارجي؛ نهايات الحد وزواياه والشرطات؛ لا شفافية في EPS فتُمزج الألوان مع الأبيض؛ الشرطة والفراغ يُرسمان
- «ملف» ← «فرشاة من ملف SVG»: تحدد مسارًا ثم تختار ملف SVG، فيصير كل رسمه نمطًا واحدًا (بلون أول شكل) بحجم 8% من اللوحة أمام المسار، وتفتح نافذة «فرشاة على مسار»
- الكود: `Editor.importBrushSvg`، `brushSvgLauncher` في `MainActivity.kt`، `FileActions.onBrushSvg` و`fileEntries` في `Bars.kt`
- حدود: EPS يتجاهل النقش (يأخذ لونه) ولا يدعم الأقنعة الشفافة؛ الفرشاة من الملف بلون واحد؛ إن أُلغيت النافذة يبقى النمط شكلًا في الرسم (يزول بالتراجع)

## الدفعة 0.125 (استيراد النص والأقنعة وCSS في SVG؛ فوق 0.124، بناء #133 أخضر)
- versionName صار 0.125. لم يُجرَّب البناء
- ملف ← استيراد SVG: `<text>` و`<tspan>` يتحولان إلى أشكال (محيط الحروف) بالتعبئة والحد؛ يدعم `x` و`y` و`dx` و`dy` و`font-size` و`font-family` (serif وmonospace وإلا sans) و`font-weight` و`font-style` و`text-anchor`
- `clip-path` يقص الأشكال المعبأة (اتحاد عناصر `<clipPath>`، مع `use` والتحويل وclip-rule)، وعلى المجموعة يرثه أبناؤها
- `mask` يُقرَّب كقص بالأشكال الفاتحة فيه (إضاءة ≥ 0.5)؛ لا تدرج شفافية ولا `maskUnits`
- `<style>`: محددات الوسم و`.class` و`#id` ومركّباتها وقوائم الفاصلة، بترتيب الخصوصية؛ `style` المضمّن يغلب؛ تُتجاهل المحددات المركبة (مسافة، `>`، `:`، `[`) و`@media`
- التعديل في `SvgImport.kt` (`textShapes` و`clipRegion` و`applyCss` و`emit`) ورسالة `Editor.importSvg`
- حدود: لا `letter-spacing` ولا تدوير حروف ولا `textPath` ولا `text-decoration`؛ الخط من خطوط النظام الثلاثة؛ قص خط بلا تعبئة لا يُطبَّق؛ الصور والمرشحات لا تُستورد

## الدفعة 0.124 (مشاركة SVG وPDF؛ فوق 0.123، بناء #132 أخضر)
- versionName صار 0.124. لم يُجرَّب البناء
- «ملف» ← «مشاركة» تفتح نافذة بثلاث صيغ: PNG وSVG وPDF
- SVG من buildSvg مقصوصًا على الرسم؛ PDF صفحة واحدة متجهية مقصوصة (writeShareablePdf)؛ الملفان عبر FileProvider من الذاكرة المؤقتة
- Share.kt وExport.kt وBars.kt وMainActivity.kt

## الدفعة 0.123 (استيراد SVG أوسع؛ فوق 0.122، بناء #131 أخضر)
- versionName صار 0.123. لم يُجرَّب البناء
- ملف ← استيراد SVG: التدرج الخطي والدائري على التعبئة يُستورد بكل نقاطه وشفافية النقاط (`stop-opacity`) واتجاه التدرج (مع `gradientTransform`)؛ كان يصير لونًا واحدًا
- `<use>` و`<symbol>` يُستوردان (مع `x` و`y` والتحويل والتوريث، حتى 8 مستويات)؛ كانا يُتجاهلان
- التعديل في `SvgImport.kt` (`gradientFor` و`gradientStops` و`idIndex`) ورسالة `Editor.importSvg`
- حدود: تدرج الحد يبقى لونه الأول؛ التدرج يغطي حدود الشكل لا إحداثيات SVG الأصلية (`userSpaceOnUse` يُقرَّب)؛ النص والصور والأقنعة والقص والمرشحات لا تُستورد؛ لا `<style>` (CSS)
- الباقي: استيراد النص والأقنعة وCSS، ثم Puppet Warp وفحص الأدوات، ثم التصدير

## الدفعة 0.122 (توهج العدسة Flare؛ فوق 0.121، بناء #130 أخضر)
- versionName صار 0.122. لم يُجرَّب البناء
- «أدوات» ثم «تأثير» ثم «توهج العدسة»: يصنع عند مركز التحديد (أو مركز اللوحة) هالة ناعمة وأشعة وحلقات وقلبًا أبيض، كلها أشكال عادية في مجموعة «توهج العدسة»
- الخيارات: حجم القلب، حجم الهالة، عدد الأشعة، طولها، عدد الحلقات، امتدادها، زاويتها
- `Flare.kt` جديد (`flareShapes`) و`Editor.flare`
- حدود: الألوان ثابتة (تُعدَّل بعد التحويل إلى أشكال عادية)؛ لا معاينة حية؛ لا سحب مباشر على اللوحة
- تصحيح: «Dimension وMeasure» موجودان من قبل (`DimensionLabel.kt` و`Measure.kt`) وحُذفا من المؤجل
- الباقي: Puppet Warp، فحص Slice وPerspective وConvert Anchor وGradient، ثم الاستيراد والتصدير

## الدفعة 0.121 («أشياء على مسار» و«رش الرموز»؛ فوق 0.120، بناء #129)
- versionName صار 0.121. لم يُجرَّب البناء
- قسم «تكرار» في «أدوات» وأشرطة التحديد: «أشياء على مسار» و«رش الرموز» (يلزم تحديد شكلين فأكثر؛ الشكل الأمامي هو المسار أو المساحة، والباقي هو المنسوخ)
- «أشياء على مسار»: عدد النسخ، تدوير مع المسار، إزاحة البداية بالنسبة المئوية. المسار المغلق يوزّع النسخ بالتساوي، والمفتوح يضع الأولى والأخيرة عند طرفيه
- «رش الرموز»: عدد النسخ، تفاوت الحجم، تدوير عشوائي، رقم العشوائية (الرقم نفسه يعطي النتيجة نفسها). النقاط تقع داخل المساحة فقط
- النسخ أشكال عادية في مجموعة جديدة؛ الأصل والمسار يبقيان. `OnPath.kt` جديد (`pathMatrices` و`sprayMatrices`)، و`Editor.objectsOnPath` و`Editor.spray`
- حدود: المسار الأول فقط من الشكل متعدد المسارات؛ لا معاينة حية؛ الرش لا يتجنب التراكب؛ لا أدوات رش بالسحب
- تصحيح: خلل «تكرار شبكي» أُصلح من قبل (يفتح `repeatGrid`) وحُذف من المؤجل. أيقونات قوائم الأشكال والتابلت والأفقي (لوحة مثبتة عند 600dp فأكثر) موجودة
- الباقي: Flare، Puppet Warp، Dimension، فحص Slice وPerspective وConvert Anchor وGradient، ثم الاستيراد والتصدير

## الدفعة 0.120 (تخصيص الشريط وقائمة نافذة؛ فوق 0.119، بناء #128)
- versionName صار 0.120. لم يُجرَّب البناء
- زر «نافذة» في الشريط السفلي: «الأدوات» و«المنزلقان» و«المساطر والأدلة» (إظهار/إخفاء)، «الطبقات»، «تخصيص الشريط»، «إعادة الواجهة»
- «تخصيص الشريط»: إظهار أو إخفاء الأزرار السريعة الستة (نقاط، قلم، قلم حر، دائرة، مربع، نص)
- `UiPrefs.kt` جديد: الحالة تُحفظ في SharedPreferences باسم marlin_ui على الجهاز، لا في المشروع. تعديل `ToolRail.kt` و`Bars.kt` (`windowEntries`) و`MainActivity.kt` و`Icons.kt`
- حدود: الزر المخفي لا يجده البحث عن الأوامر؛ «كل الأدوات» لا تُخفى؛ لا تثبيت للوحات
- الباقي من الواجهة: التابلت والأفقي، أيقونات قوائم الأشكال، شاشة المشاريع

## الدفعة 0.119 (مخطط الطبقة؛ فوق 0.118، بناء #127 أخضر)
- versionName صار 0.119. لم يُجرَّب البناء
- قائمة الطبقة (ضغطة مطوّلة): «مخطط الطبقة» يعرض أشكال تلك الطبقة خطوطًا رفيعة سوداء والباقي بلونه، و«إلغاء كل المخططات». عرض فقط، لا يُحفظ ولا يؤثر في التصدير
- `Editor.outlineLayers` و`toggleLayerOutline` و`clearLayerOutlines`؛ رسمها في `CanvasArea.kt`؛ أيقونات في `Icons.kt`
- تصحيح: سحب المجموعة كاملة (مقبض صف المجموعة) وشريط «تحديد متعدد» (`MultiSelectBar.kt`) موجودان منذ قبل، فحُذفا من المؤجل
- حدود: المخطط لا يُحفظ مع المشروع، ولا أيقونة على صف الطبقة تدل عليه (علامة ✓ في القائمة فقط)
- الباقي من الطبقات: لا شيء. التالي: الواجهة (تخصيص الشريط، قائمة Window)

## الدفعة 0.118 (مربع التحديد؛ فوق 0.117، بناء #126 أخضر)
- versionName صار 0.118. لم يُجرَّب البناء
- أداة «تحديد»: السحب في منطقة فارغة يرسم مربعًا أزرق شفافًا، وعند رفع الإصبع تتحدد الأشكال التي يلمسها المربع أو تقع كلها داخله (يُحترم «تحديد متعدد»: يضيف إلى التحديد). مربع بلا شيء داخله يعرض «لا شيء داخل المربع». لمسة قصيرة على الفراغ تلغي التحديد كما كانت
- `Editor.marqueeSelect` و`PickState.marquee` في `Select.kt`؛ `Gesture.Marquee` ورسم المربع في `CanvasArea.kt`
- تغيّر: السحب بإصبع واحد على الفراغ مع «تحديد» لم يعد يحرّك العرض؛ التحريك بإصبعين (أو أداة اللاسو والعصا لا تتأثر)
- تصحيح للقائمة: الطبقات الفرعية ولون الطبقة وتكرارها منجزة منذ 0.88 وما بعدها، فحُذفت من المؤجل. بقي من الطبقات: سحب المجموعة كاملة، المعاينة والمخطط
- الباقي: الواجهة (تخصيص الشريط، قائمة Window، شريط «تحديد متعدد»)، ثم الأدوات المتقدمة

## الدفعة 0.117 (المقاسات؛ فوق 0.116، بناء #125 أخضر)
- versionName صار 0.117. لم يُجرَّب البناء
- `Dimens.kt` جديد: كل المقاسات في مكان واحد. اللمس 40dp (`touch`) و48dp (`touchBig`)، الأيقونات 16/17/20/22dp، صف الطبقة 48dp (كان 52)، المسافات 2/4/8dp، النص 10sp للقيم و12sp للقراءة
- طُبّقت في `IconButtons.kt` (الحد الأدنى للمس وحجم الأيقونة الافتراضي) و`SectionMenu.kt` و`ToolsMenu.kt` (صفوف 40dp وأيقونات 20dp وأسهم 16dp) و`LayersPanel.kt` (صف 48dp، أزرار الرأس 40dp، أيقونات 20/22، مسافة 4dp) و`SoftUi.kt` (حقل النص: ارتفاع أدنى 40dp وعنوان 12sp، فيشمل حقول أرقام «تحديد») و`Bars.kt` (مسافة 2dp) و`EffectsDialog.kt` و`ColorPicker.kt` (عناوين من 11sp إلى 12sp)
- أيقونات بقية القوائم في `Icons.kt`: تدوير العرض، المشاريع، تكرار المحدد، إعادة تسمية، نسخ المشروع، تدوير 90، قص، لصق، مساعدة، تكبير 25% إلى 400%، وقائمة الطبقة كلها (تكرار ولون ورفع وخفض وإخراج وحذف وتحديد الأشكال ونقل التحديد). قوائم الأيقونات تعرض أيقونة فقط، والاسم بالضغط المطوّل
- `LayersDialog.kt` فُرّغ (بقي سطر package وتعليق) لأن الـ workflow لا يحذف الملفات؛ يُحذف بيدك متى شئت
- حدود: أزرار الشفافية والمرجع في صف الطبقة بقيت 34dp ارتفاعًا؛ قيم 11sp في الطبقات بقيت (فوق الحد)
- الباقي: الطبقات (الفرعية، لون الطبقة، تكرارها)، ثم الواجهة

## الدفعة 0.116 (إدارة الألوان؛ فوق 0.115)
- versionName صار 0.116. لم يُجرَّب البناء
- نافذة «اللون»: سطر يقول «داخل نطاق الطباعة CMYK» أو «خارج نطاق الطباعة»، وزر «أقرب لون قابل للطباعة» يبقي الصبغة والسطوع وينقص التشبّع بقدر اللازم. يعمل على اللون الأول أو الثاني حسب المختار
- `Gamut.kt` جديد: `outOfPrint` و`nearestPrintable` و`GamutRow`؛ تعديل `ColorDialog.kt`. التقدير بحد أقصى للحيوية لكل صبغة بلا ملف ICC، فهو تقريبي
- مؤجل جديد: قوالب موك أب SVG واستيراد SVG كامل
- حدود: لا ملفات ICC، لا معاينة طباعة للرسم، PDF يبقى RGB
- الباقي: المقاسات (بموافقتك)، ثم الطبقات

## الدفعة 0.115 (تناغم الألوان؛ فوق 0.114، بناء #123 أخضر)
- versionName صار 0.115. لم يُجرَّب البناء
- نافذة «اللون»: قسم «تناغم الألوان» تحت أرقام اللون. ست قواعد: «متمم» و«متمم منقسم» و«ثلاثي» و«رباعي» و«متجانس» و«أحادي». تظهر عينات القاعدة مبنية على اللون الذي يُحرَّر الآن (الأول أو الثاني)؛ لمس عينة يضعها لونًا، وزر «+ حفظها في «ألواني»» يضيفها كلها (حتى 40)
- `Harmony.kt` جديد: `harmonyOf` (إزاحة الصبغة بالدرجات، و«أحادي» بدرجات سطوع) و`HarmonyRow`؛ تعديل `ColorDialog.kt`
- حدود: لا تناغم من لوحة الألوان ولا من عدة أشكال، لا أرقام للتناغم
- الباقي: المقاسات (بموافقتك)، ثم الطبقات

## الدفعة 0.114 (النص داخل مساحة؛ فوق 0.113، بناء #122 أخضر)
- versionName صار 0.114. لم يُجرَّب البناء
- نافذة «نص»: مع تحديد شكل مغلق واحد يظهر خيار «داخل مساحة الشكل المحدد» (يلغي «على مسار الشكل المحدد») وحقل «الهامش (0 – 100)». الناتج أشكال حروف (أو كلمات إن أُطفئ «كل حرف شكل مستقل») مثل بقية النص، فيعمل التصدير والحفظ كما هو بلا تغيير في الملف
- `textInArea` في `TextShapes.kt`: تقسيم الكلمات إلى أسطر حسب سعة الشكل، وكل سطر يوضع حيث المساحة مفتوحة على ارتفاعه كله (5 عينات عبر `Region`)، فيتبع الدوائر والأشكال المنحنية. الشكل ذو الفتحات يملأ كل فتحة. بداية السطر من اليمين للنص العربي ومن اليسار لغيره، والفقرات بسطر جديد
- كلمة أعرض من الشكل تُحذف، وما لا يتسع من الأسطر يُحذف مع رسالة. الشكل الأصلي يبقى ولا يُخفى
- `layLine` صارت فوق `layLineRaw` (تعيد العرض)، بلا تغيير في سلوك النص القديم
- حدود: النص غير حي (لا يعاد تدفقه عند تغيير الشكل)، لا ضبط للمحاذاة ولا تباعد أسطر، لا قطع للكلمات الطويلة
- الباقي: تناغم الألوان، ثم المقاسات

## الدفعة 0.113 (تعبئة النقش؛ فوق 0.112، بناء #121 أخضر)
- versionName صار 0.113. لم يُجرَّب البناء
- نافذة «المظهر» ← «تعبئة»: خيار رابع «نقش» بجانب «لون» و«تدرج خطي» و«تدرج دائري». خمسة أشكال: «نقاط» و«خطوط» و«شبكة» و«رقعة» و«تقاطع». الحقول: لون العلامات، حجم الخلية (4 – 200)، سُمك العلامة % (5 – 90، لا يظهر مع «رقعة»)، زاوية النقش، و«بلا خلفية» أو «بخلفية» بلون HEX. شريط معاينة يظهر أثناء الكتابة
- `Patterns.kt` جديد: `PatternFill` و`PatternKind` وبلاطة صورة مكررة (`BitmapShader`) محفوظة في ذاكرة مؤقتة (24 بلاطة). النقش يبدأ من الزاوية العليا اليسرى لصندوق الشكل ويدور حولها
- `FillLayer` فيه حقل `pattern` (افتراضيه null)؛ يُرسم على الشاشة (`fillBrushFor`) وفي PNG وPDF (`patternShader`) وفي SVG عنصر `<pattern>` (`patternDef` في `Export.kt`)
- الحفظ: مفتاح `"pattern"` داخل التعبئة في `Project.kt`؛ الملفات القديمة تُفتح كما هي
- «الوضوح %» يطبّق على العلامات والخلفية معًا (خلفية «بلا» تبقى بلا). «إعادة التلوين» تشمل لون الخلفية
- حدود: البلاطة نقطية (4 بكسل لكل وحدة، حتى 512)، فتبدو ناعمة عند تكبير شديد؛ EPS يأخذ لون العلامات مسطحًا؛ لا نقش للحدود؛ لا زر نقش في نافذة «اللون» (من «المظهر» فقط)
- الباقي: النص داخل مساحة، ثم النشر

## الدفعة 0.112 (اللون ب: أنظمة الأرقام والعينات المربعة؛ فوق 0.111، بناء #120 أخضر)
- versionName صار 0.112. لم يُجرَّب البناء
- نافذة «اللون»: تحت المنتقي أرقام اللون بثلاثة أنظمة (`ColorValues.kt`): RGB (0 – 255) وHSB (0 – 360، 0 – 100، 0 – 100) وCMYK (0 – 100). الكتابة الكاملة الصحيحة تغيّر اللون، وتغيّر اللون من مكان آخر يعيد ملء الأرقام
- العينات (الجاهزة و«ألواني») صارت مربعات مستديرة الحواف (`SquircleShape`) بمقاس 38dp بدل الدوائر
- الباقي: تعبئة النقش، النص داخل مساحة، ثم النشر

## الدفعة 0.111 (اللون أ: الزر أسفل الشاشة والدائرة والمربع والمثلث؛ فوق 0.110، بناء #119 أخضر)
- versionName صار 0.111. لم يُجرَّب البناء
- زر اللون صار في الصف السفلي (`ColorDock.kt`: نقطة بلون تعبئة المحدَّد، وشرطة مائلة إن لم يكن). فتح نافذة «اللون». نقطتا اللون والإطار خرجتا من الشريط الأيسر؛ «مظهر» بقي في قائمة التحديد
- نافذة «اللون» فيها منتقٍ باللمس (`ColorPicker.kt`) بثلاثة أنظمة: «دائرة» (الصبغة حول الدائرة والتشبّع نحو الخارج وشريط للسطوع)، «مربع» (التشبّع أفقيًا والسطوع عموديًا وشريط للصبغة)، «مثلث» (حلقة الصبغة ومثلث للتشبّع والسطوع). يعمل على اللون الأول أو الثاني حسب المختار
- HEX والألوان الجاهزة و«ألواني» بقيت كما هي
- الباقي: اللون ب (RGB وHSB وCMYK وعينات إضافية)، ثم تعبئة النقش، النص داخل مساحة

## الدفعة 0.110 (المنزلقان والشريط الجانبي؛ فوق 0.109، بناء #118 أخضر)
- versionName صار 0.110. لم يُجرَّب البناء
- `SideSliders.kt` جديد: كبسولة نحيفة في الحافة اليمنى فيها منزلقان عموديان. «السُمك» (1 – 200، دقة أعلى في الرقيق) يظهر مع «قلم حر» ويغيّر السُمك مباشرة. «الشفافية» يظهر عند تحديد شكل، وتُطبَّق عند رفع الإصبع (خطوة تراجع واحدة)
- أدوات Marlin الجانبية (عمود النسخ واللصق والتحويل) أصغر: عرض 40dp، والشريط الرئيسي 42dp
- أُصلح «تكرار شبكي»: صار مفتاحه `"repeatGrid"` (في `Bars.kt` و`MainActivity.kt`) فيفتح نافذة التكرار لا «شبكة النقاط»
- الباقي: تعبئة النقش، النص داخل مساحة، ثم النشر (الشرح التعليمي، R8، Baseline Profile، APK موقّع، رخص الخطوط، الشعار، إسناد VectorCraft)

## الدفعة 0.110 (الشريط الأيسر للوصول السريع ومنزلقا الحافة اليمنى؛ فوق 0.109، بناء #118 أخضر)
- versionName صار 0.110. لم يُجرَّب البناء
- إصلاح «تكرار شبكي»: صار يفتح `"repeatGrid"` (نافذة `GridDialog`)، و`"grid"` بقي لـ«شبكة النقاط» فقط (`Bars.kt`، `MainActivity.kt`)
- الشريط الأيسر (`ToolRail.kt`) صار 8 أدوات سريعة بأيقونات 17dp وعرض 40dp: «تحديد»، «نقاط»، «قلم»، «قلم حر»، «دائرة»، «مربع»، «نص»، و«كل الأدوات»
- «كل الأدوات» يفتح تحتها المجموعات القديمة (أشكال، رسم، تعديل، تشويه) في الشريط نفسه؛ بقيت مركّبة مخفية حتى يجدها البحث عن الأوامر. لم تُحذف أداة
- عمود «لصق / نسخ / تكرار / تحويل» صار أضيق (40dp)
- الحافة اليمنى (`SideSliders.kt` جديد): منزلق «السُمك» للقلم الحر (1 – 200) ومنزلق «الشفافية» للمحدَّد؛ كلٌّ يظهر عند الحاجة فقط. الشفافية تُطبَّق عند رفع الإصبع (خطوة تراجع واحدة)
- `IconTap` صار فيه `iconSize` (الافتراضي 20dp)
- الباقي: تعبئة النقش، النص داخل مساحة، ثم النشر

## الدفعة 0.109 (اسم الأداة وملء الشاشة؛ فوق 0.108، بناء #117 أخضر)
- versionName صار 0.109. لم يُجرَّب البناء
- أسفل الشاشة (`BottomDock.kt`): كبسولة داكنة بلور في الوسط تكتب اسم الأداة الجارية (حتى أوضاع الفرشاة مثل «ممحاة» و«مقص»)
- زر «ملء الشاشة» بعد «القائمة»: يخفي أشرطة النظام (السحب من الحافة يُظهرها مؤقتًا)، ويعود عند الضغط ثانية أو عند الخروج من المشروع (`Fullscreen.kt` جديد)
- خلل قديم لم يُصلح: «تكرار شبكي» يفتح نافذة «شبكة النقاط» (مفتاح `"grid"` مكرر في `MainActivity`)
- الباقي: 0.110 الشريط الجانبي النحيف ومنزلقا «السُمك» و«الشفافية»

## الدفعة 0.108 (قائمة المفتاح بأقسام؛ فوق 0.107، بناء #116 أخضر)
- versionName صار 0.108. لم يُجرَّب البناء
- «أدوات» (`ToolsMenu.kt`): «بحث» ثم أقسام: تحديد، نمط، محاذاة، تحويل، دمج، مسار، تأثير، ترتيب، تكرار، عرض، رمز، ملف. قسم واحد مفتوح في كل مرة
- أوامر التحديد تظهر باهتة مع «حدّد شكلًا أولًا»، واختيارها ينقل إلى أداة «تحديد»
- القوائم نفسها مشتركة مع الأشرطة السفلية (`selectionGroups`، `viewEntries`، `symbolEntries`، `fileEntries`)، ولم يُحذف منها شيء
- خلل قديم لم يُصلح: «تكرار شبكي» يفتح نافذة «شبكة النقاط» (مفتاح `"grid"` مكرر في `MainActivity`)

## الدفعة 0.107 (الشريط العلوي 3 كبسولات واللون الداكن؛ فوق 0.106، بناء #115 أخضر)
- versionName صار 0.107. لم يُجرَّب البناء
- العلوي: «رجوع» | «تحديد» و«قلم» و«قلم حر» و«اللوحة» واللون | «أدوات» (المفتاح) و«المزيد». «قلم» يختفي على الشاشة الأضيق من 348dp
- «أدوات» فيه مؤقتًا: بحث، ملاءمة، كل اللوحات، نسب التكبير. أقسامه الكاملة في 0.108
- اسم المشروع (إعادة التسمية) صار أول سطر في «المزيد»
- «تراجع» و«إعادة» انتقلا إلى كبسولة أسفل اليسار (تقدَّمت من 0.109)
- كل الأشرطة داكنة بنص وأيقونات بيضاء (`glass` داكن افتراضيًا، و`OnDark` / `LocalOnDark` للأزرار). القوائم المنبثقة واللوحة الجانبية ولوحة الزوايا بقيت فاتحة
- أقل مساحة لمس 40dp حتى في الشاشة القصيرة
- الباقي: 0.108 قائمة المفتاح بأقسام، 0.109 اسم الأداة وملء الشاشة، 0.110 الشريط الجانبي والمنزلقان

## الدفعة 0.106 (البلور وشريط التكبير والزاوية؛ فوق 0.105، بناء #113 أخضر)
- versionName صار 0.106. لم يُجرَّب البناء
- بلور حقيقي خلف الأشرطة (`Glass.kt`: `Backdrop` يسجّل اللوحة، و`glass` يعرضها مموّهة)
- `ViewBar` (في `RotateView.kt`) يظهر عند تحريك اللوحة أو تكبيرها أو لفها ويختفي بعد 2.5 ثانية: النسبة (ملاءمة)، قفل التكبير، الزاوية (تصفير)، قفل الزاوية (هو نفسه «تدوير بإصبعين»). حلّ محل شارة «العرض °»
- التلميح أعلى الشاشة يختفي بعد 4 ثوانٍ
- التالي (متفق عليه): 0.107 الشريط العلوي 3 كبسولات ولون داكن، 0.108 زر المفتاح بقائمة أقسام (تحويل ودمج وغيرها)، 0.109 الأسفل (تراجع/إعادة، اسم الأداة، ملء الشاشة)، 0.110 شريط جانبي نحيف مع منزلقي السُمك والشفافية

## الدفعة 0.105 (اللوحة الجانبية 2 من 4؛ فوق 0.104، بناء #110 أخضر)
- versionName صار 0.105. لم يُجرَّب البناء
- «أشكال»: أساسية (دائرة، مربع، خط، مستطيل، قطع ناقص) ومتقدمة (مضلع، نجمة، قوس / قطاع، حلزون)
- «رسم»: مسارات (قلم، انحناء) ورسم حر (قلم حر) وشبكة النقاط (بورد)
- «تشويه»: تشكيل الحدّ (تقشير، تبلور، تجعيد) وتحريك (دفع، دوّامة) ونفخ وتقعير (تقعير، انتفاخ)
- الباقي: 3) «…» العلوية، 4) «تحويل» و«دمج»

## الدفعة 0.104 (اللوحة الجانبية 1 من 4: «تعديل»؛ فوق 0.103، بناء #109 أخضر)
- versionName صار 0.104. لم يُجرَّب البناء
- قائمة «تعديل» صارت لوحة جانبية بأقسام قابلة للطي (`SectionMenu.kt`): قص (سكين، مقص)، مسح (ممحاة، ممحاة المسار)، بناء (بنّاء، مربعات، فرشاة الكتلة)، أخرى (زوايا، قياس المسافة). أيقونة واسم لكل خيار، والأداة النشطة ملوّنة
- طي الأقسام يبقى حتى إغلاق التطبيق
- الباقي: 2) «أشكال» و«رسم» و«تشويه»، 3) «…» العلوية، 4) «تحويل» و«دمج»

## الدفعة 0.103 (السكين يقص مكان السحبة فقط؛ فوق 0.102، تُرفع معها)
- versionName صار 0.103. لم يُجرَّب البناء
- «سكين» لم يعد يقص على امتداد الخط كله: يقص فقط حيث تعبر السحبة الشكل المحدد من خارجه إلى خارجه (`cutAlongStroke` في `Ops.kt`)، بشق دقيق 0.6px
- وضعان: «مستقيم» (يلتقط النقاط والحواف وزوايا 15° وأدلة المحاذاة) و«حر» (يتبع الإصبع، ويلتقط البداية والنهاية)
- القطع تبقى في طبقة الأصل ومجموعته
- حدود: سحبة تنتهي داخل الشكل لا تقصّ؛ حلقة مرسومة كلها داخل الشكل لا تقصّ؛ «قص بخط» (خط مع أشكال) ما زال على الامتداد كله

## الدفعة 0.102 (قياس المسافة وخط البُعد؛ فوق 0.101، بناء #107 أخضر)
- versionName صار 0.102. لم يُجرَّب البناء
- «قياس المسافة» في «تعديل»: سحبة من نقطة إلى نقطة تعرض الطول والزاوية والفرق الأفقي والعمودي بالبكسل. الطرفان يلتقطان نقاط الأشكال وحوافها، والزاوية تلتقط كل 15°
- «تثبيت البعد»: خط بشرطتين ورقم، شكل واحد باسم «بُعد» (يُحرَّك ويُلوَّن ويُصدَّر، و«تراجع» يزيله). «مسح القياس» و«تم»
- حدود: رقم البُعد المثبَّت ثابت ولا يتغير مع تحجيم الشكل أو تعديل ما قيس؛ يظهر في التصدير ما لم يُخفَ من «اللوحة»
- التالي: تعبئة النقش، ثم النص داخل مساحة

## الدفعة 0.101 (قلم الضغط والميل؛ فوق 0.100، بناء #106 أخضر)
- versionName صار 0.101. لم يُجرَّب البناء، ولا يظهر أثره إلا بقلم ستايلس على جهاز يدعمه
- `Stylus` (في `Pressure.kt`): يقرأ الضغط والميل من كل حدث لمس (`MainActivity.dispatchTouchEvent`). الإصبع لا يغيّر شيئًا
- القلم الحر: عرض الخط عند كل نقطة = السُمك × (0.2 + 0.8 × الضغط) × (1 + الميل/90°). أي الضغط الخفيف يصل إلى 0.2 من السُمك، والقلم المائل يصل إلى ضعفه
- المعاينة أثناء الرسم تعرض الشكل الفعلي بالعرض المتغير (`inkOutline`)، والنتيجة تُبنى من مسار القلم المنعَّم بنقاط الضغط بعد تنعيمها (`forceProfile` و`pressureOutline`)، بأطراف دائرية
- زر «الضغط والميل» (✓ عند التفعيل) في شريط القلم الحر، مفعّل افتراضيًا (`Editor.pencilPressureOn`)، ولا يُحفظ بين الجلسات
- حدود: إن كان الضغط ثابتًا (فرق أقل من 0.1) يبقى الخط بسُمك واحد كاملًا ولو كان خفيفًا؛ الميل يوسّع الخط فقط ولا يغيّر شكل الرأس؛ يعمل مع «القلم الحر» وحده لا القلم (Pen) ولا الفرش؛ العرض المتغير لا يُعدَّل بعد الرسم
- التالي: الأدوات (القياس والأبعاد، تعبئة النقش، النص داخل مساحة)

## الدفعة 0.100 (المقاسات والمشاريع؛ فوق 0.99، بناء #105 أخضر)
- versionName صار 0.100. لم يُجرَّب البناء
- مقاسات بالبكسل (`DimensionLabel.kt`): شريط صغير أسفل التحديد، وأثناء الرسم، يعرض «العرض × الارتفاع px»، ولخط واحد «الطول px · الزاوية°». يتحدّث مع كل سحب لضلع أو ركن أو مقبض، وأثناء التحريك. الوحدة هي وحدة اللوحة (1000 للوحة الافتراضية)
- يبقى ضمن المساحة الحرة (بعيدًا عن الأشرطة والعمودين)، وإن لم يجد مكانًا أسفل التحديد صعد فوقه. الأرقام معزولة لليسار فلا تنعكس في الواجهة العربية
- «إخفاء المقاسات» / «إظهار المقاسات» في «…» بالشريط العلوي (`Editor.showDims`، لا يُحفظ بين الجلسات)
- شاشة المشاريع: صورة مصغّرة لكل مشروع (`ProjectStore.thumbnail`): الأشكال الظاهرة على أبيض، تُرسم في الخلفية وتُحفظ في الذاكرة حتى يتغير المشروع. أيقونة صورة للمشروع الفارغ
- «نسخ المشروع» في قائمة «⋯»: مشروع جديد باسم «الاسم (نسخة)» بنسخة من الرسم والصورة المرجعية وموضعها (`ProjectStore.duplicate` و`copyReference`)
- حدود: الصورة المصغّرة لا تُظهر القص ولا العتامة (كالمعاينة الأولى)؛ لا تُعرض مقاسات في أدوات النقاط والقلم؛ لم تُنفَّذ بعد «قلم الضغط والميل»
- التالي: قلم الضغط والميل، ثم الأدوات (القياس والأبعاد، تعبئة النقش، النص داخل مساحة)

## الدفعة 0.99 (تخفيف الازدحام؛ فوق 0.98، بناء #104)
- versionName صار 0.99. لم يُجرَّب البناء
- أصغر: الأيقونات 20dp بدل 22dp، وأقل مساحة لمس 40dp (36dp في العرض القصير)، وفراغات الأزرار والأشرطة أقل، وفاصل الأزرار 20dp
- أقرب إلى الحواف: العمودان والشريط العلوي والسفلي (2 إلى 4dp بدل 6 إلى 10dp)
- الشريط العلوي: «رجوع» والاسم و«تراجع» و«إعادة» والتكبير و«…» و«اللوحة» فقط. قص ونسخ وتكرار ولصق وحذف وإلغاء التحديد وللأمام وللخلف وملاءمة ومساعدة كلها في «…» على كل العروض
- العمود الأول: «تعديل» (زوايا، سكين، مقص، ممحاة، ممحاة المسار، فرشاة الكتلة، بنّاء، مربعات) و«تشويه» جديد (تقشير، تبلور، تجعيد، دفع، دوّامة، تقعير، انتفاخ). أُلغي زر «بناء» ودُمج في «تعديل»، فبقي عدد الأزرار سبعة
- العمود الثاني: لصق ونسخ وتكرار وزر «تحويل» بقائمة (تدوير حر، تدوير 90، قياس، قلب أفقي، قلب عمودي، مقص)
- عرض العمودين 44dp (40dp في العرض القصير) بدل 48dp، ولم أنزل أكثر كي تبقى مساحة اللمس 40dp
- تعديل `MainActivity` لهوامش العمودين والتلميح بحسب الارتفاعات الجديدة
- حدود: «تدوير حر» و«قياس» يُطفآن بفتح «تحويل» ثم لمس السطر المعلَّم ✓ (لا بلمس الزر نفسه)؛ قوائم `MenuItems` المنبثقة لم تُصغَّر
- التالي: المشاريع (معاينة مصغّرة، نسخ مشروع، قلم الضغط والميل)

## الدفعة 0.98 (فوق 0.97؛ بُني #103)
- versionName صار 0.98. لم يُجرَّب البناء
- مقبض السحب (⋮⋮) صار في صف الطبقة وصف المجموعة أيضًا، لا الشكل وحده
- سحب طبقة: نزولًا على صف طبقة تصير طبقة فرعية داخلها (`Editor.nestLayer`)، وعلى أي صف آخر تقع بجانب طبقته (`placeLayerBeside`)، وفوق أول صف أو تحت آخر صف تخرج إلى الجذر (`moveLayerToEdge`). تنتقل معها طبقاتها الفرعية، ولا تُسقَط داخل نفسها
- سحب مجموعة كاملة: تدخل مجموعة أخرى أو تخرج منها أو تنتقل إلى طبقة (`dropGroup` و`dropGroupOnLayer` و`dropGroupRoot`). تحتفظ بمجموعاتها الداخلية، وهذا «تراجع» تامّ
- تمرير تلقائي: إمساك الصف عند حافة القائمة العليا أو السفلى يمرّر القائمة والصف يبقى تحت الإصبع
- «تكرار الطبقة» في قائمة صف الطبقة: ينسخ الطبقة مع طبقاتها الفرعية وأشكالها وقناعها وعتامتها ولونها، فوق الأصل، وتصير الطبقة الحالية
- «لون الطبقة»: وسم لوني (`Layer.color`) يظهر نقطة صغيرة في الصف، ويُحفظ مع المشروع، وينتقل مع التكرار. 7 ألوان و«بدون لون»
- حدود: نقل الطبقات وتكرارها ولونها ليست «تراجع» (التكرار يُرجِع أشكاله ويبقى صف الطبقة فارغًا)؛ ارتفاع صف الطبقة والمجموعة 44dp وصف الشكل 52dp فقد يخطئ السحب الطويل صفًا
- التالي: 0.99 المشاريع (معاينة مصغّرة، نسخ مشروع، قلم الضغط والميل)

## الدفعة 0.97 (فوق 0.96؛ بناء #103 أخضر)
- versionName صار 0.97. لم يُجرَّب على الجهاز
- شريط النقاط (وصف «نقاط» في الأسفل): زر «إغلاق المسار» (`Editor.closeActivePath`): يغلق المسار المفتوح الذي فيه النقطة النشطة، ويدمج آخر نقطة في الأولى إن تطابقتا. «المسار مغلق أصلًا» إن كان مغلقًا، ويحتاج 3 نقاط
- العمود الثاني: زر «مقص» (يضيء عند استعماله) بعد «تكرار»؛ المقص باقٍ أيضًا في «تعديل»
- الشريط العلوي (من 520dp): زر «تكرار» بعد «نسخ»
- منع التداخل: `MainActivity` يقيس عرض العمودين وارتفاع الشريطين العلوي والسفلي. «اختصارات التحديد» (`SelectionShortcuts`) تبقى داخل المساحة الحرة (تحت الشريط العلوي، فوق الأسفل، يمين العمودين) وتختفي أثناء فتح لوحة الزاوية (`cornerPanelShown`). تلميح الأداة الافتراضي يختفي مع لوحة الزاوية، وأي رسالة تنزل تحتها بدل أن تغطيها
- لم يُعالَج: قوائم `MenuItems` المنبثقة (نافذة منفصلة) قد تغطي ما تحتها
- حدود: الأشكال التي تُنشأ من المسارات المفتوحة تصير خطوطًا بسُمك الخط، فالزر يعمل غالبًا على مسارات مفتوحة مستوردة أو مفتوحة بقصد
- التالي: 0.98 الطبقات

## الدفعة 0.96 (فوق 0.95؛ بناء #101 أخضر)
- versionName صار 0.96. لم يُجرَّب البناء
- زر «نقاط» مستقل تحت «تحديد» (أُزيل من قائمة «تعديل»)
- العمود الثاني يظهر فقط عند وجود تحديد أو شيء للصق: لصق، نسخ، تكرار، تدوير (حر و90)، قياس، قلب (أفقي وعمودي). المقص باقٍ في «تعديل»
- رأس تبويب «طبقات» سطر واحد: «تحديد»، العنوان، البحث، «+»، X
- صف «صورة مرجعية» أسفل الطبقات: لمسه يفتح «ضبط الصورة»، والعين تخفيها
- بقرار المستخدم: لا نطابق الصورة المرجعية على حساب الميزات
- الخطة (5 دفعات): الواجهة (هذه)، ثم الطبقات (سحب طبقة ومجموعة، تكرار ولون)، ثم المشاريع وقلم الضغط، ثم أدوات ناقصة (القياس، تعبئة النقش، النص داخل مساحة)، ثم النشر (الشرح، R8، APK موقّع، الرخص، الشعار)

## الدفعة 0.95 (فوق 0.94؛ بُني #100)
- versionName صار 0.95. لم يُجرَّب البناء
- العمود الثاني: «تدوير حر» و«قياس» (`Editor.spin`): السحب في أي مكان يدوّر التحديد أو يحجّمه حول مركزه، ولمس الزر ثانية يطفئه
- «؟» و«…» أيقونتان من رسمنا (`res/drawable/ic_marlin_help.xml` و`ic_marlin_more.xml`)
- قناع حي: `Layer.mask` معرّف شكل القناع. من قائمة صف الطبقة «قناع من الشكل العلوي» / «إلغاء قناع الطبقة». يقص أشكال الطبقة وطبقاتها الفرعية دون تعديلها، والقناع يظهر خطًا متقطعًا ولا يُصدَّر. يعمل في اللوحة وPNG وSVG وPDF وEPS
- حدود: القناع ليس «تراجع»؛ إن حُذف شكله أو أُخفي أو نُقل خارج الطبقة توقف أثره؛ الصور المصغّرة لا تُقص؛ حافة القص على الشاشة وفي PDF دون تنعيم من التطبيق
- التالي: دفعات من المؤجلات حسب اختيار المستخدم

## الدفعة 0.94 (فوق 0.93؛ بناء #98 أخضر)
- versionName صار 0.94. لم يُجرَّب البناء
- العمود الأيسر: دائرتا التعبئة والحد (`PaintDots`) للشكل المحدد الأول؛ التعبئة تفتح «اللون» والحد يفتح «مظهر»
- الشريط العلوي: «إلغاء التحديد» و«للأمام» و«للخلف» (في الشريط من 780dp، وإلا في «…»)
- شريط النقاط: «ممحاة المسار»
- اللوحة: صف رئيسي باسم المشروع (يطوي القائمة)، صورة مصغّرة لكل طبقة، القفل قبل العين، و% صف الطبقة صار `Layer.opacity` (لا يغيّر الأشكال، يُحفظ، ويظهر في اللوحة وPNG وSVG وPDF)
- حدود: العتامة تُطبَّق على كل شكل منفردًا (تظهر تداخلات الطبقة الواحدة)، وليست «تراجع»، وEPS بلا شفافية، ولا تظهر في الصور المصغّرة
- التالي: 0.95 تدوير حر وقياس في العمود الثاني وأيقونتا «؟» و«…»، ثم 0.96 القناع الحي من الطبقات

## الدفعة 0.93 (فوق 0.92؛ بناء #97 أخضر)
- versionName صار 0.93. لم يُجرَّب البناء. الشرح التعليمي (0.93–0.94 سابقًا) أُجِّل إلى نهاية المشروع بقرار المستخدم
- طبقات فرعية: `Layer.parent` (0 = لا أب). القاعدة: طبقات أي أب تقع في القائمة مباشرة قبله (تحته في الرسم الظاهر)، فيرسم الأب فوق أبنائه. `Editor.sanitizeLayers` عند الفتح تُسطّح الأب إن كان مفقودًا أو الترتيب غير متصل
- `Editor.addSublayer(parentId)` طبقة فرعية في أعلى أبناء الأب وتصير الحالية؛ `addLayer` الآن تُنشئ أخًا فوق الحالية (بنفس أبيها). `unnestLayer` يُخرج الطبقة (مع أبنائها) فوق أبيها. حذف الطبقة يرفع أبناءها إلى أبيها فلا تضيع أشكالهم
- الإخفاء والقفل وتحديد الأشكال على الأب تشمل أبناءه (`layerTreeIds` / `layerTreeShapes`). رفع الطبقة وخفضها يحرّكان الكتلة كاملة بين الإخوة (`canMoveLayer`)
- اللوحة: صف الطبقة الفرعية مُزاح (حتى 4 درجات)، وطيّ الأب يخفي أبناءه، وأشكال الابن مُزاحة أيضًا. في قائمة الصف: «طبقة فرعية جديدة» و«إخراج من الطبقة الأب»، وفي «+» رأس اللوحة: «طبقة فرعية»
- الملف: حقل `parent` في الطبقة (لا يُكتب إن كان 0). الملف القديم يُفتح كما هو
- حدود: لا سحب لطبقة داخل أخرى (النقل بـ«طبقة فرعية جديدة» ثم «نقل التحديد إلى هنا»). الإنشاء والإخراج وترتيب الطبقات ليست «تراجع»
- التالي: 0.94 قناع حي من الطبقات

## الدفعة 0.92 (فوق 0.91؛ بناء #96 أخضر)
- versionName صار 0.92. لم يُجرَّب البناء
- الشريط العلوي (`TopBar.kt`): زر رجوع (إلى قائمة المشاريع)، اسم المشروع مع سهم (لمسه يفتح «اسم المشروع» لإعادة التسمية)، ثم تراجع وإعادة والتكبير، و«؟» مساعدة، و«…» قائمة، وزر اللوحة (يضيء عند فتح اللوحة)
- الشاشة الضيقة (أقل من 520dp): الاسم هو الذي يضيق أولًا (يُقصّ بنقاط)، وقص/نسخ/لصق وحذف و«؟» تنتقل إلى «…» (فيها أيضًا ملاءمة ومساعدة). العريضة: قص/نسخ/لصق وحذف و«؟» في الشريط
- `ProjectStore.name(ctx, id)` جديدة. إعادة التسمية من المحرر تحدّث الاسم في القائمة
- حدود: «؟» و«…» نصّان لا أيقونتا Lucide (لعدم التأكد من أسماء الموارد)، فتلميح الضغط الطويل يعرض الرمز نفسه
- التالي: 0.93 الشرح التعليمي، جزء 1

## الدفعة 0.91 (فوق 0.90؛ بناء #95 أخضر)
- versionName صار 0.91. لم يُجرَّب البناء
- شاشة المشاريع (`Projects.kt`) أول ما يُفتح التطبيق: قائمة مرتّبة بالأحدث، «مشروع جديد» (يسأل عن الاسم)، لمسة لفتح المشروع، «⋯» لإعادة التسمية والحذف (بتأكيد)
- التخزين: `files/projects/<id>.json` (الرسم) و`<id>.name` (الاسم). الحفظ التلقائي صار لكل مشروع. الرسم القديم (`autosave.json`) ينتقل مرة واحدة إلى مشروع باسم «مشروعي» (المعرّف m0)
- الصورة المرجعية وموضعها خاصان بكل مشروع (`reference-<id>.img`)؛ مشروع m0 يحتفظ بالاسم القديم. الحذف يزيلها
- محرر جديد لكل مشروع (`key(id)`). زر الرجوع في النظام يغلق لوحة الطبقات العائمة أولًا ثم يعود للقائمة. عند الخروج يُحفظ الرسم فورًا دون انتظار توقف 500ms
- قائمة «ملف» فيها أول بند «المشاريع» للعودة للقائمة. «حفظ» و«فتح» (ملف خارجي) باقيان كما هما
- حدود: لا معاينة مصغّرة للمشروع في البطاقة، ولا نسخ مشروع. فتح مشروع يرفع وقت تعديله لأن الحفظ التلقائي يكتب عند الفتح
- التالي: 0.92 اسم المشروع وزر الرجوع في الشريط العلوي (+ «مساعدة» و«…» وزر إظهار اللوحة)

## الدفعة 0.90 (فوق 0.89، وتتضمّنها)
- versionName صار 0.90. لم يُجرَّب البناء
- تبويب «تحديد»: حقول رقمية س، ص، عرض، ارتفاع لأي تحديد (واحد أو أكثر)، وزر «تطبيق». «قفل النسبة» مفعّل افتراضيًا. الحقل الذي لم يُلمس يحتفظ بقيمته الدقيقة لا بنصه المقرّب
- حقل زاوية التدوير وزر «تدوير» (موجب = مع عقارب الساعة)؛ زر «تدوير» القديم (نافذة) أُزيل من التبويب
- `Editor.setSelectionBox(x, y, w, h)`: تمدّد متساوٍ يُبقي نوع كل شكل (`transformInPlace`)، وغير المتساوي يحوّل الأشكال إلى حرّة (`transformedCopy`) لأن الدائرة لا تُضغط. خطوة «تراجع» واحدة
- حدود: الحقول لا تتحدّث أثناء الكتابة بل عند تغيّر التحديد. التدوير حول مركز التحديد ولا يُخزَّن (لا خاصية زاوية للشكل). «قيم» (نافذة الشكل الواحد) باقية
- التالي: 0.91 شاشة المشاريع

## الدفعة 0.89 (فوق 0.88؛ بناء #93 أخضر)
- versionName صار 0.89. لم يُجرَّب البناء
- لوحة «طبقات» مثبتة جانبيًا عند عرض 600dp فأكثر: تقع بجوار اللوحة (عرض 300dp) فتضيق اللوحة بدل أن تُغطّى، وتُفتح افتراضيًا، وأزرار «طبقات» تطويها وتفتحها. دون 600dp تبقى عائمة كما كانت. `SidePanel(pinned = true)` في `LayersPanel.kt`، والاستدعاء في `MainActivity.kt`
- ارتفاع أقل من 480dp (جوال أفقي): `LocalCompact` يصغّر حد الأزرار الأدنى من 44 إلى 38dp، ويقلّص حشو الشريط العلوي والأسفل وهوامش عمودي الأدوات، ويُخفي تلميح «للدمج أو القص» في وضع «تحديد» (تبقى التلميحات والرسائل الأخرى)
- عرض 600dp فأكثر: المقابض أكبر بمقدار 1.4 (رسمًا وعند الإمساك): مربّعات التحويل الحر ومقبض التدوير، نقاط المسار ومقابضها، نقاط الزوايا. `touch` في `CanvasArea.kt`، ومعامل اختياري في `drawFreeTransform`
- حدود: عتبات 600dp و480dp ثابتة. مقابض مقياس الأدلة والمسطرة وأدوات الريشة لم تتغيّر. لا زر لإخفاء اللوحة إلا «طبقات» وX الخاصة بها

## الدفعة 0.88 (فوق 0.87، وتتضمّنه)
- 0.87 لم يُدمج: فشل البناء بخطأ Conflicting overloads. versionName صار 0.88. لم يُجرَّب البناء
- السبب: `selectLayer(id: Long)` القديمة (تحديد شكل بمعرّفه) والجديدة (تحديد أشكال طبقة) بالتوقيع نفسه
- الإصلاح: الجديدة صارت `Editor.selectLayerShapes`، ويستدعيها «تحديد الأشكال» في صف الطبقة؛ `selectLayer` القديمة بقيت لصفوف الأشكال
- تعارض ثانٍ (Platform declaration clash): الدالة `setCurrentLayer` تصطدم بمُعيّن الخاصية `currentLayer`؛ صارت `Editor.chooseLayer`
- مؤجل: تجربة 0.85–0.87 على الجهاز

## الدفعة 0.87 (فوق 0.86)
- versionName صار 0.87. لم يُجرَّب البناء. المرجع: `layer.new` و`layer.delete` و`layer.setCurrent` و`layer.setProps` في vectorcraft (`cmd/layer.rs`)
- طبقات حقيقية: `Layer(id, name, hidden, locked)` و`Shape.layer`. قائمة `Editor.layers` من الأسفل إلى الأعلى، و`currentLayer` تذهب إليها الأشكال الجديدة. قائمة `shapes` تبقى مرتّبة حسب الطبقة (ترتيب مستقر) في `Editor.settle`، فلم يتغيّر الرسم ولا الترتيب في أي مكان آخر
- الملف: حقل `layer` في الشكل (لا يُكتب إن كان 1)، ومصفوفة `layers` في الجذر (لا تُكتب إن كانت طبقة 1 الافتراضية فقط). الملف القديم يُفتح كما هو في «طبقة 1»
- «طبقات»: صف لكل طبقة (طيّ، اسم وعدد، %، عين، قفل). اللمس يجعلها الحالية (خلفية خوخية). الضغط المطوّل: تسمية، تحديد الأشكال، نقل التحديد إلى هنا، رفع الطبقة، خفض الطبقة، حذف الطبقة. «طبقة جديدة» في قائمة «+» (فوق الحالية). السحب على صف طبقة ينقل الشكل إليها، والسحب بجانب شكل في طبقة أخرى ينقله إلى طبقته
- الحذف يحذف أشكال الطبقة و«تراجع» يعيدها مع الطبقة. تبقى طبقة واحدة على الأقل
- حدود: الإخفاء والقفل يُطبَّقان على أشكال الطبقة وقت الضغط (كالمجموعات) فالشكل الجديد في طبقة مخفية لا يُخفى؛ إنشاء الطبقة وتسميتها وترتيبها ليست خطوات «تراجع» (كالرموز)؛ اللصق والرموز وناتج الدمج تذهب إلى الطبقة الحالية؛ بلا لون للطبقة
- مؤجل: الطبقات الفرعية (0.88)، القناع الحي (0.89)، تكرار الطبقة، لون الطبقة، معاينة/مخطط

## الدفعة 0.86 (فوق 0.85، وتتضمّنها)
- versionName صار 0.86. لم يُجرَّب البناء
- صف المجموعة في «طبقات» يعرض معاينة مصغّرة لأشكاله (المرئية، أو كلها إن كانت كلها مخفية) بدل أيقونة ثابتة. `LpGroupThumb`
- الشريط العلوي: عند عرض 520dp فأكثر (تابلت أو أفقي) تظهر «قص» و«نسخ» و«لصق» بجانب التراجع والإعادة؛ الجوال العمودي بلا تغيير. لا أيقونة لصق في المستودع فزر «لصق» نصّي
- مؤجل: اسم المشروع (لا شاشة مشاريع)، بقية تخطيط التابلت

## الدفعة 0.85 (فوق 0.84)
- versionName صار 0.85. لم يُجرَّب البناء
- تبويب «تحديد» جديد في اللوحة الجانبية (أول التبويبات): عدد المحدد وموضعه وقياسه، وأزرار قيم، تدوير، قلب أفقي، قلب عمودي، تحويل لكل شكل، تكرار، حذف (كلها موجودة أصلًا، تُستدعى من اللوحة). `LpSelect` في `LayersPanel.kt`
- نسبة التكبير في الشريط العلوي موجودة أصلًا (قائمة تكبير)، فلم تُضف
- مؤجل: تعديل الأرقام مباشرة داخل التبويب، التخطيط للتابلت والوضع الأفقي

## الدفعتان 0.83 و0.84 (فوق 0.82، تُسلَّمان معًا)
- 0.79–0.82 مرفوعة (بناءات #85 إلى #87). versionName صار 0.84. لم يُجرَّب البناء. المرجع: `layer.move` في vectorcraft (إفلات فوق أو تحت أو داخل صف أو مجموعة)
- 0.83 سحب الأشكال في «طبقات»: يتبع الصفّ الإصبع، وخط برتقالي يبيّن الموضع: فوق الصف أو تحته، وإطار على المجموعة عند الدخول. السحب لأسفل على صف مجموعة يُدخل الشكل في أعلاها، ولأعلى يضعه فوقها. الإفلات بجانب صف خارج المجموعة يُخرجه، وفوق أول صف أو تحت آخر صف يُخرجه من كل المجموعات. `Editor.dropLayer` و`dropLayerRoot` و`placeLayer`؛ «تراجع» يعيد الخطوة. `moveLayer` باقية لحوار الطبقات
- 0.84 حوارات اللون (ألواني) والمظهر (Choices) والنص (الخطوط) تلتف إلى سطور بـ FlowRow بدل السحب الأفقي
- مؤجل: سحب مجموعة كاملة، تمرير القائمة تلقائيًا أثناء السحب
- المتبقي: الطبقات الحقيقية والفرعية (القناع الحي منها)، قلم الضغط والميل

## الدفعتان 0.81 و0.82 (فوق 0.80، تُسلَّمان معًا)
- versionName صار 0.82. لم يُجرَّب البناء. المرجع: vectorcraft (`panels/layers.rs` و`engine/src/cmd/layerpanel.rs`)؛ منطق الفلتر نفسه في مكتبة craft-libs الخارجية فنُقل وصف سلوكه من رأس `layers.rs`
- 0.81 بحث وتصفية: أيقونة بحث في رأس «طبقات» تفتح حقل نص وزر تصفية (مخفي، مقفل، دائرة، مربع، خط، شكل، مسح التصفية). الصف يبقى إن طابق الاسم والنوع والحالة، والمجموعة تبقى إن بقي فيها صف وتُفتح أثناء التصفية. لا تغيّر المستند ولا التحديد. إغلاق البحث يمسحه. `LpFilter` في `LayersPanel.kt`
- 0.82 `Editor.mergeSelected` (دمج: المحدد ينتقل إلى مجموعة الشكل الأمامي ويبقى ترتيبه) و`reverseSelected` (عكس ترتيب المحدد في المجموعة نفسها) يظهران في قائمة الضغط المطوّل عند تحديد شكلين فأكثر؛ و`flattenArtwork` (تسطيح: يفتح كل المجموعات ويحذف المخفي، وتبقى نسخ الرموز) في قائمة «+» بالرأس. «تراجع» يعيد الثلاثة
- «جمع في طبقة» = «تجميع» الموجود أصلًا في قائمة «+»
- المتبقي من بند 2: سحب داخل المجموعة وخارجها. ثم بند 1 (السحب الأفقي في الحوارات)، ثم الطبقات الحقيقية

## الدفعة 0.80 (فوق 0.79، ويتضمّنها)
- 0.79 لم يُؤكَّد بناؤه عند التسليم (المستودع كان على 0.78). versionName صار 0.80. لم يُجرَّب البناء
- قائمة الضغط المطوّل: «تحديد الموقع» (يحدد الشكل أو المجموعة ويقرّب العرض إليها)، «عزل» (دخول المجموعة من أي عمق، ولشكل داخل مجموعة تُعزل أقرب مجموعة له)، «قناع القص» (يظهر عند تحديد شكلين فأكثر، ويستدعي `clipSelected` الموجودة)
- `Editor`: `enterGroupById` و`locateShapes`
- المتبقي من بند 2: بحث وتصفية، دمج وتسطيح وجمع في طبقة وعكس الترتيب، سحب داخل المجموعة وخارجها
- ملاحظة: القص في Marlin يقصّ الشكل فعليًا (يعيده «تراجع»)، وليس قناعًا حيًّا؛ القناع الحي ضمن «طبقات حقيقية»

## الدفعة 0.79 (فوق 0.78)
- 0.78 بناؤه نجح (بناء #84). versionName صار 0.79. لم يُجرَّب البناء
- قائمة الضغط المطوّل (شكل ومجموعة) صار فيها: إخفاء الآخرين، قفل الآخرين، إظهار الكل، فتح الكل (كل بند يظهر فقط إن كان له أثر)
- `Editor`: `hideOthers` و`lockOthers` و`showAll` و`unlockAll`، و`lpOthersMenu` في `LayersPanel.kt`
- المتبقي من بند 2: قناع وعزل وتحديد موقع الشكل، بحث وتصفية، دمج وتسطيح، سحب داخل المجموعة وخارجها

## الدفعة 0.78 (فوق 0.77)
- 0.77 بناؤه نجح (بناء #83 مطبّق في المستودع). versionName صار 0.78. لم يُجرَّب البناء
- «طبقات»: الضغط المطوّل على صف شكل يفتح قائمة (تسمية، تكرار، حذف)، وعلى صف مجموعة (تسمية، تكرار، فك التجميع، حذف)
- `Shape.name` جديد (يُحفظ في الملف إن لم يكن فارغًا)، والتسمية الفارغة ترجع الاسم الافتراضي
- `Editor`: `renameShape` و`deleteShapeById` و`duplicateShapeById` و`renameGroupById` و`deleteGroupById` و`duplicateGroupById` و`ungroupById`
- أقل ازدحامًا: نسبة % لا تظهر في الصف إلا إذا خالفت 100 أو كان الصف محددًا
- المتبقي من بند 2: قائمة الإخفاء/القفل للآخرين، قناع وعزل، بحث، دمج وتسطيح، سحب داخل المجموعة وخارجها

## الدفعة 0.77 (فوق 0.76)
- 0.76 بناؤه نجح (بناء #82). versionName صار 0.77. لم يُجرَّب البناء
- أدوات اليسار عمودان عائمان فوق اللوحة: الأدوات و«+» أعلاها، وعمود (مقص، لصق، نسخ، تكرار، تدوير 90، قلب أفقي). أُزيل الشعار من الشريط
- «ملاءمة» تترك عرض العمودين فارغًا (`Editor.leftInset`)
- زر «طبقات» انتقل إلى الشريط العلوي، وتبويبات اللوحة أسفلها بأيقونات
- خلفية كريمية (`Soft.cream`) ونقاط تحرير مربعة (النقاط والقلم والبورد)
- مؤجل: زر الرجوع واسم المشروع (لا توجد شاشة مشاريع ولا اسم للمشروع)

## الخطة المتفق عليها (تُنقل إلى أي ملخص نقل)
1. الأزرار والقوائم بلا سحب أفقي (0.76، والحوارات 0.84)
2. لوحة الطبقات مقارنةً بـ vectorcraft: تسمية وحذف وتكرار من اللوحة، قائمة لكل صف بالضغط المطوّل، السحب إلى داخل المجموعة وخارجها، إخفاء الآخرين وقفلهم وإظهار الكل، قناع قص وعزل وتحديد موقع الشكل، بحث وتصفية، دمج وتسطيح وجمع في طبقة وعكس الترتيب
3. طبقات حقيقية وطبقات فرعية (تغيّر ملف المشروع)
- الاقتراب من الصورة المرجعية: أدوات اليسار عمودان عائمان و«+» أعلاها، زر اللوحة في الشريط العلوي، تبويبات اللوحة أسفلها، الخلفية الكريمية، النقاط المربعة، زر الرجوع واسم المشروع

## النسق

### الهدف
تقليل الازدحام: شاشة الرسم للوحة، والباقي يظهر عند الحاجة (نمط Canva وProcreate وFigma موبايل).

### الوضع الحالي (فُحص في 0.156)
- الأدوات في `Tool` (16): Select، Circle، Square، Line، Corner، Point، Pen، Board، Builder، Squares، Pencil، Knife، Measure، Gradient، LivePaint، Slice
- أدوات ليست في `Tool`: «انحناء» (Pen مع `curvature`)، و«نص»، وحوارات الأشكال (مستطيل، قطع ناقص، قوس، حلزون، مضلع، نجمة)، وأوضاع `BrushMode` داخل Pencil: ممحاة، ممحاة المسار، مقص، فرشاة الكتلة، و7 للتشويه (تقشير، تبلور، تجعيد، دفع، دوّامة، تقعير، انتفاخ)
- `ToolRail`: أزرار سريعة (تحديد، نقاط، قلم، قلم حر، دائرة، مربع، نص) قابلة للإخفاء عبر `UiPrefs.hiddenQuick`، ثم «كل الأدوات» يكشف 4 مجموعات (أشكال، رسم، تعديل، تشويه). زر المجموعة يحمل أيقونة الأداة المستعملة ومؤشر `more`
- `ContextBar`: صف خيارات لكل أداة. مع أداة التحديد: تحديد، نمط، محاذاة، تحويل، دمج، مسار، تأثير، ترتيب، تكرار، حذف. الصف يلتف إلى سطر ثانٍ (`FlowRow`)
- الأشرطة: `MainBar` (4 تبويبات) و`ToolRail` و`BottomDock` و`ContextBar` و`BuilderBar`/`PointBar`/`MultiSelectBar`
- لا يوجد `strings.xml` ولا مجلد `res/values`
- أرقام 0.156: `Bars.kt` 552 سطرًا، `MainActivity.kt` 1004؛ قيم dp يدوية خارج `Dimens`: 23 سطرًا (28 قيمة)؛ `Color(0x…)`: 46 سطرًا (50 قيمة)، لا شيء منها في `Colors.kt` (منطق تدرجات لا لوحة ألوان)، و`SelectColor` = 0xFF2563EB خاص في `CanvasArea.kt`؛ `contentDescription = null`: 8 مواضع، لا شيء منها في `IconButtons.kt`

### المبادئ
- شريط سياق واحد ظاهر لكل حالة، بالأولوية: نقاط محددة ← تحديد متعدد ← بناء ← سياق عام
- 5 عناصر ظاهرة كحد أقصى، والاستثناء شريط الأدوات (6). الباقي تحت «⋯»
- الأدوات الثانوية مطوية في مجموعات، مع مثلث صغير في زاوية الزر يدل على وجود بدائل. الضغطة الطويلة تفتح المجموعة في الأزرار التي عليها المثلث، وتُظهر التلميح في بقية الأزرار
- الأشرطة كبسولات عائمة شفافة، لا خلفية كاملة العرض
- الأزرار 40dp على الأقل (`Dimens.touch`)، و48dp للأساسية (`Dimens.touchBig`)، والمسافة pad8
- لا نص تحت الأيقونة إلا في الأساسية، والتلميح بضغطة طويلة
- أثناء السحب والرسم تخفت الأشرطة إلى alpha 0.3 وتعود عند الرفع
- لون تفعيل واحد (cyan أو `SelectColor`)، والباقي أبيض شفاف

### قواعد التنفيذ
- كل دفعة تحدّث `docs/STATUS.md` و`docs/COMPARISON.md` وversionName
- لا تُحذف أي ميزة. ما يُخفى يبقى متاحًا في ضغطتين على الأكثر، ويبقى في «بحث»
- يُعرض المضمون والخطة قبل التعديل

## PATCH الباقية
- [x] U3 (0.157): تقسيم `Bars.kt` إلى `ContextBar.kt` و`SelectionMenus.kt` دون تغيير السلوك
- [x] U1+U2 (0.158): المجموعات الست وشريط التحديد
  - U1 تجميع الأدوات في 6 مجموعات (`ToolRail.kt` و`BottomDock.kt` وتلميحات `MainActivity`):
    - تحديد: Select، Point
    - أشكال: Circle، Square، Line، Corner، Squares، ومعها نص وحوارات الأشكال (مستطيل، قطع ناقص، قوس، حلزون، مضلع، نجمة)
    - قلم: Pen، انحناء، Pencil، Knife، ومعها أقسام: مسح (ممحاة، ممحاة المسار)، قص (مقص)، كتلة، تشويه (الأوضاع السبعة)
    - بناء: Builder، LivePaint، Gradient
    - قياس: Measure، Slice
    - لوحة: Board
  - U2 في `ContextBar` مع التحديد: «نمط» و«تحويل» و«ترتيب» ظاهرة، و«⋯» تضم تحديد ومحاذاة ودمج ومسار وتأثير وتكرار، و«حذف» منفصلة بلون أحمر باهت (5 ظاهرة)
- [ ] U4 نقل قيم dp إلى `Dimens` والألوان إلى ثوابت في `Colors.kt`
- [x] U5 خفوت الأشرطة أثناء السحب (0.160)
- [x] U6 `contentDescription` للأزرار والصور خارج `IconButtons.kt` (0.160)
- [ ] U7 (اختياري) نقل النصوص إلى `strings.xml`

## الدفعة 0.76 (فوق 0.75)
- 0.75 بناؤه نجح (بناء #81). versionName صار 0.76. لم يُجرَّب البناء
- الصفوف السفلية تلتف إلى سطر ثانٍ بدل السحب، وأوامر التحديد جُمعت في قوائم أقل
- الشريط العلوي: تراجع، إعادة، %، حذف، «المزيد» (قص، نسخ، ملاءمة، لصق، مساعدة)
- `IconTap(more = true)`: زاوية صغيرة داخل الزر بدل «▴»
- شريط اليسار أعرض (68dp) وبهامش حول الزر النشط

## الدفعة 0.75 (فوق 0.74)
- 0.74 بناؤه نجح. versionName صار 0.75. لم يُجرَّب البناء
- `BottomDock.kt` جديد: أُزيل الصفّان الثابتان أسفل الشاشة، وكل ما في أسفل اللوحة صار مكدسًا فوقها
- أزرار دائرية: «+» و«طبقات» و«أوامر» (للتحديد والنقاط) و«القائمة» (الشريط الرئيسي القديم)
- خيارات باقي الأدوات تظهر تلقائيًا، وكذلك مع العصا واللاسو والقطارة والعزل وعدة نقاط
- الصفّان يبقيان مركّبين وهما مخفيان كي يجد «بحث» أوامرهما
- خطة الاقتراب من الصورة: 0.76 أدوات اليسار عمودان عائمان و«+» أعلاها و«…» وزر اللوحة في الشريط العلوي؛ 0.77 تبويبات اللوحة أسفلها والخلفية الكريمية والنقاط المربعة

## الدفعة 0.74 (فوق 0.73)
- 0.73 بناؤه نجح (بناء #79 مطبّق في المستودع). versionName صار 0.74. لم يُجرَّب البناء
- «طبقات»: شجرة مجموعات متداخلة بسهم انطواء، ونسبة % لكل صف (لمسها: 100/75/50/25/10/0)، والمحدد برتقالي ومجموعته بلون فاتح
- رأس التبويب: «تحديد» (تحديد متعدد) و«+» (تجميع، وإضافة شكل أو نص)
- `AddButton.kt` جديد: «+» دائري أسفل يسار اللوحة، يرتفع عند ظهور شريط سفلي
- `Editor.setOpacityOf(ids, percent)`: و`setOpacity` صار يستدعيها
- لا توجد «طبقة فارغة» في نموذج Marlin، لذا «+» يضيف أشكالًا لا طبقات
- محدودية قديمة: سحب شكل لتجاوز مجموعة مطوية يحتاج خطوة لكل عضو فيها

## الدفعة 0.73 (فوق 0.72)
- 0.72 بناؤه نجح (بإبلاغ المستخدم). versionName صار 0.73. لم يُجرَّب البناء
- `TopBar.kt` جديد: شريط زجاجي فاتح عائم أعلى اللوحة (قابل للتمرير أفقيًا): «تراجع»، «إعادة»، حبة «%» تفتح (ملاءمة، كل اللوحات، 25/50/100/200/400%)، «ملاءمة»، «قص»، «نسخ»، «لصق»، «حذف»، «؟» (حوار مساعدة جديد)
- `Glass.kt` جديد: `Modifier.glass(shape, dark)` سطح شبه شفاف (فاتح أو داكن) بحدّ رفيع وظل، و`GlassDivider` فاصل رفيع بين المجموعات. لا blur حقيقي للخلفية (مؤجل)
- `IconTap` صار فيه `dark` (أيقونات بيضاء على الزجاج الداكن)
- `PointBar` و`MultiSelectBar` أُعيد صبغهما: كبسولة داكنة زجاجية بأيقونات بيضاء وفواصل بين المجموعات
- `Editor`: حافظة داخلية جديدة (`copySelected`، `cutSelected`، `pasteClip`، `canPaste`) ولصق بإزاحة 40 (القص يلصق في مكانه أول مرة)، و`zoomTo(نسبة)` حول منتصف العرض
- تقليل التكرار: أُزيل «تراجع» و«إعادة» من `MainBar` (صارا في الشريط العلوي ويبقيان في «بحث»)، وزر «نسخ» في شريط التحديد صار «تكرار» (وظيفته نفسها: نسخة مزاحة) كي لا يلتبس بنسخ الحافظة
- نُقلت إزاحة ملاحظة الإرشاد و`CornerPanel` وشريحة زاوية العرض إلى أسفل الشريط العلوي
- أيقونة «لصق» و«؟» والحبة «%» مكتوبة بنص لأن أيقونات Lucide المناسبة غير مؤكدة الوجود
- مؤجل: 0.74 شجرة الطبقات بالانطواء والعتامة % وزر «+»، blur حقيقي للخلفية، تحويل نقطة إلى «زاوية»، تحويل عدة نقاط معًا

## الدفعة 0.72 (فوق 0.71)
- 0.71 بناؤه نجح (بناء #77 مطبّق في المستودع؛ نتيجة الألوان لم يؤكدها المستخدم). versionName صار 0.72. لم يُجرَّب البناء
- `PointBar.kt` جديد: شريط عائم أسفل اللوحة لأداة «نقاط» يظهر عند وجود شكل محدد ويختفي بانزلاق ناعم: «إضافة نقطة»، «نقطة ناعمة/حادة»، «مقابض مستقلة»، «مقص»، «حذف نقطة»، «حذف الشكل»
- `Editor.addPointAfterActive()` جديدة: تضيف نقطة في منتصف المقطع بعد النقطة النشطة عبر `addPointAt` الموجودة (المس مقطعًا لإضافة نقطة بقي كما هو)
- المنطق كله كان موجودًا (حذف نقطة، مقص، ناعمة/حادة، مقابض مستقلة، حذف الشكل)، فالدفعة واجهة فقط. صف `ContextBar` لأداة النقاط بقي كما هو (عدة نقاط، دمج، حذف النقاط)
- أيقونة «إضافة نقطة» = lucide plus (مستعملة أصلًا)
- مؤجل: 0.73 شريط علوي عائم، تحويل نقطة إلى «زاوية» بمقابض مستقلة بنوع ثالث، تحويل عدة نقاط معًا

## الدفعة 0.71 (فوق 0.70)
- 0.70 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.71. لم يُجرَّب البناء
- `LayersPanel.kt` جديد: `SidePanel` لوحة جانبية عائمة تنزلق من اليمين بنبض (عرضها حتى 290dp، أقصاها 80% من اللوحة)، وبثلاثة تبويبات: «طبقات» و«نمط» و«مكتبة»
- «طبقات»: صف لكل شكل بمصغّرة (رسم مسار الشكل بلونه)، وعين وقفل بضغطة، ومقبض لسحب الترتيب (كل ارتفاع صف = خطوة `moveLayer`)، وصف مجموعة بعين وقفل. المحدد بخلفية بنفسجية خفيفة
- «نمط»: اختصارات مظهر، اللون، ظل وتوهج، مزج، إعادة التلوين، عرض متغير، رؤوس الأسهم (تُفتح حواراتها الموجودة، وتتعطل بلا تحديد)
- «مكتبة»: قائمة الرموز بإدراج بلمسة، و«إدارة الرموز» تفتح الحوار
- زر «طبقات» في الشريط صار يفتح اللوحة ويغلقها بدل الحوار. `LayersDialog.kt` بقي في المشروع بلا استعمال
- بحثت عن مكتبات squircle (stoyan-vuchev/squircle-shape، c5inco/smoother، ProShape): كلها أشكال زوايا فقط وعندنا `SquircleShape`، فلم تُضَف تبعية
- مؤجل: 0.72 شريط سياقي سفلي لأدوات النقاط، 0.73 شريط علوي عائم، تثبيت اللوحة جنب اللوحة على الشاشات العريضة، تبويب قوالب

## الدفعة 0.70 (فوق 0.69)
- 0.69 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.70. لم يُجرَّب البناء
- `SoftUi.kt` جديد: `SoftDialog` (بطاقة squircle عائمة تنبثق بنبض، بنفس خانات AlertDialog)، و`SoftButton` (حبة ناعمة، والتأكيد بتدرّج)، و`SoftField` (حقل بلا إطار، حلقة عند التركيز)، و`SoftCheckbox` و`SoftRadio` و`SoftChip` و`SoftSurface`
- كل الحوارات الـ 15 (الطبقات، اللون، المظهر، الزاوية، التصدير، النص، إعادة التلوين، الظل والتوهج، منسّق الشعار، الرموز، المزج، المعاينة، بحث الأوامر، الأرقام، النص القصير، الشبكة) حُوّلت بتغيير الأسماء فقط، بلا مكتبات جديدة
- `MultiSelectBar.kt` جديد: شريط عائم أسفل اللوحة يظهر عند وجود تحديد أو عند تفعيل «تحديد متعدد»: زر الوضع وعدّاد وتحديد الكل وإلغاء التحديد. زر «تحديد متعدد» أُزيل من صف التحديد وبقي قابلًا للبحث
- `CornerPanel` و`RotateView` و`SelectionShortcuts`: صارت على `SoftSurface` بدل Surface
- `Soft.danger` للأخطاء بدل لون Material
- ما زال في المشروع: `Text` و`Icon` و`MaterialTheme` (لا مظهر لها)، وتبقى مكتبة material3 في Gradle

## الدفعة 0.69 (فوق 0.68)
- 0.68 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.69. لم يُجرَّب البناء
- إعادة تصميم الواجهة بأسلوب Marlin الخاص (بلا Material): حواف ناعمة وأشكال squircle وأسطح عائمة بظل خفيف وحركة نابضة عند اللمس. لا رفع للـ BOM ولا مكتبات جديدة
- `Soft.kt` جديد: ألوان `Soft`، و`SquircleShape` (قطع زائد)، و`Modifier.floating`، و`SoftMenu` (لوحة منبثقة بدل DropdownMenu، فوق الزر أو بجانبه)
- `IconTap`: شكل squircle، ضغطة نابضة، والنشط بتدرّج بنفسجي مع توهج، و«outlined» صار تعبئة خفيفة بلا إطار
- `ToolRail`: شريط عائم بحواف ناعمة، أضيق (60dp)، بلا نص «Marlin»
- `Bars`: كل صف أزرار حبة عائمة تُمرَّر أفقيًا، والقوائم عبر `SoftMenu`
- `MainActivity`: خلفية `Soft.mist`، ونص التلميح لاصقة عائمة أعلى الوسط
- مؤجل: شريط سياقي مستقل لـ«تحديد متعدد» (ما زال أول زر في صف التحديد)، واستبدال الحوارات (AlertDialog) بالتصميم الجديد، وألوان اللوحات

## الدفعة 0.68 (فوق 0.67)
- 0.67 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.68. لم يُجرَّب البناء
- تدوير العرض (Rotate View): العرض فقط يدور حول وسط القماش، والرسم لا يتغير. «عرض»: «تدوير العرض +15°» و«-15°» و«+90°» و«العرض مستقيمًا (0°)» و«تدوير بإصبعين» (إيقاف افتراضيًا حتى لا يدور العرض عند التكبير)
- لاصقة «العرض N° ✕» أعلى اليسار تظهر ما دام العرض مائلًا، ولمسها يعيده 0° (بدل بوصلة vectorcraft). الزاوية تُطبَّع إلى (-180, 180] كما في `view.rotate`. «ملاءمة» تعيده مستقيمًا
- التحويل: الشاشة = offset + دوران(viewAngle، العالم × scale). `Editor.toWorld` و`toScreen` الجديدة، وكل اللمس والرسم عبرهما. التكبير والتحريك بإصبعين لا يتغيران. التدوير بإصبعين حول مركز الإصبعين (`calculateRotation`)
- المسطرة وأدلتها تُخفى والعرض مائل (محاذية للشاشة). أزرار الاختصارات تتبع صندوق التحديد كما يظهر على الشاشة
- ملفات: `RotateView.kt` جديد، وتعديل `Editor.kt` و`CanvasArea.kt` و`SelectionShortcuts.kt` و`Bars.kt` و`MainActivity.kt` و`app/build.gradle.kts` والتوثيق
- مؤجل: أداة السحب بمحاذاة Shift (15°)، تدوير العرض إلى التحديد، حفظ الزاوية في المشروع، المسطرة مع العرض المائل

## الدفعة 0.67 (فوق 0.66)
- 0.66 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.67. لم يُجرَّب البناء
- تحديد عدة زوايا: زر «متعدد» في لوحة الزاوية. وهو مفعّل، لمس مقبض آخر يضيفه للتحديد (ولمسه ثانية يزيله) بدل الاستبدال. المقابض المحددة كلها برتقالية، واللوحة تعرض «زوايا محددة: N»
- النوع والقيمة (+ و− والرقم) وتفعيل/تعطيل و«حادة» والضغط المطوّل تُطبَّق على كل المحددة بلقطة تراجع واحدة. تعطيل/تفعيل يتبع حالة الزاوية الأولى. الحد الأقصى لكل زاوية يبقى حدها. زر «النوع» في الشريط يبدّل نوع المحددة كلها. «تطبيق على الكل» يبقى كما هو
- المرجع: `addon.pathtools.cornerSet` في vectorcraft (نصف القطر والنوع على الزوايا المحددة). سحب مقبض يغيّر زاويته وحدها، ولمس مقبض خارج المجموعة يبدأ مجموعة جديدة. إيقاف «متعدد» يترك المقبض النشط وحده
- ملفات: تعديل `Editor.kt` و`CanvasArea.kt` و`CornerPanel.kt` و`app/build.gradle.kts` والتوثيق. زر «متعدد» بلا أيقونة (يظهر باسمه كأزرار النوع)
- مؤجل: نسخ إعدادات زاوية ولصقها (ليس في vectorcraft)، معرض الأشكال الجاهزة، سحب المجموعة معًا

## الدفعة 0.66 (فوق 0.65)
- 0.65 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.66. لم يُجرَّب البناء
- مقابض زوايا حية (Live Corners) في أداة «تحديد» لشكل واحد: دائرة زرقاء داخل الشكل على منصّف كل زاوية. تُحسب من الهندسة فتبقى دقيقة مع التكبير والتحريك والتدوير، وتختفي بإلغاء التحديد، وتختفي زاوية أقصر ضلعيها أقل من نحو 66dp على الشاشة. «عرض» ← «مقابض الزوايا» تخفيها كلها
- السحب يغيّر نصف القطر فورًا والمقبض النشط برتقالي. المنطق منقول من `tools/src/corners.rs` و`geom/src/corners.rs`: موضع المقبض `on_bisector` (على بعد max(r/sin، الحد الأدنى) وبحد نصف الضلع الأقصر) وتغيّر القطر `radius_change` = (الحركة · (u+v)) · sin / (2+2cos). عند تزاحم مقبض مع مقبض الإطار يفوز الأقرب للإصبع
- الضغط المطوّل على المقبض يبدّل النوع: مدوّرة ← مقطوعة ← مقعّرة
- لمس المقبض يفتح لوحة صغيرة أعلى اللوحة (لا تحجز مساحة): النوع، القيمة رقمًا مع + و−، تفعيل/تعطيل الزاوية (مقبضها يصير حلقة فارغة)، «حادة» لهذه الزاوية، «تطبيق على الكل»، إغلاق
- الحد الأقصى لكل زاوية هو `Corner.maxRadius` الموجود (0.48 من أقصر ضلعيها) فلا تتداخل. تبقى متجهات قابلة للتعديل
- التراجع والإعادة يشملان كل ذلك (لقطة قبل كل تغيير، وسحب واحد = لقطة واحدة)
- `Corner` صار يحمل اتجاهي ضلعيه (`u` و`v`) وطول الأقصر (`side`). `Shape.cornersOff` جديد ويُحفظ في المشروع (`Project.kt`)، وتنسخه `Repeats.kt` مع `cornerKinds`
- ملفات: `CornerHandles.kt` (هندسة بلا واجهة) و`CornerPanel.kt` جديدان؛ تعديل `Corners.kt` و`Model.kt` و`Project.kt` و`Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`Icons.kt` و`Repeats.kt` و`MainActivity.kt`
- مؤجل إلى 0.67: تحديد عدة زوايا وتطبيق النوع عليها، نسخ إعدادات زاوية ولصقها، معرض الأشكال الجاهزة

## الدفعة 0.65 (فوق 0.64)
- 0.64 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.65. لم يُجرَّب البناء
- أيقونات Lucide بلا أسماء في الشريط الأيسر والشريطين السفليين والقوائم وأزرار الإطار، والاسم يظهر بالضغط المطوّل (`IconButtons.kt`). القيم (الحجم، السُمك، المسافة) تبقى مكتوبة تحت الأيقونة
- جدول الأيقونات في `Icons.kt` حسب اسم الزر، وأسماؤها مطابقة لملفات `icons-lucide-android` 2.2.1. زر بلا أيقونة في الجدول يظهر باسمه، فأضف سطرًا له مع كل زر جديد
- «بحث» أول الشريط السفلي (`CommandSearch.kt`): يبحث في أوامر الأزرار الظاهرة حاليًا (أوامر الشكل بعد تحديده)
- مؤجل: أزرار نوافذ الإعدادات والطبقات تبقى نصًا

## الدفعة 0.64 (فوق 0.63)
- 0.63 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.64. لم يُجرَّب البناء
- «عرض» ← «عرض الخطوط» (Outline view): الأشكال خطوط سوداء رفيعة بلا تعبئة ولا ظل ولا قناع، كما في `renderer/paint.rs` (`opts.outline` ثم `hairline`). للعرض فقط ولا يُحفظ ولا يمس التصدير
- «ملف» ← «مشاركة»: صورة PNG بخلفية بيضاء، مقصوصة على الرسم، وأطول ضلع 2048، عبر FileProvider من ذاكرة التطبيق المؤقتة
- ملفات: `Share.kt` و`res/xml/share_paths.xml` جديدان، وتعديل `Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`AndroidManifest.xml` و`app/build.gradle.kts` والتوثيق
- مشاركة SVG وPDF: أُنجزت في 0.124

## الدفعة 0.63 (فوق 0.62)
- 0.62 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.63. لم يُجرَّب البناء
- إطار التحديد يظهر تلقائيًا في أداة التحديد: ثماني نقاط ودائرة تدوير (كود «تحويل حر» الموجود). الخط المفرد يبقى بمقبض طرفه، وزر «تحويل حر» يظهر له فقط. زرا «ميل» و«نسبة» يظهران مع الإطار
- حُذف مقبض الركن الواحد للمجموعة، والأشكال الصغيرة: اللمس الأقرب للمركز يحرّك ولا يحجّم
- أزرار مختصرة تتبع الإطار (`SelectionShortcuts.kt`): تكرار، حذف، قلب أفقي وعمودي، +90° و-90°، للمقدمة، للخلف، وتجميع وفك التجميع عند تحديد شكلين أو أكثر. كلها دوال موجودة
- تغيّر: سحب ركن الدائرة أو المربع لا يلتقط على السناب كمقبضه القديم
- مؤجل: بقاء الإطار مائلًا بعد التدوير

## الدفعة 0.62 (فوق 0.61)
- 0.61 بناؤه أخضر (بإبلاغ المستخدم، وهذا يؤكد 0.60 أيضًا). versionName صار 0.62. لم يُجرَّب البناء
- أداة «انحناء» (Curvature): «رسم» ← «انحناء». المس لوضع نقاط فيمرّ المنحنى بها تلقائيًا، واسحب بعد اللمس لتحريك النقطة الأخيرة، والمس النقطة الأولى أو «إغلاق» للإغلاق، و«إنهاء» للمسار المفتوح، والتراجع يحذف نقطة
- المنطق منقول من `tools/src/draw2.rs`: `arc_handle` و`smooth_handles` (كل ثلاث نقاط على دائرة، وتقصير المقبض في الانعطاف الحاد) و`end_handle` (مقبض واحد لطرف المسار المفتوح) و`curvature_spline` (نقطتان خط مستقيم)
- هي وضع في أداة القلم نفسها (`Editor.curvature`) بلا قيمة Tool جديدة؛ المسار الناتج شكل حر كالقلم، والمفتوح يصير خطًا بسُمك الخط العادي
- ملفات: `Curvature.kt` جديد، وتعديل `Editor.kt` و`ToolRail.kt` و`MainActivity.kt` و`CanvasArea.kt` و`app/build.gradle.kts` والتوثيق
- مؤجل: تعديل مسار موجود بالأداة (`curvature_move` وإضافة/حذف/تنعيم نقطة)، زاوية بالنقر مع Alt (`corner`)، `EndCurve` (متابعة من طرف مسار محدد)، معاينة الجزء التالي قبل اللمس

## الدفعة 0.61 (فوق 0.60)
- 0.60 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.61. لم يُجرَّب البناء
- أربع فرش جديدة في «تعديل»: «دفع» (Warp) و«دوّامة» (Twirl) و«تقعير» (Pucker) و«انتفاخ» (Bloat). أوضاع `BrushMode` جديدة بلا قيم Tool جديدة
- المنطق منقول من `displace` في `tools/src/distort/liquify.rs`: Warp يدفع بمقدار `c - prev` (مركز الـ dab السابق)، Twirl يدوّر حول المركز بمعدل 40° × الشدة × السقوط × 0.25، Pucker يسحب نحو المركز بـ 0.2، Bloat يدفع للخارج بـ 0.1 × نصف القطر. الشدة 0.5 والمقابض والنقاط كلها تتأثر
- Simplify منقول من `simplify` (الافتراضي 50): بعد السحب تُحذف النقاط المسطّحة داخل منطقة الفرشاة فقط، وتسامحه = 50/100 × تباعد التفصيل × 0.02
- تغيّر في 0.60: النتيجة «لا شيء تحرّك» تُحسب من حركة النقاط لا من التقسيم وحده (كما في vectorcraft)
- ملفات: تعديل `Liquify.kt` و`Eraser.kt` و`Editor.kt` و`MainActivity.kt` و`ToolRail.kt` و`app/build.gradle.kts` والتوثيق
- ملاحظة: يُسقط القناع (mask) عن الشكل المعدَّل كباقي أدوات الفرش
- مؤجل: التكرار عند تثبيت الفرشاة (`holds` في Twirl وPucker وBloat)، خيارات الفرشاة (الشدة والتفصيل والتبسيط ومعدل Twirl)، ضغط القلم، معاينة الدائرة، Puppet Warp

## الدفعة 0.60 (فوق 0.59)
- 0.59 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.60. لم يُجرَّب البناء
- ثلاث فرش جديدة في «تعديل»: «تقشير» (Scallop) و«تبلور» (Crystallize) و«تجعيد» (Wrinkle). تُرسم بأوضاع `BrushMode` الثلاثة الجديدة (لا قيم Tool جديدة)
- اسحب على حدّ شكل (أو أشكال محددة؛ بلا تحديد تعمل على الكل). المنطق منقول من `tools/src/distort/liquify.rs`: النقاط المتباعدة (dabs)، وتقسيم المقاطع تحت الفرشاة، وسقوط الأثر `(1 - r²)²`، وضجيج ثابت من hash لرقم الضربة والنقطة (`displace` و`apply_dab`)
- قيم vectorcraft الافتراضية: الشدة 0.5، التعقيد 1، التفصيل 2، التجعيد أفقي 0 وعمودي 1، المقابض والنقاط كلها تتأثر. قطر الفرشاة = 4 × زر «الحجم» (32 / 80 / 192)
- ملفات: `Liquify.kt` جديد، وتعديل `Eraser.kt` و`Editor.kt` و`MainActivity.kt` و`ToolRail.kt` و`app/build.gradle.kts` والتوثيق
- ملاحظة: يُسقط القناع (mask) عن الشكل المعدَّل كباقي أدوات الفرش
- مؤجل: Warp وTwirl وPucker وBloat (من العائلة نفسها)، خيارات الفرشاة (الشدة والتعقيد والتحكم بالقطر)، Simplify، الضغط، معاينة الدائرة

## الدفعة 0.59 (فوق 0.58)
- 0.58 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.59. لم يُجرَّب البناء
- أداة الحلزون (Spiral): «أشكال» ← «حلزون». حوار: نصف القطر، عدد اللفات (0.25 إلى 50)، التباعد (1 = منتظم)، النسبة الداخلية، سُمك الخط، الاتجاه، المركز
- المنطق منقول من `spiral_configured` في `geom/src/shapes.rs` (الخطوات وطول المقابض والحدود كما هي). الحلزون مسار مفتوح يتحول إلى شكل معبّأ بسُمك الخط (`strokeOutline`) كأي خط في Marlin
- ملفات: `Spiral.kt` جديد، وتعديل `Editor.kt` و`ToolRail.kt` و`MainActivity.kt` و`app/build.gradle.kts` والتوثيق
- مؤجل: السحب على اللوحة، تعديل المعاملات بعد الصنع (حلزون حي)، حلزون اللوغاريتمي بنسبة التضاؤل (`spiral`)

## الدفعة 0.58 (فوق 0.57)
- 0.57 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.58. لم يُجرَّب البناء
- قناع الشفافية (Opacity Mask): «دمج» ← «قناع الشفافية». الشكل الأمامي في التحديد هو القناع، وسطوعه (أوزان vectorcraft 0.2126/0.7152/0.0722) يحدد شفافية الأشكال الخلفية: الفاتح يُظهر والداكن يُخفي. المنطق منقول من `OpacityMask` و`mask_value`
- «إطلاق قناع الشفافية» يعيد القناع شكلًا فوق شكله. «عكس قناع الشفافية» يقلب السطوع. «تبديل القص»: مع القص ما خارج القناع مخفي، وبدونه ظاهر
- يتحرك القناع مع شكله عند النقل والتدوير والقلب والتحويل الحر. يُحفظ في المشروع ويُرسم في الشاشة وPNG وPDF وSVG (`mask` بـ luminance)
- القناع بلونه أو تدرجه فقط (المظهر المتعدد يُهمل). لا يُصنع على شكل له قناع
- ملفات: `OpacityMask.kt` جديد، وتعديل `Model.kt` و`Project.kt` و`Repeats.kt` و`CanvasArea.kt` و`Export.kt` و`Editor.kt` و`Bars.kt` و`app/build.gradle.kts` والتوثيق
- مؤجل: تحرير فني للقناع بعد الصنع، قناع على مجموعة، بقاء القناع بعد العمليات المنطقية وتحويل لكل شكل والتشويه (قد يسقط)، قناع من لوحة الشفافية، EPS

## الدفعة 0.57 (فوق 0.56)
- 0.56 بناؤه أخضر (بإبلاغ المستخدم). versionName صار 0.57. لم يُجرَّب البناء
- المحاذاة إلى Key Object: «محاذاة» ← «محاذاة إلى المفتاح» تجعل أعلى شكل محدّد (من شكلين فأكثر) هو المفتاح؛ «إلغاء المفتاح» تلغيه. المنطق منقول من vectorcraft (`align` و`key_root` في `cmd/object/align.rs`)
- مع مفتاح: أزرار الحواف الستة تحاذي الأشكال الأخرى إلى صندوق المفتاح، والمفتاح (ومجموعته) لا يتحرك. خطوة تراجع واحدة
- المفتاح يزول وحده إذا خرج من التحديد أو نزل التحديد عن شكلين. يُرسم إطاره أحمر
- ملفات: `KeyObject.kt` جديد، وتعديل `Editor.kt` و`Bars.kt` و`CanvasArea.kt` و`app/build.gradle.kts` و`docs/STATUS.md` و`docs/COMPARISON.md`
- مؤجل: تعيين المفتاح بالنقر على شكل محدّد، مفتاح للأدلة وللنقاط، التوزيع من المفتاح

## الدفعة 0.56 (فوق 0.55)
- 0.55 بناؤه أخضر (بناء #58). versionName صار 0.56. لم يُجرَّب البناء
- أدلة المحاذاة (ومعها السناب) كانت موجودة من قبل؛ هذه الدفعة تضيف الناقص من Smart Guides في vectorcraft (`align_rects` و`even_spacing` و`gap_marks` في `guides/targets.rs`)
- خطوط المحاذاة صارت محدودة: تمتد من الشكل الذي تحاذيه إلى الشكل المتحرك بدل أن تقطع اللوحة كلها (خطوط الشبكة والمساطر تبقى كاملة)
- أدلة المسافات: أثناء تحريك شكل، إن لم يحاذِ شيئًا على محور، ينجذب خلال التسامح إلى مسافة مساوية بين شكلين من صفّه (أو بين جاريه) وتُعلَّم الفجوات المتساوية بخط وعلامتين. زر «أدلة المسافات» في «عرض» (مفعّل افتراضيًا)
- ملفات: `SmartGuides.kt` جديد، وتعديل `Snapping.kt` و`Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`app/build.gradle.kts` و`docs/STATUS.md`، وملف جديد `docs/COMPARISON.md` (مقارنة مع vectorcraft، يُحدَّث كل دفعة)
- مؤجل: تسميات الأدلة، Snap to Last Location، أدلة المسافات أثناء تغيير الحجم أو الرسم

## الدفعة 0.55 (فوق 0.54)
- 0.54 بناؤه أخضر (بناء #57). versionName صار 0.55. لم يُجرَّب البناء
- Transform Each (تحويل ← «تحويل لكل شكل»): كل شكل محدّد يُكبَّر ويُدار ويُزاح حول مركز صندوقه. المنطق منقول من vectorcraft (`transform_each_as` في `menucmds.rs`)
- القيم: تكبير أفقي وعمودي %، إزاحة أفقية وعمودية، تدوير بالدرجات (موجب مع عقارب الساعة)
- عشوائي: كل قيمة بنسبة عشوائية لكل شكل (التكبير من 100% نحو القيمة، والإزاحة والتدوير بين −القيمة و+القيمة)، ببذرة ثابتة كما في vectorcraft. التكبير الأفقي والعمودي المتساويان يشتركان في سحبة واحدة
- نسخ: يضيف نسخًا محوَّلة ويحدّدها بدل تعديل الأصل. معاينة حية خلف النافذة، وخطوة تراجع واحدة
- التكبير صفر مرفوض. بلا قيم تغيّر شيئًا لا يُسجَّل شيء
- ملفات: `TransformEach.kt` جديد، وتعديل `Editor.kt` و`Bars.kt` و`MainActivity.kt` و`app/build.gradle.kts` و`docs/STATUS.md`
- مؤجل: نقطة مرجعية (اليوم الوسط فقط)، الانعكاس، وضع Absolute، تحويل الأنماط، تكبير السُمك

## الدفعة 0.54 (فوق 0.53)
- 0.53 بناؤه أخضر (بناء #56). versionName صار 0.54. لم يُجرَّب البناء
- مقص: وضع جديد `BrushMode.Scissors` يشارك أداة القلم الحر، وزر «مقص» في مجموعة «تعديل». المس حدّ شكل فيُقصّ هناك (المنطق منقول من vectorcraft: path.split وSubPath::cut_at)
- مغلق: يصير خطًّا مفتوحًا بسُمك الخط (مثل cutAtPoint). مفتوح: ينقسم إلى شكلين. الأطراف لا تُقصّ. قرب نقطة (نصف التسامح) يمرّ القص بها، وإلا تُضاف نقطة عند أقرب موضع
- للأشكال ذات المسار الواحد فقط. السحب لا يفعل شيئًا، واللمسة وحدها تقصّ
- ممحاة: زر «عكس» يبقي ما تمسحه فقط (Intersect بدل Difference). يُلغى عند تبديل الأداة
- ملفات: `Scissors.kt` جديد، وتعديل `Eraser.kt` و`Editor.kt` و`ToolRail.kt` و`Bars.kt` و`MainActivity.kt` و`CanvasArea.kt` و`app/build.gradle.kts` و`docs/STATUS.md`

## الدفعة 0.53 (فوق 0.52)
- 0.52 بناؤه أخضر (بناء #55، بعد إصلاح setters). versionName صار 0.53. لم يُجرَّب البناء
- ثلاثة أوضاع تشارك أداة القلم الحر (`Tool.Pencil` + `editor.brush.mode`)، وتظهر في مجموعة «تعديل»: «ممحاة» و«ممحاة المسار» و«فرشاة الكتلة». «قلم حر» في «رسم» يعيد الوضع العادي
- الحجم: زر يدور بين صغير 8 ووسط 20 وكبير 48 (وحدات اللوحة)
- الممحاة: تطرح مسار الإصبع من الأشكال المحدّدة، وبلا تحديد من كل الأشكال. الشكل الذي يُمسح كله يُحذف. سحبة واحدة = خطوة تراجع
- ممحاة المسار: تحذف من حدّ الشكل ما يقع ضمن نصف الحجم من خط الإصبع؛ المتبقي يصير خطوطًا بسُمك الخط العادي (يفقد التعبئة)
- فرشاة الكتلة: تنعيم مسار الإصبع (fitStroke)، ثم إن اقترب طرفاه من حدّ شكل (ضمن 1.2×الحجم) ينجذبان إليه بسلاسة، ثم دمج (Union) مع الشكل، ثم تدوير الزوايا الداخلية عند الوصل فقط (إغلاق مورفولوجي محلي)، ثم تبسيط النقاط. بعيدًا عن أي شكل تصير شكلًا جديدًا. الهدف: المحدد، وإلا الأقرب أو المتداخل
- ملفات: `Eraser.kt` جديد، وتعديل `Editor.kt` و`ToolRail.kt` (RailTool صار له active) و`Bars.kt` و`CanvasArea.kt` و`MainActivity.kt` و`app/build.gradle.kts`
- مؤجل: تحكم دقيق بالحجم

## الدفعة 0.52 (فوق 0.51)
- 0.51 بناؤه أخضر (بناء #53، بعد إعادة تشغيل بسبب 429). versionName صار 0.52. لم يُجرَّب البناء
- العصا السحرية: زر في شريط «تحديد»؛ المس شكلًا فيُحدَّد كل ما يشبهه في لون التعبئة أو لون الحدّ أو سُمكه (تسامح اللون 10%). تبقى مفعّلة حتى تُضغط ثانية
- اللاسو: زر في شريط «تحديد»؛ ارسم حلقة حرة بإصبع فيُحدَّد كل شكل داخلها أو يلامسها. إصبعان = تكبير وتحريك
- «تحديد متعدد» يضيف إلى التحديد بدل الاستبدال. يحترمان المخفي والمقفل ونطاق المجموعة
- ملفات: `Select.kt` جديد (PickState وwandPick وlassoSelect وpickGesture)، وتعديل `Editor.kt` (pickable صارت internal وحقل pick) و`CanvasArea.kt` و`Bars.kt` و`app/build.gradle.kts`
- مؤجل: تحكم بنسبة التسامح، الممحاة، Smart Guides

## الدفعة 0.51 (فوق 0.50)
- 0.50 بناؤه أخضر. versionName صار 0.51. لم يُجرَّب البناء
- أيقونات Lucide: `com.composables:icons-lucide-android:2.2.1` (Vector Drawables). تُستدعى من `com.composables.icons.lucide.R` (باسم `LucideR`) لأن `nonTransitiveRClass=true`. شريط الأدوات الأيسر صار بأيقونات Lucide بدل المرسومة يدويًا، و`MenuEntry` له `withIcon(res)`
- إعادة ترتيب شريط التحديد على نمط Illustrator (بلا ميزات جديدة): تحديد، محاذاة، دمج، تحويل (تدوير، قلب، قيم)، تكرار (دائري، شبكي، تناظر)، مسار (توسيع، تضييق، تبسيط، تنعيم، فرشاة، عرض متغير، أسهم، تحويل الحد)، تأثير (تقعير وانتفاخ، Zig Zag، خشونة، التواء، Envelope، ظل وتوهج، أسلوب المزج)، تمازج وتلوين (Blend، Live Paint، تدرج الشبكة، منسّق الشعار)، مجموعة، مسار مركب، ترتيب
- قائمة «تحديد» (متاحة دون تحديد): تحديد الكل، إلغاء التحديد، عكس التحديد، تحديد المتشابه (نفس اللون والتدرج والمظهر وأسلوب التعبئة)، التالي فوق، التالي تحت. تحترم الأشكال المخفية والمقفلة ونطاق المجموعة المفتوحة
- «رسم بياني» انتقل من «ملف» إلى «رمز»
- الأيقونات في القوائم الجديدة فقط؛ بقية القوائم (عرض، ملف، مجموعة، مسار مركب، ترتيب، محاذاة، دمج) بلا أيقونات بعد
- ملفات معدّلة: `Editor.kt` و`Bars.kt` و`ToolRail.kt` و`app/build.gradle.kts`
- مؤجل: أيقونات بقية القوائم، أيقونات عناصر قائمة الأشكال

## الدفعة 0.50 (فوق 0.49)
- 0.49 بناؤه أخضر. versionName صار 0.50. لم يُجرَّب البناء
- التحويل الحر: وضع فوق أداة التحديد (`editor.freeTransformOn`) وليس Tool جديدًا. زر «تحويل حر» في شريط التحديد بعد «قطارة». حدّد شكلًا أو أكثر ثم الزر
- مربع إحاطة بـ 8 مقابض: الأركان تحجّم بنسبة حرة، والأضلاع تمدّد في اتجاه واحد، والدائرة العلوية (36dp) تدوّر حول المركز
- زر «ميل»: سحب مقبض ضلع يميل الشكل. زر «نسبة»: يثبّت النسبة ويقيّد التدوير بـ 15°
- سحبة واحدة = خطوة تراجع واحدة. الدائرة والخط يبقيان كما هما عند التحجيم المنتظم والتدوير، والمربع عند التحجيم المنتظم فقط، وغير ذلك يتحول إلى شكل حر. إصبعان يحرّكان العرض
- `selectTool` يوقف الوضع. المقبضان القديمان (الشكل الواحد والمجموعة) معطّلان أثناء الوضع ويعملان عند إيقافه
- ملف جديد: `FreeTransform.kt`. معدّلة: `Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`app/build.gradle.kts`
- مؤجل: عرض القيم أثناء التحويل، نقطة مرجعية للتحويل

## الدفعة 0.49 (فوق 0.48)
- 0.48 بناؤه أخضر. versionName صار 0.49. لم يُجرَّب البناء
- القطارة: حدّد شكلًا ثم زر «قطارة» ثم المس شكلًا آخر؛ ينسخ اللون والتدرج والحدود (`appearance`) والظلال والمزج ونمط التعبئة إلى المحدد. الخط يأخذ اللون والظلال والمزج فقط. خطوة تراجع واحدة
- المساطر والأدلة (عرض ← المساطر والأدلة): مسطرة أعلى ويسار بصفر عند ركن اللوحة النشطة. اسحب من مسطرة لإنشاء دليل، واسحب دليلًا لتحريكه (أداة التحديد)، وأعده فوق مسطرته لحذفه. عرض ← قفل الأدلة ومسح الأدلة
- الدليل يجذب الحواف والمركز أثناء الرسم والتحريك، وله أولوية على المحاذاة والشبكة والنسبة الذهبية. إحداثياته عالمية فيعمل على كل اللوحات
- الأدلة تُحفظ في مفتاح `guides` الاختياري في JSON (`["v"|"h", at]`) وفي الحفظ التلقائي. لا تدخل في التراجع
- ملف جديد: `Guides.kt`. معدّلة: `Editor.kt` و`CanvasArea.kt` و`Bars.kt` و`Project.kt` و`Autosave.kt` و`MainActivity.kt` و`app/build.gradle.kts`
- مؤجل: عرض الإحداثيات أثناء سحب الدليل، التقاط المظهر من الصور

## الدفعة 0.48 (فوق 0.47)
- versionName صار 0.48. لم يُجرَّب البناء
- منسّق الشعار (مسار ← منسّق الشعار، يلزم تحديد عنصرين أو أكثر): الأكبر مساحة هو الشعار والباقي نص (شكل واحد لكل مجموعة خارجية). التخطيط: النص يمين أو يسار أو أسفل. المسافة نسبة من أصغر ضلع للشعار: ضيق 0.15، متوازن 0.25، ذهبي 0.382، واسع 0.5. خيار توسيط على اللوحة. معاينة حية وقياسات (المسافة وأبعاد الشعار والنص والكل). «موافق» خطوة تراجع واحدة. لا يغيّر حجم النص
- أوضاع المزج (مسار ← أسلوب المزج): 16 وضعًا كما في Illustrator، حقل `Shape.mix`، مفتاح `mix` اختياري في JSON. الشاشة وPNG عبر BlendMode، وSVG عبر `mix-blend-mode`. PDF لم يُعالج
- ملفات جديدة: `Lockup.kt` و`MixModes.kt`. معدّلة: `Model.kt` و`Project.kt` و`Editor.kt` و`CanvasArea.kt` و`Export.kt` و`Repeats.kt` و`Bars.kt` و`MainActivity.kt` و`app/build.gradle.kts`

## الدفعة 0.47 (دمج D فوق 0.46)
- D (v0.24 – v0.26) دُمجت فوق 0.46 بدمج ثلاثي (3-way) مع الكود الأحدث. versionName صار 0.47. لم يُجرَّب البناء
- ملفات جديدة: `Shaper.kt` و`Effects.kt` و`EffectsDialog.kt` و`Blend.kt`
- ملفات معدّلة: `Model.kt` (shadows) و`Project.kt` (حفظ shadows) و`Editor.kt` و`CanvasArea.kt` و`Export.kt` و`Repeats.kt` و`Bars.kt` و`MainActivity.kt`

## البناء
- آخر بناء أخضر: E (build #31). A وB وB2 وC وE كلها خضراء. لم تُجرَّب B2 وC وE على الجوال بعد
- الدفعة الحالية: G = v0.34 + v0.35 + v0.36 (لم يُجرَّب البناء). versionName صار 0.36
- D (v0.24 Shaper، v0.25 ظل وتوهج، v0.26 Live Blend) وF (v0.31 – v0.33) في محادثة أخرى. كل دفعة تستبدل الملفات كاملة، فإن وصلت D أو F بعد G وجب دمجها فوق الأحدث: G تعدّل `Editor.kt` و`Project.kt` و`Bars.kt` و`MainActivity.kt` و`Autosave.kt` و`Model.kt` و`Dialogs.kt`
- v0.11 (تحديد بالضغط المطوّل ومربع التحويل) تُعمل في محادثة أخرى ولم تصل للمستودع

## الدفعة G (v0.34 – v0.36)
- مرجع الفكرة: VectorCraft (الرموز `doc/symbols.rs`، إعادة التلوين `color/recolor.rs`، الفرش `brush/`). الكود كتبناه من الصفر لنموذج Marlin
- v0.34 رموز (قائمة «رمز» في الشريط السفلي): إنشاء رمز من التحديد (يبقى التحديد أول نسخة)، الرموز (إدراج في وسط العرض أو حذف)، تحديث كل النسخ من هذه النسخة، فك ربط النسخة. النسخة مجموعة عادية في الرسم: `GroupRef.symbol` غير 0 يربطها بالرمز، فلا يتغير الرسم ولا التصدير
- التحديث: يأخذ شكل النسخة المحددة ويعيد بناء باقي النسخ، كل نسخة تحتفظ بمركزها ومكانها في الترتيب. التدوير والتحجيم الذي أُجري على نسخة أخرى لا يُحفظ
- حدود الرموز: حتى 30 رمزًا. الرمز يسطّح المجموعات الداخلية. التراجع لا يعيد تعريفات الرموز، ويعيد الأشكال فقط
- الحفظ: مفتاح `symbols` اختياري في JSON (`id` و`name` و`w` و`h` و`shapes`) وحقل `symbol` اختياري في مجموعة الشكل. المشاريع القديمة تُفتح كما هي. الحفظ التلقائي يحفظها
- v0.35 إعادة تلوين (زر «إعادة تلوين»): يعرض ألوان التحديد (أو كل الرسم عند عدم التحديد) حتى 24 لونًا، وبجانب كل لون حقل HEX. أزرار عكس ورمادي وإعادة، وإزاحة الصبغة والتشبّع والسطوع للكل. معاينة حية، و«تطبيق» خطوة تراجع واحدة. يغيّر ألوان التعبئة والحد ونقاط التدرج، ويحافظ على الشفافية
- v0.36 فرشاة على مسار (مسار ← فرشاة على مسار): حدد المسارات ثم النمط في الأمام. النوع 1 نثر (نسخ كل تباعد، تدوير مع المسار، إزاحة، عشوائية حجم برقم ثابت). النوع 2 مُنحنٍ: يلتف النمط على المسار، والتكرار 0 = بقدر ما يتسع. الخط (Line) مساره قطعته، وغيره مساره حدّه. الناتج أشكال عادية في مجموعة «فرشاة»، بمعاينة حية. حتى 400 شكل
- الفرشاة تُحوَّل إلى أشكال عند التطبيق، فلا تتغير إذا عُدّل المسار بعدها (لا فرشاة حية)
- ملفات جديدة: `Symbols.kt`، `Recolor.kt`، `Brushes.kt`
- ملفات معدّلة: `Model.kt` (GroupRef.symbol)، `Project.kt` (shapeToJson وshapesToJsonArray وsymbols)، `Editor.kt`، `Bars.kt`، `MainActivity.kt`، `Autosave.kt`، `Dialogs.kt` (parseNumber عامة)، `app/build.gradle.kts` (versionName 0.36)

## الدفعة 0.46 (فوق 0.45)
- versionName صار 0.46. لم يُجرَّب البناء
- استيراد SVG (ملف ← استيراد SVG): يقرأ ملف SVG (حتى 5 ميغابايت) ويضعه في وسط اللوحة الحالية بحجم 80% منها، أشكالًا عادية في مجموعة «SVG» (حتى 500 شكل)
- المدعوم: path (كل الأوامر M L H V C S Q T A Z نسبية ومطلقة، والأقواس تتحول إلى منحنيات)، rect (مع rx وry)، circle، ellipse، line، polyline، polygon، g متداخلة، transform (matrix وtranslate وscale وrotate وskewX وskewY)، fill وstroke وstroke-width وlinecap وlinejoin، fill-rule evenodd، الشفافية (opacity وfill-opacity وstroke-opacity)، style المضمّن، الألوان (HEX وrgb() والأسماء الشائعة)
- لا يُستورد: التدرج (يصير لون أول نقطة فيه)، النص، الصور، القص والأقنعة، الفلاتر، use، العلامات (markers)، الأنماط، class وأوراق الأنماط
- الحد الخارجي مع تعبئة يصير مظهرًا (تعبئة + حد وسط)، والحد وحده يصير مظهرًا بلا تعبئة
- الكود: `svgShapes` في `SvgImport.kt`؛ `Editor.importSvg`؛ زر في `MainBar`
- ملف جديد: `SvgImport.kt`. ملفات معدّلة: `Editor.kt`، `Bars.kt`، `MainActivity.kt`، `app/build.gradle.kts`، `docs/STATUS.md`
- مؤجل: استيراد SVG بتدرجاته ونصوصه وأقنعته

## الدفعة 0.45 (فوق 0.44)
- versionName صار 0.45. لم يُجرَّب البناء
- صيغ الخطوط على نمط Illustrator (نص ← + خط من ملف): TTF وOTF وTTC. TTC يعطي خطًا لكل عنصر فيه (حتى 64) باسم «اسم 1» و«اسم 2»…، ويُحفظ ملفه كما هو. يُحدَّد النوع من محتوى الملف لا من لاحقته. WOFF وWOFF2 مرفوضان (Illustrator لا يدعمهما أيضًا)
- يمكن اختيار عدة ملفات في مرة واحدة (`OpenMultipleDocuments`)، والحد الأعلى للملف 40 ميغابايت (كان 15)
- الكود: `importFont` تعيد قائمة، `FontChoice.index`، `ttcCount` في `Fonts.kt`
- ملفات معدّلة: `Fonts.kt`، `TextDialog.kt`، `app/build.gradle.kts`، `docs/STATUS.md`
- مؤجل: فرش تُضاف من ملفات (لاحقًا)، خطوط متغيرة بمحاور

## الدفعة 0.44 (فوق 0.43)
- versionName صار 0.44. لم يُجرَّب البناء
- رسم بياني (ملف ← رسم بياني): حقلان جديدان. «التسميات» أسماء القيم بفاصلة (اختياري): تحت الأعمدة والنقاط، وبجوار شرائح الدائري. «الأرقام والمقياس» (1 نعم، 0 لا): قيمة فوق كل عمود أو نقطة (وبجانب الشريحة في الدائري)، ومحور رأسي بثلاثة أرقام (0 ونصف الأعلى والأعلى) للأعمدة والخطوط
- النصوص أشكال عادية (مسارات) في مجموعة «رسم بياني» بخط النظام الافتراضي، شكل لكل نص. تمتد التسميات والأرقام خارج مساحة الرسم قليلًا
- ملفات معدّلة: `MeshCharts.kt`، `app/build.gradle.kts`، `docs/STATUS.md`

## الدفعة 0.43 (فوق 0.42)
- versionName صار 0.43. لم يُجرَّب البناء
- نوع زوايا لكل زاوية (أداة الزوايا): انقر نقطة زاوية لتحديدها (تمتلئ بلون التحديد)، فيغيّر زر «نوع الزاوية» نوعها وحدها (مدوّرة ← مقطوعة ← مقعّرة). دون تحديد زاوية، أو مع «كل الزوايا»، يغيّر النوع لكل الزوايا ويمسح الأنواع الفردية. سحب الزاوية يحددها. «زوايا حادة» تمسح الأنواع الفردية أيضًا
- الحفظ: مفتاح `cornerKinds` اختياري في JSON (فهرس الزاوية ← اسم النوع). `Shape.cornerKinds`؛ `roundCorners(..., kinds)`
- تحجيم المجموعة بمقبض (أداة التحديد): مع تحديد شكلين أو أكثر (أو مجموعة) يظهر مقبض برتقالي في أسفل يمين حدود التحديد. اسحبه لتحجيم متناسب من أعلى اليسار. خطوة تراجع واحدة. الكود `Editor.scaleGroup`
- ملفات معدّلة: `Corners.kt`، `Model.kt`، `Repeats.kt`، `Project.kt`، `Editor.kt`، `Bars.kt`، `CanvasArea.kt`، `app/build.gradle.kts`

## الدفعة 0.40–0.42 (فوق 0.39)
- versionName صار 0.42. لم يُجرَّب البناء
- v0.40 تدرج الشبكة (مسار ← تدرج الشبكة): لشكل واحد محدد. صفوف وأعمدة (حتى 400 خلية) وأربعة ألوان للزوايا (HEX). تقريب: يقصّ الشكل إلى خلايا بألوان مسطحة مخلوطة خطيًا، في مجموعة «تدرج شبكة». ليس تدرج شبكة حيًّا. الكود `meshCells` في `MeshCharts.kt`؛ `Editor.applyMesh`
- v0.41 تصدير EPS وAI (نافذة التصدير): EPS نص PostScript بسيط، ألوان مسطحة (أول لون تعبئة بلا تدرج ولا شفافية)، وأول حد من المظهر. AI هو PDF بلاحقة .ai (يفتحه Illustrator كـPDF). ملف لكل لوحة في EPS. الكود `Eps.kt`، وخياران `eps` و`ai` في `ExportOptions`
- v0.42 رسم بياني (ملف ← رسم بياني): نوع (1 أعمدة، 2 خطوط، 3 دائري)، قيم بفاصلة (حتى 40)، عرض وارتفاع، تباعد الأعمدة، ألوان HEX. يُنشأ في وسط اللوحة الحالية كأشكال عادية في مجموعة «رسم بياني». لا تسميات ولا محاور أرقام. الكود `chartShapes`؛ `Editor.applyChart`
- ملفات جديدة: `MeshCharts.kt`، `Eps.kt`. ملفات معدّلة: `Editor.kt`، `Export.kt`، `ExportDialog.kt`، `Bars.kt`، `MainActivity.kt`، `app/build.gradle.kts`
- فكرة EPS وتدرج الشبكة والرسم من vectorcraft (`eps` و`graph`)، وأُعيدت صياغتها بتبسيط كبير

## الدفعة 0.37–0.39 (فوق G = v0.36)
- versionName صار 0.39. لم يُجرَّب البناء
- v0.37 عرض متغير (مسار ← عرض متغير): على الخطوط والمسارات المحددة. النوع 1 عدسة (من عرض البداية إلى النهاية مع انتفاخ للأقصى)، 2 خطي، 3 موجات. معاينة حية. يحوّل الشكل إلى مسار عادي بنهايات مدوّرة، والمسار المغلق يصير حلقة. الكود `varWidthOutline` في `StrokeArt.kt`؛ `Editor.applyWidth`
- v0.38 رؤوس أسهم (مسار ← رؤوس أسهم): للخطوط (أداة «خط») فقط. الطرف (نهاية أو بداية أو الطرفان)، الشكل (مثلث، سهم بحزّ، دائرة، مربع، معين، شريط)، الحجم %، تقصير الخط تحت الرأس. يصير الخط ورأسه مجموعة «سهم». الكود `arrowParts` و`arrowHeadPath`؛ `Editor.applyArrows`
- v0.39 Live Paint مبسّط (صار كاملًا في 0.131) (مسار ← Live Paint): يقسّم الأشكال الممتلئة المحددة إلى مناطقها المتقاطعة في مجموعة «Live Paint»، وكل منطقة تأخذ لون الشكل الأمامي. التلوين بعدها بدخول المجموعة وتحديد المنطقة. ليس دلو تلوين حيًّا. حتى 300 منطقة. الكود `livePaintRegions`
- ملف جديد: `StrokeArt.kt`. ملفات معدّلة: `Editor.kt`، `Bars.kt`، `MainActivity.kt`، `app/build.gradle.kts`
- أُخذت الفكرة من vectorcraft (`width.rs` و`arrow.rs`) وأُعيدت صياغتها

## الدفعة E (v0.27 – v0.30)
- v0.27 مغلف (مسار ← مغلف): النمط (1 قوس، 2 علم، 3 انتفاخ، 4 منظور)، الانحناء %، تشويه أفقي % وعمودي %. معاينة حية كباقي التأثيرات. الكود: `envelope` وإدخال `"envelope"` في `EFFECTS` داخل `Distort.kt`. يقسّم المقاطع إلى 12 قبل التشويه
- v0.28 لوحات عمل متعددة (قائمة «عرض»): لوحة جديدة (عرض وارتفاع 50–5000)، التالية، السابقة، كل اللوحات، تسمية، حذف. حتى 12 لوحة تُوضع جنب بعضها بفاصل 100. الأشكال غير مرتبطة بلوحة: حذف اللوحة لا يحذف أشكالها
- الحفظ: مفتاح `boards` اختياري في JSON (`Artboards.kt`)، والحفظ التلقائي يحفظه. المشاريع القديمة تفتح بلوحة واحدة 1000×1000
- التصدير: خيار «كل اللوحات» (وإلا الحالية فقط). ملف لكل لوحة بلاحقة `-b1` و`-b2`. «قص حول الرسم» يتجاهل اللوحات
- محدودية: الشبكة وأدلة المحاذاة والسناب على اللوحة الأولى فقط (ثابت `ARTBOARD`). التراجع لا يشمل إضافة اللوحات وحذفها
- v0.29 تصدير PDF (نافذة التصدير): متجه، صفحة لكل لوحة، 1000 وحدة = 750 نقطة. عبر `PdfDocument` ونفس `paintShapes` للـPNG. بلا خلفية بيضاء مرسومة
- v0.30 تتبع الصورة (ملف ← تتبع الصورة): على الصورة المرجعية. العتبة، تسامح التبسيط، تجاهل البقع، منحنيات ناعمة أو أضلاع، عكس. ينتج شكلًا واحدًا (Even-Odd) فيه الثقوب. يُصغَّر العمل إلى 480 بكسل. الكود في `Trace.kt`؛ `Editor.addTraced`
- ملفات جديدة: `Artboards.kt`، `Trace.kt`
- ملفات معدّلة: `Distort.kt`، `Editor.kt`، `Export.kt`، `ExportDialog.kt`، `Project.kt`، `Autosave.kt`، `CanvasArea.kt`، `Bars.kt`، `Dialogs.kt`، `MainActivity.kt`، `app/build.gradle.kts`

## الدفعة C (v0.18 + v0.19 + v0.20)
- versionName صار 0.20. لم يُجرَّب البناء
- v0.18 تكرار شبكي (تحويل ← تكرار شبكي): أعمدة وصفوف، مسافة الأعمدة والصفوف (من مركز لمركز)، إزاحة الصفوف الفردية (طوب)، تدوير وتحجيم % لكل خطوة (متراكم). معاينة حية خلف النافذة (`Editor.previewExtra`). زر «تحويل إلى نسخ» يصنع نسخًا عادية ويضمها في مجموعة «تكرار شبكي»؛ «فك التجميع» يتركها نسخًا حرّة
- v0.19 مجموعات (قائمة «مجموعة»): تجميع، فك التجميع، دخول المجموعة (عزل: الباقي باهت ولا يُلمس، وزر «خروج من المجموعة» في الشريط)، تداخل المجموعات، تسمية. القفل والإخفاء للمجموعة من «طبقات» (صف المجموعة). نقر شكل في مجموعة يحدد المجموعة كلها؛ أداتا النقاط والزوايا تحددان الشكل وحده
- v0.20 مسار مركب (قائمة «مسار مركب»): إنشاء (Even-Odd)، فك (كل محيط شكل مستقل)، قاعدة التعبئة Even-Odd / Non-Zero، ثقب بالشكل الأمامي (الخلفي ناقص الباقي بنقرة)
- النموذج: `Shape.groups: List<GroupRef>` (من الخارجية إلى الداخلية)، `GroupRef(id, name)`. معرّفات المجموعات من نفس عدّاد `nextId`
- الحفظ: مفتاح `groups` اختياري لكل شكل في JSON. التصدير: SVG يلفّ أشكال المجموعة المتجاورة بـ `<g data-name>` متداخلة
- نسخ ومضاعفة وتكرار دائري وتناظر: كل نسخة تأخذ معرّفات مجموعات جديدة. العمليات التي تُبقي المعرّف (تحريك النقاط، تعديل المسار، قص، قلم حر) تُبقي المجموعة؛ العمليات التي تُنتج معرّفات جديدة (دمج، تقسيم، سكين) تخرج النتيجة من المجموعة
- ملفات معدّلة: `Model.kt`، `Repeats.kt`، `Editor.kt`، `Project.kt`، `Export.kt`، `CanvasArea.kt`، `Bars.kt`، `Dialogs.kt`، `LayersDialog.kt`، `MainActivity.kt`، `Pathfinder.kt`، `app/build.gradle.kts`
- لم يُنجَز: تحجيم المجموعة بمقبض (اليوم تحريك وتدوير وقلب فقط)

## الدفعة B2 (فوق v0.23)
- معاينة حية: في نوافذ تنعيم وتقعير وانتفاخ وتعرّج وخشونة والتواء تظهر النتيجة على الأشكال المحددة أثناء كتابة الأرقام، والنافذة شبه شفافة. «موافق» تثبّتها خطوة تراجع واحدة، و«إلغاء» أو الإغلاق ترميها. الأرقام غير الصالحة توقف المعاينة فقط
- أداة «سكين» (قائمة «تعديل» في الشريط الجانبي): المس شكلًا لتحديده، ثم اسحب سحبة مستقيمة؛ يُقصّ كل شكل محدد تعبره السحبة على امتداد الخط كاملًا. القطع المنفصلة تصير أشكالًا مستقلة، وكل قطعة تحتفظ باللون والتدرج والمظهر. خطوة تراجع واحدة لكل قص. إصبعان للتكبير، و«تم» للخروج
- «قص بخط» الموجود (دمج) يحتفظ الآن بالمظهر المتعدد أيضًا
- الكود: `Distort.kt` فيه جدول التأثيرات الخمسة (`EFFECTS`) و`runEffect`؛ `Editor.kt` فيه `previewEffect` و`applyEffect` و`knifeEnd`؛ `Dialogs.kt` فيه `EffectDialog` والمعامل `onChange` في `NumberDialog`
- الأدوات الخمس القديمة (`smoothSelected` وأخواتها) حُذفت وحلّ محلها `applyEffect`
- ملفات معدّلة: `Distort.kt`، `Editor.kt`، `Dialogs.kt`، `MainActivity.kt`، `CanvasArea.kt`، `Bars.kt`، `ToolRail.kt`، `Model.kt` (Tool.Knife)، `Pathfinder.kt` (`separate` صارت عامة)
- لم يُجرَّب البناء

## الدفعة B (v0.21 + v0.22 + v0.23)
- قائمة «مسار» في شريط التحديد: تنعيم، تقعير وانتفاخ، تعرّج (Zig Zag)، خشونة، التواء. كلها تُطبَّق على الأشكال المحددة وتحوّلها إلى مسارات عادية قابلة للتعديل بأداة «نقاط»، وتحافظ على اللون والمظهر
- تقعير وانتفاخ: نسبة من -100 إلى 100 (موجب = انتفاخ كالوسادة، سالب = تقعير كالنجمة)، حول مركز كل مسار
- تعرّج: الحجم، وعدد التعرّجات لكل مقطع، وزوايا حادة أو ناعمة. يستبدل المقاطع المنحنية بنقاط مأخوذة منها
- خشونة: الحجم، ونقاط إضافية لكل مقطع، وزوايا حادة أو ناعمة، ورقم عشوائية ثابت (نفس الرقم = نفس النتيجة)
- التواء: زاوية بالدرجات حول مركز الرسم، الوسط بالزاوية كاملة والحافة بلا التفاف. تُقسَّم المقاطع إلى 10 قطع قبل الالتواء
- تنعيم: يعطي كل نقطة مقابض ناعمة بين جارتيها، بقوة من 0 إلى 150 %. يتجاهل المقابض الحالية
- أداة «نقاط»: زر «مقص» على النقطة المحددة يكسر المسار فيصير خطًا مفتوحًا بسُمك الخط (قاعدة المسار المفتوح)، وللأشكال ذات المسار الواحد فقط. وفي وضع «عدة نقاط» زر «دمج نقطتين» يدمج نقطتين متجاورتين في نقطة بينهما (بديل Join، إذ لا مسارات مفتوحة)
- ملف جديد: `Distort.kt`
- ملفات معدّلة: `Editor.kt`، `Bars.kt`، `MainActivity.kt`، `app/build.gradle.kts` (versionName 0.23)
- لم يُجرَّب البناء

## الدفعة A (v0.15 + v0.16 + v0.17)
- v0.15 خصائص الخط: لكل حد في نافذة «المظهر» نوع الزوايا (مدوّر، حاد Miter، مشطوف)، ونوع النهايات (مسطحة، مدوّرة، مربعة)، وشرطات (طول الشرطة والمسافة؛ طول 0 = خط متصل). السُمك كان موجودًا
- الحد الحاد يقطع عند حد Miter ثابت 4 (قيمة SVG وAndroid الافتراضية). النهايات تظهر فعليًا مع الشرطات، لأن المسار المفتوح يتحول فورًا إلى شكل مغلق
- v0.16 تدرج متعدد النقاط: حتى 6 نقاط وسطية بين اللون الأول والثاني (الموضع % واللون HEX) في نافذة «اللون» ونافذة «المظهر»؛ تعمل مع الخطي والدائري، ومع تغيير الشفافية
- v0.17 حفظ وتصدير: JSON يكتب `mids` للتدرج، و`cap` و`join` و`dash` و`gap` للحد، وكلها اختيارية (المشاريع القديمة تُفتح كما هي). تصدير SVG وPNG يحمل النقاط الوسطية والخط (`stroke-linecap` و`stroke-linejoin` و`stroke-dasharray`)، وتقدير حدود القص يراعي بروز الزوايا الحادة والنهايات المربعة
- ملف جديد: `GradientStops.kt`
- ملفات معدّلة: `Colors.kt`، `Appearance.kt`، `AppearanceDialog.kt`، `ColorDialog.kt`، `Editor.kt`، `Export.kt`، `Project.kt`، `app/build.gradle.kts` (versionName 0.17)
- `Ops.kt` لم يُمسّ: Expand يبقى على السُمك الثابت ولا يعرف الشرطات
- لم يُجرَّب البناء

## الدفعة v0.14 (الأشكال)
- قائمة «أشكال» في الشريط الجانبي: «مستطيل» و«قطع ناقص» و«قوس / قطاع» (مضلع ونجمة موجودان من قبل)
- مستطيل: عرض وارتفاع ونصف قطر زوايا اختياري (يُقيَّد بالمسموح لكل زاوية) ومركز
- قطع ناقص: نصفا قطر أفقي وعمودي ومركز
- قوس / قطاع: نصف قطر، ونسبة داخلية (0 = قطاع كامل، أكثر = قوس بسُمك)، وزاوية بداية ومسح (1 إلى 359)
- كلها أشكال Custom عادية: تعمل عليها الزوايا والتقليم والمظهر والتكرار
- المضلع والنجمة المدوّرين: بأداة الزوايا على الشكل الموجود
- لم يُجرَّب البناء
- ملف جديد: `Shapes.kt`
- ملفات معدّلة: `Editor.kt`، `MainActivity.kt`، `ToolRail.kt`، `app/build.gradle.kts` (versionName 0.14)

## الدفعة v0.13
- أنواع الزوايا: مدوّرة، مقطوعة (Chamfer)، مقعّرة (Inverted Round). زر «النوع» في شريط أداة الزوايا يبدّل نوع كل زوايا الشكل المحدد
- «إزالة المخفي» (Trim) في قائمة دمج: كل شكل يفقد ما تغطيه الأشكال التي أمامه ويحتفظ بلونه، والمغطى كله يُحذف
- «دمج بنفس اللون» (Merge): Trim ثم توحيد الأجزاء المتلامسة التي لها نفس الطلاء في شكل واحد
- العمليتان للأشكال المعبّأة فقط، وبترتيب الرسم (الخلفي أولًا)
- Crop موجود أصلًا باسم «قناع القص»، فلم يُكرَّر
- الحفظ في JSON: مفتاح `cornerKind` اختياري (يُكتب لغير المدوّرة فقط)
- ملف جديد: `Pathfinder.kt`
- ملفات معدّلة: `Corners.kt`، `Model.kt`، `Editor.kt`، `Bars.kt`، `Repeats.kt`، `Project.kt`، `app/build.gradle.kts` (versionName 0.13)

## الدفعة v0.12
- مظهر متعدد: حتى 4 تعبئات و4 حدود لكل شكل (لون أو تدرج، ووضوح لكل طبقة، والحد داخل أو وسط أو خارج)
- زر «مظهر» في قائمة التحديد يفتح نافذة الطبقات (الأولى في الخلف)
- الرسم والتصدير PNG وSVG والحفظ في JSON تدعم المظهر؛ الأشكال القديمة تبقى كما هي (مفتاح `appearance` اختياري)
- يبقى المظهر عند: تحريك النقاط، توسيع/تضييق، تبسيط، دمج القلم الحر، الدمج (Union)، التكرار والتناظر، البنّاء
- تغيير اللون من نافذة «لون» أو زر الأسلوب يعيد الشكل إلى لون واحد؛ «شفافية» تضبط كل الطبقات
- ملفات جديدة: `Appearance.kt` و`AppearanceDialog.kt`

## الدفعة v0.10
- أداة «قلم حر» (Pencil): خط حر يُنعَّم بمنحنيات، ويندمج مع الشكل المحدد (Union) فيصير شكلًا واحدًا
- شفافية لكل شكل (قائمة التحديد، زر «شفافية»)
- ألواني (Swatches): حفظ وحذف الألوان من نافذة اللون
- نص على مسار الشكل المحدد (من نافذة النص)
- إكمال: ألواني تظهر في دوائر البنّاء، وتغيير اللون يحفظ شفافية الشكل، ولمسة بالقلم الحر تحدد الشكل
- إصلاح: تسمية ثابت ألوان البنّاء `BuilderColors` لتفادي تعارضه مع الكائن `Swatches`

## ما أُنجز قبلها
Pathfinder، زوايا، قلم، بورد، مربعات، بنّاء، نقاط (Direct Selection)، تكرار دائري، تناظر، قيم رقمية، تصدير SVG/PNG/قوالب، حفظ وفتح وحفظ تلقائي، نص إلى أشكال، تدرج، محاذاة وتوزيع، نسبة ذهبية، صورة مرجعية، طبقات، قناع قص، خط من ملف، معاينة مصغرة

## قرارات
- المظهر المتعدد: `Shape.appearance` اختياري (null = اللون والأسلوب القديمان)، وشفافية كل طبقة في ألفا لونها
- المسار المفتوح يتحول فورًا إلى شكل مغلق بسُمك الخط، فلا يوجد Join للنقاط الطرفية
- Swatches في تفضيلات التطبيق (مشتركة بين المشاريع)، لا داخل ملف المشروع
- نص على مسار: الأحرف أشكال مستقلة، ويتمركز النص عند أعلى نقطة في المسار، مع خيار عكس الاتجاه
- القلم الحر يدمج مع المحدد افتراضيًا، و«شكل جديد» يبدأ شكلًا آخر
- نوع الزاوية واحد لكل شكل (`Shape.cornerKind`)، وقيمة الزاوية (`corners`) تعمل مع الأنواع الثلاثة كما هي
- Trim وMerge يبقيان الأشكال التي لا تتداخل كما هي (لا تتحول إلى حرّة)

## الخارطة (بانتظار «موافق» لكل دفعة)
- C (أُنجزت، بانتظار البناء): v0.18 تكرار شبكي، v0.19 مجموعات (Groups)، v0.20 مسارات مركبة (Compound Path)
- v0.24 Shaper، v0.25 ظل وتوهج، v0.26 Live Blend، v0.27 Envelope
- v0.28 لوحات عمل متعددة، v0.29 تصدير PDF، v0.30 Image Trace
- اختيارية من VectorCraft: Blend Modes، أداة Width، Knife وEraser، استيراد SVG، Recolor، Brushes
- معلّق: نوع مستقل لكل زاوية بالضغط على مقبضها (اليوم نوع واحد لكل شكل)

## مؤجل
R8، Baseline Profile، APK موقّع (المفتاح في GitHub Secrets)، رخص الخطوط، الشعار المؤقت، سطر إسناد vectorcraft، Live Repeat، وملف `app/marlin-debug.p12` المرفوع في المستودع

## طريقة العمل
- كل دفعة في `patch.zip` على جذر المستودع، والـ workflow «ZIP Apply & Build» يبني Release باسم apk-N
- الـ ZIP لا يطبّق تعديلات `.github/workflows`
- قبل كل دفعة: Sync now ثم مراجعة الكود وVectorCraft، وانتظار «موافق»
- لا اسم ArtCraft ولا شعاره


## الدفعة D (v0.24 – v0.26)
- v0.24 Shaper (أداة القلم ← زر «Shaper»): الخط الحر المغلق يتحول إلى دائرة أو مربع أو مستطيل (مائل أيضًا) أو مثلث أو مضلع منتظم (5–7 أضلاع) أو نجمة. غير المتعرَّف عليه يبقى خطًا حرًّا. الكود `Shaper.kt` و`Editor.pencilEnd`. لا يعمل مع «دمج مع المحدد»: الشكل المتعرَّف عليه يُضاف شكلًا جديدًا
- v0.25 ظل وتوهج (مسار ← ظل وتوهج): حتى 4 تأثيرات لكل شكل: ظل ساقط، توهج خارجي (بلا إزاحة)، توهج داخلي. إزاحة X وY، تمويه، شفافية %، لون. معاينة حية. الحقل `Shape.shadows`، والكود `Effects.kt` و`EffectsDialog.kt`
- الظل يمس الرسم (`drawShape`)، والتصدير SVG (`feGaussianBlur`) وPNG وPDF (`paintShapes`)، والحفظ (مفتاح `shadows` اختياري في JSON). «قص حول الرسم» يوسّع المنطقة بمدى الظل. التمويه في PDF لم يُجرَّب
- التأثير ينتقل مع الشكل عند التكرار والتأثيرات على المسار (`replaceSelected`)، لكن عمليات Pathfinder والدمج تصنع أشكالًا جديدة بلا ظل
- v0.26 Blend (مسار ← تمازج): شكلان محدَّدان بالضبط. عدد الخطوات 1–50، انحناء المسار % (مسار مركز ينحني). يمزج الشكل واللون (اللون الأول للتعبئة). معاينة حية (`Editor.previewBlend`)، وزر «تحويل إلى أشكال» يضيف الخطوات مجموعة «تمازج». ليس حيًّا بعد التحويل: تعديل الشكلين لا يحدّث الخطوات
- الخطوات أضلاع بـ96 نقطة (زوايا الأشكال الحادة تلين قليلًا)
- ملفات جديدة: `Shaper.kt`، `Effects.kt`، `EffectsDialog.kt`، `Blend.kt`
- ملفات معدّلة: `Model.kt`، `Editor.kt`، `CanvasArea.kt`، `Export.kt`، `Project.kt`، `Repeats.kt`، `Dialogs.kt`، `Bars.kt`، `MainActivity.kt`، `app/build.gradle.kts`، `docs/STATUS.md`

