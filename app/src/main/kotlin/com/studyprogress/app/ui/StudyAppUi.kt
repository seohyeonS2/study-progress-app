package com.studyprogress.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyprogress.domain.dayTitle
import com.studyprogress.domain.monthTitle
import com.studyprogress.domain.weekTitle
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch

private val HEADER_HEIGHT = 40.dp
private val SECTION_BOTTOM = 18.dp

enum class Screen { DAY, WEEK, MONTH, BOOKS }

@Composable
fun StudyAppUi(state: UiState, actions: StudyActions) {
    var screen by rememberSaveable { mutableStateOf(Screen.DAY) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.White).mintGlow()) {
        when {
            state.study.role == null -> RoleScreen(actions::chooseRole)
            state.study.url == null -> ConnectScreen(actions::connect)
            settingsOpen -> {
                BackHandler { settingsOpen = false }
                SettingsScreen(state, actions) { settingsOpen = false }
            }
            else -> {
                BackHandler(screen != Screen.DAY) { screen = Screen.DAY }
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    ScreenBody(screen, state, actions, Modifier.weight(1f)) { settingsOpen = true }
                    BottomNav(screen) { screen = it }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenBody(
    screen: Screen,
    state: UiState,
    actions: StudyActions,
    modifier: Modifier,
    onOpenSettings: () -> Unit,
) {
    var date by rememberSaveable(state.today) { mutableStateOf(state.today) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val onToggle = if (state.canEdit) actions::setDone else null
    PullToRefreshBox(
        refreshing,
        {
            scope.launch {
                refreshing = true
                try {
                    actions.refresh()
                } finally {
                    refreshing = false
                }
            }
        },
        modifier.fillMaxWidth(),
    ) {
        key(screen) {
            Section(screen, date, state, { date = it }, onOpenSettings) { viewport ->
                when (screen) {
                    Screen.DAY -> DayContent(state, date, viewport, onToggle)
                    Screen.WEEK -> WeekContent(state, date, viewport, { date = it }, onToggle)
                    Screen.MONTH -> MonthContent(state, date, viewport, { date = it }, onToggle)
                    Screen.BOOKS -> BookContent(state.study.data)
                }
            }
        }
    }
}

@Composable
private fun Section(
    screen: Screen,
    date: LocalDate,
    state: UiState,
    onDateChange: (LocalDate) -> Unit,
    onOpenSettings: () -> Unit,
    content: @Composable ColumnScope.(viewport: Dp) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport = maxHeight - SECTION_BOTTOM
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = SCREEN_MARGIN, end = SCREEN_MARGIN, bottom = SECTION_BOTTOM),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 27.dp, bottom = 19.dp).heightIn(min = HEADER_HEIGHT),
                Arrangement.spacedBy(8.dp),
                Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (screen == Screen.BOOKS) {
                        Text("문제집", style = Type.title)
                    } else {
                        DateTitle(screen, date, state, onDateChange)
                    }
                }
                if (state.offline) Text("오프라인", style = Type.small)
                if (screen != Screen.BOOKS && date != state.today) {
                    Box(
                        Modifier.height(HEADER_HEIGHT).press { onDateChange(state.today) }.padding(horizontal = 4.dp),
                        Alignment.Center,
                    ) {
                        Text("오늘", style = Type.strong, fontSize = 14.sp, color = Palette.mint)
                    }
                }
                StrokeIcon(
                    Icons.SETTINGS,
                    20.dp,
                    Palette.doneText,
                    Modifier
                        .press(onClick = onOpenSettings)
                        .semantics { contentDescription = "설정" },
                )
            }
            content(viewport)
        }
    }
}

@Composable
private fun DateTitle(screen: Screen, date: LocalDate, state: UiState, onDateChange: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val title = when (screen) {
        Screen.WEEK -> weekTitle(date)
        Screen.MONTH -> monthTitle(YearMonth.from(date))
        else -> dayTitle(date)
    }
    val size = if (screen == Screen.WEEK) 18.sp else 21.sp
    Row(
        Modifier.heightIn(min = HEADER_HEIGHT).press { picking = true },
        Arrangement.spacedBy(4.dp),
        Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier.weight(1f, fill = false),
            style = Type.title.copy(fontSize = size, letterSpacing = (-.85).sp),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = size),
        )
        StrokeIcon(Icons.DOWN, 17.dp, modifier = Modifier.semantics { contentDescription = "날짜 선택" })
    }
    if (picking) {
        DatePickerDialog(
            screen,
            date,
            state.today,
            state.study.data.tasks,
            onPick = {
                picking = false
                onDateChange(it)
            },
            onClose = { picking = false },
        )
    }
}

@Composable
private fun BottomNav(screen: Screen, onSelect: (Screen) -> Unit) {
    Column {
        Line()
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, top = 10.dp, end = 20.dp, bottom = 12.dp),
            Arrangement.SpaceBetween,
            Alignment.CenterVertically,
        ) {
            Row(Modifier.background(Palette.soft, RoundedCornerShape(16.dp)).padding(3.dp)) {
                NavSegment("일", screen == Screen.DAY) { onSelect(Screen.DAY) }
                NavSegment("주", screen == Screen.WEEK) { onSelect(Screen.WEEK) }
                NavSegment("월", screen == Screen.MONTH) { onSelect(Screen.MONTH) }
            }
            val on = screen == Screen.BOOKS
            val color = if (on) Palette.mint else Palette.muted
            Row(
                Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (on) Palette.pale else Color.Transparent)
                    .pick(on) { onSelect(Screen.BOOKS) }
                    .padding(horizontal = 12.dp),
                Arrangement.spacedBy(6.dp),
                Alignment.CenterVertically,
            ) {
                StrokeIcon(Icons.BOOKS, 18.dp, color)
                Text("문제집", style = Type.smallStrong, color = color)
            }
        }
    }
}

@Composable
private fun NavSegment(label: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    val surface = if (!on) Modifier else Modifier
        .dropShadow(shape, Shadow(4.dp, Color(0x20172C35), offset = DpOffset(0.dp, 1.dp)))
        .background(Color.White, shape)
    Box(
        Modifier
            .width(52.dp)
            .height(34.dp)
            .then(surface)
            .pick(on, onClick = onClick),
        Alignment.Center,
    ) {
        Text(label, style = Type.smallStrong, color = if (on) Palette.ink else Palette.muted)
    }
}

private fun Modifier.mintGlow() = drawBehind {
    val center = Offset(size.width * .75f, 0f)
    val radius = size.width * 1.1f
    val mint = Color(0xFFD0FAEB)
    scale(1f, 180.dp.toPx() / radius, center) {
        drawCircle(Brush.radialGradient(listOf(mint, mint.copy(alpha = 0f)), center, radius), radius, center)
    }
}
