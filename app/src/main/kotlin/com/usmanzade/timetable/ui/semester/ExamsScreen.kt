package com.usmanzade.timetable.ui.semester

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.usmanzade.timetable.data.Exams
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.dayTitle
import com.usmanzade.timetable.daysLeft
import com.usmanzade.timetable.ui.LocalTr
import java.time.LocalDate

@Composable
fun ExamsScreen(subject: Subject, bottomInset: Dp, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
    val tr = LocalTr.current
    val holder = rememberSemester(subject)
    val exams = remember(holder.lessons) { Exams.upcoming(holder.lessons, SpbuTime.now()) }
    SubjectPage(title = tr("Сессия", "Exams"), subtitle = subject.displayName, onClose = onClose) {
        LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset + 12.dp)) {
            item { SemesterStatus(holder) }
            if (exams.isEmpty() && !holder.loading) {
                item { PageHint(tr("Экзаменов и зачётов до конца семестра не видно. Это не повод не готовиться.", "No exams or credits in sight this semester. Not a reason to relax.")) }
            }
            items(exams) { exam ->
                SemesterLessonCard(
                    lesson = exam,
                    note = "${tr.daysLeft(exam.date, SpbuTime.today())} · ${tr.dayTitle(exam.date)}",
                    onClick = { onPick(exam.date) },
                )
            }
        }
    }
}
