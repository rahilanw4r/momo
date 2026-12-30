package io.github.rahilanw4r.momo.ui.assistant

/**
 * Lightweight, dependency-free Markdown block and inline token model for Assistant messages.
 */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class BulletItem(val text: String) : MarkdownBlock
    data class NumberedItem(val index: String, val text: String) : MarkdownBlock
    data class CodeBlock(val language: String?, val code: String) : MarkdownBlock
}

enum class SyntaxTokenType {
    PLAIN,
    KEYWORD,
    STRING,
    COMMENT,
    NUMBER,
}

data class SyntaxToken(
    val text: String,
    val type: SyntaxTokenType,
)

internal fun parseMarkdownBlocks(input: String): List<MarkdownBlock> {
    if (input.isEmpty()) return emptyList()

    val blocks = mutableListOf<MarkdownBlock>()
    val segments = input.split("```")

    segments.forEachIndexed { segIndex, raw ->
        if (segIndex % 2 == 1) {
            val firstNewline = raw.indexOf('\n')
            val (lang, code) = if (firstNewline != -1 && firstNewline < 20) {
                val candidate = raw.substring(0, firstNewline).trim()
                if (candidate.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '+' || it == '#' }) {
                    candidate.ifEmpty { null } to raw.substring(firstNewline + 1).trimEnd('\n')
                } else {
                    null to raw.trimEnd('\n')
                }
            } else {
                null to raw.trimEnd('\n')
            }
            if (code.isNotEmpty()) {
                blocks.add(MarkdownBlock.CodeBlock(language = lang, code = code))
            }
        } else {
            val lines = raw.split('\n')
            val paragraphBuffer = mutableListOf<String>()

            fun flushParagraph() {
                if (paragraphBuffer.isNotEmpty()) {
                    val joined = paragraphBuffer.joinToString("\n").trim()
                    if (joined.isNotEmpty()) {
                        blocks.add(MarkdownBlock.Paragraph(joined))
                    }
                    paragraphBuffer.clear()
                }
            }

            for (line in lines) {
                val trimmed = line.trim()
                when {
                    trimmed.isEmpty() -> flushParagraph()
                    trimmed.startsWith("### ") -> {
                        flushParagraph()
                        blocks.add(MarkdownBlock.Heading(3, trimmed.removePrefix("### ").trim()))
                    }
                    trimmed.startsWith("## ") -> {
                        flushParagraph()
                        blocks.add(MarkdownBlock.Heading(2, trimmed.removePrefix("## ").trim()))
                    }
                    trimmed.startsWith("# ") -> {
                        flushParagraph()
                        blocks.add(MarkdownBlock.Heading(1, trimmed.removePrefix("# ").trim()))
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                        flushParagraph()
                        blocks.add(MarkdownBlock.BulletItem(trimmed.drop(2).trim()))
                    }
                    NUMBERED_LIST_REGEX.matches(trimmed) -> {
                        flushParagraph()
                        val match = NUMBERED_LIST_REGEX.matchEntire(trimmed)!!
                        blocks.add(MarkdownBlock.NumberedItem(match.groupValues[1], match.groupValues[2].trim()))
                    }
                    else -> paragraphBuffer.add(line)
                }
            }
            flushParagraph()
        }
    }
    return blocks
}

private val NUMBERED_LIST_REGEX = Regex("^(\\d+)\\.\\s+(.+)$")

private val COMMON_KEYWORDS = setOf(
    "fun", "val", "var", "class", "object", "interface", "enum", "sealed", "data",
    "if", "else", "when", "for", "while", "return", "true", "false", "null", "import",
    "package", "suspend", "private", "public", "internal", "override", "const",
    "def", "lambda", "from", "as", "async", "await", "try", "catch", "finally",
    "function", "let", "export", "new", "this", "select", "where", "insert", "update",
    "delete", "create", "table", "into", "values", "echo", "sudo", "export", "fi",
)

/**
 * Single-pass lightweight syntax tokenizer for code blocks.
 * Runs in O(n) with zero external dependencies.
 */
internal fun tokenizeCode(code: String): List<SyntaxToken> {
    if (code.isEmpty()) return emptyList()
    val tokens = mutableListOf<SyntaxToken>()
    var i = 0
    val n = code.length

    while (i < n) {
        val c = code[i]
        when {
            // Line comments: // or #
            (c == '/' && i + 1 < n && code[i + 1] == '/') || c == '#' -> {
                val end = code.indexOf('\n', i).let { if (it == -1) n else it }
                tokens.add(SyntaxToken(code.substring(i, end), SyntaxTokenType.COMMENT))
                i = end
            }
            // Strings: "..." or '...'
            c == '"' || c == '\'' -> {
                val quote = c
                var j = i + 1
                while (j < n) {
                    if (code[j] == '\\' && j + 1 < n) {
                        j += 2
                        continue
                    }
                    if (code[j] == quote) {
                        j++
                        break
                    }
                    j++
                }
                tokens.add(SyntaxToken(code.substring(i, j), SyntaxTokenType.STRING))
                i = j
            }
            // Numbers
            c.isDigit() -> {
                var j = i + 1
                while (j < n && (code[j].isDigit() || code[j] == '.' || code[j] == '_')) j++
                tokens.add(SyntaxToken(code.substring(i, j), SyntaxTokenType.NUMBER))
                i = j
            }
            // Identifiers / Keywords
            c.isLetter() || c == '_' -> {
                var j = i + 1
                while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                val word = code.substring(i, j)
                val type = if (word in COMMON_KEYWORDS) SyntaxTokenType.KEYWORD else SyntaxTokenType.PLAIN
                tokens.add(SyntaxToken(word, type))
                i = j
            }
            // Punctuation / whitespace
            else -> {
                var j = i + 1
                while (j < n && !code[j].isLetterOrDigit() && code[j] != '_' && code[j] != '"' && code[j] != '\'' && code[j] != '/' && code[j] != '#') {
                    j++
                }
                tokens.add(SyntaxToken(code.substring(i, j), SyntaxTokenType.PLAIN))
                i = j
            }
        }
    }
    return tokens
}
