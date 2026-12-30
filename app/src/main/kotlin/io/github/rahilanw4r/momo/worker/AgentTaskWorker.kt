package io.github.rahilanw4r.momo.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.rahilanw4r.momo.data.AgentRunner
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AgentWorkerEntryPoint {
    fun agentRunner(): AgentRunner
}

/**
 * WorkManager-backed persistent execution worker for Momo agent tasks.
 *
 * - Scheduled as unique work (`momo-task-$taskId`) with `ExistingWorkPolicy.KEEP` to prevent duplicate runs.
 * - Delegates all state validation, lease acquisition, recovery rules, and tool execution to [AgentRunner].
 * - Never assumes a task is still eligible without re-reading Room.
 */
class AgentTaskWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            AgentWorkerEntryPoint::class.java,
        )
        return try {
            val shouldRetry = entryPoint.agentRunner().executeFromWorker(
                taskId = taskId,
                workerOwnerId = "worker-$id",
            )
            if (shouldRetry) Result.retry() else Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_TASK_ID = "task_id"

        fun uniqueWorkName(taskId: String): String = "momo-task-$taskId"

        fun enqueue(
            context: Context,
            taskId: String,
            requiresNetwork: Boolean,
        ) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (requiresNetwork) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED,
                )
                .build()

            val request = OneTimeWorkRequestBuilder<AgentTaskWorker>()
                .setInputData(workDataOf(KEY_TASK_ID to taskId))
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .addTag(uniqueWorkName(taskId))
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkName(taskId),
                ExistingWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context, taskId: String) {
            WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(taskId))
        }
    }
}
