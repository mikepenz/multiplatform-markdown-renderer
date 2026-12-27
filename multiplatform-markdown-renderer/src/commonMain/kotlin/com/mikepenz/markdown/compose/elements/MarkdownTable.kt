package com.mikepenz.markdown.compose.elements

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.times
import com.mikepenz.markdown.annotator.AnnotatorSettings
import com.mikepenz.markdown.annotator.annotatorSettings
import com.mikepenz.markdown.annotator.buildMarkdownAnnotatedString
import com.mikepenz.markdown.compose.LocalImageTransformer
import com.mikepenz.markdown.compose.LocalImageWidth
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.LocalMarkdownDimens
import com.mikepenz.markdown.compose.LocalMarkdownInlineContent
import com.mikepenz.markdown.compose.elements.material.MarkdownBasicText
import com.mikepenz.markdown.model.MarkdownTableColumnWidth
import kotlinx.collections.immutable.toPersistentMap
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.findChildOfType
import org.intellij.markdown.flavours.gfm.GFMElementTypes.HEADER
import org.intellij.markdown.flavours.gfm.GFMElementTypes.ROW
import org.intellij.markdown.flavours.gfm.GFMTokenTypes.CELL
import org.intellij.markdown.flavours.gfm.GFMTokenTypes.TABLE_SEPARATOR
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Internal hook so the table iteration can pass the current body row index
 * (header is row 0, body rows start at 1) to [MarkdownTableRow] without
 * breaking the public `rowBlock` lambda signature. Custom `rowBlock`
 * implementations can read this to set their own collection semantics.
 */
val LocalTableRowIndex = compositionLocalOf { 1 }

/** The width in pixels the rows of the surrounding [MarkdownTable] are laid out with, or 0 if it is not known. */
private val LocalTableRowWidth = compositionLocalOf { 0 }

/** The columns of the surrounding [MarkdownTable], or null if they all share its width equally. */
private val LocalTableColumns = compositionLocalOf<TableColumns?> { null }

/**
 * The width [cell] is expected to get in a [MarkdownTableRow]. Unspecified outside of a table.
 * The images of the cell can then be sized before it is measured.
 */
@Composable
private fun expectedCellContainer(cell: ASTNode): Size {
    val rowWidth = LocalTableRowWidth.current
    val cells = cell.parent?.children?.filter { it.type == CELL } ?: return Size.Unspecified
    val index = cells.indexOf(cell)
    if (index < 0) return Size.Unspecified

    val columns = LocalTableColumns.current
    val density = LocalDensity.current
    val padding = with(density) { LocalMarkdownDimens.current.tableCellPadding.roundToPx() }
    val width = if (columns != null) {
        // The width depends on the content, so start with the widest the column may get.
        val sizing = columns.specs.getOrNull(index)?.toSizing(density) ?: return Size.Unspecified
        val limit = if (sizing.min == sizing.max || rowWidth <= 0) sizing.max else minOf(sizing.max, rowWidth)
        limit - 2 * padding
    } else {
        if (rowWidth <= 0) return Size.Unspecified
        // As `Row` does it: pixels lost or gained by rounding the shares are handed out to the first children.
        val share = (rowWidth / cells.size.toFloat()).roundToInt()
        val remainder = rowWidth - share * cells.size
        share + (if (index < abs(remainder)) remainder.sign else 0) - 2 * padding
    }
    return if (width > 0) Size(width.toFloat(), UNLIMITED_IMAGE_CONTAINER_HEIGHT_PX) else Size.Unspecified
}

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
@Composable
fun MarkdownTable(
    content: String,
    node: ASTNode,
    style: TextStyle,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
    headerBlock: @Composable (String, ASTNode, Dp, TextStyle) -> Unit = { content, header, tableWidth, style ->
        MarkdownTableHeader(
            content = content, header = header, tableWidth = tableWidth, style = style, annotatorSettings = annotatorSettings,
        )
    },
    rowBlock: @Composable (String, ASTNode, Dp, TextStyle) -> Unit = { content, header, tableWidth, style ->
        MarkdownTableRow(
            content = content, header = header, tableWidth = tableWidth, style = style, annotatorSettings = annotatorSettings,
        )
    },
) {
    MarkdownTable(
        content = content,
        node = node,
        style = style,
        annotatorSettings = annotatorSettings,
        columnWidth = null,
        headerBlock = headerBlock,
        rowBlock = rowBlock,
    )
}

