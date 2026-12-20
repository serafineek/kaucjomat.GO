package com.kaucjomat.go.ui.components

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.BuildConfig
import com.kaucjomat.go.data.remote.GoogleSignInHelper
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.ui.util.LegalLinks
import kotlinx.coroutines.launch

/**
 * Waliduje hasło i pole „Powtórz hasło” podczas zakładania konta.
 * Zwraca komunikat błędu po polsku lub `null`, gdy pola są poprawne.
 */
fun validateRegistrationPasswords(
    password: String,
    confirmPassword: String,
): String? = when {
    password.length < 6 -> "Hasło musi mieć co najmniej 6 znaków."
    confirmPassword.isEmpty() -> "Powtórz hasło, aby wykluczyć literówkę."
    password != confirmPassword -> "Hasła nie są takie same."
    else -> null
}

/**
 * Wyświetla Snackbar informujący o wymaganym logowaniu z bezpośrednią akcją otwarcia okna logowania.
 */
suspend fun showLoginPromptSnackbar(
    snackbarHostState: SnackbarHostState,
    message: String,
    onOpenLogin: () -> Unit,
) {
    val result = snackbarHostState.showSnackbar(
        message = message,
        actionLabel = "Zaloguj",
        duration = SnackbarDuration.Short,
    )
    if (result == SnackbarResult.ActionPerformed) {
        onOpenLogin()
    }
}

/**
 * Pobiera token Google z Credential Manager i przekazuje go do repozytorium autoryzacji.
 */
suspend fun signInWithGoogleCredential(context: Context): Result<UserSession> =
    GoogleSignInHelper.requestGoogleIdToken(context).fold(
        onSuccess = { payload ->
            AppRepositories.authRepository.signInWithGoogle(
                idToken = payload.idToken,
                rawNonce = payload.rawNonce,
                emailHint = payload.email,
                displayNameHint = payload.displayName,
            )
        },
        onFailure = { err -> Result.failure(err) },
    )

/**
 * Podłączony do repozytorium autoryzacji dialog logowania i rejestracji użytkownika.
 */
@Composable
fun ConnectedAuthDialog(
    onDismiss: () -> Unit,
    onAuthenticated: () -> Unit = onDismiss,
    showGoogleOption: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    fun submitAuth(fallbackError: String, action: suspend () -> Result<UserSession>) {
        isSubmitting = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            val result = action()
            isSubmitting = false
            result.onSuccess { newSession ->
                if (newSession.isAuthenticated) {
                    onAuthenticated()
                } else {
                    infoMessage = "Sprawdź skrzynkę e-mail (również Spam) i potwierdź konto, a następnie zaloguj się."
                }
            }.onFailure { err ->
                errorMessage = err.message ?: fallbackError
            }
        }
    }

    val effectiveShowGoogle = showGoogleOption && (GoogleSignInHelper.isConfigured || BuildConfig.DEBUG)
    AuthDialog(
        isSubmitting = isSubmitting,
        errorMessage = errorMessage,
        infoMessage = infoMessage,
        showGoogleOption = effectiveShowGoogle,
        onDismiss = onDismiss,
        onSignIn = { email, password ->
            submitAuth("Błąd logowania") {
                AppRepositories.authRepository.signIn(email, password)
            }
        },
        onSignUp = { email, password, displayName ->
            submitAuth("Błąd rejestracji") {
                AppRepositories.authRepository.signUp(email, password, displayName)
            }
        },
        onResetPassword = { email ->
            isSubmitting = true
            errorMessage = null
            infoMessage = null
            scope.launch {
                val res = AppRepositories.authRepository.resetPassword(email)
                isSubmitting = false
                res.onSuccess {
                    infoMessage = "Wysłaliśmy link do zresetowania hasła na adres ${email.trim()} - sprawdź skrzynkę (także Spam)."
                }.onFailure { err ->
                    errorMessage = err.message ?: "Nie udało się wysłać linku resetu hasła."
                }
            }
        },
        onGoogleSignIn = {
            submitAuth("Błąd logowania przez Google") {
                signInWithGoogleCredential(context)
            }
        },
    )
}

/**
 * Dialog M3 logowania oraz rejestracji konta użytkownika w Supabase Auth.
 */
