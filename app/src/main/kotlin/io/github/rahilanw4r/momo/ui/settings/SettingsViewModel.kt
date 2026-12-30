package io.github.rahilanw4r.momo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.core.datastore.UserPreferences
import io.github.rahilanw4r.momo.core.datastore.UserPreferencesRepository
import io.github.rahilanw4r.momo.core.model.ProviderConfig
import io.github.rahilanw4r.momo.core.model.ProviderType
import io.github.rahilanw4r.momo.core.model.ThemeMode
import io.github.rahilanw4r.momo.core.security.SecretRedactor
import io.github.rahilanw4r.momo.data.ChatRepository
import io.github.rahilanw4r.momo.data.ProviderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProviderEditorState(
    val editingId: String? = null,
    val type: ProviderType = ProviderType.OPENAI,
    val displayName: String = ProviderType.OPENAI.displayName,
    val baseUrl: String = ProviderType.OPENAI.defaultBaseUrl,
    val modelId: String = ProviderType.OPENAI.defaultModel,
    val apiKey: String = "",
    val hasSavedKey: Boolean = false,
    val isTesting: Boolean = false,
    val testStatusMessage: String? = null,
    val testIsError: Boolean = false,
)

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val providers: List<ProviderConfig> = emptyList(),
    val editor: ProviderEditorState = ProviderEditorState(),
    val statusNotice: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val providerRepository: ProviderRepository,
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val editorState = MutableStateFlow(ProviderEditorState())
    private val statusNotice = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        providerRepository.observeProviders(),
        editorState,
        statusNotice,
    ) { prefs, providers, editor, notice ->
        SettingsUiState(
            preferences = prefs,
            providers = providers,
            editor = editor,
            statusNotice = notice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch { preferencesRepository.setOnboardingCompleted(completed) }
    }

    fun startNewProvider(type: ProviderType = ProviderType.OPENAI) {
        editorState.value = ProviderEditorState(
            type = type,
            displayName = type.displayName,
            baseUrl = type.defaultBaseUrl,
            modelId = type.defaultModel,
        )
    }

    fun startEditProvider(providerId: String) {
        viewModelScope.launch {
            val existing = providerRepository.getProvider(providerId) ?: return@launch
            val savedKey = providerRepository.getApiKey(providerId)
            editorState.value = ProviderEditorState(
                editingId = existing.id,
                type = existing.type,
                displayName = existing.displayName,
                baseUrl = existing.baseUrl,
                modelId = existing.modelId,
                apiKey = "",
                hasSavedKey = !savedKey.isNullOrBlank(),
            )
        }
    }

    fun updateEditorType(type: ProviderType) {
        val current = editorState.value
        editorState.value = current.copy(
            type = type,
            displayName = if (current.editingId == null) type.displayName else current.displayName,
            baseUrl = type.defaultBaseUrl,
            modelId = type.defaultModel,
            testStatusMessage = null,
        )
    }

    fun updateEditorDisplayName(value: String) {
        editorState.value = editorState.value.copy(displayName = value)
    }

    fun updateEditorBaseUrl(value: String) {
        editorState.value = editorState.value.copy(baseUrl = value, testStatusMessage = null)
    }

    fun updateEditorModelId(value: String) {
        editorState.value = editorState.value.copy(modelId = value, testStatusMessage = null)
    }

    fun updateEditorApiKey(value: String) {
        editorState.value = editorState.value.copy(apiKey = value, testStatusMessage = null)
    }

    fun testEditorConnection() {
        val ed = editorState.value
        viewModelScope.launch {
            val keyToUse = ed.apiKey.ifBlank {
                ed.editingId?.let { providerRepository.getApiKey(it) }.orEmpty()
            }
            if (ed.type.requiresApiKey && keyToUse.isBlank()) {
                editorState.value = ed.copy(
                    testStatusMessage = "Enter an API key first.",
                    testIsError = true,
                )
                return@launch
            }
            editorState.value = ed.copy(isTesting = true, testStatusMessage = null, testIsError = false)
            val result = providerRepository.testConnection(
                type = ed.type,
                baseUrl = ed.baseUrl,
                modelId = ed.modelId,
                apiKey = keyToUse,
            )
            when (result) {
                is ConnectionTestResult.Success -> editorState.value = editorState.value.copy(
                    isTesting = false,
                    testStatusMessage = result.message,
                    testIsError = false,
                )
                is ConnectionTestResult.Failure -> {
                    val safeDetail = result.error.technicalDetails?.let {
                        SecretRedactor.redact(it, listOf(keyToUse))
                    }
                    val message = if (safeDetail.isNullOrBlank()) {
                        result.error.userMessage
                    } else {
                        "${result.error.userMessage} ($safeDetail)"
                    }
                    editorState.value = editorState.value.copy(
                        isTesting = false,
                        testStatusMessage = message,
                        testIsError = true,
                    )
                }
            }
        }
    }

    fun saveEditorProvider(onSaved: () -> Unit) {
        val ed = editorState.value
        viewModelScope.launch {
            providerRepository.saveProvider(
                id = ed.editingId,
                type = ed.type,
                displayName = ed.displayName,
                baseUrl = ed.baseUrl,
                modelId = ed.modelId,
                apiKey = ed.apiKey.takeIf { it.isNotBlank() },
            )
            statusNotice.value = "Saved ${ed.displayName.ifBlank { ed.type.displayName }}."
            onSaved()
        }
    }

    fun setDefaultProvider(id: String) {
        viewModelScope.launch {
            providerRepository.setDefaultProvider(id)
        }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            providerRepository.deleteProvider(id)
            statusNotice.value = "Provider and its encrypted key were deleted."
        }
    }

    fun clearConversations() {
        viewModelScope.launch {
            chatRepository.clearAll()
            statusNotice.value = "All conversations cleared."
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            chatRepository.clearAll()
            providerRepository.clearAll()
            preferencesRepository.clearAll()
            statusNotice.value = "All local data and encrypted keys deleted."
        }
    }

    fun dismissNotice() {
        statusNotice.value = null
    }
}
