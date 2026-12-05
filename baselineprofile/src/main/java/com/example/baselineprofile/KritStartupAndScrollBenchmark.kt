package com.example.baselineprofile

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device Macrobenchmark suite measuring StartupTimingMetric and FrameTimingMetric (p50/p95/p99)
 * across Krit's critical touch-latency journeys:
 * 1. ColdStart to Home
 * 2. Practice arena 5 answer taps
 * 3. Mock test 5 answer taps
 * 4. Subjects list scroll
 * 5. Bottom navigation tab switches
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class KritStartupAndScrollBenchmark {

    companion object {
        private const val TARGET_PACKAGE = BaselineProfileGenerator.TARGET_PACKAGE
    }

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun startupColdPartialProfile() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.COLD
    ) {
        pressHome()
        startActivityAndWait()
        device.wait(Until.hasObject(By.pkg(TARGET_PACKAGE)), 5_000)
    }

    @Test
    fun practiceFiveAnswersFrameTiming() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 3,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.findObject(By.res("nav_tab_practice"))?.click()
            device.waitForIdle()
            device.findObject(By.res("tier_card_1"))?.click()
            device.wait(Until.hasObject(By.res("active_arithmetic_arena")), 3_000)
        }
    ) {
        repeat(5) {
            val options = device.findObjects(By.res(Pattern.compile("arithmetic_option_.*")))
            if (options.isNotEmpty()) {
                options.first().click()
                device.waitForIdle()
            }
            device.findObject(By.res("quiz_next_btn"))?.click()
            device.waitForIdle()
        }
    }

    @Test
    fun mockTestFiveAnswersFrameTiming() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 3,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.findObject(By.textContains("Mock"))?.click()
            device.wait(Until.hasObject(By.res("mock_test_lobby_screen")), 3_000)
            device.findObjects(By.res(Pattern.compile("start_mock_btn_.*"))).firstOrNull()?.click()
            device.wait(Until.hasObject(By.res("mock_active_runner")), 3_000)
        }
    ) {
        repeat(5) {
            device.findObject(By.res("mock_option_0"))?.click()
            device.waitForIdle()
            device.findObject(By.res("mock_next_btn"))?.click()
            device.waitForIdle()
        }
    }

    @Test
    fun subjectsScrollAndTabSwitchFrameTiming() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 3,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
        }
    ) {
        val tabs = listOf("nav_tab_practice", "nav_tab_subjects", "nav_tab_performance", "nav_tab_profile", "nav_tab_home")
        tabs.forEach { tag ->
            device.findObject(By.res(tag))?.click()
            device.waitForIdle()
        }
        device.findObject(By.res("nav_tab_subjects"))?.click()
        device.waitForIdle()
        val list = device.findObject(By.res("subjects_list_screen"))
        if (list != null) {
            list.setGestureMargin(device.displayWidth / 5)
            list.fling(Direction.DOWN)
            device.waitForIdle()
            list.fling(Direction.UP)
            device.waitForIdle()
        }
    }
}
