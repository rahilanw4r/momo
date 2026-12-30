package io.github.rahilanw4r.momo.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretRedactorTest {
    @Test
    fun redactsKnownAndPatternSecrets() {
        val sample = "Auth failed: Bearer abcdef123456 sk-1234567890abcdef1234 AIzaSyDummyKeyValue1234567890 custom-secret-token"
        val redacted = SecretRedactor.redact(sample, knownSecrets = listOf("custom-secret-token"))
        assertFalse(redacted.contains("sk-1234567890abcdef1234"))
        assertFalse(redacted.contains("AIzaSyDummyKeyValue1234567890"))
        assertFalse(redacted.contains("custom-secret-token"))
        assertFalse(redacted.contains("abcdef123456"))
        assertTrue(redacted.contains("[REDACTED"))
    }

    @Test
    fun redactsApiKeyAssignmentForms() {
        val sample = """error: api_key="secretValue999" and api-key: anotherSecret888"""
        val redacted = SecretRedactor.redact(sample)
        assertFalse(redacted.contains("secretValue999"))
        assertFalse(redacted.contains("anotherSecret888"))
        assertTrue(redacted.contains("[REDACTED]"))
    }

    @Test
    fun ignoresVeryShortKnownSecretsAndEmptyInput() {
        assertEquals("", SecretRedactor.redact(""))
        assertEquals("hello world", SecretRedactor.redact("hello world", knownSecrets = listOf("wo")))
    }
}
