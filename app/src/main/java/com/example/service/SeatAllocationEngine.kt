package com.example.service

import com.example.data.entity.ClassInventoryEntity
import kotlin.math.ceil

data class PassengerInput(
    val name: String,
    val age: Int,
    val gender: String,
    val berthPreference: String
)

data class AllocatedSeat(
    val bookingStatus: String, // "CNF", "RAC", "WL"
    val currentStatus: String, // "CNF", "RAC", "WL"
    val coach: String,         // "B2", "S3", "RAC", "WL"
    val berthNumber: Int,      // Seat number or position
    val berthType: String      // "Lower Berth", "Side Lower (RAC)", etc.
)

object SeatAllocationEngine {

    private fun coachPrefixesForClass(coachClass: String, totalSeats: Int): Pair<List<String>, Int> {
        return when (coachClass) {
            "1A" -> listOf("H1", "H2") to 24
            "2A" -> listOf("A1", "A2") to 48
            "3A" -> listOf("B2", "B1", "B3") to 72
            "SL" -> listOf("S3", "S1", "S2") to 72
            "CC" -> listOf("C1", "C2") to 78
            else -> listOf("D1", "D2") to totalSeats.coerceAtLeast(1)
        }
    }

    private fun matchesPreference(berthType: String, preference: String): Boolean {
        return when (preference.uppercase()) {
            "LOWER" -> berthType.startsWith("Lower", ignoreCase = true)
            "MIDDLE" -> berthType.startsWith("Middle", ignoreCase = true)
            "UPPER" -> berthType.startsWith("Upper", ignoreCase = true)
            "SIDE_LOWER" -> berthType.startsWith("Side Lower", ignoreCase = true)
            "SIDE_UPPER" -> berthType.startsWith("Side Upper", ignoreCase = true)
            "WINDOW" -> berthType.startsWith("Window", ignoreCase = true)
            "AISLE" -> berthType.startsWith("Aisle", ignoreCase = true)
            else -> false
        }
    }

    fun allocateSeats(
        coachClass: String,
        inventory: ClassInventoryEntity,
        passengers: List<PassengerInput>,
        occupiedSeats: Set<Pair<String, Int>> = emptySet(),
        existingRacNumbers: Set<Int> = emptySet()
    ): Pair<ClassInventoryEntity, List<AllocatedSeat>> {
        var currentAvail = inventory.availableSeats
        var currentRac = inventory.racSeats
        var currentWl = inventory.waitlistSeats
        val totalSeats = inventory.totalSeats
        val maxRac = ceil(totalSeats * 0.10).toInt().coerceAtLeast(4)

        val (coaches, seatsPerCoach) = coachPrefixesForClass(coachClass, totalSeats)
        val usedSeats = occupiedSeats.toMutableSet()
        val usedRacNumbers = existingRacNumbers.toMutableSet()

        // Build ordered pool of candidate (coach, berthNum, berthType) up to totalSeats
        val seatPool = mutableListOf<Triple<String, Int, String>>()
        var remaining = totalSeats
        for (coach in coaches) {
            if (remaining <= 0) break
            val countInCoach = minOf(seatsPerCoach, remaining)
            for (seatNum in 1..countInCoach) {
                val bType = determineBerthType(coachClass, seatNum, "NO_PREF")
                seatPool.add(Triple(coach, seatNum, bType))
            }
            remaining -= countInCoach
        }
        // Fallback if totalSeats exceeds predefined coaches
        var extraCoachIdx = coaches.size + 1
        while (remaining > 0) {
            val coach = "${coaches.first().first()}$extraCoachIdx"
            val countInCoach = minOf(seatsPerCoach, remaining)
            for (seatNum in 1..countInCoach) {
                seatPool.add(Triple(coach, seatNum, determineBerthType(coachClass, seatNum, "NO_PREF")))
            }
            remaining -= countInCoach
            extraCoachIdx++
        }

        val results = mutableListOf<AllocatedSeat>()

        for (passenger in passengers) {
            when {
                currentAvail > 0 -> {
                    // Prefer an unoccupied seat matching berthPreference, else first unoccupied seat
                    val preferredSeat = if (passenger.berthPreference != "NO_PREF") {
                        seatPool.firstOrNull { (coach, num, bType) ->
                            (coach to num) !in usedSeats && matchesPreference(bType, passenger.berthPreference)
                        }
                    } else null

                    val chosen = preferredSeat ?: seatPool.firstOrNull { (coach, num, _) ->
                        (coach to num) !in usedSeats
                    } ?: Triple(coaches.first(), (totalSeats - currentAvail + 1).coerceAtLeast(1), determineBerthType(coachClass, totalSeats - currentAvail + 1, passenger.berthPreference))

                    usedSeats.add(chosen.first to chosen.second)
                    results.add(
                        AllocatedSeat(
                            bookingStatus = "CNF",
                            currentStatus = "CNF",
                            coach = chosen.first,
                            berthNumber = chosen.second,
                            berthType = chosen.third
                        )
                    )
                    currentAvail--
                }
                currentRac < maxRac -> {
                    // RAC Seat (Reservation Against Cancellation)
                    currentRac++
                    val racNum = if (existingRacNumbers.isEmpty()) {
                        currentRac
                    } else {
                        (1..maxRac).firstOrNull { it !in usedRacNumbers } ?: currentRac
                    }
                    usedRacNumbers.add(racNum)
                    results.add(
                        AllocatedSeat(
                            bookingStatus = "RAC",
                            currentStatus = "RAC",
                            coach = "RAC",
                            berthNumber = racNum,
                            berthType = "Side Lower (RAC $racNum)"
                        )
                    )
                }
                else -> {
                    // Waitlist
                    currentWl++
                    results.add(
                        AllocatedSeat(
                            bookingStatus = "WL",
                            currentStatus = "WL",
                            coach = "WL",
                            berthNumber = currentWl,
                            berthType = "Waitlist #$currentWl"
                        )
                    )
                }
            }
        }

        val updatedInventory = inventory.copy(
            availableSeats = currentAvail,
            racSeats = currentRac,
            waitlistSeats = currentWl
        )

        return Pair(updatedInventory, results)
    }

    private fun determineBerthType(coachClass: String, seatNumber: Int, preference: String): String {
        return when (coachClass) {
            "3A", "SL" -> {
                val mod = seatNumber % 8
                when (mod) {
                    1, 4 -> "Lower Berth"
                    2, 5 -> "Middle Berth"
                    3, 6 -> "Upper Berth"
                    7 -> "Side Lower"
                    0 -> "Side Upper"
                    else -> "Berth $seatNumber"
                }
            }
            "2A" -> {
                val mod = seatNumber % 6
                when (mod) {
                    1, 3 -> "Lower Berth"
                    2, 4 -> "Upper Berth"
                    5 -> "Side Lower"
                    0 -> "Side Upper"
                    else -> "Berth $seatNumber"
                }
            }
            "1A" -> {
                if (seatNumber % 2 == 1) "Lower Berth (Cabin)" else "Upper Berth (Cabin)"
            }
            "CC" -> {
                val mod = seatNumber % 5
                when (mod) {
                    1, 5 -> "Window Seat"
                    2, 4 -> "Middle Seat"
                    3, 0 -> "Aisle Seat"
                    else -> "Seat $seatNumber"
                }
            }
            else -> "Seat $seatNumber"
        }
    }
}
