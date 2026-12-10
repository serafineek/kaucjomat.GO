package com.kaucjomat.go.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.components.AdminMachineFormDialog
import com.kaucjomat.go.ui.components.MachinePhotoThumbnail
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.OnWarningAmberContainer
import com.kaucjomat.go.ui.theme.WarningAmberContainer
import kotlinx.coroutines.launch

/**
 * Ekran panelu administratora do dodawania, edycji (w tym zdjęć) i usuwania kaucjomatów.
 */
@Composable
fun AdminMachinesScreen(
    machines: List<Machine>,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingMachine by remember { mutableStateOf<Machine?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var machineToDelete by remember { mutableStateOf<Machine?>(null) }

    AdminMachinesContent(
        machines = machines,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onAddClick = {
            editingMachine = null
            formError = null
            showFormDialog = true
        },
        onEditClick = { machine ->
            editingMachine = machine
            formError = null
            showFormDialog = true
        },
        onDeleteClick = { machine ->
            machineToDelete = machine
        },
        modifier = modifier,
    )

    if (showFormDialog) {
        AdminMachineFormDialog(
            initialMachine = editingMachine,
            isSubmitting = isSubmitting,
            errorMessage = formError,
            onDismiss = { showFormDialog = false },
            onSubmit = { input, pickedUri ->
                if (isSubmitting) return@AdminMachineFormDialog
                isSubmitting = true
                formError = null
                scope.launch {
                    val effectiveInput = if (pickedUri != null && SupabaseClientProvider.client == null) {
                        input.copy(photoUrl = pickedUri.toString())
                    } else {
                        input
                    }

                    val saveResult = AppRepositories.machineRepository.upsertMachine(effectiveInput)
                    saveResult.onSuccess { savedMachine ->
                        var photoWarning: String? = null
                        if (pickedUri != null && SupabaseClientProvider.client != null) {
                            val uploadResult = AppRepositories.photoRepository(context)
                                .uploadMachinePhoto(savedMachine.id, pickedUri)
                            uploadResult.onFailure { err ->
                                photoWarning = err.message ?: "nie udało się wysłać zdjęcia"
                            }
                        }
                        isSubmitting = false
                        showFormDialog = false
                        val baseMessage = if (input.id == null) {
                            "Dodano kaucjomat ${savedMachine.name}."
                        } else {
                            "Zapisano zmiany w ${savedMachine.name}."
                        }
                        val fullMessage = if (photoWarning != null) {
                            "$baseMessage Uwaga: $photoWarning"
                        } else {
                            baseMessage
                        }
                        snackbarHostState.showSnackbar(fullMessage)
                    }.onFailure { err ->
                        isSubmitting = false
                        formError = err.message ?: "Nie udało się zapisać kaucjomatu."
                    }
                }
            },
        )
    }

    val pendingDelete = machineToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { machineToDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Usunąć kaucjomat?") },
            text = {
                Text(
                    "Czy na pewno chcesz usunąć ${pendingDelete.name} (${pendingDelete.address})? " +
                        "Operacja usunie automat z mapy.",
                )
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    onClick = {
                        if (isSubmitting) return@TextButton
                        val target = pendingDelete
                        machineToDelete = null
                        isSubmitting = true
                        scope.launch {
                            val deleteRes = AppRepositories.machineRepository.deleteMachine(target.id)
                            isSubmitting = false
                            deleteRes
                                .onSuccess {
                                    snackbarHostState.showSnackbar("Usunięto kaucjomat ${target.name}.")
                                }
                                .onFailure { err ->
                                    snackbarHostState.showSnackbar(
                                        err.message ?: "Nie udało się usunąć kaucjomatu.",
                                    )
                                }
                        }
                    },
                ) {
                    Text("Usuń")
                }
            },
            dismissButton = {
                TextButton(onClick = { machineToDelete = null }) {
                    Text("Anuluj")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminMachinesContent(
    machines: List<Machine>,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Machine) -> Unit,
    onDeleteClick: (Machine) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Wróć",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Zarządzanie kaucjomatami",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${machines.size} automatów w bazie",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                    )
                },
                text = { Text("Dodaj kaucjomat") },
            )
        },
    ) { innerPadding ->
        if (machines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Brak kaucjomatów w bazie. Dodaj pierwszy przyciskiem poniżej.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = machines,
                    key = { it.id },
                ) { machine ->
                    AdminMachineCard(
                        machine = machine,
                        onEditClick = { onEditClick(machine) },
                        onDeleteClick = { onDeleteClick(machine) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminMachineCard(
    machine: Machine,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val (statusBg, statusFg) = when (machine.status) {
        MachineStatus.WORKING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MachineStatus.ALMOST_FULL -> WarningAmberContainer to OnWarningAmberContainer
        MachineStatus.FULL, MachineStatus.FAULT -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MachinePhotoThumbnail(
                    photoUrl = machine.photoUrl,
                    contentDescription = "Zdjęcie ${machine.name}",
                    modifier = Modifier.size(64.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = machine.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "${machine.status.label} • ${machine.fillPct}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = machine.storeName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Kod: ${machine.code} • Pojemność: ${machine.capacity} • ${machine.openingHours}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edytuj")
                }
                OutlinedButton(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Usuń")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AdminMachinesScreenPreview() {
    KaucjomatGoTheme {
        AdminMachinesContent(
            machines = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onAddClick = {},
            onEditClick = {},
            onDeleteClick = {},
        )
    }
}
