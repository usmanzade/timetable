package com.usmanzade.timetable.data

import java.time.Duration
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AgendaTest {
    private val morning = lesson(subject = "Алгебра", start = "09:30", end = "11:05")
    private val evening = lesson(subject = "Геометрия", start = "15:25", end = "17:00")

    private fun at(time: String) = LocalDateTime.parse("${MONDAY}T$time:00")

    @Test
    fun `running lesson stays next until it ends`() {
        assertEquals(morning, Agenda.next(listOf(evening, morning), at("10:00"))?.lesson)
        assertEquals(evening, Agenda.next(listOf(evening, morning), at("11:05"))?.lesson)
        assertNull(Agenda.next(listOf(evening, morning), at("18:00")))
    }

    @Test
    fun `cancelled and all day lessons are never next`() {
        val lessons = listOf(morning.copy(cancelled = true), morning.copy(allDay = true), evening)
        assertEquals(evening, Agenda.next(lessons, at("08:00"))?.lesson)
    }

    @Test
    fun `parallel lessons are counted`() {
        val lessons = listOf(morning, morning.copy(subject = "Английский"), evening)
        assertEquals(1, Agenda.next(lessons, at("08:00"))?.parallel)
    }

    @Test
    fun `gap is measured from the latest end`() {
        val long = lesson(subject = "Практика", start = "09:30", end = "13:00")
        assertEquals(mapOf(evening to Duration.ofMinutes(145)), Agenda.gaps(listOf(morning, long, evening)))
    }

    @Test
    fun `short breaks are not gaps`() {
        assertEquals(emptyMap(), Agenda.gaps(listOf(morning, lesson(start = "11:15", end = "12:45"))))
    }
}
