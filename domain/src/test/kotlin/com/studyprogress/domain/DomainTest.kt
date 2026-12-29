package com.studyprogress.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    private val today = LocalDate.of(2026, 12, 29)

    private fun task(
        id: String = "t",
        date: LocalDate = today,
        subject: Subject = Subject.MATH,
        book: String = "b",
        from: Int? = 1,
        to: Int? = null,
        unit: String = "쪽",
        done: Boolean = false,
        doneOn: LocalDate? = null,
    ) = StudyTask(id, date, subject, book, from, to, unit, done, doneOn)

    private fun book(total: Int) = Book("b", "쎈 수학", Subject.MATH, total, finished = false)

    @Test fun `counts done and total`() {
        assertEquals(Progress(1, 2), listOf(task(done = true), task()).progress())
        assertFalse(emptyList<StudyTask>().progress().isComplete)
        assertFalse(Progress(1, 2).isComplete)
        assertTrue(Progress(2, 2).isComplete)
    }

    @Test fun `late work does not count but still moves the workbook`() {
        val tasks = listOf(
            task(done = true, doneOn = today),
            task(done = true, doneOn = today.minusDays(1)),
            task(done = true),
            task(to = 50, done = true, doneOn = today.plusDays(1)),
        )
        assertEquals(Progress(3, 4), tasks.progress())
        assertEquals(Progress(3, 4), tasks.progressBySubject()[Subject.MATH])
        assertEquals(.5f, book(100).progress(tasks), 0f)
    }

    @Test fun `overdue is unfinished work before today, oldest first`() {
        val tasks = listOf(
            task("today"),
            task("b1", date = today.minusDays(1)),
            task("a", date = today.minusDays(9)),
            task("b2", date = today.minusDays(1), subject = Subject.KOREAN),
            task("late", date = today.minusDays(1), done = true, doneOn = today),
            task("next", date = today.plusDays(1)),
        )
        assertEquals(listOf("a", "b1", "b2"), tasks.overdue(today).map { it.id })
    }

    @Test fun `counts per subject including empty subjects`() {
        val result = listOf(task(done = true), task(), task(subject = Subject.SCIENCE)).progressBySubject()
        assertEquals(Progress(1, 2), result[Subject.MATH])
        assertEquals(Progress(0, 1), result[Subject.SCIENCE])
        assertEquals(Progress(0, 0), result[Subject.KOREAN])
    }

    @Test fun `each leaf is a quarter with a partial last leaf`() {
        val fills = { p: Progress -> List(4) { p.leafFill(it) } }
        assertEquals(listOf(0f, 0f, 0f, 0f), fills(Progress(0, 0)))
        assertEquals(listOf(1f, 0f, 0f, 0f), fills(Progress(1, 4)))
        assertEquals(listOf(1f, 1f, .5f, 0f), fills(Progress(5, 8)))
        assertEquals(listOf(1f, 1f, 1f, 1f), fills(Progress(3, 3)))
    }

    @Test fun `calendar intensity is hidden at zero and at least twenty percent`() {
        assertNull(Progress(0, 3).intensity)
        assertEquals(.2f, Progress(1, 10).intensity!!, 0f)
        assertEquals(.67f, Progress(2, 3).intensity!!, 0f)
        assertEquals(1f, Progress(3, 3).intensity!!, 0f)
    }

    @Test fun `sorts undone first then subject keeping sheet order`() {
        val tasks = listOf(
            task("done-korean", subject = Subject.KOREAN, done = true),
            task("science", subject = Subject.SCIENCE),
            task("math-1"),
            task("math-2"),
        )
        assertEquals(listOf("math-1", "math-2", "science", "done-korean"), tasks.sortedForList().map { it.id })
    }

    @Test fun `filters by subject`() {
        val tasks = listOf(task("m"), task("s", subject = Subject.SCIENCE))
        assertEquals(2, tasks.filterSubject(null).size)
        assertEquals(listOf("s"), tasks.filterSubject(Subject.SCIENCE).map { it.id })
    }

    @Test fun `workbook progress is the furthest finished point`() {
        val tasks = listOf(
            task(from = 1, to = 30, done = true),
            task(from = 31, to = 50, done = true),
            task(from = 51, to = 90),
            task(book = "other", to = 100, done = true),
        )
        assertEquals(.5f, book(100).progress(tasks), 0f)
        assertEquals(1f, book(40).progress(tasks), 0f)
        assertEquals(0f, book(0).progress(tasks), 0f)
        assertEquals(0f, book(100).progress(emptyList()), 0f)
        assertEquals(.2f, book(10).progress(listOf(task(from = 2, unit = "회", done = true))), 0f)
    }

    @Test fun `week starts on monday and crosses the year`() {
        val expected = LocalDate.of(2026, 12, 28)
        assertEquals(expected, weekOf(today).first())
        assertEquals(LocalDate.of(2027, 1, 3), weekOf(today).last())
        assertEquals(expected, weekOf(expected).first())
        assertEquals(expected, weekOf(LocalDate.of(2027, 1, 3)).first())
        val tasks = listOf(-2L, -1L, 5L, 6L).map { task("$it", date = today.plusDays(it)) }
        assertEquals(listOf("-1", "5"), tasks.inWeekOf(today).map { it.id })
    }

    @Test fun `month range and its weeks`() {
        val december = YearMonth.of(2026, 12)
        assertEquals(31, daysOf(december).size)
        assertEquals(LocalDate.of(2026, 11, 30), weeksOf(december).first().first())
        assertEquals(LocalDate.of(2027, 1, 3), weeksOf(december).last().last())
        assertEquals(4, weeksOf(YearMonth.of(2027, 2)).size)
        assertEquals(today, openingDay(daysOf(december), today))
        assertEquals(LocalDate.of(2027, 1, 1), openingDay(daysOf(YearMonth.of(2027, 1)), today))
        val tasks = listOf(task("in"), task("next", date = LocalDate.of(2027, 1, 1)))
        assertEquals(listOf("in"), tasks.inMonth(december).map { it.id })
        assertEquals(listOf("in"), tasks.on(today).map { it.id })
    }

    @Test fun `titles match the design`() {
        assertEquals("12월 29일 화요일", dayTitle(today))
        assertEquals("12월 28일 – 1월 3일", weekTitle(today))
        assertEquals("1월 4일 – 10일", weekTitle(LocalDate.of(2027, 1, 6)))
        assertEquals("2026년 12월", monthTitle(YearMonth.of(2026, 12)))
    }

    @Test fun `range labels`() {
        assertEquals("42–45쪽", task(from = 42, to = 45).rangeLabel())
        assertEquals("2회", task(from = 2, unit = "회").rangeLabel())
        assertEquals("7강", task(from = 7, to = 7, unit = "강").rangeLabel())
        assertEquals("", task(from = null).rangeLabel())
    }

    @Test fun `quote never repeats immediately`() {
        val quotes = listOf("a", "b", "c")
        var previous: String? = null
        repeat(200) {
            val next = pickQuote(quotes, previous, Random(it))
            assertNotEquals(previous, next)
            previous = next
        }
        assertEquals("a", pickQuote(listOf("a"), "a"))
        assertNull(pickQuote(emptyList(), null))
    }

    @Test fun `pending toggles override the sheet and unknown books show their id`() {
        val data = SheetData(tasks = listOf(task("1"), task("2", done = true)), books = emptyList())
        assertEquals(listOf(true, false), data.withPending(mapOf("1" to Check(true, today), "2" to Check(false, today))).tasks.map { it.done })
        assertEquals("b", data.titleOf(data.tasks.first()))
    }

    @Test fun `repeated check keeps the first time and unchecking clears it`() {
        val data = SheetData(listOf(task("1", done = true, doneOn = today)))
        val later = today.plusDays(1)
        assertEquals(today, data.withPending(mapOf("1" to Check(true, later))).tasks.single().doneOn)
        assertNull(data.withPending(mapOf("1" to Check(false, later))).tasks.single().doneOn)
    }

    @Test fun `only deployed apps script urls are accepted`() {
        val url = "https://script.google.com/macros/s/TEST/exec"
        assertEquals(url, cleanWebAppUrl("  $url\n"))
        assertEquals(url, cleanWebAppUrl("$url?x=1"))
        assertNull(cleanWebAppUrl("https://script.google.com/macros/s/TEST/dev"))
        assertNull(cleanWebAppUrl("http://script.google.com/macros/s/TEST/exec"))
        assertNull(cleanWebAppUrl("https://example.com/exec"))
        assertNull(cleanWebAppUrl("그냥 글자"))
    }

    @Test fun `books wrap onto the next shelf`() {
        assertEquals(listOf(listOf(40, 40), listOf(40)), packShelves(listOf(40, 40, 40), 100f, 3f) { it.toFloat() })
        assertEquals(emptyList<List<Int>>(), packShelves(emptyList<Int>(), 100f, 3f) { it.toFloat() })
    }
}
