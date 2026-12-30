package io.github.rahilanw4r.momo.core.security

/**
 * Abstraction for storing provider API keys and other secrets protected at rest.
 * Values must never be logged or stored in plaintext preferences.
 */
interface CredentialStore {
    suspend fun getSecret(key: String): String?
    suspend fun putSecret(key: String, value: String)
    suspend fun deleteSecret(key: String)
    suspend fun clearAll()
}

/**
 * Redacts likely secrets/tokens from diagnostic strings and error details.
 */
object SecretRedactor {
    private val patterns = listOf(
        Regex("sk-[A-Za-z0-9_-]{12,}"),
        Regex("AIza[0-9A-Za-z_-]{20,}"),
        Regex("AQ\\.[0-9A-Za-z_-]{20,}"),
        Regex("(?i)(bearer\\s+)[A-Za-z0-9._-]+"),
        Regex("(?i)(api[_-]?key[\"']?\\s*[:=]\\s*[\"']?)[A-Za-z0-9._-]+"),
    )

    fun redact(input: String, knownSecrets: Collection<String> = emptyList()): String {
        var result = input
        for (secret in knownSecrets) {
            if (secret.length >= 6) {
                result = result.replace(secret, "[REDACTED]")
            }
        }
        result = patterns[0].replace(result, "[REDACTED_KEY]")
        result = patterns[1].replace(result, "[REDACTED_KEY]")
        result = patterns[2].replace(result, "[REDACTED_KEY]")
        result = patterns[3].replace(result) { "${it.groupValues[1]}[REDACTED]" }
        result = patterns[4].replace(result) { "${it.groupValues[1]}[REDACTED]" }
        return result
    }
}
