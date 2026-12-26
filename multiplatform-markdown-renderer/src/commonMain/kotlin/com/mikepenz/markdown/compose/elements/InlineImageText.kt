package com.mikepenz.markdown.compose.elements

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.StringAnnotation
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL

/**
 * Whether the text layout counts a placeholder as one character, however many it replaces. Everything behind a
 * longer one is then looked up at the wrong offset, such as the area of a link.
 */
internal expect val placeholderCountsAsOneCharacter: Boolean

private val NoWidth = SpanStyle(fontSize = 0.sp, letterSpacing = 0.sp)

/**
 * Lets the placeholder of an inline image replace only the first character of its alternate text, and gives the
 * other characters no width. The text itself stays as it is, so copying and screen readers still get the URL.
 *
 * Only needed where [placeholderCountsAsOneCharacter].
 */
internal fun AnnotatedString.withOneCharacterPlaceholders(): AnnotatedString {
    if (!placeholderCountsAsOneCharacter || getStringAnnotations(0, length).none { it.item.startsWith("${MARKDOWN_TAG_IMAGE_URL}_") }) return this
    return flatMapAnnotations { range ->
        val isImage = (range.item as? StringAnnotation)?.value?.startsWith("${MARKDOWN_TAG_IMAGE_URL}_") == true
        if (!isImage || range.end - range.start <= 1) {
            listOf(range)
        } else {
            listOf(
                AnnotatedString.Range(range.item, range.start, range.start + 1, range.tag),
                AnnotatedString.Range(NoWidth, range.start + 1, range.end),
            )
        }
    }
}
