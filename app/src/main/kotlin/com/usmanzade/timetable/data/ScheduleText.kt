package com.usmanzade.timetable.data

import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.dayTitle
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object ScheduleText {
    private val clock = DateTimeFormatter.ofPattern("HH:mm")

    fun of(name: String, dates: List<LocalDate>, lessonsOn: (LocalDate) -> List<Lesson>, tr: Tr): String {
        val days = dates.map { it to lessonsOn(it) }.filter { (_, lessons) -> lessons.isNotEmpty() || dates.size == 1 }
        val body = days.joinToString("\n\n") { (date, lessons) -> day(date, lessons, tr) }
        return "$name\n\n${body.ifEmpty { tr("На этой неделе занятий нет", "No classes this week") }}"
    }

    private fun day(date: LocalDate, lessons: List<Lesson>, tr: Tr): String {
        val lines = lessons.map { line(it, tr) }.ifEmpty { listOf(tr("Занятий нет", "No classes")) }
        return (listOf(tr.dayTitle(date)) + lines).joinToString("\n")
    }

    private fun line(lesson: Lesson, tr: Tr): String {
        val time = if (lesson.allDay) {
            tr("Весь день", "All day")
        } else {
            "${lesson.startDt.format(clock)}–${lesson.endDt.format(clock)}"
        }
        val status = if (lesson.cancelled) tr("ОТМЕНЕНО", "CANCELLED") else null
        return listOfNotNull(time, status, lesson.subject, lesson.locations.ifBlank { null }).joinToString(" · ")
    }
}
