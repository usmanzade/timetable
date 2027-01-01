package com.usmanzade.timetable

import com.usmanzade.timetable.data.ChangeType
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class Tr(val ru: Boolean) {
    operator fun invoke(ru: String, en: String): String = if (this.ru) ru else en
}

fun Tr.locale(): Locale = if (ru) Locale.forLanguageTag("ru") else Locale.ENGLISH

fun Tr.classCount(count: Int): String = when (count) {
    0 -> this("Занятий нет", "No classes")
    1 -> this("Занятий: 1", "1 class")
    else -> this("Занятий: $count", "$count classes")
}

fun Tr.dayTitle(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale())).replaceFirstChar { it.uppercase() }

fun Tr.duration(length: Duration): String {
    val hours = length.toHours()
    val minutes = length.toMinutes() % MINUTES_IN_HOUR
    return listOfNotNull(
        hours.takeIf { it > 0 }?.let { this("$it ч", "$it h") },
        minutes.takeIf { it > 0 || hours == 0L }?.let { this("$it мин", "$it min") },
    ).joinToString(" ")
}

fun Tr.countdown(start: LocalDateTime, now: LocalDateTime): String {
    val left = minutesUntil(start, now)
    return when {
        left.toHours() < HOURS_IN_DAY -> this("Через ${duration(left)}", "In ${duration(left)}")
        else -> dayTitle(start.toLocalDate())
    }
}

fun Tr.remaining(end: LocalDateTime, now: LocalDateTime): String =
    duration(minutesUntil(end, now)).let { this("До конца $it", "$it left") }

fun Tr.daysLeft(date: LocalDate, today: LocalDate): String = when (val days = ChronoUnit.DAYS.between(today, date)) {
    0L -> this("Сегодня", "Today")
    1L -> this("Завтра", "Tomorrow")
    else -> this("Через $days дн.", "In $days days")
}

private fun minutesUntil(moment: LocalDateTime, now: LocalDateTime): Duration =
    Duration.ofMinutes(Duration.between(now, moment).plusSeconds(ROUND_UP_SECONDS).toMinutes())

private const val MINUTES_IN_HOUR = 60L
private const val HOURS_IN_DAY = 24L
private const val ROUND_UP_SECONDS = 59L

fun ChangeType.label(t: Tr): String = when (this) {
    ChangeType.ADDED -> t("Новое занятие", "New class")
    ChangeType.REMOVED -> t("Занятие удалено", "Class removed")
    ChangeType.CANCELLED -> t("Занятие отменено", "Class cancelled")
    ChangeType.TIME -> t("Перенос времени", "Time changed")
    ChangeType.LOCATION -> t("Другая аудитория", "Room changed")
    ChangeType.EDUCATOR -> t("Замена преподавателя", "Teacher changed")
}
