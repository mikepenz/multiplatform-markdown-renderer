package com.mikepenz.markdown

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.mikepenz.markdown.compose.elements.prepareImagesForLinks
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

private const val URL = "https://example.com/image.png"

class ImageTextTest {
    private fun sample(alternateText: String = URL, linked: Boolean = true) = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("a ") }
        appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_$URL", alternateText)
        append(" b ")
        appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_$URL", alternateText)
        append(" ")
        if (linked) withLink(LinkAnnotation.Url("https://example.com")) { append("word") } else append("word")
    }

    private fun covered(text: androidx.compose.ui.text.AnnotatedString) =
        text.getLinkAnnotations(0, text.length).map { text.substring(it.start, it.end) }

    @Test
    fun urlBecomesOneCharacterAndTheRestMovesAlong() {
        val result = sample().prepareImagesForLinks(shortenImageText = true)

        assertEquals("a \uFFFC b \uFFFC word", result.text)
        assertEquals(listOf("word"), covered(result))
        assertEquals("a ", result.spanStyles.single().let { result.substring(it.start, it.end) })
        assertEquals(listOf(2 to 3, 6 to 7), result.getStringAnnotations(0, result.length).map { it.start to it.end })
    }

    @Test
    fun urlIsKeptWherePlaceholderOffsetsNeedNoHelp() {
        assertEquals(sample().text, sample().prepareImagesForLinks(shortenImageText = false).text)
    }

    @Test
    fun otherAlternateTextIsKept() {
        assertEquals("a E=mc b E=mc word", sample("E=mc").prepareImagesForLinks(shortenImageText = true).text)
    }

    @Test
    fun textWithoutLinksIsUntouched() {
        val text = sample(linked = false)

        assertSame(text, text.prepareImagesForLinks(shortenImageText = true))
    }
}
