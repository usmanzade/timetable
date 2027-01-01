package com.usmanzade.timetable.data

import java.time.LocalDateTime
import java.time.LocalTime

data class Reminder(val at: LocalDateTime, val lessons: List<Lesson>)

data class QuietHours(val from: Int, val to: Int) {
    fun contains(time: LocalTime): Boolean =
        if (from <= to) time.hour in from until to else time.hour >= from || time.hour < to
}

object ReminderPlan {
    fun next(lessons: List<Lesson>, after: LocalDateTime, leadMinutes: Int): Reminder? = lessons
        .filter { !it.cancelled && !it.allDay }
        .groupBy { it.startDt.minusMinutes(leadMinutes.toLong()) }
        .filterKeys { it > after }
        .minByOrNull { it.key }
        ?.let { (at, starting) -> Reminder(at, starting) }

    fun due(lessons: List<Lesson>, now: LocalDateTime, leadMinutes: Int): List<Lesson> {
        val soon = lessons.filter { !it.cancelled && !it.allDay }
            .filter { it.startDt > now && it.startDt <= now.plusMinutes(leadMinutes.toLong()) }
        val nearest = soon.minOfOrNull { it.startDt }
        return soon.filter { it.startDt == nearest }
    }
}
