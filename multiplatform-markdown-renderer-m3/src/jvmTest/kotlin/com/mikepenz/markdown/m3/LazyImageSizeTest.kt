package com.mikepenz.markdown.m3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.LazyMarkdownSuccess
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.compose.elements.MarkdownTable
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
import kotlin.test.Test
import kotlin.test.assertEquals

private object SmallImages : ImageTransformer {
    @Composable
    override fun transform(link: String): ImageData = ImageData(
        object : Painter() {
            override val intrinsicSize = Size(16f, 16f)
            override fun DrawScope.onDraw() = Unit
        }
    )
}

/** An item with images that scrolls back into a lazy list must not start at the placeholder size again. */
@OptIn(ExperimentalTestApi::class)
class LazyImageSizeTest {
    private fun assertStableHeightOnScrollBack(first: String) = runComposeUiTest {
        val heights = mutableListOf<Int>()
        // A new modifier for every composition, so that a reused layout node reports its height again.
        fun measured() = Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            heights += placeable.height
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        val components = markdownComponents(
            paragraph = {
                Box(if (it.node.startOffset == 0) measured() else Modifier) {
                    MarkdownParagraph(it.content, it.node, style = it.typography.paragraph)
                }
            },
            table = { Box(measured()) { MarkdownTable(it.content, it.node, style = it.typography.table) } },
        )
        val document = first + "\n\n" + (0 until 60).joinToString("\n\n") { "Paragraph $it" }
        val parsed = parseMarkdown(document) as State.Success
        val listState = LazyListState()
        setContent {
            Markdown(
                state = parsed,
                components = remember { components },
                imageTransformer = SmallImages,
                modifier = Modifier.width(400.dp).height(300.dp),
                success = { state, c, modifier -> LazyMarkdownSuccess(state, c, modifier, lazyListState = listState) },
            )
        }
        waitForIdle()
        val settled = heights.last()

        runOnIdle { listState.requestScrollToItem(80) }
        waitForIdle()
        heights.clear()
        runOnIdle { listState.requestScrollToItem(0) }
        waitForIdle()

        assertEquals(listOf(settled), heights.distinct())
    }

    @Test
    fun paragraph() = assertStableHeightOnScrollBack("text ![a](x) after")

    @Test
    fun tableCell() = assertStableHeightOnScrollBack("| a |\n|---|\n| ![a](x) |")
}
