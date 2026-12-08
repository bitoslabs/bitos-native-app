package space.bitos.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Phase 0 / Phase 6 scroll & pager jank benchmarks (budget row 4: janky
 * frames < 5% during Home feed fling and Bitz vertical pager swipe).
 * Run on a physical Android device with:
 * `./gradlew :apps:android-benchmark:connectedBenchmarkAndroidTest`
 */
@RunWith(AndroidJUnit4::class)
class FeedScrollBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun homeFeedFling() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            dismissOnboardingIfPresent()
        },
    ) {
        val centerX = device.displayWidth / 2
        val startY = (device.displayHeight * 0.78f).toInt()
        val endY = (device.displayHeight * 0.22f).toInt()
        repeat(4) {
            device.swipe(centerX, startY, centerX, endY, 12)
            device.waitForIdle()
        }
    }

    @Test
    fun bitzPagerSwipe() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            dismissOnboardingIfPresent()
            device.findObject(By.text("Bitz"))?.click()
            device.waitForIdle()
        },
    ) {
        val centerX = device.displayWidth / 2
        val startY = (device.displayHeight * 0.78f).toInt()
        val endY = (device.displayHeight * 0.22f).toInt()
        repeat(4) {
            device.swipe(centerX, startY, centerX, endY, 10)
            device.waitForIdle()
        }
    }

    private fun androidx.benchmark.macro.MacrobenchmarkScope.dismissOnboardingIfPresent() {
        val browse = device.wait(Until.findObject(By.textContains("Browse")), 1_500)
        browse?.click()
        device.waitForIdle()
    }

    private companion object {
        const val TARGET_PACKAGE = "space.bitos.app"
    }
}
