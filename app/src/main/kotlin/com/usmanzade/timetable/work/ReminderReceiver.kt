package com.usmanzade.timetable.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.usmanzade.timetable.Graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Graph.init(context)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == ACTION_REMIND) Reminders.showDue(context)
                Reminders.reschedule(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.usmanzade.timetable.REMIND"
    }
}
