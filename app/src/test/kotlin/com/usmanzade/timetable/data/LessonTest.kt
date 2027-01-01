package com.usmanzade.timetable.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LessonTest {
    @Test
    fun typeIsSeparatedFromTitle() {
        val lesson = lesson(subject = "Русский язык как иностранный, сам. работа в присутствии преподавателя")
        assertEquals("Русский язык как иностранный", lesson.title)
        assertEquals("сам. работа в присутствии преподавателя", lesson.type)
    }

    @Test
    fun commaInsideTitleIsNotAType() {
        val lesson = lesson(subject = "Государство, право")
        assertEquals("Государство, право", lesson.title)
        assertNull(lesson.type)
        assertEquals(LessonCategory.OTHER, lesson.category)
    }

    @Test
    fun resitIsStillACredit() = assertEquals(LessonCategory.CREDIT, lesson(subject = "Логика, зачёт (пересдача)").category)

    @Test
    fun sundayBelongsToThePreviousMonday() {
        assertEquals(LocalDate.parse("2026-12-28"), LocalDate.parse("2027-01-03").weekMonday())
        assertEquals(LocalDate.parse("2027-01-04"), LocalDate.parse("2027-01-04").weekMonday())
    }
}
