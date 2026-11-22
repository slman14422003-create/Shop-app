package com.shopmanager.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE_NAME) {
        device.executeShellCommand("pm grant $PACKAGE_NAME android.permission.POST_NOTIFICATIONS")
        pressHome()
        startActivityAndWait()
        device.waitForIdle()
        dismissDialogs()
        scrollIfPossible()
        TABS.forEach { label ->
            device.wait(Until.findObject(By.text(label)), TAB_TIMEOUT_MS)?.click()
            device.waitForIdle()
            scrollIfPossible()
        }
        device.pressBack()
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.dismissDialogs() {
        DIALOG_BUTTONS.forEach { label ->
            device.findObject(By.text(label))?.click()
        }
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.scrollIfPossible() {
        repeat(2) {
            try {
                val list = device.findObject(By.scrollable(true)) ?: return
                list.setGestureMargin(device.displayWidth / 10)
                list.fling(Direction.DOWN)
                device.waitForIdle()
                val again = device.findObject(By.scrollable(true)) ?: return
                again.setGestureMargin(device.displayWidth / 10)
                again.fling(Direction.UP)
                device.waitForIdle()
                return
            } catch (e: StaleObjectException) {
                device.waitForIdle()
            }
        }
    }

    private companion object {
        const val PACKAGE_NAME = "com.shopmanager.app"
        const val TAB_TIMEOUT_MS = 3_000L
        val DIALOG_BUTTONS = listOf("Allow", "While using the app", "OK", "Skip", "تخطي")
        val TABS = listOf("الديون", "المواد", "الدردشة", "الرئيسية")
    }
}