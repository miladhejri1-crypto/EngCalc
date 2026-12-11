package com.example.engcalc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engcalc.CalcViewModel
import com.example.engcalc.R

enum class Panel { NONE, HISTORY, CONSTANTS, BASE }

private enum class KeyStyle { NUMBER, FUNCTION, OPERATOR, EQUALS, CLEAR, TOGGLE }

@Composable
fun CalculatorScreen(vm: CalcViewModel = viewModel()) {
    var panel by remember { mutableStateOf(Panel.NONE) }

    // A calculator keypad must not be mirrored in RTL locales (e.g. Persian).
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Display(
                vm = vm,
                modifier = Modifier.weight(2.2f),
                onHistory = { panel = Panel.HISTORY },
                onBase = { panel = Panel.BASE },
            )
            Keypad(
                vm = vm,
                onConstants = { panel = Panel.CONSTANTS },
                modifier = Modifier.weight(10f),
            )
        }
    }

    when (panel) {
        Panel.HISTORY -> HistoryDialog(vm) { panel = Panel.NONE }
        Panel.CONSTANTS -> ConstantsDialog(vm) { panel = Panel.NONE }
        Panel.BASE -> BaseDialog(initial = vm.valueForBase()) { panel = Panel.NONE }
        Panel.NONE -> Unit
    }
}

// ------------------------------------------------------------------ display

