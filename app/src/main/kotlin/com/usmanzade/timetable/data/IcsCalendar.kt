package com.usmanzade.timetable.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

object IcsCalendar {
    private const val LINE_END = "\r\n"
    private const val MAX_LINE_BYTES = 75
    private const val PRODUCT = "-//usmanzade//Timetable//RU"
    private val utc = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    private val day = DateTimeFormatter.BASIC_ISO_DATE

    fun of(subject: Subject, lessons: List<Lesson>, createdAt: Instant): String {
        val events = lessons.filterNot { it.cancelled }.flatMap { event(subject, it, createdAt) }
        val lines = listOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:$PRODUCT",
            "CALSCALE:GREGORIAN",
            "METHOD:PUBLISH",
            "X-WR-CALNAME:${escape(subject.displayName)}",
        ) + events + "END:VCALENDAR"
        return lines.joinToString("") { fold(it) + LINE_END }
    }

    private fun event(subject: Subject, lesson: Lesson, createdAt: Instant): List<String> = buildList {
        add("BEGIN:VEVENT")
        add("UID:${uid(subject, lesson)}")
        add("DTSTAMP:${utc.format(createdAt)}")
        if (lesson.allDay) {
            add("DTSTART;VALUE=DATE:${date(lesson.date)}")
            add("DTEND;VALUE=DATE:${date(lesson.endDt.toLocalDate().plusDays(1))}")
        } else {
            add("DTSTART:${moment(lesson.startDt)}")
            add("DTEND:${moment(lesson.endDt)}")
        }
        add("SUMMARY:${escape(lesson.subject)}")
        if (lesson.locations.isNotBlank()) add("LOCATION:${escape(lesson.locations)}")
        if (lesson.educators.isNotBlank()) add("DESCRIPTION:${escape(lesson.educators)}")
        add("END:VEVENT")
    }

    private fun uid(subject: Subject, lesson: Lesson): String {
        val identity = listOf(subject.key, lesson.subject, lesson.start, lesson.locations, lesson.educators).joinToString("|")
        return "${UUID.nameUUIDFromBytes(identity.toByteArray())}@timetable"
    }

    private fun date(date: LocalDate): String = date.format(day)

    private fun moment(time: LocalDateTime): String = utc.format(SpbuTime.instantOf(time))

    private fun escape(text: String): String = text
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r", "")
        .replace("\n", "\\n")

    private fun fold(line: String): String = buildString {
        var bytes = 0
        line.codePoints().forEach { codePoint ->
            val symbol = String(Character.toChars(codePoint))
            val size = symbol.toByteArray().size
            if (bytes + size > MAX_LINE_BYTES) {
                append(LINE_END).append(' ')
                bytes = 1
            }
            append(symbol)
            bytes += size
        }
    }
}
