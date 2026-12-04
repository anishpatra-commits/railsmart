package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.service.RefundCalculator
import com.example.ui.components.GlossyPillButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.StatusPill
import com.example.ui.components.TonalElevatedSurface
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusAvailableBg
import com.example.ui.theme.StatusWaitlist
import com.example.ui.theme.TabularMonoStyle
import com.example.ui.viewmodel.CancellationState
import com.example.ui.viewmodel.RailViewModel
import com.example.ui.viewmodel.TrackedPnrDetails
import com.example.util.WhatsAppHelper
import java.util.Locale

@Composable
fun PnrStatusScreen(
    viewModel: RailViewModel,
    modifier: Modifier = Modifier
) {
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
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
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                enableTilt = false,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "PNR Status Enquiry",
                        style = MaterialTheme.typography.titleLarge,
                        color = accent.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter your 10-digit Passenger Name Record to track live berth status.",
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
                            shape = RoundedCornerShape(16.dp),
                            textStyle = TabularMonoStyle,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pnr_search_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        GlossyPillButton(
                            onClick = {
                                if (inputPnr.length == 10) viewModel.loadPnrDetails(inputPnr)
                            },
                            enabled = inputPnr.length == 10,
                            minHeight = 56.dp,
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier.testTag("pnr_submit_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search PNR")
                        }
                    }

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

                    if (recentBookings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Recent Bookings",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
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
                                val selected = inputPnr == b.pnr
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) accent.primary else tokens.tonalFill)
                                        .clickable {
                                            inputPnr = b.pnr
                                            viewModel.loadPnrDetails(b.pnr)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "${b.pnr} (${b.coachClass})",
                                        style = TabularMonoStyle,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color(0xFF04131A) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (trackedDetails != null) {
            val details = trackedDetails!!
            val booking = details.booking
            val train = details.train

            item {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("e_ticket_card"),
                    shape = RoundedCornerShape(28.dp),
                    enableTilt = false,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(accent.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Train,
                                        contentDescription = null,
                                        tint = accent.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "ELECTRONIC RESERVATION SLIP",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = accent.primary
                                    )
                                    Text(
                                        text = "Indian Railways Reservation",
                                        fontSize = 11.sp,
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
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Share on WhatsApp",
                                        tint = WhatsAppDarkGreen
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
                                    Icon(Icons.Default.Share, contentDescription = "Share E-Ticket", tint = accent.primary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "PNR NUMBER", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = booking.pnr,
                                    style = TabularMonoStyle,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp,
                                    color = accent.primary
                                )
                            }
                            StatusPill(status = booking.status)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        TicketDottedDivider(color = tokens.tonalBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "${train?.number ?: booking.trainNumber} - ${train?.name ?: ""}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Departure", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(text = train?.departureTime ?: "--:--", style = TabularMonoStyle, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                                Text(text = "${booking.fromStationCode} (${details.fromStation?.city ?: ""})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "Class ${booking.coachClass}", style = TabularMonoStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accent.primary)
                                Text(text = booking.journeyDate, style = TabularMonoStyle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Arrival", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(text = train?.arrivalTime ?: "--:--", style = TabularMonoStyle, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                                Text(text = "${booking.toStationCode} (${details.toStation?.city ?: ""})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        TicketDottedDivider(color = tokens.tonalBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "PASSENGER DETAILS & BERTH ALLOCATION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        TonalElevatedSurface(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                details.passengers.forEachIndexed { idx, pax ->
                                    PassengerStatusRow(index = idx, passenger = pax)
                                    if (idx < details.passengers.size - 1) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            color = tokens.tonalBorder
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        TicketDottedDivider(color = tokens.tonalBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "Booked By", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(text = "${booking.userName} (${booking.userMobile})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "Txn ID: ${booking.transactionId}", style = TabularMonoStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Total Fare Paid", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(text = "₹${booking.totalFare}", style = TabularMonoStyle, fontSize = 17.sp, fontWeight = FontWeight.Black, color = accent.primary)
                                Text(text = "Via ${booking.paymentMethod}", fontSize = 10.sp, color = StatusAvailable, fontWeight = FontWeight.Bold)
                            }
                        }

                        val activePassengers = details.passengers.filter { !it.isCancelled }
                        if (activePassengers.isNotEmpty() && booking.status != "CANCELLED") {
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("cancel_ticket_btn"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWaitlist)
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cancel Ticket / Refund", fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        GlossyPillButton(
                            onClick = {
                                WhatsAppHelper.sharePnrStatusViaWhatsApp(
                                    context = context,
                                    pnr = booking.pnr,
                                    train = train,
                                    booking = booking,
                                    passengers = details.passengers
                                )
                            },
                            accentColor = WhatsAppDarkGreen,
                            contentColor = Color(0xFF021A10),
                            minHeight = 44.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("whatsapp_pnr_share_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Live PNR on WhatsApp", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                }
            }

            if (details.refunds.isNotEmpty()) {
                item {
                    TonalElevatedSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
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
                                    color = accent.primary
                                )
                                Text(
                                    text = "${details.refunds.size} refunded",
                                    style = TabularMonoStyle,
                                    fontSize = 11.sp,
                                    color = StatusAvailable,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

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
                                            style = TabularMonoStyle,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "₹${ref.refundAmount}", style = TabularMonoStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StatusAvailable)
                                        Text(text = ref.status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StatusAvailable)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            GlossyPillButton(
                                onClick = {
                                    WhatsAppHelper.shareRefundReceiptViaWhatsApp(
                                        context = context,
                                        pnr = details.booking.pnr,
                                        train = details.train,
                                        booking = details.booking,
                                        refunds = details.refunds
                                    )
                                },
                                accentColor = WhatsAppDarkGreen,
                                contentColor = Color(0xFF021A10),
                                minHeight = 42.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("whatsapp_refund_receipt_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Share Refund Receipt on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                TonalElevatedSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No PNR Loaded",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enter a valid 10-digit PNR above or tap a recent booking chip.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(120.dp))
        }
    }
}

@Composable
fun PassengerStatusRow(
    index: Int,
    passenger: PassengerEntity
) {
    val accent = LocalTabAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.5f)) {
            Text(
                text = "${index + 1}. ${passenger.name}",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (passenger.isCancelled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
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
                when (passenger.currentStatus) {
                    "CNF" -> Text(
                        text = "${passenger.allocatedCoach}-${passenger.allocatedBerth}",
                        style = TabularMonoStyle,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = accent.primary
                    )
                    "RAC" -> Text(
                        text = "RAC-${passenger.allocatedBerth}",
                        style = TabularMonoStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    "WL" -> Text(
                        text = "WL-${passenger.allocatedBerth}",
                        style = TabularMonoStyle,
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
fun TicketDottedDivider(color: Color = Color.LightGray) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = color,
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
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
    val activePassengers = trackedDetails.passengers.filter { !it.isCancelled }
    val selectedIds = remember { mutableStateListOf<Long>().apply { addAll(activePassengers.map { it.id }) } }
    val baseFarePerPax = trackedDetails.booking.totalFare / trackedDetails.passengers.size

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
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            enableTilt = false,
            tintColor = if (tokens.isDark) Color(0xF00B1020) else Color(0xF8FFFFFF),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (cancellationState is CancellationState.Success) {
                val refunds = cancellationState.refunds
                val netRefund = refunds.sumOf { it.refundAmount }
                val totalDeduction = refunds.sumOf { it.originalFare - it.refundAmount }
                val context = LocalContext.current

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(StatusAvailableBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = StatusAvailable,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Cancellation Processed!",
                        style = MaterialTheme.typography.titleLarge,
                        color = StatusAvailable
                    )
                    Text(
                        text = "${refunds.size} passenger(s) cancelled successfully.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    TonalElevatedSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("PNR Number", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(trackedDetails.booking.pnr, style = TabularMonoStyle, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Deduction (Fee + Clerkage)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("₹${String.format(Locale.US, "%.2f", totalDeduction)}", style = TabularMonoStyle, fontSize = 12.sp, color = StatusWaitlist)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Net Refund Initiated", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("₹${String.format(Locale.US, "%.2f", netRefund)}", style = TabularMonoStyle, fontWeight = FontWeight.Black, fontSize = 16.sp, color = StatusAvailable)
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

                    GlossyPillButton(
                        onClick = {
                            WhatsAppHelper.shareRefundReceiptViaWhatsApp(
                                context = context,
                                pnr = trackedDetails.booking.pnr,
                                train = trackedDetails.train,
                                booking = trackedDetails.booking,
                                refunds = refunds
                            )
                        },
                        accentColor = WhatsAppDarkGreen,
                        contentColor = Color(0xFF021A10),
                        minHeight = 46.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_receipt_success_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Refund Receipt on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    GlossyPillButton(
                        onClick = onDismiss,
                        minHeight = 44.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dismiss_cancellation_success_btn")
                    ) {
                        Text("Done / View Updated Status", fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Cancel Ticket / Refund",
                        style = MaterialTheme.typography.titleLarge,
                        color = StatusWaitlist
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Select passenger(s) to cancel. Waitlist passengers promote automatically.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    activePassengers.forEach { pax ->
                        val isChecked = selectedIds.contains(pax.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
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

                    TonalElevatedSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "Refund Estimation Summary", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = accent.primary)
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
                                Text("Total Deduction", fontSize = 12.sp)
                                Text("₹${String.format(Locale.US, "%.2f", totalEstimatedDeduction)}", style = TabularMonoStyle, fontSize = 12.sp, color = StatusWaitlist)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Net Refund Initiated", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("₹${String.format(Locale.US, "%.2f", totalEstimatedRefund)}", style = TabularMonoStyle, fontWeight = FontWeight.Black, fontSize = 15.sp, color = StatusAvailable)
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
                        OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                            Text("Keep Ticket")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        GlossyPillButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onConfirmCancellation(selectedIds.toList())
                                }
                            },
                            enabled = selectedIds.isNotEmpty() && cancellationState !is CancellationState.Loading,
                            accentColor = StatusWaitlist,
                            contentColor = Color.White,
                            minHeight = 42.dp,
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
