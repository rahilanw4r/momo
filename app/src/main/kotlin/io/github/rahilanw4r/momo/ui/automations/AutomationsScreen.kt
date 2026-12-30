package io.github.rahilanw4r.momo.ui.automations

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
fun AutomationsScreen() {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Automations") })
        EmptyState(
            mascotState = MascotState.IDLE,
            title = "Not available in this build",
            message = "Saved routines and scheduled triggers are planned on the roadmap and are not implemented yet.",
            modifier = Modifier.weight(1f),
        )
    }
}
