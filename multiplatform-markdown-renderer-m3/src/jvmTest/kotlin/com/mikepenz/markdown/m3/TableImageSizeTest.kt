package com.mikepenz.markdown.m3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.ImageWidth
import com.mikepenz.markdown.model.PlaceholderConfig
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
import kotlin.test.Test
import kotlin.test.assertEquals

/** Records the container sizes each image is laid out with. The images need a few frames to load. */
private class RecordingImages : ImageTransformer {
    val containers = mutableMapOf<String, MutableList<Size>>()

    @Composable
    override fun transform(link: String): ImageData {
        var loaded by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            repeat(3) { withFrameNanos { } }
            loaded = true
        }
        return ImageData(remember(loaded) {
            object : Painter() {
                override val intrinsicSize = if (loaded) Size(16f, 16f) else Size.Unspecified
                override fun DrawScope.onDraw() = Unit
            }
        })
    }

    @Composable
    override fun intrinsicSize(painter: Painter): Size = painter.intrinsicSize

    override fun placeholderConfig(
        link: String,
        density: Density,
        containerSize: Size,
        imageWidth: ImageWidth,
        imageSize: Size,
        imageSizeChanged: ((link: String, Size) -> Unit)?,
    ): PlaceholderConfig {
        containers.getOrPut(link) { mutableListOf() }.let { if (it.lastOrNull() != containerSize) it += containerSize }
        return super.placeholderConfig(link, density, containerSize, imageWidth, imageSize, imageSizeChanged)
    }
}

/** A table cell knows its width before it is measured, so that its images are sized once. */
@OptIn(ExperimentalTestApi::class)
class TableImageSizeTest {
    private fun assertCellsKnowTheirWidth(tableSpace: Int) = runComposeUiTest {
        val images = RecordingImages()
        val parsed = parseMarkdown(
            "| a | b | c |\n|---|---|---|\n| ![i](1) | ![i](2) | ![i](3) |\n| ![i](4) | ![i](5) |"
        ) as State.Success
        setContent {
            Box(Modifier.width(tableSpace.dp)) {
                Markdown(state = parsed, imageTransformer = images)
            }
        }
        waitForIdle()

        assertEquals(setOf("1", "2", "3", "4", "5"), images.containers.keys)
        assertEquals(emptyMap(), images.containers.filterValues { it.size != 1 })
    }

    /** 500 does not divide by 3, so the columns differ by a pixel. */
    @Test
    fun columnsSharingTheWidth() = assertCellsKnowTheirWidth(500)

    @Test
    fun scrollableTable() = assertCellsKnowTheirWidth(300)
}
