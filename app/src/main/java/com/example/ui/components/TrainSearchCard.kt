package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Train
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
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusAvailableBg
import com.example.ui.theme.TabularMonoStyle
import com.example.ui.viewmodel.TrainWithAvailability

@Composable
fun TrainSearchCard(
    trainWithAvail: TrainWithAvailability,
    onBookClass: (TrainEntity, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val train = trainWithAvail.train
    val invMap = trainWithAvail.inventories
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
    val isSubRoute = !trainWithAvail.isConnecting &&
        (trainWithAvail.searchedFromCode != train.fromStationCode ||
            trainWithAvail.searchedToCode != train.toStationCode)

    // Disciplined placement: clean tonal elevated card for list results (sharp typography, no glass soup)
    TonalElevatedSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("train_card_${train.number}"),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Train Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accent.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Train,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = train.number,
                                style = TabularMonoStyle,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = accent.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = train.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Runs: ${train.runsOnDays}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Train Type & NTES Badge
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (train.trainType == "VANDE_BHARAT") accent.secondary.copy(alpha = 0.18f)
                                else accent.primary.copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = train.trainType.replace("_", " "),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (train.trainType == "VANDE_BHARAT") accent.secondary else accent.primary
                        )
                    }

                    if (train.trainType == "RAJDHANI" || train.name.contains("Rajdhani", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StatusAvailableBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "✓ NTES Verified",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusAvailable
                            )
                        }
                    }
                }
            }

            if (isSubRoute) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Boarding & Alighting: ${trainWithAvail.searchedFromCode} ➔ ${trainWithAvail.searchedToCode} (Full route: ${train.fromStationCode} ➔ ${train.toStationCode})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent.primary
                    )
                }
            }

            if (trainWithAvail.isConnecting) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.secondary.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "🔄 Connecting Hub:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = accent.secondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${trainWithAvail.connectingHub?.name ?: "Junction"} (${trainWithAvail.connectingHub?.code ?: ""})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = accent.secondary
                            )
                        }
                        trainWithAvail.secondLegTrain?.let { t2 ->
                            Text(
                                text = "Leg 1: #${train.number} ${train.name} ➔ Leg 2: #${t2.number} ${t2.name}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Timings & Duration (Tabular Monospace)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = train.departureTime,
                        style = TabularMonoStyle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${train.fromStationCode} (${trainWithAvail.fromStation?.city ?: ""})",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${train.durationMinutes / 60}h ${train.durationMinutes % 60}m",
                        style = TabularMonoStyle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(1.5.dp)
                                .background(tokens.tonalBorder)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(1.5.dp)
                                .background(tokens.tonalBorder)
                        )
                    }
                    Text(
                        text = "${train.intermediateStops.split(',').filter { it.isNotBlank() }.size} Stops",
                        style = TabularMonoStyle,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = train.arrivalTime,
                        style = TabularMonoStyle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${train.toStationCode} (${trainWithAvail.toStation?.city ?: ""})",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = tokens.tonalBorder)
            Spacer(modifier = Modifier.height(12.dp))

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
                    color = accent.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableClasses.forEach { (cClass, fare) ->
                        ClassQuotaCard(
                            coachClass = cClass,
                            fare = fare,
                            inventory = invMap[cClass],
                            onClick = { onBookClass(train, cClass, trainWithAvail.searchedFromCode, hubCode) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Leg 2: #${t2.number} ${t2.name} ($hubCode ➔ ${trainWithAvail.searchedToCode})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent.secondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    leg2Classes.forEach { (cClass, fare) ->
                        ClassQuotaCard(
                            coachClass = cClass,
                            fare = fare,
                            inventory = trainWithAvail.secondLegInventories[cClass],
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
                        ClassQuotaCard(
                            coachClass = cClass,
                            fare = fare,
                            inventory = invMap[cClass],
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
    val accent = LocalTabAccent.current
    LiquidGlassSurface(
        modifier = modifier
            .width(122.dp)
            .testTag("class_card_${coachClass}"),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        contentPadding = PaddingValues(11.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = coachClass,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = accent.primary
                )
                Text(
                    text = "₹$fare",
                    style = TabularMonoStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(7.dp))
            QuotaBadge(inventory = inventory)

            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = "Tap to Book ➔",
                fontSize = 10.sp,
                color = accent.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
