package com.example.calc

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleUnit { DEG, RAD }

enum class CalcError {
    DIVIDE_BY_ZERO,
    INVALID_EXPRESSION,
    DOMAIN,
    OVERFLOW,
}

sealed interface EvalResult {
    data class Success(val value: BigDecimal, val formatted: String) : EvalResult
    data class Failure(val error: CalcError) : EvalResult
}

/**
 * Pure Kotlin precision calculator engine supporting:
 * - Full PEMDAS operator precedence and nested parentheses
 * - Implicit multiplication (e.g. 2(3), 2π, 2sin(30), 3√9, (2)(3))
 * - Smart percentage handling (100+10% = 110, 50×20% = 10, 50% = 0.5)
 * - Exact BigDecimal arithmetic for basic ops (+, −, ×, ÷) to avoid float dust (0.1 + 0.2 = 0.3)
 * - Scientific functions (sin, cos, tan, asin, acos, atan, ln, log, √, abs, x^y, x!, exp, 10^x)
 * - DEG / RAD angle mode switching
 */
object CalculatorEngine {

    private val MC = MathContext.DECIMAL128
    private const val DISPLAY_SIGNIFICANT_DIGITS = 12
    private val MAX_ABS_VALUE = BigDecimal("1e100")
    private val SCI_HIGH_THRESHOLD = BigDecimal("1e12")
    private val SCI_LOW_THRESHOLD = BigDecimal("1e-9")

    private sealed interface Token {
        data class Number(val value: BigDecimal) : Token
        data class Op(val symbol: Char) : Token
        data class Func(val name: String) : Token
        data object LParen : Token
        data object RParen : Token
        data object Percent : Token
        data object Factorial : Token
        data class Const(val symbol: Char) : Token
    }

    private fun isUnaryMinusPosition(prev: Token?): Boolean {
        return prev == null || prev is Token.Op || prev is Token.LParen || prev is Token.Func
    }

