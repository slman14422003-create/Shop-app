package com.shopmanager.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

internal const val BENCH_PACKAGE = "com.shopmanager.app"
internal const val BENCH_TIMEOUT_MS = 3_000L
internal const val BENCH_SWIPE_STEPS = 14

internal val BENCH_DIALOG_BUTTONS = listOf("Allow", "While using the app", "OK", "Skip", "تخطي")
internal val BENCH_PAGER_TABS = listOf("الديون", "المواد", "الدردشة", "الرئيسية")

internal fun MacrobenchmarkScope.prepareApp() {
    device.executeShellCommand("pm grant $BENCH_PACKAGE android.permission.POST_NOTIFICATIONS")
    pressHome()
    startActivityAndWait()
    device.waitForIdle()
    BENCH_DIALOG_BUTTONS.forEach { label -> device.findObject(By.text(label))?.click() }
    device.waitForIdle()
}

internal fun MacrobenchmarkScope.openTab(label: String) {
    val target = device.wait(Until.findObject(By.text(label)), BENCH_TIMEOUT_MS)
        ?: device.findObject(By.desc(label))
    target?.click()
    device.waitForIdle()
}

/** تبويب «الأسعار» داخل المواد (عنوانه الظاهر «الأسعار»؛ وفي تبويب المواد يكون «المواد والأسعار»). */
internal fun MacrobenchmarkScope.openPricesTab() {
    openTab("المواد")
    if (device.wait(Until.hasObject(By.text("الأسعار")), 800L) != true) {
        device.findObject(By.desc("الأسعار"))?.click()
        device.wait(Until.hasObject(By.text("الأسعار")), BENCH_TIMEOUT_MS)
    }
    device.waitForIdle()
}

internal fun MacrobenchmarkScope.openPriceListOverlay() {
    device.wait(Until.findObject(By.desc("قائمة الأسعار")), BENCH_TIMEOUT_MS)?.click()
    device.wait(Until.hasObject(By.text("قائمة الأسعار")), BENCH_TIMEOUT_MS)
    device.waitForIdle()
}

/** سحب عمودي لأعلى ثم لأسفل في منتصف الشاشة (بعيداً عن الشريط السفلي) بغض النظر عن نوع القائمة. */
internal fun MacrobenchmarkScope.swipeListUpDown() {
    val x = device.displayWidth / 2
    val h = device.displayHeight
    val low = (h * 0.72f).toInt()
    val high = (h * 0.28f).toInt()
    device.swipe(x, low, x, high, BENCH_SWIPE_STEPS)
    device.waitForIdle()
    device.swipe(x, high, x, low, BENCH_SWIPE_STEPS)
    device.waitForIdle()
}
