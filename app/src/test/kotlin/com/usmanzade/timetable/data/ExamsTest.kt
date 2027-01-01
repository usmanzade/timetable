package com.usmanzade.timetable.data

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ExamsTest {
    private val exam = lesson(subject = "Алгебра, экзамен", date = "2027-01-12")
    private val credit = lesson(subject = "История, зачёт", date = "2026-12-25")
    private val now = LocalDateTime.parse("2026-12-20T10:00:00")

    @Test
    fun onlyExamsAndCreditsAreListedInOrder() {
        assertEquals(listOf(credit, exam), Exams.upcoming(listOf(exam, lesson(date = "2026-12-28"), credit), now))
    }

    @Test
    fun pastAndCancelledAreHidden() {
        val past = exam.copy(start = "2026-12-01T10:00:00", end = "2026-12-01T12:00:00")
        assertEquals(emptyList(), Exams.upcoming(listOf(past, credit.copy(cancelled = true)), now))
    }
}
