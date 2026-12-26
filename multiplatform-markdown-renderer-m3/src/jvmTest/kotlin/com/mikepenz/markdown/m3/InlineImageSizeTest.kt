package com.mikepenz.markdown.m3

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.MarkdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.parseMarkdown
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import org.intellij.markdown.MarkdownElementTypes
import kotlin.test.Test

/** Serves a link ending in `<width>x<height>` as an image of that size, tagged with its link. */
private object SizedImages : ImageTransformer {
    @Composable
    override fun transform(link: String): ImageData {
        val (width, height) = link.substringAfterLast('/').split("x").map { it.toFloat() }
        val painter = object : Painter() {
            override val intrinsicSize = Size(width, height)
            override fun DrawScope.onDraw() = Unit
        }
        return ImageData(painter, modifier = Modifier.fillMaxSize().testTag(link))
    }
}

/** The size an image gets is the size of its placeholder in the text, which depends on the space the text is offered. */
@OptIn(ExperimentalTestApi::class)
class InlineImageSizeTest {
    private fun assertImageSize(
        markdown: String,
        link: String,
        width: Int,
        height: Int,
        annotator: MarkdownAnnotator = markdownAnnotator(),
    ) = runComposeUiTest {
        setContent {
            // 400 dp wide, and as high as it needs to be, like an item of a scrolling list.
            Column(Modifier.width(400.dp).verticalScroll(rememberScrollState())) {
                Markdown(state = parseMarkdown(markdown), imageTransformer = SizedImages, annotator = annotator)
            }
        }
        waitForIdle()
        onNodeWithTag(link, useUnmergedTree = true)
            .assertWidthIsEqualTo(width.dp)
            .assertHeightIsEqualTo(height.dp)
    }

    private fun table(link: String) = "| a | b |\n|---|---|\n| ![i]($link) | text |\n"

    @Test
    fun small_image_in_a_cell_keeps_its_size() = assertImageSize(table("x/24x24"), "x/24x24", 24, 24)

    @Test
    fun wide_image_in_a_cell_fits_the_column() = assertImageSize(table("x/1000x500"), "x/1000x500", 168, 84)

    @Test
    fun tall_image_in_a_cell_keeps_its_size() = assertImageSize(table("x/100x800"), "x/100x800", 100, 800)

    @Test
    fun image_in_a_header_cell_fits_the_column() =
        assertImageSize("| ![i](x/1000x500) | b |\n|---|---|\n| c | d |\n", "x/1000x500", 168, 84)

    /** An annotator can put an image into a cell that has no image node, so the node tree can't be asked. */
    @Test
    fun image_added_by_an_annotator_is_shown_in_a_cell() = assertImageSize(
        markdown = "| a | b |\n|---|---|\n| <https://x/24x24> | text |\n",
        link = "x/24x24",
        width = 24,
        height = 24,
        annotator = markdownAnnotator(annotate = { _, child ->
            (child.type == MarkdownElementTypes.AUTOLINK).also {
                if (it) appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_x/24x24", "x/24x24")
            }
        }),
    )
}
