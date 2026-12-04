package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entity.BookingEntity
import com.example.data.entity.ChatMessageEntity
import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.NotificationEntity
import com.example.data.entity.PassengerEntity
import com.example.data.entity.RefundEntity
import com.example.data.entity.StationEntity
import com.example.data.entity.TrainEntity
import com.example.data.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {
    @Query("SELECT * FROM stations ORDER BY name ASC")
    fun getAllStations(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations WHERE code = :code LIMIT 1")
    suspend fun getStationByCode(code: String): StationEntity?

    @Query("SELECT * FROM stations WHERE name LIKE '%' || :query || '%' OR code LIKE '%' || :query || '%' OR city LIKE '%' || :query || '%' LIMIT 10")
    suspend fun searchStations(query: String): List<StationEntity>

    @Query("SELECT COUNT(*) FROM stations")
    suspend fun getStationCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStations(stations: List<StationEntity>)
}

@Dao
interface TrainDao {
    @Query("SELECT * FROM trains ORDER BY number ASC")
    fun getAllTrains(): Flow<List<TrainEntity>>

    @Query("SELECT * FROM trains WHERE number = :number LIMIT 1")
    suspend fun getTrainByNumber(number: String): TrainEntity?

    @Query("SELECT * FROM trains WHERE fromStationCode = :fromCode AND toStationCode = :toCode")
    suspend fun findDirectTrains(fromCode: String, toCode: String): List<TrainEntity>

    @Query("SELECT * FROM trains WHERE fromStationCode = :fromCode AND toStationCode = :toCode")
    fun findDirectTrainsFlow(fromCode: String, toCode: String): Flow<List<TrainEntity>>

    @Query("SELECT * FROM trains WHERE fromStationCode = :fromCode OR toStationCode = :toCode OR intermediateStops LIKE '%' || :fromCode || '%' OR intermediateStops LIKE '%' || :toCode || '%'")
    suspend fun searchTrainsByRoute(fromCode: String, toCode: String): List<TrainEntity>

    @Query("""
        SELECT * FROM trains 
        WHERE (fromStationCode = :fromCode OR intermediateStops LIKE '%' || :fromCode || '%')
          AND (toStationCode = :toCode OR intermediateStops LIKE '%' || :toCode || '%')
        ORDER BY departureTime ASC
    """)
    suspend fun findCandidateTrainsBetween(fromCode: String, toCode: String): List<TrainEntity>

    @Query("SELECT COUNT(*) FROM trains")
    suspend fun getTrainCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrains(trains: List<TrainEntity>)

    @Update
    suspend fun updateTrain(train: TrainEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrain(train: TrainEntity)
}

@Dao
interface ClassInventoryDao {
    @Query("SELECT * FROM class_inventories WHERE trainNumber = :trainNumber AND journeyDate = :date")
    fun getInventoriesForTrain(trainNumber: String, date: String): Flow<List<ClassInventoryEntity>>

    @Query("SELECT * FROM class_inventories WHERE trainNumber = :trainNumber AND journeyDate = :date AND coachClass = :coachClass LIMIT 1")
    suspend fun getInventory(trainNumber: String, date: String, coachClass: String): ClassInventoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventory(inventory: ClassInventoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventories(inventories: List<ClassInventoryEntity>)

    @Update
    suspend fun updateInventory(inventory: ClassInventoryEntity)

    @Query("SELECT * FROM class_inventories ORDER BY journeyDate ASC, trainNumber ASC")
    fun getAllInventories(): Flow<List<ClassInventoryEntity>>
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings ORDER BY bookingTimestamp DESC")
    fun getAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE userMobile = :mobile ORDER BY bookingTimestamp DESC")
    fun getBookingsForUser(mobile: String): Flow<List<BookingEntity>>

    @Query("DELETE FROM bookings WHERE pnr = :pnr")
    suspend fun deleteBookingByPnr(pnr: String)

    @Query("SELECT * FROM bookings WHERE pnr = :pnr LIMIT 1")
    suspend fun getBookingByPnr(pnr: String): BookingEntity?

    @Query("SELECT * FROM bookings WHERE pnr = :pnr LIMIT 1")
    fun getBookingByPnrFlow(pnr: String): Flow<BookingEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity)

    @Update
    suspend fun updateBooking(booking: BookingEntity)

    @Query("SELECT SUM(totalFare) FROM bookings WHERE status != 'CANCELLED'")
    fun getTotalRevenueFlow(): Flow<Double?>

    @Query("SELECT COUNT(*) FROM bookings")
    fun getTotalBookingsCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM bookings WHERE status = 'CANCELLED' OR status = 'PARTIAL_CANCELLED'")
    fun getCancellationsCountFlow(): Flow<Int>
}

@Dao
interface PassengerDao {
    @Query("SELECT * FROM passengers WHERE pnr = :pnr ORDER BY id ASC")
    fun getPassengersForBooking(pnr: String): Flow<List<PassengerEntity>>

    @Query("SELECT * FROM passengers WHERE pnr = :pnr ORDER BY id ASC")
    suspend fun getPassengersListForBooking(pnr: String): List<PassengerEntity>

    @Query("DELETE FROM passengers WHERE pnr = :pnr")
    suspend fun deletePassengersForPnr(pnr: String)

    @Query("SELECT * FROM passengers WHERE id = :id LIMIT 1")
    suspend fun getPassengerById(id: Long): PassengerEntity?

    @Query("""
        SELECT passengers.* FROM passengers 
        INNER JOIN bookings ON passengers.pnr = bookings.pnr 
        WHERE bookings.trainNumber = :trainNumber 
        AND bookings.journeyDate = :journeyDate 
        AND bookings.coachClass = :coachClass 
        AND passengers.isCancelled = 0 
        AND passengers.currentStatus = :status 
        ORDER BY bookings.bookingTimestamp ASC, passengers.id ASC
    """)
    suspend fun getActivePassengersByStatus(
        trainNumber: String,
        journeyDate: String,
        coachClass: String,
        status: String
    ): List<PassengerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPassenger(passenger: PassengerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPassengers(passengers: List<PassengerEntity>)

    @Update
    suspend fun updatePassenger(passenger: PassengerEntity)
}

@Dao
interface RefundDao {
    @Query("SELECT * FROM refunds ORDER BY cancellationTimestamp DESC")
    fun getAllRefunds(): Flow<List<RefundEntity>>

    @Query("SELECT * FROM refunds WHERE pnr = :pnr")
    suspend fun getRefundsByPnr(pnr: String): List<RefundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRefund(refund: RefundEntity)

    @Query("SELECT SUM(refundAmount) FROM refunds")
    fun getTotalRefundedAmountFlow(): Flow<Double?>
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE pnr IN (SELECT pnr FROM bookings WHERE userMobile = :mobile) ORDER BY timestamp DESC")
    fun getNotificationsForUser(mobile: String): Flow<List<NotificationEntity>>

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotification(id: Long)

    @Query("DELETE FROM notifications WHERE pnr = :pnr")
    suspend fun deleteNotificationsForPnr(pnr: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("UPDATE notifications SET isRead = 1 WHERE pnr IN (SELECT pnr FROM bookings WHERE userMobile = :mobile)")
    suspend fun markAllAsReadForUser(mobile: String)

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun getUnreadCount(): Flow<Int>
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT 20")
    suspend fun getRecentMessages(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChat()
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE mobile = :mobile LIMIT 1")
    suspend fun getUserByMobile(mobile: String): UserEntity?

    @Query("SELECT * FROM users WHERE email = :query OR mobile = :query LIMIT 1")
    suspend fun getUserByEmailOrMobile(query: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users ORDER BY id ASC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int
}