@Composable
fun AuthDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (email: String, password: String, displayName: String) -> Unit,
    onGoogleSignIn: () -> Unit = {},
    onResetPassword: ((email: String) -> Unit)? = null,
    infoMessage: String? = null,
    showGoogleOption: Boolean = true,
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var acceptedLegal by remember { mutableStateOf(false) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = if (isRegisterMode) "Załóż konto" else "Zaloguj się",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (showGoogleOption) {
                    OutlinedButton(
                        onClick = onGoogleSignIn,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        GoogleBadgeIcon(modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kontynuuj z Google")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = "lub e-mailem",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }
                }

                EmailAuthFormSection(
                    isRegisterMode = isRegisterMode,
                    onModeChange = {
                        isRegisterMode = it
                        confirmPassword = ""
                        localValidationError = null
                    },
                    displayName = displayName,
                    onDisplayNameChange = { displayName = it },
                    email = email,
                    onEmailChange = { email = it },
                    password = password,
                    onPasswordChange = {
                        password = it
                        if (localValidationError != null) localValidationError = null
                    },
                    confirmPassword = confirmPassword,
                    onConfirmPasswordChange = {
                        confirmPassword = it
                        if (localValidationError != null) localValidationError = null
                    },
                    acceptedLegal = acceptedLegal,
                    onAcceptedLegalChange = {
                        acceptedLegal = it
                        if (it) localValidationError = null
                    },
                    isSubmitting = isSubmitting,
                    errorMessage = localValidationError ?: errorMessage,
                    infoMessage = infoMessage,
                    onResetPassword = if (onResetPassword != null) {
                        {
                            localValidationError = null
                            onResetPassword(email)
                        }
                    } else null,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isRegisterMode) {
                        val pwdError = validateRegistrationPasswords(password, confirmPassword)
                        if (pwdError != null) {
                            localValidationError = pwdError
                            return@Button
                        }
                        if (!acceptedLegal) {
                            localValidationError = "Zaakceptuj Regulamin i Politykę prywatności, aby założyć konto."
                            return@Button
                        }
                        localValidationError = null
                        onSignUp(email, password, displayName)
                    } else {
                        localValidationError = null
                        onSignIn(email, password)
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(999.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Przetwarzanie...")
                } else {
                    Text(if (isRegisterMode) "Zarejestruj" else "Zaloguj")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
            ) {
                Text("Anuluj")
            }
        },
    )
}

/**
 * Współdzielona sekcja pól formularza logowania lub zakładania konta e-mail.
 */
@Composable
fun EmailAuthFormSection(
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
    modifier: Modifier = Modifier,
    confirmPassword: String = "",
    onConfirmPasswordChange: ((String) -> Unit)? = null,
    infoMessage: String? = null,
    onResetPassword: (() -> Unit)? = null,
    acceptedLegal: Boolean = true,
    onAcceptedLegalChange: ((Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    val showConfirmMismatch = isRegisterMode &&
        onConfirmPasswordChange != null &&
        confirmPassword.isNotEmpty() &&
        confirmPassword != password

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !isRegisterMode,
                onClick = { onModeChange(false) },
                enabled = !isSubmitting,
                label = { Text("Logowanie") },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = isRegisterMode,
                onClick = { onModeChange(true) },
                enabled = !isSubmitting,
                label = { Text("Załóż konto") },
                modifier = Modifier.weight(1f),
            )
        }

        if (isRegisterMode) {
            OutlinedTextField(
                value = displayName,
                onValueChange = onDisplayNameChange,
                enabled = !isSubmitting,
                singleLine = true,
                label = { Text("Imię lub nazwa") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            enabled = !isSubmitting,
            singleLine = true,
            label = { Text("Adres e-mail") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            enabled = !isSubmitting,
            singleLine = true,
            label = { Text("Hasło (min. 6 znaków)") },
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    enabled = !isSubmitting,
                ) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = if (passwordVisible) "Ukryj hasło" else "Pokaż hasło",
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (isRegisterMode && onConfirmPasswordChange != null) {
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = onConfirmPasswordChange,
                enabled = !isSubmitting,
                singleLine = true,
                isError = showConfirmMismatch,
                label = { Text("Powtórz hasło") },
                supportingText = if (showConfirmMismatch) {
                    { Text("Hasła nie są takie same") }
                } else {
                    null
                },
                visualTransformation = if (confirmPasswordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(
                        onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                        enabled = !isSubmitting,
                    ) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (confirmPasswordVisible) "Ukryj hasło" else "Pokaż hasło",
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!isRegisterMode && onResetPassword != null) {
            Text(
                text = "Nie pamiętam hasła",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable(enabled = !isSubmitting) { onResetPassword() }
                    .padding(vertical = 2.dp),
            )
        }

        if (isRegisterMode && onAcceptedLegalChange != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = acceptedLegal,
                    onCheckedChange = onAcceptedLegalChange,
                    enabled = !isSubmitting,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Akceptuję zasady korzystania z aplikacji:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Regulamin",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(enabled = !isSubmitting) {
                                LegalLinks.openUrl(context, LegalLinks.TERMS_OF_SERVICE_URL)
                            },
                        )
                        Text(
                            text = "Polityka prywatności",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(enabled = !isSubmitting) {
                                LegalLinks.openUrl(context, LegalLinks.PRIVACY_POLICY_URL)
                            },
                        )
                    }
                }
            }
        }

        if (!infoMessage.isNullOrBlank()) {
            Text(
                text = infoMessage,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * Wielokolorowa ikona znaku Google rysowana wektorowo na Canvas.
 */
@Composable
fun GoogleBadgeIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        drawCircle(color = Color.White, radius = radius)

        val strokeWidth = size.minDimension * 0.17f
        val inset = strokeWidth * 1.45f
        val arcTopLeft = Offset(inset, inset)
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 135f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = stroke,
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width - inset * 0.7f, size.height * 0.5f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}
