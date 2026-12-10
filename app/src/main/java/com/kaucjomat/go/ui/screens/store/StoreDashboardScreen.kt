package com.kaucjomat.go.ui.screens.store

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.SampleStoreAlerts
import com.kaucjomat.go.data.local.SampleStoreStats
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.HourlyBucket
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.StoreAlert
import com.kaucjomat.go.domain.model.StoreMachineStats
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.components.EmptyMachineConfirmationDialog
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import kotlinx.coroutines.launch

/**
 * Dashboard sklepu wyświetlający wskaźniki KPI oraz wykres obłożenia w godzinach szczytu.
 */
@Composable
fun StoreDashboardScreen(
    machines: List<Machine>,
    onNavigateBack: () -> Unit,
    onOpenStoreApplication: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedMachineId by remember {
        mutableStateOf(machines.firstOrNull()?.id)
    }
    var stats by remember { mutableStateOf<StoreMachineStats?>(null) }
    var alerts by remember { mutableStateOf<List<StoreAlert>>(emptyList()) }
    var resolvingAlertIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoading by remember { mutableStateOf(false) }
    var isEmptying by remember { mutableStateOf(false) }
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val pushEnabled by if (isPreview) {
        remember { mutableStateOf(true) }
    } else {
        AppRepositories.storeAlertRepository.observePushEnabled().collectAsState(initial = true)
    }

    val selectedMachine = remember(machines, selectedMachineId) {
        machines.firstOrNull { it.id == selectedMachineId } ?: machines.firstOrNull()
    }

    LaunchedEffect(selectedMachine?.id, refreshTick, isPreview) {
        if (isPreview) return@LaunchedEffect
        val targetId = selectedMachine?.id ?: return@LaunchedEffect
        if (stats?.machineId != targetId) {
            stats = null
        }
        isLoading = true
        errorMessage = null
        val result = AppRepositories.storeStatsRepository.loadStoreStats(targetId)
        isLoading = false
        result.onSuccess { loaded ->
            stats = loaded
        }.onFailure { err ->
            errorMessage = err.message ?: "Nie udało się pobrać statystyk sklepu."
        }
    }

    LaunchedEffect(selectedMachine?.id, isPreview) {
        if (isPreview) return@LaunchedEffect
        val targetId = selectedMachine?.id ?: return@LaunchedEffect
        alerts = emptyList()
        AppRepositories.storeAlertRepository
            .observeAlerts(targetId)
            .collect { alerts = it }
    }

    StoreDashboardContent(
        machines = machines,
        selectedMachine = selectedMachine,
        stats = stats,
        alerts = alerts,
        pushEnabled = pushEnabled,
        isLoading = isLoading,
        isEmptying = isEmptying,
        errorMessage = errorMessage,
        snackbarHostState = snackbarHostState,
        onSelectMachine = { selectedMachineId = it.id },
        onRefresh = { refreshTick++ },
        onEmptyMachineClick = { showEmptyConfirm = true },
        onTogglePush = { enabled ->
            scope.launch {
                AppRepositories.storeAlertRepository.setPushEnabled(enabled)
                    .onSuccess {
                        val msg = if (enabled) {
                            "Powiadomienia PUSH sklepu włączone."
                        } else {
                            "Powiadomienia PUSH sklepu wyłączone."
                        }
                        snackbarHostState.showSnackbar(msg)
                    }
                    .onFailure { err ->
                        snackbarHostState.showSnackbar(
                            err.message ?: "Nie udało się zapisać ustawień powiadomień.",
                        )
                    }
            }
        },
        onResolveAlert = { alert ->
            if (resolvingAlertIds.contains(alert.id)) return@StoreDashboardContent
            resolvingAlertIds = resolvingAlertIds + alert.id
            scope.launch {
                val res = AppRepositories.storeAlertRepository.resolveAlert(alert.id)
                resolvingAlertIds = resolvingAlertIds - alert.id
                res.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        err.message ?: "Nie udało się oznaczyć alertu jako rozwiązany.",
                    )
                }
            }
        },
        onNavigateBack = onNavigateBack,
        onOpenStoreApplication = onOpenStoreApplication,
        modifier = modifier,
    )

    val confirmTarget = selectedMachine
    if (showEmptyConfirm && confirmTarget != null) {
        EmptyMachineConfirmationDialog(
            machineName = confirmTarget.name,
            isEmptying = isEmptying,
            onDismiss = { showEmptyConfirm = false },
            onConfirm = {
                showEmptyConfirm = false
                isEmptying = true
                scope.launch {
                    val result = AppRepositories.machineRepository.markMachineEmptied(confirmTarget.id)
                    isEmptying = false
                    result.onSuccess { updated ->
                        refreshTick++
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoreDashboardContent(
    machines: List<Machine>,
    selectedMachine: Machine?,
    stats: StoreMachineStats?,
    alerts: List<StoreAlert>,
    pushEnabled: Boolean,
    isLoading: Boolean,
    isEmptying: Boolean,
    errorMessage: String?,
    snackbarHostState: SnackbarHostState,
    onSelectMachine: (Machine) -> Unit,
    onRefresh: () -> Unit,
    onEmptyMachineClick: () -> Unit,
    onTogglePush: (Boolean) -> Unit,
    onResolveAlert: (StoreAlert) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenStoreApplication: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectorExpanded by remember { mutableStateOf(false) }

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
                            text = "Panel Sklepu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Statystyki kaucjomatu i godziny szczytu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Odśwież statystyki",
                        )
                    }
                    TextButton(onClick = onOpenStoreApplication) {
                        Text("Wniosek")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (machines.size > 1 && selectedMachine != null) {
                ExposedDropdownMenuBox(
                    expanded = selectorExpanded,
                    onExpandedChange = { selectorExpanded = it },
                ) {
                    OutlinedTextField(
                        value = "${selectedMachine.name} (${selectedMachine.address})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Zarządzany kaucjomat") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = selectorExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = selectorExpanded,
                        onDismissRequest = { selectorExpanded = false },
                    ) {
                        machines.forEach { machine ->
                            DropdownMenuItem(
                                text = { Text("${machine.name} • ${machine.address}") },
                                onClick = {
                                    onSelectMachine(machine)
                                    selectorExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            if (selectedMachine == null) {
                EmptyAssignedMachineCard(onOpenStoreApplication = onOpenStoreApplication)
                return@Column
            }

            AssignedMachineSummaryCard(
                machine = selectedMachine,
                isEmptying = isEmptying,
                onEmptyMachineClick = onEmptyMachineClick,
            )

            if (isLoading && stats == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (!errorMessage.isNullOrBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        OutlinedButton(onClick = onRefresh) {
                            Text("Spróbuj ponownie")
                        }
                    }
                }
            } else if (stats != null) {
                StoreKpiRow(stats = stats)
                PeakHoursChartCard(stats = stats)
            }

            PushNotificationSettingsCard(
                pushEnabled = pushEnabled,
                onTogglePush = onTogglePush,
            )

            StoreAlertsHistorySection(
                alerts = alerts,
                onResolveAlert = onResolveAlert,
            )
        }
    }
}

@Composable
private fun AssignedMachineSummaryCard(
    machine: Machine,
    isEmptying: Boolean,
    onEmptyMachineClick: () -> Unit,
) {
    val alreadyEmptyAndWorking = machine.fillPct == 0 && machine.status == MachineStatus.WORKING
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "✓ Dostęp aktywny",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "${machine.address} • Status bieżący: ${machine.fillPct}% (${machine.status.label})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Pojemność kosza: ${machine.capacity} opakowań • ${machine.lastEstimatedLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onEmptyMachineClick,
                enabled = !isEmptying && !alreadyEmptyAndWorking,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
            ) {
                if (isEmptying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isEmptying -> "Oznaczanie opróżnienia..."
                        alreadyEmptyAndWorking -> "Automat jest już pusty (0%)"
                        else -> "Oznacz automat jako opróżniony (0%)"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun StoreKpiRow(stats: StoreMachineStats) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KpiStatTile(
            title = "Dzisiaj",
            value = formatPolishCount(stats.todayCount),
            subtitle = "opakowań",
            valueColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        KpiStatTile(
            title = "Miesiąc",
            value = formatPolishCount(stats.monthCount),
            subtitle = "opakowań",
            valueColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        KpiStatTile(
            title = "Śr. opróżnianie",
            value = "${stats.avgEmptyingMinutes} min",
            subtitle = "od alertu",
            valueColor = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun KpiStatTile(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PeakHoursChartCard(stats: StoreMachineStats) {
    val maxVolume = remember(stats.hourlyBuckets) {
        stats.hourlyBuckets.maxOfOrNull { it.itemsCount }?.coerceAtLeast(1) ?: 1
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
                Column {
                    Text(
                        text = "Obłożenie w godzinach szczytu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Rozkład zwrotów z ostatnich 30 dni",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                stats.peakHourLabel?.let { peak ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "Szczyt: $peak",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (stats.hourlyBuckets.isEmpty()) {
                Text(
                    text = "Brak zarejestrowanych zwrotów dla wykresu godzinowego.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    stats.hourlyBuckets.forEach { bucket ->
                        PeakHourBar(
                            bucket = bucket,
                            maxVolume = maxVolume,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeakHourBar(
    bucket: HourlyBucket,
    maxVolume: Int,
    modifier: Modifier = Modifier,
) {
    val fraction = (bucket.itemsCount.toFloat() / maxVolume.toFloat()).coerceIn(0.08f, 1f)
    val barHeight = (92f * fraction).dp
    val barColor = if (bucket.isPeak) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            text = bucket.itemsCount.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(barHeight)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(barColor),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = bucket.hourLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (bucket.isPeak) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun PushNotificationSettingsCard(
    pushEnabled: Boolean,
    onTogglePush: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (pushEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                    contentDescription = null,
                    tint = if (pushEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column {
                    Text(
                        text = "Powiadomienia PUSH o przepełnieniu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Natychmiastowy alert na telefon kierownika sklepu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = pushEnabled,
                onCheckedChange = onTogglePush,
            )
        }
    }
}

@Composable
private fun StoreAlertsHistorySection(
    alerts: List<StoreAlert>,
    onResolveAlert: (StoreAlert) -> Unit,
) {
    val activeCount = remember(alerts) { alerts.count { !it.isResolved } }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Ostatnie alerty sklepu",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            if (activeCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "$activeCount aktywne",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        if (alerts.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Text(
                    text = "Brak zarejestrowanych alertów dla wybranego kaucjomatu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            alerts.forEach { alert ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (alert.isResolved) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                        },
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (alert.isResolved) Icons.Outlined.CheckCircle else Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (alert.isResolved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${alert.message} • ${alert.createdAtLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!alert.isResolved) {
                            TextButton(onClick = { onResolveAlert(alert) }) {
                                Text("Rozwiąż")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAssignedMachineCard(onOpenStoreApplication: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = "Brak przypisanego kaucjomatu do konta sklepu.",
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(onClick = onOpenStoreApplication) {
                Text("Złóż wniosek o dostęp")
            }
        }
    }
}

private fun formatPolishCount(value: Int): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    return digits.reversed().chunked(3).joinToString(" ").reversed()
}

@Preview(showBackground = true)
@Composable
private fun StoreDashboardScreenPreview() {
    val machines = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)
    val first = machines.first()
    KaucjomatGoTheme {
        StoreDashboardContent(
            machines = machines,
            selectedMachine = first,
            stats = SampleStoreStats.getForMachine(first.id),
            alerts = SampleStoreAlerts.currentAlerts(first.id),
            pushEnabled = true,
            isLoading = false,
            isEmptying = false,
            errorMessage = null,
            snackbarHostState = remember { SnackbarHostState() },
            onSelectMachine = {},
            onRefresh = {},
            onEmptyMachineClick = {},
            onTogglePush = {},
            onResolveAlert = {},
            onNavigateBack = {},
            onOpenStoreApplication = {},
        )
    }
}
