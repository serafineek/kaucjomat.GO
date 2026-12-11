package com.kaucjomat.go.ui.screens.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.ContentReport
import com.kaucjomat.go.domain.model.ContentReportStatus
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineProposal
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ModerationAction
import com.kaucjomat.go.domain.model.PhotoProposal
import com.kaucjomat.go.domain.model.StoreApplication
import com.kaucjomat.go.domain.repository.UgcTargetType
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.location.UserLocation
import com.kaucjomat.go.ui.components.AdminMachineFormDialog
import com.kaucjomat.go.ui.components.MachinePhotoThumbnail
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.OnWarningAmberContainer
import com.kaucjomat.go.ui.theme.WarningAmberContainer
import com.kaucjomat.go.ui.util.MachinePhotoFallback
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AdminTab(
    val label: String,
    val icon: ImageVector,
) {
    MODERATION("Moderacja", Icons.Outlined.Flag),
    STORES("Sklepy", Icons.Outlined.Storefront),
    PROPOSALS("Nowe", Icons.Outlined.AddLocationAlt),
    MACHINES("Automaty", Icons.Outlined.LocationOn),
}

private enum class MachineStatusFilter(val label: String) {
    ALL("Wszystkie"),
    FAULT("Awaria"),
    FULL("Pełne"),
    ALMOST("Prawie pełne"),
    WORKING("Sprawne"),
}

/**
 * Zunifikowany, wygodny Panel Administratora łączący:
 * 1. Moderację zgłoszonych opinii i zdjęć (UGC),
 * 2. Weryfikację wniosków sklepów,
 * 3. Akceptację propozycji nowych kaucjomatów (z podglądem zdjęć),
 * 4. Ogólnopolską wyszukiwarkę i zarządzanie bazą kaucjomatów (CRUD + reset 0%).
 */
