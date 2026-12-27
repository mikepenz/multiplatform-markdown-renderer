package com.mikepenz.markdown.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownTable
import com.mikepenz.markdown.compose.elements.MarkdownTableHeader
import com.mikepenz.markdown.compose.elements.MarkdownTableRow
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.MarkdownTableColumnWidth
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Content
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Fit
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Fixed
import com.mikepenz.markdown.model.rememberMarkdownState

private enum class ColumnWidths(val label: String, val columnWidth: ((Int) -> MarkdownTableColumnWidth)?) {
    Default("Default", null),
    AllFixed("Fixed", { column -> Fixed(if (column == 1) 200.dp else 110.dp) }),
    AllContent("Content", { Content() }),
    AllFit("Fit", { Fit() }),
    Mixed("Content, Fit, Content", { column -> if (column == 1) Fit() else Content() }),
}

private val TABLE = """
    | Card | Points | When drawn |
    |------|--------|------------|
    | Joker | — | 0 |
    | Ace | — | 1 |
    | 2–6 | — | Face value |
    | 7–8 | Check your state | Face value |
    | 9–10 | Look at them | Face value |
    | Jack / Queen | Swap one card unseen | 10 |
    | Black King | Look at 1 of yours + 1 of theirs, then swap 1 card | 10 |
    | Red King | — | -1 |
""".trimIndent()

/** Compares the ways of sizing table columns, at a width which can be changed. */
@Composable
internal fun TableWidthsPage(modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf(ColumnWidths.Mixed) }
    var wrap by rememberSaveable { mutableStateOf(true) }
    var tableWidth by remember { mutableFloatStateOf(400f) }
    val state = rememberMarkdownState(TABLE)

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ColumnWidths.entries.forEach {
                FilterChip(selected = it == selected, onClick = { selected = it }, label = { Text(it.label) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = wrap, onCheckedChange = { wrap = it })
            Text("Wrap cells", color = MaterialTheme.colorScheme.onBackground)
        }
        Text("Width: ${tableWidth.toInt()} dp", color = MaterialTheme.colorScheme.onBackground)
        Slider(value = tableWidth, onValueChange = { tableWidth = it }, valueRange = 240f..900f)

        val maxLines = if (wrap) Int.MAX_VALUE else 1
        Markdown(
            markdownState = state,
            modifier = Modifier.width(tableWidth.dp).fillMaxWidth(),
            components = markdownComponents(
                table = {
                    MarkdownTable(
                        content = it.content,
                        node = it.node,
                        style = it.typography.table,
                        columnWidth = selected.columnWidth,
                        headerBlock = { content, header, rowWidth, style ->
                            MarkdownTableHeader(content, header, rowWidth, style, maxLines = maxLines)
                        },
                        rowBlock = { content, row, rowWidth, style ->
                            MarkdownTableRow(content, row, rowWidth, style, maxLines = maxLines)
                        },
                    )
                },
            ),
        )
    }
}
