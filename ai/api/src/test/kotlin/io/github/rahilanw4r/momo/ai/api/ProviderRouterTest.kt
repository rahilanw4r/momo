package io.github.rahilanw4r.momo.ai.api

import io.github.rahilanw4r.momo.core.model.ProviderConfig
import io.github.rahilanw4r.momo.core.model.ProviderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderRouterTest {

    private fun provider(id: String, baseUrl: String, isDefault: Boolean = false, enabled: Boolean = true) =
        ProviderConfig(
            id = id,
            type = if (baseUrl.contains("127.0.0.1") || baseUrl.contains("192.168.")) ProviderType.OLLAMA else ProviderType.OPENAI,
            displayName = id,
            baseUrl = baseUrl,
            modelId = "model-$id",
            isEnabled = enabled,
            isDefault = isDefault,
            createdAt = 0,
            updatedAt = 0,
        )

    @Test
    fun selectProvider_localOnlyNeverFallsBackToCloud() {
        val cloudOnly = listOf(provider("openai", "https://api.openai.com/v1", isDefault = true))
        val result = ProviderRouter.selectProvider(cloudOnly, localOnly = true)
        assertTrue(result is RouteResult.Rejected)
    }

    @Test
    fun selectProvider_localOnlyRejectsPreferredCloudProvider() {
        val providers = listOf(
            provider("cloud", "https://api.openai.com/v1", isDefault = true),
            provider("local", "http://192.168.1.20:11434/v1"),
        )
        val result = ProviderRouter.selectProvider(providers, preferredProviderId = "cloud", localOnly = true)
        assertTrue(result is RouteResult.Rejected)
    }

    @Test
    fun selectProvider_localOnlySelectsLocalProvider() {
        val providers = listOf(
            provider("cloud", "https://api.openai.com/v1", isDefault = true),
            provider("local", "http://192.168.1.20:11434/v1"),
        )
        val result = ProviderRouter.selectProvider(providers, localOnly = true)
        assertEquals("local", (result as RouteResult.Selected).config.id)
    }

    @Test
    fun selectProvider_prefersExplicitIdThenDefault() {
        val providers = listOf(
            provider("a", "https://api.openai.com/v1", isDefault = false),
            provider("b", "https://openrouter.ai/api/v1", isDefault = true),
        )
        assertEquals("a", (ProviderRouter.selectProvider(providers, preferredProviderId = "a") as RouteResult.Selected).config.id)
        assertEquals("b", (ProviderRouter.selectProvider(providers) as RouteResult.Selected).config.id)
    }

    @Test
    fun selectProvider_rejectsWhenNoEnabledProviders() {
        val providers = listOf(provider("a", "https://api.openai.com/v1", enabled = false))
        assertTrue(ProviderRouter.selectProvider(providers) is RouteResult.Rejected)
    }
}
