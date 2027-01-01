package com.usmanzade.timetable.data

import com.usmanzade.timetable.Tr
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleTextTest {
    private val monday = LocalDate.parse(MONDAY)
    private val algebra = lesson(locations = "ауд. 310")

    private fun textOf(vararg dates: LocalDate) =
        ScheduleText.of("26.Б07-мкн", dates.toList(), { if (it == monday) listOf(algebra) else emptyList() }, Tr(ru = true))

    @Test
    fun dayListsLessonsWithPlace() {
        assertEquals(
            "26.Б07-мкн\n\nПонедельник, 30 ноября\n11:15–12:45 · Алгебра. Часть 1, лекция · ауд. 310",
            textOf(monday),
        )
    }

    @Test
    fun freeDayIsSpelledOut() {
        assertEquals("26.Б07-мкн\n\nВторник, 1 декабря\nЗанятий нет", textOf(monday.plusDays(1)))
    }

    @Test
    fun weekSkipsFreeDays() {
        assertEquals(textOf(monday), textOf(monday, monday.plusDays(1)))
    }

    @Test
    fun freeWeekIsSpelledOut() {
        assertEquals("26.Б07-мкн\n\nНа этой неделе занятий нет", textOf(monday.plusDays(1), monday.plusDays(2)))
    }
}
