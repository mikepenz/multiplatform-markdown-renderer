package com.mikepenz.markdown

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.mikepenz.markdown.compose.elements.withOneCharacterPlaceholders
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val URL = "https://example.com/image.png"

class InlineImageTextTest {
    @Test
    fun placeholderCoversOneCharacterOfAnUnchangedText() {
        val text = buildAnnotatedString {
            append("a ")
            appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_$URL", URL)
            append(" b")
        }

        val result = text.withOneCharacterPlaceholders()

        assertEquals(text.text, result.text)
        assertEquals(listOf(2 to 3), result.getStringAnnotations(0, result.length).map { it.start to it.end })
        assertEquals(listOf(3 to 2 + URL.length), result.spanStyles.map { it.start to it.end })
    }

    /** A link style is inserted right after its link, and Android applies the styles in this order. */
    @Test
    fun zeroWidthComesAfterTheLinks() {
        val text = buildAnnotatedString {
            appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_$URL", URL)
            addLink(LinkAnnotation.Url("https://example.com"), 0, URL.length)
        }

        val items = mutableListOf<Any>()
        text.withOneCharacterPlaceholders().mapAnnotations { items += it.item; it }

        assertIs<SpanStyle>(items.last())
    }
}
