package com.studyprogress.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.studyprogress.domain.Subject
import kotlinx.coroutines.launch

val SCREEN_MARGIN = 20.dp

/** First page is every subject. */
val SUBJECT_PAGES: List<Subject?> = listOf(null) + Subject.entries

/**
 * Pages slide edge to edge although the screen has side margins.
 * [viewport] is the visible height of the screen content: short lists fill it so the empty space swipes too.
 */
@Composable
fun TabPages(pager: PagerState, viewport: Dp, page: @Composable ColumnScope.(Int) -> Unit) {
    var top by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    HorizontalPager(
        pager,
        Modifier
            .onPlaced { top = with(density) { it.positionInParent().y.toDp() } }
            .bleed(SCREEN_MARGIN)
            .heightIn(min = (viewport - top).coerceAtLeast(0.dp)),
        contentPadding = PaddingValues(horizontal = SCREEN_MARGIN),
        pageSpacing = SCREEN_MARGIN * 2,
        verticalAlignment = Alignment.Top,
    ) { index -> Column(Modifier.fillMaxWidth()) { page(index) } }
}

private fun Modifier.bleed(margin: Dp) = layout { measurable, constraints ->
    val extra = margin.roundToPx()
    val width = constraints.maxWidth + extra * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

/** Pages between tabs; fractional while a swipe is under way. */
val PagerState.position: Float
    get() = (currentPage + currentPageOffsetFraction).coerceIn(0f, (pageCount - 1).toFloat())

@Composable
fun PagerTabs(labels: List<String>, pager: PagerState) {
    val scope = rememberCoroutineScope()
    Tabs(labels, pager.currentPage, position = { pager.position }) { scope.launch { pager.animateScrollToPage(it) } }
}

@Composable
fun SubjectTabs(pager: PagerState) {
    val scope = rememberCoroutineScope()
    val colors = SUBJECT_PAGES.map { it?.accent ?: Palette.ink }
    Row(
        Modifier.fillMaxWidth().drawBehind {
            val position = pager.position
            val from = position.toInt()
            val gap = 5.dp.toPx()
            val tab = (size.width - gap * colors.lastIndex) / colors.size
            val left = position * (tab + gap)
            val y = size.height - 1.dp.toPx()
            drawLine(
                lerp(colors[from], colors[(from + 1).coerceAtMost(colors.lastIndex)], position - from),
                Offset(left + 7.dp.toPx(), y),
                Offset(left + tab - 7.dp.toPx(), y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        },
        Arrangement.spacedBy(5.dp),
    ) {
        SUBJECT_PAGES.forEachIndexed { index, subject ->
            val on = index == pager.currentPage
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .pick(on) { scope.launch { pager.animateScrollToPage(index) } },
                Alignment.Center,
            ) {
                Text(
                    subject?.label ?: "전체",
                    style = Type.smallStrong,
                    color = if (on) colors[index] else Palette.muted,
                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                )
            }
        }
    }
}
