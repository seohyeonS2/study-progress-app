package com.studyprogress.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.studyprogress.domain.SheetData
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.Subject
import com.studyprogress.domain.monthDay
import com.studyprogress.domain.rangeLabel
import java.time.LocalDate

object Icons {
    const val BOOKS = "M3 4h5v16H3zM8 4h5v16H8zM14 5l4-1 4 15-4 1z"
    const val PREVIOUS = "M15 5l-7 7 7 7"
    const val NEXT = "M9 5l7 7-7 7"
    const val DOWN = "M6 9l6 6 6-6"
    const val SETTINGS = "M4 8h7M17 8h3M4 16h3M13 16h7M17 8a3 3 0 1 1-6 0a3 3 0 1 1 6 0M13 16a3 3 0 1 1-6 0a3 3 0 1 1 6 0"
}

@Composable
fun StrokeIcon(path: String, size: Dp, color: Color = Palette.muted, modifier: Modifier = Modifier) {
    val parsed = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, Offset.Zero) {
            drawPath(parsed, color, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** [position] places the underline; a fraction puts it between two tabs. */
@Composable
fun Tabs(
    labels: List<String>,
    selected: Int,
    note: String? = null,
    position: () -> Float = { selected.toFloat() },
    onSelect: (Int) -> Unit,
) {
    val spans = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    Row(
        Modifier
            .fillMaxWidth()
            .pullUp(10.dp)
            .bottomLine(Palette.line, 1.dp)
            .drawBehind {
                val from = spans[position().toInt()] ?: return@drawBehind
                val to = spans[position().toInt() + 1] ?: from
                val part = position() % 1
                val y = size.height - 1.dp.toPx()
                drawLine(
                    Palette.ink,
                    Offset(lerp(from.first, to.first, part), y),
                    Offset(lerp(from.second, to.second, part), y),
                    2.dp.toPx(),
                )
            },
        Arrangement.spacedBy(24.dp),
        Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { index, label ->
            val on = index == selected
            Text(
                label,
                Modifier
                    .onPlaced {
                        val left = it.positionInParent().x
                        spans[index] = left to left + it.size.width
                    }
                    .pick(on) { onSelect(index) }
                    .padding(top = 10.dp, bottom = 12.dp),
                style = Type.strong,
                color = if (on) Palette.ink else Palette.muted,
            )
        }
        if (note != null) {
            Spacer(Modifier.weight(1f))
            Text(note, style = Type.small)
        }
    }
}

@Composable
fun TaskList(
    tasks: List<StudyTask>,
    data: SheetData,
    today: LocalDate,
    rowHeight: Dp,
    onToggle: ((StudyTask, Boolean) -> Unit)?,
) {
    if (tasks.isEmpty()) {
        EmptyClover()
        return
    }
    Column(Modifier.fillMaxWidth()) {
        Line()
        tasks.forEach { task ->
            TaskRow(task, data.titleOf(task), task.isOverdue(today), rowHeight, onToggle = onToggle)
            Line()
        }
    }
}

@Composable
fun OverdueList(tasks: List<StudyTask>, data: SheetData, onToggle: ((StudyTask, Boolean) -> Unit)?) {
    if (tasks.isEmpty()) {
        EmptyClover()
        return
    }
    Column(Modifier.fillMaxWidth().pullUp(10.dp)) {
        tasks.forEach { task ->
            val caption = "${task.date.monthDay()}  ${task.subject.label}"
            TaskRow(task, data.titleOf(task), overdue = true, 66.dp, caption, onToggle)
            Line()
        }
    }
}

@Composable
private fun EmptyClover() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp)
            .semantics { contentDescription = "할 일 없음" },
        Alignment.Center,
    ) {
        FlatClover(Palette.green.copy(alpha = .19f), 44.dp, Modifier.rotate(-14f))
    }
}

@Composable
private fun TaskRow(
    task: StudyTask,
    title: String,
    overdue: Boolean,
    height: Dp,
    caption: String? = null,
    onToggle: ((StudyTask, Boolean) -> Unit)?,
) {
    val toggle = if (onToggle == null) {
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = if (task.done) "완료" else "미완료"
        }
    } else {
        Modifier.check(task.done) { onToggle(task, it) }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = height).then(toggle),
        Arrangement.spacedBy(11.dp),
        Alignment.CenterVertically,
    ) {
        if (overdue) FlatClover(Palette.overdue, 21.dp) else CheckClover(task.done)
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            if (caption != null) Text(caption, style = Type.small, fontSize = 12.sp)
            Text(
                title,
                style = Type.strong.copy(fontSize = 17.sp, lineHeight = 23.sp),
                color = if (task.done) Palette.doneText else Palette.ink,
                textDecoration = if (task.done) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val range = task.rangeLabel()
        Text(
            range,
            Modifier
                .alpha(if (task.done) .63f else 1f)
                .semantics { contentDescription = "${task.subject.label} $range" },
            style = Type.small,
        )
    }
}

@Composable
fun DoneBanner(label: String, quote: String?) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.pale),
    ) {
        Box(Modifier.matchParentSize()) {
            PastelClover(
                Subject.ENGLISH,
                120.dp,
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 31.dp, y = (-16).dp)
                    .wrapContentSize(Alignment.TopEnd, unbounded = true),
            )
        }
        Column(Modifier.padding(start = 16.dp, top = 15.dp, end = 16.dp, bottom = 17.dp)) {
            Text(
                label,
                style = Type.body.copy(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold),
                color = Palette.mint,
            )
            if (quote != null) {
                Text(
                    quote,
                    Modifier.padding(top = 5.dp),
                    style = Type.body.copy(
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                        letterSpacing = (-.45).sp,
                        fontWeight = FontWeight.Bold,
                        lineBreak = LineBreak.Heading,
                    ),
                )
            }
        }
    }
}

@Composable
fun Line() = Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))

fun Modifier.bottomLine(color: Color, width: Dp) = drawBehind {
    val y = size.height - width.toPx() / 2
    drawLine(color, Offset(0f, y), Offset(size.width, y), width.toPx())
}

/** Negative top margin: draws higher and gives the freed space to what follows. */
fun Modifier.pullUp(amount: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = amount.roundToPx()
    layout(placeable.width, placeable.height - shift) { placeable.place(0, -shift) }
}
