package com.usmanzade.timetable.work

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.R
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.data.ChangeRecord
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.label
import com.usmanzade.timetable.locale
import com.usmanzade.timetable.ui.AppTab
import com.usmanzade.timetable.ui.MainActivity
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Notifier {
    private const val CHANGES_CHANNEL = "schedule_changes"
    private const val REMINDERS_CHANNEL = "class_reminders"
    private const val CHANGES_GROUP = "changes"
    private const val SUMMARY_TAG = "summary"
    private const val REMINDER_TAG = "reminder"
    private const val MAX_LINES = 8
    private val clock = DateTimeFormatter.ofPattern("HH:mm")

    private fun tr() = Tr(Graph.settings.isRussian())

    fun createChannels(context: Context) {
        val tr = tr()
        val channels = listOf(
            NotificationChannel(CHANGES_CHANNEL, tr("Изменения в расписании", "Schedule changes"), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(REMINDERS_CHANNEL, tr("Напоминания о занятиях", "Class reminders"), NotificationManager.IMPORTANCE_HIGH),
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(channels)
    }

    fun canNotify(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun dateLabel(iso: String, tr: Tr): String =
        LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("EEE, d MMM", tr.locale()))

    fun show(context: Context, subjectKey: String) {
        val unread = Graph.settings.changes.value.filter { !it.read }
        val own = unread.filter { it.subjectKey == subjectKey }
        if (own.isEmpty()) return
        val tr = tr()
        val name = own.first().subjectName
        post(context, subjectKey, builder(context, CHANGES_CHANNEL, AppTab.NOTIFICATIONS)
            .setContentTitle(tr("Изменения · $name", "Changes · $name"))
            .setContentText(line(own.first(), tr))
            .setStyle(inbox(own.map { line(it, tr) }))
            .setGroup(CHANGES_GROUP)
            .setSilent(Graph.settings.isQuietNow())
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .build())
        post(context, SUMMARY_TAG, builder(context, CHANGES_CHANNEL, AppTab.NOTIFICATIONS)
            .setContentTitle(tr("Изменения в расписании", "Schedule changes"))
            .setContentText(tr("Непрочитанных: ${unread.size}", "${unread.size} unread"))
            .setStyle(inbox(unread.map { "${it.subjectName}: ${it.title}" }))
            .setGroup(CHANGES_GROUP)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setSilent(Graph.settings.isQuietNow())
            .build())
    }

    fun remind(context: Context, lessons: List<Lesson>) {
        val tr = tr()
        val first = lessons.first()
        val lasts = Duration.between(SpbuTime.now(), first.startDt).toMillis()
        post(context, REMINDER_TAG, builder(context, REMINDERS_CHANNEL, AppTab.SCHEDULE)
            .setContentTitle("${first.startDt.format(clock)} · ${first.title}")
            .setContentText(first.locations.ifBlank { tr("Скоро начнётся", "Starting soon") })
            .setStyle(
                if (lessons.size == 1) NotificationCompat.BigTextStyle().bigText(details(first))
                else inbox(lessons.map { "${it.title} · ${it.locations}" }),
            )
            .setWhen(SpbuTime.instantOf(first.startDt).toEpochMilli())
            .setShowWhen(true)
            .setTimeoutAfter(lasts)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build())
    }

    private fun details(lesson: Lesson): String =
        listOfNotNull(lesson.type?.replaceFirstChar { it.uppercase() }, lesson.locations, lesson.educators)
            .filter { it.isNotBlank() }
            .joinToString("\n")

    private fun line(record: ChangeRecord, tr: Tr): String {
        val detail = if (record.detail.isBlank()) "" else " (${record.detail})"
        return "${record.type.label(tr)}: ${record.title} · ${dateLabel(record.date, tr)}$detail"
    }

    private fun inbox(lines: List<String>): NotificationCompat.InboxStyle = NotificationCompat.InboxStyle().also { style ->
        lines.take(MAX_LINES).forEach(style::addLine)
        if (lines.size > MAX_LINES) style.setSummaryText("+${lines.size - MAX_LINES}")
    }

    private fun builder(context: Context, channel: String, tab: AppTab): NotificationCompat.Builder {
        val open = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TAB, tab.ordinal)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val click = PendingIntent.getActivity(
            context,
            tab.ordinal,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(click)
            .setAutoCancel(true)
    }

    private fun post(context: Context, tag: String, notification: Notification) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(context).notify(tag, 0, notification)
    }
}
