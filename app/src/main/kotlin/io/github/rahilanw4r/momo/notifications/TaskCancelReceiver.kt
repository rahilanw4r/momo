package io.github.rahilanw4r.momo.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.rahilanw4r.momo.data.AgentRunner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TaskCancelEntryPoint {
    fun agentRunner(): AgentRunner
}

/**
 * Handles the Cancel action on task notifications.
 * Uses goAsync() so cancellation finishes reliably before the receiver is torn down.
 */
class TaskCancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TaskNotificationManager.ACTION_CANCEL_TASK) return
        val taskId = intent.getStringExtra(TaskNotificationManager.EXTRA_TASK_ID) ?: return
        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            TaskCancelEntryPoint::class.java,
        )
        CoroutineScope(Dispatchers.IO).launch {
            try {
                entryPoint.agentRunner().cancelTask(taskId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
