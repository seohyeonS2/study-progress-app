package com.studyprogress.app.data

import com.studyprogress.domain.Book
import com.studyprogress.domain.SheetData
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.Subject
import java.io.IOException
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * The sheet is typed by hand, so a bad row is skipped and reported instead of failing the whole load.
 * Throws [IOException] when the body is not the sheet JSON (Apps Script answers errors with HTML and 200).
 */
fun parseSheet(body: String): SheetData {
    val root = runCatching { Json.parseToJsonElement(body) as JsonObject }
        .getOrElse { throw IOException("시트 응답이 올바르지 않음", it) }
    root.text("error")?.let { throw IOException(it) }
    val tasks = root["tasks"] as? JsonArray ?: throw IOException("tasks 탭 없음")
    val books = root["books"] as? JsonArray ?: throw IOException("books 탭 없음")

    val skipped = mutableListOf<String>()
    fun <T : Any> JsonArray.readRows(tab: String, read: (JsonObject) -> T?): List<T> = mapNotNull { element ->
        val row = element as? JsonObject ?: return@mapNotNull null
        read(row).also { if (it == null) skipped += "$tab ${row.text("row") ?: "?"}행" }
    }

    return SheetData(
        tasks = tasks.readRows("tasks", ::readTask),
        books = books.readRows("books", ::readBook),
        quotes = (root["quotes"] as? JsonArray).orEmpty().mapNotNull { it.text() },
        skippedRows = skipped,
    )
}

private fun readTask(row: JsonObject): StudyTask? {
    if (row.hasBadNumber("from") || row.hasBadNumber("to")) return null
    return StudyTask(
        id = row.text("id") ?: return null,
        date = row.text("date")?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null,
        subject = row.text("subject")?.let(Subject::of) ?: return null,
        bookId = row.text("book_id") ?: return null,
        from = row.int("from"),
        to = row.int("to"),
        unit = row.text("unit").orEmpty(),
        done = row.text("done").equals("true", ignoreCase = true),
        doneOn = row.text("done_at")?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() },
    )
}

private fun readBook(row: JsonObject): Book? {
    if (row.hasBadNumber("total")) return null
    return Book(
        id = row.text("id") ?: return null,
        title = row.text("title") ?: return null,
        subject = row.text("subject")?.let(Subject::of) ?: return null,
        total = row.int("total") ?: 0,
        finished = row.text("status") == "완료",
    )
}

private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull?.trim()?.ifEmpty { null }

private fun JsonObject.text(key: String) = this[key].text()

private fun JsonObject.int(key: String) = text(key)?.toDoubleOrNull()?.toInt()

/** For example "1-2", which Sheets silently turns into a date. */
private fun JsonObject.hasBadNumber(key: String) = text(key) != null && int(key) == null
