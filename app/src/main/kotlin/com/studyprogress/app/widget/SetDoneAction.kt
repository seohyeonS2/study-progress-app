package com.studyprogress.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.studyprogress.app.StudyApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val FEEDBACK_MILLIS = 800L

/** Just-checked tasks that stay visible for a moment before their row disappears. */
internal object CheckFeedback {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _shown = MutableStateFlow<Map<String, Any>>(emptyMap())

    /** Task id to a token of the latest check, so an older timer cannot end a newer feedback. */
    val shown: StateFlow<Map<String, Any>> = _shown.asStateFlow()

    fun start(id: String): Any = Any().also { token -> _shown.update { it + (id to token) } }

    // Not awaited by the action: its broadcast would hold back the next tap for the whole delay.
    fun endLater(context: Context, id: String, token: Any) {
        scope.launch {
            delay(FEEDBACK_MILLIS)
            _shown.update { if (it[id] === token) it - id else it }
            // A running session already observes [shown]; this restarts one that has ended.
            TodayWidget().updateAll(context)
        }
    }
}

class SetDoneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TASK_ID] ?: return
        val done = parameters[DONE] ?: return
        val app = context.applicationContext as StudyApp
        // Must start before the task is saved as done, or the row would vanish in between.
        val token = if (done) CheckFeedback.start(id) else null
        try {
            app.repository.setDone(id, done)
        } finally {
            if (token != null) CheckFeedback.endLater(app, id, token)
        }
    }

    companion object {
        val TASK_ID = ActionParameters.Key<String>("taskId")
        val DONE = ActionParameters.Key<Boolean>("done")
    }
}
