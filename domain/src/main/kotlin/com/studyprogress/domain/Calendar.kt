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

fun daysOf(month: YearMonth): List<LocalDate> = List(month.lengthOfMonth()) { month.atDay(it + 1) }

/** Full weeks that cover the month, so the first and last may reach into its neighbours. */
fun weeksOf(month: YearMonth): List<List<LocalDate>> =
    generateSequence(weekOf(month.atDay(1))) { weekOf(it.first().plusWeeks(1)) }
        .takeWhile { it.first() <= month.atEndOfMonth() }
        .toList()

/** The day a newly picked week or month opens on. */
fun openingDay(days: List<LocalDate>, today: LocalDate): LocalDate = if (today in days) today else days.first()

fun List<StudyTask>.on(date: LocalDate) = filter { it.date == date }

fun List<StudyTask>.inWeekOf(date: LocalDate): List<StudyTask> {
    val week = weekOf(date)
    return filter { it.date in week.first()..week.last() }
}

fun List<StudyTask>.inMonth(month: YearMonth) = filter { YearMonth.from(it.date) == month }
