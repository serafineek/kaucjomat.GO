package com.kaucjomat.go.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.kaucjomat.go.data.remote.GooglePlacePhotoResolver
import com.kaucjomat.go.data.remote.LocationPhotoResolver
import com.kaucjomat.go.location.UserLocation
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * Dialog zgłaszania nowego (brakującego na mapie) kaucjomatu przez zalogowanego użytkownika.
 * Zdjęcia z aparatu/galerii są przesyłane jako osobne `Uri` do uploadu w Supabase Storage
 * (nigdy nie trafiają do bazy jako lokalny `content://` ani adres z `?key=`).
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
        remotePhotoUrl: String?,
        localPhotoUri: Uri?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var storeName by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var latText by rememberSaveable(initialLocation) {
        mutableStateOf(String.format(Locale.US, "%.5f", initialLocation.latitude))
    }
    var lngText by rememberSaveable(initialLocation) {
        mutableStateOf(String.format(Locale.US, "%.5f", initialLocation.longitude))
    }
    var openingHours by rememberSaveable { mutableStateOf("06:00-22:00") }
    var note by rememberSaveable { mutableStateOf("") }
    var googlePhotoUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var checkingGooglePhoto by remember { mutableStateOf(false) }
    var userPhotoUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val userPhotoUri = remember(userPhotoUriString) { userPhotoUriString?.let(Uri::parse) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            userPhotoUriString = uri.toString()
            localError = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val pending = pendingCameraUriString
        pendingCameraUriString = null
        if (success && pending != null) {
            userPhotoUriString = pending
            localError = null
        }
    }

    val parsedLatPreview = latText.replace(',', '.').toDoubleOrNull()
    val parsedLngPreview = lngText.replace(',', '.').toDoubleOrNull()
    val coordsValid = parsedLatPreview != null && parsedLngPreview != null &&
        parsedLatPreview.isFinite() && parsedLngPreview.isFinite() &&
        parsedLatPreview in -90.0..90.0 && parsedLngPreview in -180.0..180.0

    val canCheckGoogle = !isSubmitting &&
        GooglePlacePhotoResolver.isConfigured &&
        storeName.trim().length >= 3 &&
        address.trim().length >= 4 &&
        coordsValid &&
        userPhotoUri == null &&
        !checkingGooglePhoto

    val previewPhotoUrl = userPhotoUriString ?: googlePhotoUrl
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
                    .heightIn(max = 460.dp)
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
                    enabled = !isSubmitting,
                    label = { Text("Sklep / sieć (np. Biedronka)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    enabled = !isSubmitting,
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
                        enabled = !isSubmitting,
                        label = { Text("Szerokość (lat)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        enabled = !isSubmitting,
                        label = { Text("Długość (lng)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = openingHours,
                    onValueChange = { openingHours = it },
                    enabled = !isSubmitting,
                    label = { Text("Godziny otwarcia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    enabled = !isSubmitting,
                    label = { Text("Uwagi (opcjonalnie)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Sekcja zdjęcia: bezpieczny podgląd przez Edge Function albo aparat/galeria
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MachinePhotoThumbnail(
                            photoUrl = previewPhotoUrl,
                            contentDescription = "Podgląd zdjęcia zgłoszenia",
                            modifier = Modifier.size(64.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val photoStatusText = when {
                                userPhotoUri != null -> "Dodano własne zdjęcie lokalizacji"
                                checkingGooglePhoto -> "Szukanie zdjęcia okolicy..."
                                googlePhotoUrl != null -> "Znaleziono zdjęcie lokalizacji (możesz też dodać własne)"
                                else -> "Zrób zdjęcie, wybierz z galerii lub sprawdź podgląd okolicy (opcjonalnie):"
                            }
                            Text(
                                text = photoStatusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (googlePhotoUrl != null || userPhotoUri != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    if (GooglePlacePhotoResolver.isConfigured && userPhotoUri == null) {
                        OutlinedButton(
                            enabled = canCheckGoogle,
                            onClick = {
                                val lat = parsedLatPreview ?: return@OutlinedButton
                                val lng = parsedLngPreview ?: return@OutlinedButton
                                if (!coordsValid) return@OutlinedButton
                                scope.launch {
                                    checkingGooglePhoto = true
                                    googlePhotoUrl = LocationPhotoResolver.resolveProposalPreviewUrl(
                                        storeName = storeName.trim(),
                                        address = address.trim(),
                                        latitude = lat,
                                        longitude = lng,
                                    )
                                    checkingGooglePhoto = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ImageSearch,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (checkingGooglePhoto) "Sprawdzanie..." else "Sprawdź podgląd okolicy (Mapillary)",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            enabled = !isSubmitting,
                            onClick = {
                                try {
                                    val cameraDir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
                                    val tempFile = File(cameraDir, "proposal_${System.currentTimeMillis()}.jpg")
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        tempFile,
                                    )
                                    pendingCameraUriString = uri.toString()
                                    cameraLauncher.launch(uri)
                                } catch (_: ActivityNotFoundException) {
                                    pendingCameraUriString = null
                                    localError = "To urządzenie nie ma dostępnej aplikacji aparatu."
                                } catch (_: Exception) {
                                    pendingCameraUriString = null
                                    localError = "Nie udało się uruchomić aparatu."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Aparat",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        OutlinedButton(
                            enabled = !isSubmitting,
                            onClick = {
                                runCatching {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }.onFailure {
                                    localError = "Nie udało się otworzyć galerii."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Galeria",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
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
                    if (storeName.trim().length < 2 || address.trim().length < 3) {
                        localError = "Podaj nazwę sklepu oraz dokładny adres."
                        return@Button
                    }
                    val parsedLat = latText.replace(',', '.').toDoubleOrNull()
                    val parsedLng = lngText.replace(',', '.').toDoubleOrNull()
                    if (parsedLat == null || parsedLng == null ||
                        !parsedLat.isFinite() || !parsedLng.isFinite() ||
                        parsedLat !in -90.0..90.0 || parsedLng !in -180.0..180.0
                    ) {
                        localError = "Podaj poprawne współrzędne GPS (-90..90, -180..180)."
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
                        googlePhotoUrl,
                        userPhotoUri,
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
