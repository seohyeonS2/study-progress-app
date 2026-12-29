package com.studyprogress.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role as ControlRole
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyprogress.domain.Role
import com.studyprogress.domain.Subject
import kotlinx.coroutines.launch

@Composable
fun RoleScreen(onStart: (Role) -> Unit) {
    var role by rememberSaveable { mutableStateOf(Role.STUDENT) }
    IntroColumn {
        Text("사용할 역할 선택", style = Type.title)
        Spacer(Modifier.height(32.dp))
        RoleCards(role) { role = it }
        PrimaryButton("시작하기") { onStart(role) }
    }
}

@Composable
fun ConnectScreen(connect: suspend (String) -> String?) {
    IntroColumn {
        Text("시트 주소 입력", style = Type.title)
        Text("Apps Script 웹 앱 배포 주소", Modifier.padding(top = 6.dp), style = Type.small)
        Spacer(Modifier.height(32.dp))
        UrlForm("", "연결하기", connect)
    }
}

@Composable
fun SettingsScreen(state: UiState, actions: StudyActions, onClose: () -> Unit) {
    IntroColumn(top = 32) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("설정", style = Type.title)
            Text("닫기", Modifier.press(onClick = onClose).padding(8.dp), style = Type.smallStrong, color = Palette.mint)
        }
        Spacer(Modifier.height(24.dp))
        Text("역할", style = Type.smallStrong)
        Spacer(Modifier.height(8.dp))
        RoleCards(state.study.role ?: Role.STUDENT, actions::chooseRole)
        Spacer(Modifier.height(28.dp))
        Text("시트 주소", style = Type.smallStrong)
        Spacer(Modifier.height(8.dp))
        UrlForm(state.study.url.orEmpty(), "저장", actions::connect)
        val skipped = state.study.data.skippedRows
        if (skipped.isNotEmpty()) {
            Spacer(Modifier.height(28.dp))
            Text("읽지 못한 행 ${skipped.size}개", style = Type.smallStrong)
            Text(
                skipped.joinToString(", ") + "\n날짜, 과목, 책 id, 제목, 숫자 칸 확인",
                Modifier.padding(top = 6.dp),
                style = Type.small.copy(lineHeight = 19.sp),
            )
        }
    }
}

@Composable
private fun IntroColumn(top: Int = 84, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = top.dp, end = 20.dp, bottom = 20.dp),
    ) { content() }
}

@Composable
private fun RoleCards(selected: Role, onSelect: (Role) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        RoleCard("할 일 체크", "학생", Subject.ENGLISH, -14f, Color(0xFFABEAD5), selected == Role.STUDENT, Modifier.weight(1f)) {
            onSelect(Role.STUDENT)
        }
        RoleCard("진도 확인", "보호자", Subject.MATH, 16f, Color(0xFFCBDCFF), selected == Role.GUARDIAN, Modifier.weight(1f)) {
            onSelect(Role.GUARDIAN)
        }
    }
}

@Composable
private fun RoleCard(
    hint: String,
    label: String,
    art: Subject,
    rotation: Float,
    border: Color,
    on: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(128.dp)
            .clip(shape)
            .background(Color.White)
            .border(if (on) 2.dp else 1.dp, if (on) Palette.mint else border, shape)
            .pick(on, ControlRole.RadioButton, onClick),
    ) {
        PastelClover(
            art,
            120.dp,
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 20.dp, y = 34.dp)
                .wrapContentSize(Alignment.BottomEnd, unbounded = true),
            rotation = rotation,
        )
        Column(Modifier.padding(17.dp)) {
            Text(hint, style = Type.small)
            Text(label, Modifier.padding(top = 6.dp), style = Type.body, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun UrlForm(initial: String, buttonLabel: String, connect: suspend (String) -> String?) {
    val input = rememberTextFieldState(initial)
    var message by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    BasicTextField(
        input,
        Modifier.fillMaxWidth().semantics { contentDescription = "시트 주소" },
        textStyle = Type.body,
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(Palette.mint),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
        decorator = { field ->
            Box(
                Modifier
                    .border(1.dp, Palette.line, RoundedCornerShape(14.dp))
                    .background(Color.White, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 15.dp),
            ) {
                if (input.text.isEmpty()) Text("https://script.google.com/…/exec", style = Type.body, color = Palette.doneText)
                field()
            }
        },
    )
    message?.let {
        Text(
            it,
            Modifier.padding(top = 8.dp),
            style = Type.small,
            color = if (failed) Subject.KOREAN.accent else Palette.mint,
        )
    }
    PrimaryButton(if (loading) "연결 중" else buttonLabel, enabled = !loading) {
        scope.launch {
            loading = true
            val error = try {
                connect(input.text.toString())
            } finally {
                loading = false
            }
            failed = error != null
            message = error ?: "저장 완료"
        }
    }
}

@Composable
private fun PrimaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .press(enabled = enabled, onClick = onClick)
            .background(Palette.mint, RoundedCornerShape(14.dp))
            .padding(vertical = 13.dp),
        Alignment.Center,
    ) {
        Text(label, style = Type.strong, color = Color.White)
    }
}
