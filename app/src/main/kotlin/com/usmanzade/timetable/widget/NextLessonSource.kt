package com.usmanzade.timetable.widget

import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.Agenda
import com.usmanzade.timetable.data.NextLesson
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.data.weekMonday
import java.time.LocalDate

object NextLessonSource {
    private fun weeks(): List<LocalDate> = SpbuTime.today().weekMonday().let { listOf(it, it.plusWeeks(1)) }

    fun find(): NextLesson? {
        val subject = Graph.settings.activeSubject() ?: return null
        val lessons = weeks().flatMap { Graph.repo.cached(subject, it).orEmpty() }
        return Agenda.next(lessons, SpbuTime.now())
    }

    fun isLoaded(): Boolean {
        val subject = Graph.settings.activeSubject() ?: return false
        return weeks().all { Graph.repo.cached(subject, it) != null }
    }

    fun staleWeeks(): List<WidgetWeek> {
        val subject = Graph.settings.activeSubject() ?: return emptyList()
        return weeks().filter { WidgetData.isStale(subject, it) }.map { WidgetWeek(subject, it) }
    }
}
