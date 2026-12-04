package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.repository.RailRepository
import com.example.data.seed.DatabaseSeeder
import com.example.service.ChatbotService
import com.example.service.PassengerInput
import com.example.util.WhatsAppHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class TrainSortOption(val id: String, val label: String) {
    DEPARTURE_EARLIEST("departure", "Departure (Early)"),
    DURATION_FASTEST("duration", "Fastest"),
    FARE_LOWEST("fare", "Lowest Fare"),
    NAME_AZ("name", "Train Name")
}

data class TrainWithAvailability(
    val train: TrainEntity,
    val inventories: Map<String, ClassInventoryEntity>,
    val fromStation: StationEntity?,
    val toStation: StationEntity?,
    val isConnecting: Boolean = false,
    val connectingHub: StationEntity? = null,
    val secondLegTrain: TrainEntity? = null,
    val secondLegInventories: Map<String, ClassInventoryEntity> = emptyMap(),
    val searchedFromCode: String = train.fromStationCode,
    val searchedToCode: String = train.toStationCode
)

data class TrackedPnrDetails(
    val booking: BookingEntity,
    val passengers: List<PassengerEntity>,
    val train: TrainEntity?,
    val fromStation: StationEntity?,
    val toStation: StationEntity?,
    val refunds: List<RefundEntity>
)

sealed interface BookingState {
    object Idle : BookingState
    object Loading : BookingState
    data class Success(val booking: BookingEntity) : BookingState
    data class Error(val message: String) : BookingState
}

sealed interface CancellationState {
    object Idle : CancellationState
    object Loading : CancellationState
    data class Success(val refunds: List<RefundEntity>) : CancellationState
    data class Error(val message: String) : CancellationState
}

class RailViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    val repository = RailRepository(database)
    private val chatbotService = ChatbotService(repository)
    private val prefs = application.getSharedPreferences("railsmart_prefs", Context.MODE_PRIVATE)

    val allStations: StateFlow<List<StationEntity>> = repository.allStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookings: StateFlow<List<BookingEntity>> = repository.allBookings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<NotificationEntity>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = repository.unreadNotificationsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalRevenue: StateFlow<Double?> = repository.totalRevenueFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalBookingsCount: StateFlow<Int> = repository.totalBookingsCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val cancellationsCount: StateFlow<Int> = repository.cancellationsCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Search State
    private val _fromStation = MutableStateFlow<StationEntity?>(null)
    val fromStation: StateFlow<StationEntity?> = _fromStation.asStateFlow()

    private val _toStation = MutableStateFlow<StationEntity?>(null)
    val toStation: StateFlow<StationEntity?> = _toStation.asStateFlow()

    private val _journeyDate = MutableStateFlow(getTomorrowDateString())
    val journeyDate: StateFlow<String> = _journeyDate.asStateFlow()

    private val _selectedClassFilter = MutableStateFlow("ALL")
    val selectedClassFilter: StateFlow<String> = _selectedClassFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(TrainSortOption.DEPARTURE_EARLIEST)
    val sortOption: StateFlow<TrainSortOption> = _sortOption.asStateFlow()

    private val _rawSearchResults = MutableStateFlow<List<TrainWithAvailability>>(emptyList())
    private val _searchResults = MutableStateFlow<List<TrainWithAvailability>>(emptyList())
    val searchResults: StateFlow<List<TrainWithAvailability>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchValidationError = MutableStateFlow<String?>(null)
    val searchValidationError: StateFlow<String?> = _searchValidationError.asStateFlow()

    private val _searchCompletionEvent = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val searchCompletionEvent: SharedFlow<Int> = _searchCompletionEvent.asSharedFlow()

    // Booking Flow State
    private val _bookingState = MutableStateFlow<BookingState>(BookingState.Idle)
    val bookingState: StateFlow<BookingState> = _bookingState.asStateFlow()

    // PNR Tracking State
    private val _pnrQuery = MutableStateFlow("")
    val pnrQuery: StateFlow<String> = _pnrQuery.asStateFlow()

    private val _trackedPnr = MutableStateFlow<TrackedPnrDetails?>(null)
    val trackedPnr: StateFlow<TrackedPnrDetails?> = _trackedPnr.asStateFlow()

    private val _pnrError = MutableStateFlow<String?>(null)
    val pnrError: StateFlow<String?> = _pnrError.asStateFlow()

    private val _cancellationState = MutableStateFlow<CancellationState>(CancellationState.Idle)
    val cancellationState: StateFlow<CancellationState> = _cancellationState.asStateFlow()

    // Chatbot State
    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    // Theme Preference State (System, Light, Dark) - persisted in SharedPreferences
    private val _themeMode = MutableStateFlow(loadSavedThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    // User Authentication State
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    // WhatsApp OTP State
    private val _whatsappOtp = MutableStateFlow<String?>(null)
    val whatsappOtp: StateFlow<String?> = _whatsappOtp.asStateFlow()

    private val _otpMobile = MutableStateFlow("")
    val otpMobile: StateFlow<String> = _otpMobile.asStateFlow()

    private val _isOtpSent = MutableStateFlow(false)
    val isOtpSent: StateFlow<Boolean> = _isOtpSent.asStateFlow()

    init {
        viewModelScope.launch {
            // Seed database with 30 stations, 20 trains, 60 days inventory, sample trip, users
            DatabaseSeeder.seedDatabaseIfEmpty(database)

            // Initialize default search stations (NDLS -> HWH)
            val stations = allStations.first { it.isNotEmpty() }
            _fromStation.value = stations.find { it.code == "NDLS" } ?: stations.firstOrNull()
            _toStation.value = stations.find { it.code == "HWH" } ?: stations.getOrNull(1)

            // Trigger initial search
            searchTrains()

            // Always start signed out. A user must explicitly authenticate on every app launch.
            _currentUser.value = null
            _trackedPnr.value = null
        }
    }

    private fun loadSavedThemeMode(): ThemeMode {
        val raw = prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    private fun getTomorrowDateString(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return format.format(cal.time)
    }

    fun setFromStation(station: StationEntity?) {
        _fromStation.value = station
        _searchValidationError.value = null
    }

    fun setToStation(station: StationEntity?) {
        _toStation.value = station
        _searchValidationError.value = null
    }

    fun clearSearchValidationError() {
        _searchValidationError.value = null
    }

    fun swapStations() {
        val temp = _fromStation.value
        _fromStation.value = _toStation.value
        _toStation.value = temp
        _searchValidationError.value = null
        searchTrains()
    }

    fun setJourneyDate(date: String) {
        _journeyDate.value = date
        searchTrains()
    }

    fun setClassFilter(cClass: String) {
        _selectedClassFilter.value = cClass
    }

    fun setSortOption(option: TrainSortOption) {
        _sortOption.value = option
        applySorting()
    }

    fun selectRouteByCodes(fromCode: String, toCode: String) {
        viewModelScope.launch {
            val fromSt = repository.getStationByCode(fromCode)
            val toSt = repository.getStationByCode(toCode)
            if (fromSt != null && toSt != null) {
                _fromStation.value = fromSt
                _toStation.value = toSt
                _searchValidationError.value = null
                searchTrains()
            }
        }
    }

    private fun applySorting() {
        val list = _rawSearchResults.value
        val sorted = when (_sortOption.value) {
            TrainSortOption.DEPARTURE_EARLIEST -> list.sortedBy { it.train.departureTime }
            TrainSortOption.DURATION_FASTEST -> list.sortedBy { it.train.durationMinutes }
            TrainSortOption.FARE_LOWEST -> list.sortedBy { it.train.getLowestFare() }
            TrainSortOption.NAME_AZ -> list.sortedBy { it.train.name }
        }
        _searchResults.value = sorted
    }

    fun searchTrains() {
        val from = _fromStation.value?.code
        val to = _toStation.value?.code

        if (from.isNullOrBlank()) {
            _searchValidationError.value = "Please select an Origin Station"
            return
        }
        if (to.isNullOrBlank()) {
            _searchValidationError.value = "Please select a Destination Station"
            return
        }
        if (from.equals(to, ignoreCase = true)) {
            _searchValidationError.value = "Origin and destination stations cannot be the same ($from)"
            return
        }

        _searchValidationError.value = null
        val date = _journeyDate.value

        viewModelScope.launch {
            _isSearching.value = true
            try {
                val directTrains = repository.searchTrains(from, to, date)
                if (directTrains.isNotEmpty()) {
                    val results = directTrains.map { train ->
                        repository.ensureInventoriesForDate(train.number, date)
                        val invList = repository.getInventoriesForTrain(train.number, date).first()
                        val invMap = invList.associateBy { it.coachClass }
                        val stFrom = repository.getStationByCode(train.fromStationCode)
                        val stTo = repository.getStationByCode(train.toStationCode)
                        TrainWithAvailability(
                            train = train,
                            inventories = invMap,
                            fromStation = stFrom,
                            toStation = stTo,
                            searchedFromCode = from,
                            searchedToCode = to
                        )
                    }
                    _rawSearchResults.value = results
                } else {
                    // Connecting Trains fallback via major junction hubs
                    val connectingPairs = repository.findConnectingTrains(from, to, date)
                    val connectingResults = connectingPairs.map { pair ->
                        repository.ensureInventoriesForDate(pair.firstTrain.number, date)
                        repository.ensureInventoriesForDate(pair.secondTrain.number, date)

                        val invList1 = repository.getInventoriesForTrain(pair.firstTrain.number, date).first()
                        val invList2 = repository.getInventoriesForTrain(pair.secondTrain.number, date).first()
                        val hubStation = repository.getStationByCode(pair.hubStationCode)
                        val stFrom = repository.getStationByCode(pair.firstTrain.fromStationCode)
                        val stTo = repository.getStationByCode(pair.secondTrain.toStationCode)

                        TrainWithAvailability(
                            train = pair.firstTrain,
                            inventories = invList1.associateBy { it.coachClass },
                            fromStation = stFrom,
                            toStation = stTo,
                            isConnecting = true,
                            connectingHub = hubStation,
                            secondLegTrain = pair.secondTrain,
                            secondLegInventories = invList2.associateBy { it.coachClass },
                            searchedFromCode = from,
                            searchedToCode = to
                        )
                    }
                    _rawSearchResults.value = connectingResults
                }
                applySorting()
                _searchCompletionEvent.emit(_searchResults.value.size)
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun initiateBooking(
        trainNumber: String,
        journeyDate: String,
        coachClass: String,
        fromCode: String,
        toCode: String,
        passengers: List<PassengerInput>,
        userName: String,
        userMobile: String,
        userEmail: String,
        paymentMethod: String
    ) {
        viewModelScope.launch {
            _bookingState.value = BookingState.Loading
            val result = repository.createBooking(
                trainNumber = trainNumber,
                journeyDate = journeyDate,
                coachClass = coachClass,
                fromStationCode = fromCode,
                toStationCode = toCode,
                passengersInput = passengers,
                userName = userName,
                userMobile = userMobile,
                userEmail = userEmail,
                paymentMethod = paymentMethod
            )

            result.onSuccess { booking ->
                _bookingState.value = BookingState.Success(booking)
                searchTrains() // refresh inventories
                loadPnrDetails(booking.pnr)
            }.onFailure { err ->
                _bookingState.value = BookingState.Error(err.message ?: "Booking transaction failed")
            }
        }
    }

    fun resetBookingState() {
        _bookingState.value = BookingState.Idle
    }

    fun clearPnrError() {
        _pnrError.value = null
    }

    fun loadPnrDetails(pnr: String) {
        val cleanPnr = pnr.trim()
        _pnrQuery.value = cleanPnr
        if (cleanPnr.length != 10) {
            _pnrError.value = "Please enter a valid 10-digit PNR number."
            _trackedPnr.value = null
            return
        }
        viewModelScope.launch {
            val booking = repository.getBookingByPnr(cleanPnr)
            if (booking != null) {
                val user = _currentUser.value
                val canView = user?.isAdmin == true || (user != null && booking.userMobile == user.mobile)
                if (!canView) {
                    _trackedPnr.value = null
                    _pnrError.value = "PNR $cleanPnr is linked to a different passenger account."
                    return@launch
                }

                val passengers = repository.getPassengersList(cleanPnr)
                val train = repository.getTrainByNumber(booking.trainNumber)
                val from = repository.getStationByCode(booking.fromStationCode)
                val to = repository.getStationByCode(booking.toStationCode)
                val refunds = repository.getRefundsByPnr(cleanPnr)

                _pnrError.value = null
                _trackedPnr.value = TrackedPnrDetails(
                    booking = booking,
                    passengers = passengers,
                    train = train,
                    fromStation = from,
                    toStation = to,
                    refunds = refunds
                )
            } else {
                _trackedPnr.value = null
                _pnrError.value = "PNR $cleanPnr was not found in the reservation database."
            }
        }
    }

    fun cancelPassengers(pnr: String, passengerIds: List<Long>) {
        viewModelScope.launch {
            _cancellationState.value = CancellationState.Loading
            val result = repository.cancelPassengers(pnr, passengerIds)
            result.onSuccess { refunds ->
                _cancellationState.value = CancellationState.Success(refunds)
                loadPnrDetails(pnr)
                searchTrains()
            }.onFailure { err ->
                _cancellationState.value = CancellationState.Error(err.message ?: "Cancellation failed")
            }
        }
    }

    fun resetCancellationState() {
        _cancellationState.value = CancellationState.Idle
    }

    fun sendChatMessage(text: String) {
        val message = text.trim()
        if (message.isEmpty() || _isChatSending.value) return

        viewModelScope.launch {
            _isChatSending.value = true
            repository.saveChatMessage("user", message)
            val reply = chatbotService.processMessage(message, _currentUser.value)
            repository.saveChatMessage("assistant", reply)
            _isChatSending.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChat()
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
        }
    }

    fun markAllNotificationsRead() {
        val user = _currentUser.value
        viewModelScope.launch {
            repository.markAllNotificationsAsRead(
                userMobile = user?.mobile,
                isAdmin = user?.isAdmin == true
            )
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun updateInventoryByAdmin(inventory: ClassInventoryEntity) {
        viewModelScope.launch {
            repository.updateInventory(inventory)
            searchTrains()
        }
    }

    // THEME PREFERENCE METHODS
    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun toggleNextThemeMode() {
        val next = when (_themeMode.value) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
    }

    companion object {
        const val SPECIAL_CHARACTERS = "!@#$%^&*()_+-=[]{}|;':\",./<>?`~"

        fun validatePasswordComplexity(password: String): String? {
            if (password.length < 8) {
                return "Password must be at least 8 characters long."
            }
            if (!password.any { it.isDigit() }) {
                return "Password must contain at least one number (0-9)."
            }
            if (!password.any { it in SPECIAL_CHARACTERS }) {
                return "Password must contain at least one special character (!@#$%^&*)."
            }
            return null
        }
    }

    // USER AUTHENTICATION METHODS
    fun login(emailOrMobile: String, pass: String) {
        if (emailOrMobile.isBlank() || pass.isBlank()) {
            _authError.value = "Please enter both identifier and password."
            return
        }

        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            val result = repository.login(emailOrMobile, pass)
            result.onSuccess { user ->
                _currentUser.value = user
                _isAuthLoading.value = false
            }.onFailure { err ->
                _authError.value = err.message ?: "Login failed"
                _isAuthLoading.value = false
            }
        }
    }

    // WHATSAPP OTP VERIFICATION
    fun requestWhatsAppOtp(context: Context, mobile: String) {
        val cleanMobile = mobile.trim().replace(Regex("[^0-9]"), "")
        if (cleanMobile.length < 10) {
            _authError.value = "Please enter a valid 10-digit mobile number."
            return
        }
        val generatedCode = (100000..999999).random().toString()
        _whatsappOtp.value = generatedCode
        _otpMobile.value = cleanMobile
        _isOtpSent.value = true
        _authError.value = null

        WhatsAppHelper.sendOtpViaWhatsApp(context, cleanMobile, generatedCode)
    }

    fun verifyWhatsAppOtp(enteredOtp: String) {
        val expected = _whatsappOtp.value
        val cleanEntered = enteredOtp.trim()
        if (expected == null || cleanEntered != expected) {
            _authError.value = "Invalid OTP code. Please enter the 6-digit code received on WhatsApp."
            return
        }

        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            try {
                val user = repository.getOrCreateUserByMobile(_otpMobile.value)
                _currentUser.value = user
                _isOtpSent.value = false
                _whatsappOtp.value = null
            } catch (e: Exception) {
                _authError.value = e.message ?: "Authentication failed"
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun quickFillOtp(): String {
        return _whatsappOtp.value ?: ""
    }

    fun resetOtpState() {
        _isOtpSent.value = false
        _whatsappOtp.value = null
        _authError.value = null
    }

    fun loginAsGuest() {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            try {
                val guest = repository.getOrCreateGuestUser()
                _currentUser.value = guest
            } catch (e: Exception) {
                _authError.value = e.message ?: "Guest sign-in failed"
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun register(name: String, email: String, mobile: String, pass: String) {
        if (name.trim().length < 2) {
            _authError.value = "Please enter your full name (at least 2 characters)."
            return
        }
        if (!email.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) {
            _authError.value = "Please enter a valid email address."
            return
        }
        if (mobile.trim().length != 10 || !mobile.trim().all { it.isDigit() }) {
            _authError.value = "Please enter a valid 10-digit mobile number."
            return
        }
        val validationErr = validatePasswordComplexity(pass)
        if (validationErr != null) {
            _authError.value = validationErr
            return
        }

        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            val result = repository.register(name, email, mobile, pass)
            result.onSuccess { user ->
                _currentUser.value = user
                _isAuthLoading.value = false
            }.onFailure { err ->
                _authError.value = err.message ?: "Registration failed"
                _isAuthLoading.value = false
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _pnrQuery.value = ""
        _trackedPnr.value = null
        _pnrError.value = null
        _bookingState.value = BookingState.Idle
        _cancellationState.value = CancellationState.Idle
        _whatsappOtp.value = null
        _otpMobile.value = ""
        _isOtpSent.value = false
        _authError.value = null
    }

    fun toggleSmsNotifications(enabled: Boolean) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(smsNotificationsEnabled = enabled)
            repository.updateUser(updated)
            _currentUser.value = updated
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }
}
