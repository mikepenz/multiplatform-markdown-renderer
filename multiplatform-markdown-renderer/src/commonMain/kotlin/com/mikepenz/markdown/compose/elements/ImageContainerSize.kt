package com.mikepenz.markdown.compose.elements

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.model.ImageTransformer

/** Stands for "no height limit". Finite, so that a custom `placeholderConfig` never computes with infinity. */
internal const val UNLIMITED_IMAGE_CONTAINER_HEIGHT_PX = 100_000f

/**
 * Reports the space offered to a text, which is what its inline images have to fit into.
 *
 * The space is taken from the constraints during measurement. Reading the parent's coordinates during placement gives a
 * similar answer, but Compose then places the node again whenever an ancestor moves, such as on every frame of a scroll.
 *
 * @param limitHeight whether images also have to fit the offered height. A table row gets its height from its content,
 *   so cells pass `false`.
 */
internal fun Modifier.imageContainerSize(limitHeight: Boolean = true, onSize: (Size) -> Unit): Modifier =
    this then ImageContainerSizeElement(limitHeight, onSize)

private data class ImageContainerSizeElement(
    val limitHeight: Boolean,
    val onSize: (Size) -> Unit,
) : ModifierNodeElement<ImageContainerSizeNode>() {
    override fun create() = ImageContainerSizeNode(limitHeight, onSize)

    override fun update(node: ImageContainerSizeNode) {
        node.limitHeight = limitHeight
        node.onSize = onSize
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "imageContainerSize"
        properties["limitHeight"] = limitHeight
    }
}

private class ImageContainerSizeNode(
    var limitHeight: Boolean,
    var onSize: (Size) -> Unit,
) : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth.toFloat()
        } else {
            ImageTransformer.DEFAULT_IMAGE_SIDE_LENGTH_DP.dp.toPx()
        }
        val height = if (limitHeight && constraints.hasBoundedHeight) {
            constraints.maxHeight.toFloat()
        } else {
            UNLIMITED_IMAGE_CONTAINER_HEIGHT_PX
        }
        onSize(Size(width, height))

        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    // The default implementations run `measure` with made up constraints, which must not be reported as a size.
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.minIntrinsicHeight(width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.maxIntrinsicHeight(width)
}
