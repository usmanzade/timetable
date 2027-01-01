package com.usmanzade.timetable.ui.schedule

import android.content.Context
import android.widget.Toast
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.data.IcsCalendar
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.ui.openCalendar
import com.usmanzade.timetable.ui.writeCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant

suspend fun exportCalendar(context: Context, subject: Subject, tr: Tr) {
    val complete = try {
        Graph.repo.downloadMissingWeeks(subject)
        true
    } catch (_: IOException) {
        false
    }
    val lessons = Graph.repo.remainingLessons(subject)
    val warning = when {
        lessons.isEmpty() && complete -> tr("До конца семестра занятий нет", "No classes until the end of the semester")
        lessons.isEmpty() -> tr("Нет сети и сохранённых занятий", "No network and no saved classes")
        !complete -> tr("Нет сети: в календарь попадут только сохранённые недели", "Offline: only saved weeks will be added")
        else -> null
    }
    warning?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    if (lessons.isEmpty()) return
    val file = withContext(Dispatchers.IO) { writeCalendar(context, IcsCalendar.of(subject, lessons, Instant.now())) }
    openCalendar(context, file)
}
