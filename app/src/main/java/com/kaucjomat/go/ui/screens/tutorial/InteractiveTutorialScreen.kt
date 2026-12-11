package com.kaucjomat.go.ui.screens.tutorial

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class TutorialSlideData(
    val badge: String,
    val title: String,
    val description: String,
    val highlights: List<String>,
    val accentTint: Color,
)

private val TUTORIAL_SLIDES = listOf(
    TutorialSlideData(
        badge = "KROK 1 - MAPA",
        title = "Znajdź najbliższy kaucjomat",
        description = "Ponad 18 600 punktów w Polsce. Kolory od razu pokazują, gdzie automat działa, gdzie jest prawie pełny, a gdzie ma awarię.",
        highlights = listOf("Kolorowe klastry", "Filtry i szukajka", "Nawigacja"),
        accentTint = Color(0xFF1B6D3D),
    ),
    TutorialSlideData(
        badge = "KROK 2 - ZWROTY",
        title = "Zapisuj zwroty i sprawdzaj stan",
        description = "Po oddaniu butelek kliknij „Oddałem opakowania”. Pomagasz szacować zapełnienie i zbierasz statystyki (tylko orientacyjnie - kaucję wypłaca sklep).",
        highlights = listOf("Szacowanie na żywo", "Eko Statystyki", "Rangi"),
        accentTint = Color(0xFF0D9488),
    ),
    TutorialSlideData(
        badge = "KROK 3 - ALERTY",
        title = "Zgłaszaj pełny kosz i awarie",
        description = "Automat jest pełny lub nie działa? Zgłoś to jednym kliknięciem - zaoszczędzisz innym drogi na darmo.",
        highlights = listOf("Zgłoszenie 100%", "Alert awarii", "Mapa na żywo"),
        accentTint = Color(0xFFD97706),
    ),
    TutorialSlideData(
        badge = "KROK 4 - OPINIE I ZDJĘCIA",
        title = "Dodawaj zdjęcia, oceny i Ulubione",
        description = "Pomagaj innym, dodając zdjęcia automatów i krótkie opinie, a swoje stałe punkty przypnij serduszkiem do Ulubionych.",
        highlights = listOf("Zdjęcia automatów", "Oceny i tagi", "Ulubione"),
        accentTint = Color(0xFFE11D48),
    ),
    TutorialSlideData(
        badge = "KROK 5 - NOWE PUNKTY",
        title = "Brakuje automatu? Zgłoś go!",
        description = "Pod Twoim sklepem stanął nowy kaucjomat? Kliknij „+” na mapie, wskaż lokalizację i dodaj go razem ze społecznością.",
        highlights = listOf("Przycisk + na mapie", "GPS i zdjęcie", "Szybka weryfikacja"),
        accentTint = Color(0xFF16A34A),
    ),
    TutorialSlideData(
        badge = "KROK 6 - DLA SKLEPÓW",
        title = "Prowadzisz sklep? Masz swój panel",
        description = "W Profilu odblokujesz statystyki kaucjomatu, powiadomienia PUSH przy 100% zapełnienia oraz szybki reset kosza do 0%.",
        highlights = listOf("Godziny szczytu", "Alerty PUSH", "Reset do 0%"),
        accentTint = Color(0xFF2563EB),
    ),
    TutorialSlideData(
        badge = "KROK 7 - WSPÓLNE DOBRO",
        title = "Uczciwa społeczność, realna zmiana",
        description = "Zapełnienie szacujemy dzięki uczciwym wpisom użytkowników. Dołącz do naszej ekologicznej społeczności i pomóż usprawnić system kaucyjny w Polsce!",
        highlights = listOf("Rzetelne wpisy", "Wspólne dobro", "Eko społeczność"),
        accentTint = Color(0xFF15803D),
    ),
)

