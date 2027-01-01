package com.usmanzade.timetable.work

import com.usmanzade.timetable.data.ChangeType
import com.usmanzade.timetable.data.Lesson
import java.time.format.DateTimeFormatter

data class Change(val type: ChangeType, val lesson: Lesson, val detail: String)

object ChangeDiff {
    private const val EDUCATOR_WEIGHT = 2
    private const val LOCATION_WEIGHT = 1
    private const val EMPTY_VALUE = "—"
    private val clock = DateTimeFormatter.ofPattern("HH:mm")
    private val spaces = Regex("\\s+")

    private class Pairing(old: List<Lesson>, new: List<Lesson>) {
        val old = old.toMutableList()
        val new = new.toMutableList()

        fun take(same: (Lesson, Lesson) -> Boolean): List<Pair<Lesson, Lesson>> {
            val ranked = old.flatMap { a -> new.filter { same(a, it) }.map { a to it } }
                .sortedByDescending { (a, b) -> similarity(a, b) }
            return ranked.filter { (a, b) ->
                val free = old.any { it === a } && new.any { it === b }
                if (free) {
                    old.removeAll { it === a }
                    new.removeAll { it === b }
                }
                free
            }
        }
    }

    fun diff(old: List<Lesson>, new: List<Lesson>): List<Change> {
        val oldByDate = old.groupBy { it.date }
        val newByDate = new.groupBy { it.date }
        return (oldByDate.keys + newByDate.keys).sorted().flatMap { date ->
            diffDay(oldByDate[date].orEmpty(), newByDate[date].orEmpty())
        }
    }

    private fun diffDay(old: List<Lesson>, new: List<Lesson>): List<Change> = buildList {
        val pairing = Pairing(old, new)
        pairing.take { a, b -> a == b }
        pairing.take { a, b -> a.subject == b.subject && a.start == b.start && a.end == b.end }
            .forEach { (a, b) -> addAll(fieldChanges(a, b)) }
        pairing.take { a, b -> a.subject == b.subject }.forEach { (a, b) ->
            add(Change(ChangeType.TIME, b, "${timeRange(a)} → ${timeRange(b)}"))
            addAll(fieldChanges(a, b))
        }
        pairing.old.filterNot { it.cancelled }.forEach { add(Change(ChangeType.REMOVED, it, timeRange(it))) }
        pairing.new.filterNot { it.cancelled }.forEach { add(Change(ChangeType.ADDED, it, timeRange(it))) }
    }

    private fun fieldChanges(a: Lesson, b: Lesson): List<Change> = buildList {
        if (!a.cancelled && b.cancelled) add(Change(ChangeType.CANCELLED, b, timeRange(b)))
        if (b.locations.isNotBlank() && places(a) != places(b)) {
            add(Change(ChangeType.LOCATION, b, transition(a.locations, b.locations)))
        }
        if (b.educators.isNotBlank() && people(a) != people(b)) {
            add(Change(ChangeType.EDUCATOR, b, transition(a.educators, b.educators)))
        }
    }

    private fun similarity(a: Lesson, b: Lesson): Int =
        (if (people(a) == people(b)) EDUCATOR_WEIGHT else 0) + (if (places(a) == places(b)) LOCATION_WEIGHT else 0)

    private fun people(lesson: Lesson): Set<String> = parts(lesson.educators) { it.substringBefore(',') }

    private fun places(lesson: Lesson): Set<String> = parts(lesson.locations) { it }

    private fun parts(text: String, essence: (String) -> String): Set<String> =
        text.split(';').map { essence(it).replace(spaces, " ").trim() }.filter { it.isNotEmpty() }.toSet()

    private fun timeRange(lesson: Lesson) = "${lesson.startDt.format(clock)}–${lesson.endDt.format(clock)}"

    private fun transition(from: String, to: String) = "${from.ifBlank { EMPTY_VALUE }} → $to"
}
