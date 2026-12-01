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