/**
 * Pełnoekranowy, podrasowany animowany samouczek prezentujący wszystkie funkcje Kaucjomat.GO
 * oraz ideę uczciwej ekologicznej społeczności.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveTutorialScreen(
    isFirstLaunch: Boolean,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { TUTORIAL_SLIDES.size })
    val scope = rememberCoroutineScope()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val animationHeight = if (screenHeightDp < 700) 176.dp else 232.dp
    val currentPage = pagerState.currentPage
    val isLastPage = currentPage == TUTORIAL_SLIDES.lastIndex

    val activeAccent by animateColorAsState(
        targetValue = TUTORIAL_SLIDES[currentPage].accentTint,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "slide_accent",
    )

    val bgInfinite = rememberInfiniteTransition(label = "bg_orbs")
    val orbDrift by bgInfinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "orb_drift",
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Delikatne pływające świetliste orby w tle dopasowane kolorem do slajdu
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeAccent.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(
                            x = w * (0.22f + 0.08f * cos(orbDrift)),
                            y = h * (0.18f + 0.05f * sin(orbDrift)),
                        ),
                        radius = w * 0.65f,
                    ),
                    radius = w * 0.65f,
                    center = Offset(
                        x = w * (0.22f + 0.08f * cos(orbDrift)),
                        y = h * (0.18f + 0.05f * sin(orbDrift)),
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeAccent.copy(alpha = 0.11f), Color.Transparent),
                        center = Offset(
                            x = w * (0.82f + 0.06f * sin(orbDrift)),
                            y = h * (0.45f + 0.06f * cos(orbDrift)),
                        ),
                        radius = w * 0.55f,
                    ),
                    radius = w * 0.55f,
                    center = Offset(
                        x = w * (0.82f + 0.06f * sin(orbDrift)),
                        y = h * (0.45f + 0.06f * cos(orbDrift)),
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Górny pasek: numer kroku + Pomiń / Zamknij
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "${currentPage + 1} / ${TUTORIAL_SLIDES.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }

                    TextButton(onClick = onFinish) {
                        Text(
                            text = if (isFirstLaunch) "Pomiń" else "Zamknij",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Główna karuzela slajdów z płynnym efektem paralaksy i skali
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { page ->
                    val slide = TUTORIAL_SLIDES[page]
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                    val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                    val cardScale = 1f - absOffset * 0.08f
                    val contentAlpha = 1f - absOffset * 0.45f

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .graphicsLayer {
                                alpha = contentAlpha
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(animationHeight)
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                    translationX = pageOffset * 44f
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (page) {
                                0 -> MapRadarAnimation()
                                1 -> ReturnPackagesAnimation()
                                2 -> FaultAlertAnimation()
                                3 -> ReviewsFavoritesAnimation()
                                4 -> ProposeMachineAnimation()
                                5 -> StoreDashboardAnimation()
                                else -> CommunityTrustAnimation()
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = slide.accentTint.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, slide.accentTint.copy(alpha = 0.28f)),
                        ) {
                            Text(
                                text = slide.badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = slide.accentTint,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = slide.description,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            slide.highlights.forEach { chip ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Dolne wskaźniki stron + przyciski nawigacji
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(TUTORIAL_SLIDES.size) { index ->
                            val selected = index == currentPage
                            val width by animateDpAsState(
                                targetValue = if (selected) 24.dp else 7.dp,
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                label = "dot_width_$index",
                            )
                            val color by animateColorAsState(
                                targetValue = if (selected) {
                                    activeAccent
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = tween(220),
                                label = "dot_color_$index",
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(width)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(color),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (currentPage > 0) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(currentPage - 1)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Wstecz",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Wstecz",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastPage) {
                                    onFinish()
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(currentPage + 1)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            AnimatedContent(
                                targetState = isLastPage,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                label = "next_finish_label",
                            ) { last ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (last) {
                                            if (isFirstLaunch) "Dołączam - zaczynamy!" else "Gotowe"
                                        } else {
                                            "Dalej"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (last) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.AutoMirrored.Outlined.ArrowForward
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// SLAJD 1: Mapa wektorowa z parkiem, rzeką, podwójnym radarem GPS, trasą i klastrem
// ============================================================================
@Composable
private fun MapRadarAnimation() {
    val infinite = rememberInfiniteTransition(label = "map_radar")
    val radarPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_phase",
    )
    val floatWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "pin_float",
    )

    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val parkColor = primary.copy(alpha = 0.11f)
    val riverColor = Color(0xFF38BDF8).copy(alpha = 0.24f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Obszar zielonego parku
                drawRoundRect(
                    color = parkColor,
                    topLeft = Offset(w * 0.05f, h * 0.10f),
                    size = Size(w * 0.34f, h * 0.36f),
                    cornerRadius = CornerRadius(24f, 24f),
                )
                drawRoundRect(
                    color = parkColor,
                    topLeft = Offset(w * 0.62f, h * 0.56f),
                    size = Size(w * 0.32f, h * 0.34f),
                    cornerRadius = CornerRadius(24f, 24f),
                )

                // Wstęga rzeki
                val riverPath = Path().apply {
                    moveTo(w * 0.72f, 0f)
                    cubicTo(w * 0.64f, h * 0.35f, w * 0.85f, h * 0.65f, w * 0.58f, h)
                }
                drawPath(
                    path = riverPath,
                    color = riverColor,
                    style = Stroke(width = 24f, cap = StrokeCap.Round),
                )

                // Siatka ulic
                for (i in 1..4) {
                    val y = h * (i / 5f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 3f)
                }
                for (i in 1..5) {
                    val x = w * (i / 6f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 3f)
                }

                // Zakrzywiona animowana trasa od GPS do zielonego punktu
                val userCenter = Offset(w * 0.49f, h * 0.57f)
                val targetPin = Offset(w * 0.24f, h * 0.27f)
                val routePath = Path().apply {
                    moveTo(userCenter.x, userCenter.y)
                    quadraticTo(w * 0.30f, h * 0.55f, targetPin.x, targetPin.y)
                }
                drawPath(
                    path = routePath,
                    color = primary,
                    style = Stroke(
                        width = 7f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 11f), -radarPhase * 54f),
                    ),
                )

                // Podwójna fala radaru GPS
                val maxR = h * 0.44f
                val secondPhase = (radarPhase + 0.5f) % 1f
                drawCircle(
                    color = Color(0xFF2563EB).copy(alpha = (1f - radarPhase) * 0.26f),
                    radius = 12f + radarPhase * maxR,
                    center = userCenter,
                )
                drawCircle(
                    color = Color(0xFF2563EB).copy(alpha = (1f - secondPhase) * 0.22f),
                    radius = 12f + secondPhase * maxR,
                    center = userCenter,
                )
                drawCircle(color = Color.White, radius = 15f, center = userCenter)
                drawCircle(color = Color(0xFF2563EB), radius = 9.5f, center = userCenter)
            }

            MiniPinChip(
                label = "Działa • 24% • 180 m",
                color = primary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 20.dp)
                    .offset(y = (sin(floatWave) * 4.5f).dp),
            )

            MiniPinChip(
                label = "Prawie pełny",
                color = WarningAmber,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 22.dp)
                    .offset(y = (sin(floatWave + 1.9f) * 4f).dp),
            )

            MiniPinChip(
                label = "Pełny 100%",
                color = errorColor,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 20.dp)
                    .offset(y = (sin(floatWave + 3.4f) * 3.5f).dp),
            )

            val clusterScale = 1f + sin(floatWave) * 0.08f
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 20.dp, end = 22.dp)
                    .scale(clusterScale),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.22f)),
                )
                Surface(
                    shape = CircleShape,
                    color = primary,
                    border = BorderStroke(2.5.dp, Color.White),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "14",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPinChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color,
        shadowElevation = 5.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

// ============================================================================
// SLAJD 2: Rysowany kaucjomat z otworem wrzutowym, wpadającymi sztukami i falą kosza
// ============================================================================
@Composable
private fun ReturnPackagesAnimation() {
    val infinite = rememberInfiniteTransition(label = "return_anim")
    val progress by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "fill_progress",
    )
    val dropPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "bottle_drop",
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "liquid_wave",
    )

    val pct = (progress * 100).toInt()
    val primary = MaterialTheme.colorScheme.primary
    val fillColor by animateColorAsState(
        targetValue = if (pct >= 80) WarningAmber else primary,
        animationSpec = tween(320),
        label = "fill_color",
    )
    val bodyColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val outline = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, outline),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Rysowany kaucjomat z falą zapełnienia kosza
            Box(
                modifier = Modifier
                    .width(106.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val left = w * 0.08f
                    val right = w * 0.92f
                    val top = h * 0.08f
                    val bottom = h * 0.96f
                    val boxW = right - left
                    val boxH = bottom - top

                    // Obudowa automatu
                    drawRoundRect(
                        color = bodyColor,
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(24f, 24f),
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(24f, 24f),
                        style = Stroke(width = 3f),
                    )

                    // Otwór wrzutowy LED u góry
                    val slotCenter = Offset(w / 2f, top + boxH * 0.22f)
                    drawCircle(color = fillColor.copy(alpha = 0.25f), radius = 24f, center = slotCenter)
                    drawCircle(color = Color(0xFF0F172A), radius = 16f, center = slotCenter)
                    drawCircle(
                        color = fillColor,
                        radius = 18f,
                        center = slotCenter,
                        style = Stroke(width = 3.5f),
                    )

                    // Okienko kosza z falującą powierzchnią zapełnienia
                    val binLeft = left + boxW * 0.14f
                    val binTop = top + boxH * 0.42f
                    val binW = boxW * 0.72f
                    val binH = boxH * 0.48f
                    val binPath = Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = binLeft,
                                top = binTop,
                                right = binLeft + binW,
                                bottom = binTop + binH,
                                cornerRadius = CornerRadius(14f, 14f),
                            ),
                        )
                    }
                    clipPath(binPath) {
                        val waterY = binTop + binH * (1f - progress)
                        val wavePath = Path().apply {
                            moveTo(binLeft, binTop + binH)
                            lineTo(binLeft, waterY)
                            val steps = 16
                            for (i in 0..steps) {
                                val t = i / steps.toFloat()
                                val x = binLeft + binW * t
                                val y = waterY + sin(t * 2f * PI.toFloat() + wavePhase) * 5.5f
                                lineTo(x, y)
                            }
                            lineTo(binLeft + binW, binTop + binH)
                            close()
                        }
                        drawPath(wavePath, color = fillColor.copy(alpha = 0.85f))
                    }
                    drawPath(binPath, color = outline, style = Stroke(width = 2.5f))
                }

                // Wpadająca kapsułka "+15" prosto w otwór
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primary,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-4f + dropPhase * 42f).dp)
                        .scale(1f - dropPhase * 0.35f)
                        .alpha((1f - dropPhase * 0.9f).coerceIn(0f, 1f)),
                ) {
                    Text(
                        text = "+15",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Prawa kolumna: żywe metryki zwrotu
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Zapełnienie kosza",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = fillColor,
                        )
                        Text(
                            text = if (pct >= 80) "Prawie pełny - ostrożnie!" else "Dużo wolnego miejsca",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = fillColor,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = primary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Recycling,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Twoje Eko Statystyki ↑",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primary,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// SLAJD 3: Potrójny radar alertu + kołysząca się ikona + powiadomienie okolicy
// ============================================================================
@Composable
private fun FaultAlertAnimation() {
    val infinite = rememberInfiniteTransition(label = "fault_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "alert_pulse",
    )
    val shake by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alert_shake",
    )
    val errorColor = MaterialTheme.colorScheme.error

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, errorColor.copy(alpha = 0.25f)),
        shadowElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height * 0.44f)
                listOf(0f, 0.33f, 0.66f).forEachIndexed { idx, offset ->
                    val p = (pulse + offset) % 1f
                    val color = if (idx % 2 == 0) errorColor else WarningAmber
                    drawCircle(
                        color = color.copy(alpha = (1f - p) * 0.28f),
                        radius = 40f + p * 145f,
                        center = c,
                        style = Stroke(width = 6f),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .size(66.dp)
                        .graphicsLayer { rotationZ = shake },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = errorColor,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = WarningAmber,
                        shadowElevation = 3.dp,
                    ) {
                        Text(
                            text = "Pełny 100%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = errorColor,
                        shadowElevation = 3.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Build,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Awaria",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "Ostrzegłeś innych przed drogą na darmo!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

// ============================================================================
// SLAJD 4: Zapalające się gwiazdki z błyskiem + serce Ulubionych z falą
// ============================================================================
@Composable
private fun ReviewsFavoritesAnimation() {
    val infinite = rememberInfiniteTransition(label = "reviews_anim")
    val starCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.5f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "star_cycle",
    )
    val heartPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "heart_pulse",
    )
    val heartScale = 1f + sin(heartPulse * PI.toFloat()) * 0.18f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Zdjęcie lokalizacji",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color(0xFFE11D48).copy(alpha = (1f - heartPulse) * 0.35f),
                            radius = 18f + heartPulse * 34f,
                            center = center,
                            style = Stroke(width = 4f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFFE4E6),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(44.dp)
                            .scale(heartScale),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(23.dp),
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 1..5) {
                    val lit = starCycle >= i - 0.25f
                    val bounce = if (abs(starCycle - i) < 0.45f) 1.3f else 1f
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (lit) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .size(36.dp)
                            .scale(bounce),
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "MK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Text(
                        text = "„Czysto, bez kolejki i błyskawicznie przyjmuje puszki!”",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ============================================================================
// SLAJD 5: Spadająca pinezka "+" z cieniem 3D, odbiciem i podwójną falą
// ============================================================================
@Composable
private fun ProposeMachineAnimation() {
    val infinite = rememberInfiniteTransition(label = "propose_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "pin_drop",
    )
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)

    // 0..0.40: spadek, 0.40..0.55: sprężyste odbicie, 0.55..1.0: spoczynek + fale
    val heightFactor = when {
        phase < 0.40f -> {
            val t = phase / 0.40f
            1f - t * t
        }
        phase < 0.56f -> {
            val t = (phase - 0.40f) / 0.16f
            sin(t * PI.toFloat()) * 0.24f
        }
        else -> 0f
    }
    val pinOffsetY = -52f * heightFactor
    val shadowScale = (1f - heightFactor * 0.55f).coerceIn(0.35f, 1f)
    val rippleProgress = ((phase - 0.40f) / 0.60f).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                for (i in 1..3) {
                    drawLine(gridColor, Offset(0f, h * i / 4f), Offset(w, h * i / 4f), strokeWidth = 3f)
                }
                for (i in 1..4) {
                    drawLine(gridColor, Offset(w * i / 5f, 0f), Offset(w * i / 5f, h), strokeWidth = 3f)
                }

                val landCenter = Offset(w / 2f, h * 0.52f)
                // Cień 3D reagujący na wysokość pinezki
                drawOval(
                    color = Color.Black.copy(alpha = 0.16f * shadowScale),
                    topLeft = Offset(landCenter.x - 28f * shadowScale, landCenter.y - 8f * shadowScale),
                    size = Size(56f * shadowScale, 16f * shadowScale),
                )

                if (rippleProgress > 0f) {
                    drawCircle(
                        color = primary.copy(alpha = (1f - rippleProgress) * 0.36f),
                        radius = 18f + rippleProgress * 105f,
                        center = landCenter,
                        style = Stroke(width = 6f),
                    )
                    val second = (rippleProgress - 0.22f).coerceIn(0f, 1f)
                    if (second > 0f) {
                        drawCircle(
                            color = primary.copy(alpha = (1f - second) * 0.25f),
                            radius = 14f + second * 90f,
                            center = landCenter,
                            style = Stroke(width = 4f),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = primary,
                    shadowElevation = 8.dp,
                    border = BorderStroke(2.5.dp, Color.White),
                    modifier = Modifier
                        .size(66.dp)
                        .offset(y = pinOffsetY.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.AddLocationAlt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "Zgłoś punkt -> Weryfikacja -> Na mapie ✓",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

// ============================================================================
// SLAJD 6: Panel Sklepu - dzwoniący dzwoneczek PUSH + falujący wykres + Reset 0%
// ============================================================================
@Composable
private fun StoreDashboardAnimation() {
    val infinite = rememberInfiniteTransition(label = "store_anim")
    val wave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "bar_wave",
    )
    val bellSwing by infinite.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bell_swing",
    )

    val baseHeights = listOf(0.42f, 0.64f, 0.84f, 1.0f, 0.68f)
    val labels = listOf("08", "11", "14", "17", "20")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer { rotationZ = bellSwing },
                    )
                    Text(
                        text = "PUSH: Kaucjomat pełny (100%) - opróżnij kosz",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                baseHeights.forEachIndexed { idx, base ->
                    val breathing = 0.78f + 0.22f * sin(wave + idx * 0.75f)
                    val animatedHeight = (base * breathing).coerceIn(0.2f, 1f)
                    val isPeak = idx == 3
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .fillMaxHeight(animatedHeight * 0.78f)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    if (isPeak) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    },
                                ),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${labels[idx]}:00",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Panel Sklepu",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 3.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CleaningServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Oznacz jako 0%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// SLAJD 7 (FINAŁ): Uczciwa ekologiczna społeczność - sieć połączonych ludzi
// ============================================================================
@Composable
private fun CommunityTrustAnimation() {
    val infinite = rememberInfiniteTransition(label = "community_anim")
    val dataFlow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "data_flow",
    )
    val coreBreath by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "core_breath",
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = Color(0xFF0D9488)
    val lineColor = primary.copy(alpha = 0.28f)
    val nodeBg = MaterialTheme.colorScheme.surfaceContainerLowest

    // 5 węzłów społeczności rozmieszczonych wokół centrum (w procentach szerokości/wysokości)
    val nodeAnchors = listOf(
        0.18f to 0.26f,
        0.82f to 0.26f,
        0.14f to 0.66f,
        0.86f to 0.66f,
        0.50f to 0.14f,
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, primary.copy(alpha = 0.30f)),
        shadowElevation = 2.dp,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boxW = maxWidth
            val boxH = maxHeight
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val hub = Offset(w * 0.50f, h * 0.50f)

                // Subtelna aura wokół środka
                drawCircle(
                    color = primary.copy(alpha = 0.12f),
                    radius = 74f * coreBreath,
                    center = hub,
                )

                nodeAnchors.forEachIndexed { idx, (nx, ny) ->
                    val node = Offset(w * nx, h * ny)
                    drawLine(
                        color = lineColor,
                        start = node,
                        end = hub,
                        strokeWidth = 4f,
                        cap = StrokeCap.Round,
                    )

                    // Świetlisty impuls płynący od uczciwego użytkownika do wspólnej mapy
                    val p = (dataFlow + idx * 0.2f) % 1f
                    val dotX = node.x + (hub.x - node.x) * p
                    val dotY = node.y + (hub.y - node.y) * p
                    drawCircle(
                        color = if (idx % 2 == 0) primary else secondary,
                        radius = 6.5f,
                        center = Offset(dotX, dotY),
                    )

                    // Węzeł użytkownika
                    drawCircle(color = nodeBg, radius = 21f, center = node)
                    drawCircle(
                        color = primary.copy(alpha = 0.55f),
                        radius = 21f,
                        center = node,
                        style = Stroke(width = 3f),
                    )
                }
            }

            // Ikonki użytkowników idealnie wycentrowane w węzłach na każdym ekranie
            nodeAnchors.forEachIndexed { idx, (nx, ny) ->
                Icon(
                    imageVector = if (idx == 4) Icons.Outlined.Verified else Icons.Outlined.Person,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier
                        .offset(x = boxW * nx - 9.dp, y = boxH * ny - 9.dp)
                        .size(18.dp),
                )
            }

            // Centralny emblemat wspólnego dobra
            Surface(
                shape = CircleShape,
                color = primary,
                border = BorderStroke(3.dp, Color.White),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(68.dp)
                    .scale(coreBreath),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            // Dolna pigułka wspólnego celu
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            ) {
                Text(
                    text = "Razem usprawniamy system kaucyjny w Polsce",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InteractiveTutorialPreview() {
    KaucjomatGoTheme {
        InteractiveTutorialScreen(
            isFirstLaunch = true,
            onFinish = {},
        )
    }
}
