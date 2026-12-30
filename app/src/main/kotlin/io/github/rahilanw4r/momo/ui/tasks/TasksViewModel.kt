package io.github.rahilanw4r.momo.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.TaskStatus
import io.github.rahilanw4r.momo.data.RoomTaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: RoomTaskRepository,
) : ViewModel() {

    val tasks: StateFlow<List<AgentTask>> = taskRepository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun cancelTask(taskId: String) {
        viewModelScope.launch {
            runCatching {
                taskRepository.updateStatus(taskId, TaskStatus.CANCELLED)
            }
        }
    }

    fun clearFinished() {
        viewModelScope.launch {
            taskRepository.clearTerminal()
        }
    }
}
