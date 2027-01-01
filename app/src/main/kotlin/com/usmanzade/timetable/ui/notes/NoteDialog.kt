package com.usmanzade.timetable.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.LessonNote
import com.usmanzade.timetable.data.Notes
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.dayTitle
import com.usmanzade.timetable.ui.LocalTr
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDate

private const val MAX_LINES = 6

@Composable
fun NoteDialog(show: Boolean, subject: Subject, lesson: Lesson?, onDismiss: () -> Unit) {
    val tr = LocalTr.current
    OverlayDialog(
        show = show && lesson != null,
        title = tr("Заметка", "Note"),
        summary = lesson?.title,
        onDismissRequest = onDismiss,
    ) {
        if (lesson != null) NoteForm(subject, lesson, onDismiss)
    }
}

@Composable
private fun NoteForm(subject: Subject, lesson: Lesson, onDone: () -> Unit) {
    val tr = LocalTr.current
    val settings = Graph.settings
    val existing = remember(subject.key, lesson) { settings.notes.value.firstOrNull { it.isAbout(subject, lesson) } }
    val text = remember(subject.key, lesson) { TextFieldState(existing?.text.orEmpty()) }
    val nextDate by produceState<LocalDate?>(null, subject.key, lesson) {
        value = Notes.nextClassDate(lesson, Graph.repo.remainingLessons(subject))
    }
    var due by remember(subject.key, lesson) { mutableStateOf(existing?.dueDate) }
    val deadlines = listOfNotNull(
        null to tr("Без срока", "No date"),
        lesson.date to tr("К этой", "This class"),
        nextDate?.let { it to tr("К следующей", "Next class") },
    ).let { known ->
        if (known.any { it.first == due }) known else known + (due to tr("Прежний срок", "Same date"))
    }

    Column(Modifier.fillMaxWidth()) {
        TextField(
            state = text,
            label = tr("Домашнее задание, вопрос, шпаргалка совести", "Homework, a question, a reminder"),
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = MAX_LINES),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        )
        Spacer(Modifier.height(12.dp))
        TabRowWithContour(
            tabs = deadlines.map { it.second },
            selectedTabIndex = deadlines.indexOfFirst { it.first == due },
            onTabSelected = { due = deadlines[it].first },
            modifier = Modifier.fillMaxWidth(),
        )
        due?.let {
            Spacer(Modifier.height(6.dp))
            Text(
                tr("Сделать к: ${tr.dayTitle(it)}", "Due: ${tr.dayTitle(it)}"),
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onDone, modifier = Modifier.weight(1f)) {
                Text(tr("Отмена", "Cancel"), color = MiuixTheme.colorScheme.onSurface)
            }
            Button(
                onClick = {
                    settings.saveNote(
                        LessonNote(
                            subjectKey = subject.key,
                            lessonTitle = lesson.title,
                            lessonStart = lesson.start,
                            text = text.text.toString().trim(),
                            due = due?.toString(),
                            done = existing?.done ?: false,
                        ),
                    )
                    onDone()
                },
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.weight(1f),
            ) { Text(tr("Сохранить", "Save"), color = MiuixTheme.colorScheme.onPrimary) }
        }
    }
}
