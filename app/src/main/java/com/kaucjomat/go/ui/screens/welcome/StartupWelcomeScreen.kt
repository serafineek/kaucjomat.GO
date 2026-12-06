package com.kaucjomat.go.ui.screens.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.kaucjomat.go.R
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.ui.components.EmailAuthFormSection
import com.kaucjomat.go.ui.components.GoogleBadgeIcon
import com.kaucjomat.go.ui.components.signInWithGoogleCredential
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LogoCream = Color(0xFFEBEDD8)
private val LogoDarkForest = Color(0xFF132E1B)
private val LogoArrowGreen = Color(0xFF295936)
private val SlotMintPulse = Color(0xFF8BE0AE)
private val SmoothOutEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

// Znormalizowane współrzędne na płótnie 768x768 warstw maskotki
private const val MASCOT_LAYER_FRACTION = 0.78f
private const val SHOULDER_X = 520f / 768f
private const val SHOULDER_Y = 391f / 768f
private const val BOTTLE_REST_X = 598.5f / 768f
private const val BOTTLE_REST_Y = 335f / 768f
private const val SLOT_HOLE_X = 366f / 768f
private const val SLOT_HOLE_Y = 347f / 768f

private enum class WelcomeStage {
    LOGO_ONLY,
    WORDMARK,
    CHOICE,
    EMAIL_FORM,
}

