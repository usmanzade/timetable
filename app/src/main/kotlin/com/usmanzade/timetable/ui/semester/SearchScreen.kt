package com.usmanzade.timetable.ui.semester

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.usmanzade.timetable.data.LessonSearch
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.dayTitle
import com.usmanzade.timetable.ui.LocalTr
import top.yukonga.miuix.kmp.basic.TextField
import java.time.LocalDate

@Composable
fun SearchScreen(subject: Subject, bottomInset: Dp, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
    val tr = LocalTr.current
    val holder = rememberSemester(subject)
    val query = rememberTextFieldState()
    val found by remember(holder) { derivedStateOf { LessonSearch.find(holder.lessons, query.text.toString()) } }
    val tooShort = query.text.trim().length < LessonSearch.MIN_QUERY_LENGTH

    SubjectPage(title = tr("Поиск по расписанию", "Search timetable"), subtitle = subject.displayName, onClose = onClose) {
        TextField(
            state = query,
            label = tr("Предмет, аудитория или преподаватель", "Subject, room or educator"),
            useLabelAsPlaceholder = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        )
        LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(bottom = bottomInset + 12.dp)) {
            item { SemesterStatus(holder) }
            if (tooShort) {
                item { PageHint(tr("Ищем по занятиям до конца семестра. Нужны хотя бы 2 буквы.", "Searches classes until the end of the semester. Type at least 2 letters.")) }
            } else if (found.isEmpty() && !holder.loading) {
                item { PageHint(tr("Ничего не найдено", "Nothing found")) }
            }
            items(found) { lesson ->
                SemesterLessonCard(lesson = lesson, note = tr.dayTitle(lesson.date), onClick = { onPick(lesson.date) })
            }
        }
    }
}
