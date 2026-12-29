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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyprogress.domain.Progress
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.Subject
import com.studyprogress.domain.WEEKDAY_LABELS
import com.studyprogress.domain.filterSubject
import com.studyprogress.domain.inMonth
import com.studyprogress.domain.inWeekOf
import com.studyprogress.domain.on
import com.studyprogress.domain.overdue
import com.studyprogress.domain.progress
import com.studyprogress.domain.progressBySubject
import com.studyprogress.domain.sortedForList
import com.studyprogress.domain.weekOf
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ColumnScope.DayContent(
    state: UiState,
    date: LocalDate,
    viewport: Dp,
    onToggle: ((StudyTask, Boolean) -> Unit)?,
) {
    val pager = rememberPagerState { SUBJECT_PAGES.size }
    val tasks = state.study.data.tasks.on(date).sortedForList()
    val complete = date == state.today && tasks.progress().isComplete
    if (complete) {
        BannerSlot { DoneBanner("오늘 할 일 완료", state.dayQuote) }
    }
    SubjectTabs(pager)
    Spacer(Modifier.height(14.dp))
    TabPages(pager, viewport) { page ->
        TaskList(
            tasks.filterSubject(SUBJECT_PAGES[page]),
            state.study.data,
            state.today,
            if (complete) 50.dp else 63.dp,
            onToggle,
        )
    }
}

@Composable
fun ColumnScope.WeekContent(
    state: UiState,
    date: LocalDate,
    viewport: Dp,
    onDateChange: (LocalDate) -> Unit,
    onToggle: ((StudyTask, Boolean) -> Unit)?,
) {
    val tasks = state.study.data.tasks.inWeekOf(date)
    PeriodPages("일자별", tasks, state, viewport, onToggle) {
        WeekStrip(weekOf(date), state.today, date, onDateChange)
        Spacer(Modifier.height(16.dp))
        TaskList(tasks.on(date).sortedForList(), state.study.data, state.today, 52.dp, onToggle)
    }
}

@Composable
fun ColumnScope.MonthContent(
    state: UiState,
    date: LocalDate,
    viewport: Dp,
    onDateChange: (LocalDate) -> Unit,
    onToggle: ((StudyTask, Boolean) -> Unit)?,
) {
    val month = YearMonth.from(date)
    val tasks = state.study.data.tasks.inMonth(month)
    PeriodPages("달력", tasks, state, viewport, onToggle) {
        MonthCalendar(month, state.today, date, tasks, onDateChange)
        Spacer(Modifier.height(16.dp))
        TaskList(tasks.on(date).sortedForList(), state.study.data, state.today, 50.dp, onToggle)
    }
}

@Composable
private fun ColumnScope.PeriodPages(
    firstLabel: String,
    tasks: List<StudyTask>,
    state: UiState,
    viewport: Dp,
    onToggle: ((StudyTask, Boolean) -> Unit)?,
    firstPage: @Composable ColumnScope.() -> Unit,
) {
    val labels = listOf(firstLabel, "완료율", "밀린 할 일")
    val pager = rememberPagerState { labels.size }
    PagerTabs(labels, pager)
    Spacer(Modifier.height(14.dp))
    TabPages(pager, viewport) { page ->
        when (page) {
            0 -> firstPage()
            1 -> SubjectClovers(tasks.progressBySubject())
            else -> OverdueList(tasks.overdue(state.today), state.study.data, onToggle)
        }
    }
}

/** The design pulls the banner 8dp up into the gap above it. */
@Composable
private fun BannerSlot(banner: @Composable () -> Unit) {
    Box(Modifier.padding(bottom = 12.dp).pullUp(8.dp)) { banner() }
}

@Composable
private fun WeekStrip(week: List<LocalDate>, today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
        week.forEachIndexed { index, day ->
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
private fun SubjectClovers(progress: Map<Subject, Progress>) {
    Column(Modifier.padding(top = 36.dp, bottom = 20.dp), Arrangement.spacedBy(48.dp)) {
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
