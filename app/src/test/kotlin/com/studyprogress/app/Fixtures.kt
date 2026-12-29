package com.studyprogress.app

import com.studyprogress.app.data.StudyState
import com.studyprogress.app.ui.UiState
import com.studyprogress.domain.Book
import com.studyprogress.domain.Role
import com.studyprogress.domain.SheetData
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.Subject
import com.studyprogress.domain.daysOf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Same data as docs/design/mockup-v24.html, so screenshots can be compared side by side. */
object Fixtures {
    val today: LocalDate = LocalDate.of(2026, 12, 29)

    private val books = listOf(
        Book("k1", "비문학 독해 1", Subject.KOREAN, 10, false),
        Book("m1", "쎈 수학 중2-1", Subject.MATH, 70, false),
        Book("e1", "워드마스터 중등", Subject.ENGLISH, 40, false),
        Book("s1", "오투 과학 중2-1", Subject.SCIENCE, 200, false),
        Book("k2", "문법 클리어", Subject.KOREAN, 90, false),
        Book("e2", "영어 듣기 모의고사", Subject.ENGLISH, 100, false),
        Book("m2", "자이스토리 고등 수학 기본 완성편 심화 1-2", Subject.MATH, 10, true),
        Book("k3", "국어 독해 기본", Subject.KOREAN, 10, true),
    )

    private val todayTasks = listOf(
        task("0", Subject.KOREAN, "k1", 2, null, "회", true),
        task("1", Subject.KOREAN, "k2", 42, 45, "쪽", false),
        task("2", Subject.MATH, "m1", 30, 45, "번", true),
        task("3", Subject.MATH, "m1", 46, 55, "번", false),
        task("4", Subject.ENGLISH, "e1", 12, null, "일차", true),
        task("5", Subject.ENGLISH, "e2", 1, null, "회", false),
        task("6", Subject.SCIENCE, "s1", 38, 41, "쪽", false),
    )

    private fun task(
        id: String, subject: Subject, book: String, from: Int, to: Int?, unit: String, done: Boolean,
        date: LocalDate = today, doneOn: LocalDate? = null,
    ) = StudyTask(id, date, subject, book, from, to, unit, done, doneOn)

    private val yesterday = today.minusDays(1)
    private val yesterdayTasks = listOf(
        task("y0", Subject.KOREAN, "k2", 38, 41, "쪽", false, yesterday),
        task("y1", Subject.MATH, "m1", 20, 29, "번", false, yesterday),
        task("y2", Subject.ENGLISH, "e1", 11, null, "일차", true, yesterday, doneOn = today),
        task("y3", Subject.SCIENCE, "s1", 34, 37, "쪽", true, yesterday, doneOn = yesterday),
    )

    private val history = daysOf(YearMonth.from(today))
        .filter { it < yesterday && it.dayOfWeek != DayOfWeek.SUNDAY }
        .flatMap { day ->
            val n = day.dayOfMonth
            List(3) { j ->
                val subject = Subject.entries[(n + j) % 4]
                task("$n-$j", subject, listOf("k2", "m1", "e2", "s1")[subject.ordinal], n, n + 1, "쪽", j < listOf(3, 1, 2, 3, 0, 1, 2)[n % 7], day)
            }
        }

    private val sheet = SheetData(history + yesterdayTasks + todayTasks, books)

    fun state(role: Role? = Role.STUDENT, url: String? = "https://example.test") =
        UiState(StudyState(role, url, sheet), today)

    fun allDone() = state().let {
        val done = sheet.copy(tasks = sheet.tasks.map { task -> task.copy(done = true) })
        it.copy(study = it.study.copy(data = done), dayQuote = "설명할 수 있다면 내 것이 된다.")
    }
}
