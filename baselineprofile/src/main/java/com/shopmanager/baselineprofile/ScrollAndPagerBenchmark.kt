package com.shopmanager.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * قياس سلاسة الإطارات (FrameTimingMetric) لشاشة الأسعار والتبديل بين تبويبات الـPager.
 * التشغيل: ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest -PbaselineProfile
 */
@RunWith(AndroidJUnit4::class)
class ScrollAndPagerBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun pricesTabScroll() = measure(
        setup = {
            prepareApp()
            openPricesTab()
        }
    ) {
        repeat(SCROLL_ROUNDS) { swipeListUpDown() }
    }

    @Test
    fun priceListOverlayScroll() = measure(
        setup = {
            prepareApp()
            openPricesTab()
            openPriceListOverlay()
        }
    ) {
        repeat(SCROLL_ROUNDS) { swipeListUpDown() }
    }

    @Test
    fun pagerTabSwitch() = measure(
        setup = {
            prepareApp()
            openTab("الرئيسية")
        }
    ) {
        repeat(PAGER_ROUNDS) { BENCH_PAGER_TABS.forEach { openTab(it) } }
    }

    private fun measure(
        setup: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit,
        block: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit
    ) = rule.measureRepeated(
        packageName = BENCH_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.UseIfAvailable),
        startupMode = StartupMode.WARM,
        iterations = ITERATIONS,
        setupBlock = setup,
        measureBlock = block
    )

    private companion object {
        const val ITERATIONS = 8
        const val SCROLL_ROUNDS = 4
        const val PAGER_ROUNDS = 3
    }
}
