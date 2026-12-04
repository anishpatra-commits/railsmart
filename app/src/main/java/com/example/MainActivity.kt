package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookOnline
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ChatAssistantSheet
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MyBookingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PnrStatusScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.RailNavyContainer
import com.example.ui.theme.RailNavyPrimary
import com.example.ui.theme.RailSaffron
import com.example.ui.theme.RailSmartTheme
import com.example.ui.viewmodel.RailViewModel
import com.example.ui.viewmodel.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: RailViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            RailSmartTheme(darkTheme = isDark) {
                RailSmartApp(viewModel = viewModel)
            }
        }
    }
}

enum class RailTab(val title: String) {
    SEARCH("Search"),
    PNR("PNR Status"),
    BOOKINGS("My Trips"),
    NOTIFICATIONS("Alerts"),
    PROFILE("Account"),
    ADMIN("Admin")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RailSmartApp(viewModel: RailViewModel = viewModel()) {
    var selectedTab by remember { mutableStateOf(RailTab.SEARCH) }
    var showChatSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentUser by viewModel.currentUser.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val notifications by viewModel.allNotifications.collectAsState()
    val bookings by viewModel.allBookings.collectAsState()
    val visiblePnr = bookings.filter {
        currentUser?.isAdmin == true || it.userMobile == currentUser?.mobile
    }.map { it.pnr }.toSet()
    val unreadCount = notifications.count {
        !it.isRead && (currentUser?.isAdmin == true || (it.pnr != null && it.pnr in visiblePnr))
    }

    // If user is logged out, show the dedicated Login/Register screen
    if (currentUser == null) {
        LoginScreen(
            viewModel = viewModel,
            onLoginSuccess = { selectedTab = RailTab.SEARCH },
            onDismiss = null
        )
        return
    }

    BackHandler(enabled = selectedTab != RailTab.SEARCH) {
        selectedTab = RailTab.SEARCH
    }

    if (showChatSheet) {
        ChatAssistantSheet(
            viewModel = viewModel,
            sheetState = sheetState,
            onDismiss = { showChatSheet = false }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(RailNavyPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Train,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "RAILSMART",
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "IRCTC Ticket & Availability Engine",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    // Quick Theme Toggle (Light / Dark / Auto)
                    IconButton(
                        onClick = { viewModel.toggleNextThemeMode() },
                        modifier = Modifier.testTag("theme_toggle_btn")
                    ) {
                        val (icon, tint) = when (themeMode) {
                            ThemeMode.LIGHT -> Icons.Default.LightMode to RailSaffron
                            ThemeMode.DARK -> Icons.Default.DarkMode to Color(0xFF90CAF9)
                            ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto to MaterialTheme.colorScheme.primary
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Toggle Theme ($themeMode)",
                            tint = tint
                        )
                    }

                    // Admin Shortcut icon if user has admin privileges
                    if (currentUser?.isAdmin == true) {
                        IconButton(
                            onClick = { selectedTab = RailTab.ADMIN },
                            modifier = Modifier.testTag("admin_top_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin Console",
                                tint = if (selectedTab == RailTab.ADMIN) RailSaffron else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // AI Assistant button
                    IconButton(
                        onClick = { showChatSheet = true },
                        modifier = Modifier.testTag("ai_assistant_top_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Assistant",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                // Search
                NavigationBarItem(
                    selected = selectedTab == RailTab.SEARCH,
                    onClick = { selectedTab = RailTab.SEARCH },
                    icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    label = { Text("Search", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RailNavyPrimary,
                        selectedTextColor = RailNavyPrimary,
                        indicatorColor = RailNavyContainer
                    ),
                    modifier = Modifier.testTag("tab_search")
                )

                // PNR Status
                NavigationBarItem(
                    selected = selectedTab == RailTab.PNR,
                    onClick = { selectedTab = RailTab.PNR },
                    icon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = "PNR Status") },
                    label = { Text("PNR", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RailNavyPrimary,
                        selectedTextColor = RailNavyPrimary,
                        indicatorColor = RailNavyContainer
                    ),
                    modifier = Modifier.testTag("tab_pnr")
                )

                // My Bookings
                NavigationBarItem(
                    selected = selectedTab == RailTab.BOOKINGS,
                    onClick = { selectedTab = RailTab.BOOKINGS },
                    icon = { Icon(Icons.Default.BookOnline, contentDescription = "My Trips") },
                    label = { Text("My Trips", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RailNavyPrimary,
                        selectedTextColor = RailNavyPrimary,
                        indicatorColor = RailNavyContainer
                    ),
                    modifier = Modifier.testTag("tab_bookings")
                )

                // Alerts
                NavigationBarItem(
                    selected = selectedTab == RailTab.NOTIFICATIONS,
                    onClick = { selectedTab = RailTab.NOTIFICATIONS },
                    icon = {
                        if (unreadCount > 0) {
                            BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                Icon(Icons.Default.Notifications, contentDescription = "Alerts")
                            }
                        } else {
                            Icon(Icons.Default.Notifications, contentDescription = "Alerts")
                        }
                    },
                    label = { Text("Alerts", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RailNavyPrimary,
                        selectedTextColor = RailNavyPrimary,
                        indicatorColor = RailNavyContainer
                    ),
                    modifier = Modifier.testTag("tab_alerts")
                )

                // Profile / Account
                NavigationBarItem(
                    selected = selectedTab == RailTab.PROFILE,
                    onClick = { selectedTab = RailTab.PROFILE },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Account") },
                    label = { Text("Account", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RailNavyPrimary,
                        selectedTextColor = RailNavyPrimary,
                        indicatorColor = RailNavyContainer
                    ),
                    modifier = Modifier.testTag("tab_profile")
                )
            }
        },
        floatingActionButton = {
            if (!showChatSheet) {
                ExtendedFloatingActionButton(
                    onClick = { showChatSheet = true },
                    containerColor = RailNavyPrimary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RailSaffron) },
                    text = { Text("Ask AI Assistant", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    modifier = Modifier.testTag("floating_ai_assistant_btn")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                RailTab.SEARCH -> SearchScreen(
                    viewModel = viewModel,
                    onNavigateToPnr = { pnr ->
                        viewModel.loadPnrDetails(pnr)
                        selectedTab = RailTab.PNR
                    }
                )
                RailTab.PNR -> PnrStatusScreen(
                    viewModel = viewModel
                )
                RailTab.BOOKINGS -> MyBookingsScreen(
                    viewModel = viewModel,
                    onViewTicket = { pnr ->
                        viewModel.loadPnrDetails(pnr)
                        selectedTab = RailTab.PNR
                    }
                )
                RailTab.NOTIFICATIONS -> NotificationsScreen(
                    viewModel = viewModel,
                    onNavigateToPnr = { pnr ->
                        viewModel.loadPnrDetails(pnr)
                        selectedTab = RailTab.PNR
                    }
                )
                RailTab.PROFILE -> ProfileScreen(
                    viewModel = viewModel,
                    onRequireLogin = { selectedTab = RailTab.SEARCH }
                )
                RailTab.ADMIN -> if (currentUser?.isAdmin == true) {
                    AdminScreen(viewModel = viewModel)
                } else {
                    SearchScreen(
                        viewModel = viewModel,
                        onNavigateToPnr = { pnr ->
                            viewModel.loadPnrDetails(pnr)
                            selectedTab = RailTab.PNR
                        }
                    )
                }
            }
        }
    }
}
