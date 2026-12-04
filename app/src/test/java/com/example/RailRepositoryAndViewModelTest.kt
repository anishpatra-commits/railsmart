package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.BookingEntity
import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.PassengerEntity
import com.example.data.repository.RailRepository
import com.example.data.seed.DatabaseSeeder
import com.example.service.ChatbotService
import com.example.service.PassengerInput
import com.example.ui.viewmodel.RailViewModel
import com.example.ui.viewmodel.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RailRepositoryAndViewModelTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: RailRepository

    private fun futureDate(daysAhead: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysAhead) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RailRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testSeederSeedsStationsTrainsUsersWithoutDemoBooking() = runBlocking {
        // Insert legacy demo PNR first to verify cleanup removes it
        database.bookingDao().insertBooking(
            BookingEntity(
                pnr = "4829104812",
                trainNumber = "12301",
                journeyDate = "2026-12-20",
                coachClass = "3A",
                fromStationCode = "HWH",
                toStationCode = "NDLS",
                totalFare = 2050.0,
                bookingTimestamp = 1000L,
                status = "CONFIRMED",
                userName = "Legacy",
                userMobile = "9876543210",
                userEmail = "legacy@railsmart.in",
                paymentMethod = "UPI",
                transactionId = "TXN_LEGACY"
            )
        )

        DatabaseSeeder.seedDatabaseIfEmpty(database)

        assertNull(repository.getBookingByPnr("4829104812"))
        assertEquals(30, database.stationDao().getStationCount())
        assertEquals(20, database.trainDao().getTrainCount())
        assertEquals(2, database.userDao().getUserCount())
        assertTrue(repository.allBookings.first().isEmpty())
    }

    @Test
    fun testAtomicBookingAndNoSeatCollisionAcrossBookings() = runBlocking {
        DatabaseSeeder.seedDatabaseIfEmpty(database)
        val date = futureDate(10)

        val res1 = repository.createBooking(
            trainNumber = "12302",
            journeyDate = date,
            coachClass = "3A",
            fromStationCode = "NDLS",
            toStationCode = "HWH",
            passengersInput = listOf(PassengerInput("Alice", 28, "F", "LOWER")),
            userName = "Alice",
            userMobile = "9876543210",
            userEmail = "user@railsmart.in",
            paymentMethod = "UPI"
        )
        assertTrue(res1.isSuccess)
        val booking1 = res1.getOrThrow()
        assertEquals(10, booking1.pnr.length)

        val res2 = repository.createBooking(
            trainNumber = "12302",
            journeyDate = date,
            coachClass = "3A",
            fromStationCode = "NDLS",
            toStationCode = "HWH",
            passengersInput = listOf(PassengerInput("Bob", 30, "M", "LOWER")),
            userName = "Bob",
            userMobile = "9123456789",
            userEmail = "bob@railsmart.in",
            paymentMethod = "CARD"
        )
        assertTrue(res2.isSuccess)
        val booking2 = res2.getOrThrow()

        val pax1 = repository.getPassengersList(booking1.pnr).first()
        val pax2 = repository.getPassengersList(booking2.pnr).first()
        assertNotEquals(pax1.allocatedCoach to pax1.allocatedBerth, pax2.allocatedCoach to pax2.allocatedBerth)
    }

    @Test
    fun testCancellationWaitlistPromotionCascade() = runBlocking {
        DatabaseSeeder.seedDatabaseIfEmpty(database)
        val date = futureDate(20)

        // Force tight quota: 1 CNF available, 0 RAC, 0 WL
        val existingInv = repository.getInventory("12302", date, "3A")!!
        repository.updateInventory(existingInv.copy(availableSeats = 1, racSeats = 0, waitlistSeats = 0))

        // Booking 1 -> CNF
        val b1 = repository.createBooking(
            "12302", date, "3A", "NDLS", "HWH",
            listOf(PassengerInput("Confirmed Pax", 35, "M", "LOWER")),
            "Confirmed Pax", "9876543210", "user@railsmart.in", "UPI"
        ).getOrThrow()

        // Fill RAC up to maxRac (8 for totalSeats=72) and add 1 WL
        val maxRac = kotlin.math.ceil(existingInv.totalSeats * 0.10).toInt().coerceAtLeast(4)
        val racInputs = (1..maxRac).map { PassengerInput("RAC Pax $it", 25, "M", "NO_PREF") }
        val bRac = repository.createBooking(
            "12302", date, "3A", "NDLS", "HWH",
            racInputs.take(6),
            "RAC Group", "9111111111", "rac@railsmart.in", "UPI"
        ).getOrThrow()
        val bRac2 = repository.createBooking(
            "12302", date, "3A", "NDLS", "HWH",
            racInputs.drop(6) + PassengerInput("Waitlist Pax", 24, "F", "NO_PREF"),
            "WL Group", "9222222222", "wl@railsmart.in", "UPI"
        ).getOrThrow()

        val wlPaxBefore = repository.getPassengersList(bRac2.pnr).last()
        assertEquals("WL", wlPaxBefore.currentStatus)

        // Cancel confirmed passenger -> top RAC promoted to CNF, top WL promoted to RAC
        val cnfPax = repository.getPassengersList(b1.pnr).first()
        val cancelRes = repository.cancelPassengers(b1.pnr, listOf(cnfPax.id))
        assertTrue(cancelRes.isSuccess)

        val updatedB1 = repository.getBookingByPnr(b1.pnr)!!
        assertEquals("CANCELLED", updatedB1.status)

        val firstRacAfter = repository.getPassengersList(bRac.pnr).first()
        assertEquals("CNF", firstRacAfter.currentStatus)
        assertEquals(cnfPax.allocatedCoach, firstRacAfter.allocatedCoach)
        assertEquals(cnfPax.allocatedBerth, firstRacAfter.allocatedBerth)

        val wlPaxAfter = repository.getPassengersList(bRac2.pnr).last()
        assertEquals("RAC", wlPaxAfter.currentStatus)
    }

    @Test
    fun testChatbotEnforcesPnrUserScoping() = runBlocking {
        DatabaseSeeder.seedDatabaseIfEmpty(database)
        val date = futureDate(12)
        val booking = repository.createBooking(
            "12302", date, "3A", "NDLS", "HWH",
            listOf(PassengerInput("Owner Pax", 30, "M", "LOWER")),
            "Rahul", "9876543210", "user@railsmart.in", "UPI"
        ).getOrThrow()

        val owner = database.userDao().getUserByEmail("user@railsmart.in")!!
        val admin = database.userDao().getUserByEmail("admin@railsmart.in")!!
        val guest = repository.getOrCreateGuestUser()
        val chatbot = ChatbotService(repository)

        val ownerReply = chatbot.processMessage("Check PNR ${booking.pnr}", owner)
        assertTrue(ownerReply.contains(booking.pnr))
        assertTrue(ownerReply.contains("Owner Pax"))

        val guestReply = chatbot.processMessage("Check PNR ${booking.pnr}", guest)
        assertTrue(guestReply.contains("different passenger"))

        val adminReply = chatbot.processMessage("Check PNR ${booking.pnr}", admin)
        assertTrue(adminReply.contains("Owner Pax"))
    }

    @Test
    fun testRegistrationAndAuthAndThemePersistence() = runBlocking {
        DatabaseSeeder.seedDatabaseIfEmpty(database)

        val regRes = repository.register("Anish Kumar", "anish@example.com", "9811122233", "Secret@123")
        assertTrue(regRes.isSuccess)

        val dupRes = repository.register("Anish Two", "anish@example.com", "9811122244", "Secret@123")
        assertTrue(dupRes.isFailure)

        val loginOk = repository.login("anish@example.com", "Secret@123")
        assertTrue(loginOk.isSuccess)

        val loginBad = repository.login("anish@example.com", "Wrong@123")
        assertTrue(loginBad.isFailure)

        // Verify Obsidian Fluid Dark Mode default & ThemeMode persistence via SharedPreferences
        val app = context.applicationContext as Application
        val vm1 = RailViewModel(app)
        assertNull(vm1.currentUser.value) // Starts signed out
        assertEquals(ThemeMode.DARK, vm1.themeMode.value)
        vm1.setThemeMode(ThemeMode.LIGHT)

        val vm2 = RailViewModel(app)
        assertEquals(ThemeMode.LIGHT, vm2.themeMode.value)
        vm2.setThemeMode(ThemeMode.DARK)
    }
}
