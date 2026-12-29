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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyprogress.domain.Book
import com.studyprogress.domain.SheetData
import com.studyprogress.domain.Subject
import com.studyprogress.domain.packShelves
import com.studyprogress.domain.progress
import com.studyprogress.domain.splitEdition

private val CHAR_HEIGHT = 18.5.dp
private val SPACE_HEIGHT = 17.dp
private val EDITION_HEIGHT = 18.dp
private val SPINE_TOP = 20.dp
private val SPINE_MAX = 380.dp
private val BOOK_GAP = 3.dp

private data class Spine(
    val book: Book,
    val title: String,
    val edition: String?,
    val width: Dp,
    val height: Dp,
    val textScale: Float,
    val paper: Color,
)

@Composable
fun ColumnScope.BookContent(data: SheetData) {
    var finished by rememberSaveable { mutableStateOf(false) }
    val books = data.books.filter { it.finished == finished }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(Modifier.width(148.dp), Arrangement.spacedBy(5.dp)) {
            Chip("진행 중", !finished, 1.3f) { finished = false }
            Chip("완료", finished, 1f) { finished = true }
        }
        Text("${books.size}권", style = Type.small)
    }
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
            packShelves(spinesOf(books), shelfWidth.value, BOOK_GAP.value) { it.width.value }.forEach { shelf ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp)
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

private fun spinesOf(books: List<Book>): List<Spine> {
    val seen = mutableMapOf<Subject, Int>()
    return books.map { book ->
        val nth = seen.merge(book.subject, 1, Int::plus)!!
        val (title, edition) = splitEdition(book.title)
        // Stable per title, so a book keeps its shape between launches.
        val shape = Math.floorMod(book.title.hashCode(), 1000)
        val spaces = title.count { it == ' ' }
        val text = CHAR_HEIGHT * (title.length - spaces) + SPACE_HEIGHT * spaces +
            (if (edition == null) 0.dp else EDITION_HEIGHT)
        val height = (228 + shape % 52).dp.coerceAtLeast(SPINE_TOP * 2 + text).coerceAtMost(SPINE_MAX)
        Spine(
            book = book,
            title = title,
            edition = edition,
            width = (35 + shape / 52 % 14).dp,
            height = height,
            textScale = ((height - SPINE_TOP * 2) / text).coerceAtMost(1f),
            paper = paperOf(book.subject, nth),
        )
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
        Column(
            Modifier.fillMaxWidth().padding(top = SPINE_TOP),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            spine.title.forEach { char ->
                if (char == ' ') Spacer(Modifier.height(SPACE_HEIGHT * spine.textScale))
                else SpineText("$char", CHAR_HEIGHT * spine.textScale, 16.dp * spine.textScale)
            }
            spine.edition?.let { SpineText(it, EDITION_HEIGHT * spine.textScale, 13.dp * spine.textScale) }
        }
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

/** Sized in dp: the letters must fit the spine whatever the system font scale is. */
@Composable
private fun SpineText(text: String, height: Dp, fontSize: Dp) {
    val size = with(LocalDensity.current) { fontSize.toSp() }
    Box(Modifier.height(height), Alignment.Center) {
        Text(
            text,
            style = Type.strong.copy(fontSize = size, letterSpacing = if (text.length > 1) (-.6).sp else 0.sp),
            color = Color(0xFF22313C),
            softWrap = false,
        )
    }
}