/**
 * Ekran powitalny z choreografowaną animacją:
 * 1) pojawienie się maskotki z jej własną butelką i wysunięcie napisu `Kaucjomat.GO`,
 * 2) zamach prawą ręką i wrzut własnej butelki maskotki łukiem do jej otworu zwrotnego,
 * 3) start spokojnego obrotu strzałek ekologii,
 * 4) zniknięcie napisu i płynne odsłonięcie opcji logowania lub przejścia jako gość.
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
    val scope = rememberCoroutineScope()

    var currentStage by rememberSaveable {
        mutableStateOf(if (skipIntroDelay || isPreview) WelcomeStage.CHOICE else WelcomeStage.LOGO_ONLY)
    }
    var isRegisterMode by rememberSaveable { mutableStateOf(true) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val mascotAlpha = remember { Animatable(if (skipIntroDelay || isPreview) 1f else 0f) }
    val mascotOffsetYDp = remember { Animatable(if (skipIntroDelay || isPreview) 0f else -12f) }
    val mascotScaleX = remember { Animatable(if (skipIntroDelay || isPreview) 1f else 0.88f) }
    val mascotScaleY = remember { Animatable(if (skipIntroDelay || isPreview) 1f else 0.88f) }
    val mascotTiltDeg = remember { Animatable(0f) }

    val armAngleDeg = remember { Animatable(0f) }
    val bottleInHand = remember { mutableStateOf(!(skipIntroDelay || isPreview)) }
    val bottleFlightProgress = remember { Animatable(0f) }
    val bottleVisible = remember { mutableStateOf(!(skipIntroDelay || isPreview)) }

    val arrowsAlpha = remember { Animatable(if (skipIntroDelay || isPreview) 1f else 0f) }
    val arrowsScale = remember { Animatable(if (skipIntroDelay || isPreview) 1f else 1.08f) }
    var arrowsAngle by remember { mutableFloatStateOf(0f) }
    var arrowsSpinning by remember { mutableStateOf(skipIntroDelay || isPreview) }

    val slotPulseProgress = remember { Animatable(0f) }
    val slotPulseActive = remember { mutableStateOf(false) }

    BackHandler(enabled = currentStage == WelcomeStage.EMAIL_FORM && !isSubmitting) {
        authError = null
        currentStage = WelcomeStage.CHOICE
    }

    LaunchedEffect(Unit) {
        if (skipIntroDelay || isPreview) return@LaunchedEffect

        // 1. Płynne wejście maskotki (z butelką w ręku) oraz statycznych strzałek
        launch {
            mascotAlpha.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = SmoothOutEasing))
        }
        launch {
            mascotOffsetYDp.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessLow),
            )
        }
        launch {
            mascotScaleX.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
            )
        }
        launch {
            mascotScaleY.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
            )
        }
        launch {
            arrowsAlpha.animateTo(1f, animationSpec = tween(durationMillis = 460, easing = SmoothOutEasing))
        }
        launch {
            arrowsScale.animateTo(1f, animationSpec = tween(durationMillis = 560, easing = SmoothOutEasing))
        }

        // 2. Wysunięcie napisu "Kaucjomat.GO" spod logo
        delay(240)
        currentStage = WelcomeStage.WORDMARK

        // 3. Zamach maskotki i wyrzut własnej butelki z prawej ręki
        delay(420)
        launch {
            mascotTiltDeg.animateTo(3.5f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
            mascotTiltDeg.animateTo(-4.0f, animationSpec = tween(durationMillis = 160, easing = SmoothOutEasing))
            mascotTiltDeg.animateTo(0f, animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow))
        }
        armAngleDeg.animateTo(18f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
        armAngleDeg.animateTo(-28f, animationSpec = tween(durationMillis = 150, easing = LinearEasing))

        // Wypuszczenie butelki dokładnie w punkcie najwyższego wymachu (-28°)
        bottleInHand.value = false
        launch {
            armAngleDeg.animateTo(-34f, animationSpec = tween(durationMillis = 90, easing = SmoothOutEasing))
            armAngleDeg.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessLow),
            )
        }

        bottleFlightProgress.snapTo(0f)
        bottleFlightProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 660, easing = CubicBezierEasing(0.28f, 0.05f, 0.35f, 1f)),
        )
        bottleVisible.value = false

        // 4. Potwierdzenie przyjęcia butelki w otworze (subtelny puls pierścienia + lekkie skinienie)
        slotPulseActive.value = true
        launch {
            slotPulseProgress.snapTo(0f)
            slotPulseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 500, easing = SmoothOutEasing),
            )
            slotPulseActive.value = false
        }
        launch {
            mascotScaleX.animateTo(1.035f, animationSpec = tween(durationMillis = 110))
            mascotScaleX.animateTo(1f, animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            mascotScaleY.animateTo(0.965f, animationSpec = tween(durationMillis = 110))
            mascotScaleY.animateTo(1f, animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
        }

        // 5. Rozruch obrotu strzałek ekologii po wrzuceniu butelki
        delay(120)
        arrowsSpinning = true

        // 6. Chwila na kręcące się strzałki, potem znika napis i wchodzą opcje logowania
        delay(560)
        if (isAlreadyAuthenticated) {
            currentStage = WelcomeStage.LOGO_ONLY
            delay(420)
            onContinueToApp()
        } else {
            currentStage = WelcomeStage.CHOICE
        }
    }

    LaunchedEffect(arrowsSpinning) {
        if (!arrowsSpinning || isPreview) return@LaunchedEffect
        var startNanos = 0L
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) {
                    startNanos = frameNanos
                    lastNanos = frameNanos
                } else {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000.0).coerceAtMost(0.05)
                    val elapsed = (frameNanos - startNanos) / 1_000_000_000.0
                    lastNanos = frameNanos

                    val angularVelocity = if (skipIntroDelay) {
                        14.0
                    } else {
                        val rampUp = (elapsed / 0.35).coerceIn(0.0, 1.0)
                        val settle = ((elapsed - 0.35) / 0.85).coerceIn(0.0, 1.0)
                        val settleEased = 1.0 - (1.0 - settle).pow(3.0)
                        val peakToSteady = 28.0 + (14.0 - 28.0) * settleEased
                        peakToSteady * (1.0 - (1.0 - rampUp).pow(2.0))
                    }
                    arrowsAngle = ((arrowsAngle + angularVelocity * dt) % 360.0).toFloat()
                }
            }
        }
    }

    val logoSize by animateDpAsState(
        targetValue = when (currentStage) {
            WelcomeStage.LOGO_ONLY, WelcomeStage.WORDMARK -> 228.dp
            WelcomeStage.CHOICE -> 192.dp
            WelcomeStage.EMAIL_FORM -> 144.dp
        },
        animationSpec = tween(durationMillis = 620, easing = SmoothOutEasing),
        label = "welcome_logo_size",
    )

    val backgroundBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF132016),
                MaterialTheme.colorScheme.surface,
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                LogoCream,
                MaterialTheme.colorScheme.surface,
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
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
                arrowsAngle = arrowsAngle,
                arrowsAlpha = arrowsAlpha.value,
                arrowsScale = arrowsScale.value,
                mascotAlpha = mascotAlpha.value,
                mascotOffsetYDp = mascotOffsetYDp.value,
                mascotScaleX = mascotScaleX.value,
                mascotScaleY = mascotScaleY.value,
                mascotTiltDeg = mascotTiltDeg.value,
                armAngleDeg = armAngleDeg.value,
                bottleVisible = bottleVisible.value,
                bottleInHand = bottleInHand.value,
                bottleFlightProgress = bottleFlightProgress.value,
                slotPulseActive = slotPulseActive.value,
                slotPulseProgress = slotPulseProgress.value,
            )

            AnimatedContent(
                targetState = currentStage,
                transitionSpec = {
                    val enter = fadeIn(
                        animationSpec = tween(durationMillis = 480, delayMillis = 80, easing = SmoothOutEasing),
                    ) + slideInVertically(
                        animationSpec = tween(durationMillis = 520, easing = SmoothOutEasing),
                    ) { height ->
                        if (targetState == WelcomeStage.WORDMARK) -height / 4 else height / 8
                    }
                    val exit = fadeOut(
                        animationSpec = tween(durationMillis = 320, easing = SmoothOutEasing),
                    ) + slideOutVertically(
                        animationSpec = tween(durationMillis = 340, easing = SmoothOutEasing),
                    ) { height ->
                        if (initialState == WelcomeStage.WORDMARK) -height / 4 else height / 10
                    }
                    (enter togetherWith exit).using(
                        SizeTransform(
                            clip = false,
                            sizeAnimationSpec = { _, _ ->
                                tween(durationMillis = 620, easing = SmoothOutEasing)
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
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
                                fontSize = 32.sp,
                                letterSpacing = (-0.6).sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    WelcomeStage.CHOICE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp),
                        ) {
                            WelcomeChoiceSection(
                                isSubmitting = isSubmitting,
                                errorMessage = authError,
                                onGoogleSignIn = {
                                    if (isPreview) return@WelcomeChoiceSection
                                    isSubmitting = true
                                    authError = null
                                    scope.launch {
                                        val result = signInWithGoogleCredential(context)
                                        isSubmitting = false
                                        result.onSuccess {
                                            onContinueToApp()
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
                                .padding(top = 16.dp),
                        ) {
                            WelcomeEmailFormSection(
                                isRegisterMode = isRegisterMode,
                                onModeChange = { register ->
                                    authError = null
                                    isRegisterMode = register
                                },
                                displayName = displayName,
                                onDisplayNameChange = { displayName = it },
                                email = email,
                                onEmailChange = { email = it },
                                password = password,
                                onPasswordChange = { password = it },
                                isSubmitting = isSubmitting,
                                errorMessage = authError,
                                onBack = {
                                    authError = null
                                    currentStage = WelcomeStage.CHOICE
                                },
                                onSubmit = {
                                    if (isPreview) return@WelcomeEmailFormSection
                                    isSubmitting = true
                                    authError = null
                                    scope.launch {
                                        val result = if (isRegisterMode) {
                                            AppRepositories.authRepository.signUp(email, password, displayName)
                                        } else {
                                            AppRepositories.authRepository.signIn(email, password)
                                        }
                                        isSubmitting = false
                                        result.onSuccess {
                                            onContinueToApp()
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
private fun AnimatedEcoMascotLogo(
    logoSize: Dp,
    isDarkTheme: Boolean,
    arrowsAngle: Float,
    arrowsAlpha: Float,
    arrowsScale: Float,
    mascotAlpha: Float,
    mascotOffsetYDp: Float,
    mascotScaleX: Float,
    mascotScaleY: Float,
    mascotTiltDeg: Float,
    armAngleDeg: Float,
    bottleVisible: Boolean,
    bottleInHand: Boolean,
    bottleFlightProgress: Float,
    slotPulseActive: Boolean,
    slotPulseProgress: Float,
) {
    val arrowColor = if (isDarkTheme) Color(0xFF88D89D) else LogoArrowGreen
    val density = LocalDensity.current

    Box(
        modifier = Modifier.size(logoSize),
        contentAlignment = Alignment.Center,
    ) {
        if (isDarkTheme) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.84f)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2B4431),
                                Color(0xFF1B2B1F).copy(alpha = 0.45f),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
        }

        // Idealnie symetryczne (3x120°), wektorowe strzałki ekologii na dokładnym okręgu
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
            val strokeWidth = minDim * 0.056f
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            val wing = strokeWidth * 1.45f
            val arrowPath = Path()

            for (segment in 0 until 3) {
                val baseAngle = arrowsAngle + segment * 120f - 142f
                drawArc(
                    color = arrowColor,
                    startAngle = baseAngle,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = arcStroke,
                )

                val baseRad = Math.toRadians((baseAngle + 70f).toDouble())
                val tipRad = Math.toRadians((baseAngle + 94f).toDouble())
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
                arrowPath.close()
                drawPath(path = arrowPath, color = arrowColor)
            }
        }

        // Warstwy maskotki dzielące dokładnie ten sam układ 768x768: korpus, prawa ręka, własna butelka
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

            // 1. Prawa ręka obracająca się w stawie barkowym (za krawędzią korpusu)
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

            // 2. Korpus kaucjomatu (przykrywa styk barku i wyświetla otwór zwrotny)
            Image(
                painter = painterResource(id = R.drawable.kaucjomat_logo_mascot_body),
                contentDescription = "Logo aplikacji Kaucjomat.GO",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            // 3. Impuls potwierdzenia wokół otworu zwrotnego
            if (slotPulseActive) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val holeCenter = Offset(size.width * SLOT_HOLE_X, size.height * SLOT_HOLE_Y)
                    val holeRadius = size.width * 0.055f
                    val pulseScale = 1f + 0.55f * slotPulseProgress
                    val pulseAlpha = (1f - slotPulseProgress) * 0.78f
                    drawCircle(
                        color = SlotMintPulse.copy(alpha = pulseAlpha),
                        radius = holeRadius * 1.25f * pulseScale,
                        center = holeCenter,
                        style = Stroke(width = (2.6f * (1f - 0.45f * slotPulseProgress)).dp.toPx()),
                    )
                }
            }

            // 4. Prawdziwa butelka z ręki maskotki: najpierw porusza się z dłonią, potem leci łukiem do otworu
            if (bottleVisible) {
                val shoulderOffsetX = BOTTLE_REST_X - SHOULDER_X
                val shoulderOffsetY = BOTTLE_REST_Y - SHOULDER_Y

                val armRadAtRelease = Math.toRadians(-28.0)
                val releaseX = (shoulderOffsetX * cos(armRadAtRelease) - shoulderOffsetY * sin(armRadAtRelease)).toFloat() - shoulderOffsetX
                val releaseY = (shoulderOffsetX * sin(armRadAtRelease) + shoulderOffsetY * cos(armRadAtRelease)).toFloat() - shoulderOffsetY

                val targetX = SLOT_HOLE_X - BOTTLE_REST_X
                val targetY = SLOT_HOLE_Y - BOTTLE_REST_Y

                val bottleTxPx: Float
                val bottleTyPx: Float
                val bottleRotDeg: Float
                val bottleScaleVal: Float
                val bottleAlphaVal: Float

                if (bottleInHand) {
                    val rad = Math.toRadians(armAngleDeg.toDouble())
                    val handDx = (shoulderOffsetX * cos(rad) - shoulderOffsetY * sin(rad)).toFloat() - shoulderOffsetX
                    val handDy = (shoulderOffsetX * sin(rad) + shoulderOffsetY * cos(rad)).toFloat() - shoulderOffsetY
                    bottleTxPx = handDx * layerPx
                    bottleTyPx = handDy * layerPx
                    bottleRotDeg = armAngleDeg
                    bottleScaleVal = 1f
                    bottleAlphaVal = 1f
                } else {
                    val t = bottleFlightProgress
                    val oneMinusT = 1f - t
                    // Punkt szczytowy łuku ponad głową maskotki (wewnątrz strzałek)
                    val apexX = (releaseX + targetX) * 0.45f
                    val apexY = -0.44f

                    val normX = oneMinusT * oneMinusT * releaseX + 2f * oneMinusT * t * apexX + t * t * targetX
                    val normY = oneMinusT * oneMinusT * releaseY + 2f * oneMinusT * t * apexY + t * t * targetY

                    bottleTxPx = normX * layerPx
                    bottleTyPx = normY * layerPx
                    bottleRotDeg = -28f - 178f * t
                    bottleScaleVal = when {
                        t < 0.35f -> 1f + 0.14f * (t / 0.35f)
                        t < 0.68f -> 1.14f - 0.16f * ((t - 0.35f) / 0.33f)
                        else -> 0.98f * (1f - 0.72f * ((t - 0.68f) / 0.32f))
                    }
                    bottleAlphaVal = if (t < 0.72f) 1f else (1f - (t - 0.72f) / 0.28f).coerceIn(0f, 1f)
                }

                Image(
                    painter = painterResource(id = R.drawable.kaucjomat_logo_bottle),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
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
private fun WelcomeChoiceSection(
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
        Text(
            text = "Znajduj kaucjomaty w pobliżu, dodawaj opinie i zgłaszaj nowe punkty na mapę.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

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
                .height(54.dp),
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

        Spacer(modifier = Modifier.height(14.dp))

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

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onCreateEmailAccount,
            enabled = !isSubmitting,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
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

        Spacer(modifier = Modifier.height(14.dp))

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
    isSubmitting: Boolean,
    errorMessage: String?,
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
                isSubmitting = isSubmitting,
                errorMessage = errorMessage,
            )

            Button(
                onClick = onSubmit,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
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
