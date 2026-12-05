package com.kaucjomat.go.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.location.UserLocation
import java.util.Locale

/**
 * Dialog zgłaszania nowego (brakującego na mapie) kaucjomatu do weryfikacji administratora.
 */
@Composable
fun ProposeMachineDialog(
    initialLocation: UserLocation,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        note: String?,
    ) -> Unit,
) {
    var storeName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var latText by remember(initialLocation) {
        mutableStateOf(String.format(Locale.US, "%.5f", initialLocation.latitude))
    }
    var lngText by remember(initialLocation) {
        mutableStateOf(String.format(Locale.US, "%.5f", initialLocation.longitude))
    }
    var openingHours by remember { mutableStateOf("06:00-22:00") }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val effectiveError = localError ?: errorMessage

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Zgłoś brakujący kaucjomat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Jeśli w tym miejscu stoi już automat, którego nie ma na mapie, prześlij zgłoszenie do akceptacji administratora.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Sklep / sieć (np. Biedronka)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Adres i miasto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Szerokość (lat)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Długość (lng)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = openingHours,
                    onValueChange = { openingHours = it },
                    label = { Text("Godziny otwarcia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Uwagi (opcjonalnie)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!effectiveError.isNullOrBlank()) {
                    Text(
                        text = effectiveError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val parsedLat = latText.replace(',', '.').toDoubleOrNull()
                    val parsedLng = lngText.replace(',', '.').toDoubleOrNull()
                    if (parsedLat == null || parsedLng == null) {
                        localError = "Podaj poprawne współrzędne GPS."
                        return@Button
                    }
                    localError = null
                    onSubmit(
                        storeName,
                        address,
                        parsedLat,
                        parsedLng,
                        openingHours,
                        note.takeIf { it.isNotBlank() },
                    )
                },
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(16.dp),
                        strokeWidth = 2.dp,
                    )
                }
                Text("Wyślij do admina")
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
