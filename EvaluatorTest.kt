package com.example.engcalc

import com.example.engcalc.engine.AngleMode
import com.example.engcalc.engine.CalcException
import com.example.engcalc.engine.DisplayMode
import com.example.engcalc.engine.Evaluator
import com.example.engcalc.engine.Formatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.math.PI

class EvaluatorTest {

    private fun ev(s: String, mode: AngleMode = AngleMode.DEG) = Evaluator(mode).evaluate(s)

    @Test fun precedence() = assertEquals(7.0, ev("1+2×3"), 1e-12)
    @Test fun parentheses() = assertEquals(9.0, ev("(1+2)×3"), 1e-12)
    @Test fun autoClose() = assertEquals(3.0, ev("(1+2"), 1e-12)
    @Test fun unaryMinusPower() = assertEquals(-4.0, ev("-2^2"), 1e-12)
    @Test fun powerRightAssoc() = assertEquals(512.0, ev("2^3^2"), 1e-12)
    @Test fun negativeExponent() = assertEquals(0.125, ev("2^-3"), 1e-12)
    @Test fun factorial() = assertEquals(120.0, ev("5!"), 1e-12)
    @Test fun percent() = assertEquals(0.5, ev("50%"), 1e-12)
    @Test fun implicitMultiplication() = assertEquals(2 * PI, ev("2π"), 1e-12)
    @Test fun implicitBeforeParen() = assertEquals(12.0, ev("3(4)"), 1e-12)
    @Test fun scientificNotation() = assertEquals(1.5e-3, ev("1.5E-3"), 1e-15)
    @Test fun sqrtSymbol() = assertEquals(3.0, ev("√(9)"), 1e-12)
    @Test fun squareSuffix() = assertEquals(25.0, ev("5²"), 1e-12)
    @Test fun combinatorics() {
        assertEquals(10.0, ev("nCr(5,2)"), 1e-12)
        assertEquals(20.0, ev("nPr(5,2)"), 1e-12)
    }
    @Test fun gcdLcm() {
        assertEquals(6.0, ev("gcd(12,18)"), 1e-12)
        assertEquals(36.0, ev("lcm(12,18)"), 1e-12)
    }
    @Test fun modulo() = assertEquals(2.0, ev("mod(-7,3)"), 1e-12)
    @Test fun cubeRootNegative() = assertEquals(-2.0, ev("root(-8,3)"), 1e-12)

    @Test fun trigDegrees() {
        assertEquals(0.5, ev("sin(30)"), 1e-12)
        assertEquals(0.0, ev("cos(90)"), 0.0)
        assertEquals(1.0, ev("tan(45)"), 1e-12)
        assertEquals(30.0, ev("asin(0.5)"), 1e-9)
    }
    @Test fun trigRadians() = assertEquals(1.0, ev("sin(π/2)", AngleMode.RAD), 1e-12)
    @Test fun trigGradians() = assertEquals(1.0, ev("sin(100)", AngleMode.GRAD), 1e-12)
    @Test fun logs() {
        assertEquals(2.0, ev("log(100)"), 1e-12)
        assertEquals(1.0, ev("ln(e)"), 1e-12)
        assertEquals(3.0, ev("log2(8)"), 1e-12)
    }
    @Test fun answerAndMemory() {
        assertEquals(15.0, Evaluator(AngleMode.DEG, ans = 10.0).evaluate("Ans+5"), 1e-12)
        assertEquals(6.0, Evaluator(AngleMode.DEG, memory = 3.0).evaluate("M×2"), 1e-12)
    }

    @Test fun divisionByZero() {
        assertThrows(CalcException::class.java) { ev("1÷0") }
    }
    @Test fun tan90() {
        assertThrows(CalcException::class.java) { ev("tan(90)") }
    }
    @Test fun syntaxError() {
        assertThrows(CalcException::class.java) { ev("2+×3") }
        assertThrows(CalcException::class.java) { ev("1.2.3") }
        assertThrows(CalcException::class.java) { ev("sin(") }
    }

    @Test fun formatNormal() {
        assertEquals("0.3", Formatter.format(0.1 + 0.2, DisplayMode.NORM))
        assertEquals("1000", Formatter.format(1000.0, DisplayMode.NORM))
        assertEquals("-12.5", Formatter.format(-12.5, DisplayMode.NORM))
    }
    @Test fun formatScientific() {
        assertEquals("1.2345E4", Formatter.format(12345.0, DisplayMode.SCI))
        assertEquals("1E12", Formatter.format(1e12, DisplayMode.NORM))
    }
    @Test fun formatEngineering() {
        assertEquals("12.345E3", Formatter.format(12345.0, DisplayMode.ENG))
        assertEquals("470E-6", Formatter.format(0.00047, DisplayMode.ENG))
    }
}
