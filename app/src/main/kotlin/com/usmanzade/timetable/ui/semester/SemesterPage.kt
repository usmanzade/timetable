package com.usmanzade.timetable.ui.semester

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.ui.Chip
import com.usmanzade.timetable.ui.LocalTr
import com.usmanzade.timetable.ui.categoryColor
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter

private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun SubjectPage(title: String, subtitle: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize()) {
        SmallTopAppBar(
            title = title,
            subtitle = subtitle,
            navigationIcon = {
                IconButton(onClick = onClose) {
                    Icon(MiuixIcons.Back, contentDescription = LocalTr.current("Назад", "Back"), tint = MiuixTheme.colorScheme.onSurface)
                }
            },
        )
        content()
    }
}

@Composable
fun rememberSemester(subject: Subject): SemesterHolder {
    val holder = remember(subject.key) { SemesterHolder(subject) }
    LaunchedEffect(holder) { holder.load() }
    return holder
}

@Composable
fun SemesterStatus(holder: SemesterHolder) {
    val tr = LocalTr.current
    when {
        holder.loading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
        }
        holder.incomplete -> PageHint(tr("Нет сети: показаны только сохранённые недели.", "Offline: only saved weeks are shown."))
    }
}

@Composable
fun PageHint(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
    )
}

@Composable
fun SemesterLessonCard(lesson: Lesson, note: String, onClick: () -> Unit) {
    val tr = LocalTr.current
    val colors = MiuixTheme.colorScheme
    val time = if (lesson.allDay) tr("Весь день", "All day") else "${lesson.startDt.format(CLOCK)}–${lesson.endDt.format(CLOCK)}"
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(16.dp),
        showIndication = true,
        onClick = onClick,
    ) {
        lesson.type?.let { Chip(it.replaceFirstChar { c -> c.uppercase() }, categoryColor(lesson.category)) }
        Text(lesson.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
        Text(note, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.primary)
        Text(
            text = listOf(time, lesson.locations).filter { it.isNotBlank() }.joinToString(" · "),
            fontSize = 13.sp,
            color = colors.onSurfaceVariantSummary,
        )
    }
}
