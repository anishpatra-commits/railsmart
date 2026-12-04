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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.BookingEntity
import com.example.ui.components.GlossyPillButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.StatusPill
import com.example.ui.components.TonalElevatedSurface
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusWaitlist
import com.example.ui.theme.TabularMonoStyle
import com.example.ui.viewmodel.RailViewModel
import com.example.util.WhatsAppHelper

@Composable
fun MyBookingsScreen(
    viewModel: RailViewModel,
    onViewTicket: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalTabAccent.current
    val allBookings by viewModel.allBookings.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val bookings = if (currentUser?.isAdmin == true) allBookings
        else allBookings.filter { it.userMobile == currentUser?.mobile }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                enableTilt = false,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "My Trips",
                            style = MaterialTheme.typography.headlineSmall,
                            color = accent.primary
                        )
                        Text(
                            text = "Electronic reservation records & tickets",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.primary.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${bookings.size} Trips",
                            style = TabularMonoStyle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = accent.primary
                        )
                    }
                }
            }
        }

        if (bookings.isEmpty()) {
            item {
                TonalElevatedSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ConfirmationNumber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Bookings Found",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Reserve your train seats on the Search screen to view tickets here.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(bookings) { booking ->
                BookingCard(
                    booking = booking,
                    onViewTicket = { onViewTicket(booking.pnr) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(120.dp))
        }
    }
}

@Composable
fun BookingCard(
    booking: BookingEntity,
    onViewTicket: () -> Unit
) {
    val context = LocalContext.current
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current

    TonalElevatedSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.pnr}"),
        shape = RoundedCornerShape(22.dp),
        onClick = onViewTicket
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                            .background(accent.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Train,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PNR ${booking.pnr}",
                            style = TabularMonoStyle,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = accent.primary
                        )
                        Text(
                            text = "Train #${booking.trainNumber} • Class ${booking.coachClass}",
                            style = TabularMonoStyle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(status = booking.status)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Origin", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = booking.fromStationCode, style = TabularMonoStyle, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accent.primary,
                    modifier = Modifier.size(18.dp)
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Destination", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = booking.toStationCode, style = TabularMonoStyle, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = tokens.tonalBorder)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Journey Date", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = booking.journeyDate, style = TabularMonoStyle, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Fare Paid", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = "₹${booking.totalFare}", style = TabularMonoStyle, fontWeight = FontWeight.Black, fontSize = 15.sp, color = accent.primary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlossyPillButton(
                    onClick = {
                        val message = """
                            🎫 *RAILSMART E-TICKET*
                            📌 *PNR:* ${booking.pnr}
                            🚆 *Train:* #${booking.trainNumber}
                            📅 *Date:* ${booking.journeyDate}
                            🚩 *Route:* ${booking.fromStationCode} ➔ ${booking.toStationCode}
                            🏷️ *Class:* ${booking.coachClass} | *Fare:* ₹${booking.totalFare}
                            📋 *Status:* ${booking.status}
                            
                            Wish you a safe journey! 🚂
                        """.trimIndent()
                        WhatsAppHelper.openWhatsAppMessage(context, booking.userMobile, message)
                    },
                    accentColor = WhatsAppDarkGreen,
                    contentColor = Color(0xFF021A10),
                    minHeight = 38.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("whatsapp_booking_btn_${booking.pnr}")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (booking.status != "CANCELLED") {
                    OutlinedButton(
                        onClick = onViewTicket,
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWaitlist),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(38.dp)
                            .testTag("cancel_booking_btn_${booking.pnr}")
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cancel", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                GlossyPillButton(
                    onClick = onViewTicket,
                    minHeight = 38.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("view_booking_btn_${booking.pnr}")
                ) {
                    Text("Details", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
