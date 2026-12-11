package com.example.engcalc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.abs

enum class DisplayMode { NORM, SCI, ENG }

object Formatter {

    fun format(v: Double, mode: DisplayMode): String {
        if (v.isNaN() || v.isInfinite()) return "Math Error"
        if (v == 0.0) return "0"
        val a = abs(v)
        return when (mode) {
            DisplayMode.NORM -> if (a >= 1e12 || a < 1e-9) scientific(v, false) else plain(v)
            DisplayMode.SCI -> scientific(v, false)
            DisplayMode.ENG -> scientific(v, true)
        }
    }

    private fun plain(v: Double): String =
        BigDecimal(v).round(MathContext(12)).stripTrailingZeros().toPlainString()

    /** 1.2345E5 style; with [engineering] the exponent is a multiple of 3. */
    private fun scientific(v: Double, engineering: Boolean): String {
        val s = String.format(Locale.US, "%.9E", abs(v))
        val idx = s.indexOf('E')
        var exponent = s.substring(idx + 1).toInt()
        var mantissa = BigDecimal(s.substring(0, idx))
        if (engineering) {
            val shift = ((exponent % 3) + 3) % 3
            exponent -= shift
            mantissa = mantissa.movePointRight(shift)
        }
        val m = mantissa.stripTrailingZeros().toPlainString()
        return (if (v < 0) "-" else "") + m + "E" + exponent
    }
}
