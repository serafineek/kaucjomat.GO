package com.kaucjomat.go.ui.screens.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaucjomat.go.BuildConfig
import com.kaucjomat.go.R
import com.kaucjomat.go.data.remote.GoogleSignInHelper
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.ui.components.EmailAuthFormSection
import com.kaucjomat.go.ui.components.GoogleBadgeIcon
import com.kaucjomat.go.ui.components.signInWithGoogleCredential
import com.kaucjomat.go.ui.components.validateRegistrationPasswords
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LogoCream = Color(0xFFEBEDD8)
private val LogoDarkForest = Color(0xFF132E1B)
private val LogoArrowGreen = Color(0xFF295936)
private val LogoArrowTailLight = Color(0xFF1E482A)
private val LogoArrowHeadLight = Color(0xFF347847)
private val LogoArrowTailDark = Color(0xFF56A96E)
private val LogoArrowHeadDark = Color(0xFF9BE8B1)
private val SlotMintPulse = Color(0xFF8BE0AE)
private val SlotBrightMint = Color(0xFFBFF7D4)
private val ScreenGlowGreen = Color(0xFF6FE39F)

private val SmoothOutEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val LaunchArcEasing = CubicBezierEasing(0.22f, 0.10f, 0.24f, 1f)
private val WhipThrowEasing = CubicBezierEasing(0.32f, 0f, 0.20f, 1f)

// Znormalizowane współrzędne na płótnie 768x768 warstw maskotki
private const val MASCOT_LAYER_FRACTION = 0.78f
private const val SHOULDER_X = 520f / 768f
private const val SHOULDER_Y = 391f / 768f
private const val BOTTLE_REST_X = 598.5f / 768f
private const val BOTTLE_REST_Y = 335f / 768f
private const val SLOT_HOLE_X = 366f / 768f
private const val SLOT_HOLE_Y = 345f / 768f
private const val SLOT_RIM_RADIUS = 58f / 768f
private const val SLOT_INNER_RADIUS = 42.5f / 768f
private const val SCREEN_LEFT = 442f / 768f
private const val SCREEN_TOP = 281f / 768f
private const val SCREEN_WIDTH = 54f / 768f
private const val SCREEN_HEIGHT = 51f / 768f
private const val SCREEN_CORNER_RADIUS = 11f / 768f
private const val SHADOW_CENTER_X = 366f / 768f
private const val SHADOW_CENTER_Y = 630f / 768f
private const val BOTTLE_RELEASE_ANGLE_DEG = -22f
private const val ARM_IDLE_REST_DEG = 12f

private data class SparkleSpec(
    val angleDeg: Float,
    val distanceFactor: Float,
    val sizeDp: Float,
    val phaseOffset: Float,
)

private val AcceptanceSparkles = listOf(
    SparkleSpec(angleDeg = -148f, distanceFactor = 1.62f, sizeDp = 5.4f, phaseOffset = 0.00f),
    SparkleSpec(angleDeg = -96f, distanceFactor = 1.92f, sizeDp = 4.2f, phaseOffset = 0.06f),
    SparkleSpec(angleDeg = -46f, distanceFactor = 1.54f, sizeDp = 5.0f, phaseOffset = 0.03f),
    SparkleSpec(angleDeg = 22f, distanceFactor = 1.72f, sizeDp = 3.8f, phaseOffset = 0.09f),
    SparkleSpec(angleDeg = 132f, distanceFactor = 1.66f, sizeDp = 4.6f, phaseOffset = 0.04f),
    SparkleSpec(angleDeg = 176f, distanceFactor = 1.85f, sizeDp = 3.6f, phaseOffset = 0.08f),
)

private enum class WelcomeStage {
    LOGO_ONLY,
    WORDMARK,
    CHOICE,
    EMAIL_FORM,
}

/**
 * Ekran powitalny z dopracowaną choreografią wejścia:
 * 1) płynne przejęcie po systemowym splash screenie i osadzenie maskotki z cieniem kontaktowym,
 * 2) maskowane wysunięcie napisu `Kaucjomat.GO` i hasła przewodniego,
 * 3) zamach z fizyką squash & stretch oraz wrzut butelki po łuku ze smugą aerodynamiczną do otworu,
 * 4) wielowarstwowe potwierdzenie przyjęcia (błysk otworu, podwójna fala, iskierki, ekran LED z ptaszkiem ✓,
 *    błysk światła na napisie i impuls energetyczny strzałek ekologii),
 * 5) spokojny, żywy tryb idle + płynne kaskadowe odsłonięcie opcji logowania lub wejście na mapę.
 */
