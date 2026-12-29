package com.studyprogress.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studyprogress.app.data.StudyRepository
import com.studyprogress.app.data.StudyState
import com.studyprogress.app.ui.StudyActions
import com.studyprogress.app.ui.UiState
import com.studyprogress.domain.Role
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.cleanWebAppUrl
import com.studyprogress.domain.inWeekOf
import com.studyprogress.domain.on
import com.studyprogress.domain.pickQuote
import com.studyprogress.domain.progress
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class StudyViewModel(app: Application) : AndroidViewModel(app), StudyActions {
    private val repository: StudyRepository = (app as StudyApp).repository
    private val today = MutableStateFlow(LocalDate.now())
    private val _ui = MutableStateFlow<UiState?>(null)
    val ui: StateFlow<UiState?> = _ui.asStateFlow()

    private var lastQuote: String? = null

    init {
        viewModelScope.launch {
            combine(repository.state, today, repository.offline, ::nextUi).collect { next ->
                _ui.value = next
                val quote = lastQuote
                if (quote != null && quote != next.study.lastQuote) repository.setLastQuote(quote)
            }
        }
        viewModelScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                delay(Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toMillis() + 500)
                today.value = LocalDate.now()
            }
        }
    }

    fun onForeground() {
        today.value = LocalDate.now()
        viewModelScope.launch { repository.sync() }
    }

    override fun chooseRole(role: Role) {
        viewModelScope.launch { repository.setRole(role) }
    }

    override fun setDone(task: StudyTask, done: Boolean) {
        viewModelScope.launch { repository.setDone(task.id, done) }
    }

    // Both run in viewModelScope: saving the URL removes the calling screen, which would cancel them midway.
    override suspend fun refresh() {
        viewModelScope.async { repository.sync() }.await()
    }

    override suspend fun connect(input: String): String? {
        val url = cleanWebAppUrl(input) ?: return "https://script.google.com/…/exec 형식의 주소 필요"
        return viewModelScope.async {
            try {
                repository.connect(url)
                null
            } catch (_: IOException) {
                "시트를 불러오지 못함. 주소와 배포 권한, 인터넷 연결 확인"
            }
        }.await()
    }

    private fun nextUi(study: StudyState, today: LocalDate, offline: Boolean): UiState {
        val previous = _ui.value
        if (lastQuote == null) lastQuote = study.lastQuote
        val tasks = study.data.tasks
        return UiState(
            study = study,
            today = today,
            offline = offline,
            dayQuote = quoteFor(tasks.on(today), previous?.dayQuote, study.data.quotes),
            weekQuote = quoteFor(tasks.inWeekOf(today), previous?.weekQuote, study.data.quotes),
        )
    }

    /** Keeps the shown quote while the list stays complete and draws a new one each time it completes. */
    private fun quoteFor(tasks: List<StudyTask>, shown: String?, quotes: List<String>): String? {
        if (!tasks.progress().isComplete) return null
        return shown ?: pickQuote(quotes, lastQuote)?.also { lastQuote = it }
    }
}
