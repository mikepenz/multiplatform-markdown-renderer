package com.mikepenz.markdown.compose.elements

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.mikepenz.markdown.annotator.AnnotatorSettings
import com.mikepenz.markdown.annotator.annotatorSettings
import com.mikepenz.markdown.annotator.buildMarkdownAnnotatedString
import com.mikepenz.markdown.compose.LocalImageTransformer
import com.mikepenz.markdown.compose.LocalImageWidth
import com.mikepenz.markdown.compose.LocalMarkdownAnimations
import com.mikepenz.markdown.compose.LocalMarkdownAnnotator
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.LocalMarkdownComponents
import com.mikepenz.markdown.compose.LocalMarkdownExtendedSpans
import com.mikepenz.markdown.compose.LocalMarkdownInlineContent
import com.mikepenz.markdown.compose.LocalMarkdownMergingAncestor
import com.mikepenz.markdown.compose.LocalMarkdownTypography
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.elements.material.MarkdownBasicText
import com.mikepenz.markdown.compose.extendedspans.ExtendedSpans
import com.mikepenz.markdown.compose.extendedspans.drawBehind
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.ImageWidth
import com.mikepenz.markdown.model.MarkdownAnimations
import com.mikepenz.markdown.model.MarkdownAnnotatorConfig
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import com.mikepenz.markdown.utils.toPxOrZero
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.findChildOfType

@Composable
fun MarkdownText(
    content: String,
    node: ASTNode,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalMarkdownTypography.current.text,
) {
    MarkdownText(AnnotatedString(content), node, modifier, style, sourceContent = content)
}

@Composable
fun MarkdownText(
    content: String,
    node: ASTNode,
    style: TextStyle,
    modifier: Modifier = Modifier,
    contentChildType: IElementType? = null,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    val childNode = contentChildType?.run(node::findChildOfType) ?: node
    val styledText = buildAnnotatedString {
        pushStyle(style.toSpanStyle())
        buildMarkdownAnnotatedString(
            content = content,
            node = childNode,
            annotatorSettings = annotatorSettings
        )
        pop()
    }

    MarkdownText(content = styledText, node = node, modifier = modifier, style = style, sourceContent = content)
}

@Composable
fun MarkdownText(
    content: AnnotatedString,
    node: ASTNode,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalMarkdownTypography.current.text,
    extendedSpans: ExtendedSpans? = LocalMarkdownExtendedSpans.current.extendedSpans?.invoke(),
    sourceContent: String? = null,
) {
    MarkdownText(
        content = content,
        node = node,
        modifier = modifier,
        style = style,
        onTextLayout = null,
        sourceContent = sourceContent,
        extendedSpans = extendedSpans,
    )
}

