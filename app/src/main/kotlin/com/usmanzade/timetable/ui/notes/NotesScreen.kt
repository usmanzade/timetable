package com.usmanzade.timetable.ui.notes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.LessonNote
import com.usmanzade.timetable.data.Notes
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.dayTitle
import com.usmanzade.timetable.daysLeft
import com.usmanzade.timetable.ui.Chip
import com.usmanzade.timetable.ui.LocalTr
import com.usmanzade.timetable.ui.Orange
import com.usmanzade.timetable.ui.Red
import com.usmanzade.timetable.ui.semester.PageHint
import com.usmanzade.timetable.ui.semester.SubjectPage
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun NotesScreen(bottomInset: Dp, onClose: () -> Unit, onOpen: (LessonNote) -> Unit) {
    val tr = LocalTr.current
    val settings = Graph.settings
    val saved by settings.notes.collectAsState()
    val notes = remember(saved) { Notes.sorted(saved) }
    SubjectPage(title = tr("Заметки и дедлайны", "Notes and deadlines"), subtitle = "", onClose = onClose) {
        LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset + 12.dp)) {
            if (notes.isEmpty()) {
                item { PageHint(tr("Откройте занятие и добавьте заметку: домашнее задание само себя не вспомнит.", "Open a class and add a note: homework won't remember itself.")) }
            }
            items(notes, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    onOpen = { onOpen(note) },
                    onToggle = { settings.saveNote(note.copy(done = !note.done)) },
                    onDelete = { settings.deleteNote(note.id) },
                )
            }
        }
    }
}

@Composable
private fun NoteCard(note: LessonNote, onOpen: () -> Unit, onToggle: () -> Unit, onDelete: () -> Unit) {
    val tr = LocalTr.current
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(start = 16.dp, top = 12.dp, end = 6.dp, bottom = 12.dp),
        showIndication = true,
        onClick = onOpen,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                state = ToggleableState(note.done),
                onClick = onToggle,
                modifier = Modifier.semantics { contentDescription = tr("Сделано", "Done") },
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    text = note.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (note.done) TextDecoration.LineThrough else null,
                    color = if (note.done) colors.onSurfaceVariantSummary else colors.onSurface,
                )
                Text(
                    text = "${note.lessonTitle} · ${tr.dayTitle(note.lessonDate)}",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                if (!note.done) DeadlineChip(note)
            }
            IconButton(onClick = onDelete) {
                Icon(MiuixIcons.Delete, contentDescription = tr("Удалить", "Delete"), tint = colors.onSurfaceVariantSummary)
            }
        }
    }
}

@Composable
private fun DeadlineChip(note: LessonNote) {
    val tr = LocalTr.current
    val due = note.dueDate ?: return
    val today = SpbuTime.today()
    if (due < today) Chip(tr("Просрочено", "Overdue"), Red) else Chip(tr.daysLeft(due, today), Orange)
}
