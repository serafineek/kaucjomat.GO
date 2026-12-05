package com.kaucjomat.go.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/**
 * Dialog potwierdzenia oznaczenia kaucjomatu jako opróżniony (reset do 0%).
 */
@Composable
fun EmptyMachineConfirmationDialog(
    machineName: String,
    isEmptying: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isEmptying) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = { Text("Oznaczyć jako opróżniony?") },
        text = {
            Text(
                "Operacja zresetuje zapełnienie automatu $machineName do 0% " +
                    "i przywróci status Sprawny dla wszystkich użytkowników na mapie.",
            )
        },
        confirmButton = {
            Button(
                enabled = !isEmptying,
                onClick = onConfirm,
            ) {
                Text("Opróżnij (0%)")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isEmptying,
                onClick = onDismiss,
            ) {
                Text("Anuluj")
            }
        },
    )
}
