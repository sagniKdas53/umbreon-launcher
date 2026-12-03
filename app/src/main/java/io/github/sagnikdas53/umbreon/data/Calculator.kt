package io.github.sagnikdas53.umbreon.data

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Evaluates simple arithmetic typed into the search box: `+ - * / % ^`, parentheses, decimals,
 * and `x` or `×` / `÷` as the usual symbols. Pure Kotlin, so it is unit tested without Android.
 *
 * Returns null for anything that is not clearly a calculation, so ordinary app searches never
 * show a result row. A lone number is not a calculation.
 */
object Calculator {

    private val math = MathContext(16, RoundingMode.HALF_EVEN)

    fun evaluate(raw: String): String? {
        val text = raw.trim()
            .replace('×', '*').replace('x', '*').replace('X', '*')
            .replace('÷', '/').replace(',', '.')
            .replace(" ", "")
        if (text.isEmpty() || text.length > 200) return null
        if (text.none { it in "+-*/%^" } || text.none { it.isDigit() }) return null
        if (text.any { !(it.isDigit() || it in "+-*/%^().") }) return null
        // "-5" alone is a number, not a sum.
        if (text.drop(1).none { it in "+-*/%^" }) return null

        return runCatching {
            val parser = Parser(text)
            val value = parser.expression()
            if (!parser.atEnd()) return null
            format(value)
        }.getOrNull()
    }

    private fun format(value: BigDecimal): String {
        val stripped = value.round(math).stripTrailingZeros()
        // Powers of ten in the result. Past a phone-screen's width, plain notation would mean
        // expanding up to millions of digits, so very large or tiny results use scientific form.
        val magnitude = stripped.precision() - stripped.scale() - 1
        if (magnitude > MAX_PLAIN_DIGITS || magnitude < -MAX_PLAIN_DIGITS) return stripped.toString()
        return if (stripped.scale() < 0) stripped.setScale(0).toPlainString() else stripped.toPlainString()
    }

    private const val MAX_PLAIN_DIGITS = 20
    private val MAX_EXPONENT = BigDecimal(999)

    private class Parser(private val text: String) {
        private var pos = 0

        fun atEnd() = pos >= text.length

        fun expression(): BigDecimal {
            var value = term()
            while (!atEnd()) {
                value = when (text[pos]) {
                    '+' -> { pos++; value.add(term(), math) }
                    '-' -> { pos++; value.subtract(term(), math) }
                    else -> return value
                }
            }
            return value
        }

        private fun term(): BigDecimal {
            var value = unary()
            while (!atEnd()) {
                value = when (text[pos]) {
                    '*' -> { pos++; value.multiply(unary(), math) }
                    '/' -> {
                        pos++
                        val divisor = unary()
                        require(divisor.signum() != 0)
                        value.divide(divisor, math)
                    }
                    '%' -> {
                        pos++
                        val divisor = unary()
                        require(divisor.signum() != 0)
                        value.remainder(divisor, math)
                    }
                    else -> return value
                }
            }
            return value
        }

        /** `^` binds tighter than a leading sign, so `-2^2` is -4, while `2^-2` still works. */
        private fun power(): BigDecimal {
            val base = primary()
            if (!atEnd() && text[pos] == '^') {
                pos++
                val exponent = unary()
                // Bound the exponent while it is still a BigDecimal: converting first would
                // truncate 2^32 to 0 and would expand a huge computed exponent digit by digit.
                require(exponent.abs() <= MAX_EXPONENT)
                val whole = exponent.intValueExact()
                return if (whole >= 0) base.pow(whole, math) else BigDecimal.ONE.divide(base.pow(-whole, math), math)
            }
            return base
        }

        private fun unary(): BigDecimal {
            require(!atEnd())
            return when (text[pos]) {
                '-' -> { pos++; unary().negate() }
                '+' -> { pos++; unary() }
                else -> power()
            }
        }

        private fun primary(): BigDecimal {
            require(!atEnd())
            if (text[pos] == '(') {
                pos++
                val value = expression()
                require(!atEnd() && text[pos] == ')')
                pos++
                return value
            }
            val start = pos
            while (!atEnd() && (text[pos].isDigit() || text[pos] == '.')) pos++
            require(pos > start)
            return BigDecimal(text.substring(start, pos))
        }
    }
}
