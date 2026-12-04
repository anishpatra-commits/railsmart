package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.TrainEntity
import com.example.ui.components.QuotaBadge
import com.example.ui.theme.RailNavyContainer
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusWaitlist
import com.example.ui.viewmodel.RailViewModel
import java.util.Locale

@Composable
fun AdminScreen(
    viewModel: RailViewModel,
    modifier: Modifier = Modifier
) {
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
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "System metrics, quota management & train inventory",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(RailNavyPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Metrics Summary Cards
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
                    color = RailNavyPrimary,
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

        // Demo / Educational notice
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "ℹ️ Educational & Simulation Notice",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "All payments, PNR allocations, and SMS dispatches are simulated locally. You can adjust real-time class quotas below to test RAC and Waitlist overflow scenarios.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Real-Time Train Inventory Quotas List
        item {
            Text(
                text = "Train Quota Management (${searchResults.size} Trains Active)",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        items(searchResults) { result ->
            val train = result.train
            val invMap = result.inventories

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${train.number} ${train.name}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${train.fromStationCode} ➔ ${train.toStationCode}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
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
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Avail: ${inv.availableSeats} • RAC: ${inv.racSeats} • WL: ${inv.waitlistSeats}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                QuotaBadge(inventory = inv)
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = { editingInventory = inv },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Quota", tint = RailNavyPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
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
fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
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
    var availSeats by remember { mutableIntStateOf(inventory.availableSeats) }
    var racSeats by remember { mutableIntStateOf(inventory.racSeats) }
    var wlSeats by remember { mutableIntStateOf(inventory.waitlistSeats) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Edit Quota: ${inventory.trainNumber} (${inventory.coachClass})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RailNavyPrimary
                )
                Text(
                    text = "Date: ${inventory.journeyDate} • Total Capacity: ${inventory.totalSeats}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = availSeats.toString(),
                    onValueChange = { availSeats = it.toIntOrNull() ?: 0 },
                    label = { Text("Available Confirmed Seats") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = racSeats.toString(),
                    onValueChange = { racSeats = it.toIntOrNull() ?: 0 },
                    label = { Text("RAC Seats (Reservation Against Cancellation)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = wlSeats.toString(),
                    onValueChange = { wlSeats = it.toIntOrNull() ?: 0 },
                    label = { Text("Waitlist (WL) Seats") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.outlinedButtonColors()
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                inventory.copy(
                                    availableSeats = availSeats.coerceAtLeast(0),
                                    racSeats = racSeats.coerceAtLeast(0),
                                    waitlistSeats = wlSeats.coerceAtLeast(0)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary)
                    ) {
                        Text("Save Quota")
                    }
                }
            }
        }
    }
}
