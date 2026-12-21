# skills - Shop-app back/navigation double press

task: back gesture/button and screen entry sometimes needed two presses
root cause: safePopBackStack and safeNavigate dropped input unless current entry lifecycle was RESUMED; entry stays STARTED until the nav spring animation fully settles (about 0.4-0.6s), and AnchoredPopupMenu stayed focusable during its exit animation
files changed: AppNavigation.kt, ui/common/AnchoredPopupMenu.kt
fix: time-window guards (pop 250ms, same route 350ms, other route 120ms) instead of lifecycle check; skip navigate when route already on top; popup focusable only while expanded
not verified: no build or device run in this session; test on Samsung A16 4G
next: if still reproducible, check BackHandler in screen() in AppNavigation.kt (it shadows NavHost predictive back) and the BackHandler inside the lock overlay AnimatedVisibility in MainActivity.kt
