package com.studyprogress.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyprogress.domain.SheetData
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.Subject
import com.studyprogress.domain.rangeLabel

object Icons {
    const val CALENDAR =
        "M5 4h14q2 0 2 2v13q0 2-2 2H5q-2 0-2-2V6q0-2 2-2ZM7 2v4M17 2v4M8 13l3 3 5-6"
    const val BOOKS = "M3 4h5v16H3zM8 4h5v16H8zM14 5l4-1 4 15-4 1z"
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

@Composable
fun SubjectFilter(selected: Subject?, onSelect: (Subject?) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
        (listOf(null) + Subject.entries).forEach { subject ->
            val on = subject == selected
            val color = if (on) subject?.accent ?: Palette.ink else Palette.muted
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .pick(on) { onSelect(subject) }
                    .drawBehind {
                        if (!on) return@drawBehind
                        val y = size.height - 1.dp.toPx()
                        drawLine(
                            color, Offset(7.dp.toPx(), y), Offset(size.width - 7.dp.toPx(), y),
                            strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
                        )
                    },
                Alignment.Center,
            ) {
                Text(
                    subject?.label ?: "전체",
                    style = Type.smallStrong,
                    color = color,
                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun Tabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .pullUp(10.dp)
            .bottomLine(Palette.line, 1.dp),
        Arrangement.spacedBy(24.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val on = index == selected
            Text(
                label,
                Modifier
                    .pick(on) { onSelect(index) }
                    .bottomLine(if (on) Palette.ink else Color.Transparent, 2.dp)
                    .padding(top = 10.dp, bottom = 12.dp),
                style = Type.strong,
                color = if (on) Palette.ink else Palette.muted,
            )
        }
    }
}

@Composable
fun RowScope.Chip(label: String, on: Boolean, weight: Float, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(weight)
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) Palette.ink else Palette.soft)
            .pick(on, onClick = onClick),
        Alignment.Center,
    ) {
        Text(label, style = Type.smallStrong, color = if (on) Color.White else Color(0xFF616976))
    }
}

@Composable
fun TaskList(
    tasks: List<StudyTask>,
    data: SheetData,
    emptyMessage: String,
    rowHeight: Dp,
    onToggle: ((StudyTask, Boolean) -> Unit)?,
) {
    if (tasks.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 28.dp),
            Arrangement.spacedBy(8.dp),
            Alignment.CenterHorizontally,
        ) {
            StrokeIcon(Icons.CALENDAR, 24.dp)
            Text(emptyMessage, style = Type.small)
        }
        return
    }
    Column(Modifier.fillMaxWidth()) {
        Line()
        tasks.forEach { task ->
            TaskRow(task, data.titleOf(task), rowHeight, onToggle)
            Line()
        }
    }
}

@Composable
private fun TaskRow(task: StudyTask, title: String, height: Dp, onToggle: ((StudyTask, Boolean) -> Unit)?) {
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
        CheckClover(task.done)
        Text(
            title,
            Modifier.weight(1f),
            style = Type.strong,
            color = if (task.done) Palette.doneText else Palette.ink,
            textDecoration = if (task.done) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
