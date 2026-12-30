package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.core.model.RiskLevel

/**
 * Safe, reversible arithmetic evaluator (supports +, -, *, /, parentheses).
 * Zero ScriptEngine, zero shell execution.
 */
class CalculatorTool : Tool {
    override val definition = ToolDefinition(
        id = "local.calculator",
        description = "Evaluates a basic arithmetic expression (+, -, *, /, parentheses).",
        riskLevel = RiskLevel.LOW,
        idempotent = true,
    )

    override suspend fun execute(arguments: Map<String, String>): ToolResult {
        val expr = arguments["expression"]?.trim().orEmpty()
        if (expr.isEmpty()) {
            return ToolResult.Failure("Missing required argument: expression")
        }
        return runCatching {
            val value = eval(expr)
            val formatted = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
            ToolResult.Success(output = formatted, verified = true)
        }.getOrElse { e ->
            ToolResult.Failure("Invalid arithmetic expression: ${e.message}")
        }
    }

    private fun eval(input: String): Double = ExprParser(input).parse()

    private class ExprParser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val result = parseExpr()
            skipWs()
            require(pos == input.length) { "Unexpected character at position $pos" }
            return result
        }

        private fun skipWs() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun parseExpr(): Double {
            var left = parseTerm()
            while (true) {
                skipWs()
                when {
                    pos < input.length && input[pos] == '+' -> {
                        pos++; left += parseTerm()
                    }
                    pos < input.length && input[pos] == '-' -> {
                        pos++; left -= parseTerm()
                    }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (true) {
                skipWs()
                when {
                    pos < input.length && input[pos] == '*' -> {
                        pos++; left *= parseFactor()
                    }
                    pos < input.length && input[pos] == '/' -> {
                        pos++
                        val divisor = parseFactor()
                        require(divisor != 0.0) { "Division by zero" }
                        left /= divisor
                    }
                    else -> return left
                }
            }
        }

        private fun parseFactor(): Double {
            skipWs()
            if (pos < input.length && input[pos] == '(') {
                pos++
                val v = parseExpr()
                skipWs()
                require(pos < input.length && input[pos] == ')') { "Unmatched '('" }
                pos++
                return v
            }
            if (pos < input.length && input[pos] == '-') {
                pos++
                return -parseFactor()
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            require(pos > start) { "Expected number at position $pos" }
            return input.substring(start, pos).toDouble()
        }
    }
}

/**
 * Safe, reversible local text utility (count, uppercase, lowercase, trim).
 */
class TextTransformTool : Tool {
    override val definition = ToolDefinition(
        id = "local.text_transform",
        description = "Transforms or counts text locally (uppercase, lowercase, trim, word_count).",
        riskLevel = RiskLevel.LOW,
        idempotent = true,
    )

    override suspend fun execute(arguments: Map<String, String>): ToolResult {
        val text = arguments["text"] ?: return ToolResult.Failure("Missing required argument: text")
        val op = arguments["operation"]?.trim()?.lowercase().orEmpty()
        val output = when (op) {
            "uppercase" -> text.uppercase()
            "lowercase" -> text.lowercase()
            "trim" -> text.trim()
            "word_count" -> text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size.toString()
            else -> return ToolResult.Failure("Unsupported operation: '$op'")
        }
        return ToolResult.Success(output = output, verified = true)
    }
}
