package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.BookingDao
import com.example.data.dao.ChatMessageDao
import com.example.data.dao.ClassInventoryDao
import com.example.data.dao.NotificationDao
import com.example.data.dao.PassengerDao
import com.example.data.dao.RefundDao
import com.example.data.dao.StationDao
import com.example.data.dao.TrainDao
import com.example.data.dao.UserDao
import com.example.data.entity.BookingEntity
import com.example.data.entity.ChatMessageEntity
import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.NotificationEntity
import com.example.data.entity.PassengerEntity
import com.example.data.entity.RefundEntity
import com.example.data.entity.StationEntity
import com.example.data.entity.TrainEntity
import com.example.data.entity.UserEntity

@Database(
    entities = [
        StationEntity::class,
        TrainEntity::class,
        ClassInventoryEntity::class,
        BookingEntity::class,
        PassengerEntity::class,
        RefundEntity::class,
        NotificationEntity::class,
        ChatMessageEntity::class,
        UserEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao
    abstract fun trainDao(): TrainDao
    abstract fun classInventoryDao(): ClassInventoryDao
    abstract fun bookingDao(): BookingDao
    abstract fun passengerDao(): PassengerDao
    abstract fun refundDao(): RefundDao
    abstract fun notificationDao(): NotificationDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "railsmart_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
