package com.example

import com.example.data.entity.ClassInventoryEntity
import com.example.service.PassengerInput
import com.example.service.RefundCalculator
import com.example.service.SeatAllocationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testConfirmedSeatAllocation() {
        val inventory = ClassInventoryEntity(
            id = 1,
            trainNumber = "12301",
            journeyDate = "2026-11-01",
            coachClass = "3A",
            totalSeats = 72,
            availableSeats = 10,
            racSeats = 0,
            waitlistSeats = 0
        )
        val passengers = listOf(
            PassengerInput("Passenger 1", 30, "M", "LOWER"),
            PassengerInput("Passenger 2", 28, "F", "UPPER")
        )

        val (updatedInv, seats) = SeatAllocationEngine.allocateSeats("3A", inventory, passengers)

        assertEquals(8, updatedInv.availableSeats)
        assertEquals(0, updatedInv.racSeats)
        assertEquals(2, seats.size)
        assertEquals("CNF", seats[0].bookingStatus)
        assertEquals("CNF", seats[1].bookingStatus)
        assertEquals("B2", seats[0].coach)
    }

    @Test
    fun testRacAndWaitlistAllocation() {
        // Zero available seats, 0 RAC
        val inventory = ClassInventoryEntity(
            id = 1,
            trainNumber = "12301",
            journeyDate = "2026-11-01",
            coachClass = "3A",
            totalSeats = 40,
            availableSeats = 0,
            racSeats = 3,
            waitlistSeats = 0
        )
        val passengers = listOf(
            PassengerInput("RAC Pax", 35, "M", "NO_PREF"),
            PassengerInput("WL Pax", 22, "F", "NO_PREF")
        )

        val (updatedInv, seats) = SeatAllocationEngine.allocateSeats("3A", inventory, passengers)

        assertEquals("RAC", seats[0].bookingStatus)
        assertEquals("WL", seats[1].bookingStatus)
        assertEquals(1, updatedInv.waitlistSeats)
    }

    @Test
    fun testRefundCalculationMoreThan48Hours() {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
        val depMillis = format.parse("2026-11-10 16:00")?.time ?: 0L
        val cancelTime = depMillis - (72 * 3600 * 1000L) // 72 hours before departure

        val calc = RefundCalculator.calculateRefund(
            journeyDate = "2026-11-10",
            departureTime = "16:00",
            originalFarePerPax = 1000.0,
            passengerStatus = "CNF",
            cancellationTimestamp = cancelTime
        )
        assertEquals(10, calc.deductionPercentage)
        assertEquals(60.0, calc.clerkageFee, 0.01)
        assertEquals(840.0, calc.refundAmountPerPax, 0.01)
    }

    @Test
    fun testWaitlistRefundCalculation() {
        val calc = RefundCalculator.calculateRefund(
            journeyDate = "2026-11-10",
            departureTime = "16:00",
            originalFarePerPax = 800.0,
            passengerStatus = "WL"
        )
        // Flat clerkage only for WL
        assertEquals(60.0, calc.clerkageFee, 0.01)
        assertEquals(740.0, calc.refundAmountPerPax, 0.01)
    }

    @Test
    fun testPasswordComplexityValidator() {
        // Less than 8 characters
        val tooShort = com.example.ui.viewmodel.RailViewModel.validatePasswordComplexity("Pass@1")
        assertEquals("Password must be at least 8 characters long.", tooShort)

        // Missing number
        val missingNum = com.example.ui.viewmodel.RailViewModel.validatePasswordComplexity("Password@")
        assertEquals("Password must contain at least one number (0-9).", missingNum)

        // Missing special character
        val missingSpecial = com.example.ui.viewmodel.RailViewModel.validatePasswordComplexity("Password123")
        assertEquals("Password must contain at least one special character (!@#$%^&*).", missingSpecial)

        // Valid password
        val valid = com.example.ui.viewmodel.RailViewModel.validatePasswordComplexity("Pass@word123")
        assertEquals(null, valid)

        // Demo passwords validity
        assertEquals(null, com.example.ui.viewmodel.RailViewModel.validatePasswordComplexity("User@123"))
        assertEquals(null, com.example.ui.viewmodel.RailViewModel.validatePasswordComplexity("Admin@123"))
    }

    @Test
    fun testTrainServesRouteMatching() {
        val train12302 = com.example.data.entity.TrainEntity(
            number = "12302",
            name = "New Delhi Howrah Rajdhani",
            fromStationCode = "NDLS",
            toStationCode = "HWH",
            departureTime = "16:55",
            arrivalTime = "09:55",
            durationMinutes = 1020,
            runsOnDays = "Daily",
            intermediateStops = "CNB,PRYJ,DDU,GAYA,DHN,ASN",
            trainType = "RAJDHANI",
            baseFareSL = 0,
            baseFare3A = 2050,
            baseFare2A = 2980,
            baseFare1A = 4850,
            baseFareCC = 0
        )

        // Direct full route
        assertTrue(train12302.servesRoute("NDLS", "HWH"))
        // Sub-route intermediate stops in sequence
        assertTrue(train12302.servesRoute("CNB", "GAYA"))
        assertTrue(train12302.servesRoute("NDLS", "DDU"))
        assertTrue(train12302.servesRoute("GAYA", "HWH"))

        // Reverse route should be false (train runs NDLS -> HWH, not HWH -> NDLS)
        org.junit.Assert.assertFalse(train12302.servesRoute("HWH", "NDLS"))
        org.junit.Assert.assertFalse(train12302.servesRoute("GAYA", "CNB"))

        // Same station should be false
        org.junit.Assert.assertFalse(train12302.servesRoute("NDLS", "NDLS"))

        // Station not on route
        org.junit.Assert.assertFalse(train12302.servesRoute("NDLS", "MMCT"))
    }

    @Test
    fun testTrainSortingLogic() {
        val trainFast = com.example.data.entity.TrainEntity(
            number = "22436",
            name = "Vande Bharat Express",
            fromStationCode = "NDLS",
            toStationCode = "BSB",
            departureTime = "06:00",
            arrivalTime = "14:00",
            durationMinutes = 480,
            runsOnDays = "Daily",
            intermediateStops = "CNB,PRYJ",
            trainType = "VANDE_BHARAT",
            baseFareSL = 0,
            baseFare3A = 0,
            baseFare2A = 0,
            baseFare1A = 3350,
            baseFareCC = 1750
        )

        val trainSlow = com.example.data.entity.TrainEntity(
            number = "12302",
            name = "New Delhi Howrah Rajdhani",
            fromStationCode = "NDLS",
            toStationCode = "HWH",
            departureTime = "16:55",
            arrivalTime = "09:55",
            durationMinutes = 1020,
            runsOnDays = "Daily",
            intermediateStops = "CNB,PRYJ,DDU,GAYA,DHN,ASN",
            trainType = "RAJDHANI",
            baseFareSL = 0,
            baseFare3A = 2050,
            baseFare2A = 2980,
            baseFare1A = 4850,
            baseFareCC = 0
        )

        val trains = listOf(trainSlow, trainFast)

        // Sorted by departure
        val sortedByDep = trains.sortedBy { it.departureTime }
        assertEquals("22436", sortedByDep[0].number)
        assertEquals("12302", sortedByDep[1].number)

        // Sorted by duration
        val sortedByDur = trains.sortedBy { it.durationMinutes }
        assertEquals("22436", sortedByDur[0].number)
        assertEquals("12302", sortedByDur[1].number)

        // Sorted by lowest fare
        val sortedByFare = trains.sortedBy { it.getLowestFare() }
        assertEquals(1750, sortedByFare[0].getLowestFare())
        assertEquals(2050, sortedByFare[1].getLowestFare())
    }
}