@Composable
fun MarkdownText(
    content: AnnotatedString,
    node: ASTNode,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalMarkdownTypography.current.text,
    onTextLayout: ((TextLayoutResult, Color?) -> Unit)?,
    sourceContent: String? = null,
    extendedSpans: ExtendedSpans? = null,
) {
    val baseColor = LocalMarkdownColors.current.text
    val animations = LocalMarkdownAnimations.current
    val transformer = LocalImageTransformer.current
    val inlineContent = LocalMarkdownInlineContent.current
    val inlineImageWidth = LocalImageWidth.current
    val density = LocalDensity.current
    val annotatorConfig = LocalMarkdownAnnotator.current.config

    // Text without inline images needs none of the image sizing and promotion state below.
    if (!content.hasInlineImages()) {
        val segment: @Composable (Modifier) -> Unit = { segmentModifier ->
            MarkdownTextSegment(content, segmentModifier, style, inlineContent.inlineContent, extendedSpans, baseColor, animations, onTextLayout)
        }
        if (content.hasLinks()) {
            // Pin descendants (text + inline link nodes) to source order, see the image path below (#487).
            Box(modifier = modifier.semantics { isTraversalGroup = true }) { segment(Modifier) }
        } else {
            segment(modifier)
        }
        return
    }

    // Resolved line height in pixels; used to decide whether an image
    // should be inline or promoted to a block element. Resolves `sp`, `em`,
    // and unspecified units without crashing (`toPx()` only supports `sp`).
    val lineHeightPx = with(density) {
        // `em` is relative to the font size, so resolve that to px first.
        val fontSizePx = toPxOrZero(style.fontSize, relativeToPx = 0f)
        when {
            style.lineHeight.isSpecified -> toPxOrZero(style.lineHeight, relativeToPx = fontSizePx)
            else -> fontSizePx
        }
    }

    val imageSizes = rememberImageSizes()
    val containerSize = imageSizes.container
    val imageSizeByLink = imageSizes.byLink

    val inlineImageAsBlock = annotatorConfig.inlineImageAsBlock
    // From here on the text is `keyed`, in which images that differ only in their link have their own id.
    val keyed = remember(content) { content.keyImagesByLink() }
    val imageNodes = remember(node) { collectImageNodes(node) }
    // Wrap the build in derivedStateOf so chatty image-size updates from
    // imageSizeByLink only invalidate downstream when the resolved content
    // or block-range list actually changes.
    val resolved by remember(
        node,
        inlineContent.inlineContent,
        keyed,
        transformer,
        inlineImageWidth,
        lineHeightPx,
        inlineImageAsBlock,
        imageNodes,
        density,
    ) {
        derivedStateOf {
            // Pass the SnapshotStateMap directly so the snapshot system tracks
            // per-key reads. Only image URLs actually queried by this node
            // invalidate the derived state.
            val blocks = mutableListOf<BlockImageRange>()
            val map = inlineContent.inlineContent + buildImageInlineContent(
                content = keyed,
                node = node,
                transformer = transformer,
                density = density,
                containerSize = containerSize.value,
                inlineImageWidth = inlineImageWidth,
                imageSizeByLink = imageSizeByLink,
                lineHeightPx = lineHeightPx,
                inlineImageAsBlock = inlineImageAsBlock,
                imageNodes = imageNodes,
                onBlockImage = { range -> blocks += range },
                imageSizeChanged = { link, size -> imageSizeByLink += (link to size) },
            )
            map to blocks.sortedBy { it.start }
        }
    }
    val resolvedInlineContent = resolved.first
    val blockImageRanges = resolved.second

    // Remembered here, as a lambda created inside `sizeForImages` would be a new one for every composition.
    val onContainerSize: (Size) -> Unit = remember(containerSize) { { containerSize.value = it } }
    val sizeForImages: Modifier.() -> Modifier = {
        if (content.hasInlineImages()) imageContainerSize(onSize = onContainerSize) else this
    }

    val containerModifier: @Composable (Modifier) -> Modifier = { base ->
        // Pin descendants (text + inline link nodes) to source order. Without this,
        // TalkBack reorders interactive link nodes after non-interactive text — see #487.
        base.semantics { isTraversalGroup = true }.sizeForImages()
    }

    val textSegment: @Composable (AnnotatedString, Modifier) -> Unit = { segment, segmentModifier ->
        MarkdownTextSegment(segment, segmentModifier, style, resolvedInlineContent, extendedSpans, baseColor, animations, onTextLayout)
    }

    if (blockImageRanges.isEmpty()) {
        if (content.hasLinks()) {
            Box(modifier = containerModifier(modifier)) {
                textSegment(keyed, Modifier)
            }
        } else {
            textSegment(keyed, modifier.sizeForImages())
        }
    } else {
        val components = LocalMarkdownComponents.current
        val typography = LocalMarkdownTypography.current
        Column(modifier = containerModifier(modifier)) {
            var cursor = 0
            blockImageRanges.forEach { range ->
                if (range.start > cursor) {
                    textSegment(keyed.subSequence(cursor, range.start), Modifier)
                }
                CompositionLocalProvider(LocalBlockImageSize provides (imageSizeByLink[range.url] ?: Size.Unspecified)) {
                    LinkedBlockImage(keyed.linkAt(range.start, range.end)) {
                        if (sourceContent != null && range.imageNode != null) {
                            components.image(MarkdownComponentModel(sourceContent, range.imageNode, typography))
                        } else {
                            BlockFallbackImage(range.url)
                        }
                    }
                }
                cursor = range.end
            }
            if (cursor < keyed.length) {
                textSegment(keyed.subSequence(cursor, keyed.length), Modifier)
            }
        }
    }
}

private fun AnnotatedString.hasLinks(): Boolean = getLinkAnnotations(0, length).isNotEmpty()

/** A single text of [MarkdownText]: the whole content, or a slice of it between two block images. */
@Composable
private fun MarkdownTextSegment(
    segment: AnnotatedString,
    modifier: Modifier,
    style: TextStyle,
    inlineContent: Map<String, InlineTextContent>,
    extendedSpans: ExtendedSpans?,
    baseColor: Color,
    animations: MarkdownAnimations,
    onTextLayout: ((TextLayoutResult, Color?) -> Unit)?,
) {
    // Apply ExtendedSpans per-segment so the (0..0) marker the extender
    // adds is preserved in each rendered slice and `drawBehind` aligns
    // with the segment's own text layout.
    val extended = if (extendedSpans != null) {
        remember(segment) { extendedSpans.extend(segment) }
    } else segment
    val shown = remember(extended) { extended.withOneCharacterPlaceholders() }
    val segmentDrawModifier = if (extendedSpans != null) {
        modifier.drawBehind(extendedSpans)
    } else modifier
    // #569: a paragraph with links merges so TalkBack reads it. Inside a list item the item merges instead (#668),
    // so the paragraph is read in the same stop as the item's marker.
    val finalModifier = if (segment.hasLinks() && !LocalMarkdownMergingAncestor.current) {
        segmentDrawModifier.semantics(mergeDescendants = true) { }
    } else {
        segmentDrawModifier
    }
    MarkdownBasicText(
        text = shown,
        modifier = finalModifier.let { animations.animateTextSize(it) },
        style = style,
        inlineContent = inlineContent,
        onTextLayout = { result ->
            extendedSpans?.onTextLayout(result, baseColor)
            onTextLayout?.invoke(result, baseColor)
        }
    )
}

