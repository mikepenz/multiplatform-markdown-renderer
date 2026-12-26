package com.mikepenz.markdown.compose.elements

import androidx.compose.ui.text.AnnotatedString
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL

/**
 * Replaces the URL which stands in for each inline image by a single object replacement character.
 *
 * Outside of Android, the text layout counts a placeholder as one character, whatever the length of the text it
 * replaces. Everything behind it is then looked up at the wrong offset, such as the area of a link or the
 * background of a code span. Only the URL is replaced, so an alternate text which a custom annotator chose is kept.
 */
internal fun AnnotatedString.withOneCharacterImages(): AnnotatedString {
    val urls = getStringAnnotations(0, length)
        .filter { it.end - it.start > 1 && it.item == "${MARKDOWN_TAG_IMAGE_URL}_${text.substring(it.start, it.end)}" }
        .sortedBy { it.start }
    if (urls.isEmpty()) return this

    val shortened = StringBuilder(text)
    urls.asReversed().forEach { shortened.setRange(it.start, it.end, "\uFFFC") }

    // An offset moves back by what was removed in front of it.
    fun moved(offset: Int): Int = offset - urls.sumOf { offset.coerceIn(it.start + 1, it.end) - it.start - 1 }

    val annotations = mutableListOf<AnnotatedString.Range<out AnnotatedString.Annotation>>()
    mapAnnotations {
        annotations += AnnotatedString.Range(it.item, moved(it.start), moved(it.end), it.tag)
        it
    }
    return AnnotatedString(shortened.toString(), annotations)
}
