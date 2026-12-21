package com.kaucjomat.go.ui.screens.details

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kaucjomat.go.data.local.AppCompliancePrefs
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.MachineTrafficRepository
import com.kaucjomat.go.data.remote.ResolvedMachinePhoto
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.CommunityTrafficSnapshot
import com.kaucjomat.go.domain.model.HourlyBucket
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineReview
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.domain.model.StoreMachineStats
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.domain.repository.UgcTargetType
import com.kaucjomat.go.domain.usecase.MachineTrafficEstimator
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.components.AddReviewDialog
import com.kaucjomat.go.ui.components.AdminMachineFormDialog
import com.kaucjomat.go.ui.components.ConnectedAuthDialog
import com.kaucjomat.go.ui.components.EmptyMachineConfirmationDialog
import com.kaucjomat.go.ui.components.MachinePhotoDialog
import com.kaucjomat.go.ui.components.MachineTrafficCard
import com.kaucjomat.go.ui.components.ReportContentDialog
import com.kaucjomat.go.ui.components.ReportMachineDialog
import com.kaucjomat.go.ui.components.ReturnPackagesDialog
import com.kaucjomat.go.ui.components.ReviewsSection
import com.kaucjomat.go.ui.components.showLoginPromptSnackbar
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.OnWarningAmberContainer
import com.kaucjomat.go.ui.theme.WarningAmber
import com.kaucjomat.go.ui.theme.WarningAmberContainer
import com.kaucjomat.go.ui.theme.machineStatusStyle
import com.kaucjomat.go.ui.util.MachinePhotoFallback
import com.kaucjomat.go.ui.util.formatDistanceWithWalkTime
import com.kaucjomat.go.ui.util.openExternalNavigation
import com.kaucjomat.go.ui.util.rememberResolvedMachinePhoto
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Odświeżony ekran szczegółów kaucjomatu w Material Design 3 z dużym zdjęciem hero,
 * czytelnymi metrykami, wygodnymi kafelkami akcji oraz przypiętym dolnym paskiem nawigacji.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MachineDetailsScreen(
    machine: Machine,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToMachine: (Machine) -> Unit = {},
    onMachineUpdated: (Machine) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val session by if (isPreview) {
        remember { mutableStateOf(UserSession()) }
    } else {
        AppRepositories.authRepository.session.collectAsState()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showPhotoDialog by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var reportDialogType by remember { mutableStateOf<ReportType?>(null) }
    var isSubmittingReport by remember { mutableStateOf(false) }
    var showReturnDialog by remember { mutableStateOf(false) }
    var isSubmittingReturn by remember { mutableStateOf(false) }
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var isEmptying by remember { mutableStateOf(false) }
    var showAddReviewDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var authIntent by remember { mutableStateOf<String?>(null) }
    var isSubmittingReview by remember { mutableStateOf(false) }
    var ugcReportTarget by remember { mutableStateOf<Pair<UgcTargetType, Long?>?>(null) }
    var isSubmittingUgcReport by remember { mutableStateOf(false) }
    var reviewsRefreshTick by remember { mutableIntStateOf(0) }
    var reviews by remember(machine.id) { mutableStateOf<List<MachineReview>>(emptyList()) }
    var hiddenReviewIds by remember(context, isPreview) {
        mutableStateOf(if (isPreview) emptySet() else AppCompliancePrefs.getHiddenReviewIds(context))
    }
    val visibleReviews = remember(reviews, hiddenReviewIds) {
        reviews.filterNot { hiddenReviewIds.contains(it.id) }
    }
    var displayedMachine by remember(machine.id) { mutableStateOf(machine) }
    LaunchedEffect(machine) {
        displayedMachine = machine
    }
    var showAdminEditDialog by remember { mutableStateOf(false) }
    var isSavingAdminEdit by remember { mutableStateOf(false) }
    var adminEditError by remember { mutableStateOf<String?>(null) }
    var adminStats by remember(machine.id) { mutableStateOf<StoreMachineStats?>(null) }
    var isLoadingAdminStats by remember { mutableStateOf(false) }
    var adminStatsError by remember { mutableStateOf<String?>(null) }
    var adminStatsRefreshTick by remember { mutableIntStateOf(0) }
    var communityTraffic by remember(machine.id) { mutableStateOf<CommunityTrafficSnapshot?>(null) }
    var trafficRefreshTick by remember { mutableIntStateOf(0) }

    val isAdmin = session.isAuthenticated && session.role == UserRole.ADMIN
    val resolvedPhoto = rememberResolvedMachinePhoto(displayedMachine)
    val averageRating = remember(visibleReviews, displayedMachine.ratingAvg) {
        if (visibleReviews.isNotEmpty()) visibleReviews.map { it.rating }.average() else displayedMachine.ratingAvg
    }
    val trafficSummary = remember(displayedMachine, communityTraffic) {
        MachineTrafficEstimator.estimate(
            machine = displayedMachine,
            communitySnapshot = communityTraffic,
        )
    }

    LaunchedEffect(displayedMachine.id, trafficRefreshTick, isPreview) {
        if (isPreview) return@LaunchedEffect
        communityTraffic = MachineTrafficRepository.loadPublicTraffic(
            machineId = displayedMachine.id,
            forceRefresh = trafficRefreshTick > 0,
        )
    }

    LaunchedEffect(displayedMachine.id, isAdmin, adminStatsRefreshTick, isPreview) {
        if (isPreview || !isAdmin) return@LaunchedEffect
        isLoadingAdminStats = true
        adminStatsError = null
        val statsRes = AppRepositories.storeStatsRepository.loadStoreStats(displayedMachine.id)
        isLoadingAdminStats = false
        statsRes.onSuccess { loaded ->
            adminStats = loaded
        }.onFailure { err ->
            adminStatsError = err.message ?: "Nie udało się pobrać statystyk kaucjomatu."
        }
    }

    LaunchedEffect(machine.id, reviewsRefreshTick, isPreview) {
        if (!isPreview) {
            AppRepositories.reviewRepository
                .observeReviews(machine.id)
                .collect { loaded ->
                    reviews = loaded
                }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isUploadingPhoto = true
        scope.launch {
            val repo = AppRepositories.photoRepository(context)
            if (isAdmin) {
                val result = repo.uploadMachinePhoto(displayedMachine.id, uri)
                isUploadingPhoto = false
                result.onSuccess { uploadedUrl ->
                    val updated = displayedMachine.copy(photoUrl = uploadedUrl)
                    displayedMachine = updated
                    onMachineUpdated(updated)
                    showPhotoDialog = false
                    snackbarHostState.showSnackbar("Zaktualizowano zdjęcie kaucjomatu.")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Nie udało się wysłać zdjęcia.")
                }
            } else {
                val result = repo.submitPhotoProposalForMachine(displayedMachine.id, uri)
                isUploadingPhoto = false
                result.onSuccess {
                    showPhotoDialog = false
                    snackbarHostState.showSnackbar(
                        "Zdjęcie wysłane! Pojawi się na mapie po akceptacji administratora.",
                    )
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Nie udało się wysłać propozycji zdjęcia.")
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = displayedMachine.storeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = displayedMachine.code,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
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
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Usuń z ulubionych" else "Dodaj do ulubionych",
                            tint = if (isFavorite) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            DetailsNavigationBottomBar(
                onNavigateInApp = { onNavigateToMachine(machine) },
                onOpenGoogleMaps = {
                    val opened = openExternalNavigation(context, machine)
                    if (!opened) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Brak aplikacji do obsługi map na urządzeniu")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DetailsHeroPhotoCard(
                machine = displayedMachine,
                resolvedPhoto = resolvedPhoto,
                onPhotoClick = { showPhotoDialog = true },
            )

            if (resolvedPhoto.isMapillaryPreview) {
                MapillaryAttributionNote(
                    onAddPhotoClick = {
                        if (session.isAuthenticated) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        } else {
                            authIntent = "PHOTO"
                            showAuthDialog = true
                        }
                    },
                )
            }

            DetailsQuickMetricsRow(
                machine = displayedMachine,
                averageRating = averageRating,
                reviewsCount = reviews.size.coerceAtLeast(displayedMachine.ratingCount),
            )

            DetailsFillLevelCard(machine = displayedMachine)

            MachineTrafficCard(summary = trafficSummary)

            if (isAdmin) {
                AdminMachineManagementCard(
                    machine = displayedMachine,
                    stats = adminStats,
                    isLoadingStats = isLoadingAdminStats,
                    statsError = adminStatsError,
                    isEmptying = isEmptying,
                    isUploadingPhoto = isUploadingPhoto,
                    onRefreshStats = { adminStatsRefreshTick++ },
                    onResetClick = { showEmptyConfirm = true },
                    onEditClick = {
                        adminEditError = null
                        showAdminEditDialog = true
                    },
                    onChangePhotoClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                )
            }

            DetailsActionGrid(
                machine = displayedMachine,
                isStaff = session.role == UserRole.STORE,
                isEmptying = isEmptying,
                onReturnClick = { showReturnDialog = true },
                onReportFullClick = { reportDialogType = ReportType.FULL },
                onReportFaultClick = { reportDialogType = ReportType.FAULT },
                onMarkEmptiedClick = { showEmptyConfirm = true },
            )

            ReviewsSection(
                averageRating = averageRating,
                reviews = visibleReviews,
                onAddReviewClick = {
                    if (!session.isAuthenticated) {
                        scope.launch {
                            showLoginPromptSnackbar(
                                snackbarHostState = snackbarHostState,
                                message = "Zaloguj się, aby dodać opinię o kaucjomacie.",
                                onOpenLogin = {
                                    authIntent = "REVIEW"
                                    showAuthDialog = true
                                },
                            )
                        }
                    } else {
                        showAddReviewDialog = true
                    }
                },
                onReportReviewClick = { review ->
                    if (!session.isAuthenticated) {
                        scope.launch {
                            showLoginPromptSnackbar(
                                snackbarHostState = snackbarHostState,
                                message = "Zaloguj się, aby zgłosić nieodpowiednią opinię.",
                                onOpenLogin = { showAuthDialog = true },
                            )
                        }
                    } else {
                        ugcReportTarget = UgcTargetType.REVIEW to review.id
                    }
                },
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showReturnDialog) {
        ReturnPackagesDialog(
            machineName = displayedMachine.name,
            isSubmitting = isSubmittingReturn,
            onDismiss = { showReturnDialog = false },
            onSubmit = { itemsCount ->
                isSubmittingReturn = true
                scope.launch {
                    val result = AppRepositories.packageReturnRepository.recordPackageReturn(
                        machineId = machine.id,
                        itemsCount = itemsCount,
                    )
                    isSubmittingReturn = false
                    result.onSuccess { updatedPct ->
                        showReturnDialog = false
                        val nextStatus = when {
                            displayedMachine.status == MachineStatus.FAULT -> MachineStatus.FAULT
                            updatedPct >= 100 -> MachineStatus.FULL
                            updatedPct >= 80 -> MachineStatus.ALMOST_FULL
                            else -> MachineStatus.WORKING
                        }
                        val updated = displayedMachine.copy(
                            fillPct = updatedPct,
                            status = nextStatus,
                            lastEstimatedLabel = "Przed chwilą",
                        )
                        displayedMachine = updated
                        onMachineUpdated(updated)
                        MachineTrafficRepository.invalidateMachine(machine.id)
                        trafficRefreshTick++
                        if (isAdmin) adminStatsRefreshTick++
                        snackbarHostState.showSnackbar(
                            "Zapisano +$itemsCount szt. • szacowane zapełnienie: $updatedPct%",
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Błąd zapisu zwrotu")
                    }
                }
            },
        )
    }

    reportDialogType?.let { initialType ->
        ReportMachineDialog(
            initialType = initialType,
            machineName = displayedMachine.name,
            isSubmitting = isSubmittingReport,
            onDismiss = { reportDialogType = null },
            onSubmit = { type, note ->
                isSubmittingReport = true
                scope.launch {
                    val result = AppRepositories.reportRepository.submitReport(
                        machineId = machine.id,
                        type = type,
                        note = note,
                    )
                    isSubmittingReport = false
                    result.onSuccess {
                        reportDialogType = null
                        val updated = if (type == ReportType.FULL) {
                            displayedMachine.copy(status = MachineStatus.FULL, fillPct = 100)
                        } else {
                            displayedMachine.copy(status = MachineStatus.FAULT)
                        }
                        displayedMachine = updated
                        onMachineUpdated(updated)
                        MachineTrafficRepository.invalidateMachine(machine.id)
                        trafficRefreshTick++
                        if (isAdmin) adminStatsRefreshTick++
                        val msg = if (type == ReportType.FULL) {
                            "Zgłoszono przepełnienie automatu (100%)"
                        } else {
                            "Zgłoszono awarię techniczną automatu"
                        }
                        snackbarHostState.showSnackbar(msg)
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Błąd wysyłania zgłoszenia")
                    }
                }
            },
        )
    }

    if (showAddReviewDialog) {
        AddReviewDialog(
            isSubmitting = isSubmittingReview,
            onDismiss = { showAddReviewDialog = false },
            onSubmit = { rating, comment ->
                isSubmittingReview = true
                scope.launch {
                    val result = AppRepositories.reviewRepository.addReview(
                        machineId = machine.id,
                        authorName = session.displayName.ifBlank { "Użytkownik" },
                        rating = rating,
                        comment = comment,
                    )
                    isSubmittingReview = false
                    result.onSuccess {
                        showAddReviewDialog = false
                        reviewsRefreshTick++
                        snackbarHostState.showSnackbar("Twoja opinia została opublikowana!")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Błąd zapisu opinii")
                    }
                }
            },
        )
    }

    if (showAuthDialog) {
        ConnectedAuthDialog(
            onDismiss = {
                showAuthDialog = false
                authIntent = null
            },
            onAuthenticated = {
                val pending = authIntent
                showAuthDialog = false
                authIntent = null
                when (pending) {
                    "REVIEW" -> showAddReviewDialog = true
                    "PHOTO" -> photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }
            },
        )
    }

    if (showPhotoDialog) {
        MachinePhotoDialog(
            machine = displayedMachine,
            onDismiss = { if (!isUploadingPhoto) showPhotoDialog = false },
            onUploadPhotoClick = if (session.isAuthenticated) {
                {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }
            } else {
                {
                    showPhotoDialog = false
                    authIntent = "PHOTO"
                    showAuthDialog = true
                }
            },
            onReportPhotoClick = {
                showPhotoDialog = false
                if (!session.isAuthenticated) {
                    scope.launch {
                        showLoginPromptSnackbar(
                            snackbarHostState = snackbarHostState,
                            message = "Zaloguj się, aby zgłosić nieodpowiednie zdjęcie.",
                            onOpenLogin = { showAuthDialog = true },
                        )
                    }
                } else {
                    ugcReportTarget = UgcTargetType.PHOTO to null
                }
            },
            isUploading = isUploadingPhoto,
            requiresModeration = !isAdmin,
        )
    }

    ugcReportTarget?.let { (targetType, reviewId) ->
        ReportContentDialog(
            targetType = targetType,
            isSubmitting = isSubmittingUgcReport,
            onDismiss = { ugcReportTarget = null },
            onSubmit = { reason, details ->
                if (isSubmittingUgcReport) return@ReportContentDialog
                isSubmittingUgcReport = true
                scope.launch {
                    val result = AppRepositories.contentReportRepository.reportContent(
                        targetType = targetType,
                        machineId = machine.id,
                        reviewId = reviewId,
                        reason = reason,
                        details = details,
                    )
                    isSubmittingUgcReport = false
                    result.onSuccess {
                        if (targetType == UgcTargetType.REVIEW && reviewId != null) {
                            hiddenReviewIds = AppCompliancePrefs.hideReview(context, reviewId)
                        }
                        ugcReportTarget = null
                        val confirmMsg = if (targetType == UgcTargetType.REVIEW) {
                            "Dziękujemy! Opinia została ukryta i przekazana do moderacji."
                        } else {
                            "Dziękujemy! Zgłoszenie zostało przekazane do moderacji."
                        }
                        snackbarHostState.showSnackbar(confirmMsg)
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Nie udało się wysłać zgłoszenia moderacyjnego.")
                    }
                }
            },
        )
    }

    if (showEmptyConfirm) {
        EmptyMachineConfirmationDialog(
            machineName = displayedMachine.name,
            isEmptying = isEmptying,
            onDismiss = { showEmptyConfirm = false },
            onConfirm = {
                showEmptyConfirm = false
                isEmptying = true
                scope.launch {
                    val result = AppRepositories.machineRepository.markMachineEmptied(displayedMachine.id)
                    isEmptying = false
                    result.onSuccess { updated ->
                        val merged = updated.copy(distanceMeters = displayedMachine.distanceMeters)
                        displayedMachine = merged
                        onMachineUpdated(merged)
                        if (isAdmin) adminStatsRefreshTick++
                        snackbarHostState.showSnackbar(
                            "Zresetowano ${updated.name}: stan 0% i status Działa.",
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(
                            err.message ?: "Nie udało się zresetować stanu kaucjomatu.",
                        )
                    }
                }
            },
        )
    }

    if (showAdminEditDialog && isAdmin) {
        AdminMachineFormDialog(
            initialMachine = displayedMachine,
            isSubmitting = isSavingAdminEdit,
            errorMessage = adminEditError,
            onDismiss = { showAdminEditDialog = false },
            onSubmit = { input, pickedUri ->
                if (isSavingAdminEdit) return@AdminMachineFormDialog
                isSavingAdminEdit = true
                adminEditError = null
                scope.launch {
                    val effectiveInput = if (pickedUri != null && SupabaseClientProvider.client == null) {
                        input.copy(photoUrl = pickedUri.toString())
                    } else {
                        input
                    }
                    val saveResult = AppRepositories.machineRepository.upsertMachine(effectiveInput)
                    saveResult.onSuccess { savedMachine ->
                        var finalMachine = savedMachine.copy(distanceMeters = displayedMachine.distanceMeters)
                        var photoWarning: String? = null
                        if (pickedUri != null && SupabaseClientProvider.client != null) {
                            val uploadRes = AppRepositories.photoRepository(context)
                                .uploadMachinePhoto(savedMachine.id, pickedUri)
                            uploadRes.onSuccess { uploadedUrl ->
                                finalMachine = finalMachine.copy(photoUrl = uploadedUrl)
                            }.onFailure { err ->
                                photoWarning = err.message ?: "nie udało się wysłać zdjęcia"
                            }
                        }
                        isSavingAdminEdit = false
                        showAdminEditDialog = false
                        displayedMachine = finalMachine
                        onMachineUpdated(finalMachine)
                        adminStatsRefreshTick++
                        val msg = if (photoWarning != null) {
                            "Zapisano zmiany. Uwaga: $photoWarning"
                        } else {
                            "Zapisano zmiany w ${finalMachine.name}."
                        }
                        snackbarHostState.showSnackbar(msg)
                    }.onFailure { err ->
                        isSavingAdminEdit = false
                        adminEditError = err.message ?: "Nie udało się zapisać zmian."
                    }
                }
            },
        )
    }
}

@Composable
private fun DetailsHeroPhotoCard(
    machine: Machine,
    resolvedPhoto: ResolvedMachinePhoto,
    onPhotoClick: () -> Unit,
) {
    val statusStyle = machineStatusStyle(machine.status)
    val fallbackRes = MachinePhotoFallback.drawableResFor(machine)
    val resolvedPhotoUrl = resolvedPhoto.url?.takeIf { it.isNotBlank() }
    val imageModel: Any = resolvedPhotoUrl ?: fallbackRes
    val needsCommunityPhoto = resolvedPhotoUrl == null || resolvedPhoto.isMapillaryPreview

    Card(
        onClick = onPhotoClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageModel,
                contentDescription = "Zdjęcie ${machine.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            0.42f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.weight(1f, fill = false),
                    shape = RoundedCornerShape(999.dp),
                    color = statusStyle.badgeBg.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusStyle.barColor),
                        )
                        Text(
                            text = if (machine.status == MachineStatus.WORKING) {
                                "Działa poprawnie"
                            } else {
                                machine.status.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusStyle.badgeText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.01f))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = machine.openingHours,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (resolvedPhoto.isMapillaryPreview && !resolvedPhoto.attribution.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = 50.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                ) {
                    Text(
                        text = resolvedPhoto.attribution,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = machine.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = machine.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                if (needsCommunityPhoto) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = "Dodaj zdjęcie kaucjomatu",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Dodaj zdjęcie",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = "Powiększ lub zmień zdjęcie",
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapillaryAttributionNote(
    onAddPhotoClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onAddPhotoClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Ujęcie ulicy z Mapillary (CC BY-SA 4.0)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Dodaj zdjęcie automatu, aby zastąpić ten podgląd.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Outlined.AddAPhoto,
                contentDescription = "Dodaj zdjęcie automatu",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DetailsQuickMetricsRow(
    machine: Machine,
    averageRating: Double,
    reviewsCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MetricTile(
            icon = Icons.Outlined.Place,
            label = formatDistanceWithWalkTime(machine.distanceMeters),
            subtitle = "Odległość",
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1.35f),
        )
        MetricTile(
            icon = Icons.Outlined.Star,
            label = String.format(Locale.US, "%.1f (%d)", averageRating, reviewsCount),
            subtitle = "Ocena",
            containerColor = WarningAmberContainer,
            contentColor = OnWarningAmberContainer,
            modifier = Modifier.weight(1f),
        )
        MetricTile(
            icon = Icons.Outlined.Recycling,
            label = "~${machine.capacity} szt.",
            subtitle = "Pojemność",
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = contentColor,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailsFillLevelCard(machine: Machine) {
    val statusStyle = machineStatusStyle(machine.status)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Szacowane zapełnienie",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = machine.lastEstimatedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${machine.fillPct}%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusStyle.barColor,
                )
            }

            LinearProgressIndicator(
                progress = { machine.fillPct / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = statusStyle.barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun DetailsActionGrid(
    machine: Machine,
    isStaff: Boolean,
    isEmptying: Boolean,
    onReturnClick: () -> Unit,
    onReportFullClick: () -> Unit,
    onReportFaultClick: () -> Unit,
    onMarkEmptiedClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            onClick = onReturnClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Recycling,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Oddałem opakowania",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "Zapisz liczbę oddanych sztuk i zaktualizuj zapełnienie",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ActionGridTile(
                icon = Icons.Outlined.Inventory2,
                title = "Zgłoś pełny",
                iconTint = WarningAmber,
                onClick = onReportFullClick,
                modifier = Modifier.weight(1f),
            )
            ActionGridTile(
                icon = Icons.Outlined.Build,
                title = "Zgłoś awarię",
                iconTint = MaterialTheme.colorScheme.error,
                onClick = onReportFaultClick,
                modifier = Modifier.weight(1f),
            )
        }

        if (isStaff) {
            val alreadyEmpty = machine.fillPct == 0 && machine.status == MachineStatus.WORKING
            Card(
                onClick = onMarkEmptiedClick,
                enabled = !isEmptying && !alreadyEmpty,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isEmptying -> "Oznaczanie opróżnienia..."
                            alreadyEmpty -> "Automat opróżniony (0%)"
                            else -> "Oznacz jako opróżniony (0%)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionGridTile(
    icon: ImageVector,
    title: String,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.heightIn(min = 76.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdminMachineManagementCard(
    machine: Machine,
    stats: StoreMachineStats?,
    isLoadingStats: Boolean,
    statsError: String?,
    isEmptying: Boolean,
    isUploadingPhoto: Boolean,
    onRefreshStats: () -> Unit,
    onResetClick: () -> Unit,
    onEditClick: () -> Unit,
    onChangePhotoClick: () -> Unit,
) {
    val alreadyClean = machine.fillPct == 0 && machine.status == MachineStatus.WORKING
    val isFault = machine.status == MachineStatus.FAULT

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Zarządzanie i statystyki (Admin)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onRefreshStats,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Odśwież statystyki",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Główna akcja resetu 0% / wyłączenia awarii
            Button(
                onClick = onResetClick,
                enabled = !isEmptying && !alreadyClean,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (isEmptying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = when {
                        isEmptying -> "Resetowanie stanu..."
                        isFault -> "Wyłącz awarię i zresetuj do 0%"
                        alreadyClean -> "Automat sprawny i pusty (0%)"
                        else -> "Resetuj stan do 0% (Działa)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Edycja danych i bezpośrednia zmiana zdjęcia
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edytuj dane", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onChangePhotoClick,
                    enabled = !isUploadingPhoto,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isUploadingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AddAPhoto,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isUploadingPhoto) "Wysyłanie..." else "Zmień zdjęcie", maxLines = 1)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Sekcja statystyk kaucjomatu (KPI + wykres godzin szczytu)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Statystyki kaucjomatu",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            when {
                isLoadingStats && stats == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                }
                stats != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AdminKpiPill(
                            label = "Dzisiaj",
                            value = "${stats.todayCount} szt.",
                            modifier = Modifier.weight(1f),
                        )
                        AdminKpiPill(
                            label = "Miesiąc",
                            value = "${stats.monthCount} szt.",
                            modifier = Modifier.weight(1f),
                        )
                        AdminKpiPill(
                            label = "Śr. reakcja",
                            value = if (stats.avgEmptyingMinutes > 0) "${stats.avgEmptyingMinutes} min" else "-",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (stats.hourlyBuckets.isNotEmpty()) {
                        AdminPeakHoursMiniChart(
                            buckets = stats.hourlyBuckets,
                            peakHourLabel = stats.peakHourLabel,
                        )
                    }
                }
                !statsError.isNullOrBlank() -> {
                    Text(
                        text = statsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminKpiPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AdminPeakHoursMiniChart(
    buckets: List<HourlyBucket>,
    peakHourLabel: String?,
) {
    val maxVal = (buckets.maxOfOrNull { it.itemsCount } ?: 0).coerceAtLeast(1)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Godziny szczytu (30 dni)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (peakHourLabel != null) {
                    Text(
                        text = "Szczyt: $peakHourLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 84.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                buckets.forEach { bucket ->
                    val fraction = (bucket.itemsCount.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val isPeak = bucket.hourLabel == peakHourLabel && bucket.itemsCount > 0
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (bucket.itemsCount > 0) {
                            Text(
                                text = bucket.itemsCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPeak) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height((36.dp * fraction).coerceAtLeast(5.dp))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    if (isPeak) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                    },
                                ),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bucket.hourLabel.substringBefore(":"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsNavigationBottomBar(
    onNavigateInApp: () -> Unit,
    onOpenGoogleMaps: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onNavigateInApp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.NearMe,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Nawiguj w apce",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalButton(
                onClick = onOpenGoogleMaps,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Map,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Google Maps",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MachineDetailsScreenPreview() {
    KaucjomatGoTheme {
        MachineDetailsScreen(
            machine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first(),
            isFavorite = true,
            onToggleFavorite = {},
            onNavigateBack = {},
        )
    }
}