@Composable
fun StartupWelcomeScreen(
    isAlreadyAuthenticated: Boolean,
    isDarkTheme: Boolean,
    onContinueToApp: () -> Unit,
    modifier: Modifier = Modifier,
    skipIntroDelay: Boolean = false,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val instantMode = skipIntroDelay || isPreview

    var currentStage by rememberSaveable {
        mutableStateOf(if (instantMode) WelcomeStage.CHOICE else WelcomeStage.LOGO_ONLY)
    }
    val latestIsAlreadyAuthenticated by rememberUpdatedState(isAlreadyAuthenticated)
    var isRegisterMode by rememberSaveable { mutableStateOf(true) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    // Hasło trzymane wyłącznie w pamięci RAM (nigdy w savedInstanceState Bundle!)
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var acceptedLegal by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authInfo by remember { mutableStateOf<String?>(null) }

    // Stany fizyki maskotki
    val mascotAlpha = remember { Animatable(if (instantMode) 1f else 0f) }
    val mascotOffsetYDp = remember { Animatable(if (instantMode) 0f else 14f) }
    val mascotScaleX = remember { Animatable(if (instantMode) 1f else 0.82f) }
    val mascotScaleY = remember { Animatable(if (instantMode) 1f else 0.82f) }
    val mascotTiltDeg = remember { Animatable(0f) }

    // Stany ręki i lotu butelki
    val armAngleDeg = remember { Animatable(if (instantMode) ARM_IDLE_REST_DEG else 0f) }
    val bottleInHand = remember { mutableStateOf(!instantMode) }
    val bottleHandPopScale = remember { Animatable(1f) }
    val bottleFlightProgress = remember { Animatable(0f) }
    val bottleVisible = remember { mutableStateOf(!instantMode) }
    var isTossing by remember { mutableStateOf(false) }

    // Stany strzałek ekologii, aury i radaru
    val arrowsAlpha = remember { Animatable(if (instantMode) 1f else 0f) }
    val arrowsScale = remember { Animatable(if (instantMode) 1f else 0.78f) }
    val arrowsSurge = remember { Animatable(0f) }
    val arrowsIntroRotation = remember { Animatable(if (instantMode) 0f else -26f) }
    var arrowsAngle by remember { mutableFloatStateOf(0f) }
    var arrowsSpinning by remember { mutableStateOf(instantMode) }
    var arrowBoostVelocity by remember { mutableFloatStateOf(0f) }

    val ambientAuraBloom = remember { Animatable(if (instantMode) 0.45f else 0f) }
    val radarRippleProgress = remember { Animatable(0f) }
    val radarRippleActive = remember { mutableStateOf(false) }

    // Wielowarstwowe potwierdzenie w otworze i na ekranie LED maskotki
    val slotPulseProgress = remember { Animatable(0f) }
    val slotPulseActive = remember { mutableStateOf(false) }
    val screenGlowAlpha = remember { Animatable(0f) }
    val checkmarkProgress = remember { Animatable(0f) }

    // Efekty napisu Kaucjomat.GO
    val wordmarkSheenProgress = remember { Animatable(-1f) }

    // Delikatny, żywy ruch spoczynkowy (float + oddychanie aury + lekkie kołysanie ręką)
    var idleActive by remember { mutableStateOf(instantMode) }
    var idleFloatDp by remember { mutableFloatStateOf(0f) }
    var idleBreath by remember { mutableFloatStateOf(0f) }
    var idleArmSwayDeg by remember { mutableFloatStateOf(0f) }

    suspend fun playBottleTossSequence(
        withWordmarkSheen: Boolean,
        withRadarPulse: Boolean,
        withHaptic: Boolean,
        popFreshBottle: Boolean = false,
    ) = coroutineScope {
        if (isTossing) return@coroutineScope
        isTossing = true
        try {
            if (popFreshBottle) {
                armAngleDeg.animateTo(0f, tween(130, easing = SmoothOutEasing))
                bottleHandPopScale.snapTo(0.25f)
                bottleVisible.value = true
                bottleInHand.value = true
                bottleFlightProgress.snapTo(0f)
                bottleHandPopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                )
            } else {
                bottleHandPopScale.snapTo(1f)
                bottleVisible.value = true
                bottleInHand.value = true
                bottleFlightProgress.snapTo(0f)
            }

            // 1. Antycypacja: wyraźne, naturalne ugięcie (squash) i zamach prawą ręką w dół-tył
            val anticipationJob = launch {
                launch {
                    mascotOffsetYDp.animateTo(4.0f, tween(185, easing = FastOutSlowInEasing))
                }
                launch {
                    mascotScaleX.animateTo(1.048f, tween(185, easing = FastOutSlowInEasing))
                }
                launch {
                    mascotScaleY.animateTo(0.952f, tween(185, easing = FastOutSlowInEasing))
                }
                launch {
                    mascotTiltDeg.animateTo(4.6f, tween(185, easing = FastOutSlowInEasing))
                }
            }
            armAngleDeg.animateTo(24f, tween(185, easing = FastOutSlowInEasing))
            anticipationJob.join()

            // 2. Dynamiczne wybicie (stretch) i szybki, płynny wyrzut ręką w górę
            launch {
                mascotOffsetYDp.animateTo(-6.2f, tween(140, easing = SmoothOutEasing))
                mascotOffsetYDp.animateTo(
                    0f,
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                )
            }
            launch {
                mascotScaleX.animateTo(0.958f, tween(140, easing = SmoothOutEasing))
                mascotScaleX.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                mascotScaleY.animateTo(1.046f, tween(140, easing = SmoothOutEasing))
                mascotScaleY.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                mascotTiltDeg.animateTo(-4.8f, tween(140, easing = SmoothOutEasing))
                mascotTiltDeg.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow))
            }

            armAngleDeg.animateTo(
                targetValue = BOTTLE_RELEASE_ANGLE_DEG,
                animationSpec = tween(durationMillis = 125, easing = WhipThrowEasing),
            )

            // Wypuszczenie butelki w szczycie zamachu + naturalny follow-through ręki do luźnej pozycji
            bottleInHand.value = false
            launch {
                armAngleDeg.animateTo(-29f, tween(80, easing = SmoothOutEasing))
                armAngleDeg.animateTo(
                    targetValue = ARM_IDLE_REST_DEG,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
                )
            }

            // 3. Wysoki, elegancki lot z obrotem 360° (bottle-flip), błyskiem na szczycie i wpadnięciem do środka otworu
            bottleFlightProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 640, easing = LaunchArcEasing),
            )
            bottleVisible.value = false

            // 4. Moment przyjęcia: haptyka, fale, iskierki, ekran LED z ✓ i impuls strzałek
            if (withHaptic) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            slotPulseActive.value = true
            launch {
                slotPulseProgress.snapTo(0f)
                slotPulseProgress.animateTo(1f, tween(560, easing = SmoothOutEasing))
                slotPulseActive.value = false
            }

            // Rozświetlenie wbudowanego ekranu maskotki i narysowanie ptaszka ✓
            launch {
                screenGlowAlpha.snapTo(0f)
                checkmarkProgress.snapTo(0f)
                screenGlowAlpha.animateTo(1f, tween(130, easing = SmoothOutEasing))
                checkmarkProgress.animateTo(1f, tween(250, easing = SmoothOutEasing))
                delay(480)
                screenGlowAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
                checkmarkProgress.snapTo(0f)
            }

            // Zadowolone ugięcie (squash & subtle nod) po połknięciu butelki
            launch {
                mascotOffsetYDp.animateTo(2.8f, tween(95, easing = FastOutSlowInEasing))
                mascotOffsetYDp.animateTo(0f, spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMedium))
            }
            launch {
                mascotScaleX.animateTo(1.046f, tween(95, easing = FastOutSlowInEasing))
                mascotScaleX.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMedium))
            }
            launch {
                mascotScaleY.animateTo(0.954f, tween(95, easing = FastOutSlowInEasing))
                mascotScaleY.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMedium))
            }
            launch {
                mascotTiltDeg.animateTo(-1.8f, tween(95, easing = FastOutSlowInEasing))
                mascotTiltDeg.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
            }

            // Rozbłysk aury w tle + impuls strzałek ekologii
            launch {
                ambientAuraBloom.animateTo(1f, tween(220, easing = SmoothOutEasing))
                ambientAuraBloom.animateTo(0.45f, tween(680, easing = SmoothOutEasing))
            }
            launch {
                arrowsSurge.snapTo(0f)
                arrowsSurge.animateTo(1f, tween(170, easing = SmoothOutEasing))
                arrowsSurge.animateTo(0f, tween(520, easing = SmoothOutEasing))
            }
            launch {
                arrowsScale.animateTo(1.058f, tween(170, easing = SmoothOutEasing))
                arrowsScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow))
            }

            if (withRadarPulse) {
                radarRippleActive.value = true
                launch {
                    radarRippleProgress.snapTo(0f)
                    radarRippleProgress.animateTo(1f, tween(760, easing = SmoothOutEasing))
                    radarRippleActive.value = false
                }
            }

            if (withWordmarkSheen) {
                launch {
                    delay(30)
                    wordmarkSheenProgress.snapTo(0f)
                    wordmarkSheenProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 780,
                            easing = CubicBezierEasing(0.28f, 0f, 0.22f, 1f),
                        ),
                    )
                    wordmarkSheenProgress.snapTo(-1f)
                }
            }

            if (!arrowsSpinning) {
                arrowsSpinning = true
            } else {
                arrowBoostVelocity = 44f
            }
        } finally {
            isTossing = false
        }
    }

    BackHandler(enabled = currentStage == WelcomeStage.EMAIL_FORM && !isSubmitting) {
        authError = null
        currentStage = WelcomeStage.CHOICE
    }

    // Główna sekwencja powitalna
    LaunchedEffect(Unit) {
        if (instantMode) return@LaunchedEffect

        // 1. Natychmiastowe, sprężyste wejście maskotki i rozkwit strzałek prosto na czystym tle
        launch {
            mascotAlpha.animateTo(1f, tween(240, easing = SmoothOutEasing))
        }
        launch {
            mascotOffsetYDp.animateTo(0f, spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            mascotScaleX.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            mascotScaleY.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(55)
            launch {
                arrowsAlpha.animateTo(1f, tween(300, easing = SmoothOutEasing))
            }
            launch {
                arrowsScale.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                arrowsIntroRotation.animateTo(0f, tween(420, easing = SmoothOutEasing))
            }
        }
        launch {
            ambientAuraBloom.animateTo(0.45f, tween(420, easing = SmoothOutEasing))
        }

        // 2. Maskowane odsłonięcie napisu "Kaucjomat.GO" + hasła
        delay(140)
        currentStage = WelcomeStage.WORDMARK

        // 3. Choreografia rzutu butelką i przyjęcia w kaucjomacie
        delay(290)
        playBottleTossSequence(
            withWordmarkSheen = true,
            withRadarPulse = true,
            withHaptic = true,
        )

        // 4. Krótki oddech na kręcące się strzałki i ptaszek na ekranie, potem płynne przejście
        delay(560)
        idleActive = true
        if (latestIsAlreadyAuthenticated) {
            delay(180)
            onContinueToApp()
        } else {
            currentStage = WelcomeStage.CHOICE
        }
    }

    // Zsynchronizowana pętla 60/120Hz: obrót strzałek + płynny impuls prędkości + delikatny idle float
    LaunchedEffect(arrowsSpinning, idleActive) {
        if ((!arrowsSpinning && !idleActive) || isPreview) return@LaunchedEffect
        var spinStartNanos = 0L
        var idleStartNanos = 0L
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    if (arrowsSpinning) spinStartNanos = frameNanos
                    if (idleActive) idleStartNanos = frameNanos
                } else {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000.0).coerceAtMost(0.05)
                    lastNanos = frameNanos

                    if (arrowsSpinning) {
                        if (spinStartNanos == 0L) spinStartNanos = frameNanos
                        val elapsed = (frameNanos - spinStartNanos) / 1_000_000_000.0
                        val baseVelocity = if (skipIntroDelay) {
                            14.0
                        } else {
                            val rampUp = (elapsed / 0.28).coerceIn(0.0, 1.0)
                            val settle = ((elapsed - 0.28) / 0.85).coerceIn(0.0, 1.0)
                            val settleEased = 1.0 - (1.0 - settle).pow(3.0)
                            val peakToSteady = 42.0 + (14.0 - 42.0) * settleEased
                            peakToSteady * (1.0 - (1.0 - rampUp).pow(2.0))
                        }
                        if (arrowBoostVelocity > 0.05f) {
                            arrowBoostVelocity *= exp(-dt * 2.4).toFloat()
                        } else {
                            arrowBoostVelocity = 0f
                        }
                        arrowsAngle = ((arrowsAngle + (baseVelocity + arrowBoostVelocity) * dt) % 360.0).toFloat()
                    }

                    if (idleActive) {
                        if (idleStartNanos == 0L) idleStartNanos = frameNanos
                        val idleElapsed = (frameNanos - idleStartNanos) / 1_000_000_000.0
                        val fadeIn = (idleElapsed / 0.8).coerceIn(0.0, 1.0)
                        val targetFloat = if (isTossing) 0f else (sin(idleElapsed * 2.15) * 2.2 * fadeIn).toFloat()
                        val targetArmSway = if (isTossing) 0f else (sin(idleElapsed * 2.15 - 0.6) * 2.6 * fadeIn).toFloat()
                        val blend = (1.0 - exp(-dt * 12.0)).toFloat()
                        idleFloatDp += (targetFloat - idleFloatDp) * blend
                        idleArmSwayDeg += (targetArmSway - idleArmSwayDeg) * blend
                        idleBreath = ((sin(idleElapsed * 1.45) * 0.5 + 0.5) * fadeIn).toFloat()
                    }
                }
            }
        }
    }

    val logoSize by animateDpAsState(
        targetValue = when (currentStage) {
            WelcomeStage.LOGO_ONLY, WelcomeStage.WORDMARK -> 234.dp
            WelcomeStage.CHOICE -> 178.dp
            WelcomeStage.EMAIL_FORM -> 132.dp
        },
        animationSpec = tween(durationMillis = 620, easing = SmoothOutEasing),
        label = "welcome_logo_size",
    )
    val auraCenterYFraction by animateFloatAsState(
        targetValue = when (currentStage) {
            WelcomeStage.LOGO_ONLY, WelcomeStage.WORDMARK -> 0.44f
            WelcomeStage.CHOICE -> 0.27f
            WelcomeStage.EMAIL_FORM -> 0.21f
        },
        animationSpec = tween(durationMillis = 640, easing = SmoothOutEasing),
        label = "welcome_aura_center_y",
    )

    val backgroundBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0E1B12),
                Color(0xFF132217),
                MaterialTheme.colorScheme.surface,
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                LogoCream,
                Color(0xFFF2F6EA),
                MaterialTheme.colorScheme.surface,
            ),
        )
    }

    val canReplayOnTap = currentStage == WelcomeStage.CHOICE || currentStage == WelcomeStage.EMAIL_FORM
    val logoTapInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        // Subtelny, żywy blask atmosferyczny w tle + dyskretny impuls radaru lokalizacji
        AmbientEcoBackdrop(
            isDarkTheme = isDarkTheme,
            auraCenterYFraction = auraCenterYFraction,
            auraBloom = ambientAuraBloom.value,
            idleBreath = idleBreath,
            radarRippleActive = radarRippleActive.value,
            radarRippleProgress = radarRippleProgress.value,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedEcoMascotLogo(
                logoSize = logoSize,
                isDarkTheme = isDarkTheme,
                arrowsAngle = arrowsAngle + arrowsIntroRotation.value,
                arrowsAlpha = arrowsAlpha.value,
                arrowsScale = arrowsScale.value,
                arrowsSurge = arrowsSurge.value,
                mascotAlpha = mascotAlpha.value,
                mascotOffsetYDp = mascotOffsetYDp.value + idleFloatDp,
                mascotScaleX = mascotScaleX.value,
                mascotScaleY = mascotScaleY.value,
                mascotTiltDeg = mascotTiltDeg.value,
                armAngleDeg = armAngleDeg.value + idleArmSwayDeg,
                bottleVisible = bottleVisible.value,
                bottleInHand = bottleInHand.value,
                bottleHandPopScale = bottleHandPopScale.value,
                bottleFlightProgress = bottleFlightProgress.value,
                slotPulseActive = slotPulseActive.value,
                slotPulseProgress = slotPulseProgress.value,
                screenGlowAlpha = screenGlowAlpha.value,
                checkmarkProgress = checkmarkProgress.value,
                modifier = if (canReplayOnTap) {
                    Modifier.clickable(
                        interactionSource = logoTapInteraction,
                        indication = null,
                    ) {
                        if (!isTossing) {
                            scope.launch {
                                playBottleTossSequence(
                                    withWordmarkSheen = false,
                                    withRadarPulse = true,
                                    withHaptic = true,
                                    popFreshBottle = true,
                                )
                            }
                        }
                    }
                } else {
                    Modifier
                },
            )

            AnimatedContent(
                targetState = currentStage,
                transitionSpec = {
                    val enter = fadeIn(
                        animationSpec = tween(durationMillis = 440, delayMillis = 60, easing = SmoothOutEasing),
                    ) + slideInVertically(
                        animationSpec = tween(durationMillis = 500, easing = SmoothOutEasing),
                    ) { height ->
                        if (targetState == WelcomeStage.WORDMARK) -height / 6 else height / 10
                    }
                    val exit = fadeOut(
                        animationSpec = tween(durationMillis = 280, easing = SmoothOutEasing),
                    ) + slideOutVertically(
                        animationSpec = tween(durationMillis = 300, easing = SmoothOutEasing),
                    ) { height ->
                        if (initialState == WelcomeStage.WORDMARK) -height / 6 else height / 12
                    }
                    (enter togetherWith exit).using(
                        SizeTransform(
                            clip = false,
                            sizeAnimationSpec = { _, _ ->
                                tween(durationMillis = 580, easing = SmoothOutEasing)
                            },
                        ),
                    )
                },
                label = "welcome_stage_transition",
            ) { stage ->
                when (stage) {
                    WelcomeStage.LOGO_ONLY -> {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp),
                        )
                    }

                    WelcomeStage.WORDMARK -> {
                        EditorialBrandWordmark(
                            isDarkTheme = isDarkTheme,
                            sheenProgress = wordmarkSheenProgress.value,
                            instantMode = instantMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                        )
                    }

                    WelcomeStage.CHOICE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                        ) {
                            WelcomeChoiceSection(
                                isDarkTheme = isDarkTheme,
                                instantMode = instantMode,
                                showGoogleOption = GoogleSignInHelper.isConfigured || BuildConfig.DEBUG,
                                isSubmitting = isSubmitting,
                                errorMessage = authError,
                                onGoogleSignIn = {
                                    if (isPreview) return@WelcomeChoiceSection
                                    isSubmitting = true
                                    authError = null
                                    scope.launch {
                                        val result = signInWithGoogleCredential(context)
                                        isSubmitting = false
                                        result.onSuccess { newSession ->
                                            password = ""
                                            if (newSession.isAuthenticated) {
                                                onContinueToApp()
                                            } else {
                                                authError = "Sprawdź skrzynkę e-mail i potwierdź rejestrację, a następnie zaloguj się."
                                            }
                                        }.onFailure { err ->
                                            authError = err.message ?: "Nie udało się zalogować przez Google."
                                        }
                                    }
                                },
                                onCreateEmailAccount = {
                                    authError = null
                                    isRegisterMode = true
                                    currentStage = WelcomeStage.EMAIL_FORM
                                },
                                onSignInEmailAccount = {
                                    authError = null
                                    isRegisterMode = false
                                    currentStage = WelcomeStage.EMAIL_FORM
                                },
                                onSkip = onContinueToApp,
                            )
                        }
                    }

                    WelcomeStage.EMAIL_FORM -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                        ) {
                            WelcomeEmailFormSection(
                                isRegisterMode = isRegisterMode,
                                onModeChange = { register ->
                                    authError = null
                                    authInfo = null
                                    confirmPassword = ""
                                    isRegisterMode = register
                                },
                                displayName = displayName,
                                onDisplayNameChange = { displayName = it },
                                email = email,
                                onEmailChange = { email = it },
                                password = password,
                                onPasswordChange = {
                                    password = it
                                    if (authError != null) authError = null
                                },
                                confirmPassword = confirmPassword,
                                onConfirmPasswordChange = {
                                    confirmPassword = it
                                    if (authError != null) authError = null
                                },
                                acceptedLegal = acceptedLegal,
                                onAcceptedLegalChange = {
                                    acceptedLegal = it
                                    if (it && authError?.contains("Regulamin") == true) {
                                        authError = null
                                    }
                                },
                                isSubmitting = isSubmitting,
                                errorMessage = authError,
                                infoMessage = authInfo,
                                onResetPassword = {
                                    if (isPreview) return@WelcomeEmailFormSection
                                    isSubmitting = true
                                    authError = null
                                    authInfo = null
                                    scope.launch {
                                        val res = AppRepositories.authRepository.resetPassword(email)
                                        isSubmitting = false
                                        res.onSuccess {
                                            authInfo = "Wysłaliśmy link do zresetowania hasła na adres ${email.trim()} - sprawdź skrzynkę (także Spam)."
                                        }.onFailure { err ->
                                            authError = err.message ?: "Nie udało się wysłać linku resetu hasła."
                                        }
                                    }
                                },
                                onBack = {
                                    authError = null
                                    authInfo = null
                                    currentStage = WelcomeStage.CHOICE
                                },
                                onSubmit = {
                                    if (isPreview) return@WelcomeEmailFormSection
                                    if (isRegisterMode) {
                                        val pwdError = validateRegistrationPasswords(password, confirmPassword)
                                        if (pwdError != null) {
                                            authError = pwdError
                                            return@WelcomeEmailFormSection
                                        }
                                        if (!acceptedLegal) {
                                            authError = "Zaakceptuj Regulamin i Politykę prywatności, aby utworzyć konto."
                                            return@WelcomeEmailFormSection
                                        }
                                    }
                                    isSubmitting = true
                                    authError = null
                                    authInfo = null
                                    scope.launch {
                                        val result = if (isRegisterMode) {
                                            AppRepositories.authRepository.signUp(email, password, displayName)
                                        } else {
                                            AppRepositories.authRepository.signIn(email, password)
                                        }
                                        isSubmitting = false
                                        result.onSuccess { newSession ->
                                            password = ""
                                            confirmPassword = ""
                                            if (newSession.isAuthenticated) {
                                                onContinueToApp()
                                            } else {
                                                authInfo = "Sprawdź skrzynkę e-mail (również Spam) i potwierdź rejestrację, a następnie zaloguj się."
                                            }
                                        }.onFailure { err ->
                                            authError = err.message ?: if (isRegisterMode) {
                                                "Nie udało się utworzyć konta."
                                            } else {
                                                "Nie udało się zalogować."
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientEcoBackdrop(
    isDarkTheme: Boolean,
    auraCenterYFraction: Float,
    auraBloom: Float,
    idleBreath: Float,
    radarRippleActive: Boolean,
    radarRippleProgress: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val minDim = size.minDimension
        if (minDim <= 0f) return@Canvas
        val center = Offset(size.width * 0.5f, size.height * auraCenterYFraction)
        val auraRadius = (minDim * (0.48f + 0.14f * auraBloom + 0.04f * idleBreath)).coerceAtLeast(1f)
        val auraColor = if (isDarkTheme) {
            Color(0xFF2D6A40).copy(alpha = (0.14f + 0.16f * auraBloom + 0.03f * idleBreath).coerceIn(0f, 0.4f))
        } else {
            SlotMintPulse.copy(alpha = (0.12f + 0.18f * auraBloom + 0.04f * idleBreath).coerceIn(0f, 0.38f))
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraColor, auraColor.copy(alpha = auraColor.alpha * 0.35f), Color.Transparent),
                center = center,
                radius = auraRadius,
            ),
            radius = auraRadius,
            center = center,
        )

        if (radarRippleActive && radarRippleProgress in 0.001f..0.999f) {
            val rippleRadius = minDim * (0.20f + 0.56f * radarRippleProgress)
            val rippleAlpha = (1f - radarRippleProgress).pow(1.6f) * if (isDarkTheme) 0.22f else 0.18f
            val rippleColor = if (isDarkTheme) SlotMintPulse else LogoArrowGreen
            drawCircle(
                color = rippleColor.copy(alpha = rippleAlpha),
                radius = rippleRadius,
                center = center,
                style = Stroke(width = (1.8f * (1f - 0.5f * radarRippleProgress)).dp.toPx()),
            )
        }
    }
}

@Composable
private fun EditorialBrandWordmark(
    isDarkTheme: Boolean,
    sheenProgress: Float,
    instantMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val primaryReveal = remember { Animatable(if (instantMode) 1f else 0f) }
    val goReveal = remember { Animatable(if (instantMode) 1f else 0f) }
    val taglineReveal = remember { Animatable(if (instantMode) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (instantMode) return@LaunchedEffect
        launch {
            primaryReveal.animateTo(1f, tween(380, easing = SmoothOutEasing))
        }
        launch {
            delay(85)
            goReveal.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(180)
            taglineReveal.animateTo(1f, tween(420, easing = SmoothOutEasing))
        }
    }

    val density = LocalDensity.current
    val baseTitleColor = if (isDarkTheme) MaterialTheme.colorScheme.onSurface else LogoDarkForest
    val baseAccentColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else LogoArrowGreen
    val softGlowColor = if (isDarkTheme) SlotBrightMint else Color(0xFF4CA968)
    val coreHighlightColor = if (isDarkTheme) Color.White else Color(0xFFA8F2C0)

    var primaryWidthPx by remember { mutableFloatStateOf(0f) }
    var goWidthPx by remember { mutableFloatStateOf(0f) }
    val fallbackPrimaryPx = with(density) { 176.dp.toPx() }
    val fallbackGoPx = with(density) { 52.dp.toPx() }
    val tiltYPx = with(density) { 26.dp.toPx() }

    val resolvedPrimaryPx = if (primaryWidthPx > 0f) primaryWidthPx else fallbackPrimaryPx
    val resolvedGoPx = if (goWidthPx > 0f) goWidthPx else fallbackGoPx
    val totalWidthPx = resolvedPrimaryPx + resolvedGoPx
    val halfBandPx = totalWidthPx * 0.24f

    fun buildUnifiedSheenBrush(baseColor: Color, localOffsetX: Float): Brush? {
        if (sheenProgress !in 0f..1f) return null
        val globalCenterX = -halfBandPx * 1.15f + sheenProgress * (totalWidthPx + halfBandPx * 2.3f)
        val localCenterX = globalCenterX - localOffsetX
        return Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to baseColor,
                0.22f to lerp(baseColor, softGlowColor, 0.32f),
                0.42f to softGlowColor,
                0.50f to coreHighlightColor,
                0.58f to softGlowColor,
                0.78f to lerp(baseColor, softGlowColor, 0.32f),
                1.00f to baseColor,
            ),
            start = Offset(localCenterX - halfBandPx, 0f),
            end = Offset(localCenterX + halfBandPx, tiltYPx),
            tileMode = TileMode.Clamp,
        )
    }

    val titleBrush = remember(sheenProgress, baseTitleColor, softGlowColor, coreHighlightColor, totalWidthPx) {
        buildUnifiedSheenBrush(baseColor = baseTitleColor, localOffsetX = 0f)
    }
    val accentBrush = remember(sheenProgress, baseAccentColor, softGlowColor, coreHighlightColor, resolvedPrimaryPx, totalWidthPx) {
        buildUnifiedSheenBrush(baseColor = baseAccentColor, localOffsetX = resolvedPrimaryPx)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            if (titleBrush != null) {
                                SpanStyle(brush = titleBrush)
                            } else {
                                SpanStyle(color = baseTitleColor)
                            },
                        ) {
                            append("Kaucjomat.")
                        }
                    },
                    fontSize = 33.sp,
                    letterSpacing = (-0.7).sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .onSizeChanged { primaryWidthPx = it.width.toFloat() }
                        .graphicsLayer {
                            alpha = primaryReveal.value
                            translationY = (1f - primaryReveal.value) * 32.dp.toPx()
                        },
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            if (accentBrush != null) {
                                SpanStyle(brush = accentBrush)
                            } else {
                                SpanStyle(color = baseAccentColor)
                            },
                        ) {
                            append("GO")
                        }
                    },
                    fontSize = 33.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .onSizeChanged { goWidthPx = it.width.toFloat() }
                        .graphicsLayer {
                            alpha = goReveal.value.coerceIn(0f, 1f)
                            translationY = (1f - goReveal.value) * 28.dp.toPx()
                            val popScale = 0.88f + 0.12f * goReveal.value
                            scaleX = popScale
                            scaleY = popScale
                        },
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Oddawaj butelki. Odbieraj kaucję.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = taglineReveal.value * 0.9f
                translationY = (1f - taglineReveal.value) * 10.dp.toPx()
            },
        )
    }
}

