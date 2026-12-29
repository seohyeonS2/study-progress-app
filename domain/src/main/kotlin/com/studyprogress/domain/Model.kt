package com.studyprogress.domain

import java.time.LocalDate

enum class Role { STUDENT, GUARDIAN }

enum class Subject(val label: String) {
    KOREAN("국어"),
    MATH("수학"),
    ENGLISH("영어"),
    SCIENCE("과학");

    companion object {
        fun of(label: String): Subject? = entries.find { it.label == label.trim() }
    }
}

data class StudyTask(
    val id: String,
    val date: LocalDate,
    val subject: Subject,
    val bookId: String,
    val from: Int?,
    val to: Int?,
    val unit: String,
    val done: Boolean,
)

data class Book(
    val id: String,
    val title: String,
    val subject: Subject,
    val total: Int,
    val finished: Boolean,
)

data class SheetData(
    val tasks: List<StudyTask> = emptyList(),
    val books: List<Book> = emptyList(),
    val quotes: List<String> = emptyList(),
    /** Rows that could not be read (typos in the hand-written sheet), e.g. "tasks 5행". */
    val skippedRows: List<String> = emptyList(),
) {
    /** Falls back to the raw book id so a typo is visible instead of blank. */
    fun titleOf(task: StudyTask): String = books.find { it.id == task.bookId }?.title ?: task.bookId

    /** Overlays toggles that have not reached the sheet yet. */
    fun withPending(pending: Map<String, Boolean>): SheetData =
        if (pending.isEmpty()) this
        else copy(tasks = tasks.map { it.copy(done = pending[it.id] ?: it.done) })
}
