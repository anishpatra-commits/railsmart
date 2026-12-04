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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.BasicAlertDialog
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.ClassInventoryEntity
import com.example.ui.components.GlossyPillButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.QuotaBadge
import com.example.ui.components.TonalElevatedSurface
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusWaitlist
import com.example.ui.theme.TabularMonoStyle
import com.example.ui.viewmodel.RailViewModel
import java.util.Locale

@Composable
fun AdminScreen(
    viewModel: RailViewModel,
    modifier: Modifier = Modifier
) {
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
    val totalRevenue by viewModel.totalRevenue.collectAsState()
    val totalBookings by viewModel.totalBookingsCount.collectAsState()
    val totalCancellations by viewModel.cancellationsCount.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    var editingInventory by remember { mutableStateOf<ClassInventoryEntity?>(null) }

    if (editingInventory != null) {
        EditInventoryDialog(
            inventory = editingInventory!!,
            onSave = { updated ->
                viewModel.updateInventoryByAdmin(updated)
                editingInventory = null
            },
            onDismiss = { editingInventory = null }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Admin Console",
                        style = MaterialTheme.typography.headlineSmall,
                        color = accent.primary
                    )
                    Text(
                        text = "System metrics, quota management & train inventory",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.primary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = accent.primary, modifier = Modifier.size(21.dp))
                }
            }
        }

        // Liquid Glass Hero KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    title = "Revenue",
                    value = "₹${String.format(Locale.US, "%.0f", totalRevenue ?: 0.0)}",
                    icon = Icons.Default.AttachMoney,
                    color = StatusAvailable,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Bookings",
                    value = totalBookings.toString(),
                    icon = Icons.Default.ConfirmationNumber,
                    color = accent.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Cancelled",
                    value = totalCancellations.toString(),
                    icon = Icons.Default.Cancel,
                    color = StatusWaitlist,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            TonalElevatedSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ℹ️ Simulation Control Notice",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = accent.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Adjust class quotas below to test live AVL, RAC, and Waitlist overflow cascades.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Train Quota Management (${searchResults.size} Active)",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(searchResults) { result ->
            val train = result.train
            val invMap = result.inventories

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
                            text = "${train.number} ${train.name}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = accent.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${train.fromStationCode} ➔ ${train.toStationCode}",
                            style = TabularMonoStyle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = tokens.tonalBorder)
                    Spacer(modifier = Modifier.height(8.dp))

                    invMap.values.forEach { inv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Class ${inv.coachClass} (Total: ${inv.totalSeats})",
                                    style = TabularMonoStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Avail: ${inv.availableSeats} • RAC: ${inv.racSeats} • WL: ${inv.waitlistSeats}",
                                    style = TabularMonoStyle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                QuotaBadge(inventory = inv)
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = { editingInventory = inv },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Quota", tint = accent.primary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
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
fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = TabularMonoStyle,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(text = title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditInventoryDialog(
    inventory: ClassInventoryEntity,
    onSave: (ClassInventoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
    var availSeats by remember { mutableIntStateOf(inventory.availableSeats) }
    var racSeats by remember { mutableIntStateOf(inventory.racSeats) }
    var wlSeats by remember { mutableIntStateOf(inventory.waitlistSeats) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            enableTilt = false,
            tintColor = if (tokens.isDark) Color(0xF00B1020) else Color(0xF8FFFFFF),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Edit Quota: ${inventory.trainNumber} (${inventory.coachClass})",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.primary
                )
                Text(
                    text = "Date: ${inventory.journeyDate} • Total Capacity: ${inventory.totalSeats}",
                    style = TabularMonoStyle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = availSeats.toString(),
                    onValueChange = { availSeats = it.toIntOrNull() ?: 0 },
                    label = { Text("Available Confirmed Seats") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = TabularMonoStyle,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = racSeats.toString(),
                    onValueChange = { racSeats = it.toIntOrNull() ?: 0 },
                    label = { Text("RAC Seats Issued") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = TabularMonoStyle,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = wlSeats.toString(),
                    onValueChange = { wlSeats = it.toIntOrNull() ?: 0 },
                    label = { Text("Waitlist (WL) Seats Issued") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = TabularMonoStyle,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlossyPillButton(
                        onClick = {
                            onSave(
                                inventory.copy(
                                    availableSeats = availSeats.coerceAtLeast(0),
                                    racSeats = racSeats.coerceAtLeast(0),
                                    waitlistSeats = wlSeats.coerceAtLeast(0)
                                )
                            )
                        },
                        minHeight = 42.dp
                    ) {
                        Text("Save Quota", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
