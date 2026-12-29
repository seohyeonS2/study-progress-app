package com.studyprogress.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.studyprogress.app.MainActivity
import com.studyprogress.app.R
import com.studyprogress.app.StudyApp
import com.studyprogress.app.data.StudyState
import com.studyprogress.domain.Progress
import com.studyprogress.domain.Role
import com.studyprogress.domain.StudyTask
import com.studyprogress.domain.on
import com.studyprogress.domain.progress
import com.studyprogress.domain.rangeLabel
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

// Fixed colours: the widget stays light in dark mode.
private val Line = Color(0xFFE9ECEF)
private val Ink = ColorProvider(Color(0xFF20252B))
private val Muted = ColorProvider(Color(0xFF707981))
private val MutedDone = ColorProvider(Color(0xA1707981))
private val DoneInk = ColorProvider(Color(0xFF9CA4AE))
private val Mint = ColorProvider(Color(0xFF008767))

class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as StudyApp).repository
        val initial = repository.state.first()
        provideContent {
            val state by repository.state.collectAsState(initial)
            val feedback by CheckFeedback.shown.collectAsState()
            WidgetContent(state, feedback.keys, currentDate())
        }
    }
}

/** New sessions start with the current date; the timer covers one that is running at midnight. */
@Composable
private fun currentDate(): LocalDate {
    val today by produceState(LocalDate.now()) {
        while (true) {
            val now = ZonedDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            delay(Duration.between(now, midnight).toMillis() + 1)
            value = LocalDate.now()
        }
    }
    return today
}

@Composable
internal fun WidgetContent(state: StudyState, justChecked: Set<String>, today: LocalDate) {
    val openApp = actionStartActivity(
        // Reuses the open screen instead of stacking a second one.
        Intent(LocalContext.current, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
    )
    val isSetUp = state.role != null && state.url != null
    val tasks = state.data.tasks.on(today)
    // Sorted by subject only, so a just-checked row stays under the finger instead of jumping to the end.
    val visible = tasks.filter { !it.done || it.id in justChecked }.sortedBy { it.subject.ordinal }

    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.widget_background))
            .padding(20.dp),
    ) {
        Header(if (isSetUp) tasks.progress() else null, openApp)
        when {
            !isSetUp -> Message("앱에서 먼저 설정", GlanceModifier.clickable(openApp))
            tasks.isEmpty() -> Message("등록된 할 일 없음")
            visible.isEmpty() -> Message("오늘 할 일 모두 완료")
            else -> LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(visible, itemId = { it.id.hashCode().toLong() }) { task ->
                    TaskRow(
                        task = task,
                        title = state.data.titleOf(task),
                        onClick = if (state.role == Role.STUDENT) setDone(task.id, !task.done) else openApp,
                    )
                }
            }
        }
    }
}

private fun setDone(id: String, done: Boolean): Action = actionRunCallback<SetDoneAction>(
    actionParametersOf(SetDoneAction.TASK_ID to id, SetDoneAction.DONE to done),
)

@Composable
private fun Header(progress: Progress?, onClick: Action) {
    Row(
        GlanceModifier.fillMaxWidth().padding(bottom = 12.dp).clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "오늘 할 일",
            GlanceModifier.defaultWeight(),
            TextStyle(Ink, 17.sp, FontWeight.Bold),
            maxLines = 1,
        )
        if (progress != null) {
            Text(
                "${progress.done} / ${progress.total}",
                GlanceModifier.semantics {
                    contentDescription = "완료 ${progress.done}개, 전체 ${progress.total}개"
                },
                TextStyle(Mint, 13.sp, FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TaskRow(task: StudyTask, title: String, onClick: Action) {
    val range = task.rangeLabel()
    val label = listOf(task.subject.label, title, range, if (task.done) "완료" else "미완료")
        .filter { it.isNotEmpty() }
        .joinToString()

    Column(GlanceModifier.fillMaxWidth()) {
        Spacer(GlanceModifier.fillMaxWidth().height(1.dp).background(Line))
        Row(
            GlanceModifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(onClick)
                .semantics { contentDescription = label },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                ImageProvider(if (task.done) R.drawable.ic_clover_done else R.drawable.ic_clover_todo),
                contentDescription = null,
                modifier = GlanceModifier.size(21.dp),
            )
            Text(
                title,
                GlanceModifier.defaultWeight().padding(start = 11.dp),
                TextStyle(
                    color = if (task.done) DoneInk else Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                ),
                maxLines = 1,
            )
            Text(
                range,
                GlanceModifier.padding(start = 11.dp),
                TextStyle(if (task.done) MutedDone else Muted, 13.sp, FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Message(text: String, modifier: GlanceModifier = GlanceModifier) {
    Column(
        modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            ImageProvider(R.drawable.widget_calendar),
            contentDescription = null,
            modifier = GlanceModifier.size(24.dp),
        )
        Spacer(GlanceModifier.height(8.dp))
        Text(text, style = TextStyle(Muted, 13.sp))
    }
}
