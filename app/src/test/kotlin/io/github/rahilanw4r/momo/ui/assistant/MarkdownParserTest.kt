package io.github.rahilanw4r.momo.ui.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parseMarkdownBlocks_parsesHeadingsListsAndCodeWithLanguage() {
        val input = """
            # Title
            Some intro text.
            - First bullet
            2. Second numbered
            ```kotlin
            val x = 42 // answer
            ```
        """.trimIndent()

        val blocks = parseMarkdownBlocks(input)
        assertEquals(5, blocks.size)
        assertEquals(MarkdownBlock.Heading(1, "Title"), blocks[0])
        assertEquals(MarkdownBlock.Paragraph("Some intro text."), blocks[1])
        assertEquals(MarkdownBlock.BulletItem("First bullet"), blocks[2])
        assertEquals(MarkdownBlock.NumberedItem("2", "Second numbered"), blocks[3])
        assertEquals(MarkdownBlock.CodeBlock("kotlin", "val x = 42 // answer"), blocks[4])
    }

    @Test
    fun tokenizeCode_highlightsKeywordsStringsNumbersAndComments() {
        val tokens = tokenizeCode("""val msg = "hi" // note 42""")
        assertTrue(tokens.any { it.type == SyntaxTokenType.KEYWORD && it.text == "val" })
        assertTrue(tokens.any { it.type == SyntaxTokenType.STRING && it.text == "\"hi\"" })
        assertTrue(tokens.any { it.type == SyntaxTokenType.COMMENT && it.text.startsWith("// note") })
    }

    @Test
    fun parseMarkdownBlocks_handlesEmptyInput() {
        assertEquals(emptyList<MarkdownBlock>(), parseMarkdownBlocks(""))
    }
}
