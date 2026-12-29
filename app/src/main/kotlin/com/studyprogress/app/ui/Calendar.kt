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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.studyprogress.domain.monthDay
import com.studyprogress.domain.monthTitle
import com.studyprogress.domain.openingDay
import com.studyprogress.domain.progress
import com.studyprogress.domain.weekTitle
import com.studyprogress.domain.weeksOf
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

/** Picks what the screen shows: a day, a whole week or a month. */
@Composable
fun DatePickerDialog(
    screen: Screen,
    date: LocalDate,
    today: LocalDate,
    tasks: List<StudyTask>,
    onPick: (LocalDate) -> Unit,
    onClose: () -> Unit,
) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(date)) }
    val byYear = screen == Screen.MONTH
    val step = if (byYear) 12L else 1L
    val unit = if (byYear) "해" else "달"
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
                Arrow(Icons.PREVIOUS, "이전 $unit") { month = month.minusMonths(step) }
                Text(
                    if (byYear) "${month.year}년" else monthTitle(month),
                    style = Type.strong,
                    fontWeight = FontWeight.Bold,
                )
                Arrow(Icons.NEXT, "다음 $unit") { month = month.plusMonths(step) }
            }
            Spacer(Modifier.height(16.dp))
            when (screen) {
                Screen.WEEK -> WeekPicker(month, date, today) { onPick(openingDay(it, today)) }
                Screen.MONTH -> MonthPicker(month.year, date, today, tasks) { onPick(openingDay(daysOf(it), today)) }
                else -> MonthGrid(month) { day, modifier ->
                    Box(modifier.dayCell(day == date, 40.dp, day.monthDay()) { onPick(day) }, Alignment.Center) {
                        DayNumber(day, today, day == date, 14.sp)
                    }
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
private fun WeekPicker(month: YearMonth, date: LocalDate, today: LocalDate, onPick: (List<LocalDate>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        WeekdayLabels()
        weeksOf(month).forEach { week ->
            Row(
                Modifier.fillMaxWidth().dayCell(date in week, 40.dp, weekTitle(week.first())) { onPick(week) },
                Arrangement.spacedBy(2.dp),
                Alignment.CenterVertically,
            ) {
                week.forEach { day ->
                    val inMonth = YearMonth.from(day) == month
                    Box(Modifier.weight(1f).alpha(if (inMonth) 1f else .4f), Alignment.Center) {
                        DayNumber(day, today, date in week && day != today, 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthPicker(
    year: Int,
    date: LocalDate,
    today: LocalDate,
    tasks: List<StudyTask>,
    onPick: (YearMonth) -> Unit,
) {
    val busy = remember(tasks) { tasks.mapTo(mutableSetOf()) { YearMonth.from(it.date) } }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..12).chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                row.forEach { number ->
                    val month = YearMonth.of(year, number)
                    val selected = month == YearMonth.from(date)
                    val label = monthTitle(month) + if (month in busy) ", 할 일 있음" else ""
                    Column(
                        Modifier.weight(1f).dayCell(selected, 64.dp, label) { onPick(month) }.padding(top = 10.dp),
                        Arrangement.spacedBy(4.dp),
                        Alignment.CenterHorizontally,
                    ) {
                        CalendarText("${number}월", month == YearMonth.from(today), selected, 14.sp)
                        if (month in busy) FlatClover(Palette.planned, 24.dp)
                    }
                }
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
private fun WeekdayLabels() {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.spacedBy(2.dp)) {
        WEEKDAY_LABELS.forEach {
            Text(it, Modifier.weight(1f), style = Type.small, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, cell: @Composable (LocalDate, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        WeekdayLabels()
        weeksOf(month).forEach { week ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
                week.forEach { day ->
                    if (YearMonth.from(day) == month) cell(day, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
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
private fun DayNumber(day: LocalDate, today: LocalDate, selected: Boolean, fontSize: TextUnit) =
    CalendarText("${day.dayOfMonth}", day == today, selected, fontSize)

@Composable
private fun CalendarText(text: String, current: Boolean, selected: Boolean, fontSize: TextUnit) {
    Text(
        text,
        style = Type.small.copy(fontSize = fontSize, lineHeight = 15.sp),
        color = when {
            selected -> Palette.ink
            current -> Palette.mint
            else -> Color(0xFF637079)
        },
        fontWeight = if (selected || current) FontWeight.ExtraBold else FontWeight.Medium,
    )
}
