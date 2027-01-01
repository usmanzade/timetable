package com.usmanzade.timetable.data

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IcsCalendarTest {
    private val group = Subject(Subject.Kind.GROUP, "1", "26.Б01")
    private val createdAt = Instant.parse("2026-11-30T06:00:00Z")

    private fun calendarOf(vararg lessons: Lesson) = IcsCalendar.of(group, lessons.toList(), createdAt)

    private fun unfold(calendar: String) = calendar.replace("\r\n ", "")

    @Test
    fun moscowTimeBecomesUtc() {
        val calendar = calendarOf(lesson(start = "11:15", end = "12:45"))
        assertContains(calendar, "DTSTART:20261130T081500Z\r\n")
        assertContains(calendar, "DTEND:20261130T094500Z\r\n")
    }

    @Test
    fun specialCharactersAreEscaped() {
        assertContains(unfold(calendarOf(lesson(locations = "д. 29; 310, 311"))), "LOCATION:д. 29\\; 310\\, 311\r\n")
    }

    @Test
    fun longLinesAreFoldedByBytes() {
        val calendar = calendarOf(lesson(subject = "Очень длинное название предмета ".repeat(5)))
        assertTrue(calendar.split("\r\n").all { it.toByteArray().size <= 75 })
        assertContains(unfold(calendar), "SUMMARY:${"Очень длинное название предмета ".repeat(5)}")
    }

    @Test
    fun cancelledLessonsAreSkipped() {
        assertFalse(calendarOf(lesson(cancelled = true)).contains("VEVENT"))
    }

    @Test
    fun allDayLessonEndsOnTheNextDate() {
        val calendar = calendarOf(lesson().copy(allDay = true))
        assertContains(calendar, "DTSTART;VALUE=DATE:20261130")
        assertContains(calendar, "DTEND;VALUE=DATE:20261201")
    }

    @Test
    fun repeatedExportKeepsIdentifiers() {
        fun uid(calendar: String) = calendar.lines().single { it.startsWith("UID:") }
        assertEquals(uid(calendarOf(lesson())), uid(calendarOf(lesson())))
    }
}
