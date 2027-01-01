package com.usmanzade.timetable.data

import java.time.LocalDate
import java.time.Month
import java.time.temporal.ChronoUnit

enum class WeekParity { HIDDEN, FIRST_ODD, FIRST_EVEN }

data class Semester(val start: LocalDate, val end: LocalDate) {
    fun weekNumber(date: LocalDate): Int =
        ChronoUnit.WEEKS.between(start.weekMonday(), date.weekMonday()).toInt() + 1

    fun isEvenWeek(date: LocalDate, parity: WeekParity): Boolean =
        (weekNumber(date) % 2 == 0) == (parity == WeekParity.FIRST_ODD)

    fun mondaysFrom(date: LocalDate): List<LocalDate> =
        generateSequence(maxOf(date, start).weekMonday()) { it.plusWeeks(1) }.takeWhile { it <= end }.toList()

    companion object {
        fun of(date: LocalDate): Semester = when {
            date.month >= Month.SEPTEMBER -> autumn(date.year)
            date.month == Month.JANUARY -> autumn(date.year - 1)
            else -> Semester(LocalDate.of(date.year, Month.FEBRUARY, 1), LocalDate.of(date.year, Month.AUGUST, 31))
        }

        private fun autumn(year: Int) =
            Semester(LocalDate.of(year, Month.SEPTEMBER, 1), LocalDate.of(year + 1, Month.JANUARY, 31))
    }
}
