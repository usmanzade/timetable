package com.usmanzade.timetable.work

import com.usmanzade.timetable.data.ChangeType
import com.usmanzade.timetable.data.lesson
import kotlin.test.Test
import kotlin.test.assertEquals

class ChangeDiffTest {
    private fun types(changes: List<Change>) = changes.map { it.type }

    @Test
    fun sameScheduleInAnotherOrderIsNotAChange() {
        val first = lesson()
        val second = lesson(start = "13:40", end = "15:10")
        assertEquals(emptyList(), ChangeDiff.diff(listOf(first, second), listOf(second, first)))
    }

    @Test
    fun educatorOrderAndPositionAreNotAReplacement() {
        val old = lesson(educators = "Колчанов В. В., ассистент; Витенко Д. Д., доцент")
        val new = lesson(educators = "Витенко Д. Д., профессор; Колчанов В. В., ассистент")
        assertEquals(emptyList(), ChangeDiff.diff(listOf(old), listOf(new)))
    }

    @Test
    fun everyKindOfChangeIsDetected() {
        val old = lesson()
        assertEquals(listOf(ChangeType.ADDED), types(ChangeDiff.diff(emptyList(), listOf(old))))
        assertEquals(listOf(ChangeType.REMOVED), types(ChangeDiff.diff(listOf(old), emptyList())))
        assertEquals(listOf(ChangeType.CANCELLED), types(ChangeDiff.diff(listOf(old), listOf(old.copy(cancelled = true)))))
        assertEquals(listOf(ChangeType.LOCATION), types(ChangeDiff.diff(listOf(old), listOf(old.copy(locations = "405")))))
        assertEquals(listOf(ChangeType.EDUCATOR), types(ChangeDiff.diff(listOf(old), listOf(old.copy(educators = "Кузин И. В.")))))
        val moved = ChangeDiff.diff(listOf(old), listOf(lesson(start = "13:40", end = "15:10"))).single()
        assertEquals(ChangeType.TIME, moved.type)
        assertEquals("11:15–12:45 → 13:40–15:10", moved.detail)
    }

    @Test
    fun parallelGroupsAreNotMixedUp() {
        val harag = lesson(subject = "Английский язык, практическое занятие", educators = "Хараг Н. Б.", locations = "310")
        val zorina = harag.copy(educators = "Зорина М. В.", locations = "308")
        val changes = ChangeDiff.diff(
            listOf(harag, zorina),
            listOf(zorina.copy(locations = "203"), harag.copy(locations = "105")),
        )
        assertEquals(setOf("310 → 105", "308 → 203"), changes.map { it.detail }.toSet())
        assertEquals(setOf(ChangeType.LOCATION), types(changes).toSet())
    }

    @Test
    fun cancelledLessonMayDisappearSilently() {
        assertEquals(emptyList(), ChangeDiff.diff(listOf(lesson(cancelled = true)), emptyList()))
    }
}
