package io.github.rahilanw4r.momo.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.rahilanw4r.momo.agent.core.ApprovalRequest
import io.github.rahilanw4r.momo.core.database.AgentTaskEntity
import io.github.rahilanw4r.momo.core.database.TaskAuditEventEntity
import io.github.rahilanw4r.momo.core.database.TaskStepEntity
import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.data.AgentRunner
import io.github.rahilanw4r.momo.data.RoomApprovalManager
import io.github.rahilanw4r.momo.data.RoomTaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: RoomTaskRepository,
    private val approvalManager: RoomApprovalManager,
    private val agentRunner: AgentRunner,
) : ViewModel() {

    val tasks: StateFlow<List<AgentTask>> = taskRepository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val pendingApprovals: StateFlow<List<ApprovalRequest>> = approvalManager.observePending()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun observeTask(taskId: String): Flow<AgentTask?> =
        taskRepository.observeById(taskId)

    fun observeTaskEntity(taskId: String): Flow<AgentTaskEntity?> =
        taskRepository.observeEntity(taskId)

    fun observeSteps(taskId: String): Flow<List<TaskStepEntity>> =
        taskRepository.observeSteps(taskId)

    fun observeAuditEvents(taskId: String): Flow<List<TaskAuditEventEntity>> =
        taskRepository.observeAuditEvents(taskId)

    fun observeApprovals(taskId: String): Flow<List<ApprovalRequest>> =
        approvalManager.observeByTask(taskId)

    suspend fun getApproval(approvalId: String): ApprovalRequest? =
        approvalManager.getById(approvalId)

    fun decideApproval(approvalId: String, approved: Boolean) {
        viewModelScope.launch {
            agentRunner.decideApproval(approvalId, approved)
        }
    }

    fun resumeTask(taskId: String) {
        agentRunner.resumeTask(taskId)
    }

    fun cancelTask(taskId: String) {
        viewModelScope.launch {
            agentRunner.cancelTask(taskId)
        }
    }

    fun clearFinished() {
        viewModelScope.launch {
            taskRepository.clearTerminal()
        }
    }
}
