package com.usmanzade.timetable.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.ChangeRecord
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.data.weekMonday
import com.usmanzade.timetable.widget.TodayWidgetProvider
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = exclusive.withLock {
        Graph.init(applicationContext)
        val settings = Graph.settings
        val favorites = settings.favorites.value
        val checked = favorites.count { check(it) }
        Reminders.reschedule(applicationContext)
        TodayWidgetProvider.pushAll(applicationContext)
        val nothingLoaded = checked == 0 && favorites.isNotEmpty()
        if (nothingLoaded && runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
    }

    private suspend fun check(subject: Subject): Boolean {
        val today = SpbuTime.today()
        val firstMonday = today.weekMonday()
        val mondays = List(WEEKS_AHEAD) { firstMonday.plusWeeks(it.toLong()) }
        val fresh = try {
            Graph.repo.fetchWeeks(subject, mondays)
        } catch (_: IOException) {
            return false
        }
        if (Graph.settings.notifyEnabled.value) report(subject, today, fresh)
        fresh.forEach { (monday, lessons) -> Graph.repo.saveBaseline(subject, monday, lessons) }
        return true
    }

    private fun report(subject: Subject, today: LocalDate, fresh: Map<LocalDate, List<Lesson>>) {
        val records = fresh.flatMap { (monday, lessons) ->
            val baseline = Graph.repo.baseline(subject, monday) ?: return@flatMap emptyList()
            ChangeDiff.diff(baseline.filter { it.date >= today }, lessons.filter { it.date >= today })
        }.filter { it.type in Graph.settings.enabledTypes.value }.toRecords(subject)

        if (records.isNotEmpty()) {
            Graph.settings.addChanges(records)
            Notifier.show(applicationContext, subject.key)
        }
    }

    private fun List<Change>.toRecords(subject: Subject): List<ChangeRecord> {
        val detectedAt = System.currentTimeMillis()
        val firstId = maxOf(detectedAt, (Graph.settings.changes.value.maxOfOrNull { it.id } ?: 0L) + 1)
        return mapIndexed { index, change ->
            ChangeRecord(
                id = firstId + index,
                at = detectedAt,
                subjectKey = subject.key,
                subjectName = subject.displayName,
                type = change.type,
                title = change.lesson.title,
                date = change.lesson.date.toString(),
                detail = change.detail,
            )
        }
    }

    private companion object {
        const val WEEKS_AHEAD = 4
        const val MAX_RETRIES = 3
        val exclusive = Mutex()
    }
}
