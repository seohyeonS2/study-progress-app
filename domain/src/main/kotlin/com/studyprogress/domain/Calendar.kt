package com.studyprogress.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

val WEEKDAY_LABELS = listOf("월", "화", "수", "목", "금", "토", "일")

/** Monday to Sunday of the week containing [date]. */
fun weekOf(date: LocalDate): List<LocalDate> {
    val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return List(7) { monday.plusDays(it.toLong()) }
}

/** The day a week or month opens on. */
fun openingDay(days: List<LocalDate>, today: LocalDate): LocalDate = if (today in days) today else days.first()

fun daysOf(month: YearMonth): List<LocalDate> = List(month.lengthOfMonth()) { month.atDay(it + 1) }

/** Empty cells before the 1st in a Monday-first calendar. */
fun leadingBlanks(month: YearMonth): Int = month.atDay(1).dayOfWeek.value - 1

fun List<StudyTask>.on(date: LocalDate) = filter { it.date == date }

fun List<StudyTask>.inWeekOf(date: LocalDate): List<StudyTask> {
    val week = weekOf(date)
    return filter { it.date in week.first()..week.last() }
}

fun List<StudyTask>.inMonth(month: YearMonth) = filter { YearMonth.from(it.date) == month }
