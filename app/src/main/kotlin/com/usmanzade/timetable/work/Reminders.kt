package com.usmanzade.timetable.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.ReminderPlan
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.data.weekMonday

object Reminders {
    private const val PLANNED_WEEKS = 2

    fun reschedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val alarm = alarm(context)
        alarms.cancel(alarm)
        val lead = Graph.settings.reminderMinutes.value
        val subject = Graph.settings.activeSubject()
        if (lead == 0 || subject == null) return
        val reminder = ReminderPlan.next(upcoming(subject), SpbuTime.now(), lead) ?: return
        val moment = SpbuTime.instantOf(reminder.at).toEpochMilli()
        if (canBeExact(context)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, moment, alarm)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, moment, alarm)
        }
    }

    fun showDue(context: Context) {
        val lead = Graph.settings.reminderMinutes.value
        val subject = Graph.settings.activeSubject()
        if (lead == 0 || subject == null) return
        val due = ReminderPlan.due(upcoming(subject), SpbuTime.now(), lead)
        if (due.isNotEmpty()) Notifier.remind(context, due)
    }

    fun canBeExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun upcoming(subject: Subject): List<Lesson> {
        val monday = SpbuTime.today().weekMonday()
        return List(PLANNED_WEEKS) { Graph.repo.cached(subject, monday.plusWeeks(it.toLong())).orEmpty() }.flatten()
    }

    private fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_REMIND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
