package com.kaucjomat.go.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val QUICK_PRESETS = listOf(5, 15, 30)

/**
 * Dialog szybkiego raportowania liczby oddanych opakowań przez użytkownika
 * w celu szacowania zapełnienia kaucjomatu po ruchu.
 */
@Composable
fun ReturnPackagesDialog(
    machineName: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (itemsCount: Int) -> Unit,
) {
    var countText by remember { mutableStateOf("15") }
    val parsedCount = countText.trim().toIntOrNull()
    val isValid = parsedCount != null && parsedCount in 1..100

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Oddałem opakowania",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "$machineName - na tej podstawie szacujemy bieżące zapełnienie dla innych użytkowników.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = parsedCount == preset,
                            onClick = { countText = preset.toString() },
                            enabled = !isSubmitting,
                            label = {
                                Text(
                                    text = "+$preset szt.",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedTextField(
                    value = countText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 3) {
                            countText = input
                        }
                    },
                    enabled = !isSubmitting,
                    singleLine = true,
                    label = { Text("Liczba opakowań (1-100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Wpis ma charakter wyłącznie statystyczny i pomaga szacować zapełnienie automatu. Aplikacja nie wypłaca pieniędzy ani kaucji.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedCount?.let(onSubmit) },
                enabled = !isSubmitting && isValid,
                shape = RoundedCornerShape(999.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Aktualizowanie...")
                } else {
                    Text("Zapisz zwrot")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
            ) {
                Text("Anuluj")
            }
        },
    )
}
