package com.usmanzade.timetable

import android.app.Application
import com.usmanzade.timetable.work.Notifier
import com.usmanzade.timetable.work.Scheduler
import kotlin.concurrent.thread

class TimetableApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
        Notifier.createChannel(this)
        Scheduler.apply(this)
        thread(name = "cache-prune") { Graph.repo.prune() }
    }
}