@Composable
fun AdminPanelScreen(
    machines: List<Machine>,
    referenceLocation: UserLocation,
    onNavigateBack: () -> Unit,
    onOpenMachineDetails: (Long) -> Unit,
    onMachineUpdated: (Machine) -> Unit = {},
    onMachineDeleted: (Long) -> Unit = {},
    initialTab: AdminTab = AdminTab.MODERATION,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var refreshKey by remember { mutableIntStateOf(0) }

    var contentReports by remember { mutableStateOf<List<ContentReport>>(emptyList()) }
    var photoProposals by remember { mutableStateOf<List<PhotoProposal>>(emptyList()) }
    var applications by remember { mutableStateOf<List<StoreApplication>>(emptyList()) }
    var proposals by remember { mutableStateOf<List<MachineProposal>>(emptyList()) }

    var showOnlyPendingReports by remember { mutableStateOf(true) }
    var showOnlyPendingApps by remember { mutableStateOf(true) }
    var showOnlyPendingProposals by remember { mutableStateOf(true) }

    var processingReportIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var processingPhotoProposalIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var processingAppIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var processingProposalIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var processingMachineIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    var reportToRemoveContent by remember { mutableStateOf<ContentReport?>(null) }

    // Wyszukiwarka i filtry w zakładce Automaty
    var machineQuery by remember { mutableStateOf("") }
    var machineStatusFilter by remember { mutableStateOf(MachineStatusFilter.ALL) }
    var remoteSearchResults by remember { mutableStateOf<List<Machine>?>(null) }
    var isSearchingMachines by remember { mutableStateOf(false) }

    // Formularz i usuwanie kaucjomatów
    var editingMachine by remember { mutableStateOf<Machine?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var isSubmittingMachine by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var machineToDelete by remember { mutableStateOf<Machine?>(null) }

    LaunchedEffect(isPreview, refreshKey) {
        if (!isPreview) {
            AppRepositories.contentReportRepository
                .observeAllReports()
                .collect { contentReports = it }
        }
    }

    LaunchedEffect(isPreview, refreshKey) {
        if (!isPreview) {
            AppRepositories.photoProposalRepository
                .observeAllPhotoProposals()
                .collect { photoProposals = it }
        }
    }

    LaunchedEffect(isPreview, refreshKey) {
        if (!isPreview) {
            AppRepositories.storeApplicationRepository
                .observeAllApplications()
                .collect { applications = it }
        }
    }

    LaunchedEffect(isPreview, refreshKey) {
        if (!isPreview) {
            AppRepositories.machineProposalRepository
                .observeAllProposals()
                .collect { proposals = it }
        }
    }

    // Ogólnopolskie wyszukiwanie po stronie bazy dla >= 2 znaków
    LaunchedEffect(machineQuery, refreshKey, isPreview) {
        val clean = machineQuery.trim()
        if (clean.length < 2 || isPreview) {
            remoteSearchResults = null
            isSearchingMachines = false
            return@LaunchedEffect
        }
        isSearchingMachines = true
        delay(300)
        remoteSearchResults = AppRepositories.machineRepository.searchRemoteMachines(
            query = clean,
            userLocation = referenceLocation,
        )
        isSearchingMachines = false
    }

    val machineById = remember(machines) { machines.associateBy { it.id } }

    val displayedMachines = remember(machines, remoteSearchResults, machineQuery, machineStatusFilter) {
        val cleanQuery = machineQuery.trim().lowercase()
        val base = if (cleanQuery.length >= 2 && remoteSearchResults != null) {
            remoteSearchResults.orEmpty()
        } else if (cleanQuery.isNotBlank()) {
            machines.filter { m ->
                m.name.lowercase().contains(cleanQuery) ||
                    m.storeName.lowercase().contains(cleanQuery) ||
                    m.address.lowercase().contains(cleanQuery) ||
                    m.code.lowercase().contains(cleanQuery)
            }
        } else {
            machines
        }

        val filtered = when (machineStatusFilter) {
            MachineStatusFilter.ALL -> base
            MachineStatusFilter.FAULT -> base.filter { it.status == MachineStatus.FAULT }
            MachineStatusFilter.FULL -> base.filter { it.status == MachineStatus.FULL }
            MachineStatusFilter.ALMOST -> base.filter { it.status == MachineStatus.ALMOST_FULL }
            MachineStatusFilter.WORKING -> base.filter { it.status == MachineStatus.WORKING }
        }

        if (cleanQuery.isBlank()) {
            filtered.sortedWith(
                compareBy<Machine> {
                    when (it.status) {
                        MachineStatus.FAULT -> 0
                        MachineStatus.FULL -> 1
                        MachineStatus.ALMOST_FULL -> 2
                        MachineStatus.WORKING -> 3
                    }
                }.thenBy { it.distanceMeters ?: Double.MAX_VALUE },
            )
        } else {
            filtered
        }
    }

    AdminPanelContent(
        selectedTab = selectedTab,
        onSelectTab = { selectedTab = it },
        contentReports = contentReports,
        photoProposals = photoProposals,
        applications = applications,
        proposals = proposals,
        machines = displayedMachines,
        totalLocalMachines = machines.size,
        machineById = machineById,
        showOnlyPendingReports = showOnlyPendingReports,
        onTogglePendingReports = { showOnlyPendingReports = it },
        showOnlyPendingApps = showOnlyPendingApps,
        onTogglePendingApps = { showOnlyPendingApps = it },
        showOnlyPendingProposals = showOnlyPendingProposals,
        onTogglePendingProposals = { showOnlyPendingProposals = it },
        machineQuery = machineQuery,
        onMachineQueryChange = { machineQuery = it },
        machineStatusFilter = machineStatusFilter,
        onMachineStatusFilterChange = { machineStatusFilter = it },
        isSearchingMachines = isSearchingMachines,
        processingReportIds = processingReportIds,
        processingPhotoProposalIds = processingPhotoProposalIds,
        processingAppIds = processingAppIds,
        processingProposalIds = processingProposalIds,
        processingMachineIds = processingMachineIds,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onRefresh = {
            refreshKey += 1
            scope.launch {
                AppRepositories.contentReportRepository.refreshReports()
                AppRepositories.photoProposalRepository.refreshPhotoProposals()
                AppRepositories.machineRepository.invalidateCache()
                snackbarHostState.showSnackbar("Odświeżono dane panelu administratora.")
            }
        },
        onOpenMachineDetails = onOpenMachineDetails,
        onRequestRemoveReportedContent = { report -> reportToRemoveContent = report },
        onDismissReport = { report ->
            if (processingReportIds.contains(report.id)) return@AdminPanelContent
            processingReportIds = processingReportIds + report.id
            scope.launch {
                val res = AppRepositories.contentReportRepository.resolveReport(
                    reportId = report.id,
                    action = ModerationAction.DISMISS,
                )
                processingReportIds = processingReportIds - report.id
                res.onSuccess {
                    snackbarHostState.showSnackbar("Odrzucono zgłoszenie - treść pozostaje widoczna.")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Nie udało się zapisać decyzji.")
                }
            }
        },
        onReviewPhotoProposal = { proposal, approved ->
            if (processingPhotoProposalIds.contains(proposal.id)) return@AdminPanelContent
            processingPhotoProposalIds = processingPhotoProposalIds + proposal.id
            scope.launch {
                val res = AppRepositories.photoProposalRepository.reviewPhotoProposal(
                    proposalId = proposal.id,
                    approved = approved,
                )
                processingPhotoProposalIds = processingPhotoProposalIds - proposal.id
                res.onSuccess {
                    if (approved) {
                        LearnedPhotoCache.saveRemotePhotoUrl(proposal.machineId, proposal.proposedPhotoUrl)
                        machineById[proposal.machineId]?.let { existing ->
                            onMachineUpdated(existing.copy(photoUrl = proposal.proposedPhotoUrl))
                        }
                        snackbarHostState.showSnackbar(
                            "Zaakceptowano nowe zdjęcie dla ${proposal.machineName}!",
                        )
                    } else {
                        snackbarHostState.showSnackbar(
                            "Odrzucono propozycję zdjęcia dla ${proposal.machineName}.",
                        )
                    }
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        err.message ?: "Nie udało się zapisać decyzji o zdjęciu.",
                    )
                }
            }
        },
        onReviewApplication = { application, approved ->
            if (processingAppIds.contains(application.id)) return@AdminPanelContent
            processingAppIds = processingAppIds + application.id
            scope.launch {
                val res = AppRepositories.storeApplicationRepository.reviewApplication(
                    applicationId = application.id,
                    approved = approved,
                )
                processingAppIds = processingAppIds - application.id
                res.onSuccess {
                    snackbarHostState.showSnackbar(
                        if (approved) {
                            "Zaakceptowano dostęp dla ${application.storeName}."
                        } else {
                            "Odrzucono wniosek ${application.storeName}."
                        },
                    )
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Nie udało się rozpatrzyć wniosku.")
                }
            }
        },
        onReviewProposal = { proposal, approved ->
            if (processingProposalIds.contains(proposal.id)) return@AdminPanelContent
            processingProposalIds = processingProposalIds + proposal.id
            scope.launch {
                val res = AppRepositories.machineProposalRepository.reviewProposal(
                    proposalId = proposal.id,
                    approved = approved,
                )
                processingProposalIds = processingProposalIds - proposal.id
                res.onSuccess {
                    snackbarHostState.showSnackbar(
                        if (approved) {
                            "Dodano ${proposal.storeName} na mapę."
                        } else {
                            "Odrzucono propozycję ${proposal.storeName}."
                        },
                    )
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Nie udało się rozpatrzyć propozycji.")
                }
            }
        },
        onAddMachineClick = {
            editingMachine = null
            formError = null
            showFormDialog = true
        },
        onEditMachineClick = { machine ->
            editingMachine = machine
            formError = null
            showFormDialog = true
        },
        onEmptyMachineClick = { machine ->
            if (processingMachineIds.contains(machine.id)) return@AdminPanelContent
            processingMachineIds = processingMachineIds + machine.id
            scope.launch {
                val res = AppRepositories.machineRepository.markMachineEmptied(machine.id)
                processingMachineIds = processingMachineIds - machine.id
                res.onSuccess { updated ->
                    val merged = updated.copy(distanceMeters = machine.distanceMeters)
                    remoteSearchResults = remoteSearchResults?.map { if (it.id == merged.id) merged else it }
                    onMachineUpdated(merged)
                    refreshKey += 1
                    snackbarHostState.showSnackbar("Zresetowano ${updated.name}: stan 0% i status Działa.")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Nie udało się wyzerować automatu.")
                }
            }
        },
        onDeleteMachineClick = { machine -> machineToDelete = machine },
        modifier = modifier,
    )

    // Dialog potwierdzenia usunięcia zgłoszonej opinii lub zdjęcia
    val pendingModeration = reportToRemoveContent
    if (pendingModeration != null) {
        val isReview = pendingModeration.targetType == UgcTargetType.REVIEW
        AlertDialog(
            onDismissRequest = { reportToRemoveContent = null },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(if (isReview) "Usunąć zgłoszoną opinię?" else "Usunąć zgłoszone zdjęcie?")
            },
            text = {
                Text(
                    if (isReview) {
                        "Opinia zostanie trwale usunięta z kaucjomatu ${pendingModeration.machineName}, " +
                            "a średnia ocen przeliczy się automatycznie."
                    } else {
                        "Zdjęcie zostanie usunięte z kaucjomatu ${pendingModeration.machineName}."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    onClick = {
                        val target = pendingModeration
                        reportToRemoveContent = null
                        if (processingReportIds.contains(target.id)) return@TextButton
                        processingReportIds = processingReportIds + target.id
                        scope.launch {
                            val res = AppRepositories.contentReportRepository.resolveReport(
                                reportId = target.id,
                                action = ModerationAction.REMOVE_CONTENT,
                            )
                            processingReportIds = processingReportIds - target.id
                            res.onSuccess {
                                snackbarHostState.showSnackbar(
                                    if (isReview) {
                                        "Usunięto opinię i zamknięto zgłoszenie."
                                    } else {
                                        "Usunięto zdjęcie z kaucjomatu i zamknięto zgłoszenie."
                                    },
                                )
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar(
                                    err.message ?: "Nie udało się usunąć zgłoszonej treści.",
                                )
                            }
                        }
                    },
                ) {
                    Text(if (isReview) "Usuń opinię" else "Usuń zdjęcie")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportToRemoveContent = null }) {
                    Text("Anuluj")
                }
            },
        )
    }

    // Formularz dodawania / edycji kaucjomatu
    if (showFormDialog) {
        AdminMachineFormDialog(
            initialMachine = editingMachine,
            isSubmitting = isSubmittingMachine,
            errorMessage = formError,
            onDismiss = { showFormDialog = false },
            onSubmit = { input, pickedUri ->
                if (isSubmittingMachine) return@AdminMachineFormDialog
                isSubmittingMachine = true
                formError = null
                scope.launch {
                    val effectiveInput = if (pickedUri != null && SupabaseClientProvider.client == null) {
                        input.copy(photoUrl = pickedUri.toString())
                    } else {
                        input
                    }
                    val saveResult = AppRepositories.machineRepository.upsertMachine(effectiveInput)
                    saveResult.onSuccess { savedMachine ->
                        var finalMachine = savedMachine.copy(distanceMeters = editingMachine?.distanceMeters)
                        var photoWarning: String? = null
                        if (pickedUri != null && SupabaseClientProvider.client != null) {
                            val uploadResult = AppRepositories.photoRepository(context)
                                .uploadMachinePhoto(savedMachine.id, pickedUri)
                            uploadResult.onSuccess { uploadedUrl ->
                                finalMachine = finalMachine.copy(photoUrl = uploadedUrl)
                            }.onFailure { err ->
                                photoWarning = err.message ?: "nie udało się wysłać zdjęcia"
                            }
                        }
                        isSubmittingMachine = false
                        showFormDialog = false
                        remoteSearchResults = remoteSearchResults?.map {
                            if (it.id == finalMachine.id) finalMachine else it
                        }
                        onMachineUpdated(finalMachine)
                        refreshKey += 1
                        val baseMsg = if (input.id == null) {
                            "Dodano kaucjomat ${finalMachine.name}."
                        } else {
                            "Zapisano zmiany w ${finalMachine.name}."
                        }
                        snackbarHostState.showSnackbar(
                            if (photoWarning != null) "$baseMsg Uwaga: $photoWarning" else baseMsg,
                        )
                    }.onFailure { err ->
                        isSubmittingMachine = false
                        formError = err.message ?: "Nie udało się zapisać kaucjomatu."
                    }
                }
            },
        )
    }

    // Dialog potwierdzenia usunięcia kaucjomatu
    val pendingDeleteMachine = machineToDelete
    if (pendingDeleteMachine != null) {
        AlertDialog(
            onDismissRequest = { machineToDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Usunąć kaucjomat?") },
            text = {
                Text(
                    "Czy na pewno chcesz trwale usunąć ${pendingDeleteMachine.name} " +
                        "(${pendingDeleteMachine.address}) z mapy?",
                )
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    onClick = {
                        val target = pendingDeleteMachine
                        machineToDelete = null
                        if (isSubmittingMachine) return@TextButton
                        isSubmittingMachine = true
                        scope.launch {
                            val deleteRes = AppRepositories.machineRepository.deleteMachine(target.id)
                            isSubmittingMachine = false
                            deleteRes.onSuccess {
                                remoteSearchResults = remoteSearchResults?.filterNot { it.id == target.id }
                                onMachineDeleted(target.id)
                                refreshKey += 1
                                snackbarHostState.showSnackbar("Usunięto ${target.name}.")
                            }.onFailure { err ->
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
private fun AdminPanelContent(
    selectedTab: AdminTab,
    onSelectTab: (AdminTab) -> Unit,
    contentReports: List<ContentReport>,
    photoProposals: List<PhotoProposal>,
    applications: List<StoreApplication>,
    proposals: List<MachineProposal>,
    machines: List<Machine>,
    totalLocalMachines: Int,
    machineById: Map<Long, Machine>,
    showOnlyPendingReports: Boolean,
    onTogglePendingReports: (Boolean) -> Unit,
    showOnlyPendingApps: Boolean,
    onTogglePendingApps: (Boolean) -> Unit,
    showOnlyPendingProposals: Boolean,
    onTogglePendingProposals: (Boolean) -> Unit,
    machineQuery: String,
    onMachineQueryChange: (String) -> Unit,
    machineStatusFilter: MachineStatusFilter,
    onMachineStatusFilterChange: (MachineStatusFilter) -> Unit,
    isSearchingMachines: Boolean,
    processingReportIds: Set<Long>,
    processingPhotoProposalIds: Set<Long>,
    processingAppIds: Set<Long>,
    processingProposalIds: Set<Long>,
    processingMachineIds: Set<Long>,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenMachineDetails: (Long) -> Unit,
    onRequestRemoveReportedContent: (ContentReport) -> Unit,
    onDismissReport: (ContentReport) -> Unit,
    onReviewPhotoProposal: (PhotoProposal, Boolean) -> Unit,
    onReviewApplication: (StoreApplication, Boolean) -> Unit,
    onReviewProposal: (MachineProposal, Boolean) -> Unit,
    onAddMachineClick: () -> Unit,
    onEditMachineClick: (Machine) -> Unit,
    onEmptyMachineClick: (Machine) -> Unit,
    onDeleteMachineClick: (Machine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pendingReportsCount = contentReports.count { it.status == ContentReportStatus.PENDING }
    val pendingPhotoProposalsCount = photoProposals.count { it.status == ApplicationStatus.PENDING }
    val pendingModerationCount = pendingReportsCount + pendingPhotoProposalsCount
    val pendingAppsCount = applications.count { it.status == ApplicationStatus.PENDING }
    val pendingProposalsCount = proposals.count { it.status == ApplicationStatus.PENDING }
    val totalPending = pendingModerationCount + pendingAppsCount + pendingProposalsCount

    val visibleReports = remember(contentReports, showOnlyPendingReports) {
        val sorted = contentReports.sortedBy { it.status != ContentReportStatus.PENDING }
        if (showOnlyPendingReports) sorted.filter { it.status == ContentReportStatus.PENDING } else sorted
    }
    val visiblePhotoProposals = remember(photoProposals, showOnlyPendingReports) {
        val sorted = photoProposals.sortedBy { it.status != ApplicationStatus.PENDING }
        if (showOnlyPendingReports) sorted.filter { it.status == ApplicationStatus.PENDING } else sorted
    }
    val visibleApps = remember(applications, showOnlyPendingApps) {
        val sorted = applications.sortedBy { it.status != ApplicationStatus.PENDING }
        if (showOnlyPendingApps) sorted.filter { it.status == ApplicationStatus.PENDING } else sorted
    }
    val visibleProposals = remember(proposals, showOnlyPendingProposals) {
        val sorted = proposals.sortedBy { it.status != ApplicationStatus.PENDING }
        if (showOnlyPendingProposals) sorted.filter { it.status == ApplicationStatus.PENDING } else sorted
    }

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
                            text = if (totalPending == 0) {
                                "Wszystko ogarnięte - brak zaległych spraw"
                            } else {
                                formatPendingSummary(totalPending)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (totalPending > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Odśwież",
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (selectedTab == AdminTab.MACHINES) {
                ExtendedFloatingActionButton(
                    onClick = onAddMachineClick,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("Dodaj kaucjomat") },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                AdminTab.entries.forEach { tab ->
                    val badgeCount = when (tab) {
                        AdminTab.MODERATION -> pendingModerationCount
                        AdminTab.STORES -> pendingAppsCount
                        AdminTab.PROPOSALS -> pendingProposalsCount
                        AdminTab.MACHINES -> 0
                    }
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (badgeCount > 0) {
                                        Badge(
                                            containerColor = if (tab == AdminTab.MODERATION) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                        ) {
                                            Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        text = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                AdminTab.MODERATION -> {
                    PendingHistoryFilterBar(
                        pendingCount = pendingModerationCount,
                        totalCount = contentReports.size + photoProposals.size,
                        showOnlyPending = showOnlyPendingReports,
                        onSelectOnlyPending = onTogglePendingReports,
                    )
                    if (visiblePhotoProposals.isEmpty() && visibleReports.isEmpty()) {
                        EmptyAdminTabState(
                            icon = Icons.Outlined.CheckCircleOutline,
                            title = if (showOnlyPendingReports) "Brak spraw do moderacji" else "Brak historii moderacji",
                            subtitle = if (showOnlyPendingReports) {
                                "Gdy użytkownik zaproponuje zdjęcie kaucjomatu albo zgłosi opinię, pojawi się ono tutaj."
                            } else {
                                "Żadne zdjęcia ani opinie nie trafiły jeszcze do moderacji."
                            },
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (visiblePhotoProposals.isNotEmpty()) {
                                item(key = "header_photo_proposals") {
                                    Text(
                                        text = "Propozycje zdjęć (${visiblePhotoProposals.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                items(
                                    items = visiblePhotoProposals,
                                    key = { "photo_proposal_${it.id}" },
                                ) { proposal ->
                                    ModerationPhotoProposalCard(
                                        proposal = proposal,
                                        isProcessing = processingPhotoProposalIds.contains(proposal.id),
                                        onOpenMachine = { onOpenMachineDetails(proposal.machineId) },
                                        onApprove = { onReviewPhotoProposal(proposal, true) },
                                        onReject = { onReviewPhotoProposal(proposal, false) },
                                    )
                                }
                            }

                            if (visibleReports.isNotEmpty()) {
                                if (visiblePhotoProposals.isNotEmpty()) {
                                    item(key = "header_content_reports") {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Zgłoszone opinie i zdjęcia (${visibleReports.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                                items(
                                    items = visibleReports,
                                    key = { "report_${it.id}" },
                                ) { report ->
                                    ModerationReportCard(
                                        report = report,
                                        isProcessing = processingReportIds.contains(report.id),
                                        onOpenMachine = { onOpenMachineDetails(report.machineId) },
                                        onRemoveContent = { onRequestRemoveReportedContent(report) },
                                        onDismissReport = { onDismissReport(report) },
                                    )
                                }
                            }
                        }
                    }
                }

                AdminTab.STORES -> {
                    PendingHistoryFilterBar(
                        pendingCount = pendingAppsCount,
                        totalCount = applications.size,
                        showOnlyPending = showOnlyPendingApps,
                        onSelectOnlyPending = onTogglePendingApps,
                    )
                    if (visibleApps.isEmpty()) {
                        EmptyAdminTabState(
                            icon = Icons.Outlined.Storefront,
                            title = if (showOnlyPendingApps) "Brak oczekujących wniosków" else "Brak wniosków sklepów",
                            subtitle = "Tutaj pojawią się wnioski firm o dostęp do panelu statystyk kaucjomatu.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(items = visibleApps, key = { it.id }) { app ->
                                AdminStoreRequestCard(
                                    application = app,
                                    machine = machineById[app.machineId],
                                    isProcessing = processingAppIds.contains(app.id),
                                    onOpenMachine = { onOpenMachineDetails(app.machineId) },
                                    onApprove = { onReviewApplication(app, true) },
                                    onReject = { onReviewApplication(app, false) },
                                )
                            }
                        }
                    }
                }

                AdminTab.PROPOSALS -> {
                    PendingHistoryFilterBar(
                        pendingCount = pendingProposalsCount,
                        totalCount = proposals.size,
                        showOnlyPending = showOnlyPendingProposals,
                        onSelectOnlyPending = onTogglePendingProposals,
                    )
                    if (visibleProposals.isEmpty()) {
                        EmptyAdminTabState(
                            icon = Icons.Outlined.AddLocationAlt,
                            title = if (showOnlyPendingProposals) "Brak nowych propozycji" else "Brak historii propozycji",
                            subtitle = "Gdy użytkownik zgłosi brakujący kaucjomat na mapie, zatwierdzisz go tutaj jednym kliknięciem.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(items = visibleProposals, key = { it.id }) { proposal ->
                                AdminNewProposalCard(
                                    proposal = proposal,
                                    isProcessing = processingProposalIds.contains(proposal.id),
                                    onApprove = { onReviewProposal(proposal, true) },
                                    onReject = { onReviewProposal(proposal, false) },
                                )
                            }
                        }
                    }
                }

                AdminTab.MACHINES -> {
                    AdminMachinesSearchHeader(
                        query = machineQuery,
                        onQueryChange = onMachineQueryChange,
                        selectedFilter = machineStatusFilter,
                        onFilterChange = onMachineStatusFilterChange,
                        isSearching = isSearchingMachines,
                        resultCount = machines.size,
                        totalLocalCount = totalLocalMachines,
                    )
                    if (machines.isEmpty() && !isSearchingMachines) {
                        EmptyAdminTabState(
                            icon = Icons.Outlined.Search,
                            title = "Brak pasujących kaucjomatów",
                            subtitle = if (machineQuery.isNotBlank()) {
                                "Spróbuj wpisać nazwę sieci (np. Biedronka), miasto lub numer #kodu."
                            } else {
                                "Zmień filtr statusu albo dodaj nowy kaucjomat przyciskiem poniżej."
                            },
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(items = machines, key = { it.id }) { machine ->
                                CompactAdminMachineCard(
                                    machine = machine,
                                    isProcessing = processingMachineIds.contains(machine.id),
                                    onOpenDetails = { onOpenMachineDetails(machine.id) },
                                    onEditClick = { onEditMachineClick(machine) },
                                    onEmptyClick = { onEmptyMachineClick(machine) },
                                    onDeleteClick = { onDeleteMachineClick(machine) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingHistoryFilterBar(
    pendingCount: Int,
    totalCount: Int,
    showOnlyPending: Boolean,
    onSelectOnlyPending: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = showOnlyPending,
            onClick = { onSelectOnlyPending(true) },
            label = { Text("Do załatwienia ($pendingCount)") },
            leadingIcon = if (showOnlyPending) {
                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            } else null,
        )
        FilterChip(
            selected = !showOnlyPending,
            onClick = { onSelectOnlyPending(false) },
            label = { Text("Wszystkie ($totalCount)") },
            leadingIcon = if (!showOnlyPending) {
                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            } else null,
        )
    }
}

@Composable
private fun ModerationPhotoProposalCard(
    proposal: PhotoProposal,
    isProcessing: Boolean,
    onOpenMachine: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val (statusLabel, statusBg, statusFg) = when (proposal.status) {
        ApplicationStatus.PENDING -> Triple(
            "Do akceptacji",
            WarningAmberContainer,
            OnWarningAmberContainer,
        )
        ApplicationStatus.APPROVED -> Triple(
            "Zaakceptowane",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        ApplicationStatus.REJECTED -> Triple(
            "Odrzucone",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (proposal.status == ApplicationStatus.PENDING) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Photo,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "NOWE ZDJĘCIE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    AdminStatusBadge(
                        label = statusLabel,
                        background = statusBg,
                        foreground = statusFg,
                    )
                }
                Text(
                    text = proposal.createdAtLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenMachine),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = proposal.machineName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (proposal.machineAddress.isNotBlank()) {
                        Text(
                            text = proposal.machineAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            AsyncImage(
                model = proposal.proposedPhotoUrl,
                contentDescription = "Proponowane zdjęcie ${proposal.machineName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Przesłał: ${proposal.submitterName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (proposal.currentPhotoUrl.isNullOrBlank()) {
                        "Pierwsze zdjęcie"
                    } else {
                        "Zastąpi obecne zdjęcie"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (proposal.status == ApplicationStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Odrzuć", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onApprove,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Zatwierdź", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModerationReportCard(
    report: ContentReport,
    isProcessing: Boolean,
    onOpenMachine: () -> Unit,
    onRemoveContent: () -> Unit,
    onDismissReport: () -> Unit,
) {
    val isReview = report.targetType == UgcTargetType.REVIEW
    val (statusBg, statusFg) = when (report.status) {
        ContentReportStatus.PENDING -> WarningAmberContainer to OnWarningAmberContainer
        ContentReportStatus.REVIEWED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ContentReportStatus.DISMISSED -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (report.status == ContentReportStatus.PENDING) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Nagłówek: typ + status + data
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = if (isReview) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isReview) Icons.Outlined.RateReview else Icons.Outlined.Photo,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (isReview) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                            )
                            Text(
                                text = if (isReview) "OPINIA" else "ZDJĘCIE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isReview) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                            )
                        }
                    }
                    AdminStatusBadge(
                        label = report.status.label,
                        background = statusBg,
                        foreground = statusFg,
                    )
                }
                Text(
                    text = report.createdAtLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Klikalny wiersz kaucjomatu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenMachine),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.machineName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (report.machineAddress.isNotBlank()) {
                        Text(
                            text = report.machineAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Powód zgłoszenia
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Powód: ${report.reason}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = "Zgłosił: ${report.reporterName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!report.details.isNullOrBlank()) {
                        Text(
                            text = "Komentarz zgłaszającego: ${report.details}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Podgląd zgłoszonej treści (opinia albo zdjęcie)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                if (isReview) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (report.reviewComment != null || report.reviewAuthor != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Autor opinii: ${report.reviewAuthor ?: "Użytkownik"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (report.reviewRating != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = "${report.reviewRating}/5",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "„${report.reviewComment.orEmpty()}”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        } else {
                            Text(
                                text = "Ta opinia została już usunięta z bazy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MachinePhotoThumbnail(
                            photoUrl = report.machinePhotoUrl,
                            contentDescription = "Zgłoszone zdjęcie",
                            modifier = Modifier.size(72.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (report.machinePhotoUrl != null) {
                                    "Zgłoszone zdjęcie lokalizacji"
                                } else {
                                    "Zdjęcie zostało już usunięte"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Kliknij nazwę kaucjomatu powyżej, aby otworzyć pełny widok punktu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (report.status == ContentReportStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onRemoveContent,
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isReview) "Usuń opinię" else "Usuń zdjęcie",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onDismissReport,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Zostaw treść",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStoreRequestCard(
    application: StoreApplication,
    machine: Machine?,
    isProcessing: Boolean,
    onOpenMachine: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val (badgeBg, badgeFg, badgeLabel) = appStatusColors(application.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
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
                    Text(
                        text = "NIP: ${application.nip} • ${application.createdAtLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                AdminStatusBadge(label = badgeLabel, background = badgeBg, foreground = badgeFg)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenMachine),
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
                    Text(
                        text = if (machine != null) {
                            "${machine.name} • ${machine.address}"
                        } else {
                            "Kaucjomat #${application.machineId}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (application.status == ApplicationStatus.PENDING) {
                ApproveRejectRow(
                    approveLabel = "Zatwierdź",
                    isProcessing = isProcessing,
                    onApprove = onApprove,
                    onReject = onReject,
                )
            }
        }
    }
}

@Composable
private fun AdminNewProposalCard(
    proposal: MachineProposal,
    isProcessing: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val context = LocalContext.current
    val (badgeBg, badgeFg, badgeLabel) = appStatusColors(proposal.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                if (!proposal.photoUrl.isNullOrBlank()) {
                    MachinePhotoThumbnail(
                        photoUrl = proposal.photoUrl,
                        contentDescription = "Zdjęcie propozycji",
                        modifier = Modifier.size(64.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = proposal.storeName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AdminStatusBadge(label = badgeLabel, background = badgeBg, foreground = badgeFg)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${proposal.address} • ${proposal.createdAtLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Godz. ${proposal.openingHours} • %.5f, %.5f".format(
                                proposal.latitude,
                                proposal.longitude,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                val encodedLabel = Uri.encode("${proposal.storeName}, ${proposal.address}")
                                val geoUri = Uri.parse(
                                    "geo:${proposal.latitude},${proposal.longitude}?q=${proposal.latitude},${proposal.longitude}($encodedLabel)",
                                )
                                val webUri = Uri.parse(
                                    "https://www.google.com/maps/search/?api=1&query=${proposal.latitude},${proposal.longitude}",
                                )
                                val opened = runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                    true
                                }.getOrDefault(false)
                                if (!opened) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pokaż na mapie", style = MaterialTheme.typography.labelSmall)
                        }
                    }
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
                ApproveRejectRow(
                    approveLabel = "Dodaj na mapę",
                    isProcessing = isProcessing,
                    onApprove = onApprove,
                    onReject = onReject,
                )
            }
        }
    }
}

@Composable
private fun AdminMachinesSearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFilter: MachineStatusFilter,
    onFilterChange: (MachineStatusFilter) -> Unit,
    isSearching: Boolean,
    resultCount: Int,
    totalLocalCount: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = "Szukaj w całej Polsce (sieć, miasto, #kod)...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                when {
                    isSearching -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    query.isNotBlank() -> IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Wyczyść")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(MachineStatusFilter.entries) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label) },
                )
            }
        }

        Text(
            text = if (query.trim().length >= 2) {
                "Wyniki z całej bazy: $resultCount"
            } else {
                "Wyświetlono: $resultCount z $totalLocalCount punktów w okolicy (wpisz min. 2 znaki, by szukać w całej Polsce)"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
private fun CompactAdminMachineCard(
    machine: Machine,
    isProcessing: Boolean,
    onOpenDetails: () -> Unit,
    onEditClick: () -> Unit,
    onEmptyClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val (statusBg, statusFg) = when (machine.status) {
        MachineStatus.WORKING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MachineStatus.ALMOST_FULL -> WarningAmberContainer to OnWarningAmberContainer
        MachineStatus.FULL, MachineStatus.FAULT -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    val needsReset = machine.fillPct > 0 || machine.status != MachineStatus.WORKING

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MachinePhotoThumbnail(
                    photoUrl = machine.photoUrl,
                    contentDescription = machine.name,
                    fallbackDrawableRes = MachinePhotoFallback.drawableResFor(machine),
                    modifier = Modifier.size(56.dp),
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AdminStatusBadge(
                            label = "${machine.status.label} ${machine.fillPct}%",
                            background = statusBg,
                            foreground = statusFg,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = machine.address.ifBlank { machine.storeName },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${machine.code} • Poj. ${machine.capacity} • ${machine.openingHours}",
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
                    enabled = !isProcessing,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edytuj", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                if (needsReset) {
                    OutlinedButton(
                        onClick = onEmptyClick,
                        enabled = !isProcessing,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (machine.status == MachineStatus.FAULT) "Napraw / 0%" else "0%",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDeleteClick,
                    enabled = !isProcessing,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Usuń", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ApproveRejectRow(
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
                maxLines = 1,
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
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EmptyAdminTabState(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AdminStatusBadge(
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun appStatusColors(status: ApplicationStatus): Triple<Color, Color, String> =
    when (status) {
        ApplicationStatus.PENDING -> Triple(WarningAmberContainer, OnWarningAmberContainer, "Oczekuje")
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

private fun formatPendingSummary(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        count == 1 -> "1 sprawa czeka na decyzję"
        mod10 in 2..4 && mod100 !in 12..14 -> "$count sprawy czekają na decyzję"
        else -> "$count spraw czeka na decyzję"
    }
}

@Preview(showBackground = true)
@Composable
private fun AdminPanelPreview() {
    val sampleMachines = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)
    val sampleReports = listOf(
        ContentReport(
            id = 1L,
            targetType = UgcTargetType.REVIEW,
            machineId = 4L,
            machineName = "Kaucjomat #04 • Biedronka",
            machineAddress = "ul. Rejtana 25, Rzeszów",
            reviewId = 10L,
            reviewAuthor = "Anonim",
            reviewRating = 1,
            reviewComment = "Przykładowa obraźliwa treść do moderacji.",
            reporterName = "Jan Kowalski",
            reason = "Wulgaryzmy lub mowa nienawiści",
            status = ContentReportStatus.PENDING,
            createdAtLabel = "2026-12-11 13:20",
        ),
    )
    KaucjomatGoTheme {
        AdminPanelContent(
            selectedTab = AdminTab.MODERATION,
            onSelectTab = {},
            contentReports = sampleReports,
            photoProposals = emptyList(),
            applications = emptyList(),
            proposals = emptyList(),
            machines = sampleMachines,
            totalLocalMachines = sampleMachines.size,
            machineById = sampleMachines.associateBy { it.id },
            showOnlyPendingReports = true,
            onTogglePendingReports = {},
            showOnlyPendingApps = true,
            onTogglePendingApps = {},
            showOnlyPendingProposals = true,
            onTogglePendingProposals = {},
            machineQuery = "",
            onMachineQueryChange = {},
            machineStatusFilter = MachineStatusFilter.ALL,
            onMachineStatusFilterChange = {},
            isSearchingMachines = false,
            processingReportIds = emptySet(),
            processingPhotoProposalIds = emptySet(),
            processingAppIds = emptySet(),
            processingProposalIds = emptySet(),
            processingMachineIds = emptySet(),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onRefresh = {},
            onOpenMachineDetails = {},
            onRequestRemoveReportedContent = {},
            onDismissReport = {},
            onReviewPhotoProposal = { _, _ -> },
            onReviewApplication = { _, _ -> },
            onReviewProposal = { _, _ -> },
            onAddMachineClick = {},
            onEditMachineClick = {},
            onEmptyMachineClick = {},
            onDeleteMachineClick = {},
        )
    }
}
