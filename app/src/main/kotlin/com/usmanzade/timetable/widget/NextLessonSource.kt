package com.usmanzade.timetable.widget

import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.Agenda
import com.usmanzade.timetable.data.NextLesson
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.data.weekMonday

private const val NEXT_LESSON_WEEKS = 2

fun nextLesson(): NextLesson? {
    val subject = Graph.settings.activeSubject() ?: return null
    val now = SpbuTime.now()
    val monday = now.toLocalDate().weekMonday()
    val lessons = List(NEXT_LESSON_WEEKS) { Graph.repo.cached(subject, monday.plusWeeks(it.toLong())).orEmpty() }.flatten()
    return Agenda.next(lessons, now)
}
