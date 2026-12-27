package com.mikepenz.markdown.compose.elements

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.platform.LocalDensity
import com.mikepenz.markdown.compose.LocalImageTransformer
import com.mikepenz.markdown.compose.LocalReferenceLinkHandler
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.utils.resolveImageAlt
import com.mikepenz.markdown.utils.resolveImageLink
import org.intellij.markdown.ast.ASTNode

/** The size a block image is known to have, from before it was composed again. */
internal val LocalBlockImageSize = compositionLocalOf { Size.Unspecified }

/** The modifier of the image, which holds the [LocalBlockImageSize] free for as long as the image is loading. */
@Composable
internal fun ImageData.modifierKeepingBlockSize(): Modifier {
    val known = LocalBlockImageSize.current
    if (known.isUnspecified || known.width <= 0f || known.height <= 0f) return modifier
    if (LocalImageTransformer.current.intrinsicSize(painter).isSpecified) return modifier
    val width = with(LocalDensity.current) { known.width.toDp() }
    return modifier.widthIn(max = width).aspectRatio(known.width / known.height)
}

@Composable
fun MarkdownImage(content: String, node: ASTNode) {

    val link = node.resolveImageLink(content, LocalReferenceLinkHandler.current) ?: return
    val alt = node.resolveImageAlt(content)

    LocalImageTransformer.current.transform(link)?.let { imageData ->
        ImageAltTooltip(alt) {
            Image(
                painter = imageData.painter,
                contentDescription = alt ?: imageData.contentDescription,
                modifier = imageData.modifierKeepingBlockSize(),
                alignment = imageData.alignment,
                contentScale = imageData.contentScale,
                alpha = imageData.alpha,
                colorFilter = imageData.colorFilter
            )
        }
    }
}
