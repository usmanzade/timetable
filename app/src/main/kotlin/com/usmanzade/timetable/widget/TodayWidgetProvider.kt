package com.usmanzade.timetable.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.R
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.data.weekMonday
import com.usmanzade.timetable.ui.MainActivity
import com.usmanzade.timetable.ui.locale
import com.usmanzade.timetable.work.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class TodayWidgetProvider : AppWidgetProvider() {

    private enum class Action { PREV, NEXT, TODAY, MODE, SUBJECT }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = pushAsync(context, ids)

    override fun onDeleted(context: Context, ids: IntArray) = ids.forEach { WidgetPrefs.clear(context, it) }

    override fun onReceive(context: Context, intent: Intent) {
        Graph.init(context)
        super.onReceive(context, intent)
        val action = Action.entries.firstOrNull { it.name == intent.action } ?: return
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        WidgetPrefs.save(context, id, WidgetPrefs.get(context, id).after(action))
        pushAsync(context, intArrayOf(id))
    }

    private fun WidgetPrefs.State.after(action: Action): WidgetPrefs.State = when (action) {
        Action.PREV -> copy(offset = offset - 1)
        Action.NEXT -> copy(offset = offset + 1)
        Action.TODAY -> copy(offset = 0)
        Action.MODE -> copy(week = !week, offset = 0)
        Action.SUBJECT -> copy(subjectKey = nextSubjectKey(this), offset = 0)
    }

    private fun nextSubjectKey(state: WidgetPrefs.State): String? {
        val keys = Graph.settings.favorites.value.map { it.key }
        if (keys.isEmpty()) return state.subjectKey
        return keys[(keys.indexOf(WidgetPrefs.resolveSubject(state)?.key) + 1) % keys.size]
    }

    private fun pushAsync(context: Context, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                push(context, ids)
                if (ids.any { WidgetData.staleWeek(context, it) != null }) Scheduler.refreshWidgets(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun widgetIds(context: Context): IntArray = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))

        fun pushAll(context: Context) = push(context, widgetIds(context))

        fun refresh(context: Context, ids: IntArray) {
            if (ids.isEmpty()) return
            scope.launch {
                push(context, ids)
                if (ids.any { WidgetData.staleWeek(context, it) != null }) Scheduler.refreshWidgets(context)
            }
        }

        private fun push(context: Context, ids: IntArray) {
            val manager = AppWidgetManager.getInstance(context)
            ids.forEach { id ->
                val views = views(context, id)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setRemoteAdapter(R.id.widget_list, collection(context, id))
                    manager.updateAppWidget(id, views)
                } else {
                    pushLegacy(context, manager, id, views)
                }
            }
        }

        private fun views(context: Context, id: Int): RemoteViews {
            val tr = Tr(Graph.settings.isRussian())
            val state = WidgetPrefs.get(context, id)
            val subject = WidgetPrefs.resolveSubject(state)
            val away = state.offset != 0
            val dateText = dateText(state, tr)
            val switchHint = if (Graph.settings.favorites.value.size > 1) " ▾" else ""

            return RemoteViews(context.packageName, R.layout.widget_today).apply {
                setTextViewText(R.id.widget_title, (subject?.displayName ?: tr("Расписание", "Timetable")) + switchHint)
                setTextViewText(R.id.widget_subtitle, if (away) "$dateText  ·  ↩ ${tr("сегодня", "today")}" else dateText)
                setTextColor(R.id.widget_subtitle, context.getColor(if (away) R.color.widget_accent else R.color.widget_sub))
                setTextViewText(R.id.btn_mode, if (state.week) tr("Неделя", "Week") else tr("День", "Day"))
                setTextViewText(
                    R.id.widget_empty,
                    when {
                        subject == null -> tr("Добавьте группу в приложении", "Add a group in the app")
                        Graph.repo.cached(subject, WidgetPrefs.range(state).start.weekMonday()) == null ->
                            tr("Расписание ещё не загружено", "Timetable isn't loaded yet")
                        state.week -> tr("На этой неделе занятий нет", "No classes this week")
                        else -> tr("Занятий нет", "No classes")
                    },
                )
                setContentDescription(R.id.btn_prev, tr("Назад", "Previous"))
                setContentDescription(R.id.btn_next, tr("Вперёд", "Next"))
                setOnClickPendingIntent(R.id.btn_prev, action(context, id, Action.PREV))
                setOnClickPendingIntent(R.id.btn_next, action(context, id, Action.NEXT))
                setOnClickPendingIntent(R.id.widget_subtitle, action(context, id, Action.TODAY))
                setOnClickPendingIntent(R.id.btn_mode, action(context, id, Action.MODE))
                setOnClickPendingIntent(R.id.widget_title, action(context, id, Action.SUBJECT))
                setEmptyView(R.id.widget_list, R.id.widget_empty)
                setPendingIntentTemplate(R.id.widget_list, openApp(context, id))
            }
        }

        private fun dateText(state: WidgetPrefs.State, tr: Tr): String {
            val range = WidgetPrefs.range(state)
            if (!state.week) {
                return range.start.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", tr.locale()))
                    .replaceFirstChar { it.uppercase() }
            }
            val format = DateTimeFormatter.ofPattern("d MMM", tr.locale())
            return "${range.start.format(format)} – ${range.endInclusive.format(format)}"
        }

        private fun action(context: Context, id: Int, action: Action): PendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, TodayWidgetProvider::class.java)
                .setAction(action.name)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun openApp(context: Context, id: Int): PendingIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag(),
        )

        private fun mutableFlag(): Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0

        @RequiresApi(Build.VERSION_CODES.S)
        private fun collection(context: Context, id: Int): RemoteViews.RemoteCollectionItems =
            RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1).apply {
                WidgetData.items(context, id).forEachIndexed { index, item ->
                    addItem(index.toLong(), WidgetData.view(context, item))
                }
            }.build()

        @Suppress("DEPRECATION")
        private fun pushLegacy(context: Context, manager: AppWidgetManager, id: Int, views: RemoteViews) {
            val adapter = Intent(context, LessonsRemoteService::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .setData("timetable://widget-list/$id".toUri())
            views.setRemoteAdapter(R.id.widget_list, adapter)
            manager.updateAppWidget(id, views)
            manager.notifyAppWidgetViewDataChanged(intArrayOf(id), R.id.widget_list)
        }
    }
}
