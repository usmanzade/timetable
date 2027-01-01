package com.usmanzade.timetable.ui.semester

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.Subject
import java.io.IOException

@Stable
class SemesterHolder(private val subject: Subject) {
    var lessons by mutableStateOf<List<Lesson>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var incomplete by mutableStateOf(false)
        private set

    suspend fun load() {
        loading = true
        lessons = Graph.repo.remainingLessons(subject)
        incomplete = try {
            Graph.repo.downloadMissingWeeks(subject)
            false
        } catch (_: IOException) {
            true
        }
        lessons = Graph.repo.remainingLessons(subject)
        loading = false
    }
}
