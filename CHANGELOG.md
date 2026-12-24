## v1.0.1299 — 2026-12-24
- Upload via GitHub Manager (1)

## v1.0.1298 — 2026-12-21
- Upload via GitHub Manager (1)

## v1.0.1297 — 2026-12-21
- Upload via GitHub Manager

## v1.0.1296 — 2026-12-20
- Upload via GitHub Manager (1)

## ملاحظة تنفيذ — حل جذري لتعليق الرجوع بإيماءة النظام — 2026-12-21
- AppNavigation.kt: BackHandler عادي داخل screen() لكل شاشة مدفوعة (للشاشة العليا فقط) يستدعي safePopBackStack()، فيحلّ محل رجوع Navigation التنبؤي المتتبّع للإصبع (SeekableTransitionState) الذي كان يتجمّد في منتصف الحركة؛ الرجوع بالإيماءة والزر صار حركة popExit واحدة سلسة. BackHandler الخاص بكل شاشة (إغلاق البحث...) يبقى بأولوية أعلى لأنه يُسجَّل بعده.
- ShopManagerApp.kt: الـ pager يبدأ بـ beyondViewportPageCount = 0 ويرفع إلى 3 بعد انتهاء الانتقال بـ 350ms، فلا تُركَّب الصفحات الأربع الثقيلة أثناء حركة الرجوع.
- لم يُبنَ المشروع هنا؛ يلزم تجربة على جهاز.

## ملاحظة تنفيذ — إصلاح تقطّع الرجوع بإيماءة السحب — 2026-12-21
- ShopManagerApp.kt: predictivePopEnter/ExitTransition كانا يستخدمان نابضاً (spring) فيقطع معظم المسافة بأول نصف الوقت، فتبلغ الشاشة منتصف السحبة ثم تعلق وتقفز عند الإفلات. صارا tween بمنحنى خطي (LinearEasing) فيتناسب التقدّم مع الإصبع ويكمل الإفلات بسلاسة. الرجوع بالزر وبقية الانتقالات بقيت بالنوابض.
- لم يُبنَ المشروع هنا؛ يلزم تجربة على جهاز.

## ملاحظة تنفيذ — حركة بمبدأ iOS: عمق، تبويبات، حوارات، أجهزة ضعيفة — 2026-12-21
- AppNavigation.kt: الشاشة المغطاة تعتّم 12% بنابض الدفع، والشاشة العليا لها ظل خفيف على حافتها الأمامية (يتبع RTL).
- ShopManagerApp.kt: تبديل التبويبات بلا وقت ميت (alpha 0.7 ثم 1 بدل 0 ثم 1).
- GlassAlertDialog.kt: الحوار يستقر من تكبير 1.08 إلى 1 بدل 0.94.
- AppPerformance.kt: مستوى LOW يستخدم نوابض حرجية (520/700) بدل tween، واللوحات الجانبية (panelEnter/Exit) تستخدم نوابض الدفع/الرجوع بدون fade ثانوي.
- لم يُنفَّذ الرجوع بالسحب المليمتري بطلب المستخدم. لم يُبنَ المشروع هنا.

## ملاحظة تنفيذ — توحيد حركة الانتقال في كل التطبيق — 2026-12-20
- AppNavigation.kt: screen() يلفّ كل شاشة مدفوعة بخلفية معتمة (colorScheme.background) فلا تظهر الشاشة التي تحتها من خلالها (سبب تداخل الملاحظات الهامة وغيرها)؛ شاشة الـ pager وحدها تبقى شفافة (opaque = false).
- ShopManagerApp.kt: enterTransition صار انزلاقاً فقط بدون fadeIn، نفس حركة بقية الشاشات.
- ui/chat/ConversationScreen.kt: حذف تلاشي الدخول الخاص بالمحادثة (chatContentEnter) الذي كان يتعارض مع حركة الانتقال عند الدخول والخروج؛ زر النزول للأسفل يستخدم MotionSpecs.popEnter/popExit.
- AssistantHomeScreen.kt وQuickAddSheet.kt: AnimatedVisibility بحركة افتراضية استُبدلت بـ MotionSpecs.expandEnter/expandExit.
- لم يُبنَ المشروع هنا؛ يلزم بناء وتجربة على جهاز.

## ملاحظة تنفيذ — firestore.rules لكل التطبيق بدون الدردشة — 2026-12-20
- firestore.rules وfirebase-rules/firestore.rules: المواد والأسعار والديون والملاحظات وأحداث الذكاء والإعدادات، بلا تعليقات، والدردشة خارجها بالكامل.

