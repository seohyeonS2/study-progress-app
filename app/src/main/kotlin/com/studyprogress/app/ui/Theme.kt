package com.studyprogress.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.studyprogress.app.R
import com.studyprogress.domain.Subject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object Palette {
    val ink = Color(0xFF20252B)
    val muted = Color(0xFF707981)
    val line = Color(0xFFE9ECEF)
    val soft = Color(0xFFF5F6F7)
    val mint = Color(0xFF008767)
    val green = Color(0xFF06BE8B)
    val pale = Color(0xFFE5F7F0)
    val doneText = Color(0xFF9CA4AE)
    val planned = Color(0xFF939BA3).copy(alpha = .14f)
    val overdue get() = Subject.KOREAN.accent
}

val Subject.accent: Color
    get() = when (this) {
        Subject.KOREAN -> Color(0xFFE12062)
        Subject.MATH -> Color(0xFF155BFA)
        Subject.ENGLISH -> Color(0xFF008663)
        Subject.SCIENCE -> Color(0xFFD35400)
    }

/** Outer edge, middle and centre of a clover leaf. */
val Subject.pastel: List<Color>
    get() = when (this) {
        Subject.KOREAN -> listOf(Color(0xFFFFE0B8), Color(0xFFFF87B3), Color(0xFFE12062))
        Subject.MATH -> listOf(Color(0xFFEBDBFF), Color(0xFF82BFFF), Color(0xFF6C74FF))
        Subject.ENGLISH -> listOf(Color(0xFFD1FFAC), Color(0xFF6CE9C6), Color(0xFF00B89C))
        Subject.SCIENCE -> listOf(Color(0xFFFFF4AA), Color(0xFFFFB365), Color(0xFFF57133))
    }

/** CSS `color-mix(in srgb, this share, white)`; Compose's lerp would mix in Oklab. */
fun Color.mixWithWhite(share: Float) = Color(
    red = 1 - share * (1 - red),
    green = 1 - share * (1 - green),
    blue = 1 - share * (1 - blue),
)

/** CSS `linear-gradient(<angle>deg, ...)`, whose line length depends on the box size. */
fun cssLinearGradient(angle: Float, size: Size, vararg stops: Pair<Float, Color>): Brush {
    val radians = Math.toRadians(angle.toDouble())
    val direction = Offset(sin(radians).toFloat(), -cos(radians).toFloat())
    val half = (abs(size.width * direction.x) + abs(size.height * direction.y)) / 2
    val center = Offset(size.width / 2, size.height / 2)
    return Brush.linearGradient(*stops, start = center - direction * half, end = center + direction * half)
}

private val pretendard = FontFamily(
    Font(R.font.pretendard_medium, FontWeight.Medium),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
    Font(R.font.pretendard_bold, FontWeight.Bold),
    Font(R.font.pretendard_extrabold, FontWeight.ExtraBold),
)

object Type {
    val body = TextStyle(
        fontFamily = pretendard,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-.35).sp,
        fontFeatureSettings = "tnum",
        color = Palette.ink,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val title = body.copy(
        fontSize = 22.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-.8).sp,
    )
    val strong = body.copy(fontWeight = FontWeight.SemiBold)
    val small = body.copy(fontSize = 13.sp, color = Palette.muted)
    val smallStrong = small.copy(fontWeight = FontWeight.SemiBold)
}

@Composable
fun StudyTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Palette.mint,
        onSurface = Palette.ink,
        onSurfaceVariant = Palette.muted,
        outline = Palette.line,
        background = Color.White,
        surface = Color.White,
    )
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalTextStyle provides Type.body, content = content)
    }
}

/** The design dims pressed controls instead of showing a ripple. */
private fun Modifier.dimWhilePressed(action: Modifier.(MutableInteractionSource) -> Modifier) = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    alpha(if (pressed) .6f else 1f).action(interaction)
}

fun Modifier.press(enabled: Boolean = true, onClick: () -> Unit) = dimWhilePressed {
    clickable(it, indication = null, enabled, role = Role.Button, onClick = onClick)
}

fun Modifier.pick(selected: Boolean, role: Role = Role.Tab, onClick: () -> Unit) = dimWhilePressed {
    selectable(selected, it, indication = null, role = role, onClick = onClick)
}

fun Modifier.check(checked: Boolean, onChange: (Boolean) -> Unit) = dimWhilePressed {
    toggleable(checked, it, indication = null, role = Role.Checkbox, onValueChange = onChange)
}