internal fun collectImageNodes(root: ASTNode): List<ASTNode> {
    val list = mutableListOf<ASTNode>()
    fun visit(n: ASTNode) {
        if (n.type == MarkdownElementTypes.IMAGE) list += n
        n.children.forEach { visit(it) }
    }
    visit(root)
    return list
}

internal data class BlockImageRange(val url: String, val start: Int, val end: Int, val imageNode: ASTNode?)

@Composable
private fun BlockFallbackImage(url: String) {
    LocalImageTransformer.current.transform(url)?.let { imageData ->
        Image(
            painter = imageData.painter,
            contentDescription = imageData.contentDescription,
            modifier = imageData.modifierKeepingBlockSize(),
            alignment = imageData.alignment,
            contentScale = imageData.contentScale,
            alpha = imageData.alpha,
            colorFilter = imageData.colorFilter,
        )
    }
}

/** Whether [buildImageInlineContent] has anything to build. Annotators can add images to any node, so ask the text. */
internal fun AnnotatedString.hasInlineImages(): Boolean =
    getStringAnnotations(0, length).any { it.item.startsWith("${MARKDOWN_TAG_IMAGE_URL}_") }

internal fun buildImageInlineContent(
    content: AnnotatedString,
    node: ASTNode,
    transformer: ImageTransformer,
    density: Density,
    containerSize: Size,
    inlineImageWidth: ImageWidth,
    imageSizeByLink: Map<String, Size>,
    defaultImageSize: Size = Size.Unspecified,
    lineHeightPx: Float = 0f,
    inlineImageAsBlock: Boolean = true,
    imageNodes: List<ASTNode> = emptyList(),
    onBlockImage: ((BlockImageRange) -> Unit)? = null,
    imageSizeChanged: ((link: String, Size) -> Unit)? = null,
): Map<String, InlineTextContent> {
    val annotations = content.getStringAnnotations(0, content.length)
        .filter { it.item.startsWith("${MARKDOWN_TAG_IMAGE_URL}_") }
        .sortedBy { it.start }

    fun shouldPromote(url: String): Boolean {
        val imageSize = imageSizeByLink[url] ?: defaultImageSize
        return inlineImageAsBlock &&
                lineHeightPx > 0f &&
                !imageSize.isUnspecified &&
                imageSize.height > lineHeightPx * MarkdownAnnotatorConfig.BLOCK_FALLBACK_LINE_MULTIPLIER
    }

    annotations.forEachIndexed { index, annotation ->
        val url = imageUrlOfId(annotation.item)
        if (shouldPromote(url)) {
            onBlockImage?.invoke(
                BlockImageRange(
                    url = url,
                    start = annotation.start,
                    end = annotation.end,
                    imageNode = imageNodes.getOrNull(index),
                )
            )
        }
    }

    val byTag = annotations.groupBy { it.item }
    return byTag.mapNotNull { (tag, occurrences) ->
        val url = imageUrlOfId(tag)
        if (shouldPromote(url)) return@mapNotNull null

        val imageSize = imageSizeByLink[url] ?: defaultImageSize
        val config = transformer.placeholderConfig(
            url,
            density,
            containerSize,
            inlineImageWidth,
            imageSize,
            imageSizeChanged,
        )

        // All occurrences of an id have the same link, see `keyImagesByLink`.
        val link = content.linkAt(occurrences.first().start, occurrences.first().end)

        // Config size is in DP, convert to SP for Placeholder TextUnit
        tag to InlineTextContent(
            Placeholder(
                width = with(density) { config.size.width.dp.toSp() },
                height = with(density) { config.size.height.dp.toSp() },
                placeholderVerticalAlign = config.verticalAlign
            )
        ) {
            // The argument can be just the first character of the URL, so the URL is taken from the id.
            LinkedInlineImage(link) {
                // Render the image and observe its intrinsic size
                MarkdownInlineImageWithSize(
                    link = url,
                    node = node,
                    transformer = transformer,
                    density = density,
                    onSizeDetected = { detectedSize ->
                        // Update size cache when image loads
                        imageSizeChanged?.invoke(url, detectedSize)
                    }
                )
            }
        }
    }.toMap()
}

@Composable
private fun MarkdownInlineImageWithSize(
    link: String,
    node: ASTNode,
    transformer: ImageTransformer,
    density: Density,
    onSizeDetected: (Size) -> Unit,
) {
    val imageData = transformer.transform(link)

    // Detect intrinsic size when painter becomes available
    val intrinsicSize = imageData?.let { transformer.intrinsicSize(it.painter) } ?: Size.Unspecified
    if (intrinsicSize != Size.Unspecified) {
        SideEffect { onSizeDetected(intrinsicSize) }
    }

    // Delegate to the customizable component
    LocalMarkdownComponents.current.inlineImage(
        MarkdownComponentModel(link, node, LocalMarkdownTypography.current)
    )
}
