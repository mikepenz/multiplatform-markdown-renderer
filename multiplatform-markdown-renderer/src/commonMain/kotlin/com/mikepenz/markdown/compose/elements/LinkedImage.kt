package com.mikepenz.markdown.compose.elements

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.StringAnnotation
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL

private const val IMAGE_ID_PREFIX = "${MARKDOWN_TAG_IMAGE_URL}_"

/** Separates the URL of an image from the number of its link in an inline content id. */
private const val LINK_SEPARATOR = '\u0000'

/** The link which covers the text from [start] to [end]. */
internal fun AnnotatedString.linkAt(start: Int, end: Int): LinkAnnotation? =
    getLinkAnnotations(start, end).firstOrNull()?.item

/**
 * Whether the line offsets of a text layout count a placeholder as one character, whatever the length of the
 * text it replaces. Links behind a longer one can't be clicked there.
 */
internal expect val placeholderCountsAsOneCharacter: Boolean

/** Makes the images of a text with links work together with them. Text without links is returned as it is. */
internal fun AnnotatedString.prepareImagesForLinks(shortenImageText: Boolean = placeholderCountsAsOneCharacter): AnnotatedString {
    if (getLinkAnnotations(0, length).isEmpty()) return this
    return (if (shortenImageText) withShortImageText() else this).keyImagesByLink()
}

/**
 * Replaces the URL which stands in for an image by a single object replacement character. Any other text a
 * custom annotator gave an image is kept, and so is the string built by `buildMarkdownAnnotatedString`.
 */
private fun AnnotatedString.withShortImageText(): AnnotatedString {
    val urls = getStringAnnotations(0, length)
        .filter { it.item.startsWith(IMAGE_ID_PREFIX) && it.end - it.start > 1 && text.substring(it.start, it.end) == imageUrlOfId(it.item) }
        .sortedBy { it.start }
    if (urls.isEmpty()) return this

    val shortened = buildString {
        var cursor = 0
        urls.forEach {
            append(this@withShortImageText.text, cursor, it.start)
            append('\uFFFC')
            cursor = it.end
        }
        append(this@withShortImageText.text, cursor, this@withShortImageText.length)
    }

    fun moved(offset: Int): Int {
        var removed = 0
        for (url in urls) {
            if (offset <= url.start) break
            if (offset < url.end) return url.start - removed + 1
            removed += url.end - url.start - 1
        }
        return offset - removed
    }

    val annotations = mutableListOf<AnnotatedString.Range<out AnnotatedString.Annotation>>()
    mapAnnotations {
        annotations += AnnotatedString.Range(it.item, moved(it.start), moved(it.end), it.tag)
        it
    }
    return AnnotatedString(shortened, annotations)
}

/**
 * Gives an image inside a link an inline content id of its own link. Inline content is looked up by id,
 * so the same image in two different links would otherwise be built once and open only one of them.
 */
private fun AnnotatedString.keyImagesByLink(): AnnotatedString {
    val links = getLinkAnnotations(0, length)
    return mapAnnotations { range ->
        val id = (range.item as? StringAnnotation)?.value
        if (id == null || !id.startsWith(IMAGE_ID_PREFIX)) return@mapAnnotations range
        val link = links.indexOfFirst { it.start < range.end && range.start < it.end }
        if (link < 0) range else AnnotatedString.Range(StringAnnotation("$id$LINK_SEPARATOR$link"), range.start, range.end, range.tag)
    }
}

/** The URL of the image with the inline content id [id]. */
internal fun imageUrlOfId(id: String): String = id.removePrefix(IMAGE_ID_PREFIX).substringBefore(LINK_SEPARATOR)

@Composable
private fun linkOpener(link: LinkAnnotation): () -> Unit {
    val uriHandler = LocalUriHandler.current
    return {
        // The same as the link of a text does.
        val listener = link.linkInteractionListener
        if (listener != null) {
            listener.onClick(link)
        } else if (link is LinkAnnotation.Url) {
            try {
                uriHandler.openUri(link.url)
            } catch (_: IllegalArgumentException) {
                // Nothing can open this URL.
            }
        }
    }
}

/** A block image is not part of any text, so it has to be the link itself. */
@Composable
internal fun LinkedBlockImage(link: LinkAnnotation?, image: @Composable () -> Unit) {
    if (link == null) {
        image()
        return
    }
    Box(
        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(role = Role.Button, onClick = linkOpener(link)),
    ) { image() }
}

/**
 * An inline image is part of a text, whose link is what a keyboard or screen reader uses. The area of that
 * link does not always cover the image (it is empty for a text of only images, outside of Android), so
 * taps and clicks on the image are handled here, without adding a second target for the same link.
 */
@Composable
internal fun LinkedInlineImage(link: LinkAnnotation?, image: @Composable () -> Unit) {
    if (link == null) {
        image()
        return
    }
    val open by rememberUpdatedState(linkOpener(link))
    Box(
        modifier = Modifier.fillMaxSize().pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) { detectTapGestures { open() } },
    ) { image() }
}
