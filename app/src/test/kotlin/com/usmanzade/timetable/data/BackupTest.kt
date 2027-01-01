package com.usmanzade.timetable.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BackupTest {
    private val backup = Backup(
        format = Backup.FORMAT,
        favorites = listOf(Subject(Subject.Kind.GROUP, "474464", "26.Б07-мкн", "Моя")),
        active = "group_474464",
        theme = 2,
        monet = false,
        language = 1,
        calendarMode = CalendarMode.WEEK,
        weekParity = WeekParity.FIRST_ODD,
        customColors = true,
        typeColors = mapOf(LessonCategory.EXAM to -65536),
        notify = true,
        intervalMinutes = 60,
        enabledTypes = setOf(ChangeType.CANCELLED),
        reminderMinutes = 10,
        quietEnabled = true,
        quietFrom = 23,
        quietTo = 7,
        notes = listOf(LessonNote("group_474464", "Алгебра", "2026-11-30T11:15:00", "Задачи", "2026-12-07")),
    )

    @Test
    fun backupSurvivesRoundTrip() {
        assertEquals(backup, Backup.decode(backup.encode()))
    }

    @Test
    fun foreignFilesAreRejected() {
        listOf("", "{}", "[1, 2]", "не json").forEach { assertNull(Backup.decode(it)) }
    }

    @Test
    fun dangerousOrBrokenValuesAreRejected() {
        val subject = backup.favorites.single()
        listOf(
            backup.copy(favorites = listOf(subject.copy(id = "../../settings"))),
            backup.copy(favorites = listOf(subject.copy(id = ""))),
            backup.copy(theme = 9),
            backup.copy(intervalMinutes = 0),
            backup.copy(quietTo = 24),
            backup.copy(format = 2),
            backup.copy(notes = backup.notes.map { it.copy(due = "завтра") }),
        ).forEach { assertNull(Backup.decode(it.encode())) }
    }
}
