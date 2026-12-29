package com.studyprogress.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.WEEKDAY_LABELS
import com.studyprogress.domain.daysOf
import com.studyprogress.domain.leadingBlanks
import com.studyprogress.domain.monthDay
import com.studyprogress.domain.monthTitle
import com.studyprogress.domain.progress
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    tasks: List<StudyTask>,
    onSelect: (LocalDate) -> Unit,
) {
    val byDay = tasks.groupBy { it.date }
    MonthGrid(month) { day, modifier ->
        val dayTasks = byDay[day].orEmpty()
        val progress = dayTasks.progress()
        val overdue = dayTasks.any { it.isOverdue(today) }
        val label = "${day.monthDay()}, ${progress.total}개 중 ${progress.done}개 정시 완료" +
            if (overdue) ", 밀린 할 일 있음" else ""
        val clover = when {
            overdue -> Palette.overdue
            progress.done > 0 -> Palette.green.copy(alpha = progress.intensity ?: 1f)
            day > today && dayTasks.isNotEmpty() -> Palette.planned
            else -> null
        }
        Column(
            modifier.dayCell(day == selected, 54.dp, label) { onSelect(day) }.padding(vertical = 3.dp),
            Arrangement.spacedBy(1.dp),
            Alignment.CenterHorizontally,
        ) {
            DayNumber(day, today, day == selected, 11.sp)
            if (clover != null) FlatClover(clover, 32.dp)
        }
    }
}

/** Picking a day also picks its week or month. */
@Composable
fun DatePickerDialog(date: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onClose: () -> Unit) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(date)) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.setDimAmount(.22f)
        Column(
            Modifier
                .padding(horizontal = 10.dp)
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Arrow(Icons.PREVIOUS, "이전 달") { month = month.minusMonths(1) }
                Text(monthTitle(month), style = Type.strong, fontWeight = FontWeight.Bold)
                Arrow(Icons.NEXT, "다음 달") { month = month.plusMonths(1) }
            }
            Spacer(Modifier.height(16.dp))
            MonthGrid(month) { day, modifier ->
                Box(modifier.dayCell(day == date, 40.dp, day.monthDay()) { onPick(day) }, Alignment.Center) {
                    DayNumber(day, today, day == date, 14.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                PanelButton("오늘", Palette.mint) { onPick(today) }
                PanelButton("닫기", Palette.ink, onClose)
            }
        }
    }
}

@Composable
private fun Arrow(icon: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp, 40.dp).press(onClick = onClick).semantics { contentDescription = label },
        Alignment.Center,
    ) {
        StrokeIcon(icon, 18.dp)
    }
}

@Composable
private fun PanelButton(label: String, color: Color, onClick: () -> Unit) {
    Box(Modifier.height(36.dp).press(onClick = onClick).padding(horizontal = 6.dp), Alignment.Center) {
        Text(label, style = Type.strong, fontSize = 14.sp, color = color)
    }
}

@Composable
private fun MonthGrid(month: YearMonth, cell: @Composable (LocalDate, Modifier) -> Unit) {
    val cells = List(leadingBlanks(month)) { null } + daysOf(month)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.spacedBy(2.dp)) {
            WEEKDAY_LABELS.forEach {
                Text(it, Modifier.weight(1f), style = Type.small, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
                repeat(7) { index ->
                    val day = week.getOrNull(index)
                    if (day == null) Spacer(Modifier.weight(1f)) else cell(day, Modifier.weight(1f))
                }
            }
        }
    }
}

private fun Modifier.dayCell(selected: Boolean, height: Dp, label: String, onClick: () -> Unit): Modifier {
    val shape = RoundedCornerShape(12.dp)
    return height(height)
        .clip(shape)
        .background(if (selected) Color(0xFFF6F7F8) else Color.Transparent)
        .then(if (selected) Modifier.border(1.dp, Color(0xFF99A1AB), shape) else Modifier)
        .pick(selected, Role.Button, onClick)
        .semantics { contentDescription = label }
}

@Composable
private fun DayNumber(day: LocalDate, today: LocalDate, selected: Boolean, fontSize: TextUnit) {
    Text(
        "${day.dayOfMonth}",
        style = Type.small.copy(fontSize = fontSize, lineHeight = 15.sp),
        color = when {
            selected -> Palette.ink
            day == today -> Palette.mint
            else -> Color(0xFF637079)
        },
        fontWeight = if (selected || day == today) FontWeight.ExtraBold else FontWeight.Medium,
    )
}
