package com.usmanzade.timetable.ui.schedule

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.data.weekMonday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

@Stable
class ScheduleHolder(private val subject: Subject) {
    private val weeks = mutableStateMapOf<LocalDate, Map<LocalDate, List<Lesson>>>()
    private var activeRequests by mutableIntStateOf(0)

    val loading: Boolean get() = activeRequests > 0
    var offline by mutableStateOf(false)
        private set

    fun lessonsOn(date: LocalDate): List<Lesson> = weeks[date.weekMonday()]?.get(date).orEmpty()

    fun lessonsFrom(date: LocalDate): List<Lesson> =
        weeks.values.flatMap { week -> week.filterKeys { it >= date }.values.flatten() }

    fun countOn(date: LocalDate): Int = lessonsOn(date).count { !it.cancelled }

    fun isLoaded(date: LocalDate): Boolean = weeks.containsKey(date.weekMonday())

    suspend fun ensure(mondays: List<LocalDate>, force: Boolean = false) {
        val repo = Graph.repo
        val stale = withContext(Dispatchers.IO) {
            mondays.filterNot(weeks::containsKey).forEach { monday ->
                repo.cached(subject, monday)?.let { weeks[monday] = byDay(it) }
            }
            mondays.filter { force || repo.ageMillis(subject, it) > STALE_MS }
        }
        if (stale.isEmpty()) {
            offline = false
            return
        }
        activeRequests++
        try {
            repo.fetchWeeks(subject, stale).forEach { (monday, lessons) -> weeks[monday] = byDay(lessons) }
            offline = false
        } catch (_: IOException) {
            offline = true
        } finally {
            activeRequests--
        }
    }

    private companion object {
        const val STALE_MS = 15 * 60 * 1000L

        val dayOrder = compareByDescending<Lesson> { it.allDay }.thenBy { it.start }

        fun byDay(lessons: List<Lesson>): Map<LocalDate, List<Lesson>> = lessons.sortedWith(dayOrder).groupBy { it.date }
    }
}
