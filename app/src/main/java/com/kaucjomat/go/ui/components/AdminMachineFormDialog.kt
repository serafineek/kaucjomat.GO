package com.kaucjomat.go.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.repository.MachineUpsertInput
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION

/**
 * Formularz modalny dodawania lub edycji kaucjomatu (wraz z wyborem zdjęcia).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminMachineFormDialog(
    initialMachine: Machine?,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (MachineUpsertInput, Uri?) -> Unit,
) {
    var code by remember(initialMachine) { mutableStateOf(initialMachine?.code ?: "#21") }
    var name by remember(initialMachine) { mutableStateOf(initialMachine?.name ?: "") }
    var storeName by remember(initialMachine) { mutableStateOf(initialMachine?.storeName ?: "") }
    var address by remember(initialMachine) { mutableStateOf(initialMachine?.address ?: "") }
    var latitudeText by remember(initialMachine) {
        mutableStateOf((initialMachine?.latitude ?: DEFAULT_USER_LOCATION.latitude).toString())
    }
    var longitudeText by remember(initialMachine) {
        mutableStateOf((initialMachine?.longitude ?: DEFAULT_USER_LOCATION.longitude).toString())
    }
    var openingHours by remember(initialMachine) {
        mutableStateOf(initialMachine?.openingHours ?: "06:00-22:00")
    }
    var capacityText by remember(initialMachine) {
        mutableStateOf((initialMachine?.capacity ?: 500).toString())
    }
    var fillPctText by remember(initialMachine) {
        mutableStateOf((initialMachine?.fillPct ?: 0).toString())
    }
    var status by remember(initialMachine) {
        mutableStateOf(initialMachine?.status ?: MachineStatus.WORKING)
    }
    var photoUrl by remember(initialMachine) {
        mutableStateOf(initialMachine?.photoUrl.orEmpty())
    }
    var selectedImageUri by remember(initialMachine) { mutableStateOf<Uri?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    val effectiveError = localError ?: errorMessage

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (initialMachine == null) "Dodaj kaucjomat" else "Edytuj kaucjomat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Kod") },
                        singleLine = true,
                        modifier = Modifier.weight(0.35f),
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nazwa na mapie") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f),
                    )
                }

                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Sklep (np. Biedronka, ul. Rejtana 25)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Adres") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = latitudeText,
                        onValueChange = { latitudeText = it },
                        label = { Text("Szerokość (lat)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = longitudeText,
                        onValueChange = { longitudeText = it },
                        label = { Text("Długość (lng)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = openingHours,
                        onValueChange = { openingHours = it },
                        label = { Text("Godziny otwarcia") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it },
                        label = { Text("Pojemność") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                    )
                }

                OutlinedTextField(
                    value = fillPctText,
                    onValueChange = { fillPctText = it },
                    label = { Text("Zapełnienie (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Status automatu",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MachineStatus.entries.forEach { option ->
                            FilterChip(
                                selected = status == option,
                                onClick = { status = option },
                                label = { Text(option.label) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Zdjęcie kaucjomatu",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MachinePhotoThumbnail(
                            photoUrl = selectedImageUri?.toString() ?: photoUrl.ifBlank { null },
                            contentDescription = "Podgląd zdjęcia kaucjomatu",
                            modifier = Modifier.size(64.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Wybierz z galerii")
                            }
                            if (selectedImageUri != null) {
                                Text(
                                    text = "Wybrano nowe zdjęcie do wysłania",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = photoUrl,
                        onValueChange = { photoUrl = it },
                        label = { Text("Lub wklej URL zdjęcia (opcjonalnie)") },
                        singleLine = true,
                        trailingIcon = {
                            if (photoUrl.isNotBlank()) {
                                IconButton(onClick = { photoUrl = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Clear,
                                        contentDescription = "Wyczyść adres zdjęcia",
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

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
                    val parsedLat = latitudeText.replace(',', '.').toDoubleOrNull()
                    val parsedLng = longitudeText.replace(',', '.').toDoubleOrNull()
                    val parsedCapacity = capacityText.toIntOrNull()
                    val parsedFill = fillPctText.toIntOrNull()
                    val cleanPhoto = photoUrl.trim().ifBlank { null }

                    if (parsedLat == null || parsedLng == null ||
                        !parsedLat.isFinite() || !parsedLng.isFinite() ||
                        parsedLat !in -90.0..90.0 || parsedLng !in -180.0..180.0
                    ) {
                        localError = "Podaj poprawne współrzędne GPS (-90..90, -180..180)."
                        return@Button
                    }
                    if (parsedCapacity == null || parsedCapacity <= 0) {
                        localError = "Pojemność musi być dodatnią liczbą całkowitą."
                        return@Button
                    }
                    if (parsedFill == null || parsedFill !in 0..100) {
                        localError = "Zapełnienie musi mieścić się w zakresie 0–100%."
                        return@Button
                    }
                    if (cleanPhoto != null && !cleanPhoto.startsWith("https://")) {
                        localError = "Adres URL zdjęcia musi zaczynać się od https://."
                        return@Button
                    }

                    localError = null
                    onSubmit(
                        MachineUpsertInput(
                            id = initialMachine?.id,
                            code = code,
                            name = name,
                            storeName = storeName,
                            address = address,
                            latitude = parsedLat,
                            longitude = parsedLng,
                            status = status,
                            fillPct = parsedFill,
                            openingHours = openingHours,
                            capacity = parsedCapacity,
                            photoUrl = cleanPhoto,
                        ),
                        selectedImageUri,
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
                Text(if (initialMachine == null) "Dodaj" else "Zapisz zmiany")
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
