package com.mikepenz.markdown.compose.elements

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.LocalMarkdownDimens
import com.mikepenz.markdown.compose.LocalMarkdownPadding
import com.mikepenz.markdown.compose.LocalMarkdownTypography
import com.mikepenz.markdown.compose.components.MarkdownComponent
import com.mikepenz.markdown.compose.elements.material.MarkdownBasicText
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.BoldHighlight
import dev.snipme.highlights.model.ColorHighlight
import dev.snipme.highlights.model.PhraseLocation
import dev.snipme.highlights.model.SyntaxLanguage
import dev.snipme.highlights.model.SyntaxTheme
import dev.snipme.highlights.model.SyntaxThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import org.intellij.markdown.ast.ASTNode

/** Default definition for the [MarkdownHighlightedCodeFence]. Uses default theme, attempts to apply language from markdown. */
val highlightedCodeFence: MarkdownComponent = {
    MarkdownHighlightedCodeFence(content = it.content, node = it.node, style = it.typography.code)
}

/** Default definition for the [MarkdownHighlightedCodeBlock]. Uses default theme, attempts to apply language from markdown. */
val highlightedCodeBlock: MarkdownComponent = {
    MarkdownHighlightedCodeBlock(content = it.content, node = it.node, style = it.typography.code)
}

@Composable
fun MarkdownHighlightedCodeFence(
    content: String,
    node: ASTNode,
    style: TextStyle = LocalMarkdownTypography.current.code,
    highlightsBuilder: Highlights.Builder = rememberHighlightsBuilder(),
    showHeader: Boolean = false,
    immediate: Boolean = LocalInspectionMode.current,
) {
    MarkdownCodeFence(content, node, style) { code, language, style ->
        MarkdownHighlightedCode(
            code = code,
            language = language,
            style = style,
            highlightsBuilder = highlightsBuilder,
            showHeader = showHeader,
            immediate = immediate,
        )
    }
}

@Composable
fun MarkdownHighlightedCodeBlock(
    content: String,
    node: ASTNode,
    style: TextStyle = LocalMarkdownTypography.current.code,
    highlightsBuilder: Highlights.Builder = rememberHighlightsBuilder(),
    showHeader: Boolean = false,
    immediate: Boolean = LocalInspectionMode.current,
) {
    MarkdownCodeBlock(content, node, style) { code, language, style ->
        MarkdownHighlightedCode(
            code = code,
            language = language,
            style = style,
            highlightsBuilder = highlightsBuilder,
            showHeader = showHeader,
            immediate = immediate,
        )
    }
}

@Composable
fun MarkdownHighlightedCode(
    code: String,
    language: String?,
    style: TextStyle = LocalMarkdownTypography.current.code,
    highlightsBuilder: Highlights.Builder = rememberHighlightsBuilder(),
    showHeader: Boolean = false,
    immediate: Boolean = false,
) {
    val backgroundCodeColor = LocalMarkdownColors.current.codeBackground
    val codeBackgroundCornerSize = LocalMarkdownDimens.current.codeBackgroundCornerSize
    val codeBlockPadding = LocalMarkdownPadding.current.codeBlock
    val codeHighlights: AnnotatedString by produceHighlightsState(
        code = code,
        language = language,
        highlightsBuilder = highlightsBuilder,
        immediate = immediate,
    )

    MarkdownCodeBackground(
        color = backgroundCodeColor,
        shape = RoundedCornerShape(codeBackgroundCornerSize),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        showHeader = showHeader,
        language = language,
        code = code
    ) {
        MarkdownBasicText(
            text = codeHighlights,
            style = style,
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(codeBlockPadding),
        )
    }
}

@Composable
private fun rememberHighlightsBuilder(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
): Highlights.Builder {
    return remember(isDarkTheme) {
        Highlights.Builder().theme(SyntaxThemes.default(darkMode = isDarkTheme))
    }
}

