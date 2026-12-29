package com.studyprogress.domain

import java.net.URI
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

private fun LocalDate.monthDay() = "${monthValue}월 ${dayOfMonth}일"

fun dayTitle(date: LocalDate) = "${date.monthDay()} ${WEEKDAY_LABELS[date.dayOfWeek.value - 1]}요일"

fun weekTitle(date: LocalDate) = weekOf(date).let { "${it.first().monthDay()} – ${it.last().monthDay()}" }

fun monthTitle(month: YearMonth) = "${month.year}년 ${month.monthValue}월"

/** "42–45쪽", or "2회" when there is only one number. */
fun StudyTask.rangeLabel(): String {
    val numbers = listOfNotNull(from, to).distinct()
    return if (numbers.isEmpty()) "" else numbers.joinToString("–") + unit
}

/** Splits a trailing edition number: "쎈 수학 중2-1" -> "쎈 수학 중" + "2-1". */
fun splitEdition(title: String): Pair<String, String?> {
    val match = Regex("""^(.*[^\d-])(\d(?:-\d)?)$""").find(title.trim()) ?: return title.trim() to null
    return match.groupValues[1].trim() to match.groupValues[2]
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
