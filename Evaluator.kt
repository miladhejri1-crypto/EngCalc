package com.example.engcalc.engine

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.acosh
import kotlin.math.asinh
import kotlin.math.atanh
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

enum class AngleMode { DEG, RAD, GRAD }

class CalcException(message: String) : Exception(message)

/**
 * Recursive-descent expression evaluator.
 *
 * Supports + - * / ^ ! % ² ³ √, implicit multiplication (2π, 3(4+1)),
 * unary minus, nested functions, auto-closing parentheses, Ans and M.
 */
class Evaluator(
    private val angleMode: AngleMode = AngleMode.DEG,
    private val ans: Double = 0.0,
    private val memory: Double = 0.0,
) {
    private enum class T { NUM, ID, OP, LP, RP, COMMA }

    private class Tok(val type: T, val text: String = "", val num: Double = 0.0)

    private var toks: List<Tok> = emptyList()
    private var pos = 0

    fun evaluate(expression: String): Double {
        toks = tokenize(expression)
        pos = 0
        if (toks.isEmpty()) throw syntax()
        val v = parseExpr()
        if (pos < toks.size) throw syntax()
        if (v.isNaN() || v.isInfinite()) throw mathError()
        return v
    }

    // ---------------------------------------------------------------- lexer

    private fun tokenize(raw: String): List<Tok> {
        val src = raw.replace('−', '-').replace('×', '*').replace('÷', '/')
        val out = ArrayList<Tok>()
        var i = 0
        while (i < src.length) {
            val c = src[i]
            when {
                c.isWhitespace() -> i++

                c in '0'..'9' || c == '.' -> {
                    val start = i
                    var dots = 0
                    while (i < src.length && (src[i] in '0'..'9' || src[i] == '.')) {
                        if (src[i] == '.') dots++
                        i++
                    }
                    if (dots > 1) throw syntax()
                    if (i < src.length && src[i] == 'E') {
                        var j = i + 1
                        if (j < src.length && (src[j] == '+' || src[j] == '-')) j++
                        if (j < src.length && src[j] in '0'..'9') {
                            while (j < src.length && src[j] in '0'..'9') j++
                            i = j
                        }
                    }
                    val text = src.substring(start, i)
                    val v = text.toDoubleOrNull() ?: throw syntax()
                    out.add(Tok(T.NUM, text, v))
                }

                c == 'π' -> {
                    out.add(Tok(T.ID, "pi"))
                    i++
                }

                c.isLetter() -> {
                    val start = i
                    while (i < src.length && src[i].isLetter() && src[i] != 'π') i++
                    var name = src.substring(start, i).lowercase()
                    if (i < src.length && src[i] in '0'..'9' && (name + src[i]) in FUNCS) {
                        name += src[i]
                        i++
                    }
                    out.add(Tok(T.ID, name))
                }

                c == '(' -> { out.add(Tok(T.LP)); i++ }
                c == ')' -> { out.add(Tok(T.RP)); i++ }
                c == ',' -> { out.add(Tok(T.COMMA)); i++ }
                c in "+-*/^!%²³√" -> { out.add(Tok(T.OP, c.toString())); i++ }

                else -> throw syntax()
            }
        }
        return out
    }

    // --------------------------------------------------------------- parser

    private fun peekOp(s: String) = pos < toks.size && toks[pos].type == T.OP && toks[pos].text == s

    private fun startsOperand(): Boolean {
        if (pos >= toks.size) return false
        val t = toks[pos]
        return t.type == T.NUM || t.type == T.ID || t.type == T.LP || (t.type == T.OP && t.text == "√")
    }

    private fun parseExpr(): Double {
        var v = parseTerm()
        while (true) {
            if (peekOp("+")) {
                pos++
                v += parseTerm()
            } else if (peekOp("-")) {
                pos++
                v -= parseTerm()
            } else break
        }
        return v
    }

    private fun parseTerm(): Double {
        var v = parseUnary()
        while (true) {
            if (peekOp("*")) {
                pos++
                v *= parseUnary()
            } else if (peekOp("/")) {
                pos++
                val d = parseUnary()
                if (d == 0.0) throw CalcException("Math Error: ÷0")
                v /= d
            } else if (startsOperand()) {
                v *= parseUnary() // implicit multiplication
            } else break
        }
        return v
    }

    private fun parseUnary(): Double {
        if (peekOp("-")) {
            pos++
            return -parseUnary()
        }
        if (peekOp("+")) {
            pos++
            return parseUnary()
        }
        return parsePower()
    }

    private fun parsePower(): Double {
        val base = parsePostfix()
        if (peekOp("^")) {
            pos++
            val exponent = parseUnary() // right-associative
            val r = base.pow(exponent)
            if (r.isNaN()) throw mathError()
            return r
        }
        return base
    }

    private fun parsePostfix(): Double {
        var v = parsePrimary()
        while (true) {
            when {
                peekOp("!") -> { pos++; v = factorial(v) }
                peekOp("%") -> { pos++; v /= 100.0 }
                peekOp("²") -> { pos++; v *= v }
                peekOp("³") -> { pos++; v = v * v * v }
                else -> return v
            }
        }
    }

    private fun parsePrimary(): Double {
        if (pos >= toks.size) throw syntax()
        val t = toks[pos++]
        return when (t.type) {
            T.NUM -> t.num
            T.LP -> {
                val v = parseExpr()
                closeParen()
                v
            }
            T.OP -> {
                if (t.text == "√") {
                    val x = parsePostfix()
                    if (x < 0) throw mathError()
                    sqrt(x)
                } else throw syntax()
            }
            T.ID -> parseIdentifier(t.text)
            else -> throw syntax()
        }
    }

    /** Accepts a closing ')' or the end of input (auto-close). */
    private fun closeParen() {
        if (pos < toks.size) {
            if (toks[pos].type == T.RP) pos++ else throw syntax()
        }
    }

    private fun parseIdentifier(name: String): Double {
        val arity = FUNCS[name]
        if (arity == null) {
            return when (name) {
                "pi" -> PI
                "e" -> E
                "ans" -> ans
                "m" -> memory
                else -> throw syntax()
            }
        }
        if (pos >= toks.size || toks[pos].type != T.LP) throw syntax()
        pos++
        val args = ArrayList<Double>()
        if (pos < toks.size && toks[pos].type == T.RP) {
            pos++
        } else if (pos < toks.size) {
            args.add(parseExpr())
            while (pos < toks.size && toks[pos].type == T.COMMA) {
                pos++
                args.add(parseExpr())
            }
            closeParen()
        }
        if (args.size != arity) throw syntax()
        return call(name, args)
    }

    // ------------------------------------------------------------ functions

    private fun call(name: String, a: List<Double>): Double {
        val x = if (a.isNotEmpty()) a[0] else 0.0
        return when (name) {
            "sin" -> clean(sin(toRad(x)))
            "cos" -> clean(cos(toRad(x)))
            "tan" -> {
                val r = toRad(x)
                if (abs(cos(r)) < 1e-12) throw mathError()
                clean(tan(r))
            }
            "asin" -> { if (abs(x) > 1) throw mathError(); clean(fromRad(asin(x))) }
            "acos" -> { if (abs(x) > 1) throw mathError(); clean(fromRad(acos(x))) }
            "atan" -> clean(fromRad(atan(x)))
            "sinh" -> clean(sinh(x))
            "cosh" -> clean(cosh(x))
            "tanh" -> clean(tanh(x))
            "asinh" -> clean(asinh(x))
            "acosh" -> { if (x < 1) throw mathError(); clean(acosh(x)) }
            "atanh" -> { if (abs(x) >= 1) throw mathError(); clean(atanh(x)) }
            "ln" -> { if (x <= 0) throw mathError(); ln(x) }
            "log" -> { if (x <= 0) throw mathError(); log10(x) }
            "log2" -> { if (x <= 0) throw mathError(); log2(x) }
            "exp" -> exp(x)
            "sqrt" -> { if (x < 0) throw mathError(); sqrt(x) }
            "cbrt" -> Math.cbrt(x)
            "abs" -> abs(x)
            "floor" -> floor(x)
            "ceil" -> ceil(x)
            "round" -> floor(x + 0.5)
            "fact" -> factorial(x)
            "npr" -> permutations(a[0], a[1])
            "ncr" -> combinations(a[0], a[1])
            "pow" -> {
                val r = a[0].pow(a[1])
                if (r.isNaN()) throw mathError()
                r
            }
            "root" -> root(a[0], a[1])
            "mod" -> {
                if (a[1] == 0.0) throw CalcException("Math Error: ÷0")
                a[0] - a[1] * floor(a[0] / a[1])
            }
            "gcd" -> gcd(toLong(a[0]), toLong(a[1])).toDouble()
            "lcm" -> {
                val p = toLong(a[0])
                val q = toLong(a[1])
                if (p == 0L || q == 0L) 0.0 else abs(p / gcd(p, q) * q).toDouble()
            }
            "rand" -> Math.random()
            else -> throw syntax()
        }
    }

    private fun toRad(x: Double): Double = when (angleMode) {
        AngleMode.DEG -> Math.toRadians(x)
        AngleMode.RAD -> x
        AngleMode.GRAD -> x * PI / 200.0
    }

    private fun fromRad(x: Double): Double = when (angleMode) {
        AngleMode.DEG -> Math.toDegrees(x)
        AngleMode.RAD -> x
        AngleMode.GRAD -> x * 200.0 / PI
    }

    /** Removes floating-point noise such as sin(180°) = 1.2e-16 or 0.49999999999999994. */
    private fun clean(v: Double): Double {
        if (v.isNaN() || v.isInfinite()) return v
        if (abs(v) < 1e-13) return 0.0
        return BigDecimal(v).round(MathContext(14)).toDouble()
    }

    private fun factorial(x: Double): Double {
        if (x < 0 || x != floor(x) || x > 170) throw mathError()
        var r = 1.0
        for (i in 2..x.toInt()) r *= i
        return r
    }

    private fun permutations(n: Double, r: Double): Double {
        checkNr(n, r)
        var res = 1.0
        for (i in 0 until r.toInt()) res *= (n - i)
        return res
    }

    private fun combinations(n: Double, r: Double): Double {
        checkNr(n, r)
        val k = minOf(r, n - r).toInt()
        var res = 1.0
        for (i in 1..k) res = res * (n - k + i) / i
        return floor(res + 0.5)
    }

    private fun checkNr(n: Double, r: Double) {
        if (n < 0 || r < 0 || r > n || n != floor(n) || r != floor(r)) throw mathError()
    }

    private fun root(x: Double, n: Double): Double {
        if (n == 0.0) throw mathError()
        if (x < 0) {
            val odd = n == floor(n) && abs(n % 2.0) == 1.0
            if (!odd) throw mathError()
            return -((-x).pow(1.0 / n))
        }
        return x.pow(1.0 / n)
    }

    private fun toLong(x: Double): Long {
        if (x != floor(x) || abs(x) > 9.0e18) throw mathError()
        return x.toLong()
    }

    private fun gcd(a: Long, b: Long): Long {
        var p = abs(a)
        var q = abs(b)
        while (q != 0L) {
            val t = p % q
            p = q
            q = t
        }
        return p
    }

    private fun syntax() = CalcException("Syntax Error")
    private fun mathError() = CalcException("Math Error")

    private companion object {
        /** function name -> number of arguments */
        val FUNCS: Map<String, Int> = mapOf(
            "sin" to 1, "cos" to 1, "tan" to 1,
            "asin" to 1, "acos" to 1, "atan" to 1,
            "sinh" to 1, "cosh" to 1, "tanh" to 1,
            "asinh" to 1, "acosh" to 1, "atanh" to 1,
            "ln" to 1, "log" to 1, "log2" to 1, "exp" to 1,
            "sqrt" to 1, "cbrt" to 1, "abs" to 1,
            "floor" to 1, "ceil" to 1, "round" to 1, "fact" to 1,
            "npr" to 2, "ncr" to 2, "pow" to 2, "root" to 2,
            "mod" to 2, "gcd" to 2, "lcm" to 2,
            "rand" to 0,
        )
    }
}
