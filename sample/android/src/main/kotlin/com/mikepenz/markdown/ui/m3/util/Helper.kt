package com.mikepenz.markdown.ui.m3.util

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.elements.MarkdownTable
import com.mikepenz.markdown.compose.elements.MarkdownTableHeader
import com.mikepenz.markdown.compose.elements.MarkdownTableRow
import com.mikepenz.markdown.model.MarkdownState
import com.mikepenz.markdown.model.MarkdownTableColumnWidth
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Content
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Fit
import com.mikepenz.markdown.model.MarkdownTableColumnWidth.Fixed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.highlightedCodeBlock
import com.mikepenz.markdown.compose.elements.highlightedCodeFence
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.rememberMarkdownState
import com.mikepenz.markdown.sample.rememberCheckAnnotator
import com.mikepenz.markdown.sample.rememberCheckInlineContent
import com.mikepenz.markdown.ui.m3.theme.SampleTheme

@Composable
fun TestMarkdown(content: String) = SampleTheme(isSystemInDarkTheme()) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        Markdown(rememberMarkdownState(content))
    }
}

@Composable
fun TestMarkdownTableInline(content: String) = SampleTheme(isSystemInDarkTheme()) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        Markdown(
            rememberMarkdownState(content),
            annotator = rememberCheckAnnotator(),
            inlineContent = rememberCheckInlineContent(),
        )
    }
}

@Composable
fun TestMarkdownCodeBlock(content: String) = SampleTheme(isSystemInDarkTheme()) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        Markdown(
            rememberMarkdownState(content),
            components = markdownComponents(
                codeBlock = highlightedCodeBlock,
                codeFence = highlightedCodeFence,
            ),
        )
    }
}

/** Renders the same table once per way of sizing its columns. */
@Composable
fun TestMarkdownTableColumnWidths(content: String) = SampleTheme(isSystemInDarkTheme()) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        val state = rememberMarkdownState(content)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Default: equal columns")
            Markdown(state, modifier = Modifier.fillMaxWidth())
            Text("Fixed, Fixed, Fixed")
            TableMarkdown(state) { column -> Fixed(listOf(120.dp, 180.dp, 80.dp)[column]) }
            Text("Content: widest cell, scrolls")
            TableMarkdown(state) { Content() }
            Text("Fit: within the available width")
            TableMarkdown(state) { Fit() }
            Text("Fit with wrapping cells")
            TableMarkdown(state, maxLines = Int.MAX_VALUE) { Fit() }
            Text("Content, Fit, Content with wrapping cells")
            TableMarkdown(state, maxLines = Int.MAX_VALUE) { column -> if (column == 1) Fit() else Content() }
        }
    }
}

@Composable
private fun TableMarkdown(state: MarkdownState, maxLines: Int = 1, columnWidth: (Int) -> MarkdownTableColumnWidth) {
    Markdown(
        state,
        modifier = Modifier.fillMaxWidth(),
        components = markdownComponents(
            table = {
                MarkdownTable(
                    content = it.content,
                    node = it.node,
                    style = it.typography.table,
                    columnWidth = columnWidth,
                    headerBlock = { content, header, tableWidth, style ->
                        MarkdownTableHeader(content, header, tableWidth, style, maxLines = maxLines)
                    },
                    rowBlock = { content, row, tableWidth, style ->
                        MarkdownTableRow(content, row, tableWidth, style, maxLines = maxLines)
                    },
                )
            },
        ),
    )
}
