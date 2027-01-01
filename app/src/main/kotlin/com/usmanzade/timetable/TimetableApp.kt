package com.usmanzade.timetable

import android.app.Application
import com.usmanzade.timetable.widget.NextLessonWidgetProvider
import com.usmanzade.timetable.widget.TodayWidgetProvider
import com.usmanzade.timetable.work.Notifier
import com.usmanzade.timetable.work.Reminders
import com.usmanzade.timetable.work.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class TimetableApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
        scope.launch { Graph.repo.prune() }
        keepWidgetsInSync()
        keepChannelNameTranslated()
        keepRemindersInSync()
        keepNextLessonInSync()
        scope.launch { Graph.settings.favorites.collect { Shortcuts.update(this@TimetableApp, it) } }
    }

    private fun keepRemindersInSync() {
        val settings = Graph.settings
        scope.launch {
            settings.reminderMinutes.collect { Scheduler.apply(this@TimetableApp) }
        }
        scope.launch {
            combine(settings.activeKey, settings.reminderMinutes, Graph.repo.revision, ::Triple).collect {
                Reminders.reschedule(this@TimetableApp)
            }
        }
    }

    private fun keepWidgetsInSync() {
        val settings = Graph.settings
        val subjects = combine(settings.favorites, settings.activeKey, ::Pair)
        val appearance = combine(settings.language, settings.typeColors, settings.customColors, ::Triple)
        scope.launch {
            combine(subjects, appearance, ::Pair).drop(1).collect {
                TodayWidgetProvider.refresh(this@TimetableApp, TodayWidgetProvider.widgetIds(this@TimetableApp))
            }
        }
    }

    private fun keepNextLessonInSync() {
        val settings = Graph.settings
        scope.launch {
            combine(settings.activeKey, settings.language, Graph.repo.revision, ::Triple).collect {
                NextLessonWidgetProvider.push(this@TimetableApp)
            }
        }
    }

    private fun keepChannelNameTranslated() {
        scope.launch { Graph.settings.language.collect { Notifier.createChannels(this@TimetableApp) } }
    }
}
