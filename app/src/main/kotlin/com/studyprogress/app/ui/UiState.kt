package com.studyprogress.app.ui

import com.studyprogress.app.data.StudyState
import com.studyprogress.domain.Role
import com.studyprogress.domain.StudyTask
import java.time.LocalDate

data class UiState(
    val study: StudyState,
    val today: LocalDate,
    val offline: Boolean = false,
    val dayQuote: String? = null,
    val weekQuote: String? = null,
) {
    val canEdit: Boolean get() = study.role == Role.STUDENT
}

interface StudyActions {
    fun chooseRole(role: Role)
    fun setDone(task: StudyTask, done: Boolean)
    suspend fun refresh()

    /** Returns an error message, or null once the sheet has been loaded. */
    suspend fun connect(input: String): String?
}
