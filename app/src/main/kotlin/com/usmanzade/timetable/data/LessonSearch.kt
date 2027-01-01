package com.usmanzade.timetable.data

object LessonSearch {
    const val MIN_QUERY_LENGTH = 2
    private val spaces = Regex("\\s+")

    fun find(lessons: List<Lesson>, query: String): List<Lesson> {
        val words = query.normalized().split(spaces).filter { it.isNotEmpty() }
        if (words.sumOf { it.length } < MIN_QUERY_LENGTH) return emptyList()
        return lessons.filter { lesson ->
            val text = "${lesson.subject} ${lesson.locations} ${lesson.educators}".normalized()
            words.all { it in text }
        }.sortedBy { it.startDt }
    }

    private fun String.normalized() = lowercase().replace('ё', 'е')
}
