# تقرير تنظيف الشيفرة الميتة

طريقة العمل: محلّل ثابت (يفهم النصوص والتعليقات وقوالب النصوص) يحذف فقط ما اسمه لا يظهر في أي ملف من المشروع (Kotlin وXML وgradle وproguard) ولا في نص حرفي. تحقق بعد الحذف: لا اختلال أقواس في 256 ملفاً، ولا بقاء لأي اسم محذوف.
**لم تُجرَّ ترجمة (لا gradle هنا)؛ ابنِ المشروع وأرسل أي خطأ.**

- دوال/أصناف/ثوابت محذوفة: 78 (2401 سطراً)
- استيرادات غير مستعملة محذوفة: 1132 في 71 ملفاً
- ملفات حُذفت لأنها فرغت: PriceHistoryUi.kt, ChangedPricesImage.kt, AppFormDialog.kt, ChatAuthScreen.kt, DebtActivityDialog.kt
- استُثني عمداً: DeletedShortageCleanupWorker (يمنع تعطل عمل قديم مجدول عند المستخدمين)

## حسب الملف

- `app/ShopManagerApp.kt`: drawerScope (1 سطر)
- `app/assistant/AssistantViewModel.kt`: undoFromLog (6 سطر)، removeLine (8 سطر)، lastStatus (1 سطر)، cancelVoice (5 سطر)، editListItem (6 سطر)
- `app/assistant/engine/ArabicText.kt`: nameKey (5 سطر)
- `app/assistant/engine/Lexicon.kt`: DEBT_SCREEN (1 سطر)
- `app/assistant/engine/SilenceDetector.kt`: noiseFloorDb (1 سطر)
- `app/assistant/engine/SpeechSupport.kt`: SPLIT (1 سطر)
- `app/assistant/engine/SpeechTypes.kt`: toPrompt (9 سطر)
- `app/assistant/engine/Synonyms.kt`: sameGroup (5 سطر)
- `app/assistant/ui/AssistantVoiceViews.kt`: VoiceStatusArea (26 سطر)، ListChips (26 سطر)، StatusCard (13 سطر)، LevelMeter (18 سطر)
- `app/data/learning/UsageLearner.kt`: recordFeedback (8 سطر)، FEEDBACK_DECAY (1 سطر)
- `app/data/performance/AppPerformance.kt`: pulseMs (1 سطر)، cardStaggerCount (1 سطر)، cardStaggerMs (1 سطر)، executor (1 سطر)، glowBehind (17 سطر)، breatheMs (1 سطر)
- `app/ui/chat/ChatAuthScreen.kt`: ChatAuthScreen (217 سطر)، AuthModeToggle (33 سطر)، FieldWithAccessory (8 سطر)
- `app/ui/common/AnimatedLogos.kt`: twinkleScale (9 سطر)
- `app/ui/common/AppDesign.kt`: AppTitleLargeSize (1 سطر)
- `app/ui/common/AppDrawerContent.kt`: AppDrawerContent (72 سطر)، AdminButton (20 سطر)، DrawerRow (80 سطر)، DrawerHeader (40 سطر)، DrawerCornerRadius (1 سطر)، DrawerWidth (1 سطر)، BadgeSize (1 سطر)
- `app/ui/common/AppFormDialog.kt`: AppFormDialog (142 سطر)
- `app/ui/common/AppTopBar.kt`: lineColor (1 سطر)
- `app/ui/common/FloatingBottomNav.kt`: GlassSnackbar (49 سطر)
- `app/ui/common/ImportantStarButton.kt`: ImportantToggleCard (77 سطر)
- `app/ui/common/MotionExtras.kt`: AnimatedCheckmark (41 سطر)
- `app/ui/dashboard/HomeCards.kt`: WeekTrendCard (24 سطر)، NotesRemindersCard (37 سطر)، TodaySummaryCard (31 سطر)، OverdueDebtsCard (83 سطر)، SuggestionPager (47 سطر)، summarizeToday (22 سطر)، Sparkline (18 سطر)، LegendDot (4 سطر)، SummaryStat (27 سطر)، HomeAlertCard (68 سطر)، SearchHit (12 سطر)، DaySummary (8 سطر)
- `app/ui/dashboard/HomeSearchAndHero.kt`: HomeSearchResults (65 سطر)
- `app/ui/dashboard/HomeSections.kt`: BackupStatusCard (20 سطر)، TopDebtorsCard (63 سطر)، RecentActivityCard (48 سطر)، HomeSuggestionCard (97 سطر)، SectionCard (30 سطر)
- `app/ui/debts/DebtActivityDialog.kt`: DebtActivityDialog (64 سطر)، ActivityRow (45 سطر)
- `app/ui/debts/DebtsScreen.kt`: OverdueTag (22 سطر)
- `app/ui/materials/ChangedPricesImage.kt`: ChangedPricesImage (112 سطر)
- `app/ui/materials/ChangedPricesScreen.kt`: ChangedPricesOverlay (299 سطر)، writeClearedAt (3 سطر)، sellPrice (1 سطر)
- `app/ui/materials/MaterialsListSection.kt`: ClearAllButton (21 سطر)
- `app/ui/materials/MaterialsViewModel.kt`: onSuggestionDismissed (6 سطر)، onSuggestionAccepted (5 سطر)
- `app/ui/materials/PriceHistoryUi.kt`: PriceHistoryDialog (83 سطر)، PriceChangeBadge (58 سطر)، TierVisibility (12 سطر)
- `app/ui/onboarding/IntroScreens.kt`: brandPair (5 سطر)
- `app/ui/settings/AboutScreen.kt`: DevDot (1 سطر)، DevChevron (1 سطر)، DevGradientBottom (1 سطر)، DevGradientTop (1 سطر)، ClaudeRay (1 سطر)

## موارد غير مستعملة (للتقرير فقط، لم تُحذف)

- drawable: ic_splash_icon
- xml: data_extraction_rules, network_security_config, shop_widget_info
- mipmap: ic_launcher_round
- raw: tone_aurora, tone_bell, tone_chime, tone_complete, tone_glass, tone_note, tone_tritone, water_drop_crystal, water_drop_double, water_drop_soft
