package com.studyprogress.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studyprogress.domain.Progress
import com.studyprogress.domain.Subject

private const val VIEWPORT = 24f
private const val FADE = .34f
private val leafStart = Offset(1f, 1f)
private val leafEnd = Offset(11.5f, 11.5f)
private val leafPath = PathParser().parsePathString(
    "M11.5 11.5C9.5 11.5 1 11.8 1 7.2C1 5.3 2.1 4.2 4.1 4.1C4.2 2.1 5.3 1 7.2 1C11.8 1 11.5 9.5 11.5 11.5Z",
).toPath()

private inline fun DrawScope.forEachLeaf(crossinline draw: DrawScope.(Int) -> Unit) {
    scale(size.width / VIEWPORT, Offset.Zero) {
        repeat(4) { leaf ->
            rotate(90f * leaf, Offset(VIEWPORT / 2, VIEWPORT / 2)) { draw(leaf) }
        }
    }
}

@Composable
fun FlatClover(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { forEachLeaf { drawPath(leafPath, color) } }
}

@Composable
fun CheckClover(done: Boolean, modifier: Modifier = Modifier) {
    if (done) {
        FlatClover(Palette.green.copy(alpha = .8f), 21.dp, modifier)
        return
    }
    Canvas(modifier.size(21.dp)) {
        forEachLeaf {
            drawPath(leafPath, Color(0xFFF6FAF9))
            drawPath(leafPath, Color(0xFFA1B5B1), style = Stroke(1.15f, join = StrokeJoin.Round))
        }
    }
}

/** Big soft clover. A partly filled leaf fades out from the centre of the flower to its tip. */
@Composable
fun PastelClover(
    subject: Subject,
    size: Dp,
    modifier: Modifier = Modifier,
    progress: Progress = Progress(1, 1),
    rotation: Float = -14f,
) {
    val tint = subject.accent.mixWithWhite(.13f)
    val (outer, middle, inner) = subject.pastel
    val gradient = Brush.linearGradient(0f to outer, .46f to middle, 1f to inner, start = leafStart, end = leafEnd)
    Canvas(
        modifier
            .size(size)
            .graphicsLayer {
                rotationZ = rotation
                alpha = .43f
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .blur(.6.dp, BlurredEdgeTreatment.Unbounded),
    ) {
        forEachLeaf { leaf ->
            val fill = progress.leafFill(leaf)
            if (fill == 0f) {
                drawPath(leafPath, tint)
            } else {
                drawPath(leafPath, gradient)
                if (fill < 1f) {
                    val fade = Brush.linearGradient(
                        (fill - FADE).coerceAtLeast(0f) to tint.copy(alpha = 0f),
                        (fill + FADE).coerceAtMost(1f) to tint,
                        start = leafEnd,
                        end = leafStart,
                    )
                    drawPath(leafPath, fade)
                }
            }
        }
    }
}
