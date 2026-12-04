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
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
 * Ekran panelu administratora do weryfikacji, akceptacji i odrzucania wniosków sklepów.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminRequestsScreen(
    machines: List<Machine>,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var applications by remember { mutableStateOf<List<StoreApplication>>(emptyList()) }
    var processingId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(isPreview) {
        if (!isPreview) {
            AppRepositories.storeApplicationRepository
                .observeAllApplications()
                .collect { applications = it }
        }
    }

    val machineById = remember(machines) { machines.associateBy { it.id } }
    val pendingCount = remember(applications) {
        applications.count { it.status == ApplicationStatus.PENDING }
    }
    val orderedApplications = remember(applications) {
        applications.sortedBy { it.status != ApplicationStatus.PENDING }
    }

    AdminRequestsContent(
        applications = orderedApplications,
        machineById = machineById,
        pendingCount = pendingCount,
        processingId = processingId,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onReview = { application, approved ->
            scope.launch {
                processingId = application.id
                val result = AppRepositories.storeApplicationRepository.reviewApplication(
                    applicationId = application.id,
                    approved = approved,
                )
                processingId = null
                result.onSuccess {
                    val actionText = if (approved) {
                        "Zaakceptowano dostęp dla ${application.storeName}."
                    } else {
                        "Odrzucono wniosek ${application.storeName}."
                    }
                    snackbarHostState.showSnackbar(actionText)
                }.onFailure { error ->
                    snackbarHostState.showSnackbar(
                        error.message ?: "Nie udało się zapisać decyzji administratora.",
                    )
                }
            }
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminRequestsContent(
    applications: List<StoreApplication>,
    machineById: Map<Long, Machine>,
    pendingCount: Int,
    processingId: Long?,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onReview: (StoreApplication, Boolean) -> Unit,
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
                            text = "Panel Administratora",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Weryfikacja wniosków o dostęp do statystyk",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Text(
                            text = formatPendingCountLabel(pendingCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (applications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Brak wniosków sklepów do rozpatrzenia.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = applications,
                    key = { it.id },
                ) { application ->
                    AdminRequestCard(
                        application = application,
                        machine = machineById[application.machineId],
                        isProcessing = processingId == application.id,
                        onApprove = { onReview(application, true) },
                        onReject = { onReview(application, false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminRequestCard(
    application: StoreApplication,
    machine: Machine?,
    isProcessing: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val (badgeBg, badgeFg, badgeLabel) = when (application.status) {
        ApplicationStatus.PENDING -> Triple(
            WarningAmberContainer,
            OnWarningAmberContainer,
            "Oczekuje",
        )
        ApplicationStatus.APPROVED -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Zaakceptowany",
        )
        ApplicationStatus.REJECTED -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "Odrzucony",
        )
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = application.storeName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "NIP: ${application.nip} • Złożono: ${application.createdAtLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val machineLabel = if (machine != null) {
                        "Dotyczy: ${machine.name} • ${machine.address}"
                    } else {
                        "Dotyczy: Kaucjomat #${application.machineId}"
                    }
                    Text(
                        text = machineLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (application.status == ApplicationStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onApprove,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Zatwierdź dostęp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Odrzuć",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

private fun formatPendingCountLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        count == 1 -> "1 oczekujący"
        mod10 in 2..4 && mod100 !in 12..14 -> "$count oczekujące"
        else -> "$count oczekujących"
    }
}

@Preview(showBackground = true)
@Composable
private fun AdminRequestsScreenPreview() {
    val sampleMachines = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)
    val sampleApps = listOf(
        StoreApplication(
            id = 1L,
            machineId = 11L,
            storeName = "Lidl Polska Sp. z o.o.",
            nip = "781-189-73-58",
            status = ApplicationStatus.PENDING,
            createdAtLabel = "Dzisiaj, 09:40",
        ),
        StoreApplication(
            id = 2L,
            machineId = 19L,
            storeName = "Kaufland Markety",
            nip = "899-236-72-73",
            status = ApplicationStatus.APPROVED,
            createdAtLabel = "Wczoraj, 16:10",
        ),
    )
    KaucjomatGoTheme {
        AdminRequestsContent(
            applications = sampleApps,
            machineById = sampleMachines.associateBy { it.id },
            pendingCount = 1,
            processingId = null,
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onReview = { _, _ -> },
        )
    }
}
