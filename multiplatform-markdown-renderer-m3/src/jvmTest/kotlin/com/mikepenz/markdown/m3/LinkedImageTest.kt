package com.mikepenz.markdown.m3

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.extendedspans.ExtendedSpans
import com.mikepenz.markdown.compose.extendedspans.RoundedCornerSpanPainter
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.markdownExtendedSpans
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.model.parseMarkdown
import kotlin.test.Test
import kotlin.test.assertEquals

private class FixedPainter(override val intrinsicSize: Size) : Painter() {
    override fun DrawScope.onDraw() = Unit
}

/** Images whose URL contains `large` are tall enough to be shown as blocks, the others stay inside the text. */
private object FixedImages : ImageTransformer {
    @Composable
    override fun transform(link: String) =
        ImageData(remember(link) { FixedPainter(if ("large" in link) Size(100f, 100f) else Size(12f, 12f)) }, contentDescription = link)

    @Composable
    override fun intrinsicSize(painter: Painter): Size = painter.intrinsicSize
}

private const val LARGE = "https://example.com/images/large.png"
private const val SMALL = "https://example.com/images/small.png"
private const val ONE = "https://example.com/one"
private const val TWO = "https://example.com/two"

/** A click on an image inside a link must open the link of that image (#635). */
@OptIn(ExperimentalTestApi::class)
class LinkedImageTest {
    private val isImage = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image)

    private fun render(
        document: String,
        inlineImageAsBlock: Boolean = true,
        withExtendedSpans: Boolean = false,
        check: ComposeUiTest.(opened: MutableList<String>) -> Unit) =
        runComposeUiTest {
            val opened = mutableListOf<String>()
            val parsed = parseMarkdown(document) as State.Success
            setContent {
                CompositionLocalProvider(LocalUriHandler provides object : UriHandler {
                    override fun openUri(uri: String) {
                        opened += uri
                    }
                }) {
                    Markdown(
                        state = parsed,
                        extendedSpans = if (withExtendedSpans) {
                            markdownExtendedSpans { remember { ExtendedSpans(RoundedCornerSpanPainter()) } }
                        } else markdownExtendedSpans(),
                        imageTransformer = FixedImages,
                        annotator = markdownAnnotator(config = markdownAnnotatorConfig(inlineImageAsBlock = inlineImageAsBlock)),
                        modifier = Modifier.width(400.dp),
                    )
                }
            }
            waitForIdle()
            check(opened)
        }

    /** Clicks every image in order. `null` is an image which opens nothing. */
    private fun assertImagesOpen(document: String, vararg links: String?, inlineImageAsBlock: Boolean = true) =
        render(document, inlineImageAsBlock) { opened ->
            val images = onAllNodes(isImage, useUnmergedTree = true)
            images.assertCountEquals(links.size)
            links.forEachIndexed { index, link ->
                opened.clear()
                images[index].performClick()
                waitForIdle()
                assertEquals(listOfNotNull(link), opened, "image $index")
            }
        }

    @Test
    fun blockImage() = assertImagesOpen("[![a]($LARGE)]($ONE)", ONE)

    @Test
    fun blockImageByReference() = assertImagesOpen("[![a][i]][l]\n\n[i]: $LARGE\n[l]: $ONE", ONE)

    @Test
    fun blockImageBetweenTextOfTheLink() = assertImagesOpen("[before ![a]($LARGE) after]($ONE)", ONE)

    @Test
    fun blockImageInATable() = assertImagesOpen("| a |\n|---|\n| [![a]($LARGE)]($ONE) |", ONE)

    @Test
    fun sameBlockImageWithDifferentLinks() =
        assertImagesOpen("[![a]($LARGE)]($ONE) [![a]($LARGE)]($TWO) ![a]($LARGE)", ONE, TWO, null)

    @Test
    fun inlineImageAlone() = assertImagesOpen("[![a]($SMALL)]($ONE)", ONE)

    @Test
    fun largeImageKeptInline() = assertImagesOpen("[![a]($LARGE)]($ONE)", ONE, inlineImageAsBlock = false)

    @Test
    fun sameInlineImageWithDifferentLinks() =
        assertImagesOpen("[![a]($SMALL)]($ONE) [![a]($SMALL)]($TWO) ![a]($SMALL)", ONE, TWO, null)

    @Test
    fun sameInlineImageTouchingEachOther() = assertImagesOpen("![a]($SMALL)[![a]($SMALL)]($ONE)[![a]($SMALL)]($TWO)", null, ONE, TWO)

    @Test
    fun rowOfImagesAfterATextLink() =
        assertImagesOpen("[word]($ONE) [![a]($SMALL)]($TWO) [![a]($SMALL)]($ONE) [![a]($SMALL)]($TWO) [![a]($SMALL)]($ONE)", TWO, ONE, TWO, ONE)

    @Test
    fun imageAfterATextLink() = assertImagesOpen("[word]($ONE)![a]($SMALL) text", null)

    /** The text link is the target of a keyboard or screen reader, the image must not add another one. */
    @Test
    fun inlineImageAddsNoSecondTarget() = render("text [![a]($SMALL)]($ONE) text") {
        onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun textLinksBetweenInlineImages() = render("**bold** ![a]($SMALL) [first]($ONE) ![a]($SMALL) [second]($TWO)") { opened ->
        val links = onAllNodes(hasClickAction(), useUnmergedTree = true)
        links.assertCountEquals(2)
        links[0].performClick()
        links[1].performClick()
        waitForIdle()
        assertEquals(listOf(ONE, TWO), opened)
    }

    /** A click area which is looked up at the wrong offset lands on other text. */
    @Test
    fun linkAreaDoesNotDependOnTheImageUrl() {
        fun linkArea(imageUrl: String): Rect {
            lateinit var area: Rect
            render("![a]($imageUrl) then [word]($ONE) and a long tail of further text") {
                area = onNode(hasClickAction(), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            }
            return area
        }

        assertEquals(linkArea("x"), linkArea(SMALL))
    }

    /** The URL stays in the text, which is what gets copied and read out. */
    @Test
    fun textKeepsTheImageUrl() = render("![a]($SMALL) then [word]($ONE)") {
        onNode(hasText("$SMALL then word")).assertExists()
    }

    /** The area of a link is clipped to a shape, which a touch can miss and still hit, but a mouse can't. */
    @Test
    fun wholeInlineImageIsClickableWithAMouse() = render("[![a]($LARGE)]($ONE)", inlineImageAsBlock = false) { opened ->
        val image = onAllNodes(isImage, useUnmergedTree = true)[0]
        listOf(0.02f, 0.5f, 0.98f).forEach { height ->
            opened.clear()
            image.performMouseInput { click(Offset(centerX, this.height * height)) }
            waitForIdle()
            assertEquals(listOf(ONE), opened, "at $height of the height")
        }
    }

    /**
     * A link has a text style of its own, which must not give the hidden URL its width back.
     * Extended spans rebuild the text, with the links after all other styles.
     */
    @Test
    fun theUrlOfALinkedImageTakesNoSpace() {
        fun wordArea(imageUrl: String, withExtendedSpans: Boolean): Rect {
            lateinit var area: Rect
            render("[![a]($imageUrl)]($ONE) then [word]($TWO)", withExtendedSpans = withExtendedSpans) {
                val links = onAllNodes(hasClickAction(), useUnmergedTree = true).fetchSemanticsNodes()
                area = links.last().boundsInRoot
            }
            return area
        }

        listOf(false, true).forEach { spans ->
            assertEquals(wordArea("x", spans), wordArea(SMALL, spans), "with extended spans: $spans")
        }
    }
}
