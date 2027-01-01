package com.usmanzade.timetable.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object SpbuTime {
    private val zone: ZoneId = ZoneId.of("Europe/Moscow")

    fun today(): LocalDate = LocalDate.now(zone)
    fun now(): LocalDateTime = LocalDateTime.now(zone)
    fun instantOf(time: LocalDateTime): Instant = time.atZone(zone).toInstant()
}

private const val DAYS_IN_WEEK = 7

fun LocalDate.weekDays(): List<LocalDate> = List(DAYS_IN_WEEK) { weekMonday().plusDays(it.toLong()) }

fun LocalDate.weekMonday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
