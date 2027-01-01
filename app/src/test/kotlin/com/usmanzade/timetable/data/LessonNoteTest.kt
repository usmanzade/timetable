package com.usmanzade.timetable.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LessonNoteTest {
    private val group = Subject(Subject.Kind.GROUP, "1", "26.Б01")
    private val today = lesson()
    private val nextWeek = lesson(subject = "Алгебра. Часть 1, семинар", date = "2026-12-07")
    private val note = LessonNote(group.key, today.title, today.start, "Задачи 1–5", due = "2026-12-07")

    @Test
    fun noteBelongsToItsLessonAndIsDueAtAnother() {
        assertTrue(note.isAbout(group, today))
        assertFalse(note.isAbout(group, nextWeek))
        assertTrue(note.isDueAt(group, nextWeek))
        assertFalse(note.copy(done = true).isDueAt(group, nextWeek))
    }

    @Test
    fun nextClassOfTheSameSubjectIsFound() {
        val lessons = listOf(nextWeek, today, lesson(subject = "История, лекция", date = "2026-12-01"))
        assertEquals(LocalDate.parse("2026-12-07"), Notes.nextClassDate(today, lessons))
        assertNull(Notes.nextClassDate(nextWeek, lessons))
    }

    @Test
    fun urgentNotesGoFirstAndDoneGoLast() {
        val free = note.copy(text = "Без срока", due = null)
        val urgent = note.copy(due = "2026-12-01")
        val done = urgent.copy(done = true)
        assertEquals(listOf(urgent, note, free, done), Notes.sorted(listOf(done, free, note, urgent)))
    }
}
