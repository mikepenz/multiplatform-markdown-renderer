package com.mikepenz.markdown.compose.elements

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.compose.Markdown
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.model.DefaultMarkdownColors
import com.mikepenz.markdown.model.DefaultMarkdownTypography
import com.mikepenz.markdown.model.MarkdownTableColumnWidth
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Content
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Fit
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Fixed
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownInlineContent
import org.intellij.markdown.MarkdownElementTypes
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MarkdownTableColumnWidthTest {
    private val long = "A rather long description which does not fit into the width of this table at all"
    private val table = """
        | Card | Text | Points |
        |------|------|--------|
        | Ace | $long | 1 |
    """.trimIndent()

    private val colors = DefaultMarkdownColors(
        text = Color.Black,
        codeBackground = Color.LightGray,
        inlineCodeBackground = Color.LightGray,
        dividerColor = Color.Gray,
        tableBackground = Color.White,
        highlightText = Color.Black,
        highlightBackground = Color.Yellow,
    )
    private val style = TextStyle.Default
    private val typography = DefaultMarkdownTypography(
        style, style, style, style, style, style, style, style, style, style, style, style, style, style,
        TextLinkStyles(), style,
    )

    private fun ComposeUiTest.setTable(width: Dp = 400.dp, columnWidth: (Int) -> MarkdownTableColumnWidth) {
        setContent {
            Box(Modifier.width(width)) {
                Markdown(
                    table, colors, typography,
                    components = markdownComponents(
                        table = { MarkdownTable(it.content, it.node, it.typography.table, columnWidth = columnWidth) },
                    ),
                    immediate = true,
                )
            }
        }
    }

    private fun ComposeUiTest.left(text: String) = onNodeWithText(text, substring = true).getUnclippedBoundsInRoot().left

    private fun ComposeUiTest.right(text: String) = onNodeWithText(text, substring = true).getUnclippedBoundsInRoot().right

    @Test
    fun fixedColumnsHaveTheGivenWidth() = runComposeUiTest {
        setTable { Fixed(listOf(80.dp, 120.dp, 90.dp)[it]) }

        // 16.dp of cell padding
        assertEquals(16.dp, left("Ace"))
        assertEquals(96.dp, left(long))
        assertEquals(216.dp, left("1"))
    }

    @Test
    fun contentColumnsAreAsWideAsTheirWidestCell() = runComposeUiTest {
        setTable { Content() }

        // The header "Card" is wider than "Ace", and the long text pushes the last column out of the table.
        assertEquals(right("Card") + 32.dp, left(long))
        assertTrue(left("1") > 400.dp)
    }

    @Test
    fun fitColumnsStayWithinTheTableAndOnlyCutTheWideOne() = runComposeUiTest {
        setTable { Fit() }

        // The narrow columns keep their content width, the wide one gets what is left.
        assertEquals(right("Card") + 32.dp, left(long))
        assertEquals(right(long) + 32.dp, left("Points"))
        assertEquals(400.dp - 16.dp, right("Points"))
    }

    @Test
    fun columnsFollowAWidthChange() = runComposeUiTest {
        val width = mutableStateOf(400.dp)
        setContent {
            Box(Modifier.width(width.value)) {
                Markdown(
                    table, colors, typography,
                    components = markdownComponents(
                        table = { MarkdownTable(it.content, it.node, it.typography.table, columnWidth = { Fit() }) },
                    ),
                    immediate = true,
                )
            }
        }
        width.value = 300.dp
        waitForIdle()

        assertEquals(300.dp - 16.dp, right("Points"))
    }

    @Test
    fun columnsFollowACellWhichChangesItsSize() = runComposeUiTest {
        val imageWidth = mutableStateOf(50.sp)
        setContent {
            Markdown(
                "| A | B |\n|---|---|\n| [icon] | end |\n\n[icon]: https://example.com",
                colors, typography,
                components = markdownComponents(
                    table = { MarkdownTable(it.content, it.node, it.typography.table, columnWidth = { Content() }) },
                ),
                annotator = markdownAnnotator { _, node ->
                    (node.type == MarkdownElementTypes.SHORT_REFERENCE_LINK).also { if (it) appendInlineContent("icon") }
                },
                inlineContent = markdownInlineContent(
                    mapOf("icon" to InlineTextContent(Placeholder(imageWidth.value, 10.sp, PlaceholderVerticalAlign.Center)) {}),
                ),
                immediate = true,
            )
        }
        val before = left("end")

        imageWidth.value = 150.sp
        waitForIdle()

        assertEquals(before + 100.dp, left("end"))
        // The header did not change itself, but has to move along.
        assertEquals(left("end"), left("B"))
    }

    @Test
    fun rowsAreMeasuredOncePerLayout() = runComposeUiTest {
        var measured = 0
        val width = mutableStateOf(400.dp)
        setContent {
            Box(Modifier.width(width.value)) {
                Markdown(
                    table, colors, typography,
                    components = markdownComponents(
                        table = {
                            MarkdownTable(
                                it.content, it.node, it.typography.table,
                                columnWidth = { Fit() },
                                rowBlock = { content, row, tableWidth, style ->
                                    val counting = Modifier.layout { measurable, constraints ->
                                        // Intrinsic queries run this block as well, but without a width.
                                        if (constraints.hasBoundedWidth) measured++
                                        val placeable = measurable.measure(constraints)
                                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                    }
                                    Box(counting) { MarkdownTableRow(content, row, tableWidth, style) }
                                },
                            )
                        },
                    ),
                    immediate = true,
                )
            }
        }
        waitForIdle()
        assertEquals(1, measured)

        width.value = 300.dp
        waitForIdle()
        assertEquals(2, measured)
    }

    @Test
    fun shrinkingColumnsShareTheSpaceAndKeepTheirMinimum() {
        val fit = ColumnSizing(min = 50, max = 1000, shrinks = true)
        val fixed = ColumnSizing(min = 100, max = 100, shrinks = false)

        assertContentEquals(
            intArrayOf(100, 80, 221),
            resolveColumnWidths(listOf(fixed, fit, fit), intArrayOf(10, 80, 900), available = 401),
        )
        assertContentEquals(
            intArrayOf(101, 100, 100),
            resolveColumnWidths(listOf(fit, fit, fit), intArrayOf(500, 500, 500), available = 301),
        )
        // No space is left, so the column keeps its minimum and the table scrolls.
        assertContentEquals(intArrayOf(100, 50), resolveColumnWidths(listOf(fixed, fit), intArrayOf(0, 900), 80))
        assertContentEquals(intArrayOf(900), resolveColumnWidths(listOf(fit), intArrayOf(900), Constraints.Infinity))
    }
}
