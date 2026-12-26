package com.mikepenz.markdown.m3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import com.mikepenz.markdown.model.parseMarkdown
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalTestApi::class)
class HighlightedCodeTest {
    private var shown by mutableStateOf(true)
    private var dark by mutableStateOf(false)

    private fun ComposeUiTest.showCode(code: String) {
        val parsed = parseMarkdown("```kotlin\n$code\n```")
        setContent {
            val builder = remember(dark) { Highlights.Builder().theme(SyntaxThemes.default(darkMode = dark)) }
            val components = remember(builder) {
                markdownComponents(codeFence = { MarkdownHighlightedCodeFence(it.content, it.node, highlightsBuilder = builder) })
            }
            if (shown) Markdown(state = parsed, components = components)
        }
    }

    private fun ComposeUiTest.styles(code: String) =
        onNodeWithText(code).fetchSemanticsNode().config[SemanticsProperties.Text].single().spanStyles

    /** Highlighting runs in the background, so wait for its result to be on screen. */
    private fun ComposeUiTest.awaitStyles(code: String) {
        waitUntil(timeoutMillis = 5_000) { styles(code).isNotEmpty() }
    }

    @Test
    fun codeShownAgainIsHighlightedInItsFirstFrame() = runComposeUiTest {
        val code = "val first = \"frame\""
        showCode(code)
        awaitStyles(code)
        val highlighted = styles(code)

        runOnIdle { shown = false }
        waitForIdle()
        mainClock.autoAdvance = false
        shown = true
        mainClock.advanceTimeByFrame()

        assertEquals(highlighted, styles(code))
    }

    @Test
    fun switchingTheThemeHighlightsAgain() = runComposeUiTest {
        val code = "val theme = \"switched\""
        showCode(code)
        awaitStyles(code)
        val light = styles(code)

        runOnIdle { dark = true }
        waitUntil(timeoutMillis = 5_000) { styles(code) != light }

        assertNotEquals(light, styles(code))
    }
}
