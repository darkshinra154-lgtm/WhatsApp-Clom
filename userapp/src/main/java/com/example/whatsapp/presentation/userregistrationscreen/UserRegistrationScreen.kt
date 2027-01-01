package com.example.whatsapp.presentation.userregistrationscreen

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.whatsapp.R
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.AuthState
import com.example.whatsapp.presentation.viewmodels.PhoneAuthViewModel
import com.example.whatsapp.ui.theme.WhatsAppDarkGreen

private enum class AuthMethod {
    EMAIL,
    PHONE
}

private data class CountryDialCode(
    val name: String,
    val code: String
)

private val supportedCountries = listOf(
    CountryDialCode("Saudi Arabia", "+966"),
    CountryDialCode("Egypt", "+20"),
    CountryDialCode("UAE", "+971"),
    CountryDialCode("Jordan", "+962"),
    CountryDialCode("Morocco", "+212"),
    CountryDialCode("Pakistan", "+92"),
    CountryDialCode("India", "+91"),
    CountryDialCode("Bangladesh", "+880"),
    CountryDialCode("United States", "+1"),
    CountryDialCode("United Kingdom", "+44")
)

@Composable
fun PreviewUserRegistrationScreen() {
    UserRegistrationScreen(navController = rememberNavController())
}

@Composable
fun UserRegistrationScreen(
    navController: NavHostController,
    phoneAuthViewModel: PhoneAuthViewModel = hiltViewModel()
) {
    val state by phoneAuthViewModel.authState.collectAsState()
    val context = LocalContext.current
    val activity = LocalActivity.current as? Activity

    var selectedMethod by remember { mutableStateOf(AuthMethod.EMAIL) }
    var isSignUpMode by remember { mutableStateOf(true) }

    // Email state
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    // Phone state (optional)
    var otp by remember { mutableStateOf("") }
    var countryMenuExpanded by remember { mutableStateOf(false) }
    var selectedCountry by remember { mutableStateOf(supportedCountries.first()) }
    var countryCode by remember { mutableStateOf(supportedCountries.first().code) }
    var phoneNumber by remember { mutableStateOf("") }

    var feedbackError by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf<String?>(null) }

    val isLoading = state is AuthState.Loading
    val isCodeSent = state is AuthState.CodeSent

    LaunchedEffect(state) {
        when (val current = state) {
            is AuthState.Error -> {
                feedbackError = current.message
                feedbackSuccess = null
                phoneAuthViewModel.resetAuthState()
            }
            is AuthState.PasswordResetSent -> {
                feedbackError = null
                feedbackSuccess = "Password reset link sent to ${current.email}."
                phoneAuthViewModel.resetAuthState()
            }
            is AuthState.Success -> {
                feedbackError = null
                phoneAuthViewModel.resetAuthState()
                val destination = if (current.isNewUser) {
                    Routes.UserProfileSetScreen.route
                } else {
                    Routes.HomeScreen.route
                }
                navController.navigate(destination) {
                    popUpTo(Routes.UserRegistrationScreen.route) { inclusive = true }
                }
            }
            is AuthState.GuestSuccess -> {
                feedbackError = null
                phoneAuthViewModel.resetAuthState()
                navController.navigate(Routes.HomeScreen.route) {
                    popUpTo(Routes.UserRegistrationScreen.route) { inclusive = true }
                }
            }
            else -> Unit
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            colorScheme.primary.copy(alpha = 0.08f),
            colorScheme.background,
            colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Brand header
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.whatsapp_icon),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Method Selector: Email vs Optional Phone
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, colorScheme.onSurface.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthMethodTab(
                        label = stringResource(R.string.auth_tab_email),
                        icon = Icons.Outlined.Email,
                        selected = selectedMethod == AuthMethod.EMAIL,
                        enabled = !isLoading,
                        onClick = {
                            selectedMethod = AuthMethod.EMAIL
                            feedbackError = null
                            feedbackSuccess = null
                            if (state is AuthState.CodeSent) phoneAuthViewModel.resetAuthState()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tab_email")
                    )
                    AuthMethodTab(
                        label = stringResource(R.string.auth_tab_phone),
                        icon = Icons.Outlined.Phone,
                        selected = selectedMethod == AuthMethod.PHONE,
                        enabled = !isLoading,
                        onClick = {
                            selectedMethod = AuthMethod.PHONE
                            feedbackError = null
                            feedbackSuccess = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tab_phone")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Feedback Banner (error / password reset confirmation)
            AnimatedVisibility(visible = feedbackError != null) {
                FeedbackBanner(
                    message = feedbackError.orEmpty(),
                    isError = true
                )
            }
            AnimatedVisibility(visible = feedbackSuccess != null) {
                FeedbackBanner(
                    message = feedbackSuccess.orEmpty(),
                    isError = false
                )
            }

            // Main Form Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, colorScheme.onSurface.copy(alpha = 0.07f))
            ) {
                AnimatedContent(
                    targetState = selectedMethod,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_method_content"
                ) { method ->
                    when (method) {
                        AuthMethod.EMAIL -> {
                            EmailAuthSection(
                                email = email,
                                onEmailChange = {
                                    email = it
                                    feedbackError = null
                                },
                                password = password,
                                onPasswordChange = {
                                    password = it
                                    feedbackError = null
                                },
                                confirmPassword = confirmPassword,
                                onConfirmPasswordChange = {
                                    confirmPassword = it
                                    feedbackError = null
                                },
                                passwordVisible = passwordVisible,
                                onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                                confirmPasswordVisible = confirmPasswordVisible,
                                onToggleConfirmPasswordVisible = {
                                    confirmPasswordVisible = !confirmPasswordVisible
                                },
                                isSignUpMode = isSignUpMode,
                                onToggleMode = { signUp ->
                                    isSignUpMode = signUp
                                    feedbackError = null
                                    feedbackSuccess = null
                                },
                                isLoading = isLoading,
                                onSubmit = {
                                    feedbackError = null
                                    feedbackSuccess = null
                                    if (isSignUpMode) {
                                        phoneAuthViewModel.signUpWithEmail(
                                            email = email,
                                            password = password,
                                            confirmPassword = confirmPassword,
                                            context = context
                                        )
                                    } else {
                                        phoneAuthViewModel.signInWithEmail(
                                            email = email,
                                            password = password,
                                            context = context
                                        )
                                    }
                                },
                                onForgotPassword = {
                                    feedbackError = null
                                    feedbackSuccess = null
                                    phoneAuthViewModel.sendPasswordResetEmail(email)
                                }
                            )
                        }

                        AuthMethod.PHONE -> {
                            PhoneAuthSection(
                                selectedCountry = selectedCountry,
                                countryMenuExpanded = countryMenuExpanded,
                                onCountryMenuExpandedChange = { countryMenuExpanded = it },
                                onCountrySelected = { country ->
                                    selectedCountry = country
                                    countryCode = country.code
                                    countryMenuExpanded = false
                                },
                                countryCode = countryCode,
                                onCountryCodeChange = { countryCode = it },
                                phoneNumber = phoneNumber,
                                onPhoneNumberChange = {
                                    phoneNumber = it
                                    feedbackError = null
                                },
                                otp = otp,
                                onOtpChange = {
                                    otp = it
                                    feedbackError = null
                                },
                                isLoading = isLoading,
                                isCodeSent = isCodeSent,
                                onSendOtp = {
                                    feedbackError = null
                                    val digits = phoneNumber.trim()
                                    when {
                                        digits.isEmpty() -> {
                                            feedbackError = "Please enter a phone number."
                                        }
                                        activity == null -> {
                                            feedbackError = "Unable to start phone verification on this screen."
                                        }
                                        else -> {
                                            val normalizedCode = if (countryCode.startsWith("+")) {
                                                countryCode.trim()
                                            } else {
                                                "+${countryCode.trim()}"
                                            }
                                            phoneAuthViewModel.sendVerificationCode(
                                                "$normalizedCode$digits",
                                                activity
                                            )
                                        }
                                    }
                                },
                                onVerifyOtp = {
                                    feedbackError = null
                                    if (otp.trim().isEmpty()) {
                                        feedbackError = "Please enter the OTP code."
                                    } else {
                                        phoneAuthViewModel.verifyCode(otp.trim(), context)
                                    }
                                },
                                onChangeNumber = {
                                    otp = ""
                                    feedbackError = null
                                    phoneAuthViewModel.resetAuthState()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // OR Divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = colorScheme.onSurface.copy(alpha = 0.12f)
                )
                Text(
                    text = stringResource(R.string.auth_or_divider),
                    modifier = Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = colorScheme.onSurface.copy(alpha = 0.12f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Continue as Guest (skip phone & email)
            OutlinedButton(
                onClick = { phoneAuthViewModel.continueAsGuest(context) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("continue_guest_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.auth_continue_guest),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.auth_guest_note),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuthMethodTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colorScheme.surface else colorScheme.surfaceVariant,
        tonalElevation = if (selected) 2.dp else 0.dp,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeedbackBanner(
    message: String,
    isError: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isError) {
        colorScheme.errorContainer
    } else {
        colorScheme.primary.copy(alpha = 0.14f)
    }
    val contentColor = if (isError) {
        colorScheme.onErrorContainer
    } else {
        WhatsAppDarkGreen
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor
            )
        }
    }
}

@Composable
private fun EmailAuthSection(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    confirmPasswordVisible: Boolean,
    onToggleConfirmPasswordVisible: () -> Unit,
    isSignUpMode: Boolean,
    onToggleMode: (Boolean) -> Unit,
    isLoading: Boolean,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colorScheme.primary,
        focusedLabelColor = colorScheme.primary,
        cursorColor = colorScheme.primary
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        // Sign Up / Sign In toggle row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModeChip(
                label = stringResource(R.string.auth_mode_sign_up),
                selected = isSignUpMode,
                onClick = { onToggleMode(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_sign_up_button")
            )
            ModeChip(
                label = stringResource(R.string.auth_mode_sign_in),
                selected = !isSignUpMode,
                onClick = { onToggleMode(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_sign_in_button")
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.auth_email_label)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Email,
                    contentDescription = null
                )
            },
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            colors = textFieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("email_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.auth_password_label)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null
                )
            },
            trailingIcon = {
                IconButton(onClick = onTogglePasswordVisible) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = if (isSignUpMode) ImeAction.Next else ImeAction.Done
            ),
            colors = textFieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("password_input")
        )

        AnimatedVisibility(visible = isSignUpMode) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    label = { Text(stringResource(R.string.auth_confirm_password_label)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = onToggleConfirmPasswordVisible) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = if (confirmPasswordVisible) {
                                    "Hide confirm password"
                                } else {
                                    "Show confirm password"
                                }
                            )
                        }
                    },
                    visualTransformation = if (confirmPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_password_input")
                )
            }
        }

        AnimatedVisibility(visible = !isSignUpMode) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                TextButton(
                    onClick = onForgotPassword,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("forgot_password_button")
                ) {
                    Text(
                        text = stringResource(R.string.auth_forgot_password),
                        color = colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isSignUpMode) 20.dp else 8.dp))

        Button(
            onClick = onSubmit,
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("email_auth_submit_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.onPrimary
                )
            } else {
                Text(
                    text = stringResource(
                        if (isSignUpMode) R.string.auth_mode_sign_up else R.string.auth_mode_sign_in
                    ),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colorScheme.primary.copy(alpha = 0.14f) else colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.12f)
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PhoneAuthSection(
    selectedCountry: CountryDialCode,
    countryMenuExpanded: Boolean,
    onCountryMenuExpandedChange: (Boolean) -> Unit,
    onCountrySelected: (CountryDialCode) -> Unit,
    countryCode: String,
    onCountryCodeChange: (String) -> Unit,
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    otp: String,
    onOtpChange: (String) -> Unit,
    isLoading: Boolean,
    isCodeSent: Boolean,
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onChangeNumber: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colorScheme.primary,
        focusedLabelColor = colorScheme.primary,
        cursorColor = colorScheme.primary
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.auth_phone_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (!isCodeSent) {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onCountryMenuExpandedChange(true) },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("country_selector_button")
                ) {
                    Text(
                        text = "${selectedCountry.name} (${selectedCountry.code})",
                        color = colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select country",
                        tint = colorScheme.primary
                    )
                }

                DropdownMenu(
                    expanded = countryMenuExpanded,
                    onDismissRequest = { onCountryMenuExpandedChange(false) }
                ) {
                    supportedCountries.forEach { country ->
                        DropdownMenuItem(
                            text = { Text("${country.name} (${country.code})") },
                            onClick = { onCountrySelected(country) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = countryCode,
                    onValueChange = onCountryCodeChange,
                    label = { Text(stringResource(R.string.auth_country_code_label)) },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(92.dp)
                        .testTag("country_code_input")
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = onPhoneNumberChange,
                    label = { Text(stringResource(R.string.auth_phone_number_label)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("phone_number_input")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onSendOtp,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("send_otp_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = stringResource(R.string.auth_send_otp),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onPrimary
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.auth_enter_otp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = otp,
                onValueChange = onOtpChange,
                label = { Text("OTP") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Sms,
                        contentDescription = null
                    )
                },
                singleLine = true,
                enabled = !isLoading,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                colors = textFieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("otp_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onVerifyOtp,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("verify_otp_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = stringResource(R.string.auth_verify_otp),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            TextButton(
                onClick = onChangeNumber,
                enabled = !isLoading,
                modifier = Modifier.testTag("change_number_button")
            ) {
                Text(
                    text = stringResource(R.string.auth_change_number),
                    color = colorScheme.primary
                )
            }
        }
    }
}