@Composable
private fun Display(
    vm: CalcViewModel,
    modifier: Modifier,
    onHistory: () -> Unit,
    onBase: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val status = buildList {
        add(vm.angleMode.name)
        add(vm.displayMode.name)
        if (vm.shift) add("2nd")
        if (vm.hyp) add("HYP")
        if (vm.hasMemory) add("M")
    }.joinToString("  ·  ")

    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(status, color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onHistory) { Text(stringResource(R.string.history)) }
            TextButton(onClick = onBase) { Text("BASE") }
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            val exprLen = vm.expression.length
            Text(
                text = vm.expression.ifEmpty { "0" },
                color = if (vm.isFinal) cs.onSurfaceVariant else cs.onSurface,
                fontSize = when {
                    exprLen > 36 -> 20.sp
                    exprLen > 24 -> 24.sp
                    exprLen > 14 -> 30.sp
                    else -> 38.sp
                },
                textAlign = TextAlign.End,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )

            val err = vm.error
            val shown = err ?: vm.resultText
            val big = vm.isFinal || err != null
            Text(
                text = shown.ifEmpty { " " },
                color = when {
                    err != null -> cs.error
                    vm.isFinal -> cs.primary
                    else -> cs.onSurfaceVariant
                },
                fontSize = when {
                    !big -> 24.sp
                    shown.length > 18 -> 26.sp
                    shown.length > 12 -> 34.sp
                    else -> 44.sp
                },
                fontWeight = if (big) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

// ------------------------------------------------------------------- keypad

@Composable
private fun Keypad(vm: CalcViewModel, onConstants: () -> Unit, modifier: Modifier) {
    val s = vm.shift
    val h = vm.hyp

    // label and inserted text of sin / cos / tan with the 2nd and HYP modifiers applied
    fun trig(base: String): Pair<String, String> {
        val label = base + (if (h) "h" else "") + (if (s) "⁻¹" else "")
        val fn = (if (s) "a" else "") + base + (if (h) "h" else "")
        return label to "$fn("
    }

    Column(
        modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeyRow {
            Key("2nd", KeyStyle.TOGGLE, selected = vm.shift) { vm.toggleShift() }
            Key("HYP", KeyStyle.TOGGLE, selected = vm.hyp) { vm.toggleHyp() }
            Key(vm.angleMode.name, KeyStyle.TOGGLE) { vm.cycleAngle() }
            Key(vm.displayMode.name, KeyStyle.TOGGLE) { vm.cycleDisplay() }
            Key("CONST", KeyStyle.TOGGLE) { onConstants() }
        }
        KeyRow {
            for (b in listOf("sin", "cos", "tan")) {
                val (label, text) = trig(b)
                Key(label, KeyStyle.FUNCTION) { vm.insertFunction(text) }
            }
            Key(if (s) "eˣ" else "ln", KeyStyle.FUNCTION) { vm.insertFunction(if (s) "exp(" else "ln(") }
            Key(if (s) "10ˣ" else "log", KeyStyle.FUNCTION) { vm.insertFunction(if (s) "10^(" else "log(") }
        }
        KeyRow {
            Key(if (s) "√" else "x²", KeyStyle.FUNCTION) { vm.insertFunction(if (s) "√(" else "²") }
            Key(if (s) "ʸ√x" else "xʸ", KeyStyle.FUNCTION) { vm.insertFunction(if (s) "root(" else "^") }
            Key(if (s) "∛" else "x⁻¹", KeyStyle.FUNCTION) { vm.insertFunction(if (s) "cbrt(" else "^(-1)") }
            Key(if (s) "nPr" else "n!", KeyStyle.FUNCTION) { vm.insertFunction(if (s) "nPr(" else "!") }
            Key(if (s) "nCr" else "|x|", KeyStyle.FUNCTION) { vm.insertFunction(if (s) "nCr(" else "abs(") }
        }
        KeyRow {
            Key("(", KeyStyle.FUNCTION) { vm.append("(") }
            Key(")", KeyStyle.FUNCTION) { vm.append(")") }
            Key(",", KeyStyle.FUNCTION) { vm.append(",") }
            Key("π", KeyStyle.FUNCTION) { vm.append("π") }
            Key("e", KeyStyle.FUNCTION) { vm.append("e") }
        }
        KeyRow {
            Key("MC", KeyStyle.FUNCTION) { vm.memoryClear() }
            Key("MR", KeyStyle.FUNCTION) { vm.memoryRecall() }
            Key("M+", KeyStyle.FUNCTION) { vm.memoryAdd() }
            Key("M−", KeyStyle.FUNCTION) { vm.memorySubtract() }
            Key("Ans", KeyStyle.FUNCTION) { vm.append("Ans") }
        }

        KeyRow {
            Key("AC", KeyStyle.CLEAR, 20.sp) { vm.clearAll() }
            Key("⌫", KeyStyle.OPERATOR, 20.sp) { vm.backspace() }
            Key(if (s) "mod" else "%", KeyStyle.OPERATOR, 20.sp) { vm.insertFunction(if (s) "mod(" else "%") }
            Key("÷", KeyStyle.OPERATOR, 24.sp) { vm.append("÷") }
        }
        KeyRow {
            Key("7", KeyStyle.NUMBER, 24.sp) { vm.append("7") }
            Key("8", KeyStyle.NUMBER, 24.sp) { vm.append("8") }
            Key("9", KeyStyle.NUMBER, 24.sp) { vm.append("9") }
            Key("×", KeyStyle.OPERATOR, 24.sp) { vm.append("×") }
        }
        KeyRow {
            Key("4", KeyStyle.NUMBER, 24.sp) { vm.append("4") }
            Key("5", KeyStyle.NUMBER, 24.sp) { vm.append("5") }
            Key("6", KeyStyle.NUMBER, 24.sp) { vm.append("6") }
            Key("−", KeyStyle.OPERATOR, 24.sp) { vm.append("−") }
        }
        KeyRow {
            Key("1", KeyStyle.NUMBER, 24.sp) { vm.append("1") }
            Key("2", KeyStyle.NUMBER, 24.sp) { vm.append("2") }
            Key("3", KeyStyle.NUMBER, 24.sp) { vm.append("3") }
            Key("+", KeyStyle.OPERATOR, 24.sp) { vm.append("+") }
        }
        KeyRow {
            Key("0", KeyStyle.NUMBER, 24.sp) { vm.append("0") }
            Key(".", KeyStyle.NUMBER, 24.sp) { vm.append(".") }
            Key("EXP", KeyStyle.OPERATOR, 18.sp) { vm.append("E") }
            Key("=", KeyStyle.EQUALS, 28.sp) { vm.evaluate() }
        }
    }
}

@Composable
private fun ColumnScope.KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .weight(1f),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun RowScope.Key(
    label: String,
    style: KeyStyle,
    fontSize: TextUnit = 15.sp,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val (bg, fg) = when (style) {
        KeyStyle.NUMBER -> cs.surfaceContainerHighest to cs.onSurface
        KeyStyle.FUNCTION -> cs.surfaceContainerHigh to cs.onSurface
        KeyStyle.OPERATOR -> cs.secondaryContainer to cs.onSecondaryContainer
        KeyStyle.EQUALS -> cs.primary to cs.onPrimary
        KeyStyle.CLEAR -> cs.errorContainer to cs.onErrorContainer
        KeyStyle.TOGGLE ->
            if (selected) cs.tertiary to cs.onTertiary
            else cs.surfaceContainerLow to cs.onSurfaceVariant
    }
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = fontSize,
            fontWeight = if (style == KeyStyle.FUNCTION || style == KeyStyle.TOGGLE) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
        )
    }
}
