package com.mikepenz.markdown

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.mikepenz.markdown.compose.elements.withOneCharacterImages
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import kotlin.test.Test
import kotlin.test.assertEquals

private const val URL = "https://example.com/image.png"

class InlineImageTextTest {
    private fun sample(alternateText: String = URL) = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("bold ") }
        withLink(LinkAnnotation.Url("https://example.com/image")) { appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_$URL", alternateText) }
        append(" b ")
        appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_$URL", alternateText)
        append(" ")
        withLink(LinkAnnotation.Url("https://example.com/word")) { append("word") }
    }

    private fun AnnotatedString.linked() = getLinkAnnotations(0, length).map { substring(it.start, it.end) }

    @Test
    fun urlBecomesOneCharacterAndTheRestMovesAlong() {
        val result = sample().withOneCharacterImages()

        assertEquals("bold \uFFFC b \uFFFC word", result.text)
        assertEquals(listOf("\uFFFC", "word"), result.linked())
        assertEquals("bold ", result.spanStyles.single().let { result.substring(it.start, it.end) })
        assertEquals(listOf(5 to 6, 9 to 10), result.getStringAnnotations(0, result.length).map { it.start to it.end })
    }

    @Test
    fun otherAlternateTextIsKept() {
        assertEquals(sample("E=mc").text, sample("E=mc").withOneCharacterImages().text)
    }
}
