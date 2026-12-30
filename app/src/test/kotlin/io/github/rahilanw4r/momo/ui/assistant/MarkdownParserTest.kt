package io.github.rahilanw4r.momo.ui.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parseMarkdownBlocks_parsesHeadingsListsBlockquotesHrTablesAndCode() {
        val input = """
            # Title
            Some intro text.
            > A thoughtful quote
            ---
            - First bullet
            2. Second numbered
            | Key | Value |
            | --- | --- |
            | Name | Momo |
            ```kotlin
            val x = 42 // answer
            ```
        """.trimIndent()

        val blocks = parseMarkdownBlocks(input)
        assertEquals(8, blocks.size)
        assertEquals(MarkdownBlock.Heading(1, "Title"), blocks[0])
        assertEquals(MarkdownBlock.Paragraph("Some intro text."), blocks[1])
        assertEquals(MarkdownBlock.Blockquote("A thoughtful quote"), blocks[2])
        assertEquals(MarkdownBlock.HorizontalRule, blocks[3])
        assertEquals(MarkdownBlock.BulletItem("First bullet"), blocks[4])
        assertEquals(MarkdownBlock.NumberedItem("2", "Second numbered"), blocks[5])
        assertEquals(
            MarkdownBlock.Table(
                headers = listOf("Key", "Value"),
                rows = listOf(listOf("Name", "Momo")),
            ),
            blocks[6],
        )
        assertEquals(MarkdownBlock.CodeBlock("kotlin", "val x = 42 // answer"), blocks[7])
    }

    @Test
    fun tokenizeCode_highlightsKotlinPythonSqlXmlAndPreservesExactText() {
        val kotlinCode = """    val msg = "hi" // note"""
        val ktTokens = tokenizeCode(kotlinCode, "kotlin")
        assertEquals(kotlinCode, ktTokens.joinToString("") { it.text })
        assertTrue(ktTokens.any { it.type == SyntaxTokenType.KEYWORD && it.text == "val" })
        assertTrue(ktTokens.any { it.type == SyntaxTokenType.STRING && it.text == "\"hi\"" })
        assertTrue(ktTokens.any { it.type == SyntaxTokenType.COMMENT && it.text.startsWith("// note") })

        val sqlTokens = tokenizeCode("SELECT id FROM tasks -- list", "sql")
        assertTrue(sqlTokens.any { it.type == SyntaxTokenType.KEYWORD && it.text == "SELECT" })
        assertTrue(sqlTokens.any { it.type == SyntaxTokenType.COMMENT && it.text.startsWith("--") })

        val xmlTokens = tokenizeCode("<!-- c --><item>42</item>", "xml")
        assertTrue(xmlTokens.any { it.type == SyntaxTokenType.COMMENT })
        assertTrue(xmlTokens.any { it.type == SyntaxTokenType.KEYWORD && it.text == "<item>" })

        val pyTokens = tokenizeCode("def greet():\n    return 1 # ok", "python")
        assertTrue(pyTokens.any { it.type == SyntaxTokenType.KEYWORD && it.text == "def" })
        assertTrue(pyTokens.any { it.type == SyntaxTokenType.NUMBER && it.text == "1" })
        assertTrue(pyTokens.any { it.type == SyntaxTokenType.COMMENT && it.text == "# ok" })
    }

    @Test
    fun tokenizeCode_fallsBackToPlainForHugeBlocks() {
        val huge = "val x = 1\n".repeat(1500)
        val tokens = tokenizeCode(huge, "kotlin")
        assertEquals(1, tokens.size)
        assertEquals(SyntaxTokenType.PLAIN, tokens[0].type)
    }

    @Test
    fun parseMarkdownBlocks_handlesEmptyAndUnicodeText() {
        assertEquals(emptyList<MarkdownBlock>(), parseMarkdownBlocks(""))
        val unicode = parseMarkdownBlocks("नमस्ते मोमो 🥟")
        assertEquals(listOf(MarkdownBlock.Paragraph("नमस्ते मोमो 🥟")), unicode)
    }
}