/**
 * Renders a GFM table.
 *
 * By default all columns are equally wide: they share the available width, and each is at least
 * [com.mikepenz.markdown.model.MarkdownDimens.tableCellWidth] wide, with the table scrolling horizontally if needed.
 *
 * @param columnWidth sizes each column on its own, given its index. If set, [headerBlock] and [rowBlock] have to support
 *   intrinsic measurements (no `BoxWithConstraints` or lazy layouts), and only rows built with [MarkdownTableHeader]
 *   and [MarkdownTableRow] follow these widths. The `tableWidth` passed to the blocks does not reflect them.
 */
@Composable
fun MarkdownTable(
    content: String,
    node: ASTNode,
    style: TextStyle,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
    columnWidth: ((column: Int) -> MarkdownTableColumnWidth)? = null,
    headerBlock: @Composable (String, ASTNode, Dp, TextStyle) -> Unit = { content, header, tableWidth, style ->
        MarkdownTableHeader(
            content = content, header = header, tableWidth = tableWidth, style = style, annotatorSettings = annotatorSettings,
        )
    },
    rowBlock: @Composable (String, ASTNode, Dp, TextStyle) -> Unit = { content, header, tableWidth, style ->
        MarkdownTableRow(
            content = content, header = header, tableWidth = tableWidth, style = style, annotatorSettings = annotatorSettings,
        )
    },
) {
    val tableMaxWidth = LocalMarkdownDimens.current.tableMaxWidth
    val tableCellWidth = LocalMarkdownDimens.current.tableCellWidth
    val tableCornerSize = LocalMarkdownDimens.current.tableCornerSize

    val columnsCount = remember(node) { node.findChildOfType(HEADER)?.children?.count { it.type == CELL } ?: 0 }
    val rowsCount = remember(node) { node.children.count { it.type == ROW } + 1 /* header */ }
    val tableWidth = columnsCount * tableCellWidth

    val backgroundCodeColor = LocalMarkdownColors.current.tableBackground
    BoxWithConstraints(
        modifier = Modifier
            .background(backgroundCodeColor, RoundedCornerShape(tableCornerSize))
            .widthIn(max = tableMaxWidth)
            .semantics {
                collectionInfo = CollectionInfo(rowCount = rowsCount, columnCount = columnsCount)
            }
    ) {
        val specs = columnWidth?.let { List(columnsCount, it) }
        val columns = remember(specs, node) { specs?.let(::TableColumns) }
        val scrollable = columns == null && maxWidth <= tableWidth
        val rowWidth = when {
            scrollable -> with(LocalDensity.current) { tableWidth.roundToPx() }
            constraints.hasBoundedWidth -> constraints.maxWidth
            else -> 0
        }

        val rows: @Composable () -> Unit = {
            CompositionLocalProvider(LocalTableRowWidth provides rowWidth, LocalTableColumns provides columns) {
                // Body rows start at semantic index 1 because the header occupies row 0.
                var rowIndex = 1
                node.children.forEach {
                    when (it.type) {
                        HEADER -> headerBlock(content, it, tableWidth, style)
                        ROW -> {
                            CompositionLocalProvider(LocalTableRowIndex provides rowIndex) {
                                rowBlock(content, it, tableWidth, style)
                            }
                            rowIndex++
                        }
                        TABLE_SEPARATOR -> MarkdownDivider()
                    }
                }
            }
        }

        if (columns != null) {
            val available = constraints.maxWidth
            Layout(
                content = rows,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                measurePolicy = remember(columns, available) { TableMeasurePolicy(columns, available) },
            )
        } else {
            Column(
                modifier = if (scrollable) {
                    Modifier.horizontalScroll(rememberScrollState()).requiredWidth(tableWidth)
                } else Modifier.fillMaxWidth()
            ) {
                rows()
            }
        }
    }
}

/** A row of cells, which either follow the columns of the table or share the row equally. */
@Composable
private fun TableCells(
    tableWidth: Dp,
    verticalAlignment: Alignment.Vertical,
    modifier: Modifier = Modifier,
    cells: @Composable (cellModifier: Modifier) -> Unit,
) {
    val tableCellPadding = LocalMarkdownDimens.current.tableCellPadding
    val columns = LocalTableColumns.current
    if (columns != null) {
        Layout(
            content = { cells(Modifier.padding(tableCellPadding)) },
            measurePolicy = remember(columns, verticalAlignment) { TableRowMeasurePolicy(columns, verticalAlignment) },
        )
    } else {
        Row(verticalAlignment = verticalAlignment, modifier = Modifier.widthIn(tableWidth).then(modifier)) {
            cells(Modifier.padding(tableCellPadding).weight(1f))
        }
    }
}

