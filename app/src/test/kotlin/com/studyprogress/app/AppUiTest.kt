package com.studyprogress.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescriptionExactly
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.github.takahirom.roborazzi.captureRoboImage
import com.studyprogress.app.ui.StudyActions
import com.studyprogress.app.ui.StudyAppUi
import com.studyprogress.app.ui.StudyTheme
import com.studyprogress.app.ui.UiState
import com.studyprogress.domain.Role
import com.studyprogress.domain.StudyTask
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h760dp-xhdpi", application = android.app.Application::class)
class AppUiTest {
    @get:Rule val compose = createComposeRule()

    private val toggled = mutableListOf<Pair<String, Boolean>>()
    private val roles = mutableListOf<Role>()
    private val actions = object : StudyActions {
        override fun chooseRole(role: Role) { roles += role }
        override fun setDone(task: StudyTask, done: Boolean) { toggled += task.id to done }
        override suspend fun refresh() = Unit
        override suspend fun connect(input: String): String = "연결 실패"
    }

    private fun show(state: UiState) = compose.setContent { StudyTheme { StudyAppUi(state, actions) } }

    /** Written only by `./gradlew recordRoborazziDebug`. */
    private fun shot(name: String) = compose.onRoot().captureRoboImage("build/screens/$name.png")

    @Test fun `role is chosen on first launch`() {
        show(Fixtures.state(role = null))
        shot("01-role")
        compose.onNodeWithText("보호자").performClick()
        compose.onNodeWithText("시작하기").performClick()
        assertEquals(listOf(Role.GUARDIAN), roles)
    }

    @Test fun `failed connection explains itself`() {
        show(Fixtures.state(url = null))
        compose.onNodeWithText("연결하기").performClick()
        compose.onNodeWithText("연결 실패").assertIsDisplayed()
        shot("11-connect")
    }

    @Test fun `student checks a task and filters by subject`() {
        show(Fixtures.state())
        shot("02-day")
        compose.onNodeWithText("문법 클리어").performClick()
        compose.onNodeWithText("워드마스터 중등").performClick()
        assertEquals(listOf("1" to true, "4" to false), toggled)
        compose.onNodeWithText("과학").performClick()
        compose.onNodeWithText("오투 과학 중2-1").assertIsDisplayed()
        compose.onNodeWithText("문법 클리어").assertDoesNotExist()
    }

    @Test fun `guardian sees the same list but cannot check`() {
        show(Fixtures.state(role = Role.GUARDIAN))
        shot("08-guardian")
        compose.onNodeWithText("문법 클리어").performClick()
        assertEquals(emptyList<Any>(), toggled)
    }

    @Test fun `week shows the tapped day and subject clovers`() {
        show(Fixtures.state())
        compose.onNodeWithText("주").performClick()
        shot("03-week")
        compose.onNodeWithText("30").performClick()
        compose.onNodeWithContentDescription("할 일 없음").assertIsDisplayed()
        shot("03-week-empty")
        compose.onNodeWithText("완료율").performClick()
        shot("04-week-rate")
    }

    @Test fun `month shows the tapped day and subject clovers`() {
        show(Fixtures.state())
        compose.onNodeWithText("월").performClick()
        shot("05-month")
        compose.onNodeWithContentDescription("12월 31일, 0개 중 0개 정시 완료").performClick()
        compose.onNodeWithContentDescription("할 일 없음").assertExists()
        compose.onNodeWithText("완료율").performClick()
        shot("06-month-rate")
    }

    @Test fun `overdue tasks are listed for the week and the month`() {
        show(Fixtures.state())
        compose.onNodeWithText("주").performClick()
        compose.onNodeWithText("밀린 할 일").performClick()
        shot("14-week-overdue")
        compose.onNodeWithText("12월 28일  국어").assertIsDisplayed()
        compose.onNodeWithText("쎈 수학 중2-1").performClick()
        assertEquals(listOf("y1" to true), toggled)
        compose.onAllNodesWithText("월").onLast().performClick()
        compose.onNodeWithText("밀린 할 일").performClick()
        shot("15-month-overdue")
        compose.onNodeWithText("12월 28일  국어").assertExists()
        compose.onAllNodesWithText("12월 2일", substring = true).onLast().assertExists()
    }

