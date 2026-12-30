package io.github.rahilanw4r.momo.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainModelsTest {

    @Test
    fun classifyDestination_usesActualHost() {
        assertEquals(DestinationType.CLOUD, classifyDestination("https://api.openai.com/v1"))
        assertEquals(DestinationType.CLOUD, classifyDestination("https://example.com/v1"))
        assertEquals(DestinationType.LOCAL_NETWORK, classifyDestination("http://localhost:11434/v1"))
        assertEquals(DestinationType.LOCAL_NETWORK, classifyDestination("http://127.0.0.1:11434"))
        assertEquals(DestinationType.LOCAL_NETWORK, classifyDestination("http://192.168.1.42:11434"))
        assertEquals(DestinationType.LOCAL_NETWORK, classifyDestination("http://10.0.0.5:8080"))
        assertEquals(DestinationType.LOCAL_NETWORK, classifyDestination("http://172.16.0.9:11434"))
        assertEquals(DestinationType.CLOUD, classifyDestination("http://172.32.0.9:11434"))
        assertEquals(DestinationType.LOCAL_NETWORK, classifyDestination("http://homelab.local:11434"))
    }

    @Test
    fun destinationLabel_reflectsLocalHostAndCloudProvider() {
        val local = ProviderConfig(
            id = "p1",
            type = ProviderType.OPENAI,
            displayName = "Ollama",
            baseUrl = "http://192.168.1.10:11434/v1",
            modelId = "llama3",
            createdAt = 0,
            updatedAt = 0,
        )
        val cloud = local.copy(
            id = "p2",
            displayName = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
        )
        assertEquals("Local network · 192.168.1.10", local.destinationLabel())
        assertEquals("Cloud · OpenAI", cloud.destinationLabel())
    }

    @Test
    fun mascotState_activeOnlyWhenTaskIsRunning() {
        assertEquals(MascotForm.ACTIVE, MascotState.fromTask(TaskStatus.PLANNING).form)
        assertEquals(MascotForm.ACTIVE, MascotState.fromTask(TaskStatus.EXECUTING).form)
        assertEquals(MascotForm.ACTIVE, MascotState.fromTask(TaskStatus.VERIFYING).form)

        assertEquals(MascotForm.COZY, MascotState.fromTask(TaskStatus.CREATED).form)
        assertEquals(MascotForm.COZY, MascotState.fromTask(TaskStatus.QUEUED).form)
        assertEquals(MascotForm.COZY, MascotState.fromTask(TaskStatus.CANCELLED).form)
        assertEquals(MascotState.WAITING_FOR_APPROVAL, MascotState.fromTask(TaskStatus.WAITING_FOR_APPROVAL))
        assertEquals(MascotState.PAUSED, MascotState.fromTask(TaskStatus.PAUSED))
        assertEquals(MascotState.ERROR, MascotState.fromTask(TaskStatus.FAILED))
        assertEquals(MascotState.IDLE, MascotState.fromTask(TaskStatus.COMPLETED, verified = false))
        assertEquals(MascotState.COMPLETED, MascotState.fromTask(TaskStatus.COMPLETED, verified = true))
    }

    @Test
    fun taskStatus_validAndInvalidTransitions() {
        assertTrue(TaskStatus.CREATED.canTransitionTo(TaskStatus.PLANNING))
        assertTrue(TaskStatus.PLANNING.canTransitionTo(TaskStatus.WAITING_FOR_APPROVAL))
        assertTrue(TaskStatus.EXECUTING.canTransitionTo(TaskStatus.VERIFYING))
        assertTrue(TaskStatus.VERIFYING.canTransitionTo(TaskStatus.COMPLETED))
        assertTrue(TaskStatus.PAUSED.canTransitionTo(TaskStatus.CANCELLED))
        assertFalse(TaskStatus.COMPLETED.canTransitionTo(TaskStatus.EXECUTING))
        assertFalse(TaskStatus.CANCELLED.canTransitionTo(TaskStatus.QUEUED))
        assertFalse(TaskStatus.FAILED.canTransitionTo(TaskStatus.COMPLETED))
        assertFalse(TaskStatus.COMPLETED.canCancel)
        assertTrue(TaskStatus.EXECUTING.canCancel)
    }
}
