package com.usmanzade.timetable.data

import java.time.LocalDateTime

object Exams {
    private val categories = setOf(LessonCategory.EXAM, LessonCategory.CREDIT)

    fun upcoming(lessons: List<Lesson>, now: LocalDateTime): List<Lesson> =
        lessons.filter { it.category in categories && !it.cancelled && it.endDt > now }.sortedBy { it.startDt }
}
