package com.kaucjomat.go.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.domain.repository.UgcTargetType

/**
 * Dialog zgłaszania nieodpowiednich treści użytkowników (opinii lub zdjęcia) do moderacji - wymóg Google Play UGC.
 */
@Composable
fun ReportContentDialog(
    targetType: UgcTargetType,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String?) -> Unit,
) {
    val reasons = remember(targetType) {
        if (targetType == UgcTargetType.REVIEW) {
            listOf(
                "Spam lub reklama",
                "Treść obraźliwa lub wulgarna",
                "Nieprawdziwa informacja",
                "Inny powód",
            )
        } else {
            listOf(
                "Zdjęcie nie przedstawia kaucjomatu",
                "Treść nieodpowiednia lub wulgarna",
                "Narusza prywatność (np. twarze, tablice)",
                "Inny powód",
            )
        }
    }
    var selectedReason by remember(reasons) { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (targetType == UgcTargetType.REVIEW) {
                    "Zgłoś opinię do moderacji"
                } else {
                    "Zgłoś zdjęcie do moderacji"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Wybierz powód zgłoszenia. Administrator zweryfikuje treść i usunie naruszenia zasad społeczności.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedReason == reason,
                                enabled = !isSubmitting,
                                role = Role.RadioButton,
                                onClick = { selectedReason = reason },
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = null,
                            enabled = !isSubmitting,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(500) },
                    enabled = !isSubmitting,
                    label = { Text("Dodatkowe informacje (opcjonalnie)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = { onSubmit(selectedReason, details.trim().takeIf { it.isNotBlank() }) },
                shape = RoundedCornerShape(999.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wysyłanie...")
                } else {
                    Text("Wyślij zgłoszenie")
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
            ) {
                Text("Anuluj")
            }
        },
    )
}
