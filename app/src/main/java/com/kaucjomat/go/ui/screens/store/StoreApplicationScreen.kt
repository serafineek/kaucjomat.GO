package com.kaucjomat.go.ui.screens.store

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.StoreApplication
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.OnWarningAmberContainer
import com.kaucjomat.go.ui.theme.WarningAmberContainer
import kotlinx.coroutines.launch

/**
 * Formularz wniosku sklepu o dostęp do statystyk i alertów swojego kaucjomatu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreApplicationScreen(
    machines: List<Machine>,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var storeName by remember { mutableStateOf("") }
    var nip by remember { mutableStateOf("") }
    var selectedMachineId by remember { mutableStateOf(machines.firstOrNull()?.id) }
    val selectedMachine = remember(machines, selectedMachineId) {
        machines.firstOrNull { it.id == selectedMachineId } ?: machines.firstOrNull()
    }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var applications by remember { mutableStateOf<List<StoreApplication>>(emptyList()) }

    LaunchedEffect(refreshTick, isPreview) {
        if (!isPreview) {
            AppRepositories.storeApplicationRepository
                .observeMyApplications()
                .collect { applications = it }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Wniosek sklepu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Dostęp do statystyk i alertów automatu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Wróć",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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
                    Text(
                        text = "Złóż wniosek o dostęp do statystyk kaucjomatu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Po zatwierdzeniu wniosku przez administratora otrzymasz dostęp do statystyk zapełnienia oraz powiadomień PUSH o pełnym koszu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = storeName,
                        onValueChange = { storeName = it },
                        enabled = !isSubmitting,
                        singleLine = true,
                        label = { Text("Nazwa sklepu / firmy") },
                        placeholder = { Text("Np. Sklep Spożywczy Społem #12") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = nip,
                        onValueChange = { nip = it },
                        enabled = !isSubmitting,
                        singleLine = true,
                        label = { Text("NIP firmy") },
                        placeholder = { Text("Np. 813-345-67-89") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { if (!isSubmitting) dropdownExpanded = !dropdownExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedMachine?.let { "${it.name} (${it.address})" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            enabled = !isSubmitting,
                            label = { Text("Wybór kaucjomatu z listy") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                        ) {
                            machines.forEach { machine ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${machine.name} • ${machine.address}")
                                    },
                                    onClick = {
                                        selectedMachineId = machine.id
                                        dropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Button(
                        onClick = {
                            val targetMachine = selectedMachine ?: return@Button
                            isSubmitting = true
                            errorMessage = null
                            scope.launch {
                                val result = AppRepositories.storeApplicationRepository.submitApplication(
                                    machineId = targetMachine.id,
                                    storeName = storeName,
                                    nip = nip,
                                )
                                isSubmitting = false
                                result.onSuccess {
                                    storeName = ""
                                    nip = ""
                                    refreshTick++
                                    snackbarHostState.showSnackbar("Wniosek wysłany do administratora")
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Nie udało się wysłać wniosku"
                                }
                            }
                        },
                        enabled = !isSubmitting && selectedMachine != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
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
                            Text("Wyślij wniosek do administratora")
                        }
                    }
                }
            }

            if (applications.isNotEmpty()) {
                Text(
                    text = "ZŁOŻONE WNIOSKI",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                applications.forEach { app ->
                    ApplicationStatusCard(application = app)
                }
            }
        }
    }
}

@Composable
private fun ApplicationStatusCard(application: StoreApplication) {
    val (badgeBg, badgeText) = when (application.status) {
        ApplicationStatus.PENDING -> WarningAmberContainer to OnWarningAmberContainer
        ApplicationStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ApplicationStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = application.storeName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = application.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = "NIP: ${application.nip} • ${application.createdAtLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StoreApplicationScreenPreview() {
    KaucjomatGoTheme {
        StoreApplicationScreen(
            machines = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION),
            onNavigateBack = {},
        )
    }
}
