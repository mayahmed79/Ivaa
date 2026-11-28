package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.data.AdminAuthManager
import com.example.data.AdminAuthResult
import com.example.data.LocalSession
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.localization.AppLanguage
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.IvaaCard
import com.example.ui.components.IvaaErrorBanner
import com.example.ui.components.IvaaLogoFull
import com.example.ui.components.IvaaLogoHorizontal
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IvaaSplashScreen(onFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(durationMillis = 850))
        delay(900)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        IvaaLogoFull(
            monogramSize = 148.dp,
            showTagline = true,
            modifier = Modifier.alpha(alpha.value)
        )
    }
}

@Composable
fun IvaaWelcomePortalScreen(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onEnterSession: (LocalSession) -> Unit
) {
    val s = LocalIvaaStrings.current
    val scope = rememberCoroutineScope()
    var showAdminLoginDialog by remember { mutableStateOf(false) }
    var showCustomerDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle top language switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarmIvory,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == currentLanguage
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) PureWhite else WarmIvory,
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

            Spacer(modifier = Modifier.height(28.dp))
            IvaaLogoFull(monogramSize = 116.dp, showTagline = true)
            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = s.welcomeHeadline,
                style = MaterialTheme.typography.headlineLarge,
                color = DeepCharcoal,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = s.welcomeBody,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                PortalEntryCard(
                    title = "Admin Portal",
                    subtitle = "Password-protected studio dashboard, projects, customers, billing & PDFs",
                    icon = Icons.Outlined.AdminPanelSettings,
                    highlighted = true,
                    onClick = { showAdminLoginDialog = true },
                    modifier = Modifier.testTag("enter_admin_portal_btn")
                )

                PortalEntryCard(
                    title = "Customer Portal",
                    subtitle = "Explore services, request quotes, book consultations & track live progress",
                    icon = Icons.Outlined.PersonOutline,
                    highlighted = false,
                    onClick = { showCustomerDialog = true },
                    modifier = Modifier.testTag("enter_customer_portal_btn")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Admin access requires authorized administrator credentials.",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryGray,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showAdminLoginDialog) {
        var adminName by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var showPassword by remember { mutableStateOf(false) }
        var verifying by remember { mutableStateOf(false) }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!verifying) showAdminLoginDialog = false },
            containerColor = PureWhite,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = "Admin Login", tint = ChampagneGoldDark)
                    Text("Admin Sign-In", style = MaterialTheme.typography.headlineSmall)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your IVAA administrator name and password.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                    if (errorText != null) {
                        IvaaErrorBanner(message = errorText!!, onDismiss = { errorText = null })
                    }
                    OutlinedTextField(
                        value = adminName,
                        onValueChange = { adminName = it; errorText = null },
                        label = { Text("Admin Name") },
                        singleLine = true,
                        enabled = !verifying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_name_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorText = null },
                        label = { Text("Password") },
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !verifying && adminName.isNotBlank() && password.isNotEmpty(),
                    onClick = {
                        errorText = null
                        verifying = true
                        scope.launch {
                            when (val result = AdminAuthManager.authenticate(adminName, password)) {
                                is AdminAuthResult.Success -> {
                                    verifying = false
                                    password = ""
                                    showAdminLoginDialog = false
                                    onEnterSession(result.session)
                                }
                                is AdminAuthResult.InvalidCredentials -> {
                                    verifying = false
                                    errorText = "Invalid administrator name or password."
                                }
                                is AdminAuthResult.LockedOut -> {
                                    verifying = false
                                    errorText = "Too many attempts. Try again in ${result.secondsRemaining}s."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite),
                    modifier = Modifier.testTag("admin_login_submit_btn")
                ) {
                    if (verifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ChampagneGold,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Sign In")
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !verifying, onClick = { showAdminLoginDialog = false }) {
                    Text(s.cancel)
                }
            }
        )
    }

    if (showCustomerDialog) {
        var name by remember { mutableStateOf("IVAA Client") }
        var phone by remember { mutableStateOf("+91 98400 30000") }
        AlertDialog(
            onDismissRequest = { showCustomerDialog = false },
            containerColor = PureWhite,
            title = { Text("Enter Customer Portal", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(s.nameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(s.phoneLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCustomerDialog = false
                        onEnterSession(
                            LocalSession(
                                userId = "local_customer_01",
                                role = UserRole.CUSTOMER,
                                displayName = name.trim().ifBlank { "IVAA Client" },
                                email = "client@ivaa.in",
                                phone = phone.trim().ifBlank { "+91 98400 30000" }
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showCustomerDialog = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun PortalEntryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) ChampagneGoldSoft else PureWhite,
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, if (highlighted) ChampagneGold else HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (highlighted) PureWhite else WarmIvory,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = ChampagneGoldDark)
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = ChampagneGoldDark)
        }
    }
}

@Composable
fun IvaaOnboardingScreen(
    defaultName: String,
    email: String,
    isBusy: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onRegisterCustomer: (name: String, phone: String, city: String) -> Unit,
    onSubmitStaffRequest: (name: String, phone: String, designation: String, experienceYears: Long, notes: String) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalIvaaStrings.current
    var selectedType by remember { mutableStateOf("CUSTOMER") }
    var name by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("Senior Architect") }
    var experience by remember { mutableStateOf("3") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IvaaLogoHorizontal(iconSize = 32.dp, showSubtitle = true)
            TextButton(onClick = onSignOut) { Text(s.signOut, color = SecondaryGray) }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(s.selectRoleTitle, style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(18.dp))
        val shownError = validationError ?: errorMessage
        if (shownError != null) {
            IvaaErrorBanner(shownError) { validationError = null; onClearError() }
        }
        IvaaCard(containerColor = WarmIvory) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.nameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(s.phoneLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(s.cityLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (selectedType == "CUSTOMER") onRegisterCustomer(name, phone, city)
                    else onSubmitStaffRequest(name, phone, designation, experience.toLongOrNull() ?: 0L, notes)
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
            ) { Text(s.completeProfile) }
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
            .background(PureWhite)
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
            IvaaCard(containerColor = WarmIvory) {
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
                    Text(if (isRejected) s.rejectedTitle else s.pendingApprovalTitle, style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(if (isRejected) s.rejectedBody else s.pendingApprovalBody, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(20.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, ChampagneGold)
                    ) { Text("Switch Role", color = DeepCharcoal) }
                }
            }
        }
    }
}
