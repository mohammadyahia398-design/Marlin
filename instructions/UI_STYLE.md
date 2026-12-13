# الأسلوب البصري: بلور وبلا Material

قاعدة ثابتة بقرار المستخدم، إلزامية في كل خطوة تعدّل الواجهة، مع `UI_SKILLS.md` و`UI_IMAGES.md`.

## القاعدة
- الأشرطة والتبويبات والأزرار والبطاقات واللوحات كلها بلور: `Modifier.glass(...)` من `Glass.kt`. الألوان من `Palette`، والمقاسات من `Dimens`، والأيقونات Lucide فقط
- ابتعد كل البعد عن Material 3 وعن لغة تصميم Google عمومًا. لا تضف في أي ملف: `Button` أو `Card` أو `TopAppBar` أو `NavigationBar` أو `FloatingActionButton` أو `Switch` أو `Chip` أو `AlertDialog` أو `DropdownMenu` أو `ModalBottomSheet`، ولا `MaterialTheme` ألوانًا أو خطوطًا أو أشكالًا
- لا ripple ولا tonal elevation ولا state layers ولا Dynamic Color ولا ألوان أدوار Material. رد اللمس بتصغير قصير (`pressSpring`) وتغيّر اللون، والتحديد بالبرتقالي من `Palette`
- البديل الموجود في المستودع: `Soft*` و`IconTap` و`PopMenu` و`SoftDialog` و`SoftChip` و`SoftRadio` و`glass`
- كل Material يُزال بلا استثناء في S-30، حتى `Text` و`Icon` و`LocalContentColor`: لا تضف أي استيراد جديد من `androidx.compose.material3`؛ ما هو مستورد اليوم يبقى مؤقتًا ولا يُوسَّع
- الباقي من Material اليوم: `MaterialTheme` في `MeshCharts.kt` و`MainActivity.kt` و`Dialogs.kt` و`Bars.kt` و`EffectsDialog.kt`، و`DropdownMenu` في `ToolRail.kt` و`Bars.kt`، و`Text` و`Icon` في معظم الملفات. لا يُوسَّع، ويُزال كله في S-30

## مع المهارتين (الموجز يغلب)
- مرجع impeccable `android.md` يقول إن Material 3 يحكم البنية، ومهارة UI UX Pro Max توصي بـ ripple وstate layers ومكوّنات Material: تُتجاهل هذه البنود كلها هنا
- يبقى من المهارتين ما لا يخصّ Material: التباين 4.5:1 وأهداف اللمس 48dp ودلالات الوصول وإزالة الحركة والحالات (تعطيل وفراغ وخطأ) وفحص ما قبل التسليم
- الزجاج ليس زينة: استعمله للأسطح الطافية (أشرطة وتبويبات ولوحات وبطاقات) فوق الرسم، وتحقّق من تباين النص فوقه
