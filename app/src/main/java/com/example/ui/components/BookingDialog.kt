package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Surface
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
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.StatusAvailable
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
    // Passenger list: 1 to 6
    val passengerList = remember {
        mutableStateListOf(
            PassengerInput(name = currentUser?.name ?: "", age = 30, gender = "M", berthPreference = "NO_PREF")
        )
    }

    var contactName by remember { mutableStateOf(currentUser?.name ?: "Rahul Sharma") }
    var contactMobile by remember { mutableStateOf(currentUser?.mobile ?: "9876543210") }
    var contactEmail by remember { mutableStateOf(currentUser?.email ?: "rahul.sharma@example.com") }

    var paymentTab by remember { mutableIntStateOf(0) } // 0: UPI, 1: Card
    var upiId by remember { mutableStateOf("passenger@okaxis") }
    var cardNumber by remember { mutableStateOf("4532 8920 1204 7719") }
    var cardExpiry by remember { mutableStateOf("11/28") }
    var cardCvv by remember { mutableStateOf("382") }

    var validationError by remember { mutableStateOf<String?>(null) }

    val baseFarePerPax = when (coachClass) {
        "1A" -> train.baseFare1A
        "2A" -> train.baseFare2A
        "3A" -> train.baseFare3A
        "SL" -> train.baseFareSL
        "CC" -> train.baseFareCC
        else -> 500
    }
    val totalBase = baseFarePerPax * passengerList.size
    val totalAmount = totalBase.toDouble()

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header with close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Reserve Tickets",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = RailNavyPrimary
                        )
                        Text(
                            text = "${train.number} ${train.name} • Class: $coachClass",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close booking")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // If booking succeeded, show confirmation screen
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

                // Journey Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Date of Journey", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = journeyDate, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Route", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$fromCode ➔ $toCode", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RailNavyPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Passenger Details Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Passengers (${passengerList.size}/6)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    if (passengerList.size < 6) {
                        OutlinedButton(
                            onClick = {
                                passengerList.add(PassengerInput(name = "", age = 28, gender = "M", berthPreference = "NO_PREF"))
                            },
                            contentPadding = ButtonDefaults.ContentPadding,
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
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))

                // Contact Details
                Text(
                    text = "Contact & Notification Details",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Lead Passenger Name") },
                    singleLine = true,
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
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("contact_email_input")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Fare Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Base Fare (${passengerList.size} × ₹$baseFarePerPax)")
                            Text("₹$totalBase")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Reservation & Superfast Fee")
                            Text("Included", color = StatusAvailable)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payable", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("₹$totalAmount", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RailNavyPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Simulated Payment Section
                Text(
                    text = "Payment Method (Simulated)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                TabRow(selectedTabIndex = paymentTab) {
                    Tab(
                        selected = paymentTab == 0,
                        onClick = { paymentTab = 0 },
                        text = { Text("UPI / QR") }
                    )
                    Tab(
                        selected = paymentTab == 1,
                        onClick = { paymentTab = 1 },
                        text = { Text("Credit / Debit Card") }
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
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = cardCvv,
                            onValueChange = { if (it.length <= 4) cardCvv = it },
                            label = { Text("CVV") },
                            singleLine = true,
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

                // Pay & Book Action Button
                Button(
                    onClick = {
                        // Validation
                        val invalidPax = passengerList.find { it.name.trim().length < 2 }
                        if (invalidPax != null) {
                            validationError = "Please enter valid passenger names (minimum 2 letters)."
                            return@Button
                        }
                        if (passengerList.any { it.age !in 1..120 }) {
                            validationError = "Please enter a valid age (1 to 120) for each passenger."
                            return@Button
                        }
                        if (contactName.trim().length < 2) {
                            validationError = "Please enter a valid lead passenger contact name."
                            return@Button
                        }
                        if (contactMobile.length != 10) {
                            validationError = "Please enter a valid 10-digit mobile number."
                            return@Button
                        }
                        if (!contactEmail.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) {
                            validationError = "Please enter a valid email address."
                            return@Button
                        }
                        if (baseFarePerPax <= 0) {
                            validationError = "Selected coach class $coachClass is not available on this train."
                            return@Button
                        }
                        if (paymentTab == 0) {
                            if (!upiId.trim().matches(Regex("^[A-Za-z0-9._-]+@[A-Za-z0-9.-]+$"))) {
                                validationError = "Please enter a valid UPI ID (e.g. name@okaxis)."
                                return@Button
                            }
                        } else {
                            val digits = cardNumber.filter { it.isDigit() }
                            if (digits.length !in 13..19) {
                                validationError = "Please enter a valid 16-digit card number."
                                return@Button
                            }
                            if (!cardExpiry.trim().matches(Regex("^(0[1-9]|1[0-2])/\\d{2}$"))) {
                                validationError = "Please enter card expiry in MM/YY format."
                                return@Button
                            }
                            if (cardCvv.length !in 3..4 || !cardCvv.all { it.isDigit() }) {
                                validationError = "Please enter a valid 3 or 4 digit CVV."
                                return@Button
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_and_pay_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary),
                    enabled = bookingState !is BookingState.Loading
                ) {
                    if (bookingState is BookingState.Loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Allocating Seats...")
                    } else {
                        Icon(Icons.Default.Payment, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pay ₹$totalAmount & Confirm", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Passenger #${index + 1}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = RailNavyPrimary
                )
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete passenger", tint = Color.Gray, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = passenger.name,
                onValueChange = { onUpdate(passenger.copy(name = it)) },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pax_name_${index}")
            )

            Spacer(modifier = Modifier.height(6.dp))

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
                    modifier = Modifier.weight(0.8f)
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Gender Selector
                Row(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("M", "F", "O").forEach { g ->
                        val isSelected = passenger.gender == g
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) RailNavyPrimary else Color.Transparent)
                                .clickable { onUpdate(passenger.copy(gender = g)) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = g,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Berth Preference Selector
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(StatusAvailable.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = StatusAvailable,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Booking Confirmed!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = RailNavyPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Your electronic reservation slip is generated.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // PNR Highlight Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp)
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
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = booking.pnr,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                    color = RailNavyPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Transaction ID: ${booking.transactionId}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onViewPnr,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("view_pnr_ticket_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary)
        ) {
            Text("View Live PNR Status & E-Ticket", fontWeight = FontWeight.Bold)
        }
    }
}
