package com.usmanzade.timetable.data

import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReminderPlanTest {
    private val first = lesson(subject = "Алгебра", start = "09:30", end = "11:05")
    private val parallel = first.copy(subject = "Английский")
    private val second = lesson(subject = "Геометрия", start = "11:15", end = "12:50")
    private val day = listOf(second, first, parallel)

    private fun at(time: String) = LocalDateTime.parse("${MONDAY}T$time:00")

    @Test
    fun parallelLessonsShareOneReminder() {
        assertEquals(Reminder(at("09:20"), listOf(first, parallel)), ReminderPlan.next(day, at("08:00"), 10))
    }

    @Test
    fun passedReminderIsNotRepeated() {
        assertEquals(at("11:05"), ReminderPlan.next(day, at("09:20"), 10)?.at)
        assertNull(ReminderPlan.next(day, at("11:05"), 10))
    }

    @Test
    fun cancelledLessonIsNotReminded() {
        assertNull(ReminderPlan.next(listOf(first.copy(cancelled = true)), at("08:00"), 10))
    }

    @Test
    fun lateAlarmStillShowsOnlyFutureLesson() {
        assertEquals(listOf(first, parallel), ReminderPlan.due(day, at("09:27"), 10))
        assertEquals(emptyList(), ReminderPlan.due(day, at("09:30"), 10))
    }

    @Test
    fun quietHoursCrossMidnight() {
        val night = QuietHours(from = 23, to = 7)
        assertTrue(night.contains(LocalTime.of(23, 0)))
        assertTrue(night.contains(LocalTime.of(6, 59)))
        assertFalse(night.contains(LocalTime.of(7, 0)))
        assertFalse(QuietHours(from = 8, to = 8).contains(LocalTime.of(8, 0)))
    }
}
