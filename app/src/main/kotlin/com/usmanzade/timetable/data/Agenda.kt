package com.usmanzade.timetable.data

import java.time.Duration
import java.time.LocalDateTime

data class NextLesson(val lesson: Lesson, val parallel: Int)

object Agenda {
    private val MIN_GAP = Duration.ofMinutes(60)

    fun next(lessons: List<Lesson>, now: LocalDateTime): NextLesson? {
        val ahead = lessons.filter { !it.cancelled && !it.allDay && it.endDt > now }
        val first = ahead.minWithOrNull(compareBy(Lesson::startDt, Lesson::endDt)) ?: return null
        return NextLesson(first, parallel = ahead.count { it.start == first.start } - 1)
    }

    fun gaps(day: List<Lesson>): Map<Lesson, Duration> {
        val timed = day.filter { !it.cancelled && !it.allDay }.sortedBy { it.startDt }
        var busyUntil = timed.firstOrNull()?.startDt ?: return emptyMap()
        return buildMap {
            timed.forEach { lesson ->
                val gap = Duration.between(busyUntil, lesson.startDt)
                if (gap >= MIN_GAP) put(lesson, gap)
                busyUntil = maxOf(busyUntil, lesson.endDt)
            }
        }
    }
}