@Composable
private fun produceHighlightsState(
    code: String,
    language: String?,
    highlightsBuilder: Highlights.Builder,
    immediate: Boolean,
): State<AnnotatedString> {
    val syntaxLanguage = remember(language) { language?.let { SyntaxLanguage.getByName(it) } }
    // Everything the highlighting depends on. The theme is part of it, so that switching it highlights again.
    val key = HighlightKey(
        code = code,
        language = syntaxLanguage ?: highlightsBuilder.language,
        theme = highlightsBuilder.theme,
        emphasis = highlightsBuilder.emphasisLocations,
    )

    if (immediate) {
        val highlighted = remember(key) {
            HighlightCache[key] ?: buildHighlightedAnnotatedString(key).also { HighlightCache[key] = it }
        }
        return rememberUpdatedState(highlighted)
    }

    // A block which was highlighted before, e.g. scrolled back into a lazy list, starts out highlighted. That avoids
    // running the highlighter again, and laying the text out twice.
    val initialValue = remember { HighlightCache[key] ?: AnnotatedString(text = code) }
    return produceState(
        initialValue = initialValue,
        key1 = key,
    ) {
        val cached = HighlightCache[key]
        if (cached != null) {
            value = cached
            return@produceState
        }
        val job = launch(Dispatchers.Default) {
            value = buildHighlightedAnnotatedString(key).also { HighlightCache[key] = it }
        }
        awaitDispose {
            job.cancel()
        }
    }
}

private data class HighlightKey(
    val code: String,
    val language: SyntaxLanguage,
    val theme: SyntaxTheme,
    val emphasis: List<PhraseLocation>,
)

/**
 * The most recently used highlighting results, bounded by the length of the code they were built from.
 * Highlighting is far more expensive than anything else done for a code block, and its result only depends on the key.
 */
private object HighlightCache {
    private const val MAX_CHARS = 64 * 1024

    private val entries = LinkedHashMap<HighlightKey, AnnotatedString>()
    private var chars = 0

    // Read during composition and written from a background thread. Never waits: a contended access is a cache miss.
    private val lock = Mutex()

    operator fun get(key: HighlightKey): AnnotatedString? {
        if (!lock.tryLock()) return null
        try {
            val value = entries.remove(key) ?: return null
            entries[key] = value
            return value
        } finally {
            lock.unlock()
        }
    }

    operator fun set(key: HighlightKey, value: AnnotatedString) {
        if (key.code.length > MAX_CHARS || !lock.tryLock()) return
        try {
            if (entries.put(key, value) == null) chars += key.code.length
            val eldest = entries.keys.iterator()
            while (chars > MAX_CHARS) {
                chars -= eldest.next().code.length
                eldest.remove()
            }
        } finally {
            lock.unlock()
        }
    }
}

private fun buildHighlightedAnnotatedString(key: HighlightKey): AnnotatedString {
    // A builder of its own: the one passed in can be shared between code blocks, which highlight in parallel.
    val codeHighlights = Highlights.Builder(
        code = key.code,
        language = key.language,
        theme = key.theme,
        emphasisLocations = key.emphasis,
    ).build().getHighlights()
    // Highlights use a handful of colors, so share the styles instead of allocating one per highlighted token.
    val colorStyles = mutableMapOf<Int, SpanStyle>()
    var boldStyle: SpanStyle? = null
    return buildAnnotatedString {
        append(key.code)
        codeHighlights.forEach {
            val style = when (it) {
                is ColorHighlight -> colorStyles.getOrPut(it.rgb) { SpanStyle(color = Color(it.rgb).copy(alpha = 1f)) }
                is BoldHighlight -> boldStyle ?: SpanStyle(fontWeight = FontWeight.Bold).also { style -> boldStyle = style }
            }
            addStyle(
                style = style,
                start = it.location.start,
                end = it.location.end,
            )
        }
    }
}
