package com.mikepenz.markdown.m3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
import kotlin.test.Test
import kotlin.test.assertEquals

private class SizedPainter(override val intrinsicSize: Size) : Painter() {
    override fun DrawScope.onDraw() = Unit
}

/** An image which needs [delayFrames] frames to load. With 0 it is loaded at once, as from a memory cache. */
private class LargeImages(private val delayFrames: Int, private val size: Size) : ImageTransformer {
    @Composable
    override fun transform(link: String): ImageData {
        var loaded by remember { mutableStateOf(delayFrames == 0) }
        LaunchedEffect(Unit) {
            repeat(delayFrames) { withFrameNanos { } }
            loaded = true
        }
        return ImageData(remember(loaded) { SizedPainter(if (loaded) size else Size.Unspecified) })
    }

    @Composable
    override fun intrinsicSize(painter: Painter): Size = painter.intrinsicSize
}

/** Markdown with a block image which is composed again, as after navigating back, must not change its height. */
@OptIn(ExperimentalTestApi::class)
class ImageRestoreTest {
    private fun assertStableHeightOnReturn(document: String, delayFrames: Int, size: Size = Size(300f, 200f)) = runComposeUiTest {
        val heights = mutableListOf<Int>()
        val parsed = parseMarkdown(document) as State.Success
        var shown by mutableStateOf(true)
        setContent {
            val holder = rememberSaveableStateHolder()
            val transformer = remember { LargeImages(delayFrames, size) }
            if (shown) holder.SaveableStateProvider("message") {
                Box(Modifier.width(400.dp).layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    heights += placeable.height
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }) {
                    Markdown(state = parsed, imageTransformer = transformer, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        waitForIdle()
        val settled = heights.last()

        runOnIdle { shown = false }
        waitForIdle()
        heights.clear()
        runOnIdle { shown = true }
        waitForIdle()

        assertEquals(listOf(settled), heights.distinct())
    }

    @Test
    fun ownParagraphImageInMemory() = assertStableHeightOnReturn("text\n\n![a](x)", delayFrames = 0)

    @Test
    fun ownParagraphImageLoadingAgain() = assertStableHeightOnReturn("text\n\n![a](x)", delayFrames = 3)

    @Test
    fun imageWiderThanTheTextLoadingAgain() =
        assertStableHeightOnReturn("text\n\n![a](x)", delayFrames = 3, size = Size(3_000f, 1_000f))

    @Test
    fun betweenTextImageInMemory() = assertStableHeightOnReturn("text ![a](x) after", delayFrames = 0)

    @Test
    fun betweenTextImageLoadingAgain() = assertStableHeightOnReturn("text ![a](x) after", delayFrames = 3)
}
