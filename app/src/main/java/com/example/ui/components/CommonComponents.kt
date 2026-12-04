package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusAvailableBg
import com.example.ui.theme.StatusRAC
import com.example.ui.theme.StatusRACBg
import com.example.ui.theme.StatusWaitlist
import com.example.ui.theme.StatusWaitlistBg
import com.example.ui.theme.TabularMonoStyle

@Composable
fun QuotaBadge(
    inventory: ClassInventoryEntity?,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    if (inventory == null) {
        BadgeContainer(
            text = "NOT RUN",
            bg = if (tokens.isDark) Color(0x1E94A3B8) else Color(0xFFECEFF1),
            textColor = if (tokens.isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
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
    val tokens = LocalGlassTokens.current
    val (bg, textColor) = when (status) {
        "CNF", "CONFIRMED" -> StatusAvailableBg to StatusAvailable
        "RAC" -> StatusRACBg to StatusRAC
        "WL", "WAITLIST" -> StatusWaitlistBg to StatusWaitlist
        "CAN", "CANCELLED", "PARTIAL_CANCELLED" -> {
            if (tokens.isDark) Color(0x2294A3B8) to Color(0xFFCBD5E1)
            else Color(0xFFECEFF1) to Color(0xFF475569)
        }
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
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = TabularMonoStyle,
            fontSize = 11.sp,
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
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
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
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            enableTilt = false,
            tintColor = if (tokens.isDark) Color(0xEE0B1020) else Color(0xF5FFFFFF),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close dialog")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search station name or code (e.g. NDLS)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("station_search_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .height(320.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered) { station ->
                        TonalElevatedSurface(
                            shape = RoundedCornerShape(16.dp),
                            onClick = {
                                onStationSelected(station)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(accent.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = station.code.take(4),
                                        style = TabularMonoStyle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = accent.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${station.name} (${station.code})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${station.city}, ${station.state} • ${station.zone}",
                                        fontSize = 11.sp,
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
