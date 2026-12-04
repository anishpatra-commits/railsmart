package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Train
import com.example.util.WhatsAppHelper
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.PassengerEntity
import com.example.data.entity.RefundEntity
import com.example.service.RefundCalculator
import com.example.ui.components.StatusPill
import com.example.ui.theme.RailNavyContainer
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.RailSaffronContainer
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusWaitlist
import com.example.ui.viewmodel.CancellationState
import com.example.ui.viewmodel.RailViewModel
import com.example.ui.viewmodel.TrackedPnrDetails
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PnrStatusScreen(
    viewModel: RailViewModel,
    modifier: Modifier = Modifier
) {
    val pnrQuery by viewModel.pnrQuery.collectAsState()
    val trackedDetails by viewModel.trackedPnr.collectAsState()
    val pnrError by viewModel.pnrError.collectAsState()
    val allBookings by viewModel.allBookings.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val recentBookings = remember(allBookings, currentUser) {
        if (currentUser?.isAdmin == true) allBookings
        else allBookings.filter { currentUser != null && it.userMobile == currentUser?.mobile }
    }
    val cancellationState by viewModel.cancellationState.collectAsState()

    var inputPnr by remember(pnrQuery) { mutableStateOf(pnrQuery) }
    var showCancelDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    if (showCancelDialog && trackedDetails != null) {
        CancelTicketDialog(
            trackedDetails = trackedDetails!!,
            cancellationState = cancellationState,
            onConfirmCancellation = { selectedIds ->
                viewModel.cancelPassengers(trackedDetails!!.booking.pnr, selectedIds)
            },
            onDismiss = {
                showCancelDialog = false
                viewModel.resetCancellationState()
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            // PNR Search Bar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "PNR Status Enquiry",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter your 10-digit Passenger Name Record number to track live status.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputPnr,
                            onValueChange = {
                                if (it.length <= 10 && it.all { c -> c.isDigit() }) {
                                    inputPnr = it
                                    viewModel.clearPnrError()
                                }
                            },
                            placeholder = { Text("10-digit PNR") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pnr_search_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (inputPnr.length == 10) viewModel.loadPnrDetails(inputPnr)
                            },
                            enabled = inputPnr.length == 10,
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("pnr_submit_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search PNR")
                        }
                    }

                    // PNR Lookup Error Banner
                    if (pnrError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = pnrError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("pnr_error_text")
                        )
                    }

                    // Quick PNR Chips from user-scoped bookings
                    if (recentBookings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Recent Bookings:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentBookings.take(5).forEach { b ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (inputPnr == b.pnr) RailNavyPrimary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            inputPnr = b.pnr
                                            viewModel.loadPnrDetails(b.pnr)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${b.pnr} (${b.coachClass})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (inputPnr == b.pnr) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // PNR Details Content
        if (trackedDetails != null) {
            val details = trackedDetails!!
            val booking = details.booking
            val train = details.train

            item {
                // E-Ticket Pass Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("e_ticket_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Ticket Header: IRCTC / RailSmart Logo & Share
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(RailNavyPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Train,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "ELECTRONIC RESERVATION SLIP",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RailNavyPrimary
                                    )
                                    Text(
                                        text = "Indian Railways Reservation",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        WhatsAppHelper.shareTicketViaWhatsApp(
                                            context = context,
                                            booking = booking,
                                            train = train,
                                            passengers = details.passengers
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = "Share on WhatsApp",
                                        tint = Color(0xFF128C7E)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val shareText = "RailSmart E-Ticket\nPNR: ${booking.pnr}\nTrain: ${train?.number} ${train?.name}\nDate: ${booking.journeyDate}\nRoute: ${booking.fromStationCode} -> ${booking.toStationCode}\nStatus: ${booking.status}"
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share E-Ticket"))
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share E-Ticket", tint = RailNavyPrimary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // PNR & Booking Status Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "PNR NUMBER", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                                Text(
                                    text = booking.pnr,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.5.sp,
                                    color = RailNavyPrimary
                                )
                            }
                            StatusPill(status = booking.status)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        TicketDottedDivider()
                        Spacer(modifier = Modifier.height(14.dp))

                        // Train Info & Journey Timings
                        Text(
                            text = "${train?.number ?: booking.trainNumber} - ${train?.name ?: ""}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Departure", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(text = train?.departureTime ?: "--:--", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text(text = "${booking.fromStationCode} (${details.fromStation?.city ?: ""})", fontSize = 12.sp)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "Class ${booking.coachClass}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RailNavyPrimary)
                                Text(text = booking.journeyDate, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Arrival", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(text = train?.arrivalTime ?: "--:--", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text(text = "${booking.toStationCode} (${details.toStation?.city ?: ""})", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        TicketDottedDivider()
                        Spacer(modifier = Modifier.height(14.dp))

                        // Passenger List Section
                        Text(
                            text = "PASSENGER DETAILS & BERTH ALLOCATION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RailNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        details.passengers.forEachIndexed { idx, pax ->
                            PassengerStatusRow(index = idx, passenger = pax)
                            if (idx < details.passengers.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        TicketDottedDivider()
                        Spacer(modifier = Modifier.height(14.dp))

                        // Fare & Transaction Info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "Booked By", fontSize = 10.sp, color = Color.Gray)
                                Text(text = "${booking.userName} (${booking.userMobile})", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(text = "Txn ID: ${booking.transactionId}", fontSize = 10.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Total Fare Paid", fontSize = 10.sp, color = Color.Gray)
                                Text(text = "₹${booking.totalFare}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RailNavyPrimary)
                                Text(text = "Via ${booking.paymentMethod}", fontSize = 10.sp, color = StatusAvailable)
                            }
                        }

                        // Cancellation Action Button (if active passengers remain)
                        val activePassengers = details.passengers.filter { !it.isCancelled }
                        if (activePassengers.isNotEmpty() && booking.status != "CANCELLED") {
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("cancel_ticket_btn"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWaitlist)
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cancel Ticket / Refund", fontWeight = FontWeight.Bold)
                            }
                        }

                        // WhatsApp Live PNR Status Share Button
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                WhatsAppHelper.sharePnrStatusViaWhatsApp(
                                    context = context,
                                    pnr = booking.pnr,
                                    train = train,
                                    booking = booking,
                                    passengers = details.passengers
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("whatsapp_pnr_share_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Live PNR on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Refund History Section (if any refunds generated)
            if (details.refunds.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Refund & Cancellation History",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RailNavyPrimary
                                )
                                Text(
                                    text = "${details.refunds.size} refunded",
                                    fontSize = 11.sp,
                                    color = StatusAvailable,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            details.refunds.forEach { ref ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = ref.passengerName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text(
                                            text = "Deduction: ${ref.deductionPercentage}% + Clerkage ₹${ref.clerkageFee}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "₹${ref.refundAmount}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StatusAvailable)
                                        Text(text = ref.status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StatusAvailable)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    WhatsAppHelper.shareRefundReceiptViaWhatsApp(
                                        context = context,
                                        pnr = details.booking.pnr,
                                        train = details.train,
                                        booking = details.booking,
                                        refunds = details.refunds
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .testTag("whatsapp_refund_receipt_btn")
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Share Refund Receipt on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No PNR Loaded",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Enter a valid 10-digit PNR above or select a recent booking.",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

@Composable
fun PassengerStatusRow(
    index: Int,
    passenger: PassengerEntity
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.5f)) {
            Text(
                text = "${index + 1}. ${passenger.name}",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (passenger.isCancelled) Color.Gray else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${passenger.gender}/${passenger.age} • ${passenger.berthType}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1.2f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(status = passenger.currentStatus)
                Spacer(modifier = Modifier.width(6.dp))
                if (passenger.currentStatus == "CNF") {
                    Text(
                        text = "${passenger.allocatedCoach}-${passenger.allocatedBerth}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = RailNavyPrimary
                    )
                } else if (passenger.currentStatus == "RAC") {
                    Text(
                        text = "RAC-${passenger.allocatedBerth}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else if (passenger.currentStatus == "WL") {
                    Text(
                        text = "WL-${passenger.allocatedBerth}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (passenger.bookingStatus != passenger.currentStatus && !passenger.isCancelled) {
                Text(
                    text = "Booked: ${passenger.bookingStatus}",
                    fontSize = 10.sp,
                    color = StatusAvailable,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TicketDottedDivider() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = Color.LightGray,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
            strokeWidth = 2f
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CancelTicketDialog(
    trackedDetails: TrackedPnrDetails,
    cancellationState: CancellationState,
    onConfirmCancellation: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val activePassengers = trackedDetails.passengers.filter { !it.isCancelled }
    val selectedIds = remember { mutableStateListOf<Long>().apply { addAll(activePassengers.map { it.id }) } }

    val baseFarePerPax = trackedDetails.booking.totalFare / trackedDetails.passengers.size

    // Live Refund Estimation
    val refundCalculations = remember(selectedIds.toList()) {
        selectedIds.mapNotNull { id ->
            val p = activePassengers.find { it.id == id } ?: return@mapNotNull null
            RefundCalculator.calculateRefund(
                journeyDate = trackedDetails.booking.journeyDate,
                departureTime = trackedDetails.train?.departureTime ?: "12:00",
                originalFarePerPax = baseFarePerPax,
                passengerStatus = p.currentStatus
            )
        }
    }

    val totalEstimatedRefund = refundCalculations.sumOf { it.refundAmountPerPax }
    val totalEstimatedDeduction = refundCalculations.sumOf { it.deductionAmount }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(16.dp)
        ) {
            if (cancellationState is CancellationState.Success) {
                val refunds = cancellationState.refunds
                val netRefund = refunds.sumOf { it.refundAmount }
                val totalDeduction = refunds.sumOf { it.originalFare - it.refundAmount }
                val context = LocalContext.current

                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Cancellation Processed!",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                    Text(
                        text = "${refunds.size} passenger(s) cancelled successfully.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("PNR Number", fontSize = 12.sp, color = Color.Gray)
                                Text(trackedDetails.booking.pnr, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Deduction (Fee + Clerkage)", fontSize = 12.sp, color = Color.Gray)
                                Text("₹${String.format(Locale.US, "%.2f", totalDeduction)}", fontSize = 12.sp, color = StatusWaitlist)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Net Refund Initiated", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("₹${String.format(Locale.US, "%.2f", netRefund)}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = StatusAvailable)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Refund credited to ${trackedDetails.booking.paymentMethod} within 3-5 banking days.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Share Refund Receipt on WhatsApp
                    Button(
                        onClick = {
                            WhatsAppHelper.shareRefundReceiptViaWhatsApp(
                                context = context,
                                pnr = trackedDetails.booking.pnr,
                                train = trackedDetails.train,
                                booking = trackedDetails.booking,
                                refunds = refunds
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("whatsapp_receipt_success_btn")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Refund Receipt on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("dismiss_cancellation_success_btn")
                    ) {
                        Text("Done / View Updated Status", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Cancel Ticket / Refund",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = StatusWaitlist
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Select passenger(s) to cancel. Waitlist passengers will be promoted automatically.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Passenger checkboxes
                    activePassengers.forEach { pax ->
                        val isChecked = selectedIds.contains(pax.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (isChecked) selectedIds.remove(pax.id) else selectedIds.add(pax.id)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { check ->
                                    if (check) selectedIds.add(pax.id) else selectedIds.remove(pax.id)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(text = pax.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(text = "${pax.gender}/${pax.age} • Current: ${pax.currentStatus}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Refund Calculation Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "Refund Estimation Summary", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            if (refundCalculations.isNotEmpty()) {
                                Text(
                                    text = "Rule: ${refundCalculations.first().tierLabel}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Deduction (Charge + Clerkage)", fontSize = 12.sp)
                                Text("₹${String.format(Locale.US, "%.2f", totalEstimatedDeduction)}", fontSize = 12.sp, color = StatusWaitlist)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Net Refund Initiated", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("₹${String.format(Locale.US, "%.2f", totalEstimatedRefund)}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = StatusAvailable)
                            }
                        }
                    }

                    if (cancellationState is CancellationState.Error) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = cancellationState.message,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Keep Ticket")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onConfirmCancellation(selectedIds.toList())
                                }
                            },
                            enabled = selectedIds.isNotEmpty() && cancellationState !is CancellationState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusWaitlist),
                            modifier = Modifier.testTag("confirm_cancellation_btn")
                        ) {
                            if (cancellationState is CancellationState.Loading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Confirm Cancel", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