    @Test fun `guardian cannot check overdue tasks`() {
        show(Fixtures.state(role = Role.GUARDIAN))
        compose.onNodeWithText("주").performClick()
        compose.onNodeWithText("밀린 할 일").performClick()
        compose.onNodeWithText("문법 클리어").performClick()
        assertEquals(emptyList<Any>(), toggled)
    }

    @Test fun `nothing overdue leaves only the clover`() {
        show(Fixtures.allDone())
        compose.onNodeWithText("주").performClick()
        compose.onNodeWithText("밀린 할 일").performClick()
        compose.onNodeWithContentDescription("할 일 없음").assertIsDisplayed()
        shot("16-overdue-empty")
    }

    @Test fun `calendar marks days with overdue tasks`() {
        show(Fixtures.state())
        compose.onNodeWithText("월").performClick()
        compose.onNodeWithContentDescription("12월 28일, 4개 중 1개 정시 완료, 밀린 할 일 있음").performClick()
        compose.onNodeWithContentDescription("12월 29일, 7개 중 3개 정시 완료").assertExists()
        shot("05-month-overdue-day")
    }

    private fun showWithNextMonth() {
        val state = Fixtures.state()
        val first = state.study.data.tasks.first()
        val later = listOf(first.copy(id = "n1", date = LocalDate.of(2027, 1, 4), from = 9, to = 16, done = false))
        val data = state.study.data.copy(tasks = state.study.data.tasks + later)
        show(state.copy(study = state.study.copy(data = data)))
    }

    private fun pick(month: Int, day: String) {
        compose.onNodeWithContentDescription("날짜 선택").performClick()
        repeat(month) { compose.onNodeWithContentDescription("다음 달").performClick() }
        compose.onNode(hasContentDescriptionExactly(day)).performClick()
    }

    @Test fun `date is picked from the title and today returns`() {
        showWithNextMonth()
        compose.onNodeWithText("오늘").assertDoesNotExist()
        compose.onNodeWithText("12월 29일 화요일").performClick()
        compose.onNodeWithText("2026년 12월").assertIsDisplayed()
        compose.onNode(isDialog()).captureRoboImage("build/screens/17-picker.png")
        compose.onNodeWithText("닫기").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()

        pick(1, "1월 4일")
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("1월 4일 월요일").assertIsDisplayed()
        compose.onNodeWithText("9–16", substring = true).assertIsDisplayed()
        shot("17-day-next")
        compose.onNodeWithText("오늘").performClick()
        compose.onNodeWithText("12월 29일 화요일").assertIsDisplayed()
    }

    @Test fun `picked date is kept across day, week and month`() {
        showWithNextMonth()
        compose.onNodeWithText("주").performClick()
        compose.onNodeWithContentDescription("날짜 선택").performClick()
        compose.onNode(isDialog()).captureRoboImage("build/screens/17-picker-week.png")
        compose.onNodeWithText("닫기").performClick()
        pick(1, "1월 4일 – 10일")
        compose.onNodeWithText("1월 4일 – 10일").assertIsDisplayed()
        compose.onNodeWithText("9–16", substring = true).assertIsDisplayed()
        shot("18-week-next")
        compose.onAllNodesWithText("월").onLast().performClick()
        compose.onNodeWithText("2027년 1월").assertIsDisplayed()
        compose.onNodeWithText("9–16", substring = true).assertExists()
        shot("19-month-next")
        compose.onNodeWithText("오늘").performClick()
        compose.onNodeWithText("2026년 12월").assertIsDisplayed()
    }

    @Test fun `month is picked from the year and opens on today or the first`() {
        showWithNextMonth()
        compose.onNodeWithText("월").performClick()
        compose.onNodeWithContentDescription("날짜 선택").performClick()
        compose.onNodeWithText("2026년").assertIsDisplayed()
        compose.onNodeWithContentDescription("다음 해").performClick()
        compose.onNodeWithContentDescription("2027년 2월").assertExists()
        compose.onNode(isDialog()).captureRoboImage("build/screens/17-picker-month.png")
        compose.onNodeWithContentDescription("2027년 1월, 할 일 있음").performClick()
        compose.onNodeWithText("2027년 1월").assertIsDisplayed()
        compose.onAllNodesWithText("일").onLast().performClick()
        compose.onNodeWithText("1월 1일 금요일").assertIsDisplayed()

        compose.onNodeWithText("월").performClick()
        compose.onNodeWithContentDescription("날짜 선택").performClick()
        compose.onNodeWithContentDescription("이전 해").performClick()
        compose.onNodeWithContentDescription("2026년 12월, 할 일 있음").performClick()
        compose.onNodeWithText("오늘").assertDoesNotExist()
    }

