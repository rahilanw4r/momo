package io.github.rahilanw4r.momo.ui.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.rahilanw4r.momo.core.designsystem.components.EmptyState
import io.github.rahilanw4r.momo.core.model.MascotState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen() {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Tasks") })
        EmptyState(
            mascotState = MascotState.IDLE,
            title = "Nothing on my list yet",
            message = "Agent planning, approvals, and task execution are planned for later milestones and are not available in this build.",
            modifier = Modifier.weight(1f),
        )
    }
}
