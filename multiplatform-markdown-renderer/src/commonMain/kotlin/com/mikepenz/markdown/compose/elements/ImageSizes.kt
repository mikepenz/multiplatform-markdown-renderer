package com.mikepenz.markdown.compose.elements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified

/** Longer links, such as `data:` URIs, are left out of the saved state, which has a size limit on Android. */
private const val MAX_SAVED_LINK_LENGTH = 2_048

/** What a text with inline images learns while it is shown: the space it is offered and the sizes of its images. */
internal class ImageSizes(container: Size = Size.Unspecified) {
    val container = mutableStateOf(container)
    val byLink = mutableStateMapOf<String, Size>()

    /** Images taller than this are shown as a block of their own, and their size is not saved. */
    var maxSavedHeight = Float.POSITIVE_INFINITY
}

private val ImageSizesSaver: Saver<ImageSizes, Any> = listSaver(
    save = { sizes ->
        buildList<Any> {
            add(sizes.container.value.packedOrNaN { width })
            add(sizes.container.value.packedOrNaN { height })
            sizes.byLink.forEach { (link, size) ->
                if (size.isSpecified && size.height <= sizes.maxSavedHeight && link.length <= MAX_SAVED_LINK_LENGTH) {
                    add(link)
                    add(size.width)
                    add(size.height)
                }
            }
        }
    },
    restore = { saved ->
        val width = saved[0] as Float
        ImageSizes(if (width.isNaN()) Size.Unspecified else Size(width, saved[1] as Float)).also { sizes ->
            for (index in 2 until saved.size step 3) {
                sizes.byLink[saved[index] as String] = Size(saved[index + 1] as Float, saved[index + 2] as Float)
            }
        }
    },
)

private inline fun Size.packedOrNaN(dimension: Size.() -> Float): Float = if (isSpecified) dimension() else Float.NaN

/**
 * The [ImageSizes] of a text. They are saved, so that an item of a lazy list with inline images is laid out at its final
 * size as soon as it scrolls back in, instead of starting at the placeholder size again.
 *
 * @param maxSavedHeight the height up to which an image stays inside the text. A block image is not sized by the text,
 *   so restoring its size would leave it without any height until it has loaded.
 */
@Composable
internal fun rememberImageSizes(maxSavedHeight: Float = Float.POSITIVE_INFINITY): ImageSizes =
    rememberSaveable(saver = ImageSizesSaver) { ImageSizes() }.also { it.maxSavedHeight = maxSavedHeight }
