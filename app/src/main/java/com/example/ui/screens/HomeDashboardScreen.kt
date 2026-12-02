package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BookingRecord
import com.example.data.model.BusinessWorkspace
import com.example.data.model.MarketplaceListing
import com.example.data.model.OrderRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.LocalNexoraStrings
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.ListingArtImage
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary

data class QuickModuleItem(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val testTag: String
)

@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    activeRole: UserRole,
    isAdmin: Boolean,
    listings: List<MarketplaceListing>,
    myBusinesses: List<BusinessWorkspace>,
    buyerOrders: List<OrderRecord>,
    sellerOrders: List<OrderRecord>,
    bookings: List<BookingRecord>,
    onNavigate: (String) -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenRoleSwitcher: () -> Unit
) {
    val strings = LocalNexoraStrings.current

    val modules = buildList {
        add(QuickModuleItem(strings.navMarket, Icons.Filled.Storefront, "marketplace", "dash_market"))
        add(QuickModuleItem(strings.orderHistory, Icons.Filled.ReceiptLong, "orders", "dash_orders"))
        add(QuickModuleItem(strings.bookingsAndQuotes, Icons.Filled.CalendarMonth, "bookings", "dash_bookings"))
        add(QuickModuleItem(strings.navMessages, Icons.Filled.Chat, "messages", "dash_messages"))
        add(QuickModuleItem(strings.navAi, Icons.Filled.AutoAwesome, "nexora_ai", "dash_ai"))
        add(QuickModuleItem(strings.navBusiness, Icons.Filled.BusinessCenter, "business_dashboard", "dash_business"))
        add(QuickModuleItem(strings.inventory, Icons.Filled.Inventory2, "inventory", "dash_inventory"))
        add(QuickModuleItem(strings.crmAndOps, Icons.Filled.Build, "crm_ops", "dash_crm"))
        add(QuickModuleItem(strings.financialReports, Icons.Filled.Assessment, "reports_invoices", "dash_reports"))
        add(QuickModuleItem(strings.registerBusiness, Icons.Filled.Storefront, "business_register", "dash_biz_reg"))
        add(QuickModuleItem(strings.supportCentre, Icons.Filled.SupportAgent, "support", "dash_support"))
        add(QuickModuleItem(strings.settings, Icons.Filled.Settings, "settings", "dash_settings"))
        add(QuickModuleItem(strings.navProfile, Icons.Filled.Person, "profile", "dash_profile"))
        if (isAdmin) {
            add(QuickModuleItem(strings.adminPanel, Icons.Filled.AdminPanelSettings, "admin", "dash_admin"))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.height(190.dp).fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.hero_kashmir_commerce_1796225490363),
                        contentDescription = strings.tagline,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        NavyDeep.copy(alpha = 0.25f),
                                        NavyPrimary.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                text = "${activeRole.label(strings)} • ${profile?.city ?: "Srinagar"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${strings.appName} — ${profile?.displayName ?: "Partner"}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // 2. Role-Aware KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    label = if (activeRole.isBusinessSuiteRole) "Businesses" else "Marketplace",
                    value = if (activeRole.isBusinessSuiteRole) "${myBusinesses.size}" else "${listings.size}",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(if (activeRole.isBusinessSuiteRole) "business_dashboard" else "marketplace") }
                )
                KpiCard(
                    label = if (activeRole == UserRole.DELIVERY_PARTNER) strings.deliveryQueue else strings.navOrders,
                    value = if (activeRole.isBusinessSuiteRole) "${sellerOrders.size}" else "${buyerOrders.size}",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("orders") }
                )
                KpiCard(
                    label = strings.bookingsAndQuotes,
                    value = "${bookings.size}",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("bookings") }
                )
            }
        }

        // 3. Role Action Banner
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.activeWorkspace}: ${activeRole.label(strings)}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                activeRole == UserRole.DELIVERY_PARTNER -> "Manage deliveries, route checkpoints, and completion updates."
                                activeRole.isBusinessSuiteRole -> "Manage products, inventory, CRM, invoices, and P&L insights."
                                else -> "Discover local Kashmir & Pan-India shops, services, and AI guidance."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                when {
                                    activeRole == UserRole.DELIVERY_PARTNER -> onNavigate("orders")
                                    activeRole.isBusinessSuiteRole -> onNavigate("business_dashboard")
                                    else -> onNavigate("marketplace")
                                }
                            },
                            modifier = Modifier.testTag("role_primary_cta")
                        ) {
                            Icon(
                                imageVector = if (activeRole == UserRole.DELIVERY_PARTNER) Icons.Filled.LocalShipping else Icons.Filled.BusinessCenter,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    activeRole == UserRole.DELIVERY_PARTNER -> strings.deliveryQueue
                                    activeRole.isBusinessSuiteRole -> strings.navBusiness
                                    else -> strings.navMarket
                                }
                            )
                        }
                        OutlinedButton(onClick = onOpenRoleSwitcher) {
                            Text(strings.switchRole)
                        }
                    }
                }
            }
        }

        // 4. Unified Super App Module Grid
        item {
            Text(
                text = "NEXORA ONE Ecosystem",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modules.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { mod ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onNavigate(mod.route) }
                                    .testTag(mod.testTag)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = mod.icon,
                                                contentDescription = mod.title,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = mod.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 5. Featured Marketplace Offerings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Featured in Kashmir & India",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(onClick = { onNavigate("marketplace") }) {
                    Text(strings.navMarket)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(listings.take(6), key = { it.id }) { listing ->
                    ElevatedCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .width(230.dp)
                            .clickable { onOpenListing(listing.id) }
                    ) {
                        Column {
                            ListingArtImage(
                                imageKey = listing.imageKey,
                                contentDescription = listing.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(115.dp)
                            )
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (listing.businessVerified) VerifiedBadge(strings.verifiedBadge)
                                    if (listing.demoSeed) DemoDataBadge()
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = listing.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${listing.businessName} • ${listing.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "₹${listing.price.toLong()} / ${listing.unitLabel}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
