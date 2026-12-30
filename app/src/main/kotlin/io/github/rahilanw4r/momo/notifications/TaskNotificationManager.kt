package io.github.rahilanw4r.momo.notifications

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
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.rahilanw4r.momo.MainActivity
import io.github.rahilanw4r.momo.R
import io.github.rahilanw4r.momo.core.model.TaskStatus
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages low-noise task lifecycle notifications.
 *
 * - Gracefully skips posting when POST_NOTIFICATIONS is denied on Android 13+.
 * - Uses VISIBILITY_PRIVATE so sensitive task details stay hidden on lock screens.
 * - Never attaches an "Approve" button; tapping opens Momo for explicit ApprovalScreen review.
 */
@Singleton
class TaskNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Task execution",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Status updates for active, waiting, and finished Momo tasks."
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
    }

    fun hasPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyStatus(
        taskId: String,
        status: TaskStatus,
        instruction: String,
        currentStepDescription: String? = null,
        pauseReasonLabel: String? = null,
    ) {
        if (!hasPermission()) return
        val content = TaskNotificationFormatter.format(
            status = status,
            instruction = instruction,
            currentStepDescription = currentStepDescription,
            pauseReasonLabel = pauseReasonLabel,
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId(taskId),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setContentIntent(openPending)
            .setOngoing(content.ongoing)
            .setAutoCancel(!content.ongoing)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (content.showCancelAction) {
            val cancelIntent = Intent(context, TaskCancelReceiver::class.java).apply {
                action = ACTION_CANCEL_TASK
                putExtra(EXTRA_TASK_ID, taskId)
            }
            val cancelPending = PendingIntent.getBroadcast(
                context,
                notificationId(taskId) xor 0x1000,
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Cancel", cancelPending)
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId(taskId), builder.build())
        } catch (_: SecurityException) {
            // Permission may be revoked concurrently on Android 13+; fail silently.
        }
    }

    fun cancel(taskId: String) {
        NotificationManagerCompat.from(context).cancel(notificationId(taskId))
    }

    private fun notificationId(taskId: String): Int =
        10_000 + (taskId.hashCode() and 0x0FFF)

    companion object {
        const val CHANNEL_ID = "momo_tasks"
        const val ACTION_CANCEL_TASK = "io.github.rahilanw4r.momo.action.CANCEL_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
