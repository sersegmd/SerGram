package com.sergram.app.telegram

import com.sergram.app.data.FilterActionMode
import com.sergram.app.data.MessageFilterRule
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TextTools {

    fun cleanZalgo(input: String, maxCombiningPerBase: Int = 2): String {
        val sb = StringBuilder(input.length)
        var combiningCount = 0
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            val type = Character.getType(cp)
            val isCombining = type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt()
            if (isCombining) {
                if (combiningCount < maxCombiningPerBase) {
                    sb.appendCodePoint(cp)
                    combiningCount++
                }
            } else {
                sb.appendCodePoint(cp)
                combiningCount = 0
            }
            i += charCount
        }
        return sb.toString()
    }

    fun tryCalculateMessage(input: String): String {
        val trimmed = input.trim()
        if (!trimmed.startsWith("=")) return input
        val expr = trimmed.drop(1).trim()
        if (expr.isEmpty()) return input
        val value = runCatching { ExpressionParser(expr).parse() }.getOrNull() ?: return input
        if (!value.isFinite()) return input
        val df = DecimalFormat("0.######")
        return "$expr = ${df.format(value)}"
    }

    fun applyFilters(text: String, rules: List<MessageFilterRule>): FilterOutcome {
        var result = text
        var hidden = false
        var hits = 0
        rules.filter { it.enabled && it.phrase.isNotBlank() }.forEach { rule ->
            val matcher = Regex(Regex.escape(rule.phrase.trim()), RegexOption.IGNORE_CASE)
            val found = matcher.findAll(result).count()
            if (found > 0) {
                hits += found
                when (rule.mode) {
                    FilterActionMode.HIDE -> hidden = true
                    FilterActionMode.REMOVE -> result = matcher.replace(result, "").replace(Regex("\\s{2,}"), " ").trim()
                    FilterActionMode.BLUR -> result = matcher.replace(result) { m -> "░".repeat(m.value.length.coerceAtMost(14)) }
                }
            }
        }
        return FilterOutcome(result, hidden, hits)
    }

    fun formatTimestamp(epochSeconds: Long): String {
        if (epochSeconds <= 0L) return ""
        val date = Date(epochSeconds * 1000L)
        val now = Date()
        val sameDay = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).let {
            it.format(date) == it.format(now)
        }
        val pattern = if (sameDay) "HH:mm" else "MMM d"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
    }

    data class DiffToken(val text: String, val kind: DiffKind)
    enum class DiffKind { SAME, ADDED, REMOVED }

    fun computeWordDiff(oldText: String, newText: String): List<DiffToken> {
        val a = oldText.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val b = newText.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (a.isEmpty() && b.isEmpty()) return emptyList()
        if (a.size * b.size > 4000) {
            return listOf(DiffToken(oldText, DiffKind.REMOVED), DiffToken(newText, DiffKind.ADDED))
        }
        val dp = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices.reversed()) {
            for (j in b.indices.reversed()) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1
                else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val out = mutableListOf<DiffToken>()
        var i = 0
        var j = 0
        while (i < a.size && j < b.size) {
            when {
                a[i] == b[j] -> {
                    out.add(DiffToken(a[i], DiffKind.SAME))
                    i++; j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    out.add(DiffToken(a[i], DiffKind.REMOVED))
                    i++
                }
                else -> {
                    out.add(DiffToken(b[j], DiffKind.ADDED))
                    j++
                }
            }
        }
        while (i < a.size) out.add(DiffToken(a[i++], DiffKind.REMOVED))
        while (j < b.size) out.add(DiffToken(b[j++], DiffKind.ADDED))
        return out
    }
}

data class FilterOutcome(
    val text: String,
    val hidden: Boolean,
    val hits: Int
)

private class ExpressionParser(private val src: String) {
    private var pos = 0

    fun parse(): Double {
        val result = parseExpression()
        skipWs()
        if (pos < src.length) error("Unexpected character")
        return result
    }

    private fun parseExpression(): Double {
        var value = parseTerm()
        while (true) {
            skipWs()
            value = when {
                match('+') -> value + parseTerm()
                match('-') -> value - parseTerm()
                else -> return value
            }
        }
    }

    private fun parseTerm(): Double {
        var value = parseFactor()
        while (true) {
            skipWs()
            value = when {
                match('*') -> value * parseFactor()
                match('/') -> {
                    val denom = parseFactor()
                    if (denom == 0.0) error("Division by zero")
                    value / denom
                }
                else -> return value
            }
        }
    }

    private fun parseFactor(): Double {
        skipWs()
        if (match('+')) return parseFactor()
        if (match('-')) return -parseFactor()
        if (match('(')) {
            val value = parseExpression()
            skipWs()
            if (!match(')')) error("Missing closing parenthesis")
            return value
        }
        val start = pos
        while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
        if (start == pos) error("Expected number")
        return src.substring(start, pos).toDouble()
    }

    private fun skipWs() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun match(ch: Char): Boolean {
        if (pos < src.length && src[pos] == ch) {
            pos++
            return true
        }
        return false
    }
}