@Composable
private fun AnimatedEcoMascotLogo(
    logoSize: Dp,
    isDarkTheme: Boolean,
    arrowsAngle: Float,
    arrowsAlpha: Float,
    arrowsScale: Float,
    arrowsSurge: Float,
    mascotAlpha: Float,
    mascotOffsetYDp: Float,
    mascotScaleX: Float,
    mascotScaleY: Float,
    mascotTiltDeg: Float,
    armAngleDeg: Float,
    bottleVisible: Boolean,
    bottleInHand: Boolean,
    bottleHandPopScale: Float,
    bottleFlightProgress: Float,
    slotPulseActive: Boolean,
    slotPulseProgress: Float,
    screenGlowAlpha: Float,
    checkmarkProgress: Float,
    modifier: Modifier = Modifier,
) {
    val tailBaseColor = if (isDarkTheme) LogoArrowTailDark else LogoArrowTailLight
    val headBaseColor = if (isDarkTheme) LogoArrowHeadDark else LogoArrowHeadLight
    val surgeHighlight = if (isDarkTheme) SlotBrightMint else SlotMintPulse
    val density = LocalDensity.current

    // Reużywalne obiekty Path/PathMeasure (zero alokacji w pętli 60/120Hz)
    val arrowPath = remember { Path() }
    val checkFullPath = remember { Path() }
    val checkSegmentPath = remember { Path() }
    val checkMeasure = remember { PathMeasure() }
    val sparklePath = remember { Path() }
    val chuteClipPath = remember { Path() }
    val bottleGlintPath = remember { Path() }

    Box(
        modifier = modifier.size(logoSize),
        contentAlignment = Alignment.Center,
    ) {
        // Wektorowe strzałki ekologii (3x120°) z kierunkowym cieniowaniem i impulsem energii
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = arrowsAlpha
                    scaleX = arrowsScale
                    scaleY = arrowsScale
                },
        ) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = minDim * 0.425f
            val strokeWidth = minDim * (0.055f + 0.005f * arrowsSurge)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            val wing = strokeWidth * 1.42f

            val tailColor = lerp(tailBaseColor, surgeHighlight, arrowsSurge * 0.25f)
            val headColor = lerp(headBaseColor, surgeHighlight, arrowsSurge * 0.65f)
            val segmentBrush = Brush.sweepGradient(
                0.00f to tailColor,
                0.15f to headColor,
                0.27f to headColor,
                1.00f to tailColor,
                center = center,
            )

            for (segment in 0 until 3) {
                val baseAngle = arrowsAngle + segment * 120f - 142f
                rotate(degrees = baseAngle, pivot = center) {
                    if (arrowsSurge > 0.01f) {
                        drawArc(
                            color = surgeHighlight.copy(alpha = arrowsSurge * 0.28f),
                            startAngle = 2f,
                            sweepAngle = 72f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth * 1.55f, cap = StrokeCap.Round),
                        )
                    }

                    drawArc(
                        brush = segmentBrush,
                        startAngle = 3f,
                        sweepAngle = 69f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = arcStroke,
                    )

                    val baseRad = Math.toRadians(68.5)
                    val notchRad = Math.toRadians(73.5)
                    val tipRad = Math.toRadians(94.5)
                    val outerR = radius + wing
                    val innerR = radius - wing

                    arrowPath.reset()
                    arrowPath.moveTo(
                        center.x + (outerR * cos(baseRad)).toFloat(),
                        center.y + (outerR * sin(baseRad)).toFloat(),
                    )
                    arrowPath.lineTo(
                        center.x + (radius * cos(tipRad)).toFloat(),
                        center.y + (radius * sin(tipRad)).toFloat(),
                    )
                    arrowPath.lineTo(
                        center.x + (innerR * cos(baseRad)).toFloat(),
                        center.y + (innerR * sin(baseRad)).toFloat(),
                    )
                    arrowPath.lineTo(
                        center.x + (radius * cos(notchRad)).toFloat(),
                        center.y + (radius * sin(notchRad)).toFloat(),
                    )
                    arrowPath.close()
                    drawPath(path = arrowPath, brush = segmentBrush)
                }
            }
        }

        // Dynamiczny cień kontaktowy pod stopami maskotki (reaguje na skok i lewitację)
        Canvas(
            modifier = Modifier
                .fillMaxSize(MASCOT_LAYER_FRACTION)
                .graphicsLayer { alpha = mascotAlpha },
        ) {
            val liftNorm = (-mascotOffsetYDp / 10f).coerceIn(-0.4f, 1.2f)
            val shadowScale = (1f - 0.14f * liftNorm) * mascotScaleX
            val shadowAlpha = (if (isDarkTheme) 0.42f else 0.16f) * (1f - 0.22f * liftNorm).coerceIn(0.45f, 1.15f)
            val rx = size.width * 0.22f * shadowScale
            val ry = size.height * 0.036f * shadowScale
            val cx = size.width * SHADOW_CENTER_X
            val cy = size.height * SHADOW_CENTER_Y

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A1F11).copy(alpha = shadowAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = rx.coerceAtLeast(1f),
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
            )
        }

        // Warstwy maskotki dzielące dokładnie ten sam układ 768x768
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize(MASCOT_LAYER_FRACTION)
                .graphicsLayer {
                    alpha = mascotAlpha
                    translationY = mascotOffsetYDp.dp.toPx()
                    scaleX = mascotScaleX
                    scaleY = mascotScaleY
                    rotationZ = mascotTiltDeg
                },
        ) {
            val layerPx = with(density) { maxWidth.toPx() }

            // 1. Prawa ręka obracająca się dokładnie w stawie barkowym
            Image(
                painter = painterResource(id = R.drawable.kaucjomat_logo_right_arm),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(SHOULDER_X, SHOULDER_Y)
                        rotationZ = armAngleDeg
                    },
            )

            // 2. Korpus kaucjomatu
            Image(
                painter = painterResource(id = R.drawable.kaucjomat_logo_mascot_body),
                contentDescription = "Logo aplikacji Kaucjomat.GO",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            // 3. Wbudowany ekran LED maskotki: podświetlenie i rysowany wektorowo ptaszek ✓
            if (screenGlowAlpha > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = size.width * SCREEN_LEFT
                    val top = size.height * SCREEN_TOP
                    val w = size.width * SCREEN_WIDTH
                    val h = size.height * SCREEN_HEIGHT
                    val corner = size.width * SCREEN_CORNER_RADIUS

                    // Miękka poświata ekranu
                    drawRoundRect(
                        color = ScreenGlowGreen.copy(alpha = screenGlowAlpha * 0.90f),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = screenGlowAlpha * 0.38f),
                                Color.Transparent,
                            ),
                            startY = top,
                            endY = top + h * 0.55f,
                        ),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(corner, corner),
                    )

                    // Progresywnie rysowany ptaszek ✓
                    if (checkmarkProgress > 0.01f) {
                        checkFullPath.reset()
                        checkFullPath.moveTo(left + w * 0.24f, top + h * 0.54f)
                        checkFullPath.lineTo(left + w * 0.44f, top + h * 0.72f)
                        checkFullPath.lineTo(left + w * 0.78f, top + h * 0.30f)

                        checkMeasure.setPath(checkFullPath, forceClosed = false)
                        checkSegmentPath.reset()
                        checkMeasure.getSegment(
                            startDistance = 0f,
                            stopDistance = checkMeasure.length * checkmarkProgress,
                            destination = checkSegmentPath,
                            startWithMoveTo = true,
                        )
                        drawPath(
                            path = checkSegmentPath,
                            color = LogoDarkForest.copy(alpha = screenGlowAlpha),
                            style = Stroke(
                                width = (size.width * 0.015f).coerceAtLeast(1.8.dp.toPx()),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }

            // 4. Wielowarstwowe potwierdzenie wokół otworu zwrotnego (błysk + 2 fale + 6 iskierek)
            if (slotPulseActive) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.minDimension <= 0f) return@Canvas
                    val holeCenter = Offset(size.width * SLOT_HOLE_X, size.height * SLOT_HOLE_Y)
                    val rimRadius = size.width * SLOT_RIM_RADIUS
                    val innerRadius = size.width * SLOT_INNER_RADIUS
                    val p = slotPulseProgress

                    // Miękki rozbłysk wewnątrz ciemnego otworu
                    if (p < 0.55f) {
                        val flashNorm = 1f - (p / 0.55f)
                        val flashRadius = (innerRadius * (1.15f + 0.25f * p)).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SlotBrightMint.copy(alpha = flashNorm * 0.85f),
                                    SlotMintPulse.copy(alpha = flashNorm * 0.35f),
                                    Color.Transparent,
                                ),
                                center = holeCenter,
                                radius = flashRadius,
                            ),
                            radius = flashRadius,
                            center = holeCenter,
                        )
                    }

                    // Pierwsza fala startująca idealnie z metalicznego pierścienia otworu
                    val ring1Scale = 1f + 0.82f * p
                    val ring1Alpha = (1f - p).pow(1.3f) * 0.85f
                    drawCircle(
                        color = SlotMintPulse.copy(alpha = ring1Alpha),
                        radius = rimRadius * ring1Scale,
                        center = holeCenter,
                        style = Stroke(width = (2.8f * (1f - 0.55f * p)).dp.toPx()),
                    )

                    // Druga, delikatniejsza fala z opóźnieniem
                    val p2 = ((p - 0.16f) / 0.84f).coerceIn(0f, 1f)
                    if (p2 > 0f) {
                        val ring2Scale = 1f + 1.15f * p2
                        val ring2Alpha = (1f - p2).pow(1.4f) * 0.48f
                        drawCircle(
                            color = SlotBrightMint.copy(alpha = ring2Alpha),
                            radius = rimRadius * ring2Scale,
                            center = holeCenter,
                            style = Stroke(width = (1.8f * (1f - 0.6f * p2)).dp.toPx()),
                        )
                    }

                    // 6 delikatnych 4-ramiennych eko-iskierek rozbiegających się wokół otworu
                    for (spark in AcceptanceSparkles) {
                        val sp = ((p - spark.phaseOffset) / (1f - spark.phaseOffset)).coerceIn(0f, 1f)
                        if (sp <= 0f || sp >= 1f) continue
                        val travel = 1f - (1f - sp).pow(2.4f)
                        val dist = rimRadius * (0.95f + (spark.distanceFactor - 0.95f) * travel)
                        val rad = Math.toRadians(spark.angleDeg.toDouble())
                        val sx = holeCenter.x + (dist * cos(rad)).toFloat()
                        val sy = holeCenter.y + (dist * sin(rad)).toFloat()

                        val scalePop = sin(sp * PI).toFloat().pow(0.75f)
                        val rOuter = spark.sizeDp.dp.toPx() * scalePop
                        val rInner = rOuter * 0.30f
                        val rotRad = (sp * 38f) * (PI / 180.0)

                        sparklePath.reset()
                        for (i in 0 until 8) {
                            val r = if (i % 2 == 0) rOuter else rInner
                            val a = rotRad + i * (PI / 4.0)
                            val px = sx + (r * cos(a)).toFloat()
                            val py = sy + (r * sin(a)).toFloat()
                            if (i == 0) sparklePath.moveTo(px, py) else sparklePath.lineTo(px, py)
                        }
                        sparklePath.close()
                        drawPath(
                            path = sparklePath,
                            color = SlotBrightMint.copy(alpha = (1f - sp).coerceIn(0f, 1f) * 0.92f),
                        )
                    }
                }
            }

            // 5. Prawdziwa butelka z ręki maskotki: sześcienny łuk z obrotem 360°, smugą, błyskiem i wpadnięciem do otworu
            if (bottleVisible) {
                val shoulderOffsetX = BOTTLE_REST_X - SHOULDER_X
                val shoulderOffsetY = BOTTLE_REST_Y - SHOULDER_Y

                val armRadAtRelease = Math.toRadians(BOTTLE_RELEASE_ANGLE_DEG.toDouble())
                val releaseX = (shoulderOffsetX * cos(armRadAtRelease) - shoulderOffsetY * sin(armRadAtRelease)).toFloat() - shoulderOffsetX
                val releaseY = (shoulderOffsetX * sin(armRadAtRelease) + shoulderOffsetY * cos(armRadAtRelease)).toFloat() - shoulderOffsetY

                val targetX = SLOT_HOLE_X - BOTTLE_REST_X
                val targetY = SLOT_HOLE_Y - BOTTLE_REST_Y

                // Punkty kontrolne sześciennej krzywej Béziera: płynny łuk dokładnie nad głową pod górną strzałką i wlot szyjką w otwór
                val cp1X = releaseX - 0.04f
                val cp1Y = -0.42f
                val cp2X = targetX + 0.01f
                val cp2Y = -0.39f
                val chuteDropTargetY = targetY + 0.052f

                fun evalCubicX(u: Float): Float {
                    val inv = 1f - u
                    return inv * inv * inv * releaseX +
                        3f * inv * inv * u * cp1X +
                        3f * inv * u * u * cp2X +
                        u * u * u * targetX
                }

                fun evalCubicY(u: Float): Float {
                    val inv = 1f - u
                    return inv * inv * inv * releaseY +
                        3f * inv * inv * u * cp1Y +
                        3f * inv * u * u * cp2Y +
                        u * u * u * chuteDropTargetY
                }

                // Dwustopniowa aerodynamiczna smuga + delikatny błysk na szczycie lotu butelki
                if (!bottleInHand && bottleFlightProgress in 0.03f..0.95f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val tNow = bottleFlightProgress
                        val trailLength = 0.34f
                        val tStart = (tNow - trailLength).coerceAtLeast(0f)
                        val steps = 20
                        val exitFade = if (tNow < 0.72f) 1f else ((1f - tNow) / 0.28f).coerceIn(0f, 1f)
                        val outerTrailColor = if (isDarkTheme) SlotMintPulse else LogoArrowHeadLight
                        val coreTrailColor = SlotBrightMint

                        var prevPoint: Offset? = null
                        for (i in 0..steps) {
                            val frac = i / steps.toFloat()
                            val u = tStart + (tNow - tStart) * frac
                            val pt = Offset(
                                (BOTTLE_REST_X + evalCubicX(u)) * size.width,
                                (BOTTLE_REST_Y + evalCubicY(u)) * size.height,
                            )
                            prevPoint?.let { prev ->
                                val taper = frac.pow(1.45f)
                                val outerW = (1.4f + 6.0f * taper).dp.toPx() * (0.35f + 0.65f * exitFade)
                                val coreW = (0.7f + 2.4f * taper).dp.toPx() * (0.35f + 0.65f * exitFade)
                                drawLine(
                                    color = outerTrailColor.copy(alpha = taper * 0.34f * exitFade),
                                    start = prev,
                                    end = pt,
                                    strokeWidth = outerW,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = coreTrailColor.copy(alpha = taper * 0.62f * exitFade),
                                    start = prev,
                                    end = pt,
                                    strokeWidth = coreW,
                                    cap = StrokeCap.Round,
                                )
                            }
                            prevPoint = pt
                        }

                        // Subtelny błysk światła na szkle butelki w szczycie lotu
                        if (tNow in 0.32f..0.60f) {
                            val gp = ((tNow - 0.32f) / 0.28f).coerceIn(0f, 1f)
                            val glintScale = sin(gp * PI).toFloat()
                            val gx = (BOTTLE_REST_X + evalCubicX(tNow)) * size.width - 5.dp.toPx()
                            val gy = (BOTTLE_REST_Y + evalCubicY(tNow)) * size.height - 9.dp.toPx()
                            val rOuter = 6.5.dp.toPx() * glintScale
                            val rInner = rOuter * 0.28f
                            val rot = gp * 0.6
                            bottleGlintPath.reset()
                            for (i in 0 until 8) {
                                val r = if (i % 2 == 0) rOuter else rInner
                                val a = rot + i * (PI / 4.0)
                                val px = gx + (r * cos(a)).toFloat()
                                val py = gy + (r * sin(a)).toFloat()
                                if (i == 0) bottleGlintPath.moveTo(px, py) else bottleGlintPath.lineTo(px, py)
                            }
                            bottleGlintPath.close()
                            drawPath(
                                path = bottleGlintPath,
                                color = Color.White.copy(alpha = glintScale * 0.92f),
                            )
                        }
                    }
                }

                val bottleTxPx: Float
                val bottleTyPx: Float
                val bottleRotDeg: Float
                val bottleScaleVal: Float
                val bottleAlphaVal: Float
                val clipIntoChute: Boolean

                if (bottleInHand) {
                    val rad = Math.toRadians(armAngleDeg.toDouble())
                    val handDx = (shoulderOffsetX * cos(rad) - shoulderOffsetY * sin(rad)).toFloat() - shoulderOffsetX
                    val handDy = (shoulderOffsetX * sin(rad) + shoulderOffsetY * cos(rad)).toFloat() - shoulderOffsetY
                    bottleTxPx = handDx * layerPx
                    bottleTyPx = handDy * layerPx
                    bottleRotDeg = armAngleDeg
                    bottleScaleVal = bottleHandPopScale
                    bottleAlphaVal = bottleHandPopScale.coerceIn(0f, 1f)
                    clipIntoChute = false
                } else {
                    val t = bottleFlightProgress
                    bottleTxPx = evalCubicX(t) * layerPx
                    bottleTyPx = evalCubicY(t) * layerPx

                    // Naturalny, aerodynamiczny obrót szyjką w stronę otworu (płynny łuk z nurkowaniem w otwór)
                    val spinProgress = 1f - (1f - t).pow(1.15f)
                    bottleRotDeg = BOTTLE_RELEASE_ANGLE_DEG - 154f * spinProgress

                    bottleScaleVal = when {
                        t < 0.42f -> 1f + 0.12f * (t / 0.42f)
                        t < 0.76f -> 1.12f - 0.18f * ((t - 0.42f) / 0.34f)
                        else -> 0.94f * (1f - 0.56f * ((t - 0.76f) / 0.24f))
                    }
                    bottleAlphaVal = if (t < 0.87f) 1f else (1f - (t - 0.87f) / 0.13f).coerceIn(0f, 1f)
                    clipIntoChute = t >= 0.70f
                }

                Image(
                    painter = painterResource(id = R.drawable.kaucjomat_logo_bottle),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            if (clipIntoChute) {
                                // Dolna krawędź maski dokładnie po wewnętrznym łuku otworu -> butelka fizycznie znika za metalicznym pierścieniem!
                                val cx = size.width * SLOT_HOLE_X
                                val cy = size.height * SLOT_HOLE_Y
                                val r = size.width * SLOT_INNER_RADIUS
                                chuteClipPath.reset()
                                chuteClipPath.addRect(Rect(-size.width * 0.25f, -size.height * 0.5f, size.width * 1.25f, cy))
                                chuteClipPath.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                                clipPath(chuteClipPath) {
                                    this@drawWithContent.drawContent()
                                }
                            } else {
                                drawContent()
                            }
                        }
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(BOTTLE_REST_X, BOTTLE_REST_Y)
                            translationX = bottleTxPx
                            translationY = bottleTyPx
                            rotationZ = bottleRotDeg
                            scaleX = bottleScaleVal
                            scaleY = bottleScaleVal
                            alpha = bottleAlphaVal
                        },
                )
            }
        }
    }
}