    @Test fun `long titles fit beside the controls`() {
        show(Fixtures.state().copy(offline = true))
        compose.onNodeWithText("주").performClick()
        compose.onNodeWithText("30").performClick()
        compose.onNodeWithText("12월 28일 – 1월 3일").assertIsDisplayed()
        shot("20-week-offline")
    }

    @Test fun `swiping week and month moves through their tabs`() {
        show(Fixtures.state())
        listOf("주" to "일자별", "월" to "달력").forEach { (screen, first) ->
            compose.onAllNodesWithText(screen).onLast().performClick()
            compose.onNodeWithText(first).assertIsSelected()
            drag(Offset(.9f, .5f), Offset(.1f, .5f))
            compose.onNodeWithText("완료율").assertIsSelected()
            drag(Offset(.9f, .5f), Offset(.1f, .5f))
            compose.onNodeWithText("밀린 할 일").assertIsSelected()
            compose.onNodeWithText("12월 28일  국어").assertExists()
            drag(Offset(.1f, .5f), Offset(.9f, .5f))
            compose.onNodeWithText("완료율").assertIsSelected()
        }
        compose.onNodeWithText("2026년 12월").assertIsDisplayed()
        assertEquals(emptyList<Any>(), toggled)
    }

    @Test fun `week underline follows the finger`() {
        show(Fixtures.state())
        compose.onNodeWithText("주").performClick()
        compose.onRoot().performTouchInput {
            down(Offset(width * .8f, height * .5f))
            repeat(8) { moveBy(Offset(-width * .05f, 0f)) }
        }
        shot("21-week-mid-swipe")
        compose.onRoot().performTouchInput { up() }
    }

    @Test fun `books are split into running and finished`() {
        show(Fixtures.state())
        compose.onNodeWithText("문제집").performClick()
        shot("07-books")
        compose.onNodeWithText("6권").assertIsDisplayed()
        compose.onNodeWithText("완료").performClick()
        compose.onNodeWithText("2권").assertIsDisplayed()
        shot("07-books-done")
    }

    @Test fun `finishing everything shows the banner on the day screen only`() {
        show(Fixtures.allDone())
        compose.onNodeWithText("오늘 할 일 완료").assertIsDisplayed()
        shot("10-all-done")
        compose.onNode(hasText("주")).performClick()
        compose.onNode(hasText("할 일 완료", substring = true)).assertDoesNotExist()
    }

    @Test fun `settings open from the title row`() {
        show(Fixtures.state())
        compose.onNodeWithContentDescription("설정").performClick()
        compose.onNodeWithText("시트 주소").assertIsDisplayed()
        shot("12-settings")
    }

    private fun drag(from: Offset, to: Offset) {
        compose.onRoot().performTouchInput {
            swipe(Offset(width * from.x, height * from.y), Offset(width * to.x, height * to.y))
        }
        compose.waitForIdle()
    }

    @Test fun `swiping moves through subjects without checking tasks`() {
        show(Fixtures.state())
        drag(Offset(.9f, .2f), Offset(.1f, .2f))
        compose.onNodeWithText("국어").assertIsSelected()
        compose.onNodeWithText("오투 과학 중2-1").assertIsNotDisplayed()
        drag(Offset(.9f, .8f), Offset(.1f, .8f))
        compose.onNodeWithText("수학").assertIsSelected()
        drag(Offset(.1f, .2f), Offset(.9f, .2f))
        compose.onNodeWithText("국어").assertIsSelected()
        assertEquals(emptyList<Any>(), toggled)
    }

    @Test fun `underline follows the finger`() {
        show(Fixtures.state())
        compose.onRoot().performTouchInput {
            down(Offset(width * .8f, height * .5f))
            repeat(8) { moveBy(Offset(-width * .05f, 0f)) }
        }
        shot("13-mid-swipe")
        compose.onRoot().performTouchInput { up() }
    }

    @Test fun `book tabs only react to taps`() {
        show(Fixtures.state())
        compose.onNodeWithText("문제집").performClick()
        drag(Offset(.9f, .5f), Offset(.1f, .5f))
        compose.onNodeWithText("완료").assertIsNotSelected()
    }
}