## ملاحظة تنفيذ — إصلاح فشل ترجمة Kotlin (FirebaseDiagnostics / FirebaseMaintenanceSection) — 2026-12-20
- FirebaseModule.kt: إضافة authOrNull() وdbOrNull() وrepairSession() (تجديد الرمز ثم إعادة الدخول المجهول عند الفشل) كانت مفقودة.
- FirebaseDiagnostics.kt: إضافة attemptWithin() (مهلة + Result) المستخدمة في كل الفحوصات.
- AdminPanelScreen.kt: AdminSection/AdminGroup/InfoRow/ActionRow/StatusLine من private إلى internal ليراها FirebaseMaintenanceSection.kt.
- FirebaseMaintenanceSection.kt: حذف e.detail غير الموجود في WriteErrorLog.Entry من التقرير.
- لم يُبنَ المشروع هنا (لا شبكة)؛ يلزم تشغيل البناء على GitHub Actions.

## v1.0.1290 — 2026-12-20
- Upload via GitHub Manager (1)

## ملاحظة تنفيذ — شعار السبلاش يتبع أيقونة التطبيق — 2026-12-20
- AppIconManager.kt: لكل أيقونة splashRes؛ SplashScreen.kt: شعار السبلاش من الأيقونة المختارة (التوهج والحلقات تبقى بلون السيمة).

## ملاحظة تنفيذ — إصلاح لوحة الأرقام + تعميق السيمات — 2026-12-20
- QuickAddSheet.kt: زر «لوحة الأرقام» وإخفاء الكيبورد (رجوع/سحب/زر النظام) صارا يُظهران لوحة الأرقام عبر padForced بدل الاعتماد على clearFocus وحده؛ يُلغى عند لمس حقل نصي. كشف إغلاق الكيبورد يجمع المستمع القديم مع isImeVisible.
- AppColorTheme.kt: صبغة أقوى لكل طبقات الأسطح والحدود (أسود بنبضة لون السيمة)، وlauncher splash mark ملوّن لكل سيمة (ic_splash_mark_*).
- SplashScreen.kt / AnimatedLogos.kt: توهّج وحلقات ومؤشر التحميل وأشعة الشعار تتبع لون السيمة؛ شعار السبلاش بلون السيمة. سبلاش النظام (أندرويد 12) ثابت ولا يتغير.
- لم يُبنَ المشروع هنا؛ يلزم بناء وتجربة.

## ملاحظة تنفيذ — حركة iOS + سيمات + أيقونات — 2026-12-20
- ShopManagerApp.kt: انتقال الشاشات بأسلوب iOS: الجديدة تنزلق كاملة، والتي تحتها تنزاح 30% (parallax)، والرجوع (ومعه الرجوع التنبؤي) يعكس الدخول؛ نفس منحنى navEasing بدون ارتداد.
- ui/theme/AppColorTheme.kt (جديد) + Theme.kt: 8 سيمات جاهزة (فاتح/داكن) بلون أساسي وخلفيات منسّقة؛ الافتراضي «كلاسيك» = التصميم السابق دون تغيير. appAccent() ومفاتيح الإعدادات ولوحة الإدارة تتبع لون السيمة.
- SettingsRepository.kt / MainActivity.kt / SettingsScreen.kt / SettingsSheetsPickers.kt: صفّان جديدان في الإعدادات (السمة، أيقونة التطبيق) بأوراق اختيار.
- ui/common/AppIconManager.kt (جديد) + AndroidManifest.xml: 8 أيقونات عبر activity-alias (واحدة مفعّلة)، ومعها موارد mipmap/drawable لكل لون.
- لم يُبنَ المشروع هنا (لا شبكة)؛ يلزم بناء وتجربة على جهاز.

## v1.0.1286 — 2026-12-17
- Upload via GitHub Manager (1)

## v1.0.1280 — 2026-12-16
- Upload via GitHub Manager

## v1.0.1279 — 2026-12-16
- Upload via GitHub Manager

## v1.0.1277 — 2026-12-12
- perf: update baseline profile
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Delete 26 items
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (2)

## v1.0.1276 — 2026-12-12
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)

## v1.0.1272 — 2026-12-12
- Upload via GitHub Manager (1)

## v1.0.1271 — 2026-12-11
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)

## v1.0.1270 — 2026-12-03
- Upload via GitHub Manager (1)

## v1.0.1266 — 2026-12-01
- Upload via GitHub Manager (1)

## v1.0.1263 — 2026-12-01
- Upload via GitHub Manager (1)

## v1.0.1261 — 2026-12-01
- Upload via GitHub Manager (1)

## v1.0.1255 — 2026-11-29
- Upload via GitHub Manager (1)

## v1.0.1249 — 2026-11-24
- Upload via GitHub Manager (1)

## v1.0.1246 — 2026-11-23
- Upload via GitHub Manager

