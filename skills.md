# SKILLS

## Changes per file
- app/src/main/java/com/shopmanager/app/assistant/ui/AssistantHomeScreen.kt
  - greeting moved to AppTopBar subtitle, removed from hero card
  - hero card rebuilt: wallet circle, label, amount + currency, customer count pill
  - action row: new debt (filled), pay off (tonal), new item (tonal), pressed scale 0.97 on rich tiers
  - new parameter onPayDebt
  - shortages and prices merged into one surface with a 1.dp divider, both halves open materials
  - top debts rows show a 4.dp progress bar relative to the largest displayed debt
  - notes and assistant chat links use 9.dp vertical padding
  - flash border drawn in drawBehind from Animatable flashProgress, no recomposition during flash
  - pulse on hero amount (spring, dampingRatio 0.6, 1.0 -> 1.04 -> 1.0) when log grows
  - withDebt, top and debtTotal computed with rememberComputed
  - shortage names wrapped in remember(shortages)
  - Staggered animates only indexes 0..2
  - count-up only on first entrance (homeEntrancePlayed), direct updates afterwards
  - assistant reply wrapped in AnimatedVisibility on rich tiers
- app/src/main/java/com/shopmanager/app/assistant/ui/AssistantChatScreen.kt
  - InputBar: short placeholder, rotating example hints every 4 seconds, 1 line when empty, up to 4 when typing, 6.dp padding, 48.dp send button
- app/src/main/java/com/shopmanager/app/ShopManagerApp.kt
  - onPayDebt wired at the AssistantHomeScreen call site
- app/src/main/java/com/shopmanager/app/ui/common/EnStrings.kt
  - three new English entries

## Compose patterns used
- drawBehind for animated borders: read Animatable.value only inside the draw lambda
- rememberComputed for sorting and filtering off the main thread with a safe empty default
- tier-gated motion: allowsRichMotion for springs, scale, entrance and Crossfade; no animation on LOW
- graphicsLayer lambdas read animation state in the draw phase only
- MutableTransitionState with AnimatedVisibility for entrance of a conditional card

## Commands
- ./gradlew :app:compileDebugKotlin
- ./gradlew :app:testDebugUnitTest

## Task: item picker, unit names, manual order
- data/materials/MaterialsModels.kt: `MaterialUnit.display` / `displayUnit()`; stored unit text stays "لوقية" (old data and old app versions keep working), only the shown name is "وقية"; `fromLabel` accepts both; new `Material.manualOrder`
- util/UnitNames.kt (pure): stored <-> display mapping; one constant to change the shown spelling
- data/materials/MaterialOrdering.kt (pure): alphabetical by default, manualOrder first; `ranksAfterMove` permutes only the slots of the dragged list
- ui/materials/RowReorder.kt + MaterialsListSection.kt: long-press drag in LazyColumn, auto-scroll, same-priority swaps only, reset button
- data/materials/SmartSuggestions.kt (pure) + MaterialsViewModel.smartSuggestions: reason-labelled suggestion strip
- ui/materials/MaterialCatalogScreen.kt: "+" in top bar, strip, "in shortages" marker, plain group headers
- Firestore: new optional field `manualOrder` on materials docs; included in backup/restore

## 2026-12-16 navigation and price sync
- app/src/main/java/com/shopmanager/app/ui/common/FloatingBottomNav.kt
  - bottom bar has 3 tabs only: debts, materials, chat; no tab selected while on home
  - tabIndexAt handles selectedIndex = -1
- app/src/main/java/com/shopmanager/app/ui/common/AppTopBar.kt
  - AppTopBarMenuButton now draws a home icon (label الرئيسية)
- app/src/main/java/com/shopmanager/app/ShopManagerApp.kt
  - onOpenDrawer of debts, materials, chat now calls openPager(PAGE_DASHBOARD)
  - AppMenuPopup and menuOpen removed; admin/settings/notes passed to both home screens
- app/src/main/java/com/shopmanager/app/ui/common/AppMenuPopup.kt
  - deleted
- app/src/main/java/com/shopmanager/app/assistant/ui/AssistantHomeScreen.kt, ui/dashboard/DashboardScreen.kt
  - header shows 3 action icons: notes, settings, admin (home only)
- app/src/main/java/com/shopmanager/app/ui/materials/MaterialsPricesSection.kt
  - PricesDraft no longer restores persisted drafts (stale local values were overriding and re-saving over other devices)
  - PricesDraft.dropSettled clears drafts equal to the cloud price
  - LocalPriceHistory.observeRemote records price changes made on other devices using a stored baseline
- app/src/main/java/com/shopmanager/app/ui/materials/MaterialsScreen.kt
  - collects price snapshots into dropSettled and observeRemote
- app/src/main/java/com/shopmanager/app/ShopManagerApp.kt
  - pager starts on PAGE_DEBTS so debts is the start screen on every launch

## Open items
- notifications: audit only, no confirmed fault yet; waiting for the exact symptom from the user
