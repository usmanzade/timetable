package com.usmanzade.timetable.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.widget.TodayWidgetProvider
import com.usmanzade.timetable.widget.WidgetData
import java.io.IOException

class WidgetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val staleWeeks = TodayWidgetProvider.widgetIds(applicationContext).toList()
            .mapNotNull { WidgetData.staleWeek(applicationContext, it) }
            .groupBy({ it.subject }, { it.monday })
        for ((subject, mondays) in staleWeeks) {
            try {
                Graph.repo.fetchWeeks(subject, mondays.distinct())
            } catch (_: IOException) {
                continue
            }
        }
        if (staleWeeks.isNotEmpty()) TodayWidgetProvider.pushAll(applicationContext)
        return Result.success()
    }
}
