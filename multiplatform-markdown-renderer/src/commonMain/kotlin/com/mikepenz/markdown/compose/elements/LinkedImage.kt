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
 * Gives an image inside a link an inline content id of its own link. Inline content is looked up by id,
 * so the same image in two different links would otherwise be built once and open only one of them.
 */
internal fun AnnotatedString.keyImagesByLink(): AnnotatedString {
    val links = getLinkAnnotations(0, length)
    if (links.isEmpty()) return this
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
