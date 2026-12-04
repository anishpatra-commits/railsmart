package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.BookingEntity
import com.example.data.entity.ChatMessageEntity
import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.NotificationEntity
import com.example.data.entity.PassengerEntity
import com.example.data.entity.RefundEntity
import com.example.data.entity.StationEntity
import com.example.data.entity.TrainEntity
import com.example.data.entity.UserEntity
import com.example.service.PassengerInput
import com.example.service.RefundCalculation
import com.example.service.RefundCalculator
import com.example.service.SeatAllocationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RailRepository(private val database: AppDatabase) {

    val allStations: Flow<List<StationEntity>> = database.stationDao().getAllStations()
    val allTrains: Flow<List<TrainEntity>> = database.trainDao().getAllTrains()
    val allBookings: Flow<List<BookingEntity>> = database.bookingDao().getAllBookings()
    val allNotifications: Flow<List<NotificationEntity>> = database.notificationDao().getAllNotifications()
    val unreadNotificationsCount: Flow<Int> = database.notificationDao().getUnreadCount()
    val allRefunds: Flow<List<RefundEntity>> = database.refundDao().getAllRefunds()
    val chatMessages: Flow<List<ChatMessageEntity>> = database.chatMessageDao().getMessages()
    val totalRevenueFlow: Flow<Double?> = database.bookingDao().getTotalRevenueFlow()
    val totalBookingsCountFlow: Flow<Int> = database.bookingDao().getTotalBookingsCountFlow()
    val cancellationsCountFlow: Flow<Int> = database.bookingDao().getCancellationsCountFlow()

    suspend fun getStationByCode(code: String): StationEntity? = withContext(Dispatchers.IO) {
        database.stationDao().getStationByCode(code)
    }

    suspend fun searchStations(query: String): List<StationEntity> = withContext(Dispatchers.IO) {
        database.stationDao().searchStations(query)
    }

    suspend fun getTrainByNumber(number: String): TrainEntity? = withContext(Dispatchers.IO) {
        database.trainDao().getTrainByNumber(number)
    }

    suspend fun ensureInventoriesForDate(trainNumber: String, date: String) = withContext(Dispatchers.IO) {
        val existing = database.classInventoryDao().getInventoriesForTrain(trainNumber, date).first()
        if (existing.isEmpty()) {
            val train = database.trainDao().getTrainByNumber(trainNumber) ?: return@withContext
            val classes = mutableListOf<Pair<String, Int>>()
            if (train.baseFare1A > 0) classes.add("1A" to 24)
            if (train.baseFare2A > 0) classes.add("2A" to 48)
            if (train.baseFare3A > 0) classes.add("3A" to 72)
            if (train.baseFareSL > 0) classes.add("SL" to 120)
            if (train.baseFareCC > 0) classes.add("CC" to 78)

            val newInvs = classes.map { (cClass, capacity) ->
                ClassInventoryEntity(
                    trainNumber = train.number,
                    journeyDate = date,
                    coachClass = cClass,
                    totalSeats = capacity,
                    availableSeats = (capacity * 0.65).toInt().coerceAtLeast(10),
                    racSeats = 4,
                    waitlistSeats = 0
                )
            }
            database.classInventoryDao().insertInventories(newInvs)
        }
    }

    suspend fun searchTrains(fromCode: String, toCode: String, journeyDate: String? = null): List<TrainEntity> = withContext(Dispatchers.IO) {
        val cleanFrom = fromCode.trim().uppercase()
        val cleanTo = toCode.trim().uppercase()
        if (cleanFrom == cleanTo) return@withContext emptyList()

        val candidates = database.trainDao().findCandidateTrainsBetween(cleanFrom, cleanTo)
        candidates.filter { train ->
            train.servesRoute(cleanFrom, cleanTo) &&
                (journeyDate == null || train.runsOnDate(journeyDate))
        }
    }

    data class ConnectingTrainPair(
        val firstTrain: TrainEntity,
        val secondTrain: TrainEntity,
        val hubStationCode: String
    )

    suspend fun findConnectingTrains(fromCode: String, toCode: String, journeyDate: String? = null): List<ConnectingTrainPair> = withContext(Dispatchers.IO) {
        val cleanFrom = fromCode.trim().uppercase()
        val cleanTo = toCode.trim().uppercase()
        if (cleanFrom == cleanTo) return@withContext emptyList()

        val allTrainsList = database.trainDao().getAllTrains().first()
            .filter { journeyDate == null || it.runsOnDate(journeyDate) }
        val majorHubs = listOf("NDLS", "CNB", "PRYJ", "DDU", "BPL", "MAS", "HWH", "MMCT", "NGP")
        val results = mutableListOf<ConnectingTrainPair>()

        for (hub in majorHubs) {
            if (hub == cleanFrom || hub == cleanTo) continue
            val leg1Candidates = allTrainsList.filter { it.servesRoute(cleanFrom, hub) }
            val leg2Candidates = allTrainsList.filter { it.servesRoute(hub, cleanTo) }

            for (t1 in leg1Candidates) {
                for (t2 in leg2Candidates) {
                    if (t1.number != t2.number) {
                        results.add(ConnectingTrainPair(t1, t2, hub))
                        if (results.size >= 5) return@withContext results
                    }
                }
            }
        }
        results
    }

    fun getInventoriesForTrain(trainNumber: String, date: String): Flow<List<ClassInventoryEntity>> {
        return database.classInventoryDao().getInventoriesForTrain(trainNumber, date)
    }

    suspend fun getInventory(trainNumber: String, date: String, coachClass: String): ClassInventoryEntity? = withContext(Dispatchers.IO) {
        database.classInventoryDao().getInventory(trainNumber, date, coachClass)
    }

    fun getBookingByPnrFlow(pnr: String): Flow<BookingEntity?> {
        return database.bookingDao().getBookingByPnrFlow(pnr)
    }

    suspend fun getBookingByPnr(pnr: String): BookingEntity? = withContext(Dispatchers.IO) {
        database.bookingDao().getBookingByPnr(pnr)
    }

    fun getPassengersForPnr(pnr: String): Flow<List<PassengerEntity>> {
        return database.passengerDao().getPassengersForBooking(pnr)
    }

    suspend fun getPassengersList(pnr: String): List<PassengerEntity> = withContext(Dispatchers.IO) {
        database.passengerDao().getPassengersListForBooking(pnr)
    }

    suspend fun getRefundsByPnr(pnr: String): List<RefundEntity> = withContext(Dispatchers.IO) {
        database.refundDao().getRefundsByPnr(pnr)
    }

    // ATOMIC BOOKING TRANSACTION
    suspend fun createBooking(
        trainNumber: String,
        journeyDate: String,
        coachClass: String,
        fromStationCode: String,
        toStationCode: String,
        passengersInput: List<PassengerInput>,
        userName: String,
        userMobile: String,
        userEmail: String,
        paymentMethod: String
    ): Result<BookingEntity> = withContext(Dispatchers.IO) {
        try {
            if (passengersInput.isEmpty() || passengersInput.size > 6) {
                throw IllegalArgumentException("Booking must include between 1 and 6 passengers")
            }
            database.withTransaction {
                ensureInventoriesForDate(trainNumber, journeyDate)
                val inventory = database.classInventoryDao().getInventory(trainNumber, journeyDate, coachClass)
                    ?: throw IllegalStateException("No inventory found for train $trainNumber on $journeyDate in $coachClass")

                val train = database.trainDao().getTrainByNumber(trainNumber)
                    ?: throw IllegalStateException("Train $trainNumber not found")

                if (!train.servesRoute(fromStationCode, toStationCode)) {
                    throw IllegalArgumentException("Train $trainNumber does not run from $fromStationCode to $toStationCode")
                }
                if (!train.runsOnDate(journeyDate)) {
                    throw IllegalArgumentException("Train $trainNumber does not operate on $journeyDate (${train.runsOnDays})")
                }

                val baseFarePerPax = train.getFareForClass(coachClass).toDouble()
                if (baseFarePerPax <= 0.0) {
                    throw IllegalArgumentException("Coach class $coachClass is not available on train $trainNumber")
                }

                val activeCnf = database.passengerDao().getActivePassengersByStatus(
                    trainNumber, journeyDate, coachClass, "CNF"
                )
                val occupiedSeats = activeCnf.map { it.allocatedCoach to it.allocatedBerth }.toSet()

                val activeRac = database.passengerDao().getActivePassengersByStatus(
                    trainNumber, journeyDate, coachClass, "RAC"
                )
                val existingRacNumbers = activeRac.map { it.allocatedBerth }.toSet()

                // 1. Allocate seats
                val (updatedInventory, allocatedSeats) = SeatAllocationEngine.allocateSeats(
                    coachClass = coachClass,
                    inventory = inventory,
                    passengers = passengersInput,
                    occupiedSeats = occupiedSeats,
                    existingRacNumbers = existingRacNumbers
                )

                // 2. Generate unique 10-digit PNR
                var generatedPnr: String
                var attempts = 0
                val random = SecureRandom()
                do {
                    val pnrNum = 1000000000L + (random.nextDouble() * 9000000000L).toLong()
                    generatedPnr = pnrNum.toString()
                    attempts++
                } while (database.bookingDao().getBookingByPnr(generatedPnr) != null && attempts < 10)

                val totalFare = baseFarePerPax * passengersInput.size
                val txnId = "TXN_" + System.currentTimeMillis().toString().takeLast(8)

                val booking = BookingEntity(
                    pnr = generatedPnr,
                    trainNumber = trainNumber,
                    journeyDate = journeyDate,
                    coachClass = coachClass,
                    fromStationCode = fromStationCode,
                    toStationCode = toStationCode,
                    totalFare = totalFare,
                    bookingTimestamp = System.currentTimeMillis(),
                    status = "CONFIRMED",
                    userName = userName,
                    userMobile = userMobile,
                    userEmail = userEmail,
                    paymentMethod = paymentMethod,
                    transactionId = txnId
                )

                // 3. Insert Booking
                database.bookingDao().insertBooking(booking)

                // 4. Insert Passengers
                val passengerEntities = passengersInput.mapIndexed { index, pInput ->
                    val seat = allocatedSeats[index]
                    PassengerEntity(
                        pnr = generatedPnr,
                        name = pInput.name,
                        age = pInput.age,
                        gender = pInput.gender,
                        berthPreference = pInput.berthPreference,
                        bookingStatus = seat.bookingStatus,
                        currentStatus = seat.currentStatus,
                        allocatedCoach = seat.coach,
                        allocatedBerth = seat.berthNumber,
                        berthType = seat.berthType,
                        isCancelled = false
                    )
                }
                database.passengerDao().insertPassengers(passengerEntities)

                // 5. Update Inventory
                database.classInventoryDao().updateInventory(updatedInventory)

                // 6. Notification
                val statusSummary = if (allocatedSeats.all { it.bookingStatus == "CNF" }) {
                    "Confirmed (${allocatedSeats.first().coach})"
                } else if (allocatedSeats.any { it.bookingStatus == "WL" }) {
                    "Waitlisted (WL)"
                } else {
                    "RAC Allocation"
                }

                val notification = NotificationEntity(
                    pnr = generatedPnr,
                    title = "Booking Success: PNR $generatedPnr",
                    message = "Your ticket on ${train.number} ${train.name} ($coachClass) for $journeyDate is booked! Status: $statusSummary.",
                    type = "BOOKING",
                    timestamp = System.currentTimeMillis(),
                    isRead = false
                )
                database.notificationDao().insertNotification(notification)

                Result.success(booking)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ATOMIC CANCELLATION TRANSACTION WITH WAITLIST PROMOTION
    suspend fun cancelPassengers(
        pnr: String,
        passengerIdsToCancel: List<Long>
    ): Result<List<RefundEntity>> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val booking = database.bookingDao().getBookingByPnr(pnr)
                    ?: throw IllegalStateException("Booking with PNR $pnr not found")

                val train = database.trainDao().getTrainByNumber(booking.trainNumber)
                    ?: throw IllegalStateException("Train ${booking.trainNumber} not found")

                val allPassengers = database.passengerDao().getPassengersListForBooking(pnr)
                val targetPassengers = allPassengers.filter { it.id in passengerIdsToCancel && !it.isCancelled }

                if (targetPassengers.isEmpty()) {
                    throw IllegalStateException("No active passengers selected for cancellation")
                }

                val baseFarePerPax = booking.totalFare / allPassengers.size
                val cancellationTimestamp = System.currentTimeMillis()
                val refundsGenerated = mutableListOf<RefundEntity>()

                var freedConfirmedCount = 0
                var freedRacCount = 0
                var freedWlCount = 0

                val freedBerths = mutableListOf<Pair<String, Int>>() // Coach, Berth
                val freedRacNumbers = mutableListOf<Int>()

                for (passenger in targetPassengers) {
                    val calc = RefundCalculator.calculateRefund(
                        journeyDate = booking.journeyDate,
                        departureTime = train.departureTime,
                        originalFarePerPax = baseFarePerPax,
                        passengerStatus = passenger.currentStatus,
                        cancellationTimestamp = cancellationTimestamp
                    )

                    val refund = RefundEntity(
                        pnr = pnr,
                        passengerId = passenger.id,
                        passengerName = passenger.name,
                        cancellationTimestamp = cancellationTimestamp,
                        originalFare = baseFarePerPax,
                        deductionPercentage = calc.deductionPercentage,
                        clerkageFee = calc.clerkageFee,
                        refundAmount = calc.refundAmountPerPax,
                        status = "PROCESSED"
                    )
                    database.refundDao().insertRefund(refund)
                    refundsGenerated.add(refund)

                    // Track freed slot
                    when (passenger.currentStatus) {
                        "CNF" -> {
                            freedConfirmedCount++
                            freedBerths.add(passenger.allocatedCoach to passenger.allocatedBerth)
                        }
                        "RAC" -> {
                            freedRacCount++
                            freedRacNumbers.add(passenger.allocatedBerth)
                        }
                        "WL" -> freedWlCount++
                    }

                    // Mark passenger cancelled
                    database.passengerDao().updatePassenger(
                        passenger.copy(
                            isCancelled = true,
                            currentStatus = "CAN"
                        )
                    )
                }

                // Check remaining active passengers in booking
                val remainingActive = allPassengers.filter { it.id !in passengerIdsToCancel && !it.isCancelled }
                val newBookingStatus = if (remainingActive.isEmpty()) "CANCELLED" else "PARTIAL_CANCELLED"
                database.bookingDao().updateBooking(booking.copy(status = newBookingStatus))

                // WAITLIST PROMOTION CASCADE
                var inventory = database.classInventoryDao().getInventory(
                    booking.trainNumber,
                    booking.journeyDate,
                    booking.coachClass
                )

                if (inventory != null) {
                    var newAvail = inventory.availableSeats
                    var newRac = inventory.racSeats
                    var newWl = inventory.waitlistSeats

                    // For every confirmed seat freed:
                    for (i in 0 until freedConfirmedCount) {
                        val freedSeat = freedBerths.getOrNull(i)
                        // Find active RAC passengers across other bookings on this train/date/class
                        val racPassengers = database.passengerDao().getActivePassengersByStatus(
                            booking.trainNumber,
                            booking.journeyDate,
                            booking.coachClass,
                            "RAC"
                        )

                        if (racPassengers.isNotEmpty()) {
                            val candidateToPromote = racPassengers.first()
                            val promotedCoach = freedSeat?.first ?: (if (booking.coachClass == "3A") "B2" else "S3")
                            val promotedBerth = freedSeat?.second ?: candidateToPromote.allocatedBerth

                            database.passengerDao().updatePassenger(
                                candidateToPromote.copy(
                                    currentStatus = "CNF",
                                    allocatedCoach = promotedCoach,
                                    allocatedBerth = promotedBerth,
                                    berthType = "Confirmed (Promoted from RAC)"
                                )
                            )

                            // Send notification to promoted user
                            database.notificationDao().insertNotification(
                                NotificationEntity(
                                    pnr = candidateToPromote.pnr,
                                    title = "Status Promotion: PNR ${candidateToPromote.pnr}",
                                    message = "Good news! Passenger ${candidateToPromote.name} has been promoted from RAC to CONFIRMED ($promotedCoach - $promotedBerth).",
                                    type = "PROMOTION",
                                    timestamp = System.currentTimeMillis()
                                )
                            )

                            // Now promote one WL passenger to RAC if available
                            val wlPassengers = database.passengerDao().getActivePassengersByStatus(
                                booking.trainNumber,
                                booking.journeyDate,
                                booking.coachClass,
                                "WL"
                            )
                            if (wlPassengers.isNotEmpty()) {
                                val wlToRac = wlPassengers.first()
                                database.passengerDao().updatePassenger(
                                    wlToRac.copy(
                                        currentStatus = "RAC",
                                        allocatedCoach = "RAC",
                                        allocatedBerth = candidateToPromote.allocatedBerth,
                                        berthType = "Side Lower (RAC)"
                                    )
                                )
                                database.notificationDao().insertNotification(
                                    NotificationEntity(
                                        pnr = wlToRac.pnr,
                                        title = "Status Promotion: PNR ${wlToRac.pnr}",
                                        message = "Passenger ${wlToRac.name} has moved up from WAITLIST to RAC status.",
                                        type = "PROMOTION",
                                        timestamp = System.currentTimeMillis()
                                    )
                                )
                                if (newWl > 0) newWl--
                            } else {
                                if (newRac > 0) newRac--
                            }
                        } else {
                            // No RAC to promote, return seat to available pool
                            newAvail++
                        }
                    }

                    // For freed RAC seats:
                    for (i in 0 until freedRacCount) {
                        val wlPassengers = database.passengerDao().getActivePassengersByStatus(
                            booking.trainNumber,
                            booking.journeyDate,
                            booking.coachClass,
                            "WL"
                        )
                        if (wlPassengers.isNotEmpty()) {
                            val wlToRac = wlPassengers.first()
                            val activeRacNums = database.passengerDao().getActivePassengersByStatus(
                                booking.trainNumber,
                                booking.journeyDate,
                                booking.coachClass,
                                "RAC"
                            ).map { it.allocatedBerth }.toSet()
                            val assignedRacNum = freedRacNumbers.removeFirstOrNull()
                                ?: (1..inventory.totalSeats).firstOrNull { it !in activeRacNums }
                                ?: (activeRacNums.size + 1)

                            database.passengerDao().updatePassenger(
                                wlToRac.copy(
                                    currentStatus = "RAC",
                                    allocatedCoach = "RAC",
                                    allocatedBerth = assignedRacNum,
                                    berthType = "Side Lower (RAC $assignedRacNum)"
                                )
                            )
                            database.notificationDao().insertNotification(
                                NotificationEntity(
                                    pnr = wlToRac.pnr,
                                    title = "Status Promotion: PNR ${wlToRac.pnr}",
                                    message = "Passenger ${wlToRac.name} has been promoted from Waitlist to RAC.",
                                    type = "PROMOTION",
                                    timestamp = System.currentTimeMillis()
                                )
                            )
                            if (newWl > 0) newWl--
                        } else {
                            if (newRac > 0) newRac--
                        }
                    }

                    // For freed WL seats:
                    if (freedWlCount > 0) {
                        newWl = (newWl - freedWlCount).coerceAtLeast(0)
                    }

                    database.classInventoryDao().updateInventory(
                        inventory.copy(
                            availableSeats = newAvail,
                            racSeats = newRac,
                            waitlistSeats = newWl
                        )
                    )
                }

                // Cancellation Notification
                val totalRefund = refundsGenerated.sumOf { it.refundAmount }
                database.notificationDao().insertNotification(
                    NotificationEntity(
                        pnr = pnr,
                        title = "Cancellation Processed: PNR $pnr",
                        message = "${targetPassengers.size} passenger(s) cancelled. Refund of ₹${String.format(Locale.US, "%.2f", totalRefund)} has been initiated to original payment source.",
                        type = "CANCELLATION",
                        timestamp = System.currentTimeMillis()
                    )
                )

                Result.success(refundsGenerated)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ADMIN OPERATIONS
    suspend fun updateInventory(inventory: ClassInventoryEntity) = withContext(Dispatchers.IO) {
        database.classInventoryDao().updateInventory(inventory)
    }

    suspend fun updateTrain(train: TrainEntity) = withContext(Dispatchers.IO) {
        database.trainDao().updateTrain(train)
    }

    suspend fun markNotificationAsRead(id: Long) = withContext(Dispatchers.IO) {
        database.notificationDao().markAsRead(id)
    }

    suspend fun markAllNotificationsAsRead(userMobile: String? = null, isAdmin: Boolean = false) = withContext(Dispatchers.IO) {
        if (isAdmin) {
            database.notificationDao().markAllAsRead()
        } else if (!userMobile.isNullOrBlank()) {
            database.notificationDao().markAllAsReadForUser(userMobile)
        }
    }

    suspend fun deleteNotification(id: Long) = withContext(Dispatchers.IO) {
        database.notificationDao().deleteNotification(id)
    }

    // CHATBOT DATABASE OPS
    suspend fun saveChatMessage(sender: String, message: String) = withContext(Dispatchers.IO) {
        database.chatMessageDao().insertMessage(
            ChatMessageEntity(sender = sender, message = message, timestamp = System.currentTimeMillis())
        )
    }

    suspend fun clearChat() = withContext(Dispatchers.IO) {
        database.chatMessageDao().clearChat()
    }

    // USER AUTHENTICATION & PROFILE
    suspend fun login(emailOrMobile: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val user = database.userDao().getUserByEmailOrMobile(emailOrMobile.trim())
            ?: return@withContext Result.failure(Exception("No account found with this email or mobile"))
        if (user.password != password) {
            return@withContext Result.failure(Exception("Incorrect password. Please try again."))
        }
        Result.success(user)
    }

    suspend fun register(name: String, email: String, mobile: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val existingEmail = database.userDao().getUserByEmail(email.trim())
        if (existingEmail != null) {
            return@withContext Result.failure(Exception("Email is already registered. Please login."))
        }
        val existingMobile = database.userDao().getUserByMobile(mobile.trim())
        if (existingMobile != null) {
            return@withContext Result.failure(Exception("Mobile is already registered. Please login."))
        }
        val newUser = UserEntity(
            name = name.trim(),
            email = email.trim(),
            mobile = mobile.trim(),
            password = password,
            isAdmin = false,
            smsNotificationsEnabled = true
        )
        val id = database.userDao().insertUser(newUser)
        Result.success(newUser.copy(id = id))
    }

    suspend fun updateUser(user: UserEntity) = withContext(Dispatchers.IO) {
        database.userDao().updateUser(user)
    }

    suspend fun getDefaultUser(): UserEntity? = withContext(Dispatchers.IO) {
        database.userDao().getUserByEmail("user@railsmart.in")
    }

    suspend fun getOrCreateGuestUser(): UserEntity = withContext(Dispatchers.IO) {
        val guestEmail = "guest@railsmart.in"
        val existing = database.userDao().getUserByEmail(guestEmail)
        if (existing != null) return@withContext existing

        val guest = UserEntity(
            name = "Guest Traveller",
            email = guestEmail,
            mobile = "9000000000",
            password = "Guest@123",
            isAdmin = false,
            smsNotificationsEnabled = false
        )
        val id = database.userDao().insertUser(guest)
        guest.copy(id = id)
    }

    suspend fun getOrCreateUserByMobile(mobile: String): UserEntity = withContext(Dispatchers.IO) {
        val cleanMobile = mobile.trim().replace(Regex("[^0-9]"), "").takeLast(10)
        val existing = database.userDao().getUserByMobile(cleanMobile)
            ?: database.userDao().getUserByEmailOrMobile(cleanMobile)
        if (existing != null) return@withContext existing

        val newUser = UserEntity(
            name = "WhatsApp User ($cleanMobile)",
            email = "user_$cleanMobile@railsmart.in",
            mobile = cleanMobile,
            password = "User@123",
            isAdmin = false,
            smsNotificationsEnabled = true
        )
        val id = database.userDao().insertUser(newUser)
        newUser.copy(id = id)
    }
}
