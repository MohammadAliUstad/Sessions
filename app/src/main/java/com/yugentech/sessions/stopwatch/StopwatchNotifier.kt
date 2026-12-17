package com.yugentech.sessions.stopwatch

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yugentech.sessions.MainActivity
import com.yugentech.sessions.R
import com.yugentech.sessions.localization.AppLocale
import com.yugentech.sessions.notification.service.NotificationService
import com.yugentech.sessions.utils.formatClock
import timber.log.Timber

/**
 * The stopwatch's ongoing notification. While it runs, the system's own chronometer counts up in
 * it, so nothing has to tick in the background: the notification changes only on start, pause
 * and lap. Pause / Resume and Lap work from the shade; tapping it opens the app.
 */
class StopwatchNotifier(
    private val context: Context,
    private val notificationService: NotificationService
) {
    private val manager = NotificationManagerCompat.from(context)

    fun show(state: StopwatchState) {
        if (state.isIdle) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        if (!canPost()) return
        notificationService.createNotificationChannels()

        // In the language picked in the app, as the timer's notification is
        val text = AppLocale.wrap(context)
        val now = System.currentTimeMillis()
        val builder = NotificationCompat.Builder(context, NotificationService.ACTIVE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(text.getString(R.string.stopwatch_title))
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (state.isRunning) {
            builder
                .setUsesChronometer(true)
                .setShowWhen(true)
                // The chronometer counts from here, so it shows the run's elapsed time
                .setWhen(now - state.elapsedMs(now))
                .setContentText(text.getString(R.string.stopwatch_question, state.currentQuestion))
                .addAction(0, text.getString(R.string.action_pause), actionIntent(StopwatchActionReceiver.ACTION_TOGGLE))
                .addAction(0, text.getString(R.string.stopwatch_lap), actionIntent(StopwatchActionReceiver.ACTION_LAP))
        } else {
            builder
                .setShowWhen(false)
                .setContentText(
                    text.getString(R.string.stopwatch_paused_at, formatClock((state.elapsedMs(now) / 1000L).toInt()))
                )
                .addAction(0, text.getString(R.string.action_resume), actionIntent(StopwatchActionReceiver.ACTION_TOGGLE))
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            Timber.e(e, "Couldn't show the stopwatch notification")
        }
    }

    private fun canPost(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            manager.areNotificationsEnabled()
        }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            RC_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(action: String): PendingIntent {
        val intent = Intent(context, StopwatchActionReceiver::class.java).setAction(action)
        val requestCode = if (action == StopwatchActionReceiver.ACTION_LAP) RC_LAP else RC_TOGGLE
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        /** Its own id, apart from the timer's (1001). */
        const val NOTIFICATION_ID = 1002

        private const val RC_OPEN_APP = 20
        private const val RC_TOGGLE = 21
        private const val RC_LAP = 22
    }
}
