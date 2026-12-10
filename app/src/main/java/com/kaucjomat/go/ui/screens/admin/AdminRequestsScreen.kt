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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineProposal
import com.kaucjomat.go.domain.model.StoreApplication
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.OnWarningAmberContainer
import com.kaucjomat.go.ui.theme.WarningAmberContainer
import kotlinx.coroutines.launch

/**
 * Ekran panelu administratora do weryfikacji wniosków sklepów oraz propozycji nowych kaucjomatów.
 */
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
    var proposals by remember { mutableStateOf<List<MachineProposal>>(emptyList()) }
    var processingAppIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var processingProposalIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPreview) {
        if (!isPreview) {
            AppRepositories.storeApplicationRepository
                .observeAllApplications()
                .collect { applications = it }
        }
    }

    LaunchedEffect(isPreview) {
        if (!isPreview) {
            AppRepositories.machineProposalRepository
                .observeAllProposals()
                .collect { proposals = it }
        }
    }

    val machineById = remember(machines) { machines.associateBy { it.id } }
    val orderedApplications = remember(applications) {
        applications.sortedBy { it.status != ApplicationStatus.PENDING }
    }
    val orderedProposals = remember(proposals) {
        proposals.sortedBy { it.status != ApplicationStatus.PENDING }
    }
    val pendingTotal = remember(applications, proposals) {
        applications.count { it.status == ApplicationStatus.PENDING } +
            proposals.count { it.status == ApplicationStatus.PENDING }
    }

    AdminRequestsContent(
        selectedTab = selectedTab,
        onTabChange = { selectedTab = it },
        applications = orderedApplications,
        proposals = orderedProposals,
        machineById = machineById,
        pendingTotal = pendingTotal,
        processingAppIds = processingAppIds,
        processingProposalIds = processingProposalIds,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onReviewApplication = { application, approved ->
            if (processingAppIds.contains(application.id)) return@AdminRequestsContent
            processingAppIds = processingAppIds + application.id
            scope.launch {
                val result = AppRepositories.storeApplicationRepository.reviewApplication(
                    applicationId = application.id,
                    approved = approved,
                )
                processingAppIds = processingAppIds - application.id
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
        onReviewProposal = { proposal, approved ->
            if (processingProposalIds.contains(proposal.id)) return@AdminRequestsContent
            processingProposalIds = processingProposalIds + proposal.id
            scope.launch {
                val result = AppRepositories.machineProposalRepository.reviewProposal(
                    proposalId = proposal.id,
                    approved = approved,
                )
                processingProposalIds = processingProposalIds - proposal.id
                result.onSuccess {
                    val actionText = if (approved) {
                        "Dodano ${proposal.storeName} (${proposal.address}) na mapę."
                    } else {
                        "Odrzucono zgłoszenie ${proposal.storeName}."
                    }
                    snackbarHostState.showSnackbar(actionText)
                }.onFailure { error ->
                    snackbarHostState.showSnackbar(
                        error.message ?: "Nie udało się rozpatrzyć propozycji.",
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
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    applications: List<StoreApplication>,
    proposals: List<MachineProposal>,
    machineById: Map<Long, Machine>,
    pendingTotal: Int,
    processingAppIds: Set<Long>,
    processingProposalIds: Set<Long>,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onReviewApplication: (StoreApplication, Boolean) -> Unit,
    onReviewProposal: (MachineProposal, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pendingApps = applications.count { it.status == ApplicationStatus.PENDING }
    val pendingProposals = proposals.count { it.status == ApplicationStatus.PENDING }
    val tabs = listOf(
        "Wnioski sklepów ($pendingApps)",
        "Nowe kaucjomaty ($pendingProposals)",
    )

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
                            text = "Wnioski sklepów i propozycje automatów",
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
                            text = formatPendingCountLabel(pendingTotal),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { onTabChange(index) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                if (applications.isEmpty()) {
                    EmptyAdminListState("Brak wniosków sklepów do rozpatrzenia.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = applications, key = { it.id }) { application ->
                            AdminRequestCard(
                                application = application,
                                machine = machineById[application.machineId],
                                isProcessing = processingAppIds.contains(application.id),
                                onApprove = { onReviewApplication(application, true) },
                                onReject = { onReviewApplication(application, false) },
                            )
                        }
                    }
                }
            } else {
                if (proposals.isEmpty()) {
                    EmptyAdminListState("Brak propozycji nowych kaucjomatów od użytkowników.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = proposals, key = { it.id }) { proposal ->
                            AdminProposalCard(
                                proposal = proposal,
                                isProcessing = processingProposalIds.contains(proposal.id),
                                onApprove = { onReviewProposal(proposal, true) },
                                onReject = { onReviewProposal(proposal, false) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAdminListState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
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
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
    val (badgeBg, badgeFg, badgeLabel) = statusBadgeColors(application.status)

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
                StatusPillBadge(label = badgeLabel, background = badgeBg, foreground = badgeFg)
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
                ApproveRejectActionRow(
                    approveLabel = "Zatwierdź dostęp",
                    isProcessing = isProcessing,
                    onApprove = onApprove,
                    onReject = onReject,
                )
            }
        }
    }
}

@Composable
private fun AdminProposalCard(
    proposal: MachineProposal,
    isProcessing: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val (badgeBg, badgeFg, badgeLabel) = statusBadgeColors(proposal.status)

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
                        text = proposal.storeName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${proposal.address} • ${proposal.createdAtLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPillBadge(label = badgeLabel, background = badgeBg, foreground = badgeFg)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = "GPS: ${proposal.latitude}, ${proposal.longitude} • Godz. ${proposal.openingHours}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!proposal.note.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = proposal.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (proposal.status == ApplicationStatus.PENDING) {
                ApproveRejectActionRow(
                    approveLabel = "Zatwierdź na mapę",
                    isProcessing = isProcessing,
                    onApprove = onApprove,
                    onReject = onReject,
                )
            }
        }
    }
}

@Composable
private fun ApproveRejectActionRow(
    approveLabel: String,
    isProcessing: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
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
                text = approveLabel,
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

@Composable
private fun StatusPillBadge(
    label: String,
    background: Color,
    foreground: Color,
) {
    Surface(
        color = background,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = foreground,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun statusBadgeColors(status: ApplicationStatus): Triple<Color, Color, String> =
    when (status) {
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
    )
    val sampleProposals = listOf(
        MachineProposal(
            id = 1L,
            storeName = "Carrefour Express",
            address = "ul. 3 Maja 11, Rzeszów",
            latitude = 50.0389,
            longitude = 22.0029,
            openingHours = "07:00-21:00",
            note = "Nowy automat przy wejściu.",
            status = ApplicationStatus.PENDING,
            createdAtLabel = "Dzisiaj, 13:15",
        ),
    )
    KaucjomatGoTheme {
        AdminRequestsContent(
            selectedTab = 0,
            onTabChange = {},
            applications = sampleApps,
            proposals = sampleProposals,
            machineById = sampleMachines.associateBy { it.id },
            pendingTotal = 2,
            processingAppIds = emptySet(),
            processingProposalIds = emptySet(),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onReviewApplication = { _, _ -> },
            onReviewProposal = { _, _ -> },
        )
    }
}
