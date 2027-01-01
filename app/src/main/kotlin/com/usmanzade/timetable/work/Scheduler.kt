package com.usmanzade.timetable.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.usmanzade.timetable.Graph
import java.util.concurrent.TimeUnit

object Scheduler {
    private const val PERIODIC_CHECK = "schedule-check"
    private const val MANUAL_CHECK = "schedule-check-now"
    private const val WIDGET_REFRESH = "widget-refresh"
    private const val MIN_INTERVAL_MINUTES = 15

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun apply(context: Context) {
        val settings = Graph.settings
        val workManager = WorkManager.getInstance(context)
        val needed = settings.notifyEnabled.value || settings.reminderMinutes.value > 0
        if (!needed || settings.favorites.value.isEmpty()) {
            workManager.cancelUniqueWork(PERIODIC_CHECK)
            return
        }
        val interval = settings.intervalMinutes.value.coerceAtLeast(MIN_INTERVAL_MINUTES).toLong()
        val request = PeriodicWorkRequestBuilder<CheckWorker>(interval, TimeUnit.MINUTES).setConstraints(online).build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_CHECK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun checkNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<CheckWorker>().setConstraints(online).build()
        WorkManager.getInstance(context).enqueueUniqueWork(MANUAL_CHECK, ExistingWorkPolicy.KEEP, request)
    }

    fun downloadSemester(context: Context) {
        val request = OneTimeWorkRequestBuilder<SemesterWorker>().setConstraints(online).build()
        WorkManager.getInstance(context).enqueueUniqueWork(SemesterWorker.NAME, ExistingWorkPolicy.KEEP, request)
    }

    fun refreshWidgets(context: Context) {
        val request = OneTimeWorkRequestBuilder<WidgetWorker>().setConstraints(online).build()
        WorkManager.getInstance(context).enqueueUniqueWork(WIDGET_REFRESH, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }
}
