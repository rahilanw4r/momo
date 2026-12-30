package io.github.rahilanw4r.momo.ui.assistant

/**
 * Lightweight, dependency-free Markdown block and inline token model for Assistant messages.
 *
 * Supported blocks:
 * - Headings (#, ##, ###)
 * - Paragraphs (multiline)
 * - Bullet lists (-, *, •) and numbered lists (1.)
 * - Blockquotes (>)
 * - Horizontal rules (---, ***, ___)
 * - Tables (pipe-delimited header + separator + rows)
 * - Fenced code blocks with language labels and preserved indentation
 *
 * Supported syntax highlighting languages:
 * kotlin, java, javascript (js), typescript (ts), python (py),
 * json, xml, html, css, bash (sh), sql, yaml (yml), and plain fallback.
 */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class BulletItem(val text: String) : MarkdownBlock
    data class NumberedItem(val index: String, val text: String) : MarkdownBlock
    data class Blockquote(val text: String) : MarkdownBlock
    data object HorizontalRule : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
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

private const val MAX_HIGHLIGHT_CHARS = 12_000
private val NUMBERED_LIST_REGEX = Regex("^(\\d+)\\.\\s+(.+)$")
private val HORIZONTAL_RULE_REGEX = Regex("^([-*_])(\\s*\\1){2,}\\s*$")
private val TABLE_SEPARATOR_REGEX = Regex("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)+\\|?$")

private val KOTLIN_JAVA_KEYWORDS = setOf(
    "fun", "val", "var", "class", "object", "interface", "enum", "sealed", "data",
    "if", "else", "when", "for", "while", "do", "return", "true", "false", "null",
    "import", "package", "suspend", "private", "public", "protected", "internal",
    "override", "const", "final", "static", "void", "new", "try", "catch", "finally",
    "throw", "throws", "extends", "implements", "this", "super", "in", "is", "as",
    "typealias", "companion", "lateinit", "by", "out", "it",
)

private val JS_TS_KEYWORDS = setOf(
    "function", "const", "let", "var", "return", "if", "else", "switch", "case",
    "for", "while", "do", "try", "catch", "finally", "throw", "new", "this", "super",
    "class", "extends", "implements", "interface", "type", "enum", "import", "export",
    "from", "default", "async", "await", "true", "false", "null", "undefined", "typeof",
    "instanceof", "in", "of",
)

private val PYTHON_KEYWORDS = setOf(
    "def", "class", "return", "if", "elif", "else", "for", "while", "break", "continue",
    "import", "from", "as", "try", "except", "finally", "raise", "with", "yield",
    "lambda", "pass", "True", "False", "None", "and", "or", "not", "in", "is",
    "async", "await", "global", "nonlocal",
)

private val SQL_KEYWORDS = setOf(
    "select", "from", "where", "insert", "into", "values", "update", "set", "delete",
    "create", "table", "drop", "alter", "join", "left", "right", "inner", "outer",
    "on", "and", "or", "not", "null", "as", "order", "by", "group", "having", "limit",
    "distinct", "primary", "key", "foreign", "references", "index", "cascade",
)

private val BASH_KEYWORDS = setOf(
    "if", "then", "else", "elif", "fi", "for", "in", "do", "done", "while", "case",
    "esac", "function", "return", "exit", "export", "local", "echo", "sudo", "cd",
    "ls", "rm", "cp", "mv", "cat", "grep", "curl", "git", "true", "false",
)

private val CSS_KEYWORDS = setOf(
    "color", "background", "display", "flex", "grid", "padding", "margin", "border",
    "width", "height", "font", "position", "top", "left", "right", "bottom", "none",
    "auto", "solid", "center", "important",
)

internal fun keywordsForLanguage(language: String?): Set<String> = when (language?.trim()?.lowercase()) {
    "kotlin", "kt", "java" -> KOTLIN_JAVA_KEYWORDS
    "javascript", "js", "typescript", "ts", "jsx", "tsx" -> JS_TS_KEYWORDS
    "python", "py" -> PYTHON_KEYWORDS
    "sql" -> SQL_KEYWORDS
    "bash", "sh", "shell", "zsh" -> BASH_KEYWORDS
    "css" -> CSS_KEYWORDS
    "json", "yaml", "yml" -> setOf("true", "false", "null")
    else -> emptySet()
}

