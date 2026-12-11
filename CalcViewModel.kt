package com.example.engcalc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.engcalc.engine.AngleMode
import com.example.engcalc.engine.CalcException
import com.example.engcalc.engine.DisplayMode
import com.example.engcalc.engine.Evaluator
import com.example.engcalc.engine.Formatter
import kotlin.math.abs
import kotlin.math.floor

data class HistoryItem(val expression: String, val result: String)

class CalcViewModel : ViewModel() {

    var expression by mutableStateOf("")
        private set
    var resultText by mutableStateOf("")
        private set
    var isFinal by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var angleMode by mutableStateOf(AngleMode.DEG)
        private set
    var displayMode by mutableStateOf(DisplayMode.NORM)
        private set
    var shift by mutableStateOf(false)
        private set
    var hyp by mutableStateOf(false)
        private set
    var memory by mutableDoubleStateOf(0.0)
        private set
    var hasMemory by mutableStateOf(false)
        private set

    val history = mutableStateListOf<HistoryItem>()

    private var ans = 0.0
    private var justEvaluated = false

    // ------------------------------------------------------------- toggles

    fun toggleShift() { shift = !shift }
    fun toggleHyp() { hyp = !hyp }

    fun cycleAngle() {
        angleMode = when (angleMode) {
            AngleMode.DEG -> AngleMode.RAD
            AngleMode.RAD -> AngleMode.GRAD
            AngleMode.GRAD -> AngleMode.DEG
        }
        if (!justEvaluated) updatePreview()
    }

    fun cycleDisplay() {
        displayMode = when (displayMode) {
            DisplayMode.NORM -> DisplayMode.SCI
            DisplayMode.SCI -> DisplayMode.ENG
            DisplayMode.ENG -> DisplayMode.NORM
        }
        if (justEvaluated && error == null) {
            resultText = Formatter.format(ans, displayMode)
        } else if (!justEvaluated) {
            updatePreview()
        }
    }

    // --------------------------------------------------------------- input

    /** Inserts text and resets one-shot modifiers (2nd / HYP). */
    fun insertFunction(text: String) {
        append(text)
        shift = false
        hyp = false
    }

    fun append(text: String) {
        if (text == "E" && (justEvaluated || expression.isEmpty() || !expression.last().isDigit())) return

        if (justEvaluated) {
            justEvaluated = false
            expression = if (text.first() in "+−×÷^²³!%") "Ans" else ""
        }

        if (text == ".") {
            val tail = expression.takeLastWhile { it.isDigit() || it == '.' }
            if ('.' in tail) return
            if (tail.isEmpty()) {
                expression += "0."
                afterEdit()
                return
            }
        }

        if (text in BINARY_OPS) {
            if (expression.isEmpty()) {
                if (text != "−") return
            } else {
                val last = expression.last()
                // a trailing operator is replaced; "−" may follow × or ÷ as a sign
                val replace = if (text == "−") last == '+' || last == '−' else last in "+−×÷"
                if (replace) expression = expression.dropLast(1)
            }
        }

        expression += text
        afterEdit()
    }

    fun backspace() {
        justEvaluated = false
        if (expression.isEmpty()) return
        expression = if (FUNCTION_TAIL.containsMatchIn(expression)) {
            expression.replace(FUNCTION_TAIL, "")
        } else {
            expression.dropLast(1)
        }
        afterEdit()
    }

    fun clearAll() {
        expression = ""
        justEvaluated = false
        afterEdit()
    }

    fun insertConstant(c: PhysConst) = append("(${c.value})")

    fun recall(item: HistoryItem) {
        justEvaluated = false
        expression = item.expression
        afterEdit()
    }

    fun clearHistory() = history.clear()

    // -------------------------------------------------------------- memory

    fun memoryClear() {
        memory = 0.0
        hasMemory = false
    }

    fun memoryRecall() = append("M")

    fun memoryAdd() = memoryUpdate(+1.0)
    fun memorySubtract() = memoryUpdate(-1.0)

    private fun memoryUpdate(sign: Double) {
        val v = currentValue() ?: return
        memory += sign * v
        hasMemory = true
    }

    // ---------------------------------------------------------- evaluation

    fun evaluate() {
        if (expression.isBlank() || justEvaluated) return
        try {
            val v = compute()
            val text = Formatter.format(v, displayMode)
            history.add(0, HistoryItem(expression, text))
            if (history.size > 100) history.removeAt(history.lastIndex)
            ans = v
            resultText = text
            isFinal = true
            justEvaluated = true
            error = null
        } catch (e: CalcException) {
            error = e.message ?: "Error"
            resultText = ""
            isFinal = true
        }
    }

    /** Value of the current expression as a Long, if it is an integer (for the base converter). */
    fun valueForBase(): Long? {
        val v = currentValue() ?: return null
        return if (v == floor(v) && abs(v) < 9.0e18) v.toLong() else null
    }

    private fun currentValue(): Double? = try {
        if (justEvaluated) ans else if (expression.isBlank()) null else compute()
    } catch (e: CalcException) {
        null
    }

    private fun compute(): Double = Evaluator(angleMode, ans, memory).evaluate(expression)

    private fun afterEdit() {
        error = null
        isFinal = false
        updatePreview()
    }

    private fun updatePreview() {
        resultText = ""
        if (expression.isBlank()) return
        try {
            val text = Formatter.format(compute(), displayMode)
            if (text != expression) resultText = text
        } catch (e: CalcException) {
            // incomplete expression while typing: show nothing
        }
    }

    private companion object {
        val BINARY_OPS = setOf("+", "−", "×", "÷")
        val FUNCTION_TAIL = Regex("[A-Za-z][A-Za-z0-9]*\\($")
    }
}
