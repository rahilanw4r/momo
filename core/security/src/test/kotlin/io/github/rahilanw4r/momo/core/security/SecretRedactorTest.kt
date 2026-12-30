package io.github.rahilanw4r.momo.core.security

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
}
