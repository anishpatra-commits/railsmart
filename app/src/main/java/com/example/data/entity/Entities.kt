package com.example.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val code: String, // e.g. "NDLS"
    val name: String,             // e.g. "New Delhi"
    val city: String,             // e.g. "Delhi"
    val state: String,            // e.g. "Delhi"
    val zone: String              // e.g. "NR"
)

@Entity(tableName = "trains")
data class TrainEntity(
    @PrimaryKey val number: String, // e.g. "12301"
    val name: String,               // e.g. "Howrah Rajdhani Express"
    val fromStationCode: String,    // e.g. "HWH"
    val toStationCode: String,      // e.g. "NDLS"
    val departureTime: String,      // e.g. "16:50"
    val arrivalTime: String,        // e.g. "10:05"
    val durationMinutes: Int,       // e.g. 1035
    val runsOnDays: String,         // e.g. "Daily" or "Mon, Wed, Fri"
    val intermediateStops: String,  // comma-separated codes: "ASN, DHN, GAYA, DDU, PRYJ"
    val trainType: String,          // "RAJDHANI", "VANDE_BHARAT", "SUPERFAST", "EXPRESS"
    val baseFareSL: Int,            // Sleeper fare (0 if not available)
    val baseFare3A: Int,            // 3rd AC fare
    val baseFare2A: Int,            // 2nd AC fare
    val baseFare1A: Int,            // 1st AC fare
    val baseFareCC: Int             // AC Chair Car fare (0 if not available)
) {
    fun getAllRouteStationCodes(): List<String> {
        val stops = mutableListOf<String>()
        stops.add(fromStationCode.trim().uppercase())
        if (intermediateStops.isNotBlank()) {
            stops.addAll(
                intermediateStops.split(',')
                    .map { it.trim().uppercase() }
                    .filter { it.isNotEmpty() }
            )
        }
        stops.add(toStationCode.trim().uppercase())
        return stops
    }

    fun servesRoute(fromCode: String, toCode: String): Boolean {
        if (fromCode.equals(toCode, ignoreCase = true)) return false
        val stops = getAllRouteStationCodes()
        val fromIdx = stops.indexOf(fromCode.trim().uppercase())
        val toIdx = stops.indexOf(toCode.trim().uppercase())
        return fromIdx != -1 && toIdx != -1 && fromIdx < toIdx
    }

    fun getLowestFare(): Int {
        val fares = listOf(baseFareSL, baseFare3A, baseFare2A, baseFare1A, baseFareCC).filter { it > 0 }
        return fares.minOrNull() ?: 0
    }

    fun getFareForClass(coachClass: String): Int {
        return when (coachClass.uppercase()) {
            "1A" -> baseFare1A
            "2A" -> baseFare2A
            "3A" -> baseFare3A
            "SL" -> baseFareSL
            "CC" -> baseFareCC
            else -> 0
        }
    }

    fun runsOnDate(journeyDate: String): Boolean {
        val normalized = runsOnDays.trim()
        if (normalized.equals("Daily", ignoreCase = true) || normalized.isBlank()) return true
        return try {
            val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                isLenient = false
            }
            val parsed = format.parse(journeyDate.trim()) ?: return true
            val cal = java.util.Calendar.getInstance().apply { time = parsed }
            val dayToken = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                java.util.Calendar.MONDAY -> "mon"
                java.util.Calendar.TUESDAY -> "tue"
                java.util.Calendar.WEDNESDAY -> "wed"
                java.util.Calendar.THURSDAY -> "thu"
                java.util.Calendar.FRIDAY -> "fri"
                java.util.Calendar.SATURDAY -> "sat"
                java.util.Calendar.SUNDAY -> "sun"
                else -> return true
            }
            normalized.split(',').any { it.trim().lowercase(java.util.Locale.US).startsWith(dayToken) }
        } catch (_: Exception) {
            true
        }
    }
}

@Entity(
    tableName = "class_inventories",
    indices = [Index(value = ["trainNumber", "journeyDate", "coachClass"], unique = true)]
)
data class ClassInventoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainNumber: String,
    val journeyDate: String,        // YYYY-MM-DD
    val coachClass: String,         // "SL", "3A", "2A", "1A", "CC"
    val totalSeats: Int,            // e.g. 72
    val availableSeats: Int,        // e.g. 45
    val racSeats: Int,              // e.g. 0 (max 10% of total)
    val waitlistSeats: Int          // e.g. 0
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val pnr: String,    // 10 digits unique, e.g. "4829104812"
    val trainNumber: String,
    val journeyDate: String,        // YYYY-MM-DD
    val coachClass: String,
    val fromStationCode: String,
    val toStationCode: String,
    val totalFare: Double,
    val bookingTimestamp: Long,     // epoch millis
    val status: String,             // "CONFIRMED", "PARTIAL_CANCELLED", "CANCELLED"
    val userName: String,
    val userMobile: String,
    val userEmail: String,
    val paymentMethod: String,      // "UPI", "CARD"
    val transactionId: String
)

@Entity(
    tableName = "passengers",
    indices = [Index(value = ["pnr"])]
)
data class PassengerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pnr: String,
    val name: String,
    val age: Int,
    val gender: String,             // "M", "F", "O"
    val berthPreference: String,    // "LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER", "WINDOW", "NO_PREF"
    val bookingStatus: String,      // Status at booking time: "CNF", "RAC", "WL"
    val currentStatus: String,      // Live status: "CNF", "RAC", "WL", "CAN"
    val allocatedCoach: String,     // e.g. "B3", "S4", "RAC", "WL"
    val allocatedBerth: Int,        // e.g. 24 (or RAC/WL position number)
    val berthType: String,          // e.g. "Lower Berth", "Side Lower (RAC)"
    val isCancelled: Boolean = false
)

@Entity(tableName = "refunds")
data class RefundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pnr: String,
    val passengerId: Long,
    val passengerName: String,
    val cancellationTimestamp: Long,
    val originalFare: Double,
    val deductionPercentage: Int,   // e.g. 10, 25, 50, 100
    val clerkageFee: Double,        // e.g. 60.0
    val refundAmount: Double,
    val status: String              // "PROCESSED"
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pnr: String? = null,
    val title: String,
    val message: String,
    val type: String,               // "BOOKING", "PROMOTION", "CANCELLATION", "REMINDER", "SYSTEM"
    val timestamp: Long,
    val isRead: Boolean = false
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,             // "user" or "assistant"
    val message: String,
    val timestamp: Long
)

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true), Index(value = ["mobile"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val mobile: String,
    val password: String,
    val isAdmin: Boolean = false,
    val smsNotificationsEnabled: Boolean = true
)

