package com.mikepenz.markdown.m3

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.LazyMarkdownSuccess
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
import com.mikepenz.markdown.model.rememberStreamingMarkdownState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class LazyMarkdownSuccessTest {
    private val document = (0 until 100).joinToString("\n\n") { "Paragraph $it" }
    private val viewport = Modifier.height(120.dp)

    @Test
    fun callerControlsInitialPositionAndScrolling() = runComposeUiTest {
        val parsed = parseMarkdown(document) as State.Success
        // Separators can also occupy top-level node indices.
        fun indexOfParagraph(number: Int): Int {
            val offset = document.indexOf("Paragraph $number\n")
            return parsed.node.children.indexOfFirst { it.startOffset == offset }
        }

        val initial = indexOfParagraph(20)
        val target = indexOfParagraph(70)
        val listState = LazyListState(firstVisibleItemIndex = initial)
        setContent {
            Markdown(state = parsed, modifier = viewport, success = { state, components, modifier ->
                LazyMarkdownSuccess(state, components, modifier, lazyListState = listState)
            })
        }

        waitForIdle()
        assertEquals(initial, listState.layoutInfo.visibleItemsInfo.first().index)
        onNodeWithText("Paragraph 20").assertIsDisplayed()

        runOnIdle { listState.requestScrollToItem(target) }
        waitForIdle()
        assertEquals(target, listState.layoutInfo.visibleItemsInfo.first().index)
        onNodeWithText("Paragraph 70").assertIsDisplayed()
        onNodeWithText("Paragraph 20").assertDoesNotExist()
    }

    @Test
    fun streamingListReportsLayoutToCaller() = runComposeUiTest {
        val listState = LazyListState()
        setContent {
            val stream = rememberStreamingMarkdownState()
            LaunchedEffect(stream) { stream.append(document) }
            Markdown(streamingMarkdownState = stream, modifier = viewport, success = { snapshot, components, modifier ->
                LazyMarkdownSuccess(stream, snapshot, components, modifier, lazyListState = listState)
            })
        }

        waitUntil(timeoutMillis = 5_000) { listState.layoutInfo.visibleItemsInfo.isNotEmpty() }
        assertEquals(0, listState.layoutInfo.visibleItemsInfo.first().index)
        onNodeWithText("Paragraph 0").assertIsDisplayed()
    }

    @Test
    fun defaultListStartsAtFirstParagraph() = runComposeUiTest {
        setContent {
            Markdown(content = document, modifier = viewport, success = { state, components, modifier ->
                LazyMarkdownSuccess(state, components, modifier)
            })
        }

        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithText("Paragraph 0").fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText("Paragraph 0").assertIsDisplayed()
    }
}