## v1.0.1245 — 2026-11-23
- perf: update baseline profile
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Delete 25 items
- Upload via GitHub Manager
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)

## v1.0.1240 — 2026-11-22
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)

## v1.0.1239 — 2026-11-22
- تحسينات وإصلاحات عامة

## v1.0.1238 — 2026-11-22
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)

## v1.0.1237 — 2026-11-21
- perf: update baseline profile
- Upload via GitHub Manager
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (2)

## v1.0.1234 — 2026-11-21
- تحسينات وإصلاحات عامة

## v1.0.1233 — 2026-11-21
- تحسينات وإصلاحات عامة

## v1.0.1232 — 2026-11-21
- Upload via GitHub Manager (1)

## v1.0.1231 — 2026-11-21
- تحسينات وإصلاحات عامة

## v1.0.1230 — 2026-11-21
- Upload via GitHub Manager (1)

## v1.0.1229 — 2026-11-21
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)

## v1.0.1228 — 2026-11-19
- Upload via GitHub Manager

## v1.0.1227 — 2026-11-19
- Upload via GitHub Manager

## v1.0.1226 — 2026-11-19
- perf: update baseline profile
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Delete 23 items
- Upload via GitHub Manager
- Upload via GitHub Manager

## v1.0.1220 — 2026-11-18
- Upload via GitHub Manager

## v1.0.1219 — 2026-11-18
- Upload via GitHub Manager

## v1.0.1218 — 2026-11-18
- Upload via GitHub Manager (1)

## v1.0.1215 — 2026-11-15
- تحسينات وإصلاحات عامة

## v1.0.1210 — 2026-11-15
- Upload via GitHub Manager (1)

## v1.0.1209 — 2026-11-15
- Upload via GitHub Manager (1)

## v1.0.1207 — 2026-11-15
- Upload via GitHub Manager (1)

## v1.0.1193 — 2026-11-14
- Upload via GitHub Manager

## v1.0.1192 — 2026-11-14
- Upload via GitHub Manager

## v1.0.1191 — 2026-11-14
- تحسينات وإصلاحات عامة

## v1.0.1180 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1179 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1178 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1176 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1175 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1174 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1173 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1172 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1171 — 2026-11-12
- Upload via GitHub Manager

## v1.0.1167 — 2026-11-11
- Upload via GitHub Manager

## v1.0.1166 — 2026-11-05
- Upload via GitHub Manager (2)

## v1.0.1164 — 2026-11-05
- Upload via GitHub Manager (4)
- Upload via GitHub Manager (3)
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (4)
- Upload via GitHub Manager (3)
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (2)
- Upload via GitHub Manager (1)
- Upload via GitHub Manager (3)
- Upload via GitHub Manager (2)

## v1.0.1160 — 2026-11-05
- Upload via GitHub Manager (1)

## v1.0.1159 — 2026-11-04
- Upload via GitHub Manager (4)

## v1.0.1144 — 2026-11-03
- Upload via GitHub Manager (2)

## v1.0.1132 — 2026-10-27
- Upload via GitHub Manager

## v1.0.1127 — 2026-10-24
- Upload via GitHub Manager

## v1.0.1123 — 2026-10-19
- Upload via GitHub Manager

## v1.0.1119 — 2026-10-19
- Upload via GitHub Manager

## v1.0.1118 — 2026-10-18
- Upload via GitHub Manager

## v1.0.1117 — 2026-10-18
- Upload via GitHub Manager

## v1.0.1114 — 2026-10-12
- Upload via GitHub Manager

## v1.0.1113 — 2026-10-12
- Upload via GitHub Manager

## v1.0.1112 — 2026-10-12
- Upload via GitHub Manager

## v1.0.1111 — 2026-10-11
- تحسينات وإصلاحات عامة

## v1.0.1109 — 2026-10-11
- Upload via GitHub Manager

## v1.0.1104 — 2026-10-09
- Upload via GitHub Manager

## v1.0.1103 — 2026-10-09
- Upload via GitHub Manager

## v1.0.1102 — 2026-10-09
- Upload via GitHub Manager

## v1.0.1100 — 2026-10-09
- Upload via GitHub Manager

## v1.0.1099 — 2026-10-03
- تحسينات وإصلاحات عامة

## v1.0.1094 — 2026-10-03
- تحسينات وإصلاحات عامة

## v1.0.1092 — 2026-10-03
- تحسينات وإصلاحات عامة

## v1.0.1089 — 2026-10-02
- تحسينات وإصلاحات عامة

## v1.0.1085 — 2026-10-02
- تحسينات وإصلاحات عامة

## v1.0.1070 — 2026-10-02
- تحسينات وإصلاحات عامة

## v1.0.1069 — 2026-10-02
- تحسينات وإصلاحات عامة

