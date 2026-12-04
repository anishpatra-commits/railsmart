package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlossyPillButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.TonalElevatedSurface
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.TabularMonoStyle
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.RailViewModel

val WhatsAppGreen = Color(0xFF25D366)
val WhatsAppDarkGreen = Color(0xFF10B981)

@Composable
fun LoginScreen(
    viewModel: RailViewModel,
    onLoginSuccess: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    isDark: Boolean = true,
    onToggleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current

    val currentUser by viewModel.currentUser.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val isAuthLoading by viewModel.isAuthLoading.collectAsState()
    val whatsappOtp by viewModel.whatsappOtp.collectAsState()
    val isOtpSent by viewModel.isOtpSent.collectAsState()

    // 0: WhatsApp OTP, 1: Password Sign In, 2: Register
    var selectedTab by remember { mutableIntStateOf(0) }

    // WhatsApp OTP Form State
    var otpMobileInput by remember { mutableStateOf("9876543210") }
    var enteredOtp by remember { mutableStateOf("") }

    // Login Form State
    var loginIdentifier by remember { mutableStateOf("user@railsmart.in") }
    var loginPassword by remember { mutableStateOf("User@123") }
    var showLoginPassword by remember { mutableStateOf(false) }

    // Register Form State
    var regName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regMobile by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var showRegPassword by remember { mutableStateOf(false) }
    var regConfirmPassword by remember { mutableStateOf("") }
    var showRegConfirmPassword by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            onLoginSuccess()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Utility Row (1-tap Spatial Daylight / Obsidian Fluid toggle + optional close)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onToggleTheme != null) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    onClick = onToggleTheme,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("login_theme_toggle_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle Light/Dark Mode",
                            tint = if (isDark) WarmAmber else accent.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDark) "Spatial Daylight" else "Obsidian Fluid",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (onDismiss != null) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    onClick = onDismiss,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close login",
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.Center)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Luminous Brand Identity
        LiquidGlassSurface(
            shape = CircleShape,
            tintColor = accent.primary.copy(alpha = 0.22f),
            modifier = Modifier.size(74.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accent.primary, accent.secondary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Train,
                    contentDescription = null,
                    tint = Color(0xFF04131A),
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "RAILSMART",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Expressive Indian Railways Portal",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = accent.primary
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Primary Liquid Glass Auth Hero Sheet
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            enableTilt = false,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Morphing Auth Mode Tabs
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = tokens.tonalFill,
                    contentColor = accent.primary,
                    edgePadding = 4.dp,
                    divider = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            selectedTab = 0
                            viewModel.clearAuthError()
                        },
                        text = { Text("💬 WhatsApp OTP", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            viewModel.clearAuthError()
                        },
                        text = { Text("🔑 Password", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = {
                            selectedTab = 2
                            viewModel.clearAuthError()
                        },
                        text = { Text("📝 Register", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // TAB 0: WHATSAPP OTP
                if (selectedTab == 0) {
                    TonalElevatedSurface(
                        shape = RoundedCornerShape(18.dp),
                        containerColor = WhatsAppDarkGreen.copy(alpha = 0.14f),
                        borderColor = WhatsAppDarkGreen.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "💬", fontSize = 20.sp, modifier = Modifier.padding(end = 10.dp))
                            Column {
                                Text(
                                    text = "Instant WhatsApp OTP",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WhatsAppDarkGreen
                                )
                                Text(
                                    text = "Zero SMS charges. 6-digit verification code via one-tap launch.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = otpMobileInput,
                        onValueChange = {
                            if (it.length <= 10 && it.all { c -> c.isDigit() }) {
                                otpMobileInput = it
                                viewModel.clearAuthError()
                            }
                        },
                        label = { Text("10-Digit Mobile Number") },
                        prefix = { Text("+91 ", style = TabularMonoStyle, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        textStyle = TabularMonoStyle,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_mobile_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    GlossyPillButton(
                        onClick = { viewModel.requestWhatsAppOtp(context, otpMobileInput) },
                        enabled = otpMobileInput.length == 10 && !isAuthLoading,
                        accentColor = WhatsAppDarkGreen,
                        contentColor = Color(0xFF021A10),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_whatsapp_otp_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOtpSent) "Re-Send WhatsApp OTP" else "Send 6-Digit OTP via WhatsApp",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }

                    if (isOtpSent) {
                        Spacer(modifier = Modifier.height(14.dp))

                        TonalElevatedSurface(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Enter 6-Digit Code",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    whatsappOtp?.let { code ->
                                        AssistChip(
                                            onClick = { enteredOtp = code },
                                            label = {
                                                Text(
                                                    "⚡ Auto-Fill: $code",
                                                    style = TabularMonoStyle,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = WhatsAppDarkGreen.copy(alpha = 0.2f),
                                                labelColor = WhatsAppDarkGreen
                                            ),
                                            modifier = Modifier.testTag("otp_quick_fill_chip")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = enteredOtp,
                                    onValueChange = {
                                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                            enteredOtp = it
                                            viewModel.clearAuthError()
                                        }
                                    },
                                    label = { Text("6-Digit OTP") },
                                    placeholder = { Text("123456") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    textStyle = TabularMonoStyle,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("otp_code_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                GlossyPillButton(
                                    onClick = { viewModel.verifyWhatsAppOtp(enteredOtp) },
                                    enabled = enteredOtp.length == 6 && !isAuthLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("verify_otp_submit_btn")
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(
                                            color = Color(0xFF04131A),
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Verify OTP & Sign In", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: PASSWORD LOGIN FORM
                if (selectedTab == 1) {
                    OutlinedTextField(
                        value = loginIdentifier,
                        onValueChange = {
                            loginIdentifier = it
                            viewModel.clearAuthError()
                        },
                        label = { Text("Email or 10-Digit Mobile") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_identifier_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = loginPassword,
                        onValueChange = {
                            loginPassword = it
                            viewModel.clearAuthError()
                        },
                        label = { Text("Password") },
                        placeholder = { Text("Enter your password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { showLoginPassword = !showLoginPassword },
                                modifier = Modifier.testTag("login_password_visibility_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showLoginPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showLoginPassword) "Hide password" else "Show password",
                                    tint = if (showLoginPassword) accent.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    GlossyPillButton(
                        onClick = {
                            if (loginIdentifier.isNotBlank() && loginPassword.isNotBlank()) {
                                viewModel.login(loginIdentifier, loginPassword)
                            }
                        },
                        enabled = loginIdentifier.isNotBlank() && loginPassword.isNotBlank() && !isAuthLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_submit_btn")
                    ) {
                        if (isAuthLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF04131A),
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Sign In to RailSmart", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                    }
                }

                // TAB 2: REGISTER FORM
                if (selectedTab == 2) {
                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it; viewModel.clearAuthError() },
                        label = { Text("Full Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_name_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regEmail,
                        onValueChange = { regEmail = it; viewModel.clearAuthError() },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_email_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regMobile,
                        onValueChange = {
                            if (it.length <= 10 && it.all { c -> c.isDigit() }) regMobile = it
                            viewModel.clearAuthError()
                        },
                        label = { Text("10-Digit Mobile Number") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        textStyle = TabularMonoStyle,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_mobile_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regPassword,
                        onValueChange = { regPassword = it; viewModel.clearAuthError() },
                        label = { Text("Create Password") },
                        placeholder = { Text("At least 8 chars, 1 number, 1 special char") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { showRegPassword = !showRegPassword },
                                modifier = Modifier.testTag("reg_password_visibility_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showRegPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showRegPassword) "Hide password" else "Show password",
                                    tint = if (showRegPassword) accent.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_password_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regConfirmPassword,
                        onValueChange = { regConfirmPassword = it; viewModel.clearAuthError() },
                        label = { Text("Confirm Password") },
                        placeholder = { Text("Re-enter password to confirm") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { showRegConfirmPassword = !showRegConfirmPassword },
                                modifier = Modifier.testTag("reg_confirm_password_visibility_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showRegConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showRegConfirmPassword) "Hide password" else "Show password",
                                    tint = if (showRegConfirmPassword) accent.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        visualTransformation = if (showRegConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_confirm_password_input")
                    )

                    if (regConfirmPassword.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        if (regConfirmPassword != regPassword) {
                            Text(
                                text = "⚠️ Passwords do not match",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "✓ Passwords match",
                                color = StatusAvailable,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    PasswordComplexityIndicators(password = regPassword)

                    Spacer(modifier = Modifier.height(14.dp))

                    val isPasswordValid = regPassword.length >= 8 &&
                        regPassword.any { it.isDigit() } &&
                        regPassword.any { it in RailViewModel.SPECIAL_CHARACTERS }
                    val passwordsMatch = regPassword.isNotEmpty() && regPassword == regConfirmPassword

                    GlossyPillButton(
                        onClick = {
                            if (regName.trim().length >= 2 && regEmail.contains("@") && regMobile.length == 10 && isPasswordValid && passwordsMatch) {
                                viewModel.register(regName, regEmail, regMobile, regPassword)
                            }
                        },
                        enabled = regName.trim().length >= 2 && regEmail.contains("@") && regMobile.length == 10 && isPasswordValid && passwordsMatch && !isAuthLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_submit_btn")
                    ) {
                        if (isAuthLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF04131A),
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Create Account & Login", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                    }
                }

                if (authError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = authError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = tokens.tonalBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Quick Access",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TonalElevatedSurface(
                        shape = CircleShape,
                        containerColor = accent.primary.copy(alpha = 0.14f),
                        borderColor = accent.primary.copy(alpha = 0.35f),
                        onClick = {
                            loginIdentifier = "user@railsmart.in"
                            loginPassword = "User@123"
                            viewModel.login("user@railsmart.in", "User@123")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("👤 User", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent.primary)
                        }
                    }

                    TonalElevatedSurface(
                        shape = CircleShape,
                        containerColor = accent.secondary.copy(alpha = 0.14f),
                        borderColor = accent.secondary.copy(alpha = 0.35f),
                        onClick = {
                            loginIdentifier = "admin@railsmart.in"
                            loginPassword = "Admin@123"
                            viewModel.login("admin@railsmart.in", "Admin@123")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🛡️ Admin", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent.secondary)
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.loginAsGuest() },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🚀 Guest", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordComplexityIndicators(password: String) {
    val hasMinLength = password.length >= 8
    val hasNumber = password.any { it.isDigit() }
    val hasSpecial = password.any { it in RailViewModel.SPECIAL_CHARACTERS }

    TonalElevatedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Password Requirements",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            RuleItem(label = "At least 8 characters", isMet = hasMinLength)
            RuleItem(label = "At least 1 number (0-9)", isMet = hasNumber)
            RuleItem(label = "At least 1 special character (!@#$%^&*)", isMet = hasSpecial)
        }
    }
}

@Composable
private fun RuleItem(label: String, isMet: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 1.dp)
    ) {
        Text(
            text = if (isMet) "✓" else "○",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = if (isMet) StatusAvailable else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (isMet) StatusAvailable else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isMet) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
