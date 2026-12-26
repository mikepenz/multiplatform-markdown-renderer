package com.mikepenz.markdown.annotator

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import com.mikepenz.markdown.model.markdownAnnotator
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression test for #689: with a normal space as padding, Android could end a line between the
 * padding and the code, so a long code span started after a line that looked empty.
 */
class CodeSpanPaddingTest {
    private val settings = DefaultAnnotatorSettings(
        linkTextSpanStyle = TextLinkStyles(),
        codeSpanStyle = SpanStyle(),
        annotator = markdownAnnotator(),
        highlightSpanStyle = SpanStyle(),
    )

    @Test
    fun codeSpanIsPaddedWithNoBreakSpaces() {
        val text = "Run `git status` now.".buildMarkdownAnnotatedString(TextStyle.Default, settings).text
        assertEquals("Run \u00A0git status\u00A0 now.", text)
    }
}
