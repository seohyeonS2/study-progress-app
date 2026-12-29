package com.studyprogress.domain

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

data class Progress(val done: Int, val total: Int) {
    val isComplete: Boolean get() = total > 0 && done == total

    /** Fill (0..1) of one of the four leaves; each leaf stands for 25%. */
    fun leafFill(leaf: Int): Float =
        if (total == 0) 0f else (4f * done / total - leaf).coerceIn(0f, 1f)

    /** Calendar clover intensity: null when nothing is done, never fainter than 20%. */
    val intensity: Float?
        get() = if (done == 0) null else max(20, (100f * done / total).roundToInt()) / 100f
}

/** Late work does not count. */
fun List<StudyTask>.progress() = Progress(done = count { it.doneOnTime }, total = size)

fun List<StudyTask>.progressBySubject(): Map<Subject, Progress> =
    Subject.entries.associateWith { subject -> filter { it.subject == subject }.progress() }

/** Undone first, then by subject; sheet order is kept within a subject. */
fun List<StudyTask>.sortedForList(): List<StudyTask> =
    sortedWith(compareBy({ it.done }, { it.subject.ordinal }))

/** Oldest day first; sheet order is kept within a day. */
fun List<StudyTask>.overdue(today: LocalDate): List<StudyTask> =
    filter { it.isOverdue(today) }.sortedBy { it.date }

/** `null` means every subject. */
fun List<StudyTask>.filterSubject(subject: Subject?): List<StudyTask> =
    if (subject == null) this else filter { it.subject == subject }

/** Furthest finished point / total. A task with only one number ("2회") counts that number. */
fun Book.progress(tasks: List<StudyTask>): Float {
    if (total <= 0) return 0f
    val reached = tasks.filter { it.done && it.bookId == id }.maxOfOrNull { it.to ?: it.from ?: 0 } ?: 0
    return (reached.toFloat() / total).coerceIn(0f, 1f)
}
