package com.muslimsalat.app

import android.app.Application
import android.content.Context
import com.muslimsalat.app.alarm.AlarmScheduler
import com.muslimsalat.app.alarm.Channels
import com.muslimsalat.app.alarm.Notifier
import com.muslimsalat.app.alarm.RefreshWorker
import com.muslimsalat.app.data.Repository
import com.muslimsalat.app.glasses.GlassesHook
import com.muslimsalat.app.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

val Context.app: App get() = applicationContext as App

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var repo: Repository
    lateinit var scheduler: AlarmScheduler

    override fun onCreate() {
        super.onCreate()
        Channels.create(this)
        scheduler = AlarmScheduler(this)
        repo = Repository(this, scope, onChange = ::changed)
        RefreshWorker.daily(this)
        GlassesHook.start(this)
    }

    /** Brings alarms, the countdown notification and the widgets in line with the saved state. */
    fun changed() {
        val state = repo.current
        scheduler.reschedule(state)
        Notifier(this).countdown(state)
        Widgets.update(this, scope)
    }
}
