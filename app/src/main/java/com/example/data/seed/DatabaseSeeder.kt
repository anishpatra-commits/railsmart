package com.example.data.seed

import com.example.data.database.AppDatabase
import com.example.data.entity.BookingEntity
import com.example.data.entity.ClassInventoryEntity
import com.example.data.entity.NotificationEntity
import com.example.data.entity.PassengerEntity
import com.example.data.entity.StationEntity
import com.example.data.entity.TrainEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DatabaseSeeder {

    val STATIONS = listOf(
        StationEntity("NDLS", "New Delhi", "New Delhi", "Delhi", "NR"),
        StationEntity("HWH", "Howrah Junction", "Kolkata", "West Bengal", "ER"),
        StationEntity("MMCT", "Mumbai Central", "Mumbai", "Maharashtra", "WR"),
        StationEntity("CSMT", "Chhatrapati Shivaji Maharaj Terminus", "Mumbai", "Maharashtra", "CR"),
        StationEntity("MAS", "Chennai Central", "Chennai", "Tamil Nadu", "SR"),
        StationEntity("SBC", "KSR Bengaluru City", "Bengaluru", "Karnataka", "SWR"),
        StationEntity("PNBE", "Patna Junction", "Patna", "Bihar", "ECR"),
        StationEntity("CNB", "Kanpur Central", "Kanpur", "Uttar Pradesh", "NCR"),
        StationEntity("ADI", "Ahmedabad Junction", "Ahmedabad", "Gujarat", "WR"),
        StationEntity("HYB", "Hyderabad Deccan", "Hyderabad", "Telangana", "SCR"),
        StationEntity("SC", "Secunderabad Junction", "Secunderabad", "Telangana", "SCR"),
        StationEntity("BSB", "Varanasi Junction", "Varanasi", "Uttar Pradesh", "NR"),
        StationEntity("LKO", "Lucknow Charbagh", "Lucknow", "Uttar Pradesh", "NR"),
        StationEntity("PUNE", "Pune Junction", "Pune", "Maharashtra", "CR"),
        StationEntity("JP", "Jaipur Junction", "Jaipur", "Rajasthan", "NWR"),
        StationEntity("GHY", "Guwahati", "Guwahati", "Assam", "NFR"),
        StationEntity("TVC", "Thiruvananthapuram Central", "Thiruvananthapuram", "Kerala", "SR"),
        StationEntity("BPL", "Bhopal Junction", "Bhopal", "Madhya Pradesh", "WCR"),
        StationEntity("NGP", "Nagpur Junction", "Nagpur", "Maharashtra", "CR"),
        StationEntity("BBS", "Bhubaneswar", "Bhubaneswar", "Odisha", "ECoR"),
        StationEntity("RNC", "Ranchi Junction", "Ranchi", "Jharkhand", "SER"),
        StationEntity("JAT", "Jammu Tawi", "Jammu", "Jammu & Kashmir", "NR"),
        StationEntity("AGC", "Agra Cantt", "Agra", "Uttar Pradesh", "NCR"),
        StationEntity("BRC", "Vadodara Junction", "Vadodara", "Gujarat", "WR"),
        StationEntity("SUR", "Solapur", "Solapur", "Maharashtra", "CR"),
        StationEntity("CDG", "Chandigarh Junction", "Chandigarh", "Punjab", "NR"),
        StationEntity("GKP", "Gorakhpur Junction", "Gorakhpur", "Uttar Pradesh", "NER"),
        StationEntity("PRYJ", "Prayagraj Junction", "Prayagraj", "Uttar Pradesh", "NCR"),
        StationEntity("ASR", "Amritsar Junction", "Amritsar", "Punjab", "NR"),
        StationEntity("DDU", "Pt. Deen Dayal Upadhyaya Jn", "Mughalsarai", "Uttar Pradesh", "ECR")
    )

    val TRAINS = listOf(
        TrainEntity("12301", "Howrah Rajdhani Express", "HWH", "NDLS", "16:50", "10:05", 1035, "Daily", "ASN,DHN,GAYA,DDU,PRYJ,CNB", "RAJDHANI", 0, 2050, 2980, 4850, 0),
        TrainEntity("12302", "New Delhi Howrah Rajdhani", "NDLS", "HWH", "16:55", "09:55", 1020, "Daily", "CNB,PRYJ,DDU,GAYA,DHN,ASN", "RAJDHANI", 0, 2050, 2980, 4850, 0),
        TrainEntity("12951", "Mumbai Tejas Rajdhani", "MMCT", "NDLS", "17:00", "08:32", 932, "Daily", "BVI,ST,BRC,RTM,KOTA", "RAJDHANI", 0, 2240, 3190, 5210, 0),
        TrainEntity("12952", "New Delhi Mumbai Tejas Rajdhani", "NDLS", "MMCT", "16:55", "08:35", 940, "Daily", "KOTA,RTM,BRC,ST,BVI", "RAJDHANI", 0, 2240, 3190, 5210, 0),
        TrainEntity("22436", "Vande Bharat Express", "NDLS", "BSB", "06:00", "14:00", 480, "Mon, Tue, Wed, Fri, Sat, Sun", "CNB,PRYJ", "VANDE_BHARAT", 0, 0, 0, 3350, 1750),
        TrainEntity("22435", "Varanasi Vande Bharat Express", "BSB", "NDLS", "15:00", "23:00", 480, "Mon, Tue, Wed, Fri, Sat, Sun", "PRYJ,CNB", "VANDE_BHARAT", 0, 0, 0, 3350, 1750),
        TrainEntity("12002", "Bhopal Shatabdi Express", "NDLS", "BPL", "06:00", "14:40", 520, "Daily", "MTJ,AGC,GWL,JHS,BINA", "SHATABDI", 0, 0, 0, 2480, 1495),
        TrainEntity("12004", "Lucknow Shatabdi Express", "NDLS", "LKO", "06:10", "12:40", 390, "Daily", "GZB,ALJN,TDL,ETW,CNB", "SHATABDI", 0, 0, 0, 2010, 1165),
        TrainEntity("12626", "Kerala Express", "NDLS", "TVC", "20:10", "18:00", 2750, "Daily", "MTJ,AGC,GWL,BPL,NGP,WL,BZA,MAS,ERS", "SUPERFAST", 890, 2340, 3420, 5810, 0),
        TrainEntity("12621", "Tamil Nadu Express", "MAS", "NDLS", "22:00", "06:30", 1950, "Daily", "BZA,WL,BPQ,NGP,ET,BPL,JHS,GWL,AGC", "SUPERFAST", 820, 2190, 3180, 5390, 0),
        TrainEntity("12259", "Sealdah Bikaner Duronto", "HWH", "NDLS", "17:00", "11:00", 1080, "Mon, Wed, Thu, Sun", "DHN,DDU,CNB", "DURONTO", 780, 2120, 3050, 4990, 0),
        TrainEntity("12424", "Dibrugarh Rajdhani", "NDLS", "GHY", "16:20", "19:25", 1625, "Daily", "CNB,PRYJ,DDU,PPTA,BJU,KIR,NJP", "RAJDHANI", 0, 2750, 3980, 6420, 0),
        TrainEntity("12802", "Purushottam Express", "NDLS", "BBS", "22:40", "05:25", 1845, "Daily", "CNB,PRYJ,DDU,GAYA,BKSC,TATA,KGP", "SUPERFAST", 735, 1950, 2810, 4730, 0),
        TrainEntity("12953", "August Kranti Tejas Rajdhani", "MMCT", "NDLS", "17:10", "09:43", 993, "Daily", "BVI,VAPI,BL,ST,BRC,RTM,KOTA,MTJ", "RAJDHANI", 0, 2210, 3150, 5150, 0),
        TrainEntity("12138", "Punjab Mail", "ASR", "CSMT", "21:45", "07:35", 2030, "Daily", "JUC,LDH,UMB,NDLS,AGC,GWL,BPL,KNW,BSL", "EXPRESS", 710, 1890, 2720, 4580, 0),
        TrainEntity("12723", "Telangana Express", "HYB", "NDLS", "06:00", "07:40", 1540, "Daily", "SC,KZJ,RDM,MCI,BPQ,NGP,BPL,JHS,AGC", "SUPERFAST", 745, 1980, 2850, 4820, 0),
        TrainEntity("12840", "Howrah Mail", "MAS", "HWH", "19:00", "23:00", 1680, "Daily", "NLR,OGL,BZA,EE,RJY,VSKP,BAM,KUR,BBS", "SUPERFAST", 695, 1840, 2670, 4510, 0),
        TrainEntity("12296", "Sanghamitra Express", "SBC", "PNBE", "09:00", "09:20", 2900, "Daily", "KJM,JTJ,MAS,BZA,WL,NGP,JBP,PRYJ,DDU", "SUPERFAST", 895, 2370, 3450, 5840, 0),
        TrainEntity("12393", "Sampoorna Kranti Express", "PNBE", "NDLS", "19:25", "07:55", 750, "Daily", "ARA,BXR,DDU,MZP,CNB", "SUPERFAST", 520, 1390, 1980, 3350, 0),
        TrainEntity("20901", "Vande Bharat Express", "MMCT", "ADI", "06:00", "11:25", 325, "Mon, Tue, Wed, Thu, Fri, Sat", "BVI,ST,BRC", "VANDE_BHARAT", 0, 0, 0, 2505, 1385)
    )

    suspend fun seedDatabaseIfEmpty(database: AppDatabase) = withContext(Dispatchers.IO) {
        // Remove the old globally seeded demo ticket from installations that already ran older builds.
        database.passengerDao().deletePassengersForPnr("4829104812")
        database.notificationDao().deleteNotificationsForPnr("4829104812")
        database.bookingDao().deleteBookingByPnr("4829104812")

        val stationCount = database.stationDao().getStationCount()
        if (stationCount > 0) return@withContext

        // 1. Insert 30 Stations
        database.stationDao().insertStations(STATIONS)

        // 2. Insert 20 Trains
        database.trainDao().insertTrains(TRAINS)

        // 3. Generate Inventory for the next 60 days
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val calendar = Calendar.getInstance()

        val inventories = mutableListOf<ClassInventoryEntity>()

        for (dayOffset in 0..60) {
            val dateCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val dateString = dateFormat.format(dateCal.time)

            for (train in TRAINS) {
                // Determine classes supported by train
                val classes = mutableListOf<Pair<String, Int>>() // Pair<ClassCode, TotalCapacity>
                if (train.baseFare1A > 0) classes.add("1A" to 24)
                if (train.baseFare2A > 0) classes.add("2A" to 48)
                if (train.baseFare3A > 0) classes.add("3A" to 72)
                if (train.baseFareSL > 0) classes.add("SL" to 120)
                if (train.baseFareCC > 0) classes.add("CC" to 78)

                for ((cClass, capacity) in classes) {
                    // Realistic variance: near dates (0-3 days) have high demand
                    val (available, rac, wl) = when {
                        dayOffset == 0 -> {
                            // Current day: mostly packed, some RAC or WL
                            Triple(0, 4, 8)
                        }
                        dayOffset in 1..4 -> {
                            // High demand: low seats or RAC
                            val avail = if (dayOffset % 2 == 0) 6 else 0
                            val racCount = if (avail == 0) 3 else 0
                            val wlCount = if (avail == 0 && dayOffset == 1) 5 else 0
                            Triple(avail, racCount, wlCount)
                        }
                        dayOffset in 5..14 -> {
                            // Moderate demand
                            Triple((capacity * 0.45).toInt(), 0, 0)
                        }
                        else -> {
                            // Plentiful availability for future dates
                            Triple((capacity * 0.85).toInt(), 0, 0)
                        }
                    }

                    inventories.add(
                        ClassInventoryEntity(
                            trainNumber = train.number,
                            journeyDate = dateString,
                            coachClass = cClass,
                            totalSeats = capacity,
                            availableSeats = available,
                            racSeats = rac,
                            waitlistSeats = wl
                        )
                    )
                }
            }
        }

        // Bulk insert inventories
        database.classInventoryDao().insertInventories(inventories)

        // Do not seed sample bookings, passengers, or notifications.
        // Demo records in a shared local database can appear to unrelated accounts.

        // 6. Seed Users (1 Admin and 1 Test User)
        val adminUser = com.example.data.entity.UserEntity(
            name = "RailSmart Admin",
            email = "admin@railsmart.in",
            mobile = "9999999999",
            password = "Admin@123",
            isAdmin = true,
            smsNotificationsEnabled = true
        )
        val testUser = com.example.data.entity.UserEntity(
            name = "Rahul Sharma",
            email = "user@railsmart.in",
            mobile = "9876543210",
            password = "User@123",
            isAdmin = false,
            smsNotificationsEnabled = true
        )
        database.userDao().insertUsers(listOf(adminUser, testUser))
    }
}
