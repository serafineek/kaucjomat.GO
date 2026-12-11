package com.kaucjomat.go.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.BuildConfig
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.UserReturnStats
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.ui.components.ConnectedAuthDialog
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.util.LegalLinks
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Ekran profilu użytkownika z logowaniem, podziałem na role i przełącznikiem motywu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onOpenStoreApplication: () -> Unit = {},
    onOpenStoreDashboard: () -> Unit = {},
    onOpenAdminRequests: () -> Unit = {},
    onOpenAdminMachines: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val session by if (isPreview) {
        remember { mutableStateOf(UserSession()) }
    } else {
        AppRepositories.authRepository.session.collectAsState()
    }

    var showAuthDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var demoModeUnlocked by rememberSaveable { mutableStateOf(false) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var userReturnStats by remember { mutableStateOf<UserReturnStats?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(session.role, session.isAuthenticated) {
        if (BuildConfig.DEBUG && session.role == UserRole.ADMIN) {
            demoModeUnlocked = true
        } else if (!session.isAuthenticated) {
            demoModeUnlocked = false
            secretTapCount = 0
        }
    }

    LaunchedEffect(isPreview, session.isAuthenticated, session.returnedCount) {
        if (!isPreview && session.isAuthenticated) {
            AppRepositories.authRepository.syncSessionFromBackend()
            AppRepositories.packageReturnRepository.loadMyReturnStats()
                .onSuccess { loaded -> userReturnStats = loaded }
        } else if (!session.isAuthenticated) {
            userReturnStats = null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profil",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    if (BuildConfig.DEBUG) {
                                        secretTapCount++
                                        if (secretTapCount >= 5) {
                                            demoModeUnlocked = true
                                        }
                                    }
                                },
                            )
                        },
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = session.initials,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = session.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = session.role.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = session.email ?: "Zaloguj się, aby odblokować zgłoszenia i panel sklepu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (session.isAuthenticated) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    AppRepositories.authRepository.signOut().onFailure { err ->
                                        snackbarHostState.showSnackbar(
                                            err.message ?: "Wylogowano lokalnie (błąd synchronizacji sieci).",
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wyloguj się")
                        }
                        TextButton(
                            onClick = { showDeleteAccountDialog = true },
                            enabled = !isDeletingAccount,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Usuń konto trwale")
                        }
                    } else {
                        Button(
                            onClick = {
                                showAuthDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Zaloguj lub załóż konto")
                        }
                    }
                }
            }

            if (session.isAuthenticated) {
                EcoImpactCard(
                    session = session,
                    stats = userReturnStats,
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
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
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = if (isDarkTheme) "Tryb ciemny" else "Tryb jasny",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Motyw Material Design 3",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onToggleDarkTheme,
                    )
                }
            }

            if (BuildConfig.DEBUG && demoModeUnlocked) {
                DemoRoleSwitcherCard(
                    currentRole = session.role,
                    isAuthenticated = session.isAuthenticated,
                    onSelectRole = { role ->
                        if (!isPreview) {
                            AppRepositories.authRepository.switchDemoRole(role)
                        }
                    },
                )
            }

            Card(
                onClick = {
                    if (session.isAuthenticated) {
                        onOpenStoreApplication()
                    } else {
                        showAuthDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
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
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "Dla sklepów - złóż wniosek",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Uzyskaj dostęp do statystyk i alertów swojego kaucjomatu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (session.role == UserRole.STORE) {
                RoleShortcutCard(
                    title = "Panel sklepu - statystyki kaucjomatu",
                    subtitle = "KPI zwrotów, średni czas opróżniania i godziny szczytu",
                    icon = Icons.Outlined.BarChart,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onOpenStoreDashboard,
                )
            }

            if (session.role == UserRole.ADMIN) {
                RoleShortcutCard(
                    title = "Panel Administratora",
                    subtitle = "Moderacja opinii, wnioski sklepów, nowe punkty i baza automatów",
                    icon = Icons.Outlined.AdminPanelSettings,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenAdminRequests,
                )
            }

            RoleShortcutCard(
                title = "Samouczek - jak działa aplikacja?",
                subtitle = "Animowany przewodnik po mapie, zwrotach, opiniach i panelu sklepu",
                icon = Icons.Outlined.PlayCircleOutline,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onOpenTutorial,
            )

            RoleShortcutCard(
                title = "Polityka prywatności i dane (RODO)",
                subtitle = "Lokalizacja, moderacja treści oraz usuwanie konta",
                icon = Icons.Outlined.PrivacyTip,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = { showPrivacyDialog = true },
            )

            RoleShortcutCard(
                title = "Regulamin i licencje (OpenStreetMap)",
                subtitle = "Zasady społeczności, zastrzeżenia oraz licencja ODbL",
                icon = Icons.Outlined.Description,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = { showLegalDialog = true },
            )

            Text(
                text = "Kaucjomat.GO • Wersja ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
            )
        }
    }

    if (showAuthDialog) {
        ConnectedAuthDialog(
            onDismiss = { showAuthDialog = false },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Polityka prywatności (RODO)") },
            text = {
                Text(
                    text = "Kaucjomat.GO używa lokalizacji GPS wyłącznie wtedy, gdy aplikacja jest otwarta, aby wycentrować mapę i wskazać dystans do punktów zwrotu.\n\n" +
                        "Aplikacja nie wyświetla reklam i nie używa identyfikatora reklamowego (AD_ID). Opinie i zdjęcia podlegają moderacji - każdą nieodpowiednią treść możesz zgłosić ikoną flagi.\n\n" +
                        "W każdej chwili możesz trwale usunąć swoje konto w zakładce Profil („Usuń konto trwale”; opublikowane opinie są wówczas anonimizowane). Przysługuje Ci również prawo skargi do Prezesa UODO.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Rozumiem")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPrivacyDialog = false
                        LegalLinks.openUrl(context, LegalLinks.PRIVACY_POLICY_URL)
                    },
                ) {
                    Text("Pełna polityka online")
                }
            },
        )
    }

    if (showLegalDialog) {
        AlertDialog(
            onDismissRequest = { showLegalDialog = false },
            title = { Text("Regulamin i licencje") },
            text = {
                Text(
                    text = "Kaucjomat.GO jest niezależną aplikacją społecznościową - nie jest oficjalnie powiązana z żadną siecią handlową (Biedronka, Lidl, Kaufland, Auchan itp.).\n\n" +
                        "Stan zapełnienia, sprawność automatów oraz statystyki kaucji mają charakter wyłącznie orientacyjny - aplikacja nie wypłaca żadnych pieniędzy.\n\n" +
                        "Dane mapowe, trasy i opcjonalny podgląd okolicy: © OpenStreetMap contributors (licencja ODbL), OpenFreeMap, MapLibre, OSRM oraz Mapillary (CC BY-SA 4.0).",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLegalDialog = false }) {
                    Text("Zamknij")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLegalDialog = false
                        LegalLinks.openUrl(context, LegalLinks.TERMS_OF_SERVICE_URL)
                    },
                ) {
                    Text("Pełny regulamin")
                }
            },
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            title = { Text("Usunąć konto trwale?") },
            text = {
                Text(
                    text = "Twoje konto użytkownika, tokeny powiadomień oraz wnioski sklepowe zostaną trwale usunięte. Tej operacji nie można cofnąć.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    enabled = !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    onClick = {
                        isDeletingAccount = true
                        scope.launch {
                            val res = AppRepositories.authRepository.deleteAccount()
                            isDeletingAccount = false
                            showDeleteAccountDialog = false
                            res.onSuccess {
                                snackbarHostState.showSnackbar("Konto zostało trwale usunięte.")
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar(
                                    err.message ?: "Nie udało się usunąć konta. Spróbuj ponownie.",
                                )
                            }
                        }
                    },
                ) {
                    Text(if (isDeletingAccount) "Usuwanie..." else "Usuń konto")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingAccount,
                    onClick = { showDeleteAccountDialog = false },
                ) {
                    Text("Anuluj")
                }
            },
        )
    }
}

