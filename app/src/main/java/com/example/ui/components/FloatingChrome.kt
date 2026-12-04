package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookOnline
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.RailTab
import com.example.data.entity.BookingEntity
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.TabularMonoStyle
import com.example.ui.theme.WarmAmber

data class DockNavItem(
    val tab: RailTab,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0
)

/**
 * Floating centered Liquid Glass header with Brand identity, Live Activity Capsule
 * (expands smoothly on tap), 1-tap Spatial Daylight / Obsidian Fluid toggle, and AI button.
 */
@Composable
fun ExpressiveTopBar(
    isDark: Boolean,
    isAdmin: Boolean,
    selectedTab: RailTab,
    activeBooking: BookingEntity?,
    unreadCount: Int,
    onToggleTheme: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAi: () -> Unit,
    onNavigateToPnr: (String) -> Unit,
    onNavigateToAlerts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
    var capsuleExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact Brand Mark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(listOf(accent.primary, accent.secondary))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Train,
                        contentDescription = null,
                        tint = Color(0xFF04131A),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "RAILSMART",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isDark) "Obsidian Fluid" else "Spatial Daylight",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent.primary
                    )
                }
            }

            // Live Activity Capsule (Center/Right)
            LiquidGlassSurface(
                shape = CircleShape,
                onClick = { capsuleExpanded = !capsuleExpanded },
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                modifier = Modifier.testTag("live_activity_capsule")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (unreadCount > 0) WarmAmber else StatusAvailable)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val capsuleLabel = when {
                        activeBooking != null -> "PNR ${activeBooking.pnr.takeLast(4)}"
                        unreadCount > 0 -> "$unreadCount Alert${if (unreadCount > 1) "s" else ""}"
                        else -> "LIVE"
                    }
                    Text(
                        text = capsuleLabel,
                        style = TabularMonoStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Right Action Pills (1-tap Theme Toggle, Admin, AI)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("theme_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (isDark) "Switch to Spatial Daylight" else "Switch to Obsidian Fluid",
                        tint = if (isDark) WarmAmber else accent.primary,
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.Center)
                    )
                }

                if (isAdmin) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        onClick = onOpenAdmin,
                        tintColor = if (selectedTab == RailTab.ADMIN) accent.secondary.copy(alpha = 0.25f) else null,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("admin_top_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Console",
                            tint = if (selectedTab == RailTab.ADMIN) accent.secondary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.Center)
                        )
                    }
                }

                LiquidGlassSurface(
                    shape = CircleShape,
                    onClick = onOpenAi,
                    tintColor = accent.primary.copy(alpha = if (tokens.isDark) 0.18f else 0.16f),
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("ai_assistant_top_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Assistant",
                        tint = accent.primary,
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.Center)
                    )
                }
            }
        }

        // Expandable Live Activity Details Drawer
        AnimatedVisibility(visible = capsuleExpanded) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = 380f
                        )
                    ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeBooking != null) {
                                "Active Journey • #${activeBooking.trainNumber}"
                            } else {
                                "RailSmart Live Reservation Engine"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeBooking != null) {
                                "${activeBooking.fromStationCode} ➔ ${activeBooking.toStationCode} on ${activeBooking.journeyDate} (${activeBooking.status})"
                            } else {
                                "Real-time 60-day quota sync • $unreadCount unread alert(s)"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    if (activeBooking != null) {
                        GlossyPillButton(
                            onClick = {
                                capsuleExpanded = false
                                onNavigateToPnr(activeBooking.pnr)
                            },
                            minHeight = 34.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Track PNR", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        GlossyPillButton(
                            onClick = {
                                capsuleExpanded = false
                                onNavigateToAlerts()
                            },
                            minHeight = 34.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Alerts", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating centered Liquid Glass pill dock with an animated sliding liquid indicator
 * that glides and bounces smoothly to the active tab.
 */
@Composable
fun FloatingLiquidDock(
    selectedTab: RailTab,
    unreadCount: Int,
    onSelectTab: (RailTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalTabAccent.current
    val tokens = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current

    val items = remember(unreadCount) {
        listOf(
            DockNavItem(RailTab.SEARCH, "Search", Icons.Default.Search, "tab_search"),
            DockNavItem(RailTab.PNR, "PNR", Icons.Default.ConfirmationNumber, "tab_pnr"),
            DockNavItem(RailTab.BOOKINGS, "Trips", Icons.Default.BookOnline, "tab_bookings"),
            DockNavItem(RailTab.NOTIFICATIONS, "Alerts", Icons.Default.Notifications, "tab_alerts", unreadCount),
            DockNavItem(RailTab.PROFILE, "Account", Icons.Default.Person, "tab_profile")
        )
    }

    val activeIndex = items.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = CircleShape,
        enableTilt = false,
        tintColor = if (tokens.isDark) Color(0xCC0C1324) else Color(0xEBFFFFFF),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val slotWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * activeIndex,
                animationSpec = if (tokens.reducedMotion) {
                    tween(100)
                } else {
                    spring(dampingRatio = 0.60f, stiffness = 420f)
                },
                label = "dock_pill_offset"
            )
            val indicatorColor by animateColorAsState(
                targetValue = accent.primary.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
                animationSpec = tween(400),
                label = "dock_pill_color"
            )

            // Morphing Sliding Liquid Pill Indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .height(52.dp)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
                    .border(
                        width = 1.dp,
                        color = accent.primary.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.tab == selectedTab
                    val itemScale by animateFloatAsState(
                        targetValue = if (isSelected && !tokens.reducedMotion) 1.05f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                        label = "dock_item_scale_${item.label}"
                    )
                    val contentColor = if (isSelected) {
                        accent.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(item.tab)
                                }
                            )
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier.size((20 * itemScale).dp)
                                )
                                if (item.badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 6.dp, y = (-3).dp)
                                            .clip(CircleShape)
                                            .background(WarmAmber)
                                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.badgeCount.coerceAtMost(99).toString(),
                                            color = Color(0xFF1F1100),
                                            style = TabularMonoStyle,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
