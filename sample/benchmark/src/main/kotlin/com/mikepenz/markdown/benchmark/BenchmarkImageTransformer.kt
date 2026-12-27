package com.mikepenz.markdown.benchmark

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.core.net.toUri
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer

/**
 * Draws `bench://<width>x<height>/<color>` as a flat rectangle of that pixel size.
 *
 * Images are there at once and need no network, so a run measures layout and not loading.
 */
object BenchmarkImageTransformer : ImageTransformer {
    private val colors = listOf(
        Color(0xFFEF5350), Color(0xFFAB47BC), Color(0xFF5C6BC0), Color(0xFF29B6F6),
        Color(0xFF26A69A), Color(0xFF9CCC65), Color(0xFFFFCA28), Color(0xFF8D6E63),
    )

    @Composable
    override fun transform(link: String): ImageData = remember(link) {
        val uri = link.toUri()
        val (width, height) = uri.host!!.split("x").map { it.toFloat() }
        ImageData(RectPainter(Size(width, height), colors[uri.lastPathSegment!!.toInt() % colors.size]))
    }

    private data class RectPainter(override val intrinsicSize: Size, private val color: Color) : Painter() {
        override fun DrawScope.onDraw() = drawRect(color)
    }
}
