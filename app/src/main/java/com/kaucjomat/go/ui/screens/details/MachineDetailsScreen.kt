package com.kaucjomat.go.ui.screens.details

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineReview
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.components.AddReviewDialog
import com.kaucjomat.go.ui.components.EmptyMachineConfirmationDialog
import com.kaucjomat.go.ui.components.MachinePhotoDialog
import com.kaucjomat.go.ui.components.MachinePhotoThumbnail
import com.kaucjomat.go.ui.components.ReportMachineDialog
import com.kaucjomat.go.ui.components.ReturnPackagesDialog
import com.kaucjomat.go.ui.components.ReviewsSection
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.WarningAmber
import com.kaucjomat.go.ui.theme.machineStatusStyle
import com.kaucjomat.go.ui.util.MachinePhotoFallback
import com.kaucjomat.go.ui.util.openExternalNavigation
import com.kaucjomat.go.ui.util.rememberResolvedMachinePhotoUrl
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Ekran szczegółów wybranego kaucjomatu ze zdjęciem, wspólnym paskiem zapełnienia oraz akcjami.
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
    val statusStyle = machineStatusStyle(machine.status)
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
    var isSubmittingReview by remember { mutableStateOf(false) }
    var reviewsRefreshTick by remember { mutableIntStateOf(0) }
    var reviews by remember(machine.id) { mutableStateOf<List<MachineReview>>(emptyList()) }
    var localPhotoUrl by remember(machine.id, machine.photoUrl) { mutableStateOf(machine.photoUrl) }
    val displayedMachine = remember(machine, localPhotoUrl) {
        machine.copy(photoUrl = localPhotoUrl)
    }
    val averageRating = remember(reviews, machine.ratingAvg) {
        if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else machine.ratingAvg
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
                    Column {
                        Text(
                            text = machine.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = machine.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusStyle.badgeBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(8.dp),
                                    shape = CircleShape,
                                    color = statusStyle.barColor,
                                ) {}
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
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = Color.Transparent,
                        ) {
                            Text(
                                text = machine.openingHours,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    val resolvedPhotoUrl = rememberResolvedMachinePhotoUrl(displayedMachine)
                    MachinePhotoThumbnail(
                        photoUrl = resolvedPhotoUrl,
                        contentDescription = "Zdjęcie ${displayedMachine.name}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                        fallbackDrawableRes = MachinePhotoFallback.drawableResFor(displayedMachine),
                        onClick = { showPhotoDialog = true },
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Zapełnienie opakowaniami kaucyjnymi:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${machine.fillPct}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusStyle.barColor,
                                )
                            }

                            LinearProgressIndicator(
                                progress = { machine.fillPct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = statusStyle.barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = machine.lastEstimatedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Poj. ~${machine.capacity} szt.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onNavigateToMachine(machine) },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NearMe,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Nawiguj w apce",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val opened = openExternalNavigation(context, machine)
                                if (!opened) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Brak aplikacji do obsługi map na urządzeniu")
                                    }
                                }
                            },
                            modifier = Modifier.height(42.dp),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Google Maps",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = { showReturnDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Recycling,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Oddałem opakowania (aktualizuj zapełnienie)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { reportDialogType = ReportType.FULL },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Zgłoś pełny",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }

                        OutlinedButton(
                            onClick = { reportDialogType = ReportType.FAULT },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Build,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Zgłoś awarię",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }

                    if (session.role == UserRole.STORE || session.role == UserRole.ADMIN) {
                        val alreadyEmpty = machine.fillPct == 0 && machine.status == MachineStatus.WORKING
                        FilledTonalButton(
                            onClick = { showEmptyConfirm = true },
                            enabled = !isEmptying && !alreadyEmpty,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isEmptying -> "Oznaczanie opróżnienia..."
                                    alreadyEmpty -> "Automat opróżniony (0%)"
                                    else -> "Oznacz jako opróżniony (0%)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            ReviewsSection(
                averageRating = averageRating,
                reviews = reviews,
                onAddReviewClick = {
                    if (!session.isAuthenticated) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Zaloguj się w zakładce Profil, aby dodać opinię o kaucjomacie.",
                            )
                        }
                    } else {
                        showAddReviewDialog = true
                    }
                },
            )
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
                    showReturnDialog = false
                    result.onSuccess { updatedPct ->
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
                    reportDialogType = null
                    result.onSuccess {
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
                    showAddReviewDialog = false
                    result.onSuccess {
                        reviewsRefreshTick++
                        snackbarHostState.showSnackbar("Twoja opinia została opublikowana!")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Błąd zapisu opinii")
                    }
                }
            },
        )
    }

    if (showPhotoDialog) {
        MachinePhotoDialog(
            machine = displayedMachine,
            onDismiss = { showPhotoDialog = false },
            onUploadPhotoClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            isUploading = isUploadingPhoto,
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
