package io.github.rahilanw4r.momo.data

import io.github.rahilanw4r.momo.ai.anthropic.AnthropicProvider
import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.ai.gemini.GeminiProvider
import io.github.rahilanw4r.momo.ai.ollama.OllamaProvider
import io.github.rahilanw4r.momo.ai.openai.OpenAiProvider
import io.github.rahilanw4r.momo.ai.openrouter.OpenRouterProvider
import io.github.rahilanw4r.momo.core.database.ProviderConfigDao
import io.github.rahilanw4r.momo.core.database.ProviderConfigEntity
import io.github.rahilanw4r.momo.core.model.ProviderConfig
import io.github.rahilanw4r.momo.core.model.ProviderType
import io.github.rahilanw4r.momo.core.security.CredentialStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProviderRepository @Inject constructor(
    private val dao: ProviderConfigDao,
    private val credentialStore: CredentialStore,
) {
    fun observeProviders(): Flow<List<ProviderConfig>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getProvider(id: String): ProviderConfig? = dao.getById(id)?.toDomain()

    suspend fun getApiKey(providerId: String): String? =
        credentialStore.getSecret(secretKey(providerId))

    suspend fun saveProvider(
        id: String? = null,
        type: ProviderType,
        displayName: String,
        baseUrl: String,
        modelId: String,
        apiKey: String?,
        setAsDefault: Boolean = false,
    ): ProviderConfig {
        val now = System.currentTimeMillis()
        val existing = id?.let { dao.getById(it) }
        val resolvedId = existing?.id ?: UUID.randomUUID().toString()
        val hasAnyExisting = dao.getAll().isNotEmpty()
        val makeDefault = setAsDefault || existing?.isDefault == true || !hasAnyExisting

        val entity = ProviderConfigEntity(
            id = resolvedId,
            type = type.name,
            displayName = displayName.trim().ifBlank { type.displayName },
            baseUrl = baseUrl.trim().ifBlank { type.defaultBaseUrl },
            modelId = modelId.trim().ifBlank { type.defaultModel },
            isEnabled = true,
            isDefault = makeDefault,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        dao.upsert(entity)
        if (makeDefault) {
            dao.setDefault(resolvedId)
        }
        if (!apiKey.isNullOrBlank()) {
            credentialStore.putSecret(secretKey(resolvedId), apiKey.trim())
        }
        return entity.toDomain()
    }

    suspend fun setDefaultProvider(id: String) {
        dao.setDefault(id)
    }

    suspend fun deleteProvider(id: String) {
        credentialStore.deleteSecret(secretKey(id))
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        credentialStore.clearAll()
        dao.deleteAll()
    }

    suspend fun buildClient(config: ProviderConfig): AIProvider? {
        val apiKey = getApiKey(config.id).orEmpty()
        if (config.type.requiresApiKey && apiKey.isBlank()) return null
        return createAdapter(config.id, config.type, config.baseUrl, apiKey)
    }

    suspend fun testConnection(
        type: ProviderType,
        baseUrl: String,
        modelId: String,
        apiKey: String,
    ): ConnectionTestResult {
        val adapter = createAdapter(
            providerId = "connection-test",
            type = type,
            baseUrl = baseUrl.ifBlank { type.defaultBaseUrl },
            apiKey = apiKey.trim(),
        )
        return adapter.testConnection(modelId.ifBlank { type.defaultModel })
    }

    private fun createAdapter(
        providerId: String,
        type: ProviderType,
        baseUrl: String,
        apiKey: String,
    ): AIProvider = when (type) {
        ProviderType.OPENAI -> OpenAiProvider(
            providerId = providerId,
            baseUrl = baseUrl,
            apiKey = apiKey,
        )
        ProviderType.GEMINI -> GeminiProvider(
            providerId = providerId,
            baseUrl = baseUrl,
            apiKey = apiKey,
        )
        ProviderType.ANTHROPIC -> AnthropicProvider(
            providerId = providerId,
            baseUrl = baseUrl,
            apiKey = apiKey,
        )
        ProviderType.OPENROUTER -> OpenRouterProvider(
            providerId = providerId,
            baseUrl = baseUrl,
            apiKey = apiKey,
        )
        ProviderType.OLLAMA -> OllamaProvider(
            providerId = providerId,
            baseUrl = baseUrl,
            apiKey = apiKey,
        )
    }

    private fun secretKey(providerId: String) = "provider_api_key_$providerId"

    private fun ProviderConfigEntity.toDomain() = ProviderConfig(
        id = id,
        type = ProviderType.entries.firstOrNull { it.name == type } ?: ProviderType.OPENAI,
        displayName = displayName,
        baseUrl = baseUrl,
        modelId = modelId,
        isEnabled = isEnabled,
        isDefault = isDefault,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
