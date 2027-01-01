package com.usmanzade.timetable.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.QuietHours
import com.usmanzade.timetable.ui.LocalTr
import com.usmanzade.timetable.work.Reminders
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

private val LEAD_MINUTES = listOf(0, 5, 10, 15, 30, 60)
private const val HOURS_IN_DAY = 24

@Composable
fun ReminderSettings() {
    val tr = LocalTr.current
    val settings = Graph.settings
    val context = LocalContext.current
    val lead by settings.reminderMinutes.collectAsState()
    var exact by remember { mutableStateOf(Reminders.canBeExact(context)) }
    LifecycleResumeEffect(Unit) {
        exact = Reminders.canBeExact(context)
        onPauseOrDispose { }
    }

    OverlayDropdownPreference(
        title = tr("Напоминать о занятии", "Class reminder"),
        summary = tr("Для расписания, выбранного на главном экране", "For the timetable picked on the main screen"),
        items = LEAD_MINUTES.map { if (it == 0) tr("Выкл", "Off") else tr("За $it мин", "$it min before") },
        selectedIndex = LEAD_MINUTES.indexOf(lead).coerceAtLeast(0),
        onSelectedIndexChange = { settings.setReminderMinutes(LEAD_MINUTES[it]) },
    )
    if (lead > 0 && !exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ArrowPreference(
            title = tr("Напоминать минута в минуту", "Remind on the dot"),
            summary = tr("Без разрешения система может задержать напоминание", "Without permission the system may delay reminders"),
            onClick = { openExactAlarmSettings(context) },
        )
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()))
}

@Composable
fun QuietHoursSettings() {
    val tr = LocalTr.current
    val settings = Graph.settings
    val enabled by settings.quietEnabled.collectAsState()
    val hours by settings.quietHours.collectAsState()

    SwitchPreference(
        title = tr("Тихие часы", "Quiet hours"),
        summary = tr("Изменения приходят без звука, напоминания о занятиях звучат всегда", "Changes arrive silently, class reminders always sound"),
        checked = enabled,
        onCheckedChange = settings::setQuietEnabled,
    )
    if (enabled) {
        HourPreference(tr("Начало", "From"), hours.from) { settings.setQuietHours(QuietHours(it, hours.to)) }
        HourPreference(tr("Конец", "To"), hours.to) { settings.setQuietHours(QuietHours(hours.from, it)) }
    }
}

@Composable
private fun HourPreference(title: String, hour: Int, onPick: (Int) -> Unit) {
    OverlayDropdownPreference(
        title = title,
        items = List(HOURS_IN_DAY) { "%02d:00".format(it) },
        selectedIndex = hour,
        onSelectedIndexChange = onPick,
    )
}
