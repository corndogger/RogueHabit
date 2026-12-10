package com.slatehabit.app.widget

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.slatehabit.app.MainActivity
import com.slatehabit.app.R
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale

enum class RestTimerCommand {
    ADD_15_SECONDS,
    SKIP_REST
}

object WorkoutSessionCommandBus {
    private val _commands = MutableSharedFlow<RestTimerCommand>(extraBufferCapacity = 8)
    val commands: SharedFlow<RestTimerCommand> = _commands.asSharedFlow()

    fun dispatch(command: RestTimerCommand) {
        _commands.tryEmit(command)
    }
}

object WorkoutTimerNotificationManager {

    private const val CHANNEL_ID = "workout_timer_channel"
    private const val CHANNEL_NAME = "Workout Timer"
    private const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing workout rest countdown"
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun showOrUpdateRestNotification(
        context: Context,
        remainingSeconds: Int,
        nextMoveTitle: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val formattedTime = String.format(
            Locale.US,
            "%02d:%02d",
            remainingSeconds.coerceAtLeast(0) / 60,
            remainingSeconds.coerceAtLeast(0) % 60
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val add15Intent = Intent(context, WorkoutTimerActionReceiver::class.java).apply {
            action = WorkoutTimerActionReceiver.ACTION_ADD_15S
        }
        val add15PendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            add15Intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = Intent(context, WorkoutTimerActionReceiver::class.java).apply {
            action = WorkoutTimerActionReceiver.ACTION_SKIP_REST
        }
        val skipPendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_slate)
            .setContentTitle("Rest: $formattedTime")
            .setContentText("Next: $nextMoveTitle")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "+15s", add15PendingIntent)
            .addAction(0, "Skip", skipPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancelRestNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
