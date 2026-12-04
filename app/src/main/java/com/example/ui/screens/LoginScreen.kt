package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.RailNavyContainer
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.RailSaffronContainer
import com.example.ui.viewmodel.RailViewModel

val WhatsAppGreen = Color(0xFF25D366)
val WhatsAppDarkGreen = Color(0xFF128C7E)

@Composable
fun LoginScreen(
    viewModel: RailViewModel,
    onLoginSuccess: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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

    // If user is already logged in, notify parent safely via LaunchedEffect
    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            onLoginSuccess()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (onDismiss != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close login")
                }
            }
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Branding Header
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(RailNavyPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Train,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "RAILSMART",
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            color = RailNavyPrimary
        )

        Text(
            text = "Indian Railways Smart Passenger Portal",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Card Container
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Tab Row (WhatsApp OTP, Password, Register)
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    edgePadding = 0.dp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            selectedTab = 0
                            viewModel.clearAuthError()
                        },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("💬 WhatsApp OTP", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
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

                // TAB 0: FREE WHATSAPP OTP VERIFICATION
                if (selectedTab == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(WhatsAppGreen.copy(alpha = 0.12f))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "💬",
                                fontSize = 20.sp,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Column {
                                Text(
                                    text = "Free WhatsApp OTP Login",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WhatsAppDarkGreen
                                )
                                Text(
                                    text = "Zero SMS charges. Instant 6-digit code via one-tap WhatsApp launch.",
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
                        prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_mobile_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Button to send OTP
                    Button(
                        onClick = {
                            viewModel.requestWhatsAppOtp(context, otpMobileInput)
                        },
                        enabled = otpMobileInput.length == 10 && !isAuthLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_whatsapp_otp_btn")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOtpSent) "Re-Send WhatsApp OTP" else "Send 6-Digit OTP via WhatsApp",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    if (isOtpSent) {
                        Spacer(modifier = Modifier.height(14.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Enter 6-Digit Code:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    // Quick-Fill Chip
                                    whatsappOtp?.let { code ->
                                        AssistChip(
                                            onClick = { enteredOtp = code },
                                            label = { Text("⚡ Auto-Fill: $code", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = WhatsAppGreen.copy(alpha = 0.2f),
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
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("otp_code_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        viewModel.verifyWhatsAppOtp(enteredOtp)
                                    },
                                    enabled = enteredOtp.length == 6 && !isAuthLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("verify_otp_submit_btn")
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Verify OTP & Sign In", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                                    tint = if (showLoginPassword) RailNavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (loginIdentifier.isNotBlank() && loginPassword.isNotBlank()) {
                                viewModel.login(loginIdentifier, loginPassword)
                            }
                        },
                        enabled = loginIdentifier.isNotBlank() && loginPassword.isNotBlank() && !isAuthLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_submit_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isAuthLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Sign In to RailSmart", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                                    tint = if (showRegPassword) RailNavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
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
                                    tint = if (showRegConfirmPassword) RailNavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        visualTransformation = if (showRegConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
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
                                color = Color(0xFF2E7D32),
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

                    Button(
                        onClick = {
                            if (regName.trim().length >= 2 && regEmail.contains("@") && regMobile.length == 10 && isPasswordValid && passwordsMatch) {
                                viewModel.register(regName, regEmail, regMobile, regPassword)
                            }
                        },
                        enabled = regName.trim().length >= 2 && regEmail.contains("@") && regMobile.length == 10 && isPasswordValid && passwordsMatch && !isAuthLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("reg_submit_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isAuthLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Create Account & Login", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                // Error Message Display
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
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(14.dp))

                // Quick Demo Credentials & Guest Access
                Text(
                    text = "Quick Access Options:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            loginIdentifier = "user@railsmart.in"
                            loginPassword = "User@123"
                            viewModel.login("user@railsmart.in", "User@123")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RailNavyContainer),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("👤 Test User", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RailNavyPrimary)
                    }

                    Button(
                        onClick = {
                            loginIdentifier = "admin@railsmart.in"
                            loginPassword = "Admin@123"
                            viewModel.login("admin@railsmart.in", "Admin@123")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RailSaffronContainer),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🛡️ Admin", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5A2500))
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.loginAsGuest()
                        },
                        shape = RoundedCornerShape(8.dp),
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(10.dp)
    ) {
        Text(
            text = "Password Requirements:",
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
            color = if (isMet) Color(0xFF2E7D32) else Color.Gray
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (isMet) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isMet) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
