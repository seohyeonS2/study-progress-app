package com.studyprogress.app

import android.app.Application
import android.appwidget.AppWidgetHostView
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import com.github.takahirom.roborazzi.captureRoboImage
import com.studyprogress.app.data.StudyState
import com.studyprogress.app.widget.WidgetContent
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h760dp-xhdpi", application = Application::class)
class WidgetTest {
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

    private fun render(state: StudyState, justChecked: Set<String> = emptySet()): View {
        val widget = object : GlanceAppWidget() {
            override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
                WidgetContent(state, justChecked, Fixtures.today)
            }
        }
        val views = runBlocking { widget.compose(activity, size = DpSize(332.dp, 270.dp)) }
        val density = activity.resources.displayMetrics.density
        // RemoteViews lists only bind inside a widget host.
        val frame = AppWidgetHostView(activity)
        activity.setContentView(frame, ViewGroup.LayoutParams((332 * density).toInt(), (270 * density).toInt()))
        frame.addView(views.apply(activity, frame))
        shadowOf(activity.mainLooper).idle()
        return frame
    }

    private fun View.texts(): List<String> = when (this) {
        is TextView -> listOf(text.toString())
        is ViewGroup -> List(childCount) { getChildAt(it) }.flatMap { it.texts() }
        else -> emptyList()
    }

    @Test fun `lists only what is left with the count`() {
        val view = render(Fixtures.state().study)
        view.captureRoboImage("build/screens/09-widget.png")
        val texts = view.texts()
        assertTrue(texts.containsAll(listOf("오늘 할 일", "3 / 7", "문법 클리어", "42–45쪽")))
        assertFalse("워드마스터 중등" in texts)
    }

    @Test fun `just checked row stays visible`() {
        val view = render(Fixtures.state().study, setOf("4"))
        view.captureRoboImage("build/screens/09-widget-checked.png")
        assertTrue("워드마스터 중등" in view.texts())
    }

    @Test fun `empty states`() {
        assertTrue("오늘 할 일 모두 완료" in render(Fixtures.allDone().study).texts())
        assertEquals(listOf("오늘 할 일", "앱에서 먼저 설정"), render(StudyState()).texts())
    }
}
