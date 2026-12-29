package com.studyprogress.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyprogress.domain.Progress
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.Subject
import com.studyprogress.domain.WEEKDAY_LABELS
import com.studyprogress.domain.daysOf
import com.studyprogress.domain.filterSubject
import com.studyprogress.domain.inMonth
import com.studyprogress.domain.inWeekOf
import com.studyprogress.domain.leadingBlanks
import com.studyprogress.domain.on
import com.studyprogress.domain.progress
import com.studyprogress.domain.progressBySubject
import com.studyprogress.domain.sortedForList
import com.studyprogress.domain.weekOf
import java.time.LocalDate
import java.time.YearMonth

private const val EMPTY_DAY = "이날은 예정된 할 일 없음"

@Composable
fun ColumnScope.DayContent(state: UiState, viewport: Dp, onToggle: ((StudyTask, Boolean) -> Unit)?) {
    val pager = rememberPagerState { SUBJECT_PAGES.size }
    val tasks = state.study.data.tasks.on(state.today).sortedForList()
    val complete = tasks.progress().isComplete
    if (complete) {
        BannerSlot { DoneBanner("오늘 할 일 완료", state.dayQuote) }
    }
    SubjectTabs(pager)
    Spacer(Modifier.height(14.dp))
    SubjectPages(pager, viewport) { subject ->
        TaskList(
            tasks.filterSubject(subject),
            state.study.data,
            "등록된 할 일 없음",
            if (complete) 50.dp else 56.dp,
            onToggle,
        )
    }
}

@Composable
fun ColumnScope.WeekContent(state: UiState, onToggle: ((StudyTask, Boolean) -> Unit)?) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable(state.today) { mutableStateOf(state.today) }
    val tasks = state.study.data.tasks.inWeekOf(state.today)
    Tabs(listOf("일자별", "완료율"), tab) { tab = it }
    Spacer(Modifier.height(14.dp))
    if (tab == 1) {
        SubjectClovers(tasks.progressBySubject())
        return
    }
    if (tasks.progress().isComplete) {
        BannerSlot { DoneBanner("이번 주 할 일 완료", state.weekQuote) }
    }
    WeekStrip(state.today, selected) { selected = it }
    Spacer(Modifier.height(18.dp))
    TaskList(tasks.on(selected).sortedForList(), state.study.data, EMPTY_DAY, 56.dp, onToggle)
}

/** The design pulls the banner 8dp up into the gap above it. */
@Composable
private fun BannerSlot(banner: @Composable () -> Unit) {
    Box(Modifier.padding(bottom = 12.dp).pullUp(8.dp)) { banner() }
}

@Composable
private fun WeekStrip(today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
        weekOf(today).forEachIndexed { index, day ->
            val on = day == selected
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) Palette.pale else Color.Transparent)
                    .pick(on) { onSelect(day) }
                    .padding(vertical = 10.dp),
                Arrangement.spacedBy(8.dp),
                Alignment.CenterHorizontally,
            ) {
                Text(WEEKDAY_LABELS[index], style = Type.small)
                Text(
                    "${day.dayOfMonth}",
                    style = Type.strong,
                    color = if (day == today) Palette.mint else Palette.ink,
                    fontWeight = if (day == today) FontWeight.ExtraBold else FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun ColumnScope.MonthContent(state: UiState, onToggle: ((StudyTask, Boolean) -> Unit)?) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable(state.today) { mutableStateOf(state.today) }
    val month = YearMonth.from(state.today)
    val tasks = state.study.data.tasks.inMonth(month)
    Tabs(listOf("달력", "완료율"), tab) { tab = it }
    Spacer(Modifier.height(14.dp))
    if (tab == 1) {
        SubjectClovers(tasks.progressBySubject())
        return
    }
    MonthCalendar(month, state.today, selected, tasks) { selected = it }
    Spacer(Modifier.height(18.dp))
    TaskList(tasks.on(selected).sortedForList(), state.study.data, EMPTY_DAY, 54.dp, onToggle)
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    tasks: List<StudyTask>,
    onSelect: (LocalDate) -> Unit,
) {
    val byDay = tasks.groupBy { it.date }
    val cells = List(leadingBlanks(month)) { null } + daysOf(month)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.spacedBy(3.dp)) {
            WEEKDAY_LABELS.forEach {
                Text(it, Modifier.weight(1f), style = Type.small, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val progress = byDay[day].orEmpty().progress()
                        DayCell(day, progress, day == today, day == selected, Modifier.weight(1f)) { onSelect(day) }
                    }
                }
                if (week.size < 7) Spacer(Modifier.weight((7 - week.size).toFloat()))
            }
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate,
    progress: Progress,
    isToday: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val label = "${day.monthValue}월 ${day.dayOfMonth}일, ${progress.total}개 중 ${progress.done}개 완료"
    Column(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Palette.pale else Color.Transparent)
            .pick(selected, Role.Button, onClick)
            .semantics { contentDescription = label }
            .padding(vertical = 1.dp),
        Arrangement.spacedBy(1.dp),
        Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(23.dp), Alignment.Center) {
            Text(
                "${day.dayOfMonth}",
                style = Type.small,
                color = if (isToday) Palette.mint else Palette.ink,
                fontWeight = when {
                    isToday -> FontWeight.ExtraBold
                    selected -> FontWeight.Bold
                    else -> FontWeight.Medium
                },
            )
        }
        progress.intensity?.let { FlatClover(Palette.green.mixWithWhite(it), 18.dp) }
    }
}

@Composable
private fun SubjectClovers(progress: Map<Subject, Progress>) {
    Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(28.dp)) {
        Subject.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                pair.forEach { subject ->
                    val value = progress.getValue(subject)
                    Column(
                        Modifier.weight(1f).semantics(mergeDescendants = true) {},
                        Arrangement.spacedBy(14.dp),
                        Alignment.CenterHorizontally,
                    ) {
                        PastelClover(subject, 112.dp, progress = value)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(subject.label, style = Type.strong, fontSize = 14.sp)
                            Text(
                                "${value.done} / ${value.total}",
                                style = Type.strong,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = subject.accent,
                            )
                        }
                    }
                }
            }
        }
    }
}
