package com.usmanzade.timetable.widget

import android.content.Context
import androidx.core.content.edit
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.data.weekMonday
import java.time.LocalDate

object WidgetPrefs {
    data class State(val subjectKey: String?, val week: Boolean, val offset: Int)

    private const val LAST_WEEK_DAY = 6L

    private fun prefs(context: Context) = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    private fun subjectKey(id: Int) = "s$id"
    private fun weekKey(id: Int) = "w$id"
    private fun offsetKey(id: Int) = "o$id"
    private fun offsetDayKey(id: Int) = "d$id"

    fun get(context: Context, id: Int): State {
        val prefs = prefs(context)
        val offsetIsFresh = prefs.getLong(offsetDayKey(id), 0) == SpbuTime.today().toEpochDay()
        return State(
            subjectKey = prefs.getString(subjectKey(id), null),
            week = prefs.getBoolean(weekKey(id), false),
            offset = if (offsetIsFresh) prefs.getInt(offsetKey(id), 0) else 0,
        )
    }

    fun save(context: Context, id: Int, state: State) = prefs(context).edit {
        putString(subjectKey(id), state.subjectKey)
        putBoolean(weekKey(id), state.week)
        putInt(offsetKey(id), state.offset)
        putLong(offsetDayKey(id), SpbuTime.today().toEpochDay())
    }

    fun clear(context: Context, id: Int) = prefs(context).edit {
        listOf(subjectKey(id), weekKey(id), offsetKey(id), offsetDayKey(id)).forEach(::remove)
    }

    fun resolveSubject(state: State): Subject? {
        val favorites = Graph.settings.favorites.value
        return favorites.firstOrNull { it.key == state.subjectKey }
            ?: Graph.settings.activeSubject()
            ?: favorites.firstOrNull()
    }

    fun range(state: State): ClosedRange<LocalDate> {
        val today = SpbuTime.today()
        if (!state.week) return today.plusDays(state.offset.toLong()).let { it..it }
        val monday = today.weekMonday().plusWeeks(state.offset.toLong())
        return monday..monday.plusDays(LAST_WEEK_DAY)
    }
}
