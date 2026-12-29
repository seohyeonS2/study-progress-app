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
    /** Null when the sheet has no time, e.g. checked there by hand; that counts as on time. */
    val doneOn: LocalDate? = null,
) {
    val doneOnTime: Boolean get() = done && (doneOn == null || doneOn <= date)

    fun isOverdue(today: LocalDate) = !done && date < today
}

data class Check(val done: Boolean, val on: LocalDate)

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
    fun withPending(pending: Map<String, Check>): SheetData =
        if (pending.isEmpty()) this
        else copy(
            tasks = tasks.map { task ->
                val check = pending[task.id]
                // The sheet ignores a repeated check and keeps its first time.
                if (check == null || check.done == task.done) task
                else task.copy(done = check.done, doneOn = check.on.takeIf { check.done })
            },
        )
}
