package com.example.engcalc.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engcalc.CalcViewModel
import com.example.engcalc.PHYSICAL_CONSTANTS
import com.example.engcalc.R

@Composable
fun HistoryDialog(vm: CalcViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.history)) },
        text = {
            if (vm.history.isEmpty()) {
                Text(stringResource(R.string.history_empty))
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(vm.history) { item ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.recall(item)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                item.expression,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text("= ${item.result}", fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = {
            if (vm.history.isNotEmpty()) {
                TextButton(onClick = { vm.clearHistory() }) { Text(stringResource(R.string.clear_history)) }
            }
        },
    )
}

@Composable
fun ConstantsDialog(vm: CalcViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.constants)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(PHYSICAL_CONSTANTS) { c ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                vm.insertConstant(c)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text("${c.name}  (${c.symbol})", fontWeight = FontWeight.Medium)
                        Text(
                            "${c.value} ${c.unit}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

private val BASES = listOf(10 to "DEC", 16 to "HEX", 8 to "OCT", 2 to "BIN")

@Composable
fun BaseDialog(initial: Long?, onDismiss: () -> Unit) {
    var radix by remember { mutableIntStateOf(10) }
    var input by remember { mutableStateOf(initial?.toString() ?: "") }
    val value = input.trim().toLongOrNull(radix)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.base_converter)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((r, name) in BASES) {
                        FilterChip(
                            selected = radix == r,
                            onClick = {
                                // re-express the current value in the newly selected base
                                input = value?.let { java.lang.Long.toString(it, r).uppercase() } ?: ""
                                radix = r
                            },
                            label = { Text(name) },
                        )
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.uppercase() },
                    label = { Text(stringResource(R.string.base_input)) },
                    singleLine = true,
                    isError = input.isNotBlank() && value == null,
                    modifier = Modifier.fillMaxWidth(),
                )
                for ((r, name) in BASES) {
                    val text = value?.let { java.lang.Long.toString(it, r).uppercase() } ?: "—"
                    Text("$name:  $text", fontSize = 16.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