## v1.0.1056 — 2026-10-02
- تحسينات وإصلاحات عامة

## v1.0.1055 — 2026-10-02
- تحسينات وإصلاحات عامة

## v1.0.1047 — 2026-10-02
- تحسينات وإصلاحات عامة

## v1.0.1040 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1039 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1038 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1031 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1029 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1022 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1015 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1003 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.1000 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.991 — 2026-10-01
- تحسينات وإصلاحات عامة

## v1.0.966 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.960 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.959 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.942 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.940 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.938 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.928 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.927 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.926 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.918 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.916 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.914 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.913 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.909 — 2026-09-26
- تحسينات وإصلاحات عامة

## v1.0.901 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.893 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.888 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.886 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.884 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.878 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.874 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.872 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.870 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.867 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.863 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.860 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.859 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.856 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.853 — 2026-09-25
- Remove onOpenSettings callback from DashboardScreen

## v1.0.851 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.849 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.846 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.845 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.840 — 2026-09-25
- تحسينات وإصلاحات عامة

## v1.0.829 — 2026-09-24
- تحسينات وإصلاحات عامة

## v1.0.819 — 2026-09-24
- تحسينات وإصلاحات عامة

## v1.0.808 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.804 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.796 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.792 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.791 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.786 — 2026-09-23
- Add padding import to MainActivity.kt

## v1.0.782 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.778 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.766 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.765 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.760 — 2026-09-23
- تحسينات وإصلاحات عامة

## v1.0.757 — 2026-09-22
- تحسينات وإصلاحات عامة

## v1.0.750 — 2026-09-22
- تحسينات وإصلاحات عامة

## v1.0.747 — 2026-09-22
- تحسينات وإصلاحات عامة

## v1.0.742 — 2026-09-19
- تحسينات وإصلاحات عامة

## v1.0.730 — 2026-09-18
- تحسينات وإصلاحات عامة

## v1.0.729 — 2026-09-18
- تحسينات وإصلاحات عامة

# سجل التغييرات

هذا الملف يحتوي وصفاً حقيقياً لكل تغيير فعلي بالتطبيق. القسم "غير منشور" أدناه
هو اللي بيروح تلقائياً كـ"ما الجديد" بأقرب إصدار — وبعدها يفضّى تلقائياً.

## غير منشور

## v1.0.679 — 2026-09-16
- إعادة تصميم معاينة لوحة الألوان بوضع "تلقائي" (المستخرجة من الخلفية) — صارت مربعات مستديرة منفصلة بحدود وظل ومسافات وتسميات، بدل ثلاث مستطيلات ملتصقة بلا تنسيق
- تحديث ملفات البناء لأحدث الإصدارات المستقرة: AGP 8.13.2، Kotlin 2.3.21، Gradle 8.13، compileSdk/targetSdk 36، Compose BOM 2026.06.00، Firebase BOM 34.14.0، وباقي مكتبات androidx
- إصلاح الإشعارات: الإعدادات كانت تتحقق فقط من مفتاح الإشعارات العام للتطبيق — الآن تكتشف وتُسمّي أي قناة إشعار معينة (النواقص/الديون/الملاحظات) مُوقفة تحديداً من إعدادات النظام، حتى لو بقي المفتاح العام مفعّلاً

## v1.0.546 — 2026-09-01
- ترقية "الزجاج السائل": بلور أعمق لتوهج اللوحات (28→34)، وتوهج لمسي عند الضغط على الأزرار الدائرية الزجاجية (يضيء الإطار والتعبئة قليلاً بدل التصغير فقط)
- أزرار الزجاج (GlassFilledButton) صارت بتدرّج شفافية عمودي بدل لون مسطّح، مع توهج على الحافة عند الضغط — نفس إحساس اللمس الجديد على الأيقونات الزجاجية

## v1.0.466 — 2026-08-30
- إصلاح خطأ توقف البناء بشاشة الديون
- إزالة زر "عميل جديد" المكرر من شاشة الديون (بقي فقط الزر المشترك جانب الشريط السفلي)
- ملاحظات "ما الجديد" بالتحديثات صارت تُقرأ من هذا الملف مباشرة بدل تخمينها من رسائل الحفظ، فتطابق التغييرات الفعلية دائماً
- إضافة لوحة ألوان ديناميكية (تتبع خلفية الجهاز تلقائياً، أندرويد 12+)
- إعادة تصميم قسم لوحة الألوان بالإعدادات بمحدد شرائح (ديناميكي/مخصص/كلاسيكي) وتنسيق أكثر انسجاماً مع Material 3
- إمكانية إيقاف لوحة الألوان كلياً والبقاء بثيم أبيض وأسود كلاسيكي بدون أي لون مميز

