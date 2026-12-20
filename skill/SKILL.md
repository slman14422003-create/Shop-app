---
name: shop-manager-app
description: Progress notes for the Shop Manager Android app (com.shopmanager.app, Kotlin/Compose, Firestore, Arabic RTL). Read before continuing any task on this project.
---

Project rules from the user: no README files; send only modified files; plan first then execute; no comments in code files; the build cannot be run in the sandbox (no network), so review Kotlin carefully.

Firestore: single project shop-app-6d35e, app name "shopApp", anonymous auth guarded by FirebaseModule.ensureSession (retry, auth listener, auto repair on PERMISSION_DENIED). Rules live in firestore.rules and firebase-rules/firestore.rules (keep identical); update rules validate only changed fields via chg(). Rules must be published manually in Firebase Console.

Developer panel (ui/admin): FirebaseMaintenanceSection.kt holds the session/permission probe and maintenance actions; logic in data/FirebaseDiagnostics.kt. WriteErrorLog entries carry detail (auth summary + operation info) and the panel shows an explanation per error code.

Pricing: card and pack prices are stored in material_unit_prices (key = name + U+2063 + unit label). Profit percent is per material name (material_profit_percent) and now applies to the base price and to the card and pack prices (InlineProfitField entries, ProfitCalcSheet unitPrices, PriceListScreen rows).

Notes screen: NotesScreen container is now colorScheme.background so push and pop transitions match other screens.

Done on 2026-12-20: rules relaxation, session guard, diagnostics, panel sections, notes transition, profit percent on card and pack.
Open: user must publish the rules and run the permission probe on device to confirm the real cause of the earlier PERMISSION_DENIED entries; project not built yet.
