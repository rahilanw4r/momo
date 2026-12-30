package io.github.rahilanw4r.momo.ui.assistant

import org.junit.Assert.assertEquals
import org.junit.Test

class AssistantTextFormattingTest {

    @Test
    fun splitCodeBlocks_handlesPlainTextOnly() {
        val parts = splitCodeBlocks("Hello from Momo.")
        assertEquals(listOf(false to "Hello from Momo."), parts)
    }

    @Test
    fun splitCodeBlocks_stripsLanguageTagAndSeparatesCode() {
        val input = "Try this:\n```kotlin\nval x = 1\n```\nDone."
        val parts = splitCodeBlocks(input)
        assertEquals(3, parts.size)
        assertEquals(false to "Try this:\n", parts[0])
        assertEquals(true to "val x = 1\n", parts[1])
        assertEquals(false to "\nDone.", parts[2])
    }

    @Test
    fun splitCodeBlocks_handlesEmptyInput() {
        assertEquals(emptyList<Pair<Boolean, String>>(), splitCodeBlocks(""))
    }
}