internal fun parseMarkdownBlocks(input: String): List<MarkdownBlock> {
    if (input.isEmpty()) return emptyList()

    val blocks = mutableListOf<MarkdownBlock>()
    val segments = input.split("```")

    segments.forEachIndexed { segIndex, raw ->
        if (segIndex % 2 == 1) {
            val firstNewline = raw.indexOf('\n')
            val (lang, code) = if (firstNewline != -1 && firstNewline < 24) {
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

            var i = 0
            while (i < lines.size) {
                val line = lines[i]
                val trimmed = line.trim()

                // Pipe-delimited Markdown table detection
                if (trimmed.contains('|') && i + 1 < lines.size && TABLE_SEPARATOR_REGEX.matches(lines[i + 1].trim())) {
                    flushParagraph()
                    val headers = splitTableRow(trimmed)
                    val rows = mutableListOf<List<String>>()
                    i += 2
                    while (i < lines.size && lines[i].trim().contains('|') && lines[i].isNotBlank()) {
                        rows.add(splitTableRow(lines[i].trim()))
                        i++
                    }
                    blocks.add(MarkdownBlock.Table(headers = headers, rows = rows))
                    continue
                }

                when {
                    trimmed.isEmpty() -> flushParagraph()
                    HORIZONTAL_RULE_REGEX.matches(trimmed) -> {
                        flushParagraph()
                        blocks.add(MarkdownBlock.HorizontalRule)
                    }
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
                    trimmed.startsWith("> ") || trimmed == ">" -> {
                        flushParagraph()
                        blocks.add(MarkdownBlock.Blockquote(trimmed.removePrefix(">").trim()))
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
                i++
            }
            flushParagraph()
        }
    }
    return blocks
}

private fun splitTableRow(line: String): List<String> =
    line.trim().trim('|').split('|').map { it.trim() }

/**
 * Single-pass lightweight syntax tokenizer for code blocks.
 * Runs in O(n), preserves every character and whitespace exactly, and falls back
 * to plain text for very large blocks (> 12,000 chars) to keep UI smooth.
 */
internal fun tokenizeCode(code: String, language: String? = null): List<SyntaxToken> {
    if (code.isEmpty()) return emptyList()
    if (code.length > MAX_HIGHLIGHT_CHARS) {
        return listOf(SyntaxToken(code, SyntaxTokenType.PLAIN))
    }

    val normalizedLang = language?.trim()?.lowercase()
    val keywords = keywordsForLanguage(normalizedLang)
    val isCaseInsensitive = normalizedLang == "sql"
    val supportsHashComment = normalizedLang in setOf("python", "py", "bash", "sh", "shell", "zsh", "yaml", "yml") || normalizedLang == null
    val supportsXmlComment = normalizedLang in setOf("xml", "html")

    val tokens = mutableListOf<SyntaxToken>()
    var i = 0
    val n = code.length

    while (i < n) {
        val c = code[i]
        when {
            // XML/HTML comments <!-- ... -->
            supportsXmlComment && code.startsWith("<!--", i) -> {
                val end = code.indexOf("-->", i + 4).let { if (it == -1) n else it + 3 }
                tokens.add(SyntaxToken(code.substring(i, end), SyntaxTokenType.COMMENT))
                i = end
            }
            // XML/HTML tags
            supportsXmlComment && c == '<' -> {
                val end = code.indexOf('>', i + 1).let { if (it == -1) n else it + 1 }
                tokens.add(SyntaxToken(code.substring(i, end), SyntaxTokenType.KEYWORD))
                i = end
            }
            // Line comments: // or # or -- (SQL)
            (c == '/' && i + 1 < n && code[i + 1] == '/') ||
                (supportsHashComment && c == '#') ||
                (normalizedLang == "sql" && c == '-' && i + 1 < n && code[i + 1] == '-') -> {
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
                val lookup = if (isCaseInsensitive) word.lowercase() else word
                val type = if (lookup in keywords) SyntaxTokenType.KEYWORD else SyntaxTokenType.PLAIN
                tokens.add(SyntaxToken(word, type))
                i = j
            }
            // Punctuation / whitespace
            else -> {
                var j = i + 1
                while (
                    j < n &&
                    !code[j].isLetterOrDigit() &&
                    code[j] != '_' &&
                    code[j] != '"' &&
                    code[j] != '\'' &&
                    code[j] != '/' &&
                    code[j] != '#' &&
                    code[j] != '<' &&
                    !(normalizedLang == "sql" && code[j] == '-')
                ) {
                    j++
                }
                tokens.add(SyntaxToken(code.substring(i, j), SyntaxTokenType.PLAIN))
                i = j
            }
        }
    }
    return tokens
}
