package com.usmanzade.timetable.data

import kotlin.test.Test
import kotlin.test.assertEquals

class LessonSearchTest {
    private val algebra = lesson(subject = "Алгебра, лекция", locations = "ауд. 310", educators = "Семёнов А. А.")
    private val geometry = lesson(subject = "Геометрия, семинар", locations = "ауд. 105", date = "2026-11-29")
    private val lessons = listOf(algebra, geometry)

    @Test
    fun everyWordMustMatchSomewhere() {
        assertEquals(listOf(algebra), LessonSearch.find(lessons, "алгебра 310"))
        assertEquals(emptyList(), LessonSearch.find(lessons, "алгебра 105"))
    }

    @Test
    fun letterYoIsNotAnObstacle() {
        assertEquals(listOf(algebra), LessonSearch.find(lessons, "СЕМЕНОВ"))
    }

    @Test
    fun resultsGoInOrderAndShortQueriesAreIgnored() {
        assertEquals(listOf(geometry, algebra), LessonSearch.find(lessons, "ауд"))
        assertEquals(emptyList(), LessonSearch.find(lessons, " а "))
    }
}
