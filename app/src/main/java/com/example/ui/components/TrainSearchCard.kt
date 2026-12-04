package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.RailNavyContainer
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.RailSaffronContainer
import com.example.ui.theme.RailSaffronOnContainer
import com.example.ui.viewmodel.TrainWithAvailability

@Composable
fun TrainSearchCard(
    trainWithAvail: TrainWithAvailability,
    onBookClass: (TrainEntity, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val train = trainWithAvail.train
    val invMap = trainWithAvail.inventories
    val isSubRoute = !trainWithAvail.isConnecting &&
        (trainWithAvail.searchedFromCode != train.fromStationCode ||
            trainWithAvail.searchedToCode != train.toStationCode)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("train_card_${train.number}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Train Header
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
                            .background(RailNavyContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Train,
                            contentDescription = null,
                            tint = RailNavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${train.number} ${train.name}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Runs: ${train.runsOnDays}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Train Type & Verification Tags
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (train.trainType == "VANDE_BHARAT") RailSaffronContainer
                                else RailNavyContainer
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = train.trainType.replace("_", " "),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (train.trainType == "VANDE_BHARAT") RailSaffronOnContainer else RailNavyPrimary
                        )
                    }

                    if (train.trainType == "RAJDHANI" || train.name.contains("Rajdhani", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFE8F5E9))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "✓ NTES Verified",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                }
            }

            if (isSubRoute) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(RailNavyContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Boarding & Alighting: ${trainWithAvail.searchedFromCode} ➔ ${trainWithAvail.searchedToCode} (Full route: ${train.fromStationCode} ➔ ${train.toStationCode})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RailNavyPrimary
                    )
                }
            }

            if (trainWithAvail.isConnecting) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(RailSaffronContainer.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "🔄 Connecting Hub Junction:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF5A2500)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${trainWithAvail.connectingHub?.name ?: "Junction"} (${trainWithAvail.connectingHub?.code ?: ""})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = Color(0xFF5A2500)
                            )
                        }
                        trainWithAvail.secondLegTrain?.let { t2 ->
                            Text(
                                text = "Leg 1: #${train.number} ${train.name} ➔ Leg 2: #${t2.number} ${t2.name}",
                                fontSize = 10.sp,
                                color = Color(0xFF5A2500)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Timings & Duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = train.departureTime,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${train.fromStationCode} (${trainWithAvail.fromStation?.city ?: ""})",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${train.durationMinutes / 60}h ${train.durationMinutes % 60}m",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = RailNavyPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(2.dp)
                                .background(Color.LightGray)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = RailNavyPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(2.dp)
                                .background(Color.LightGray)
                        )
                    }
                    Text(
                        text = "${train.intermediateStops.split(',').size} Stops",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = train.arrivalTime,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${train.toStationCode} (${trainWithAvail.toStation?.city ?: ""})",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Classes & Availability Horizontal Row
            val availableClasses = listOf(
                "1A" to train.baseFare1A,
                "2A" to train.baseFare2A,
                "3A" to train.baseFare3A,
                "SL" to train.baseFareSL,
                "CC" to train.baseFareCC
            ).filter { it.second > 0 }

            if (trainWithAvail.isConnecting && trainWithAvail.secondLegTrain != null) {
                val hubCode = trainWithAvail.connectingHub?.code ?: train.toStationCode
                val t2 = trainWithAvail.secondLegTrain
                val leg2Classes = listOf(
                    "1A" to t2.baseFare1A,
                    "2A" to t2.baseFare2A,
                    "3A" to t2.baseFare3A,
                    "SL" to t2.baseFareSL,
                    "CC" to t2.baseFareCC
                ).filter { it.second > 0 }

                Text(
                    text = "Leg 1: #${train.number} (${trainWithAvail.searchedFromCode} ➔ $hubCode)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableClasses.forEach { (cClass, fare) ->
                        val inv = invMap[cClass]
                        ClassQuotaCard(
                            coachClass = cClass,
                            fare = fare,
                            inventory = inv,
                            onClick = { onBookClass(train, cClass, trainWithAvail.searchedFromCode, hubCode) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Leg 2: #${t2.number} ${t2.name} ($hubCode ➔ ${trainWithAvail.searchedToCode})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    leg2Classes.forEach { (cClass, fare) ->
                        val inv = trainWithAvail.secondLegInventories[cClass]
                        ClassQuotaCard(
                            coachClass = cClass,
                            fare = fare,
                            inventory = inv,
                            onClick = { onBookClass(t2, cClass, hubCode, trainWithAvail.searchedToCode) }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableClasses.forEach { (cClass, fare) ->
                        val inv = invMap[cClass]
                        ClassQuotaCard(
                            coachClass = cClass,
                            fare = fare,
                            inventory = inv,
                            onClick = {
                                onBookClass(
                                    train,
                                    cClass,
                                    trainWithAvail.searchedFromCode,
                                    trainWithAvail.searchedToCode
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClassQuotaCard(
    coachClass: String,
    fare: Int,
    inventory: ClassInventoryEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(115.dp)
            .clickable { onClick() }
            .testTag("class_card_${coachClass}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = coachClass,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = RailNavyPrimary
                )
                Text(
                    text = "₹$fare",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            QuotaBadge(inventory = inventory)

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap to Book",
                fontSize = 10.sp,
                color = RailNavyPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
