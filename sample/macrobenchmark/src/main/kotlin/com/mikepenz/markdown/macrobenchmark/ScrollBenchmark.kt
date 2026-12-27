package com.mikepenz.markdown.macrobenchmark

import android.content.Intent
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Scrolls a `LazyColumn` whose first item is a large Markdown document.
 *
 * Instrumentation arguments: `target` is the application id of the app under test, `iterations` the runs per test,
 * `columns` how table columns are sized (`default`, `fixed`, `content` or `fit`).
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    private val args = InstrumentationRegistry.getArguments()
    private val target = args.getString("target") ?: APP

    @Test
    fun scrollTables() = scrollThrough("tables")

    @Test
    fun scrollText() = scrollThrough("text")

    @Test
    fun scrollImages() = scrollThrough("images")

    @Test
    fun scrollBackIntoTables() = scrollBackInto("tables")

    @Test
    fun scrollBackIntoImages() = scrollBackInto("images")

    /** Eight slow 400 px touch scrolls within the document. */
    private fun scrollThrough(content: String) = measure(content, index = 0) {
        val x = device.displayWidth / 2
        val from = device.displayHeight * 3 / 4
        repeat(8) {
            device.swipe(x, from, x, from - 400, 80)
            device.waitForIdle()
        }
    }

    /** The list starts below the document, so that it has to be composed while scrolling back up into it. */
    private fun scrollBackInto(content: String) = measure(content, index = 5) {
        val x = device.displayWidth / 2
        val from = device.displayHeight / 4
        repeat(2) {
            device.swipe(x, from, x, from + 900, 40)
            device.waitForIdle()
        }
    }

    private fun measure(content: String, index: Int, block: MacrobenchmarkScope.() -> Unit) = rule.measureRepeated(
        packageName = target,
        metrics = listOf(
            FrameTimingMetric(),
            TraceSectionMetric("AndroidOwner:measureAndLayout", TraceSectionMetric.Mode.Sum),
        ),
        compilationMode = CompilationMode.Full(),
        iterations = args.getString("iterations")?.toInt() ?: 8,
        setupBlock = {
            killProcess()
            startActivityAndWait(
                Intent().setClassName(target, "$APP.MainActivity").putExtra("content", content).putExtra("index", index)
                    .putExtra("columns", args.getString("columns") ?: "default"),
            )
            device.waitForIdle()
        },
        measureBlock = block,
    )

    private companion object {
        const val APP = "com.mikepenz.markdown.benchmark"
    }
}
