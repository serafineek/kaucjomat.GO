package com.kaucjomat.go.ui.screens.details

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineReview
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.domain.repository.UgcTargetType
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.components.AddReviewDialog
import com.kaucjomat.go.ui.components.ConnectedAuthDialog
import com.kaucjomat.go.ui.components.EmptyMachineConfirmationDialog
import com.kaucjomat.go.ui.components.MachinePhotoDialog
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
import com.kaucjomat.go.ui.util.rememberResolvedMachinePhotoUrl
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
    var localPhotoUrl by remember(machine.id, machine.photoUrl) { mutableStateOf(machine.photoUrl) }
    val displayedMachine = remember(machine, localPhotoUrl) {
        machine.copy(photoUrl = localPhotoUrl)
    }
    val resolvedPhotoUrl = rememberResolvedMachinePhotoUrl(displayedMachine)
    val averageRating = remember(visibleReviews, machine.ratingAvg) {
        if (visibleReviews.isNotEmpty()) visibleReviews.map { it.rating }.average() else machine.ratingAvg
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
            val result = AppRepositories.photoRepository(context).uploadMachinePhoto(machine.id, uri)
            isUploadingPhoto = false
            result.onSuccess { uploadedUrl ->
                localPhotoUrl = uploadedUrl
                snackbarHostState.showSnackbar("Zaktualizowano zdjęcie kaucjomatu")
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: "Nie udało się wysłać zdjęcia")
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
                            text = machine.storeName,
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
                                text = machine.code,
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
                resolvedPhotoUrl = resolvedPhotoUrl,
                onPhotoClick = { showPhotoDialog = true },
            )

            DetailsQuickMetricsRow(
                machine = displayedMachine,
                averageRating = averageRating,
                reviewsCount = reviews.size.coerceAtLeast(machine.ratingCount),
            )

            DetailsFillLevelCard(machine = displayedMachine)

            DetailsActionGrid(
                machine = displayedMachine,
                isStaff = session.role == UserRole.STORE || session.role == UserRole.ADMIN,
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
                                onOpenLogin = { showAuthDialog = true },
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
            onDismiss = { showAuthDialog = false },
            onAuthenticated = {
                showAuthDialog = false
                showAddReviewDialog = true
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
            machineName = machine.name,
            isEmptying = isEmptying,
            onDismiss = { showEmptyConfirm = false },
            onConfirm = {
                showEmptyConfirm = false
                isEmptying = true
                scope.launch {
                    val result = AppRepositories.machineRepository.markMachineEmptied(machine.id)
                    isEmptying = false
                    result.onSuccess { updated ->
                        snackbarHostState.showSnackbar(
                            "Oznaczono ${updated.name} jako opróżniony (0%).",
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(
                            err.message ?: "Nie udało się oznaczyć opróżnienia.",
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun DetailsHeroPhotoCard(
    machine: Machine,
    resolvedPhotoUrl: String?,
    onPhotoClick: () -> Unit,
) {
    val statusStyle = machineStatusStyle(machine.status)
    val fallbackRes = MachinePhotoFallback.drawableResFor(machine)
    val imageModel: Any = resolvedPhotoUrl?.takeIf { it.isNotBlank() } ?: fallbackRes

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusStyle.badgeBg.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                        )
                    }
                }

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
                        )
                    }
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
            )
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
                    .height(50.dp),
                shape = RoundedCornerShape(999.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.NearMe,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Nawiguj w apce",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            FilledTonalButton(
                onClick = onOpenGoogleMaps,
                modifier = Modifier.height(50.dp),
                shape = RoundedCornerShape(999.dp),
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
