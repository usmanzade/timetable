package com.usmanzade.timetable.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usmanzade.timetable.countdown
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.NextLesson
import com.usmanzade.timetable.duration
import com.usmanzade.timetable.remaining
import com.usmanzade.timetable.ui.LocalTr
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private const val TINT_ALPHA = 0.12f
private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun NextLessonCard(next: NextLesson, now: LocalDateTime, onClick: (Lesson) -> Unit) {
    val tr = LocalTr.current
    val colors = MiuixTheme.colorScheme
    val lesson = next.lesson
    val running = lesson.isRunning(now)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        colors = CardDefaults.defaultColors(color = colors.primary.copy(alpha = TINT_ALPHA).compositeOver(colors.surfaceContainer)),
        showIndication = true,
        onClick = { onClick(lesson) },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (running) tr("Идёт сейчас", "In progress") else tr("Следующая пара", "Next class"),
                fontSize = 13.sp,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (running) tr.remaining(lesson.endDt, now) else tr.countdown(lesson.startDt, now),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                textAlign = TextAlign.End,
            )
        }
        Text(
            text = lesson.title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = listOfNotNull(
                "${lesson.startDt.format(CLOCK)}–${lesson.endDt.format(CLOCK)}",
                lesson.locations.ifBlank { null },
                next.parallel.takeIf { it > 0 }?.let { tr("и ещё $it в это время", "and $it more at this time") },
            ).joinToString(" · "),
            fontSize = 13.sp,
            color = colors.onSurfaceVariantSummary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
fun GapLabel(gap: Duration) {
    val tr = LocalTr.current
    Text(
        text = tr("Окно ${tr.duration(gap)}", "${tr.duration(gap)} break"),
        fontSize = 12.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    )
}
