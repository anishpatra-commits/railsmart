package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.StationEntity
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusAvailableBg
import com.example.ui.theme.StatusRAC
import com.example.ui.theme.StatusRACBg
import com.example.ui.theme.StatusWaitlist
import com.example.ui.theme.StatusWaitlistBg

@Composable
fun QuotaBadge(
    inventory: ClassInventoryEntity?,
    modifier: Modifier = Modifier
) {
    if (inventory == null) {
        BadgeContainer(
            text = "NOT RUN",
            bg = Color(0xFFECEFF1),
            textColor = Color(0xFF546E7A),
            modifier = modifier
        )
        return
    }

    val maxRac = kotlin.math.ceil(inventory.totalSeats * 0.10).toInt().coerceAtLeast(4)

    when {
        inventory.availableSeats > 0 -> {
            BadgeContainer(
                text = "AVL ${inventory.availableSeats}",
                bg = StatusAvailableBg,
                textColor = StatusAvailable,
                modifier = modifier
            )
        }
        inventory.waitlistSeats > 0 || inventory.racSeats >= maxRac -> {
            BadgeContainer(
                text = "WL ${inventory.waitlistSeats.coerceAtLeast(1)}",
                bg = StatusWaitlistBg,
                textColor = StatusWaitlist,
                modifier = modifier
            )
        }
        inventory.racSeats > 0 -> {
            BadgeContainer(
                text = "RAC ${inventory.racSeats}",
                bg = StatusRACBg,
                textColor = StatusRAC,
                modifier = modifier
            )
        }
        else -> {
            BadgeContainer(
                text = "RAC 1",
                bg = StatusRACBg,
                textColor = StatusRAC,
                modifier = modifier
            )
        }
    }
}

@Composable
fun StatusPill(
    status: String,
    modifier: Modifier = Modifier
) {
    val (bg, textColor) = when (status) {
        "CNF", "CONFIRMED" -> StatusAvailableBg to StatusAvailable
        "RAC" -> StatusRACBg to StatusRAC
        "WL", "WAITLIST" -> StatusWaitlistBg to StatusWaitlist
        "CAN", "CANCELLED", "PARTIAL_CANCELLED" -> Color(0xFFECEFF1) to Color(0xFF546E7A)
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    BadgeContainer(
        text = status,
        bg = bg,
        textColor = textColor,
        modifier = modifier
    )
}

@Composable
private fun BadgeContainer(
    text: String,
    bg: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationPickerDialog(
    title: String,
    stations: List<StationEntity>,
    onStationSelected: (StationEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(searchQuery, stations) {
        if (searchQuery.isBlank()) stations else {
            stations.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.code.contains(searchQuery, ignoreCase = true) ||
                it.city.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = RailNavyPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close dialog")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by station name or code (e.g. NDLS)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("station_search_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .height(320.dp)
                        .fillMaxWidth()
                ) {
                    items(filtered) { station ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    onStationSelected(station)
                                    onDismiss()
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(RailNavyPrimary.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = station.code.take(3),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = RailNavyPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${station.name} (${station.code})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "${station.city}, ${station.state} • ${station.zone}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
