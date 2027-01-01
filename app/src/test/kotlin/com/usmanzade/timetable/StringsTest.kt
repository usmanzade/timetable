package com.usmanzade.timetable

import java.time.Duration
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class StringsTest {
    private val now = LocalDateTime.parse("2026-11-30T09:00:30")

    @Test
    fun `duration skips empty parts`() {
        assertEquals("1 ч 20 мин", Tr(ru = true).duration(Duration.ofMinutes(80)))
        assertEquals("2 h", Tr(ru = false).duration(Duration.ofHours(2)))
        assertEquals("0 мин", Tr(ru = true).duration(Duration.ZERO))
    }

    @Test
    fun `countdown rounds up and switches to date`() {
        val tr = Tr(ru = true)
        assertEquals("Через 15 мин", tr.countdown(LocalDateTime.parse("2026-11-30T09:15:00"), now))
        assertEquals("Среда, 2 декабря", tr.countdown(LocalDateTime.parse("2026-12-02T09:30:00"), now))
    }
}
