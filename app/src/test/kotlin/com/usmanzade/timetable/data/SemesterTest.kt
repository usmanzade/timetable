package com.usmanzade.timetable.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SemesterTest {
    private val firstWeek = LocalDate.parse("2026-09-02")
    private val autumn = Semester.of(firstWeek)

    @Test
    fun `january belongs to the autumn semester`() {
        assertEquals(autumn, Semester.of(LocalDate.parse("2027-01-15")))
    }

    @Test
    fun `february opens a new semester`() {
        assertEquals(LocalDate.parse("2027-02-01"), Semester.of(LocalDate.parse("2027-05-09")).start)
    }

    @Test
    fun `parity follows the chosen starting point`() {
        val secondWeek = firstWeek.plusWeeks(1)
        assertFalse(autumn.isEvenWeek(firstWeek, WeekParity.FIRST_ODD))
        assertTrue(autumn.isEvenWeek(secondWeek, WeekParity.FIRST_ODD))
        assertTrue(autumn.isEvenWeek(firstWeek, WeekParity.FIRST_EVEN))
    }

    @Test
    fun `remaining weeks start from the current monday`() {
        val mondays = autumn.mondaysFrom(LocalDate.parse("2027-01-20"))
        assertEquals(listOf("2027-01-18", "2027-01-25"), mondays.map { it.toString() })
    }
}