    fun evaluate(expression: String, angleUnit: AngleUnit = AngleUnit.DEG): EvalResult {
        val cleaned = expression
            .replace(",", "")
            .replace(" ", "")
            .replace('*', '×')
            .replace('/', '÷')
            .replace('-', '−')
            .trim()

        if (cleaned.isEmpty()) {
            return EvalResult.Failure(CalcError.INVALID_EXPRESSION)
        }

        val rawTokens = tokenize(cleaned) ?: return EvalResult.Failure(CalcError.INVALID_EXPRESSION)
        if (rawTokens.isEmpty()) {
            return EvalResult.Failure(CalcError.INVALID_EXPRESSION)
        }

        // Auto-balance trailing unclosed parentheses so live typing & '=' feel forgiving
        var openCount = 0
        for (t in rawTokens) {
            when (t) {
                Token.LParen -> openCount++
                Token.RParen -> if (openCount > 0) openCount--
                else -> {}
            }
        }

        // If expression ends with a dangling binary operator or open function, fail gracefully
        val last = rawTokens.last()
        if (last is Token.Op || last is Token.Func) {
            return EvalResult.Failure(CalcError.INVALID_EXPRESSION)
        }

        val balanced = if (openCount > 0) {
            // Avoid appending ')' immediately after '(' with nothing inside
            if (last is Token.LParen) return EvalResult.Failure(CalcError.INVALID_EXPRESSION)
            rawTokens + List(openCount) { Token.RParen }
        } else {
            rawTokens
        }

        val tokens = insertImplicitMultiplication(balanced)

        return try {
            val parser = Parser(tokens, angleUnit)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvalResult.Failure(CalcError.INVALID_EXPRESSION)
            }
            val normalized = normalizeNumber(result)
                ?: return EvalResult.Failure(CalcError.OVERFLOW)
            EvalResult.Success(normalized, formatNumber(normalized))
        } catch (e: CalcException) {
            EvalResult.Failure(e.error)
        } catch (_: ArithmeticException) {
            EvalResult.Failure(CalcError.DIVIDE_BY_ZERO)
        } catch (_: Exception) {
            EvalResult.Failure(CalcError.INVALID_EXPRESSION)
        }
    }

    /**
     * Checks if the expression is currently incomplete (ends with operator or open paren),
     * used to keep the live preview quiet rather than flashing errors mid-typing.
     */
    fun isIncomplete(expression: String): Boolean {
        val cleaned = expression.replace(",", "").replace(" ", "").trim()
        if (cleaned.isEmpty()) return true
        val last = cleaned.last()
        return last == '+' || last == '−' || last == '-' || last == '×' || last == '*' ||
            last == '÷' || last == '/' || last == '^' || last == '(' || last == '√' || last == '.'
    }

    private fun tokenize(input: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    var hasDot = false
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') {
                            if (hasDot) return null
                            hasDot = true
                        }
                        i++
                    }
                    // Support scientific notation inside numbers, e.g. 1.5E+10 or 2E−3
                    if (i < input.length && input[i] == 'E') {
                        val next = input.getOrNull(i + 1)
                        if (next != null && (next.isDigit() || next == '+' || next == '−' || next == '-')) {
                            i++
                            if (input[i] == '+' || input[i] == '−' || input[i] == '-') i++
                            val expStart = i
                            while (i < input.length && input[i].isDigit()) i++
                            if (i == expStart) return null
                        }
                    }
                    val numStr = input.substring(start, i).replace('−', '-')
                    val bd = try {
                        if (numStr == ".") return null
                        BigDecimal(numStr, MC)
                    } catch (_: NumberFormatException) {
                        return null
                    }
                    tokens.add(Token.Number(bd))
                }
                c == '+' || c == '−' || c == '×' || c == '÷' || c == '^' -> {
                    tokens.add(Token.Op(c))
                    i++
                }
                c == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                c == '%' -> {
                    tokens.add(Token.Percent)
                    i++
                }
                c == '!' -> {
                    tokens.add(Token.Factorial)
                    i++
                }
                c == '√' -> {
                    tokens.add(Token.Func("sqrt"))
                    i++
                }
                c == 'π' -> {
                    tokens.add(Token.Const('π'))
                    i++
                }
                c == 'e' -> {
                    tokens.add(Token.Const('e'))
                    i++
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    val word = input.substring(start, i)
                    when (word) {
                        "sin", "cos", "tan", "asin", "acos", "atan",
                        "ln", "log", "sqrt", "abs", "exp" -> tokens.add(Token.Func(word))
                        else -> return null
                    }
                }
                else -> return null
            }
        }
        return tokens
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        val result = mutableListOf<Token>()
        for (i in tokens.indices) {
            val current = tokens[i]
            if (i > 0) {
                val prev = tokens[i - 1]
                val prevEndsValue = prev is Token.Number || prev is Token.Const ||
                    prev is Token.RParen || prev is Token.Percent || prev is Token.Factorial
                val currStartsValue = current is Token.Number || current is Token.Const ||
                    current is Token.LParen || current is Token.Func
                if (prevEndsValue && currStartsValue) {
                    result.add(Token.Op('×'))
                }
            }
            result.add(current)
        }
        return result
    }

    private class CalcException(val error: CalcError) : RuntimeException()

    private class Parser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit,
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        private fun peekIsPercentAfterOperand(): Boolean {
            val saved = pos
            if (peek() !is Token.Number && peek() !is Token.Const && peek() !is Token.LParen) return false
            // Look ahead past a simple number/const/parenthesized term to see if '%' directly follows
            var depth = 0
            while (pos < tokens.size) {
                when (val t = tokens[pos]) {
                    Token.LParen -> depth++
                    Token.RParen -> {
                        if (depth == 0) break
                        depth--
                        pos++
                        if (depth == 0) break
                        continue
                    }
                    is Token.Op -> if (depth == 0) break
                    is Token.Percent -> {
                        val isPct = depth == 0
                        pos = saved
                        return isPct
                    }
                    is Token.Number, is Token.Const -> {
                        pos++
                        if (depth == 0) break
                        continue
                    }
                    else -> if (depth == 0) break
                }
                pos++
            }
            val result = pos < tokens.size && tokens[pos] is Token.Percent
            pos = saved
            return result
        }

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.symbol == '+' || t.symbol == '−')) {
                    consume()
                    val isPct = peekIsPercentAfterOperand()
                    val right = parseTerm()
                    val adjustedRight = if (isPct) {
                        // Smart calculator rule: 100 + 10% => 100 + (100 * 0.10)
                        left.multiply(right, MC)
                    } else {
                        right
                    }
                    left = if (t.symbol == '+') {
                        left.add(adjustedRight, MC)
                    } else {
                        left.subtract(adjustedRight, MC)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.symbol == '×' || t.symbol == '÷')) {
                    consume()
                    val right = parseUnary()
                    left = if (t.symbol == '×') {
                        left.multiply(right, MC)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw CalcException(CalcError.DIVIDE_BY_ZERO)
                        }
                        left.divide(right, MC)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): BigDecimal {
            val t = peek()
            if (t is Token.Op && (t.symbol == '+' || t.symbol == '−')) {
                consume()
                val operand = parseUnary()
                return if (t.symbol == '−') operand.negate() else operand
            }
            return parsePower()
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            val t = peek()
            if (t is Token.Op && t.symbol == '^') {
                consume()
                val exponent = parseUnary()
                return computePower(base, exponent)
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    Token.Percent -> {
                        consume()
                        value = value.divide(BigDecimal(100), MC)
                    }
                    Token.Factorial -> {
                        consume()
                        value = computeFactorial(value)
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): BigDecimal {
            val t = peek() ?: throw CalcException(CalcError.INVALID_EXPRESSION)
            return when (t) {
                is Token.Number -> {
                    consume()
                    t.value
                }
                is Token.Const -> {
                    consume()
                    when (t.symbol) {
                        'π' -> BigDecimal(PI, MC)
                        'e' -> BigDecimal(Math.E, MC)
                        else -> throw CalcException(CalcError.INVALID_EXPRESSION)
                    }
                }
                Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() == Token.RParen) {
                        consume()
                    } else {
                        throw CalcException(CalcError.INVALID_EXPRESSION)
                    }
                    inner
                }
                is Token.Func -> {
                    consume()
                    val arg = if (peek() == Token.LParen) {
                        consume()
                        val inner = parseExpression()
                        if (peek() == Token.RParen) consume()
                        else throw CalcException(CalcError.INVALID_EXPRESSION)
                        inner
                    } else {
                        parseUnary()
                    }
                    applyFunction(t.name, arg)
                }
                else -> throw CalcException(CalcError.INVALID_EXPRESSION)
            }
        }

        private fun applyFunction(name: String, arg: BigDecimal): BigDecimal {
            val x = arg.toDouble()
            if (x.isNaN() || x.isInfinite()) throw CalcException(CalcError.OVERFLOW)
            val resultDouble = when (name) {
                "sqrt" -> {
                    if (arg.compareTo(BigDecimal.ZERO) < 0) throw CalcException(CalcError.DOMAIN)
                    sqrt(x)
                }
                "abs" -> return arg.abs()
                "ln" -> {
                    if (x <= 0.0) throw CalcException(CalcError.DOMAIN)
                    ln(x)
                }
                "log" -> {
                    if (x <= 0.0) throw CalcException(CalcError.DOMAIN)
                    log10(x)
                }
                "exp" -> exp(x)
                "sin" -> {
                    val rad = if (angleUnit == AngleUnit.DEG) Math.toRadians(x) else x
                    sin(rad)
                }
                "cos" -> {
                    val rad = if (angleUnit == AngleUnit.DEG) Math.toRadians(x) else x
                    cos(rad)
                }
                "tan" -> {
                    if (angleUnit == AngleUnit.DEG) {
                        val mod = ((x % 180.0) + 180.0) % 180.0
                        if (abs(mod - 90.0) < 1e-10) throw CalcException(CalcError.DOMAIN)
                        tan(Math.toRadians(x))
                    } else {
                        val mod = ((x % PI) + PI) % PI
                        if (abs(mod - PI / 2.0) < 1e-10) throw CalcException(CalcError.DOMAIN)
                        tan(x)
                    }
                }
                "asin" -> {
                    if (x < -1.0 || x > 1.0) throw CalcException(CalcError.DOMAIN)
                    val rad = asin(x)
                    if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
                }
                "acos" -> {
                    if (x < -1.0 || x > 1.0) throw CalcException(CalcError.DOMAIN)
                    val rad = acos(x)
                    if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
                }
                "atan" -> {
                    val rad = atan(x)
                    if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
                }
                else -> throw CalcException(CalcError.INVALID_EXPRESSION)
            }
            return doubleToBigDecimal(resultDouble)
        }

        private fun computePower(base: BigDecimal, exponent: BigDecimal): BigDecimal {
            // Exact integer powers within a safe bound use BigDecimal
            val strippedExp = exponent.stripTrailingZeros()
            if (strippedExp.scale() <= 0) {
                val intExp = try {
                    strippedExp.intValueExact()
                } catch (_: ArithmeticException) {
                    null
                }
                if (intExp != null && intExp in -1000..1000) {
                    if (base.compareTo(BigDecimal.ZERO) == 0 && intExp < 0) {
                        throw CalcException(CalcError.DIVIDE_BY_ZERO)
                    }
                    return if (intExp >= 0) {
                        base.pow(intExp, MC)
                    } else {
                        BigDecimal.ONE.divide(base.pow(-intExp, MC), MC)
                    }
                }
            }
            val b = base.toDouble()
            val e = exponent.toDouble()
            if (b < 0.0 && floor(e) != e) throw CalcException(CalcError.DOMAIN)
            if (b == 0.0 && e < 0.0) throw CalcException(CalcError.DIVIDE_BY_ZERO)
            return doubleToBigDecimal(b.pow(e))
        }

        private fun computeFactorial(value: BigDecimal): BigDecimal {
            val stripped = value.stripTrailingZeros()
            if (stripped.compareTo(BigDecimal.ZERO) < 0 || stripped.scale() > 0) {
                throw CalcException(CalcError.DOMAIN)
            }
            val n = try {
                stripped.intValueExact()
            } catch (_: ArithmeticException) {
                throw CalcException(CalcError.OVERFLOW)
            }
            if (n > 170) throw CalcException(CalcError.OVERFLOW)
            var acc = BigDecimal.ONE
            for (k in 2..n) {
                acc = acc.multiply(BigDecimal(k), MC)
            }
            return acc
        }

        private fun doubleToBigDecimal(d: Double): BigDecimal {
            if (d.isNaN()) throw CalcException(CalcError.DOMAIN)
            if (d.isInfinite()) throw CalcException(CalcError.OVERFLOW)
            if (abs(d) < 1e-13) return BigDecimal.ZERO
            return BigDecimal(d, MathContext(13, RoundingMode.HALF_UP))
        }
    }

    private fun normalizeNumber(raw: BigDecimal): BigDecimal? {
        if (raw.abs() > MAX_ABS_VALUE) return null
        if (raw.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        // Snap near-zero floating point dust to 0
        if (raw.abs() < BigDecimal("1e-14") && raw.scale() > 14) return BigDecimal.ZERO
        // Round to 12 significant digits to eliminate 0.9999999999999999 artifacts
        val rounded = raw.round(MathContext(DISPLAY_SIGNIFICANT_DIGITS, RoundingMode.HALF_UP))
            .stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else rounded
    }

    fun formatNumber(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = value.abs()
        val isNegative = value.signum() < 0
        val prefix = if (isNegative) "−" else ""

        if (absVal >= SCI_HIGH_THRESHOLD || absVal < SCI_LOW_THRESHOLD) {
            val sci = value.abs().round(MathContext(7, RoundingMode.HALF_UP)).stripTrailingZeros()
            val plain = sci.toString()
            return prefix + plain.replace("E+", "E").replace("E-", "E−")
        }

        val plain = absVal.stripTrailingZeros().toPlainString()
        val parts = plain.split('.')
        val intWithCommas = addGroupingCommas(parts[0])
        return if (parts.size == 2) {
            "$prefix$intWithCommas.${parts[1]}"
        } else {
            "$prefix$intWithCommas"
        }
    }

    /**
     * Inserts thousands separators into numeric segments inside an expression string
     * while preserving operators, functions, and trailing decimal points.
     */
    fun formatExpressionForDisplay(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length + 8)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c.isDigit()) {
                val start = i
                while (i < raw.length && raw[i].isDigit()) i++
                val digits = raw.substring(start, i)
                // Only add grouping commas if not immediately preceded by '.' or 'E'
                val prev = if (start > 0) raw[start - 1] else null
                val inFraction = prev == '.' || hasPrecedingDotInNumber(raw, start)
                if (inFraction || prev == 'E') {
                    sb.append(digits)
                } else {
                    sb.append(addGroupingCommas(digits))
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun hasPrecedingDotInNumber(raw: String, index: Int): Boolean {
        var j = index - 1
        while (j >= 0 && raw[j].isDigit()) j--
        return j >= 0 && raw[j] == '.'
    }

    private fun addGroupingCommas(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        val firstGroup = digits.length % 3
        if (firstGroup > 0) {
            sb.append(digits, 0, firstGroup)
        }
        var i = firstGroup
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(',')
            sb.append(digits, i, i + 3)
            i += 3
        }
        return sb.toString()
    }

    /**
     * Smart parenthesis helper: closes an open '(' if unbalanced and following a value,
     * otherwise inserts '('.
     */
    fun smartParenthesis(expression: String): String {
        val openCount = expression.count { it == '(' } - expression.count { it == ')' }
        val last = expression.lastOrNull()
        val canClose = openCount > 0 && last != null &&
            (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '%' || last == '!')
        return if (canClose) ")" else "("
    }

    /**
     * Toggles the sign of the last numeric token in the expression (wrapping in (−...) when needed).
     */
    fun toggleSign(expression: String): String {
        if (expression.isEmpty()) return "−"
        // If the whole expression is wrapped in (−number) at the end, unwrap it
        val wrappedRegex = Regex("""\(−([0-9.πe]+)\)$""")
        wrappedRegex.find(expression)?.let { match ->
            return expression.substring(0, match.range.first) + match.groupValues[1]
        }
        // If just a leading negative number
        if (expression.startsWith("−") && expression.drop(1).all { it.isDigit() || it == '.' || it == 'π' || it == 'e' }) {
            return expression.drop(1)
        }
        // If expression ends with a number token
        val numberRegex = Regex("""([0-9.πe]+)$""")
        val match = numberRegex.find(expression)
        if (match != null) {
            val prefix = expression.substring(0, match.range.first)
            val num = match.value
            return if (prefix.isEmpty()) {
                "−$num"
            } else {
                "$prefix(−$num)"
            }
        }
        // If trailing lone minus, remove it
        if (expression.endsWith("(−")) {
            return expression.dropLast(2)
        }
        if (expression == "−") {
            return ""
        }
        return "$expression(−"
    }

    /**
     * Deletes the last character or entire multi-letter function token (e.g., "sin(" -> "").
     */
    fun deleteLastToken(expression: String): String {
        if (expression.isEmpty()) return ""
        val funcSuffixes = listOf(
            "asin(", "acos(", "atan(", "sqrt(",
            "sin(", "cos(", "tan(", "log(", "abs(", "exp(",
            "ln(", "√(",
        )
        for (suffix in funcSuffixes) {
            if (expression.endsWith(suffix)) {
                return expression.dropLast(suffix.length)
            }
        }
        return expression.dropLast(1)
    }

    fun isBinaryOperator(c: Char): Boolean {
        return c == '+' || c == '−' || c == '×' || c == '÷' || c == '^'
    }
}