@Composable
private fun StaggeredRevealItem(
    delayMillis: Int,
    instantMode: Boolean,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(if (instantMode) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (instantMode) return@LaunchedEffect
        if (delayMillis > 0) delay(delayMillis.toLong())
        progress.animateTo(1f, tween(durationMillis = 420, easing = SmoothOutEasing))
    }

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 14.dp.toPx()
        },
    ) {
        content()
    }
}

@Composable
private fun WelcomeChoiceSection(
    isDarkTheme: Boolean,
    instantMode: Boolean,
    showGoogleOption: Boolean,
    isSubmitting: Boolean,
    errorMessage: String?,
    onGoogleSignIn: () -> Unit,
    onCreateEmailAccount: () -> Unit,
    onSignInEmailAccount: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StaggeredRevealItem(delayMillis = 0, instantMode = instantMode) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = if (isDarkTheme) MaterialTheme.colorScheme.onSurface else LogoDarkForest,
                            ),
                        ) {
                            append("Kaucjomat.")
                        }
                        withStyle(
                            SpanStyle(
                                color = if (isDarkTheme) MaterialTheme.colorScheme.primary else LogoArrowGreen,
                            ),
                        ) {
                            append("GO")
                        }
                    },
                    fontSize = 26.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Znajduj kaucjomaty w pobliżu, dodawaj opinie i zgłaszaj nowe punkty na mapę.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        if (showGoogleOption) {
            StaggeredRevealItem(delayMillis = 70, instantMode = instantMode) {
                Button(
                    onClick = onGoogleSignIn,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Łączenie z Google...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        GoogleBadgeIcon(modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Kontynuuj przez Google",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            StaggeredRevealItem(delayMillis = 125, instantMode = instantMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = "lub tradycyjnie",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        StaggeredRevealItem(delayMillis = 175, instantMode = instantMode) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OutlinedButton(
                    onClick = onCreateEmailAccount,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Email,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Załóż konto e-mail",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onSignInEmailAccount,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "Masz już konto? Zaloguj się",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        StaggeredRevealItem(delayMillis = 230, instantMode = instantMode) {
            TextButton(
                onClick = onSkip,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = "Pomiń i przeglądaj jako gość",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WelcomeEmailFormSection(
    isRegisterMode: Boolean,
    onModeChange: (Boolean) -> Unit,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    acceptedLegal: Boolean,
    onAcceptedLegalChange: (Boolean) -> Unit,
    isSubmitting: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onResetPassword: () -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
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
            ) {
                TextButton(
                    onClick = onBack,
                    enabled = !isSubmitting,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Wróć")
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (isRegisterMode) "Nowe konto" else "Logowanie",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            EmailAuthFormSection(
                isRegisterMode = isRegisterMode,
                onModeChange = onModeChange,
                displayName = displayName,
                onDisplayNameChange = onDisplayNameChange,
                email = email,
                onEmailChange = onEmailChange,
                password = password,
                onPasswordChange = onPasswordChange,
                confirmPassword = confirmPassword,
                onConfirmPasswordChange = onConfirmPasswordChange,
                acceptedLegal = acceptedLegal,
                onAcceptedLegalChange = onAcceptedLegalChange,
                isSubmitting = isSubmitting,
                errorMessage = errorMessage,
                infoMessage = infoMessage,
                onResetPassword = onResetPassword,
            )

            Button(
                onClick = onSubmit,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Przetwarzanie...")
                } else {
                    Text(
                        text = if (isRegisterMode) "Utwórz konto" else "Zaloguj się",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StartupWelcomeLightPreview() {
    KaucjomatGoTheme(darkTheme = false) {
        StartupWelcomeScreen(
            isAlreadyAuthenticated = false,
            isDarkTheme = false,
            onContinueToApp = {},
            skipIntroDelay = true,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StartupWelcomeDarkPreview() {
    KaucjomatGoTheme(darkTheme = true) {
        StartupWelcomeScreen(
            isAlreadyAuthenticated = false,
            isDarkTheme = true,
            onContinueToApp = {},
            skipIntroDelay = true,
        )
    }
}
