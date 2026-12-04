package com.example

import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.TrainEntity
import com.example.service.PassengerInput
import com.example.service.RefundCalculator
import com.example.service.SeatAllocationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class RailBusinessLogicTest {

    private fun sampleTrain(runsOnDays: String = "Daily"): TrainEntity = TrainEntity(
        number = "12259",
        name = "Sealdah Bikaner Duronto",
        fromStationCode = "HWH",
        toStationCode = "NDLS",
        departureTime = "17:00",
        arrivalTime = "11:00",
        durationMinutes = 1080,
        runsOnDays = runsOnDays,
        intermediateStops = "DHN,DDU,CNB",
        trainType = "DURONTO",
        baseFareSL = 780,
        baseFare3A = 2120,
        baseFare2A = 3050,
        baseFare1A = 4990,
        baseFareCC = 0
    )

    @Test
    fun testTrainRunsOnDateMatching() {
        val dailyTrain = sampleTrain("Daily")
        assertTrue(dailyTrain.runsOnDate("2026-12-07")) // Monday
        assertTrue(dailyTrain.runsOnDate("2026-12-08")) // Tuesday

        val limitedTrain = sampleTrain("Mon, Wed, Thu, Sun")
        assertTrue(limitedTrain.runsOnDate("2026-12-07"))  // Mon
        assertFalse(limitedTrain.runsOnDate("2026-12-08")) // Tue
        assertTrue(limitedTrain.runsOnDate("2026-12-09"))  // Wed
        assertTrue(limitedTrain.runsOnDate("2026-12-10"))  // Thu
        assertFalse(limitedTrain.runsOnDate("2026-12-11")) // Fri
        assertFalse(limitedTrain.runsOnDate("2026-12-12")) // Sat
        assertTrue(limitedTrain.runsOnDate("2026-12-13"))  // Sun
    }

    @Test
    fun testGetFareForClass() {
        val train = sampleTrain()
        assertEquals(780, train.getFareForClass("SL"))
        assertEquals(2120, train.getFareForClass("3A"))
        assertEquals(3050, train.getFareForClass("2A"))
        assertEquals(4990, train.getFareForClass("1A"))
        assertEquals(0, train.getFareForClass("CC"))
        assertEquals(0, train.getFareForClass("UNKNOWN"))
    }

    @Test
    fun testSeatAllocationRespectsBerthPreferenceAndOccupiedSeats() {
        val inventory = ClassInventoryEntity(
            id = 1,
            trainNumber = "12301",
            journeyDate = "2026-12-15",
            coachClass = "3A",
            totalSeats = 72,
            availableSeats = 10,
            racSeats = 0,
            waitlistSeats = 0
        )
        // B2-1 is Lower Berth, B2-7 is Side Lower; mark B2-1 as already occupied
        val occupied = setOf("B2" to 1, "B2" to 2)
        val passengers = listOf(
            PassengerInput("Lower Pref", 62, "M", "LOWER"),
            PassengerInput("Side Lower Pref", 45, "F", "SIDE_LOWER")
        )

        val (updated, seats) = SeatAllocationEngine.allocateSeats(
            coachClass = "3A",
            inventory = inventory,
            passengers = passengers,
            occupiedSeats = occupied
        )

        assertEquals(8, updated.availableSeats)
        assertEquals("CNF", seats[0].bookingStatus)
        assertEquals("B2", seats[0].coach)
        assertEquals(4, seats[0].berthNumber) // Next Lower berth after B2-1
        assertEquals("Lower Berth", seats[0].berthType)

        assertEquals("B2", seats[1].coach)
        assertEquals(7, seats[1].berthNumber)
        assertEquals("Side Lower", seats[1].berthType)
        assertNotEquals(seats[0].berthNumber, seats[1].berthNumber)
    }

    @Test
    fun testSeatAllocationMultiCoachOverflowForSleeper() {
        val inventory = ClassInventoryEntity(
            id = 2,
            trainNumber = "12626",
            journeyDate = "2026-12-15",
            coachClass = "SL",
            totalSeats = 120,
            availableSeats = 50,
            racSeats = 0,
            waitlistSeats = 0
        )
        // Occupy all 72 seats in S3 so allocation moves to S1
        val s3Full = (1..72).map { "S3" to it }.toSet()
        val passengers = listOf(PassengerInput("Test Pax", 29, "M", "NO_PREF"))

        val (_, seats) = SeatAllocationEngine.allocateSeats(
            coachClass = "SL",
            inventory = inventory,
            passengers = passengers,
            occupiedSeats = s3Full
        )

        assertEquals("S1", seats[0].coach)
        assertEquals(1, seats[0].berthNumber)
    }

    @Test
    fun testRacReusesFreedRacNumbersWithoutCollision() {
        val inventory = ClassInventoryEntity(
            id = 3,
            trainNumber = "12301",
            journeyDate = "2026-12-15",
            coachClass = "3A",
            totalSeats = 72,
            availableSeats = 0,
            racSeats = 2,
            waitlistSeats = 0
        )
        // RAC 1 and RAC 3 are active; RAC 2 was freed
        val (_, seats) = SeatAllocationEngine.allocateSeats(
            coachClass = "3A",
            inventory = inventory,
            passengers = listOf(PassengerInput("RAC Next", 31, "F", "NO_PREF")),
            existingRacNumbers = setOf(1, 3)
        )

        assertEquals("RAC", seats[0].bookingStatus)
        assertEquals(2, seats[0].berthNumber)
    }

    @Test
    fun testRefundCalculatorAllTiers() {
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val depMillis = format.parse("2026-12-20 16:00")?.time ?: 0L

        // 12 to 48 hours: 25% + 60
        val calc24h = RefundCalculator.calculateRefund(
            journeyDate = "2026-12-20",
            departureTime = "16:00",
            originalFarePerPax = 2000.0,
            passengerStatus = "CNF",
            cancellationTimestamp = depMillis - (24 * 3600 * 1000L)
        )
        assertEquals(25, calc24h.deductionPercentage)
        assertEquals(60.0, calc24h.clerkageFee, 0.01)
        assertEquals(1440.0, calc24h.refundAmountPerPax, 0.01)

        // 4 to 12 hours: 50% + 60
        val calc8h = RefundCalculator.calculateRefund(
            journeyDate = "2026-12-20",
            departureTime = "16:00",
            originalFarePerPax = 2000.0,
            passengerStatus = "CNF",
            cancellationTimestamp = depMillis - (8 * 3600 * 1000L)
        )
        assertEquals(50, calc8h.deductionPercentage)
        assertEquals(940.0, calc8h.refundAmountPerPax, 0.01)

        // < 4 hours: 0 refund
        val calc2h = RefundCalculator.calculateRefund(
            journeyDate = "2026-12-20",
            departureTime = "16:00",
            originalFarePerPax = 2000.0,
            passengerStatus = "CNF",
            cancellationTimestamp = depMillis - (2 * 3600 * 1000L)
        )
        assertEquals(100, calc2h.deductionPercentage)
        assertEquals(0.0, calc2h.refundAmountPerPax, 0.01)

        // RAC flat clerkage
        val calcRac = RefundCalculator.calculateRefund(
            journeyDate = "2026-12-20",
            departureTime = "16:00",
            originalFarePerPax = 1000.0,
            passengerStatus = "RAC",
            cancellationTimestamp = depMillis - (2 * 3600 * 1000L)
        )
        assertEquals(940.0, calcRac.refundAmountPerPax, 0.01)
    }
}
