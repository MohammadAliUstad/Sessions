package com.yugentech.sessions.stopwatch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** The stopwatch notification's Pause / Resume and Lap buttons. */
class StopwatchActionReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: StopwatchRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val job = when (intent.action) {
            ACTION_TOGGLE -> repository.toggle()
            ACTION_LAP -> repository.lap()
            else -> return
        }
        // Keep the process alive until the change is saved and the notification redrawn
        val pending = goAsync()
        job.invokeOnCompletion { pending.finish() }
    }

    companion object {
        const val ACTION_TOGGLE = "com.yugentech.sessions.stopwatch.TOGGLE"
        const val ACTION_LAP = "com.yugentech.sessions.stopwatch.LAP"
    }
}
