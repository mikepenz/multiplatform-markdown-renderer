package com.mikepenz.markdown.m3

import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.model.StreamingMarkdownState
import com.mikepenz.markdown.model.rememberStreamingMarkdownState
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class StreamingCompositionTest {

    /** A block that moves from the unstable tail to the stable blocks keeps its composition. */
    @Test
    fun eachBlockIsComposedFromScratchOnce() = runComposeUiTest {
        var created = 0
        val components = markdownComponents(paragraph = {
            remember { created++ }
            MarkdownParagraph(it.content, it.node, style = it.typography.paragraph)
        })
        var stream: StreamingMarkdownState? = null
        setContent {
            val state = rememberStreamingMarkdownState()
            stream = state
            Markdown(streamingMarkdownState = state, components = remember { components })
        }

        repeat(3) { number ->
            listOf("Paragraph $number", " continued", "\n\n").forEach { chunk ->
                runOnIdle { runBlocking { stream!!.append(chunk) } }
                waitForIdle()
            }
        }

        assertEquals(3, created)
    }
}
