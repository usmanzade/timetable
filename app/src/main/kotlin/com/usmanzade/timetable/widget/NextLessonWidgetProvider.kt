package com.usmanzade.timetable.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.R
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.locale
import com.usmanzade.timetable.ui.MainActivity
import com.usmanzade.timetable.work.Scheduler
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NextLessonWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        Graph.init(context)
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT) pushAsync(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = pushAsync(context)

    override fun onDisabled(context: Context) = alarms(context).cancel(refreshIntent(context))

    private fun pushAsync(context: Context) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                push(context)
                if (NextLessonSource.staleWeeks().isNotEmpty()) Scheduler.refreshWidgets(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_NEXT = "com.usmanzade.timetable.NEXT_LESSON"
        private val clock = DateTimeFormatter.ofPattern("HH:mm")

        fun widgetIds(context: Context): IntArray = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, NextLessonWidgetProvider::class.java))

        fun push(context: Context) {
            val ids = widgetIds(context)
            if (ids.isEmpty()) return
            val lesson = NextLessonSource.find()?.lesson
            AppWidgetManager.getInstance(context).updateAppWidget(ids, views(context, lesson))
            lesson?.let {
                alarms(context).set(AlarmManager.RTC, SpbuTime.instantOf(it.endDt).toEpochMilli(), refreshIntent(context))
            }
        }

        private fun views(context: Context, lesson: Lesson?): RemoteViews {
            val tr = Tr(Graph.settings.isRussian())
            val place = lesson?.locations.orEmpty()
            return RemoteViews(context.packageName, R.layout.widget_next).apply {
                setTextViewText(R.id.next_time, lesson?.let { time(it, tr) } ?: tr("Следующая пара", "Next class"))
                setTextViewText(
                    R.id.next_title,
                    when {
                        lesson != null -> lesson.title
                        Graph.settings.activeSubject() == null -> tr("Добавьте группу", "Add a group")
                        !NextLessonSource.isLoaded() -> tr("Расписание не загружено", "Timetable isn't loaded")
                        else -> tr("Занятий нет", "No classes")
                    },
                )
                setTextViewText(R.id.next_place, place)
                setViewVisibility(R.id.next_place, if (place.isBlank()) View.GONE else View.VISIBLE)
                setOnClickPendingIntent(R.id.next_root, openApp(context))
            }
        }

        private fun time(lesson: Lesson, tr: Tr): String {
            val hours = "${lesson.startDt.format(clock)}–${lesson.endDt.format(clock)}"
            if (lesson.date == SpbuTime.today()) return hours
            return "${lesson.date.format(DateTimeFormatter.ofPattern("EEE, d MMM", tr.locale()))} · $hours"
        }

        private fun alarms(context: Context): AlarmManager = context.getSystemService(AlarmManager::class.java)

        private fun refreshIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, NextLessonWidgetProvider::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
