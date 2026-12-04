package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ChatAssistantSheet
import com.example.ui.components.ExpressiveTopBar
import com.example.ui.components.FloatingLiquidDock
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LivingDynamicBackdrop
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MyBookingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PnrStatusScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CoralAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanBright
import com.example.ui.theme.EmeraldLuminous
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.RailSmartTheme
import com.example.ui.theme.RoseElectric
import com.example.ui.theme.TabAccentPalette
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.RailViewModel
import com.example.ui.viewmodel.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val viewModel: RailViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            var selectedTab by remember { mutableStateOf(RailTab.SEARCH) }
            val accentPalette = remember(selectedTab) { accentForTab(selectedTab) }

            RailSmartTheme(darkTheme = isDark, accentPalette = accentPalette) {
                RailSmartApp(
                    viewModel = viewModel,
                    isDark = isDark,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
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

fun accentForTab(tab: RailTab): TabAccentPalette = when (tab) {
    RailTab.SEARCH -> TabAccentPalette(ElectricCyanBright, WarmAmber, ElectricCyan)
    RailTab.PNR -> TabAccentPalette(ElectricCyanBright, EmeraldLuminous, EmeraldLuminous)
    RailTab.BOOKINGS -> TabAccentPalette(WarmAmber, ElectricCyanBright, WarmAmber)
    RailTab.NOTIFICATIONS -> TabAccentPalette(CoralAmber, ElectricCyanBright, CoralAmber)
    RailTab.PROFILE -> TabAccentPalette(IndigoElectric, ElectricCyanBright, IndigoElectric)
    RailTab.ADMIN -> TabAccentPalette(WarmAmber, RoseElectric, RoseElectric)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RailSmartApp(
    viewModel: RailViewModel = viewModel(),
    isDark: Boolean = true,
    selectedTab: RailTab = RailTab.SEARCH,
    onSelectTab: (RailTab) -> Unit = {}
) {
    var showChatSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentUser by viewModel.currentUser.collectAsState()
    val notifications by viewModel.allNotifications.collectAsState()
    val bookings by viewModel.allBookings.collectAsState()
    val visibleBookings = remember(bookings, currentUser) {
        bookings.filter {
            currentUser?.isAdmin == true || (currentUser != null && it.userMobile == currentUser?.mobile)
        }
    }
    val visiblePnr = remember(visibleBookings) { visibleBookings.map { it.pnr }.toSet() }
    val unreadCount = remember(notifications, visiblePnr, currentUser) {
        notifications.count {
            !it.isRead && (currentUser?.isAdmin == true || (it.pnr != null && it.pnr in visiblePnr))
        }
    }
    val latestActiveBooking = remember(visibleBookings) {
        visibleBookings.firstOrNull { it.status != "CANCELLED" }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Living Dynamic Canvas Backdrop across all states
        LivingDynamicBackdrop()

        // If user is logged out, show the dedicated Login/Register screen over the living obsidian canvas
        if (currentUser == null) {
            LoginScreen(
                viewModel = viewModel,
                isDark = isDark,
                onToggleTheme = {
                    viewModel.setThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                },
                onLoginSuccess = { onSelectTab(RailTab.SEARCH) },
                onDismiss = null,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            )
            return@Box
        }

        BackHandler(enabled = selectedTab != RailTab.SEARCH) {
            onSelectTab(RailTab.SEARCH)
        }

        if (showChatSheet) {
            ChatAssistantSheet(
                viewModel = viewModel,
                sheetState = sheetState,
                onDismiss = { showChatSheet = false }
            )
        }

        // Main Expressive Chrome Layout
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Floating Header + Live Activity Capsule
            ExpressiveTopBar(
                isDark = isDark,
                isAdmin = currentUser?.isAdmin == true,
                selectedTab = selectedTab,
                activeBooking = latestActiveBooking,
                unreadCount = unreadCount,
                onToggleTheme = {
                    viewModel.setThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                },
                onOpenAdmin = { onSelectTab(RailTab.ADMIN) },
                onOpenAi = { showChatSheet = true },
                onNavigateToPnr = { pnr ->
                    viewModel.loadPnrDetails(pnr)
                    onSelectTab(RailTab.PNR)
                },
                onNavigateToAlerts = { onSelectTab(RailTab.NOTIFICATIONS) },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Active Screen Content (with generous top/bottom clearance for floating chrome)
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 62.dp, bottom = 0.dp),
                label = "tab_content_transition"
            ) { tab ->
                when (tab) {
                    RailTab.SEARCH -> SearchScreen(
                        viewModel = viewModel,
                        onNavigateToPnr = { pnr ->
                            viewModel.loadPnrDetails(pnr)
                            onSelectTab(RailTab.PNR)
                        }
                    )
                    RailTab.PNR -> PnrStatusScreen(viewModel = viewModel)
                    RailTab.BOOKINGS -> MyBookingsScreen(
                        viewModel = viewModel,
                        onViewTicket = { pnr ->
                            viewModel.loadPnrDetails(pnr)
                            onSelectTab(RailTab.PNR)
                        }
                    )
                    RailTab.NOTIFICATIONS -> NotificationsScreen(
                        viewModel = viewModel,
                        onNavigateToPnr = { pnr ->
                            viewModel.loadPnrDetails(pnr)
                            onSelectTab(RailTab.PNR)
                        }
                    )
                    RailTab.PROFILE -> ProfileScreen(
                        viewModel = viewModel,
                        onRequireLogin = { onSelectTab(RailTab.SEARCH) }
                    )
                    RailTab.ADMIN -> if (currentUser?.isAdmin == true) {
                        AdminScreen(viewModel = viewModel)
                    } else {
                        SearchScreen(
                            viewModel = viewModel,
                            onNavigateToPnr = { pnr ->
                                viewModel.loadPnrDetails(pnr)
                                onSelectTab(RailTab.PNR)
                            }
                        )
                    }
                }
            }

            // Floating AI Pill CTA above the dock
            if (!showChatSheet) {
                val accent = LocalTabAccent.current
                LiquidGlassSurface(
                    shape = CircleShape,
                    onClick = { showChatSheet = true },
                    tintColor = accent.primary.copy(alpha = 0.92f),
                    borderColor = Color.White.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 18.dp, bottom = 86.dp)
                        .testTag("floating_ai_assistant_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF04131A),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ask AI",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = Color(0xFF04131A)
                        )
                    }
                }
            }

            // Floating Centered Liquid Glass Pill Dock
            FloatingLiquidDock(
                selectedTab = selectedTab,
                unreadCount = unreadCount,
                onSelectTab = onSelectTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )
        }
    }
}