@Composable
private fun DemoRoleSwitcherCard(
    currentRole: UserRole,
    isAuthenticated: Boolean,
    onSelectRole: (UserRole) -> Unit,
) {
    val roleOptions = listOf(
        UserRole.USER to "Użytkownik",
        UserRole.STORE to "Sklep",
        UserRole.ADMIN to "Admin",
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Column {
                    Text(
                        text = "Tryb testowy - przełącznik ról",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = "Jednym kliknięciem testuj widoki użytkownika, sklepu i admina",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                roleOptions.forEachIndexed { index, (role, shortLabel) ->
                    SegmentedButton(
                        selected = isAuthenticated && currentRole == role,
                        onClick = { onSelectRole(role) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = roleOptions.size,
                        ),
                    ) {
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleShortcutCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = contentColor,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f),
                    )
                }
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

@Composable
private fun EcoImpactCard(
    session: UserSession,
    stats: UserReturnStats?,
) {
    val effectiveTotal = maxOf(session.returnedCount, stats?.totalItems ?: 0)
    val effectiveSession = if (effectiveTotal != session.returnedCount) {
        session.copy(returnedCount = effectiveTotal)
    } else {
        session
    }
    val depositFormatted = String.format(Locale("pl", "PL"), "%.2f zł", effectiveSession.estimatedDepositPln)
    val nextTarget = effectiveSession.ecoNextRankTarget
    val remaining = nextTarget?.let { (it - effectiveTotal).coerceAtLeast(0) }
    val monthlyHistory = stats?.monthlyHistory.orEmpty()
    val topMachine = stats?.topMachine

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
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
                        imageVector = Icons.Outlined.Recycling,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Twoje Eko Statystyki",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = effectiveSession.ecoRankTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Oddane łącznie",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$effectiveTotal szt.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (stats != null) {
                            Text(
                                text = "Ten mies.: ${stats.currentMonthItems} szt.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Wartość orientacyjna",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "~$depositFormatted",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "tylko statystyka",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                LinearProgressIndicator(
                    progress = { effectiveSession.ecoRankProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                )
                Text(
                    text = if (remaining != null) {
                        "Jeszcze $remaining szt. do kolejnej rangi (próg $nextTarget szt.)"
                    } else {
                        "Osiągnięto najwyższą rangę ekologiczną!"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }

            // Najczęściej odwiedzany kaucjomat użytkownika
            if (topMachine != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Najczęstszy kaucjomat",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = topMachine.storeName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val visitsText = when (topMachine.visitsCount) {
                                1 -> "1 wizyta"
                                in 2..4 -> "${topMachine.visitsCount} wizyty"
                                else -> "${topMachine.visitsCount} wizyt"
                            }
                            Text(
                                text = "$visitsText • ${topMachine.itemsCount} szt." +
                                    if (topMachine.address.isNotBlank()) " • ${topMachine.address}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Wykres miesięczny (ostatnie 6 miesięcy)
            if (monthlyHistory.isNotEmpty()) {
                val maxMonthCount = (monthlyHistory.maxOfOrNull { it.itemsCount } ?: 0).coerceAtLeast(1)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Oddane opakowania wg miesięcy",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            monthlyHistory.forEachIndexed { index, month ->
                                val isCurrentMonth = index == monthlyHistory.lastIndex
                                val fraction = (month.itemsCount.toFloat() / maxMonthCount.toFloat()).coerceIn(0.08f, 1f)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    if (month.itemsCount > 0) {
                                        Text(
                                            text = month.itemsCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isCurrentMonth) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isCurrentMonth) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.62f)
                                            .height((36.dp * fraction).coerceAtLeast(5.dp))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                when {
                                                    month.itemsCount == 0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                                                    isCurrentMonth -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                },
                                            ),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = month.monthShortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isCurrentMonth) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Wyraźna nota informacyjna / prawna (brak portfela i wypłat w aplikacji)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(15.dp),
                    )
                    Text(
                        text = "Wyniki mają charakter wyłącznie statystyczny i orientacyjny (0,50 zł/szt.). " +
                            "Kaucjomat.GO nie prowadzi portfela i nie wypłaca żadnych pieniędzy - " +
                            "zwrot kaucji odbierasz wyłącznie w sklepie lub kaucjomacie.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    KaucjomatGoTheme {
        ProfileScreen(
            isDarkTheme = false,
            onToggleDarkTheme = {},
        )
    }
}
