package io.github.rahilanw4r.momo.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIMessage
import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.core.model.ChatMessage
import io.github.rahilanw4r.momo.core.model.Conversation
import io.github.rahilanw4r.momo.core.model.MascotState
import io.github.rahilanw4r.momo.core.model.MessageRole
import io.github.rahilanw4r.momo.core.model.MessageStatus
import io.github.rahilanw4r.momo.core.model.ProviderConfig
import io.github.rahilanw4r.momo.core.security.SecretRedactor
import io.github.rahilanw4r.momo.data.AgentRunner
import io.github.rahilanw4r.momo.data.ChatRepository
import io.github.rahilanw4r.momo.data.ProviderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class AssistantUiState(
    val conversations: List<Conversation> = emptyList(),
    val activeConversationId: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val providers: List<ProviderConfig> = emptyList(),
    val selectedProvider: ProviderConfig? = null,
    val draft: String = "",
    val isGenerating: Boolean = false,
    val isWaitingFirstToken: Boolean = false,
    val lastError: String? = null,
    val mascotState: MascotState = MascotState.IDLE,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val providerRepository: ProviderRepository,
    private val agentRunner: AgentRunner,
) : ViewModel() {

    private val activeConversationId = MutableStateFlow<String?>(null)
    private val selectedProviderId = MutableStateFlow<String?>(null)
    private val draft = MutableStateFlow("")
    private val isGenerating = MutableStateFlow(false)
    private val isWaitingFirstToken = MutableStateFlow(false)
    private val lastError = MutableStateFlow<String?>(null)
    private val isOfflineError = MutableStateFlow(false)

    private var activeJob: Job? = null
    private var activeRequestId: String? = null
    private var activeProvider: AIProvider? = null
    private var activeAssistantMessageId: String? = null

    private val messagesFlow = activeConversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else chatRepository.observeMessages(id)
    }

    val uiState: StateFlow<AssistantUiState> = combine(
        chatRepository.observeConversations(),
        activeConversationId,
        messagesFlow,
        providerRepository.observeProviders(),
        selectedProviderId,
        draft,
        isGenerating,
        isWaitingFirstToken,
        lastError,
        isOfflineError,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val conversations = values[0] as List<Conversation>
        val convId = values[1] as String?
        @Suppress("UNCHECKED_CAST")
        val messages = values[2] as List<ChatMessage>
        @Suppress("UNCHECKED_CAST")
        val providers = values[3] as List<ProviderConfig>
        val selProvId = values[4] as String?
        val draftText = values[5] as String
        val generating = values[6] as Boolean
        val waitingFirst = values[7] as Boolean
        val errorText = values[8] as String?
        val offline = values[9] as Boolean

        val selected = providers.firstOrNull { it.id == selProvId }
            ?: providers.firstOrNull { it.isDefault }
            ?: providers.firstOrNull()

        val mascot = when {
            offline -> MascotState.OFFLINE
            errorText != null -> MascotState.ERROR
            waitingFirst || generating -> MascotState.THINKING
            providers.isEmpty() -> MascotState.CURIOUS
            else -> MascotState.IDLE
        }

        AssistantUiState(
            conversations = conversations,
            activeConversationId = convId,
            messages = messages,
            providers = providers,
            selectedProvider = selected,
            draft = draftText,
            isGenerating = generating,
            isWaitingFirstToken = waitingFirst,
            lastError = errorText,
            mascotState = mascot,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AssistantUiState(),
    )

    fun onDraftChange(value: String) {
        draft.value = value
    }

    fun selectProvider(providerId: String) {
        selectedProviderId.value = providerId
        lastError.value = null
        isOfflineError.value = false
    }

    fun startNewConversation() {
        stopGeneration()
        activeConversationId.value = null
        lastError.value = null
        isOfflineError.value = false
    }

    fun selectConversation(conversationId: String) {
        stopGeneration()
        activeConversationId.value = conversationId
        lastError.value = null
        isOfflineError.value = false
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            chatRepository.deleteConversation(conversationId)
            if (activeConversationId.value == conversationId) {
                activeConversationId.value = null
            }
        }
    }

    fun sendMessage(overrideText: String? = null) {
        val text = (overrideText ?: draft.value).trim()
        if (text.isEmpty() || isGenerating.value) return

        val providerConfig = uiState.value.selectedProvider
        if (providerConfig == null) {
            lastError.value = "Add a model provider in Settings before sending a message."
            return
        }

        if (overrideText == null) {
            draft.value = ""
        }
        lastError.value = null
        isOfflineError.value = false

        activeJob = viewModelScope.launch {
            val now = System.currentTimeMillis()
            val conversationId = activeConversationId.value ?: chatRepository.createConversation(
                title = text.take(48),
                providerId = providerConfig.id,
                modelId = providerConfig.modelId,
            ).id.also { activeConversationId.value = it }

            val userMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                role = MessageRole.USER,
                content = text,
                status = MessageStatus.COMPLETED,
                providerId = providerConfig.id,
                modelId = providerConfig.modelId,
                createdAt = now,
                updatedAt = now,
            )
            chatRepository.upsertMessage(userMsg)

            val adapter = providerRepository.buildClient(providerConfig)
            if (adapter == null) {
                lastError.value = "No API key is saved for ${providerConfig.displayName}. Open Settings to add one."
                return@launch
            }

            val assistantMsgId = UUID.randomUUID().toString()
            val assistantMsg = ChatMessage(
                id = assistantMsgId,
                conversationId = conversationId,
                role = MessageRole.ASSISTANT,
                content = "",
                status = MessageStatus.STREAMING,
                providerId = providerConfig.id,
                modelId = providerConfig.modelId,
                createdAt = now + 1,
                updatedAt = now + 1,
            )
            chatRepository.upsertMessage(assistantMsg)

            activeAssistantMessageId = assistantMsgId
            activeProvider = adapter
            isGenerating.value = true
            isWaitingFirstToken.value = true

            val persistedHistory = chatRepository.getMessages(conversationId)
                .filter { it.id != assistantMsgId && it.content.isNotBlank() && it.status != MessageStatus.FAILED }
                .map { AIMessage(it.role, it.content) }
            val history = persistedHistory.ifEmpty {
                listOf(AIMessage(MessageRole.USER, text))
            }

            val requestId = UUID.randomUUID().toString()
            activeRequestId = requestId
            val request = AIRequest(
                requestId = requestId,
                modelId = providerConfig.modelId,
                messages = history,
                systemPrompt = SYSTEM_PROMPT,
            )

            val secret = providerRepository.getApiKey(providerConfig.id).orEmpty()
            val buffer = StringBuilder()

            try {
                adapter.stream(request).collect { event ->
                    when (event) {
                        is AIStreamEvent.Started -> Unit
                        is AIStreamEvent.TextDelta -> {
                            isWaitingFirstToken.value = false
                            buffer.append(event.text)
                            chatRepository.updateMessageContent(
                                id = assistantMsgId,
                                content = buffer.toString(),
                                status = MessageStatus.STREAMING,
                            )
                        }
                        is AIStreamEvent.Completed -> {
                            if (buffer.isBlank()) {
                                val summary = "The provider returned an empty response."
                                lastError.value = summary
                                chatRepository.updateMessageContent(
                                    id = assistantMsgId,
                                    content = "",
                                    status = MessageStatus.FAILED,
                                    errorSummary = summary,
                                )
                            } else {
                                chatRepository.updateMessageContent(
                                    id = assistantMsgId,
                                    content = buffer.toString(),
                                    status = MessageStatus.COMPLETED,
                                )
                            }
                        }
                        is AIStreamEvent.Cancelled -> {
                            chatRepository.updateMessageContent(
                                id = assistantMsgId,
                                content = buffer.toString(),
                                status = MessageStatus.STOPPED,
                            )
                        }
                        is AIStreamEvent.Failed -> {
                            val safeDetail = event.error.technicalDetails?.let {
                                SecretRedactor.redact(it, listOf(secret))
                            }
                            val summary = if (safeDetail.isNullOrBlank()) {
                                event.error.userMessage
                            } else {
                                "${event.error.userMessage} ($safeDetail)"
                            }
                            isOfflineError.value = event.error is AIError.Network
                            lastError.value = summary
                            chatRepository.updateMessageContent(
                                id = assistantMsgId,
                                content = buffer.toString(),
                                status = MessageStatus.FAILED,
                                errorSummary = summary,
                            )
                        }
                    }
                }
            } finally {
                isGenerating.value = false
                isWaitingFirstToken.value = false
                activeRequestId = null
                activeProvider = null
                activeAssistantMessageId = null
            }
        }
    }

    fun stopGeneration() {
        val reqId = activeRequestId
        val prov = activeProvider
        val msgId = activeAssistantMessageId
        activeJob?.cancel()
        activeJob = null
        if (reqId != null && prov != null) {
            viewModelScope.launch { prov.cancel(reqId) }
        }
        if (msgId != null) {
            viewModelScope.launch {
                val existing = activeConversationId.value?.let { chatRepository.getMessages(it) }
                    ?.firstOrNull { it.id == msgId }
                if (existing != null && existing.status == MessageStatus.STREAMING) {
                    chatRepository.updateMessageContent(
                        id = msgId,
                        content = existing.content,
                        status = MessageStatus.STOPPED,
                    )
                }
            }
        }
        isGenerating.value = false
        isWaitingFirstToken.value = false
    }

    fun retryLastUserMessage() {
        val lastUser = uiState.value.messages.lastOrNull { it.role == MessageRole.USER && it.content.isNotBlank() }
            ?: return
        sendMessage(overrideText = lastUser.content)
    }

    fun submitAgentTask(onCreated: (String) -> Unit) {
        val text = draft.value.trim()
        val provider = uiState.value.selectedProvider
        if (text.isEmpty() || provider == null) return
        draft.value = ""
        lastError.value = null
        viewModelScope.launch {
            val taskId = agentRunner.submitTask(instruction = text, providerConfig = provider)
            onCreated(taskId)
        }
    }

    fun clearError() {
        lastError.value = null
        isOfflineError.value = false
    }

    private companion object {
        const val SYSTEM_PROMPT =
            "You are Momo, a friendly, calm, and dependable personal AI companion on Android. " +
                "Be concise, clear, and honest. Never claim to have executed actions on the user's phone."
    }
}
