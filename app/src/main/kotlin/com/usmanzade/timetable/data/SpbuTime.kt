package com.usmanzade.timetable.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object SpbuTime {
    private val zone: ZoneId = ZoneId.of("Europe/Moscow")

    fun today(): LocalDate = LocalDate.now(zone)
    fun now(): LocalDateTime = LocalDateTime.now(zone)
}

fun LocalDate.weekMonday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
