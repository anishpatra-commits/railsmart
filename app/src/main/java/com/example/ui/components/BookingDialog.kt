package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.BookingEntity
import com.example.data.entity.TrainEntity
import com.example.service.PassengerInput
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusAvailableBg
import com.example.ui.theme.TabularMonoStyle
import com.example.ui.viewmodel.BookingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDialog(
    train: TrainEntity,
    coachClass: String,
    journeyDate: String,
    fromCode: String,
    toCode: String,
    bookingState: BookingState,
    currentUser: com.example.data.entity.UserEntity? = null,
    onConfirmBooking: (List<PassengerInput>, String, String, String, String) -> Unit,
    onViewPnr: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current

    val passengerList = remember {
        mutableStateListOf(
            PassengerInput(name = currentUser?.name ?: "", age = 30, gender = "M", berthPreference = "NO_PREF")
        )
    }

    var contactName by remember { mutableStateOf(currentUser?.name ?: "Rahul Sharma") }
    var contactMobile by remember { mutableStateOf(currentUser?.mobile ?: "9876543210") }
    var contactEmail by remember { mutableStateOf(currentUser?.email ?: "rahul.sharma@example.com") }

    var paymentTab by remember { mutableIntStateOf(0) }
    var upiId by remember { mutableStateOf("passenger@okaxis") }
    var cardNumber by remember { mutableStateOf("4532 8920 1204 7719") }
    var cardExpiry by remember { mutableStateOf("11/28") }
    var cardCvv by remember { mutableStateOf("382") }

    var validationError by remember { mutableStateOf<String?>(null) }

    val baseFarePerPax = train.getFareForClass(coachClass)
    val totalBase = baseFarePerPax * passengerList.size
    val totalAmount = totalBase.toDouble()

    BasicAlertDialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            enableTilt = false,
            tintColor = if (tokens.isDark) Color(0xF00B1020) else Color(0xF8FFFFFF),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reserve Tickets",
                            style = MaterialTheme.typography.titleLarge,
                            color = accent.primary
                        )
                        Text(
                            text = "${train.number} ${train.name} • Class $coachClass",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close booking")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (bookingState is BookingState.Success) {
                    val booking = bookingState.booking
                    BookingSuccessView(
                        booking = booking,
                        onViewPnr = {
                            onViewPnr(booking.pnr)
                            onDismiss()
                        }
                    )
                    return@Column
                }

                TonalElevatedSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Date of Journey", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(journeyDate, style = TabularMonoStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Route", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$fromCode ➔ $toCode",
                                style = TabularMonoStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = accent.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Passengers (${passengerList.size}/6)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (passengerList.size < 6) {
                        OutlinedButton(
                            onClick = {
                                passengerList.add(PassengerInput(name = "", age = 28, gender = "M", berthPreference = "NO_PREF"))
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("add_passenger_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Pax", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                passengerList.forEachIndexed { index, pax ->
                    PassengerFormRow(
                        index = index,
                        passenger = pax,
                        canDelete = passengerList.size > 1,
                        coachClass = coachClass,
                        onUpdate = { updated -> passengerList[index] = updated },
                        onDelete = { passengerList.removeAt(index) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = tokens.tonalBorder)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Contact & Notification Details",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Lead Passenger Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_name_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = contactMobile,
                        onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) contactMobile = it },
                        label = { Text("10-Digit Mobile") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = TabularMonoStyle,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("contact_mobile_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = { contactEmail = it },
                        label = { Text("Email ID") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("contact_email_input")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                TonalElevatedSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    containerColor = accent.primary.copy(alpha = 0.12f),
                    borderColor = accent.primary.copy(alpha = 0.30f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Base Fare (${passengerList.size} × ₹$baseFarePerPax)", fontSize = 13.sp)
                            Text("₹$totalBase", style = TabularMonoStyle, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Reservation & Superfast Fee", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Included", color = StatusAvailable, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = accent.primary.copy(alpha = 0.25f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Payable", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = "₹$totalAmount",
                                style = TabularMonoStyle,
                                fontWeight = FontWeight.Black,
                                fontSize = 19.sp,
                                color = accent.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Payment Method (Simulated)",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))

                TabRow(
                    selectedTabIndex = paymentTab,
                    containerColor = tokens.tonalFill,
                    contentColor = accent.primary,
                    modifier = Modifier.clip(CircleShape)
                ) {
                    Tab(
                        selected = paymentTab == 0,
                        onClick = { paymentTab = 0 },
                        text = { Text("UPI / QR", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = paymentTab == 1,
                        onClick = { paymentTab = 1 },
                        text = { Text("Credit / Debit Card", fontWeight = FontWeight.Bold) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (paymentTab == 0) {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Virtual Payment Address (UPI ID)") },
                        placeholder = { Text("e.g. mobile@upi") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_input")
                    )
                } else {
                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { cardNumber = it },
                        label = { Text("Card Number") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = TabularMonoStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_number_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = cardExpiry,
                            onValueChange = { cardExpiry = it },
                            label = { Text("MM/YY") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            textStyle = TabularMonoStyle,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = cardCvv,
                            onValueChange = { if (it.length <= 4) cardCvv = it },
                            label = { Text("CVV") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            textStyle = TabularMonoStyle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = validationError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (bookingState is BookingState.Error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = bookingState.message,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                GlossyPillButton(
                    onClick = {
                        val invalidPax = passengerList.find { it.name.trim().length < 2 }
                        if (invalidPax != null) {
                            validationError = "Please enter valid passenger names (minimum 2 letters)."
                            return@GlossyPillButton
                        }
                        if (passengerList.any { it.age !in 1..120 }) {
                            validationError = "Please enter a valid age (1 to 120) for each passenger."
                            return@GlossyPillButton
                        }
                        if (contactName.trim().length < 2) {
                            validationError = "Please enter a valid lead passenger contact name."
                            return@GlossyPillButton
                        }
                        if (contactMobile.length != 10) {
                            validationError = "Please enter a valid 10-digit mobile number."
                            return@GlossyPillButton
                        }
                        if (!contactEmail.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) {
                            validationError = "Please enter a valid email address."
                            return@GlossyPillButton
                        }
                        if (baseFarePerPax <= 0) {
                            validationError = "Selected coach class $coachClass is not available on this train."
                            return@GlossyPillButton
                        }
                        if (paymentTab == 0) {
                            if (!upiId.trim().matches(Regex("^[A-Za-z0-9._-]+@[A-Za-z0-9.-]+$"))) {
                                validationError = "Please enter a valid UPI ID (e.g. name@okaxis)."
                                return@GlossyPillButton
                            }
                        } else {
                            val digits = cardNumber.filter { it.isDigit() }
                            if (digits.length !in 13..19) {
                                validationError = "Please enter a valid 16-digit card number."
                                return@GlossyPillButton
                            }
                            if (!cardExpiry.trim().matches(Regex("^(0[1-9]|1[0-2])/\\d{2}$"))) {
                                validationError = "Please enter card expiry in MM/YY format."
                                return@GlossyPillButton
                            }
                            if (cardCvv.length !in 3..4 || !cardCvv.all { it.isDigit() }) {
                                validationError = "Please enter a valid 3 or 4 digit CVV."
                                return@GlossyPillButton
                            }
                        }
                        validationError = null

                        val method = if (paymentTab == 0) "UPI" else "CARD"
                        onConfirmBooking(
                            passengerList,
                            contactName.trim(),
                            contactMobile,
                            contactEmail.trim(),
                            method
                        )
                    },
                    enabled = bookingState !is BookingState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_and_pay_btn")
                ) {
                    if (bookingState is BookingState.Loading) {
                        CircularProgressIndicator(
                            color = Color(0xFF04131A),
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Allocating Seats...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pay ₹$totalAmount & Confirm", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassengerFormRow(
    index: Int,
    passenger: PassengerInput,
    canDelete: Boolean,
    coachClass: String,
    onUpdate: (PassengerInput) -> Unit,
    onDelete: () -> Unit
) {
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current

    TonalElevatedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Passenger #${index + 1}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = accent.primary
                )
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete passenger",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = passenger.name,
                onValueChange = { onUpdate(passenger.copy(name = it)) },
                label = { Text("Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pax_name_${index}")
            )

            Spacer(modifier = Modifier.height(8.dp))

            var ageText by remember(index, passenger.age) {
                mutableStateOf(if (passenger.age > 0) passenger.age.toString() else "")
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { raw ->
                        val digits = raw.filter { c -> c.isDigit() }.take(3)
                        ageText = digits
                        val num = digits.toIntOrNull()
                        if (num != null) {
                            onUpdate(passenger.copy(age = num.coerceIn(1, 120)))
                        } else {
                            onUpdate(passenger.copy(age = 0))
                        }
                    },
                    label = { Text("Age") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TabularMonoStyle,
                    modifier = Modifier.weight(0.8f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, tokens.tonalBorder, RoundedCornerShape(12.dp)),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("M", "F", "O").forEach { g ->
                        val isSelected = passenger.gender == g
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) accent.primary else Color.Transparent)
                                .clickable { onUpdate(passenger.copy(gender = g)) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = g,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color(0xFF04131A) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val berthOptions = when (coachClass) {
                "3A", "SL" -> listOf("NO_PREF" to "No Preference", "LOWER" to "Lower", "MIDDLE" to "Middle", "UPPER" to "Upper", "SIDE_LOWER" to "Side Lower")
                "2A" -> listOf("NO_PREF" to "No Preference", "LOWER" to "Lower", "UPPER" to "Upper", "SIDE_LOWER" to "Side Lower")
                "CC" -> listOf("NO_PREF" to "No Preference", "WINDOW" to "Window Seat", "AISLE" to "Aisle Seat")
                else -> listOf("NO_PREF" to "No Preference")
            }

            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                val currentLabel = berthOptions.find { it.first == passenger.berthPreference }?.second ?: "No Preference"
                OutlinedTextField(
                    value = currentLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Berth Preference") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    berthOptions.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt.second) },
                            onClick = {
                                onUpdate(passenger.copy(berthPreference = opt.first))
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookingSuccessView(
    booking: BookingEntity,
    onViewPnr: () -> Unit
) {
    val accent = LocalTabAccent.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(StatusAvailableBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = StatusAvailable,
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Booking Confirmed!",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Your electronic reservation slip is generated.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        TonalElevatedSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            containerColor = accent.primary.copy(alpha = 0.14f),
            borderColor = accent.primary.copy(alpha = 0.35f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "10-DIGIT PNR NUMBER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = booking.pnr,
                    style = TabularMonoStyle,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    color = accent.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Transaction ID: ${booking.transactionId}",
                    style = TabularMonoStyle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        GlossyPillButton(
            onClick = onViewPnr,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("view_pnr_ticket_btn")
        ) {
            Text("View Live PNR Status & E-Ticket", fontWeight = FontWeight.ExtraBold)
        }
    }
}
