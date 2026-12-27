package com.mikepenz.markdown.annotator

import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import com.mikepenz.markdown.model.MarkdownAnnotator
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.parseMarkdown
import org.intellij.markdown.MarkdownElementTypes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NestedLinkTextTest {
    private val url = "https://mikepenz.dev"

    @Test
    fun preservesEachBracketPair() {
        val content = "[$url]($url)\n\n[[$url]]($url)\n\n[[[$url]]]($url)"
        assertLinks(content, listOf(url to url, "[$url]" to url, "[[$url]]" to url))
    }

    @Test
    fun formattedShortcutUsesOuterDestinationAndStandaloneShortcutResolves() {
        val outer = "https://example.com"
        val content = "[**[site]**]($outer)\n\n[site]\n\n[site]: $url"
        assertLinks(content, listOf("[site]" to outer, "site" to url))
    }

    @Test
    fun collapsedReferenceKeepsAllBrackets() {
        assertLinks("[see [site][]]($url)\n\n[site]: $url", listOf("see [site][]" to url))
    }

    @Test
    fun customAnnotatorRecursingInsideLinkKeepsBrackets() {
        lateinit var settings: DefaultAnnotatorSettings
        val annotator = markdownAnnotator { content, child ->
            val handled = child.type == MarkdownElementTypes.STRONG
            if (handled) buildMarkdownAnnotatedString(content, child, settings)
            handled
        }
        assertLinks("[**[site]**]($url)\n\n[site]: $url", listOf("[site]" to url), annotator) { settings = it }
    }

    private fun assertLinks(
        content: String,
        expected: List<Pair<String, String>>,
        annotator: MarkdownAnnotator = markdownAnnotator(),
        onSettings: (DefaultAnnotatorSettings) -> Unit = {},
    ) {
        val state = assertIs<State.Success>(parseMarkdown(content, lookupLinks = true))
        val settings = DefaultAnnotatorSettings(
            linkTextSpanStyle = TextLinkStyles(),
            codeSpanStyle = SpanStyle(),
            highlightSpanStyle = SpanStyle(),
            annotator = annotator,
            referenceLinkHandler = state.referenceLinkHandler,
        )
        onSettings(settings)
        val paragraphs = state.node.children.filter { it.type == MarkdownElementTypes.PARAGRAPH }
        assertEquals(expected.size, paragraphs.size)
        paragraphs.zip(expected).forEach { (paragraph, link) ->
            val (label, destination) = link
            val rendered = content.buildMarkdownAnnotatedString(paragraph, TextStyle.Default, settings)
            assertEquals(label, rendered.text)
            val range = rendered.getLinkAnnotations(0, rendered.length).single()
            assertEquals(destination, assertIs<LinkAnnotation.Url>(range.item).url)
            assertEquals(0, range.start)
            assertEquals(label.length, range.end)
        }
    }
}
