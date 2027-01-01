package com.usmanzade.timetable.data

import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class LessonNote(
    val subjectKey: String,
    val lessonTitle: String,
    val lessonStart: String,
    val text: String,
    val due: String? = null,
    val done: Boolean = false,
) {
    val id: String get() = "$subjectKey|$lessonStart|$lessonTitle"
    val lessonDate: LocalDate get() = LocalDate.parse(lessonStart.substringBefore('T'))
    val dueDate: LocalDate? get() = due?.let(LocalDate::parse)

    fun isAbout(subject: Subject, lesson: Lesson): Boolean =
        subjectKey == subject.key && lessonStart == lesson.start && lessonTitle == lesson.title

    fun isDueAt(subject: Subject, lesson: Lesson): Boolean =
        !done && subjectKey == subject.key && lessonTitle == lesson.title && dueDate == lesson.date
}

object Notes {
    private val order = compareBy<LessonNote> { it.done }
        .thenBy(nullsLast()) { it.dueDate }
        .thenBy { it.lessonStart }

    fun sorted(notes: List<LessonNote>): List<LessonNote> = notes.sortedWith(order)

    fun nextClassDate(lesson: Lesson, lessons: List<Lesson>): LocalDate? = lessons
        .filter { it.title == lesson.title && !it.cancelled && it.date > lesson.date }
        .minOfOrNull { it.date }
}
