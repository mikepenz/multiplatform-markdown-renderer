package com.mikepenz.markdown

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.buildAnnotatedString
import com.mikepenz.markdown.compose.elements.withOneCharacterPlaceholders
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
