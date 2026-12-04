package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.StationEntity
import com.example.data.entity.TrainEntity
import com.example.ui.components.BookingDialog
import com.example.ui.components.StationPickerDialog
import com.example.ui.components.TrainSearchCard
import com.example.ui.theme.RailNavyContainer
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.RailSaffronContainer
import com.example.ui.viewmodel.RailViewModel
import com.example.ui.viewmodel.TrainSortOption
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class PopularRoute(
    val label: String,
    val fromCode: String,
    val toCode: String
)

val POPULAR_ROUTES = listOf(
    PopularRoute("NDLS ⇄ HWH", "NDLS", "HWH"),
    PopularRoute("MMCT ⇄ NDLS", "MMCT", "NDLS"),
    PopularRoute("NDLS ⇄ BSB", "NDLS", "BSB"),
    PopularRoute("MAS ⇄ SBC", "MAS", "SBC"),
    PopularRoute("PNBE ⇄ NDLS", "PNBE", "NDLS"),
    PopularRoute("MAS ⇄ HWH", "MAS", "HWH")
)

@Composable
fun SearchScreen(
    viewModel: RailViewModel,
    onNavigateToPnr: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fromStation by viewModel.fromStation.collectAsState()
    val toStation by viewModel.toStation.collectAsState()
    val journeyDate by viewModel.journeyDate.collectAsState()
    val selectedClassFilter by viewModel.selectedClassFilter.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val allStations by viewModel.allStations.collectAsState()
    val bookingState by viewModel.bookingState.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val searchValidationError by viewModel.searchValidationError.collectAsState()

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val focusManager = LocalFocusManager.current
    var userTriggeredSearch by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.searchCompletionEvent.collect {
            if (userTriggeredSearch) {
                userTriggeredSearch = false
                listState.animateScrollToItem(index = 3)
            }
        }
    }

    var fromQuery by remember { mutableStateOf(fromStation?.let { "${it.name} (${it.code})" } ?: "") }
    var toQuery by remember { mutableStateOf(toStation?.let { "${it.name} (${it.code})" } ?: "") }

    LaunchedEffect(fromStation) {
        fromStation?.let {
            fromQuery = "${it.name} (${it.code})"
        } ?: run {
            if (fromQuery.contains("(")) fromQuery = ""
        }
    }

    LaunchedEffect(toStation) {
        toStation?.let {
            toQuery = "${it.name} (${it.code})"
        } ?: run {
            if (toQuery.contains("(")) toQuery = ""
        }
    }

    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }

    // Active booking target
    var selectedTrainForBooking by remember { mutableStateOf<TrainEntity?>(null) }
    var selectedClassForBooking by remember { mutableStateOf("3A") }
    var selectedBookingFromCode by remember { mutableStateOf("") }
    var selectedBookingToCode by remember { mutableStateOf("") }

    if (showFromPicker) {
        StationPickerDialog(
            title = "Select Origin Station",
            stations = allStations,
            onStationSelected = {
                viewModel.setFromStation(it)
                viewModel.searchTrains()
            },
            onDismiss = { showFromPicker = false }
        )
    }

    if (showToPicker) {
        StationPickerDialog(
            title = "Select Destination Station",
            stations = allStations,
            onStationSelected = {
                viewModel.setToStation(it)
                viewModel.searchTrains()
            },
            onDismiss = { showToPicker = false }
        )
    }

    selectedTrainForBooking?.let { train ->
        val bookFrom = selectedBookingFromCode.ifBlank { fromStation?.code ?: train.fromStationCode }
        val bookTo = selectedBookingToCode.ifBlank { toStation?.code ?: train.toStationCode }
        BookingDialog(
            train = train,
            coachClass = selectedClassForBooking,
            journeyDate = journeyDate,
            fromCode = bookFrom,
            toCode = bookTo,
            bookingState = bookingState,
            currentUser = currentUser,
            onConfirmBooking = { passengers, name, phone, email, method ->
                viewModel.initiateBooking(
                    trainNumber = train.number,
                    journeyDate = journeyDate,
                    coachClass = selectedClassForBooking,
                    fromCode = bookFrom,
                    toCode = bookTo,
                    passengers = passengers,
                    userName = name,
                    userMobile = phone,
                    userEmail = email,
                    paymentMethod = method
                )
            },
            onViewPnr = { pnr ->
                selectedTrainForBooking = null
                viewModel.resetBookingState()
                onNavigateToPnr(pnr)
            },
            onDismiss = {
                selectedTrainForBooking = null
                viewModel.resetBookingState()
            }
        )
    }

    val filteredResults = remember(searchResults, selectedClassFilter) {
        if (selectedClassFilter == "ALL") searchResults
        else searchResults.filter { it.inventories.containsKey(selectedClassFilter) }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            // Route Selection Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header text
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(RailNavyContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Train,
                                    contentDescription = null,
                                    tint = RailNavyPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Station Code Route Search",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row {
                            AssistChip(
                                onClick = { showFromPicker = true },
                                label = { Text("From List", fontSize = 10.sp) },
                                modifier = Modifier.testTag("browse_from_stations_btn")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AssistChip(
                                onClick = { showToPicker = true },
                                label = { Text("To List", fontSize = 10.sp) },
                                modifier = Modifier.testTag("browse_to_stations_btn")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    // Station from input (direct typing with keyboard)
                    StationSearchInputField(
                        label = "Origin Station (Tap to type code or name)",
                        queryText = fromQuery,
                        onQueryChange = { text ->
                            fromQuery = text
                            val match = allStations.find {
                                it.code.equals(text.trim(), ignoreCase = true) ||
                                it.name.equals(text.trim(), ignoreCase = true)
                            }
                            viewModel.setFromStation(match)
                        },
                        selectedStation = fromStation,
                        allStations = allStations,
                        onStationSelected = { station ->
                            viewModel.setFromStation(station)
                            fromQuery = "${station.name} (${station.code})"
                            focusManager.clearFocus()
                        },
                        onClear = {
                            fromQuery = ""
                            viewModel.setFromStation(null)
                        },
                        imeAction = ImeAction.Next,
                        placeholder = "e.g. NDLS, New Delhi, HWH, Howrah",
                        modifier = Modifier.testTag("from_station_input")
                    )

                    // Swap button divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        HorizontalDivider(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center)
                                .padding(end = 48.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.swapStations()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(RailNavyContainer)
                                .testTag("swap_stations_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Swap stations",
                                tint = RailNavyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Station to input (direct typing with keyboard)
                    StationSearchInputField(
                        label = "Destination Station (Tap to type code or name)",
                        queryText = toQuery,
                        onQueryChange = { text ->
                            toQuery = text
                            val match = allStations.find {
                                it.code.equals(text.trim(), ignoreCase = true) ||
                                it.name.equals(text.trim(), ignoreCase = true)
                            }
                            viewModel.setToStation(match)
                        },
                        selectedStation = toStation,
                        allStations = allStations,
                        onStationSelected = { station ->
                            viewModel.setToStation(station)
                            toQuery = "${station.name} (${station.code})"
                            focusManager.clearFocus()
                        },
                        onClear = {
                            toQuery = ""
                            viewModel.setToStation(null)
                        },
                        imeAction = ImeAction.Search,
                        placeholder = "e.g. HWH, Howrah, MMCT, Mumbai",
                        onImeAction = {
                            focusManager.clearFocus()
                            userTriggeredSearch = true
                            viewModel.searchTrains()
                        },
                        modifier = Modifier.testTag("to_station_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Popular Routes Shortcuts
                    Text(
                        text = "Popular Routes",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        POPULAR_ROUTES.forEach { route ->
                            val isCurrent = (fromStation?.code == route.fromCode && toStation?.code == route.toCode)
                            AssistChip(
                                onClick = {
                                    viewModel.selectRouteByCodes(route.fromCode, route.toCode)
                                },
                                label = { Text(route.label, fontSize = 11.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = if (isCurrent) {
                                    AssistChipDefaults.assistChipColors(
                                        containerColor = RailNavyContainer,
                                        labelColor = RailNavyPrimary
                                    )
                                } else {
                                    AssistChipDefaults.assistChipColors()
                                },
                                modifier = Modifier.testTag("popular_route_${route.fromCode}_${route.toCode}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Journey Date Selection Chips
                    Text(
                        text = "Journey Date",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val displayFormat = SimpleDateFormat("EEE, dd MMM", Locale.US)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in 0..7) {
                            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, i) }
                            val dateStr = dateFormat.format(cal.time)
                            val label = if (i == 0) "Today" else if (i == 1) "Tomorrow" else displayFormat.format(cal.time)
                            val isSelected = journeyDate == dateStr

                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setJourneyDate(dateStr) },
                                label = { Text(label, fontSize = 12.sp) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RailNavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Validation Alert Banner
                    if (searchValidationError != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("search_validation_alert"),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Validation Alert",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = searchValidationError ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearSearchValidationError() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss error",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Search Trains Button
                    Button(
                        onClick = {
                            // If fromStation is not yet set, try matching fromQuery
                            if (fromStation == null && fromQuery.isNotBlank()) {
                                val clean = fromQuery.trim()
                                val match = allStations.find { it.code.equals(clean, ignoreCase = true) }
                                    ?: allStations.find { it.name.contains(clean, ignoreCase = true) }
                                if (match != null) {
                                    viewModel.setFromStation(match)
                                }
                            }
                            // If toStation is not yet set, try matching toQuery
                            if (toStation == null && toQuery.isNotBlank()) {
                                val clean = toQuery.trim()
                                val match = allStations.find { it.code.equals(clean, ignoreCase = true) }
                                    ?: allStations.find { it.name.contains(clean, ignoreCase = true) }
                                if (match != null) {
                                    viewModel.setToStation(match)
                                }
                            }
                            focusManager.clearFocus()
                            userTriggeredSearch = true
                            viewModel.searchTrains()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("search_trains_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary)
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Querying Room Database...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Search Trains", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }

        // Sorting Options Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = null,
                            tint = RailNavyPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sort Trains By:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Departure earliest
                        FilterChip(
                            selected = sortOption == TrainSortOption.DEPARTURE_EARLIEST,
                            onClick = { viewModel.setSortOption(TrainSortOption.DEPARTURE_EARLIEST) },
                            label = { Text("Departure (Early)", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RailNavyPrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("sort_chip_departure")
                        )

                        // 2. Duration shortest
                        FilterChip(
                            selected = sortOption == TrainSortOption.DURATION_FASTEST,
                            onClick = { viewModel.setSortOption(TrainSortOption.DURATION_FASTEST) },
                            label = { Text("Fastest Duration", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RailNavyPrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("sort_chip_duration")
                        )

                        // 3. Fare lowest
                        FilterChip(
                            selected = sortOption == TrainSortOption.FARE_LOWEST,
                            onClick = { viewModel.setSortOption(TrainSortOption.FARE_LOWEST) },
                            label = { Text("Lowest Fare", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RailNavyPrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("sort_chip_fare")
                        )

                        // 4. Train Name
                        FilterChip(
                            selected = sortOption == TrainSortOption.NAME_AZ,
                            onClick = { viewModel.setSortOption(TrainSortOption.NAME_AZ) },
                            label = { Text("Train Name", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.SortByAlpha, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RailNavyPrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("sort_chip_name")
                        )
                    }
                }
            }
        }

        // Class Filters Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Coach Class:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf("ALL", "SL", "3A", "2A", "1A", "CC").forEach { cClass ->
                    val isSelected = selectedClassFilter == cClass
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setClassFilter(cClass) },
                        label = { Text(cClass, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RailNavyPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("class_filter_$cClass")
                    )
                }
            }
        }

        // Search Results Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Available Trains (${filteredResults.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sorted by: ${sortOption.label}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
        }

        // Empty state
        if (filteredResults.isEmpty() && !isSearching) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Train,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (searchResults.isNotEmpty() && selectedClassFilter != "ALL") {
                                "No trains with $selectedClassFilter class on this route"
                            } else {
                                "No direct or connecting trains found"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (searchResults.isNotEmpty() && selectedClassFilter != "ALL") {
                                "Found ${searchResults.size} train(s) in other classes. Tap ALL to view all options."
                            } else {
                                "Route between ${fromStation?.code ?: "origin"} and ${toStation?.code ?: "destination"} has no operating trains on $journeyDate."
                            },
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (searchResults.isNotEmpty() && selectedClassFilter != "ALL") {
                                Button(
                                    onClick = { viewModel.setClassFilter("ALL") },
                                    colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary)
                                ) {
                                    Text("Show All Classes", fontSize = 12.sp)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { viewModel.swapStations() }
                                ) {
                                    Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Try Reverse Route", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = {
                                        viewModel.selectRouteByCodes("NDLS", "HWH")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RailNavyPrimary)
                                ) {
                                    Text("Load NDLS ⇄ HWH", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Train Cards List
            items(filteredResults) { trainWithAvail ->
                TrainSearchCard(
                    trainWithAvail = trainWithAvail,
                    onBookClass = { train, cClass, bookFrom, bookTo ->
                        selectedTrainForBooking = train
                        selectedClassForBooking = cClass
                        selectedBookingFromCode = bookFrom
                        selectedBookingToCode = bookTo
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

@Composable
fun StationSearchInputField(
    label: String,
    queryText: String,
    onQueryChange: (String) -> Unit,
    selectedStation: StationEntity?,
    allStations: List<StationEntity>,
    onStationSelected: (StationEntity) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Type station code or name...",
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }

    // Filter matching stations
    val suggestions = remember(queryText, allStations, isFocused) {
        if (!isFocused || queryText.isBlank()) {
            emptyList()
        } else {
            val q = queryText.trim().lowercase()
            allStations.filter { st ->
                st.code.lowercase().contains(q) ||
                st.name.lowercase().contains(q) ||
                st.city.lowercase().contains(q) ||
                st.state.lowercase().contains(q)
            }.take(5)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = queryText,
            onValueChange = { newText ->
                onQueryChange(newText)
                val exactMatch = allStations.find { it.code.equals(newText.trim(), ignoreCase = true) }
                if (exactMatch != null && exactMatch != selectedStation) {
                    onStationSelected(exactMatch)
                }
            },
            label = { Text(label, fontSize = 12.sp) },
            placeholder = { Text(placeholder, fontSize = 12.sp, color = Color.Gray) },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = if (selectedStation != null) RailNavyPrimary else Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    if (selectedStation != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RailNavyPrimary,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = selectedStation.code,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (queryText.isNotEmpty()) {
                        IconButton(
                            onClick = { onClear() },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = { onImeAction() },
                onSearch = { onImeAction() },
                onDone = { onImeAction() }
            ),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RailNavyPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedLabelColor = RailNavyPrimary,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                }
        )

        // Live Suggestions dropdown card
        if (isFocused && suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("suggestions_${label.lowercase().replace(" ", "_")}"),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    suggestions.forEach { station ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onStationSelected(station)
                                    isFocused = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("suggestion_${station.code}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = RailNavyContainer,
                                modifier = Modifier.padding(end = 10.dp)
                            ) {
                                Text(
                                    text = station.code,
                                    color = RailNavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = station.name,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${station.city}, ${station.state}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (station != suggestions.last()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
