package io.github.rahilanw4r.momo.core.model

import kotlinx.serialization.Serializable
import java.net.URI

@Serializable
enum class ProviderType(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val requiresApiKey: Boolean,
    val suggestedModels: List<String>,
    val keyHelpHint: String,
) {
    OPENAI(
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-6.2-sol",
        requiresApiKey = true,
        suggestedModels = listOf("gpt-6.2-sol", "gpt-6.1-terra", "gpt-6.3-astra"),
        keyHelpHint = "Create a key at platform.openai.com/api-keys.",
    ),
    GEMINI(
        displayName = "Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1",
        defaultModel = "gemini-3.8-flash",
        requiresApiKey = true,
        suggestedModels = listOf(
            "gemini-3.8-flash",
            "gemini-4-hydrogen",
            "gemini-4-helium",
            "gemini-4-carbon",
            "gemini-3.5-flash-lite",
        ),
        keyHelpHint = "Create an auth key at aistudio.google.com/apikey. New keys can take ~1 min to activate.",
    ),
    ANTHROPIC(
        displayName = "Anthropic",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-sonnet-5-6",
        requiresApiKey = true,
        suggestedModels = listOf("claude-sonnet-5-6", "claude-haiku-5-5", "claude-opus-5-6", "claude-fable-5-2"),
        keyHelpHint = "Create a key at console.anthropic.com. Claude 3.x IDs are retired.",
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "~openai/gpt-sol-latest",
        requiresApiKey = true,
        suggestedModels = listOf("~openai/gpt-sol-latest", "openrouter/free"),
        keyHelpHint = "Create a key at openrouter.ai/keys to access 400+ models.",
    ),
    OLLAMA(
        displayName = "Ollama (Local)",
        defaultBaseUrl = "http://127.0.0.1:11434/v1",
        defaultModel = "llama3.2",
        requiresApiKey = false,
        suggestedModels = listOf("llama3.2", "qwen2.5:7b"),
        keyHelpHint = "No API key needed for local servers. Use your LAN host URL (HTTPS recommended).",
    ),
}

@Serializable
enum class DestinationType {
    ON_DEVICE,
    LOCAL_NETWORK,
    CLOUD,
}

@Serializable
data class ProviderConfig(
    val id: String,
    val type: ProviderType,
    val displayName: String,
    val baseUrl: String,
    val modelId: String,
    val isEnabled: Boolean = true,
    val isDefault: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /**
     * Classifies destination based on the actual host in [baseUrl], never just the provider type.
     * See ADR-006: a compatible endpoint on a public host is still CLOUD.
     */
    fun destinationType(): DestinationType = classifyDestination(baseUrl)

    fun destinationLabel(): String {
        val host = extractHost(baseUrl)
        return when (destinationType()) {
            DestinationType.ON_DEVICE -> "On device"
            DestinationType.LOCAL_NETWORK -> "Local network · $host"
            DestinationType.CLOUD -> "Cloud · ${displayName.ifBlank { type.displayName }}"
        }
    }
}

fun extractHost(baseUrl: String): String {
    return try {
        URI(baseUrl.trim()).host?.lowercase().orEmpty()
    } catch (_: IllegalArgumentException) {
        ""
    }
}

fun classifyDestination(baseUrl: String): DestinationType {
    val host = extractHost(baseUrl)
    if (host.isEmpty()) return DestinationType.CLOUD
    if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "10.0.2.2") {
        return DestinationType.LOCAL_NETWORK
    }
    if (host.endsWith(".local") || host.endsWith(".lan") || host.endsWith(".home.arpa")) {
        return DestinationType.LOCAL_NETWORK
    }
    val octets = host.split('.').mapNotNull { it.toIntOrNull() }
    if (octets.size == 4 && octets.all { it in 0..255 }) {
        val (a, b) = octets[0] to octets[1]
        val isPrivate = a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168) || (a == 169 && b == 254)
        if (isPrivate) return DestinationType.LOCAL_NETWORK
    }
    return DestinationType.CLOUD
}

@Serializable
data class ModelCapabilities(
    val supportsStreaming: Boolean = true,
    val supportsToolCalling: Boolean = false,
    val supportsVision: Boolean = false,
    val supportsStructuredOutput: Boolean = false,
)

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}