@Composable
fun MarkdownTableHeader(
    content: String,
    header: ASTNode,
    tableWidth: Dp,
    style: TextStyle,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    TableCells(tableWidth, verticalAlignment, Modifier.height(IntrinsicSize.Max)) { cellModifier ->
        header.children.filter { it.type == CELL }.forEachIndexed { colIndex, cell ->
            Column(
                modifier = cellModifier
                    .semantics {
                        heading()
                        collectionItemInfo = CollectionItemInfo(
                            rowIndex = 0, rowSpan = 1,
                            columnIndex = colIndex, columnSpan = 1,
                        )
                    },
            ) {
                MarkdownTableBasicText(
                    content = content,
                    cell = cell,
                    style = style.copy(fontWeight = FontWeight.Bold),
                    maxLines = maxLines,
                    overflow = overflow,
                    annotatorSettings = annotatorSettings,
                )
            }
        }
    }
}

@Composable
fun MarkdownTableRow(
    content: String,
    header: ASTNode,
    tableWidth: Dp,
    style: TextStyle,
    rowIndex: Int = LocalTableRowIndex.current,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    TableCells(tableWidth, verticalAlignment) { cellModifier ->
        header.children.filter { it.type == CELL }.forEachIndexed { colIndex, cell ->
            Column(
                modifier = cellModifier
                    .semantics {
                        collectionItemInfo = CollectionItemInfo(
                            rowIndex = rowIndex, rowSpan = 1,
                            columnIndex = colIndex, columnSpan = 1,
                        )
                    },
            ) {
                MarkdownTableBasicText(
                    content = content,
                    cell = cell,
                    style = style,
                    maxLines = maxLines,
                    overflow = overflow,
                    annotatorSettings = annotatorSettings,
                )
            }
        }
    }
}

/**
 * Renders an individual table cell.
 *
 * GFM table cells contain inline content only (no block elements). This composable builds the
 * cell's [androidx.compose.ui.text.AnnotatedString] via the standard inline annotator pipeline
 * and resolves inline content from two sources:
 *  - user-provided placeholders via [LocalMarkdownInlineContent]
 *  - inline images (`![alt](url)`) found in the cell, rendered through [LocalImageTransformer]
 *
 * Images in cells are always rendered inline (the GFM spec disallows block content inside cells),
 * so block-image promotion is intentionally disabled.
 */
@Composable
fun MarkdownTableBasicText(
    content: String,
    cell: ASTNode,
    style: TextStyle,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    val text = buildAnnotatedString {
        pushStyle(style.toSpanStyle())
        buildMarkdownAnnotatedString(content = content, node = cell, annotatorSettings = annotatorSettings)
        pop()
    }

    val userInlineContent = LocalMarkdownInlineContent.current.inlineContent

    // Only inline images need the size of the cell and the state that goes with it.
    if (!text.hasInlineImages()) {
        MarkdownBasicText(
            text = text,
            style = style,
            maxLines = maxLines,
            overflow = overflow,
            inlineContent = userInlineContent,
        )
        return
    }

    val transformer = LocalImageTransformer.current
    val inlineImageWidth = LocalImageWidth.current
    val density = LocalDensity.current

    val imageSizes = rememberImageSizes(initialContainer = expectedCellContainer(cell))
    val containerSize = imageSizes.container
    val imageSizeByLink = imageSizes.byLink
    val imageSizeByLinkSnapshot = imageSizeByLink.toPersistentMap()

    val resolvedInlineContent = remember(
        text, userInlineContent, transformer, inlineImageWidth,
        containerSize.value, imageSizeByLinkSnapshot,
    ) {
        userInlineContent + buildImageInlineContent(
            content = text,
            node = cell,
            transformer = transformer,
            density = density,
            containerSize = containerSize.value,
            inlineImageWidth = inlineImageWidth,
            imageSizeByLink = imageSizeByLinkSnapshot,
            inlineImageAsBlock = false,
            imageSizeChanged = { link, size -> imageSizeByLink += (link to size) },
        )
    }

    MarkdownBasicText(
        text = text,
        modifier = Modifier.imageContainerSize(limitHeight = false) { containerSize.value = it },
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        inlineContent = resolvedInlineContent,
    )
}
