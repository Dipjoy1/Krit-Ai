package com.example.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates an on-device Baseline Profile for Krit covering the primary latency-sensitive
 * Critical User Journeys:
 * 1. Cold start to Home screen
 * 2. Practice arena launch + answering 5 questions
 * 3. Mock test launch + answering 5 questions
 * 4. Subjects hierarchy scroll + navigation
 * 5. Switching across all bottom navigation tabs
 *
 * Run on a connected Android 9+ device or rooted emulator:
 * `gradle :baselineprofile:pixel6Api34BenchmarkAndroidTest` or
 * `gradle :baselineprofile:connectedBenchmarkAndroidTest`
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    companion object {
        const val TARGET_PACKAGE = "com.aistudio.propractice.xkvpzr"
    }

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generateKritBaselineProfile() {
        baselineProfileRule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = true
        ) {
            pressHome()
            startActivityAndWait()

            // Wait for Home or Onboarding content
            device.wait(Until.hasObject(By.pkg(TARGET_PACKAGE)), 5_000)

            // 1. Switch across all bottom navigation tabs
            switchTabs(device)

            // 2. Scroll Subjects list
            openAndScrollSubjects(device)

            // 3. Practice arena: open Tier 1 and tap through 5 answers
            runPracticeFiveAnswers(device)

            // 4. Mock test: open from Home / lobby and tap through 5 options
            runMockTestFiveAnswers(device)
        }
    }

    private fun switchTabs(device: UiDevice) {
        val tabTags = listOf("nav_tab_practice", "nav_tab_subjects", "nav_tab_performance", "nav_tab_profile", "nav_tab_home")
        tabTags.forEach { tag ->
            val tab = device.findObject(By.res(tag)) ?: device.findObject(By.descContains(tag.removePrefix("nav_tab_")))
            if (tab != null) {
                tab.click()
                device.waitForIdle()
            }
        }
    }

    private fun openAndScrollSubjects(device: UiDevice) {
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

    private fun runPracticeFiveAnswers(device: UiDevice) {
        device.findObject(By.res("nav_tab_practice"))?.click()
        device.waitForIdle()
        device.findObject(By.res("tier_card_1"))?.click()
        device.wait(Until.hasObject(By.res("active_arithmetic_arena")), 3_000)

        repeat(5) {
            val options = device.findObjects(By.res(java.util.regex.Pattern.compile("arithmetic_option_.*")))
            if (options.isNotEmpty()) {
                options.first().click()
                device.waitForIdle()
            }
            device.findObject(By.res("quiz_next_btn"))?.click()
            device.waitForIdle()
        }
        device.findObject(By.res("quiz_end_submit_btn"))?.click()
        device.waitForIdle()
    }

    private fun runMockTestFiveAnswers(device: UiDevice) {
        device.findObject(By.res("nav_tab_home"))?.click()
        device.waitForIdle()
        val mockLaunch = device.findObject(By.textContains("Mock"))
        mockLaunch?.click()
        device.wait(Until.hasObject(By.res("mock_test_lobby_screen")), 3_000)
        val startBtn = device.findObjects(By.res(java.util.regex.Pattern.compile("start_mock_btn_.*"))).firstOrNull()
        startBtn?.click()
        device.wait(Until.hasObject(By.res("mock_active_runner")), 3_000)

        repeat(5) {
            device.findObject(By.res("mock_option_0"))?.click()
            device.waitForIdle()
            device.findObject(By.res("mock_next_btn"))?.click()
            device.waitForIdle()
        }
        device.findObject(By.res("mock_exit_btn"))?.click()
        device.waitForIdle()
        device.findObject(By.res("mock_confirm_exit_btn"))?.click()
        device.waitForIdle()
    }
}
