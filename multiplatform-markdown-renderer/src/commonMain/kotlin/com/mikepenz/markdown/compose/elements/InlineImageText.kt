package com.mikepenz.markdown.compose.elements

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.StringAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL

private val NoWidth = SpanStyle(fontSize = 0.sp, letterSpacing = 0.sp)

/**
 * Lets the placeholder of an inline image replace only the first character of its alternate text, and gives the
 * other characters no width. The text itself stays as it is, so copying and screen readers still get the URL.
 *
 * Outside of Android, the text layout counts a placeholder as one character, however many it replaces. Everything
 * behind a longer one is then looked up at the wrong offset, such as the area of a link.
 *
 * The zero width styles are added last, as the text style of a link would otherwise give the characters their
 * width back. So this has to happen after anything else which rebuilds the text, such as the extended spans.
 */
internal fun AnnotatedString.withOneCharacterPlaceholders(): AnnotatedString {
    fun AnnotatedString.Range<*>.isLongImage() =
        end - start > 1 && (item as? StringAnnotation)?.value?.startsWith("${MARKDOWN_TAG_IMAGE_URL}_") == true

    val hidden = mutableListOf<IntRange>()
    val shortened = mapAnnotations { range ->
        if (!range.isLongImage()) return@mapAnnotations range
        hidden += range.start + 1 until range.end
        AnnotatedString.Range(range.item, range.start, range.start + 1, range.tag)
    }
    if (hidden.isEmpty()) return this
    return buildAnnotatedString {
        append(shortened)
        hidden.forEach { addStyle(NoWidth, it.first, it.last + 1) }
    }
}
