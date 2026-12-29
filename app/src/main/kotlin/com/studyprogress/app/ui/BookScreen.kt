package com.studyprogress.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studyprogress.domain.Book
import com.studyprogress.domain.SheetData
import com.studyprogress.domain.Subject
import com.studyprogress.domain.packShelves
import com.studyprogress.domain.progress

private val SPINE_PADDING = 24.dp
private val SPINE_MAX = 380.dp
private val BOOK_GAP = 3.dp

private data class Spine(val book: Book, val width: Dp, val height: Dp, val paper: Color)

@Composable
fun ColumnScope.BookContent(data: SheetData) {
    var finished by rememberSaveable { mutableStateOf(false) }
    val books = data.books.filter { it.finished == finished }
    Tabs(listOf("진행 중", "완료"), if (finished) 1 else 0, note = "${books.size}권") { finished = it == 1 }
    Spacer(Modifier.height(14.dp))
    if (books.isEmpty()) {
        Text(
            if (finished) "완료한 문제집 없음" else "진행 중인 문제집 없음",
            Modifier.align(Alignment.CenterHorizontally).padding(top = 48.dp),
            style = Type.small,
        )
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val shelfWidth = maxWidth - 16.dp
        Column {
            packShelves(spinesOf(books), shelfWidth.value, BOOK_GAP.value) { it.width.value }.forEachIndexed { row, shelf ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = if (row == 0) 86.dp else 48.dp)
                        .bottomLine(Color(0xFFE7E9E9), 4.dp)
                        .padding(start = 8.dp, end = 8.dp, bottom = 5.dp),
                    Arrangement.spacedBy(BOOK_GAP),
                    Alignment.Bottom,
                ) {
                    shelf.forEach { spine ->
                        val fill = if (spine.book.finished) 1f else spine.book.progress(data.tasks)
                        BookSpine(spine, fill)
                    }
                }
            }
        }
    }
}

@Composable
private fun spinesOf(books: List<Book>): List<Spine> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = spineTextStyle()
    val seen = mutableMapOf<Subject, Int>()
    return books.map { book ->
        val nth = seen.merge(book.subject, 1, Int::plus)!!
        // Stable per title, so a book keeps its shape between launches.
        val shape = Math.floorMod(book.title.hashCode(), 1000)
        val title = with(density) { measurer.measure(book.title, style, maxLines = 1).size.width.toDp() }
        val height = (262 + shape % 52).dp.coerceAtLeast(title + SPINE_PADDING * 2 + 1.dp).coerceAtMost(SPINE_MAX)
        Spine(book, (35 + shape / 52 % 14).dp, height, paperOf(book.subject, nth))
    }
}

private fun paperOf(subject: Subject, nth: Int): Color {
    val first = nth % 2 == 1
    return when (subject) {
        Subject.KOREAN -> if (first) Color(0xFFFF609E) else Color(0xFFEE78C0)
        Subject.MATH -> if (first) Color(0xFF6877FF) else Color(0xFF658BFF)
        Subject.ENGLISH -> if (first) Color(0xFF12CBA4) else Color(0xFF25C5CF)
        Subject.SCIENCE -> if (first) Color(0xFFFF894C) else Color(0xFFFFA23E)
    }
}

@Composable
private fun BookSpine(spine: Spine, fill: Float) {
    val light = spine.book.subject.pastel[1]
    val status = if (spine.book.finished) "완료" else "진행 중"
    Box(
        Modifier
            .size(spine.width, spine.height)
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
            .drawWithCache {
                val brush = cssLinearGradient(
                    145f, size, 0f to light.mixWithWhite(.22f), 1f to spine.paper.mixWithWhite(.14f),
                )
                onDrawBehind { drawRect(brush) }
            }
            .clearAndSetSemantics { contentDescription = "${spine.book.title}, $status" },
    ) {
        if (fill > 0f) SpineFill(light, spine.paper, fill, Modifier.size(spine.width, spine.height))
        Text(
            spine.book.title,
            Modifier.align(Alignment.TopCenter).padding(vertical = SPINE_PADDING).rotateClockwise(),
            style = spineTextStyle(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SpineFill(light: Color, paper: Color, fill: Float, modifier: Modifier) {
    Box(
        modifier
            .graphicsLayer {
                alpha = .86f
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val color = cssLinearGradient(165f, size, 1f - fill to light, 1f to paper)
                val edge = size.height * (1 - fill)
                val soft = 14.dp.toPx()
                val mask = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), edge - soft, edge + soft)
                onDrawBehind {
                    drawRect(color)
                    if (fill < 1f) drawRect(mask, blendMode = BlendMode.DstIn)
                }
            },
    )
}

/** Sized in dp: the title must fit the spine whatever the system font scale is. */
@Composable
private fun spineTextStyle() = with(LocalDensity.current) {
    Type.strong.copy(
        fontSize = 15.dp.toSp(),
        lineHeight = 18.dp.toSp(),
        letterSpacing = (-.25).dp.toSp(),
        color = Color(0xFF22313C),
    )
}

/** Unlike `rotate`, also swaps the measured width and height. */
private fun Modifier.rotateClockwise() = layout { measurable, constraints ->
    val text = measurable.measure(Constraints(maxWidth = constraints.maxHeight))
    layout(text.height, text.width) {
        val shift = (text.width - text.height) / 2
        text.placeWithLayer(-shift, shift) { rotationZ = 90f }
    }
}
