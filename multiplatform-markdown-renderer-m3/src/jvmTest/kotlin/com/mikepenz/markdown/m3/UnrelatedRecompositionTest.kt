package com.mikepenz.markdown.m3

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.model.parseMarkdown
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class UnrelatedRecompositionTest {

    /** A default which is a new object on every composition would compose the whole document again. */
    @Test
    fun changingTheModifierLeavesTheContentAlone() = runComposeUiTest {
        var compositions = 0
        val components = markdownComponents(paragraph = {
            SideEffect { compositions++ }
            MarkdownParagraph(it.content, it.node, style = it.typography.paragraph)
        })
        val parsed = parseMarkdown("Paragraph")
        var padding by mutableStateOf(0)
        setContent {
            Markdown(state = parsed, modifier = Modifier.padding(padding.dp), components = remember { components })
        }
        waitForIdle()
        val compositionsBefore = compositions

        runOnIdle { padding = 1 }
        waitForIdle()

        assertEquals(compositionsBefore, compositions)
    }
}
