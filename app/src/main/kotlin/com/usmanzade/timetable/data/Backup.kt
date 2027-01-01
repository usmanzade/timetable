package com.usmanzade.timetable.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DateTimeException

@Serializable
data class Backup(
    val format: Int,
    val favorites: List<Subject>,
    val active: String?,
    val theme: Int,
    val monet: Boolean,
    val language: Int,
    val calendarMode: CalendarMode,
    val weekParity: WeekParity,
    val customColors: Boolean,
    val typeColors: Map<LessonCategory, Int>,
    val notify: Boolean,
    val intervalMinutes: Int,
    val enabledTypes: Set<ChangeType>,
    val reminderMinutes: Int,
    val quietEnabled: Boolean,
    val quietFrom: Int,
    val quietTo: Int,
    val notes: List<LessonNote>,
) {
    fun encode(): String = json.encodeToString(serializer(), this)

    private fun isValid(): Boolean =
        format == FORMAT &&
            favorites.all { it.id.length in ID_LENGTH && it.id.all { c -> c in '0'..'9' } } &&
            theme in THEMES && language in LANGUAGES &&
            intervalMinutes in INTERVALS && reminderMinutes in REMINDERS &&
            quietFrom in HOURS && quietTo in HOURS &&
            notes.all(::hasValidDates)

    private fun hasValidDates(note: LessonNote): Boolean = try {
        note.lessonDate
        note.dueDate
        true
    } catch (_: DateTimeException) {
        false
    }

    companion object {
        const val FORMAT = 1
        private val ID_LENGTH = 1..18
        private val THEMES = 0..2
        private val LANGUAGES = 0..2
        private val INTERVALS = 15..360
        private val REMINDERS = 0..60
        private val HOURS = 0..23
        private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

        fun decode(text: String): Backup? = try {
            json.decodeFromString(serializer(), text).takeIf { it.isValid() }
        } catch (_: SerializationException) {
            null
        }
    }
}
