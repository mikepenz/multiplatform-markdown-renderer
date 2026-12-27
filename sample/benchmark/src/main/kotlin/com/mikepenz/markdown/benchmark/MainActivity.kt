package com.mikepenz.markdown.benchmark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownTable
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.MarkdownTableColumnWidth
import com.mikepenz.markdown.model.parseMarkdown

/**
 * One large Markdown document as the first item of a `LazyColumn`, followed by filler items: a post above its comments.
 *
 * Intent extras: `content` picks `assets/<content>.md` (`tables`, `text` or `images`), `index` the list item to start at,
 * `columns` how table columns are sized (`default`, `fixed`, `content` or `fit`).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = intent.getStringExtra("content") ?: "tables"
        val body = assets.open("$content.md").bufferedReader().use { it.readText() }
        val index = intent.getIntExtra("index", 0)
        val columnWidth: ((Int) -> MarkdownTableColumnWidth)? = when (intent.getStringExtra("columns")) {
            // As wide as the default columns, so both lay out the same.
            "fixed" -> { _ -> MarkdownTableColumnWidth.Fixed(160.dp) }
            "content" -> { _ -> MarkdownTableColumnWidth.Content() }
            "fit" -> { _ -> MarkdownTableColumnWidth.Fit() }
            else -> null
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    // Parsed once, outside the list, so that parsing is not measured.
                    val parsed = remember { parseMarkdown(body) }
                    val state = rememberLazyListState(index)
                    LazyColumn(Modifier.fillMaxSize().systemBarsPadding(), state = state) {
                        item(key = "post") {
                            Markdown(
                                state = parsed,
                                imageTransformer = BenchmarkImageTransformer,
                                components = markdownComponents(
                                    table = {
                                        MarkdownTable(it.content, it.node, it.typography.table, columnWidth = columnWidth)
                                    },
                                ),
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        items(60, key = { it }) {
                            Column(Modifier.fillMaxWidth().height(120.dp).padding(12.dp)) {
                                Text("Comment ${it + 1}", fontWeight = FontWeight.Bold)
                                Text("A short reply that stands in for a comment.", maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}
