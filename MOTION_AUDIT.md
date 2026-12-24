# تدقيق الحركة والتقطيع

## ما أُصلح
1. LiquidGlass.kt: ظل حقيقي لكل بطاقة يُبدَّل أثناء كل انتقال (shadowElevation + drawBehind يقرآن LocalNavMotionActive)
   -> حد رفيع ثابت للبطاقات الصغيرة، وظل ثابت فقط لأسطح elevation >= 6dp.
2. AppNavigation.kt (NavCoverScrim): drawBehind على عقدة بلا طبقة كان يُبطل رسم الشاشة كلها كل إطار
   -> طبقة graphicsLayer مستقلة (alpha فقط).
3. MotionExtras.kt / personSharedBounds: عنصران مشتركان لكل صف في قائمة الديون
   -> فعّالان فقط للعميل المضغوط (SharedPersonSelection).
4. AppPerformance.kt: LOW كان يثبّت 40Hz؛ تبديل معدل التحديث عند كل لمسة (API < 35) -> ثابت.
5. NavStagger.kt: ModulateAlpha بدل طبقة offscreen.
6. نظام أزمنة موحّد (MotionSpecs) + إغلاق = عكس الدخول.

## لم يُلمس عمداً (يحتاج قياساً)
- HorizontalPager beyondViewportPageCount = 3: كل التبويبات مركّبة دائماً. خفضه يسبب تقطيعاً أول زيارة.
- SharedTransitionLayout يلف NavHost كله (LookaheadScope): كلفة قياس إضافية.
- بناء debug بلا R8 ولا baseline profile: دائماً أبطأ بكثير. احكم من release فقط.

## تحديث ديسمبر 2026 (شاشات الديون والمواد)
- DebtsScreen/SwipeRevealRow: كل صف كان يطلق نابض 0→0 عند أول تركيب (LaunchedEffect(revealed)). صار يتحرك فقط إذا اختلف الموضع عن الهدف.
- MaterialsListSection: قائمة معرّفات المجموعة كانت تُبنى لكل صف (O(n²)) — تُحسب مرة لكل مجموعة.
- الديون: المجموعات مطوية افتراضياً => صفوف أقل في أول إطار.
- لم يُلمس: beyondViewportPageCount (warmPages) — يحتاج قياساً على جهاز release.
- PersonDetailScreen (فتح تفاصيل الدين): الديون وسجل الدفعات تبدأ من بيانات محمّلة أصلاً (بدل قائمة فاضية ثم قفزة)، وأول عرض للصفوف بلا حركة دخول؛ الحركة فقط للتغييرات اللاحقة.
