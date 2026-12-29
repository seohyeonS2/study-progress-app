package com.studyprogress.app.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.studyprogress.domain.dayTitle
import com.studyprogress.domain.monthTitle
import com.studyprogress.domain.weekOf
import com.studyprogress.domain.weekTitle
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private val SWIPE_DISTANCE = 48.dp

enum class Period(val label: String) {
    DAY("날"),
    WEEK("주"),
    MONTH("달");

    fun title(date: LocalDate) = when (this) {
        DAY -> dayTitle(date)
        WEEK -> weekTitle(date)
        MONTH -> monthTitle(YearMonth.from(date))
    }

    fun move(date: LocalDate, steps: Long): LocalDate = when (this) {
        DAY -> date.plusDays(steps)
        WEEK -> date.plusWeeks(steps)
        MONTH -> date.plusMonths(steps)
    }

    fun contains(date: LocalDate, other: LocalDate) = when (this) {
        DAY -> date == other
        WEEK -> other in weekOf(date)
        MONTH -> YearMonth.from(date) == YearMonth.from(other)
    }
}

@Composable
fun DateControls(period: Period, date: LocalDate, today: LocalDate, onChange: (LocalDate) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!period.contains(date, today)) {
            Text(
                "오늘",
                Modifier.press { onChange(today) }.padding(horizontal = 6.dp, vertical = 6.dp),
                style = Type.smallStrong,
                color = Palette.mint,
            )
        }
        Arrow(Icons.PREVIOUS, "이전 ${period.label}") { onChange(period.move(date, -1)) }
        Arrow(Icons.NEXT, "다음 ${period.label}") { onChange(period.move(date, 1)) }
    }
}

@Composable
private fun Arrow(icon: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).press(onClick = onClick).semantics { contentDescription = label },
        Alignment.Center,
    ) {
        StrokeIcon(icon, 20.dp)
    }
}

/** Calls [onSwipe] with 1 for a swipe to the left (forward in time) and -1 for one to the right. */
@Composable
fun Modifier.dateSwipe(onSwipe: (Long) -> Unit): Modifier {
    val current by rememberUpdatedState(onSwipe)
    return pointerInput(Unit) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onDragEnd = { if (abs(distance) >= SWIPE_DISTANCE.toPx()) current(if (distance < 0) 1 else -1) },
        ) { _, amount -> distance += amount }
    }
}
