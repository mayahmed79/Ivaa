package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.localization.AppLanguage
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IvaaSplashScreen(onFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.92f) }

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)) }
        launch { scale.animateTo(1f, animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)) }
        delay(1500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(alpha.value)
                .scale(scale.value)
        ) {
            IvaaLogoFull(monogramSize = 136.dp, showTagline = true)
        }
    }
}

/**
 * Main Customer-Focused Login Screen.
 * - No visible Admin Portal button on this screen.
 * - Top-left Settings icon opens the Settings page (where Admin Portal sits at the bottom after scrolling).
 * - Validates Full Name + Country Code (+91 default) + Mobile Number and prevents duplicate customer profiles.
 */
@Composable
fun CustomerLoginScreen(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onOpenSettings: () -> Unit,
    onCustomerAuthenticated: (CustomerLoginOutcome) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf(IvaaServiceCatalog.countryCodes.first()) }
    var mobileNumber by remember { mutableStateOf("") }
    var showCountryDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var generalError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Settings icon (top-left) + Language pill (top-right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = PureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("login_settings_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = DeepCharcoal,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == currentLanguage
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) ChampagneGoldSoft else PureWhite,
                                border = if (selected) BorderStroke(1.dp, ChampagneGold) else null,
                                onClick = { onLanguageSelected(lang) },
                                modifier = Modifier.testTag("welcome_lang_${lang.code}")
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.ENGLISH) "EN" else "தமிழ்",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DeepCharcoal else SecondaryGray,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Redesigned IVAA Luxury Architectural Brand Lockup
            IvaaLogoFull(monogramSize = 112.dp, showTagline = true)

            Spacer(modifier = Modifier.height(26.dp))

            // Customer Login Card
            IvaaCard(containerColor = PureWhite) {
                Text(
                    text = "Welcome Home",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepCharcoal
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sign in with your name and mobile number to explore services, request quotes, and follow your IVAA project.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryGray
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (generalError != null) {
                    IvaaErrorBanner(message = generalError!!, onDismiss = { generalError = null })
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Full Name Input
                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        nameError = null
                        generalError = null
                    },
                    label = { Text("Full Name") },
                    placeholder = { Text("Enter your full name", color = MutedStone) },
                    leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg, color = TerracottaError) } },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_fullname_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Country Code + Mobile Number Row
                Text(
                    text = "Mobile Number",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryGray
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        onClick = { if (!isSubmitting) showCountryDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = WarmIvory,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("country_code_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = selectedCountry.code,
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepCharcoal
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Select country code",
                                tint = ChampagneGoldDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(15)
                            mobileNumber = digits
                            phoneError = null
                            generalError = null
                        },
                        placeholder = {
                            Text(
                                if (selectedCountry.code == "+91") "10-digit mobile number" else "Mobile number",
                                color = MutedStone
                            )
                        },
                        isError = phoneError != null,
                        supportingText = phoneError?.let { msg -> { Text(msg, color = TerracottaError) } },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = ivaaTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_mobile_input")
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Clear, high-contrast Continue CTA
                IvaaGoldButton(
                    text = if (isSubmitting) "Entering Studio..." else "Continue",
                    loading = isSubmitting,
                    onClick = {
                        val trimmedName = fullName.trim()
                        val digits = mobileNumber.filter { it.isDigit() }
                        var valid = true

                        if (trimmedName.length < 2) {
                            nameError = "Please enter your full name (at least 2 characters)."
                            valid = false
                        }
                        if (digits.length !in selectedCountry.expectedDigits) {
                            phoneError = if (selectedCountry.expectedDigits.first == selectedCountry.expectedDigits.last) {
                                "Please enter a valid ${selectedCountry.expectedDigits.first}-digit mobile number."
                            } else {
                                "Enter ${selectedCountry.expectedDigits.first}–${selectedCountry.expectedDigits.last} digits."
                            }
                            valid = false
                        }
                        if (!valid) return@IvaaGoldButton

                        isSubmitting = true
                        generalError = null
                        scope.launch {
                            val dao = IvaaLocalDatabase.getInstance(context.applicationContext).recordDao()
                            val res = CustomerAuthRepository.loginOrRegisterCustomer(
                                context = context.applicationContext,
                                dao = dao,
                                fullName = trimmedName,
                                countryCode = selectedCountry.code,
                                mobileNumber = digits
                            )
                            isSubmitting = false
                            res.onSuccess { outcome ->
                                onCustomerAuthenticated(outcome)
                            }.onFailure { err ->
                                generalError = err.localizedMessage ?: "Unable to continue right now. Please try again."
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_login_continue_btn")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = ChampagneGoldDark,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Returning clients are recognized automatically by mobile number.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryGray,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showCountryDialog) {
        AlertDialog(
            onDismissRequest = { showCountryDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text("Select Country Code", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    IvaaServiceCatalog.countryCodes.forEach { option ->
                        val isSelected = option.code == selectedCountry.code
                        Surface(
                            onClick = {
                                selectedCountry = option
                                phoneError = null
                                showCountryDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) ChampagneGoldSoft else PureWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.country,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = DeepCharcoal
                                )
                                Text(
                                    text = option.code,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGoldDark
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryDialog = false }) {
                    Text("Close", color = ChampagneGoldDark)
                }
            }
        )
    }
}

/**
 * Dedicated Secure Admin Login Screen.
 * Reached ONLY via Settings -> scroll to bottom -> Admin Portal.
 * Uses existing salted PBKDF2-HMAC-SHA256 AdminAuthManager (no plaintext passwords).
 */
@Composable
fun AdminLoginScreen(
    onBack: () -> Unit,
    onAdminAuthenticated: (LocalSession) -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()

    var adminName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = PureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_login_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to Settings",
                            tint = DeepCharcoal
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Admin Portal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepCharcoal
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
            IvaaLogoFull(monogramSize = 96.dp, showTagline = false)
            Spacer(modifier = Modifier.height(24.dp))

            IvaaCard(containerColor = PureWhite) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = ChampagneGoldDark)
                    Text(
                        text = "Authorized Studio Sign-In",
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepCharcoal
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sign in with your authorized IVAA administrator credentials to manage projects, clients, billing, and real-time customer alerts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryGray
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (errorText != null) {
                    IvaaErrorBanner(message = errorText!!, onDismiss = { errorText = null })
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = adminName,
                    onValueChange = { adminName = it; errorText = null },
                    label = { Text("Administrator Name") },
                    leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                    singleLine = true,
                    enabled = !verifying,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_login_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorText = null },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    singleLine = true,
                    enabled = !verifying,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_login_password_input")
                )

                Spacer(modifier = Modifier.height(20.dp))

                IvaaPrimaryButton(
                    text = if (verifying) "Verifying Credentials..." else "Sign In to Admin Portal",
                    loading = verifying,
                    enabled = adminName.isNotBlank() && password.isNotEmpty(),
                    onClick = {
                        errorText = null
                        verifying = true
                        scope.launch {
                            when (val result = AdminAuthManager.authenticate(adminName, password)) {
                                is AdminAuthResult.Success -> {
                                    verifying = false
                                    password = ""
                                    onAdminAuthenticated(result.session)
                                }
                                is AdminAuthResult.InvalidCredentials -> {
                                    verifying = false
                                    errorText = "Invalid administrator name or password. (${result.remainingAttempts} attempt(s) remaining)"
                                }
                                is AdminAuthResult.LockedOut -> {
                                    verifying = false
                                    errorText = "Too many failed attempts. Please wait ${result.secondsRemaining}s."
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_login_submit_btn")
                )
            }
        }
    }
}

@Composable
fun IvaaPendingApprovalScreen(
    profile: UserProfile,
    isRejected: Boolean,
    onSignOut: () -> Unit
) {
    val s = LocalIvaaStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IvaaLogoFull(monogramSize = 96.dp, showTagline = false)
            Spacer(modifier = Modifier.height(28.dp))
            IvaaCard(containerColor = PureWhite) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HourglassTop,
                        contentDescription = "Approval status",
                        tint = if (isRejected) TerracottaError else ChampagneGoldDark,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        if (isRejected) s.rejectedTitle else s.pendingApprovalTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepCharcoal
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (isRejected) s.rejectedBody else s.pendingApprovalBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryGray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    IvaaSecondaryButton(
                        text = "Back to Login",
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
