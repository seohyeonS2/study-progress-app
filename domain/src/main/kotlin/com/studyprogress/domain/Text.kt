package com.studyprogress.domain

import java.net.URI
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

fun LocalDate.monthDay() = "${monthValue}월 ${dayOfMonth}일"

fun dayTitle(date: LocalDate) = "${date.monthDay()} ${WEEKDAY_LABELS[date.dayOfWeek.value - 1]}요일"

/** "1월 4일 – 10일", or "12월 28일 – 1월 3일" when the week crosses a month. */
fun weekTitle(date: LocalDate): String {
    val week = weekOf(date)
    val end = week.last()
    val endLabel = if (end.month == week.first().month) "${end.dayOfMonth}일" else end.monthDay()
    return "${week.first().monthDay()} – $endLabel"
}

fun monthTitle(month: YearMonth) = "${month.year}년 ${month.monthValue}월"

/** "42–45쪽", or "2회" when there is only one number. */
fun StudyTask.rangeLabel(): String {
    val numbers = listOfNotNull(from, to).distinct()
    return if (numbers.isEmpty()) "" else numbers.joinToString("–") + unit
}

/** Random quote that differs from [previous] whenever there is a choice. */
fun pickQuote(quotes: List<String>, previous: String?, random: Random = Random): String? =
    quotes.filter { it != previous }.ifEmpty { quotes }.randomOrNull(random)

/** Returns the cleaned web app URL, or null when it is not a deployed Apps Script URL. */
fun cleanWebAppUrl(input: String): String? {
    val uri = runCatching { URI(input.trim()) }.getOrNull() ?: return null
    val valid = uri.scheme == "https" && uri.host == "script.google.com" && uri.path.orEmpty().endsWith("/exec")
    return if (valid) "https://script.google.com${uri.path}" else null
}
